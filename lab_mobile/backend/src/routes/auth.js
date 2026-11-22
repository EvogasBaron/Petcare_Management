const express = require('express');
const crypto = require('crypto');
const bcrypt = require('bcryptjs');
const { z } = require('zod');
const { query, withTransaction } = require('../db');
const { signToken, requireAuth } = require('../middleware/auth');
const { validate } = require('../middleware/validate');
const { HttpError } = require('../utils/httpError');

const router = express.Router();
const BCRYPT_ROUNDS = 10;
// Hash giả để so sánh khi email không tồn tại → thời gian phản hồi như nhau (chống dò email)
const DUMMY_HASH = bcrypt.hashSync('not-a-real-password', BCRYPT_ROUNDS);

const PUBLIC_USER = 'id, email, full_name, phone, avatar_url, role, created_at';

const registerSchema = z.object({
  email: z.string().trim().toLowerCase().email('Email không hợp lệ'),
  password: z.string().min(6, 'Mật khẩu tối thiểu 6 ký tự').max(100),
  fullName: z.string().trim().min(1, 'Vui lòng nhập họ tên').max(100),
  phone: z.string().trim().max(20).optional(),
  // Người dùng tự chọn: chủ nuôi hoặc phòng khám (admin chỉ tạo bằng seed)
  role: z.enum(['user', 'clinic']).default('user'),
});

router.post('/register', validate(registerSchema), async (req, res) => {
  const { email, password, fullName, phone, role } = req.valid.body;
  const hash = await bcrypt.hash(password, BCRYPT_ROUNDS);
  try {
    const { rows } = await query(
      `INSERT INTO users (email, password_hash, full_name, phone, role)
       VALUES ($1, $2, $3, $4, $5) RETURNING ${PUBLIC_USER}`,
      [email, hash, fullName, phone || null, role],
    );
    const user = rows[0];
    res.status(201).json({ token: signToken(user), user: { ...user, clinic_id: null } });
  } catch (err) {
    if (err.code === '23505') throw new HttpError(409, 'Email đã được sử dụng');
    throw err;
  }
});

const loginSchema = z.object({
  email: z.string().trim().toLowerCase().email('Email không hợp lệ'),
  password: z.string().min(1, 'Vui lòng nhập mật khẩu'),
});

router.post('/login', validate(loginSchema), async (req, res) => {
  const { email, password } = req.valid.body;
  const { rows } = await query(
    `SELECT u.*, c.id AS clinic_id FROM users u
       LEFT JOIN clinics c ON c.owner_id = u.id WHERE u.email = $1`,
    [email],
  );
  const user = rows[0];
  const ok = await bcrypt.compare(password, user?.password_hash || DUMMY_HASH);
  if (!user || !ok) throw new HttpError(401, 'Email hoặc mật khẩu không đúng');
  if (user.is_locked) throw new HttpError(403, 'Tài khoản đã bị khóa');

  delete user.password_hash;
  delete user.is_locked;
  res.json({ token: signToken(user), user });
});

router.get('/me', requireAuth, async (req, res) => {
  const { rows } = await query(`SELECT ${PUBLIC_USER} FROM users WHERE id = $1`, [req.user.id]);
  res.json({ ...rows[0], clinic_id: req.user.clinic_id });
});

const changePasswordSchema = z.object({
  oldPassword: z.string().min(1),
  newPassword: z.string().min(6, 'Mật khẩu tối thiểu 6 ký tự').max(100),
});

router.post('/change-password', requireAuth, validate(changePasswordSchema), async (req, res) => {
  const { oldPassword, newPassword } = req.valid.body;
  const { rows } = await query('SELECT password_hash FROM users WHERE id = $1', [req.user.id]);
  if (!(await bcrypt.compare(oldPassword, rows[0].password_hash))) {
    throw new HttpError(400, 'Mật khẩu cũ không đúng');
  }
  await query('UPDATE users SET password_hash = $2 WHERE id = $1', [
    req.user.id,
    await bcrypt.hash(newPassword, BCRYPT_ROUNDS),
  ]);
  res.json({ ok: true });
});

// ---------- Quên mật khẩu: OTP 6 số, hết hạn 10 phút ----------
// Chưa tích hợp dịch vụ email → OTP được in ra log server (và trả về khi DEV_SHOW_OTP=true để demo).

router.post(
  '/forgot-password',
  validate(z.object({ email: z.string().trim().toLowerCase().email() })),
  async (req, res) => {
    const { rows } = await query('SELECT id FROM users WHERE email = $1', [req.valid.body.email]);
    const response = { ok: true, message: 'Nếu email tồn tại, mã OTP đã được gửi' };
    if (rows[0]) {
      const otp = String(crypto.randomInt(0, 1_000_000)).padStart(6, '0');
      await query('UPDATE password_resets SET used = TRUE WHERE user_id = $1 AND NOT used', [rows[0].id]);
      await query(
        `INSERT INTO password_resets (user_id, otp_hash, expires_at)
         VALUES ($1, $2, now() + interval '10 minutes')`,
        [rows[0].id, await bcrypt.hash(otp, BCRYPT_ROUNDS)],
      );
      console.log(`[OTP] ${req.valid.body.email}: ${otp}`);
      if (process.env.DEV_SHOW_OTP === 'true') response.devOtp = otp;
    }
    res.json(response);
  },
);

const resetSchema = z.object({
  email: z.string().trim().toLowerCase().email(),
  otp: z.string().regex(/^\d{6}$/, 'OTP gồm 6 chữ số'),
  newPassword: z.string().min(6, 'Mật khẩu tối thiểu 6 ký tự').max(100),
});

router.post('/reset-password', validate(resetSchema), async (req, res) => {
  const { email, otp, newPassword } = req.valid.body;
  await withTransaction(async (client) => {
    const { rows } = await client.query(
      `SELECT pr.id, pr.otp_hash, pr.user_id FROM password_resets pr
         JOIN users u ON u.id = pr.user_id
        WHERE u.email = $1 AND NOT pr.used AND pr.expires_at > now()
        ORDER BY pr.id DESC LIMIT 1 FOR UPDATE OF pr`,
      [email],
    );
    const reset = rows[0];
    if (!reset || !(await bcrypt.compare(otp, reset.otp_hash))) {
      throw new HttpError(400, 'Mã OTP không đúng hoặc đã hết hạn');
    }
    await client.query('UPDATE password_resets SET used = TRUE WHERE id = $1', [reset.id]);
    await client.query('UPDATE users SET password_hash = $2 WHERE id = $1', [
      reset.user_id,
      await bcrypt.hash(newPassword, BCRYPT_ROUNDS),
    ]);
  });
  res.json({ ok: true });
});

module.exports = router;
