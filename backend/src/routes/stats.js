/**
 * Thống kê lượt đặt lịch & doanh thu.
 * Doanh thu = tổng giá dịch vụ của lịch hẹn COMPLETED.
 * Dùng generate_series để ngày không có lịch vẫn hiện giá trị 0 trên biểu đồ.
 */
const express = require('express');
const { z } = require('zod');
const { query } = require('../db');
const { requireAuth, requireRole, requireClinic } = require('../middleware/auth');
const { validate } = require('../middleware/validate');
const { HttpError } = require('../utils/httpError');

const router = express.Router();
router.use(requireAuth);

const rangeSchema = z.object({
  from: z.string().regex(/^\d{4}-\d{2}-\d{2}$/),
  to: z.string().regex(/^\d{4}-\d{2}-\d{2}$/),
});

function checkRange({ from, to }) {
  if (from > to) throw new HttpError(400, 'from phải trước to');
  const days = (new Date(to) - new Date(from)) / 86400000;
  if (days > 366) throw new HttpError(400, 'Khoảng thời gian tối đa 1 năm');
}

/** clinicId = null → toàn hệ thống (admin) */
async function buildStats(clinicId, from, to) {
  const params = [from, to, clinicId];
  const clinicFilter = '($3::bigint IS NULL OR a.clinic_id = $3)';
  // Ngày của lịch hẹn tính theo giờ Việt Nam (UTC+7)
  const localDay = `(lower(a.during) AT TIME ZONE 'Asia/Ho_Chi_Minh')::date`;

  const [daily, summary, topServices] = await Promise.all([
    query(
      `SELECT to_char(d, 'YYYY-MM-DD') AS date,
              count(a.id)::int AS bookings,
              count(a.id) FILTER (WHERE a.status = 'COMPLETED')::int AS completed,
              COALESCE(sum(a.price) FILTER (WHERE a.status = 'COMPLETED'), 0)::bigint AS revenue
         FROM generate_series($1::date, $2::date, interval '1 day') AS d
         LEFT JOIN appointments a ON ${localDay} = d::date AND ${clinicFilter}
        GROUP BY d ORDER BY d`,
      params,
    ),
    query(
      `SELECT count(*)::int AS total,
              count(*) FILTER (WHERE status = 'COMPLETED')::int AS completed,
              count(*) FILTER (WHERE status = 'CANCELLED')::int AS cancelled,
              count(*) FILTER (WHERE status = 'REJECTED')::int AS rejected,
              count(*) FILTER (WHERE status IN ('PENDING','CONFIRMED'))::int AS active,
              COALESCE(sum(price) FILTER (WHERE status = 'COMPLETED'), 0)::bigint AS revenue
         FROM appointments a
        WHERE ${localDay} BETWEEN $1::date AND $2::date AND ${clinicFilter}`,
      params,
    ),
    query(
      `SELECT service_name, count(*)::int AS bookings,
              COALESCE(sum(price) FILTER (WHERE status = 'COMPLETED'), 0)::bigint AS revenue
         FROM appointments a
        WHERE ${localDay} BETWEEN $1::date AND $2::date AND ${clinicFilter}
        GROUP BY service_name ORDER BY bookings DESC LIMIT 5`,
      params,
    ),
  ]);

  return {
    from,
    to,
    summary: summary.rows[0],
    daily: daily.rows.map((r) => ({ ...r, revenue: Number(r.revenue) })),
    top_services: topServices.rows.map((r) => ({ ...r, revenue: Number(r.revenue) })),
  };
}

router.get('/clinic', requireClinic, validate(rangeSchema, 'query'), async (req, res) => {
  checkRange(req.valid.query);
  res.json(await buildStats(req.user.clinic_id, req.valid.query.from, req.valid.query.to));
});

router.get('/admin', requireRole('admin'), validate(rangeSchema, 'query'), async (req, res) => {
  checkRange(req.valid.query);
  const stats = await buildStats(null, req.valid.query.from, req.valid.query.to);
  const counts = await query(
    `SELECT (SELECT count(*) FROM users WHERE role = 'user')::int AS users,
            (SELECT count(*) FROM clinics WHERE status = 'approved')::int AS clinics,
            (SELECT count(*) FROM clinics WHERE status = 'pending')::int AS pending_clinics,
            (SELECT count(*) FROM pets)::int AS pets`,
  );
  res.json({ ...stats, counts: counts.rows[0] });
});

module.exports = router;
