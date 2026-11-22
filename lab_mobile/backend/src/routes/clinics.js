/** API công khai về phòng khám (người dùng xem, tìm kiếm, đánh giá, xem slot) */
const express = require('express');
const { z } = require('zod');
const { query, withTransaction } = require('../db');
const { requireAuth, requireRole } = require('../middleware/auth');
const { validate } = require('../middleware/validate');
const { HttpError } = require('../utils/httpError');
const { haversineKm, boundingBox } = require('../utils/geo');
const booking = require('../booking/bookingService');

const router = express.Router();
const id = z.coerce.number().int().positive();

const CLINIC_PUBLIC = `id, name, address, phone, description, image_url, lat, lng,
                       rating_avg, rating_count`;

// GET /api/clinics?lat=10.77&lng=106.69&radiusKm=10&q=thú y
const searchSchema = z.object({
  lat: z.coerce.number().min(-90).max(90).optional(),
  lng: z.coerce.number().min(-180).max(180).optional(),
  radiusKm: z.coerce.number().positive().max(100).default(10),
  q: z.string().trim().max(100).optional(),
  limit: z.coerce.number().int().min(1).max(100).default(50),
});

router.get('/', validate(searchSchema, 'query'), async (req, res) => {
  const { lat, lng, radiusKm, q, limit } = req.valid.query;
  const where = ["status = 'approved'"];
  const params = [];

  if (q) {
    params.push(`%${q}%`);
    where.push(`(name ILIKE $${params.length} OR address ILIKE $${params.length})`);
  }

  const hasLocation = lat !== undefined && lng !== undefined;
  if (hasLocation) {
    const box = boundingBox(lat, lng, radiusKm);
    params.push(box.minLat, box.maxLat, box.minLng, box.maxLng);
    const n = params.length;
    where.push(`lat BETWEEN $${n - 3} AND $${n - 2} AND lng BETWEEN $${n - 1} AND $${n}`);
  }

  const { rows } = await query(
    `SELECT ${CLINIC_PUBLIC} FROM clinics WHERE ${where.join(' AND ')}
      ORDER BY rating_avg DESC, id LIMIT 500`,
    params,
  );

  let result = rows;
  if (hasLocation) {
    result = rows
      .map((c) => ({ ...c, distance_km: Math.round(haversineKm(lat, lng, c.lat, c.lng) * 100) / 100 }))
      .filter((c) => c.distance_km <= radiusKm)
      .sort((a, b) => a.distance_km - b.distance_km);
  }
  res.json(result.slice(0, limit));
});

// Chi tiết phòng khám + bác sĩ + dịch vụ
router.get('/:clinicId', async (req, res) => {
  const clinicId = id.parse(req.params.clinicId);
  const { rows } = await query(
    `SELECT ${CLINIC_PUBLIC} FROM clinics WHERE id = $1 AND status = 'approved'`,
    [clinicId],
  );
  if (!rows[0]) throw new HttpError(404, 'Không tìm thấy phòng khám');

  const [doctors, services] = await Promise.all([
    query(
      'SELECT id, name, specialty, avatar_url FROM doctors WHERE clinic_id = $1 AND is_active ORDER BY id',
      [clinicId],
    ),
    query(
      'SELECT id, name, price, duration_min FROM services WHERE clinic_id = $1 AND is_active ORDER BY price',
      [clinicId],
    ),
  ]);
  res.json({ ...rows[0], doctors: doctors.rows, services: services.rows });
});

// ★1 Khung giờ trống:  GET /api/clinics/:id/slots?serviceId=1&date=2026-11-20[&doctorId=2]
const slotsSchema = z.object({
  serviceId: id,
  doctorId: id.optional(),
  date: z.string().regex(/^\d{4}-\d{2}-\d{2}$/, 'Định dạng ngày YYYY-MM-DD'),
});

router.get('/:clinicId/slots', validate(slotsSchema, 'query'), async (req, res) => {
  const { serviceId, doctorId, date } = req.valid.query;
  res.json(
    await booking.getAvailableSlots({ clinicId: id.parse(req.params.clinicId), serviceId, doctorId, date }),
  );
});

// ---------------- Đánh giá ----------------
router.get('/:clinicId/reviews', async (req, res) => {
  const { rows } = await query(
    `SELECT r.id, r.rating, r.comment, r.created_at, u.full_name AS user_name, u.avatar_url AS user_avatar_url
       FROM reviews r JOIN users u ON u.id = r.user_id
      WHERE r.clinic_id = $1 ORDER BY r.created_at DESC LIMIT 100`,
    [id.parse(req.params.clinicId)],
  );
  res.json(rows);
});

/**
 * Đánh giá chỉ được tạo cho lịch hẹn ĐÃ HOÀN THÀNH của chính người dùng (chống đánh giá ảo).
 * Điểm trung bình cập nhật tăng dần trong cùng transaction:
 *   avg_mới = (avg_cũ · n + rating) / (n + 1)
 */
router.post(
  '/reviews',
  requireAuth,
  requireRole('user'),
  validate(
    z.object({
      appointmentId: id,
      rating: z.number().int().min(1).max(5),
      comment: z.string().trim().max(1000).optional(),
    }),
  ),
  async (req, res) => {
    const { appointmentId, rating, comment } = req.valid.body;
    const review = await withTransaction(async (client) => {
      const { rows } = await client.query(
        'SELECT clinic_id, status FROM appointments WHERE id = $1 AND user_id = $2',
        [appointmentId, req.user.id],
      );
      const appt = rows[0];
      if (!appt) throw new HttpError(404, 'Không tìm thấy lịch hẹn');
      if (appt.status !== 'COMPLETED') throw new HttpError(409, 'Chỉ đánh giá được lịch hẹn đã hoàn thành');

      let inserted;
      try {
        inserted = await client.query(
          `INSERT INTO reviews (appointment_id, clinic_id, user_id, rating, comment)
           VALUES ($1, $2, $3, $4, $5) RETURNING *`,
          [appointmentId, appt.clinic_id, req.user.id, rating, comment || null],
        );
      } catch (err) {
        if (err.code === '23505') throw new HttpError(409, 'Bạn đã đánh giá lịch hẹn này');
        throw err;
      }
      await client.query(
        `UPDATE clinics
            SET rating_avg = ROUND((rating_avg * rating_count + $2) / (rating_count + 1), 2),
                rating_count = rating_count + 1
          WHERE id = $1`,
        [appt.clinic_id, rating],
      );
      return inserted.rows[0];
    });
    res.status(201).json(review);
  },
);

module.exports = router;
