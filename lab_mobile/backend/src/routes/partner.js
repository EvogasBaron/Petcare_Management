/** API dành cho tài khoản PHÒNG KHÁM: hồ sơ, bác sĩ, lịch làm việc, ngày nghỉ, dịch vụ */
const express = require('express');
const { z } = require('zod');
const { query, withTransaction } = require('../db');
const { requireAuth, requireRole, requireClinic } = require('../middleware/auth');
const { validate } = require('../middleware/validate');
const { HttpError } = require('../utils/httpError');
const { parseTimeToMinutes } = require('../booking/slotGenerator');

const router = express.Router();
router.use(requireAuth, requireRole('clinic'));

const id = z.coerce.number().int().positive();
const time = z.string().regex(/^([01]\d|2[0-3]):[0-5]\d$/, 'Định dạng giờ HH:mm');

// ===================== HỒ SƠ PHÒNG KHÁM =====================
const clinicSchema = z.object({
  name: z.string().trim().min(1).max(150),
  address: z.string().trim().min(1).max(300),
  phone: z.string().trim().max(20).nullable().optional(),
  description: z.string().max(2000).nullable().optional(),
  imageUrl: z.string().max(500).nullable().optional(),
  lat: z.number().min(-90).max(90),
  lng: z.number().min(-180).max(180),
});

router.get('/clinic', async (req, res) => {
  const { rows } = await query('SELECT * FROM clinics WHERE owner_id = $1', [req.user.id]);
  if (!rows[0]) throw new HttpError(404, 'Bạn chưa tạo hồ sơ phòng khám');
  res.json(rows[0]);
});

router.post('/clinic', validate(clinicSchema), async (req, res) => {
  const b = req.valid.body;
  try {
    const { rows } = await query(
      `INSERT INTO clinics (owner_id, name, address, phone, description, image_url, lat, lng)
       VALUES ($1, $2, $3, $4, $5, $6, $7, $8) RETURNING *`,
      [req.user.id, b.name, b.address, b.phone ?? null, b.description ?? null, b.imageUrl ?? null, b.lat, b.lng],
    );
    res.status(201).json(rows[0]); // status = 'pending' → chờ admin duyệt
  } catch (err) {
    if (err.code === '23505') throw new HttpError(409, 'Bạn đã có hồ sơ phòng khám');
    throw err;
  }
});

router.put('/clinic', requireClinic, validate(clinicSchema), async (req, res) => {
  const b = req.valid.body;
  const { rows } = await query(
    `UPDATE clinics SET name=$2, address=$3, phone=$4, description=$5, image_url=$6, lat=$7, lng=$8
      WHERE id=$1 RETURNING *`,
    [req.user.clinic_id, b.name, b.address, b.phone ?? null, b.description ?? null, b.imageUrl ?? null, b.lat, b.lng],
  );
  res.json(rows[0]);
});

// Các route bên dưới yêu cầu đã có hồ sơ phòng khám
router.use(requireClinic);

async function ownDoctor(req) {
  const doctorId = id.parse(req.params.doctorId);
  const { rows } = await query('SELECT * FROM doctors WHERE id = $1 AND clinic_id = $2', [
    doctorId,
    req.user.clinic_id,
  ]);
  if (!rows[0]) throw new HttpError(404, 'Không tìm thấy bác sĩ');
  return rows[0];
}

// ===================== BÁC SĨ =====================
const doctorSchema = z.object({
  name: z.string().trim().min(1).max(100),
  specialty: z.string().trim().max(100).nullable().optional(),
  avatarUrl: z.string().max(500).nullable().optional(),
  isActive: z.boolean().default(true),
});

router.get('/doctors', async (req, res) => {
  const { rows } = await query(
    `SELECT d.*,
            COALESCE(json_agg(json_build_object(
              'weekday', s.weekday,
              'start_time', to_char(s.start_time, 'HH24:MI'),
              'end_time', to_char(s.end_time, 'HH24:MI'))
              ORDER BY s.weekday, s.start_time) FILTER (WHERE s.id IS NOT NULL), '[]') AS schedules
       FROM doctors d LEFT JOIN doctor_schedules s ON s.doctor_id = d.id
      WHERE d.clinic_id = $1 GROUP BY d.id ORDER BY d.id`,
    [req.user.clinic_id],
  );
  res.json(rows);
});

router.post('/doctors', validate(doctorSchema), async (req, res) => {
  const b = req.valid.body;
  const { rows } = await query(
    `INSERT INTO doctors (clinic_id, name, specialty, avatar_url, is_active)
     VALUES ($1, $2, $3, $4, $5) RETURNING *`,
    [req.user.clinic_id, b.name, b.specialty ?? null, b.avatarUrl ?? null, b.isActive],
  );
  res.status(201).json(rows[0]);
});

router.put('/doctors/:doctorId', validate(doctorSchema), async (req, res) => {
  const doc = await ownDoctor(req);
  const b = req.valid.body;
  const { rows } = await query(
    'UPDATE doctors SET name=$2, specialty=$3, avatar_url=$4, is_active=$5 WHERE id=$1 RETURNING *',
    [doc.id, b.name, b.specialty ?? null, b.avatarUrl ?? null, b.isActive],
  );
  res.json(rows[0]);
});

// ===================== LỊCH LÀM VIỆC HẰNG TUẦN =====================
const scheduleSchema = z.object({
  shifts: z
    .array(z.object({ weekday: z.number().int().min(0).max(6), startTime: time, endTime: time }))
    .max(50),
});

/** Kiểm tra các ca trong cùng một ngày không chồng lên nhau */
function assertNoOverlappingShifts(shifts) {
  const byDay = new Map();
  for (const s of shifts) {
    const start = parseTimeToMinutes(s.startTime);
    const end = parseTimeToMinutes(s.endTime);
    if (start >= end) throw new HttpError(400, `Ca ${s.startTime}-${s.endTime}: giờ bắt đầu phải trước giờ kết thúc`);
    if (!byDay.has(s.weekday)) byDay.set(s.weekday, []);
    byDay.get(s.weekday).push({ start, end, label: `${s.startTime}-${s.endTime}` });
  }
  for (const [weekday, list] of byDay) {
    list.sort((a, b) => a.start - b.start);
    for (let i = 1; i < list.length; i++) {
      if (list[i].start < list[i - 1].end) {
        throw new HttpError(400, `Thứ ${weekday}: ca ${list[i - 1].label} và ${list[i].label} bị chồng nhau`);
      }
    }
  }
}

router.put('/doctors/:doctorId/schedule', validate(scheduleSchema), async (req, res) => {
  const doc = await ownDoctor(req);
  const { shifts } = req.valid.body;
  assertNoOverlappingShifts(shifts);

  await withTransaction(async (client) => {
    await client.query('DELETE FROM doctor_schedules WHERE doctor_id = $1', [doc.id]);
    for (const s of shifts) {
      await client.query(
        'INSERT INTO doctor_schedules (doctor_id, weekday, start_time, end_time) VALUES ($1, $2, $3, $4)',
        [doc.id, s.weekday, s.startTime, s.endTime],
      );
    }
  });
  res.json({ ok: true, count: shifts.length });
});

// ===================== NGÀY NGHỈ =====================
router.get('/doctors/:doctorId/time-off', async (req, res) => {
  const doc = await ownDoctor(req);
  const { rows } = await query(
    `SELECT id, lower(during) AS start_at, upper(during) AS end_at, reason
       FROM doctor_time_off WHERE doctor_id = $1 AND upper(during) > now() ORDER BY lower(during)`,
    [doc.id],
  );
  res.json(rows);
});

router.post(
  '/doctors/:doctorId/time-off',
  validate(
    z
      .object({
        startAt: z.string().datetime({ offset: true }),
        endAt: z.string().datetime({ offset: true }),
        reason: z.string().max(200).optional(),
      })
      .refine((v) => new Date(v.startAt) < new Date(v.endAt), 'startAt phải trước endAt'),
  ),
  async (req, res) => {
    const doc = await ownDoctor(req);
    const { startAt, endAt, reason } = req.valid.body;
    // Cảnh báo nếu ngày nghỉ trùng lịch hẹn đã có (không tự hủy – để phòng khám xử lý)
    const conflicts = await query(
      `SELECT id FROM appointments WHERE doctor_id = $1 AND status IN ('PENDING','CONFIRMED')
          AND during && tstzrange($2, $3)`,
      [doc.id, startAt, endAt],
    );
    const { rows } = await query(
      `INSERT INTO doctor_time_off (doctor_id, during, reason)
       VALUES ($1, tstzrange($2, $3, '[)'), $4)
       RETURNING id, lower(during) AS start_at, upper(during) AS end_at, reason`,
      [doc.id, startAt, endAt, reason || null],
    );
    res.status(201).json({ ...rows[0], conflicting_appointment_ids: conflicts.rows.map((r) => r.id) });
  },
);

router.delete('/doctors/:doctorId/time-off/:id', async (req, res) => {
  const doc = await ownDoctor(req);
  await query('DELETE FROM doctor_time_off WHERE id = $1 AND doctor_id = $2', [id.parse(req.params.id), doc.id]);
  res.status(204).end();
});

// ===================== DỊCH VỤ =====================
const serviceSchema = z.object({
  name: z.string().trim().min(1).max(150),
  price: z.number().int().min(0),
  durationMin: z.number().int().min(5).max(480),
  isActive: z.boolean().default(true),
});

router.get('/services', async (req, res) => {
  const { rows } = await query('SELECT * FROM services WHERE clinic_id = $1 ORDER BY id', [req.user.clinic_id]);
  res.json(rows);
});

router.post('/services', validate(serviceSchema), async (req, res) => {
  const b = req.valid.body;
  const { rows } = await query(
    `INSERT INTO services (clinic_id, name, price, duration_min, is_active)
     VALUES ($1, $2, $3, $4, $5) RETURNING *`,
    [req.user.clinic_id, b.name, b.price, b.durationMin, b.isActive],
  );
  res.status(201).json(rows[0]);
});

router.put('/services/:id', validate(serviceSchema), async (req, res) => {
  const b = req.valid.body;
  const { rows } = await query(
    `UPDATE services SET name=$3, price=$4, duration_min=$5, is_active=$6
      WHERE id=$1 AND clinic_id=$2 RETURNING *`,
    [id.parse(req.params.id), req.user.clinic_id, b.name, b.price, b.durationMin, b.isActive],
  );
  if (!rows[0]) throw new HttpError(404, 'Không tìm thấy dịch vụ');
  res.json(rows[0]);
});

module.exports = router;
