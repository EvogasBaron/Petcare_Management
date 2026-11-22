const express = require('express');
const { z } = require('zod');
const { query } = require('../db');
const { requireAuth, requireRole } = require('../middleware/auth');
const { validate } = require('../middleware/validate');
const { HttpError } = require('../utils/httpError');

const router = express.Router();
router.use(requireAuth, requireRole('admin'));

const id = z.coerce.number().int().positive();

router.get(
  '/clinics',
  validate(z.object({ status: z.enum(['pending', 'approved', 'rejected']).optional() }), 'query'),
  async (req, res) => {
    const { status } = req.valid.query;
    const { rows } = await query(
      `SELECT c.*, u.email AS owner_email, u.full_name AS owner_name
         FROM clinics c JOIN users u ON u.id = c.owner_id
        WHERE ($1::text IS NULL OR c.status = $1)
        ORDER BY c.created_at DESC`,
      [status ?? null],
    );
    res.json(rows);
  },
);

router.patch(
  '/clinics/:id',
  validate(z.object({ status: z.enum(['approved', 'rejected']) })),
  async (req, res) => {
    const { rows } = await query('UPDATE clinics SET status = $2 WHERE id = $1 RETURNING *', [
      id.parse(req.params.id),
      req.valid.body.status,
    ]);
    if (!rows[0]) throw new HttpError(404, 'Không tìm thấy phòng khám');
    res.json(rows[0]);
  },
);

router.get(
  '/users',
  validate(z.object({ q: z.string().trim().max(100).optional(), role: z.enum(['user', 'clinic', 'admin']).optional() }), 'query'),
  async (req, res) => {
    const { q, role } = req.valid.query;
    const { rows } = await query(
      `SELECT id, email, full_name, phone, role, is_locked, created_at FROM users
        WHERE ($1::text IS NULL OR email ILIKE $1 OR full_name ILIKE $1)
          AND ($2::text IS NULL OR role = $2)
        ORDER BY created_at DESC LIMIT 200`,
      [q ? `%${q}%` : null, role ?? null],
    );
    res.json(rows);
  },
);

router.patch('/users/:id/lock', validate(z.object({ locked: z.boolean() })), async (req, res) => {
  const userId = id.parse(req.params.id);
  if (userId === req.user.id) throw new HttpError(400, 'Không thể tự khóa tài khoản của mình');
  const { rows } = await query(
    'UPDATE users SET is_locked = $2 WHERE id = $1 RETURNING id, email, full_name, role, is_locked',
    [userId, req.valid.body.locked],
  );
  if (!rows[0]) throw new HttpError(404, 'Không tìm thấy người dùng');
  res.json(rows[0]);
});

module.exports = router;
