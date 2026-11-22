const express = require('express');
const { z } = require('zod');
const { query } = require('../db');
const { requireAuth, requireRole, requireClinic } = require('../middleware/auth');
const { validate } = require('../middleware/validate');
const { HttpError } = require('../utils/httpError');
const booking = require('../booking/bookingService');
const { allowedNextStatuses } = require('../booking/stateMachine');

const router = express.Router();
router.use(requireAuth);

const id = z.coerce.number().int().positive();

/** Gắn danh sách thao tác hợp lệ cho client hiển thị nút (Xác nhận / Hủy / Hoàn thành...) */
function withActions(appt, role) {
  return { ...appt, allowed_actions: allowedNextStatuses(appt.status, role) };
}

// ★1 Đặt lịch.  Header tùy chọn: Idempotency-Key: <uuid>
const createSchema = z.object({
  petId: id,
  clinicId: id,
  serviceId: id,
  doctorId: id.optional(), // bỏ trống = "bác sĩ bất kỳ" → hệ thống tự phân công
  startAt: z.string().datetime({ offset: true }),
  note: z.string().trim().max(500).optional(),
});

router.post('/', requireRole('user'), validate(createSchema), async (req, res) => {
  const key = req.get('Idempotency-Key');
  if (key && key.length > 100) throw new HttpError(400, 'Idempotency-Key quá dài');
  const { appointment, replayed } = await booking.createAppointment(req.user, req.valid.body, key);
  res.status(replayed ? 200 : 201).json(withActions(appointment, 'user'));
});

// Lịch hẹn của tôi:  ?scope=upcoming|past|all
router.get(
  '/mine',
  requireRole('user'),
  validate(z.object({ scope: z.enum(['upcoming', 'past', 'all']).default('all') }), 'query'),
  async (req, res) => {
    const { scope } = req.valid.query;
    let filter = '';
    if (scope === 'upcoming') filter = `AND a.status IN ('PENDING','CONFIRMED') AND upper(a.during) > now()`;
    if (scope === 'past') filter = `AND NOT (a.status IN ('PENDING','CONFIRMED') AND upper(a.during) > now())`;
    const order = scope === 'upcoming' ? 'lower(a.during) ASC' : 'lower(a.during) DESC';
    const { rows } = await query(
      `${booking.APPOINTMENT_SELECT} WHERE a.user_id = $1 ${filter} ORDER BY ${order} LIMIT 200`,
      [req.user.id],
    );
    res.json(rows.map((a) => withActions(a, 'user')));
  },
);

// Lịch hẹn của phòng khám:  ?date=2026-11-20&status=PENDING
router.get(
  '/clinic',
  requireClinic,
  validate(
    z.object({
      date: z.string().regex(/^\d{4}-\d{2}-\d{2}$/).optional(),
      status: z.enum(['PENDING', 'CONFIRMED', 'REJECTED', 'CANCELLED', 'COMPLETED']).optional(),
    }),
    'query',
  ),
  async (req, res) => {
    const { date, status } = req.valid.query;
    const params = [req.user.clinic_id];
    let filter = '';
    if (date) {
      params.push(date);
      // ngày theo giờ địa phương của phòng khám
      filter += ` AND (lower(a.during) + make_interval(mins => c.utc_offset_min))::date = $${params.length}::date`;
    }
    if (status) {
      params.push(status);
      filter += ` AND a.status = $${params.length}`;
    }
    const { rows } = await query(
      `${booking.APPOINTMENT_SELECT} WHERE a.clinic_id = $1 ${filter} ORDER BY lower(a.during) LIMIT 500`,
      params,
    );
    res.json(rows.map((a) => withActions(a, 'clinic')));
  },
);

router.get('/:id', async (req, res) => {
  const appt = await booking.getAppointment(id.parse(req.params.id));
  const isOwner = appt && req.user.role === 'user' && appt.user_id === req.user.id;
  const isClinic = appt && req.user.role === 'clinic' && appt.clinic_id === req.user.clinic_id;
  if (!isOwner && !isClinic && req.user.role !== 'admin') throw new HttpError(404, 'Không tìm thấy lịch hẹn');
  res.json(withActions(appt, req.user.role));
});

// Đổi trạng thái:  { status: "CONFIRMED" | "REJECTED" | "CANCELLED" | "COMPLETED", reason? }
router.patch(
  '/:id/status',
  requireRole('user', 'clinic'),
  validate(
    z.object({
      status: z.enum(['CONFIRMED', 'REJECTED', 'CANCELLED', 'COMPLETED']),
      reason: z.string().trim().max(300).optional(),
    }),
  ),
  async (req, res) => {
    const appt = await booking.changeStatus(
      req.user,
      id.parse(req.params.id),
      req.valid.body.status,
      req.valid.body.reason,
    );
    res.json(withActions(appt, req.user.role));
  },
);

module.exports = router;
