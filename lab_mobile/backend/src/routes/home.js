/**
 * Trang chủ "Hôm nay" – gom dữ liệu trong 1 request để app mở nhanh.
 * (Nhắc lịch ăn/tắm/đi dạo lưu cục bộ trong Room nên app tự ghép thêm.)
 */
const express = require('express');
const { query } = require('../db');
const { requireAuth, requireRole } = require('../middleware/auth');
const { APPOINTMENT_SELECT } = require('../booking/bookingService');

const router = express.Router();
router.use(requireAuth, requireRole('user'));

router.get('/', async (req, res) => {
  const uid = req.user.id;
  const [pets, upcoming, vaccinesDue, monthSpend] = await Promise.all([
    query('SELECT id, name, species, avatar_url FROM pets WHERE owner_id = $1 ORDER BY created_at', [uid]),
    query(
      `${APPOINTMENT_SELECT}
        WHERE a.user_id = $1 AND a.status IN ('PENDING','CONFIRMED') AND upper(a.during) > now()
        ORDER BY lower(a.during) LIMIT 3`,
      [uid],
    ),
    // Mũi tiêm đã quá hạn hoặc đến hạn trong 30 ngày tới (chỉ lấy mũi mới nhất mỗi loại)
    query(
      `SELECT DISTINCT ON (v.pet_id, lower(v.vaccine_name))
              v.id, v.pet_id, p.name AS pet_name, v.vaccine_name, v.next_due_on,
              (v.next_due_on - CURRENT_DATE) AS days_left
         FROM vaccinations v JOIN pets p ON p.id = v.pet_id
        WHERE p.owner_id = $1 AND v.next_due_on IS NOT NULL
        ORDER BY v.pet_id, lower(v.vaccine_name), v.given_on DESC`,
      [uid],
    ),
    query(
      `SELECT COALESCE(sum(amount), 0)::bigint AS amount FROM expenses
        WHERE owner_id = $1 AND date_trunc('month', spent_on) = date_trunc('month', CURRENT_DATE)`,
      [uid],
    ),
  ]);

  res.json({
    pets: pets.rows,
    upcoming_appointments: upcoming.rows,
    vaccines_due: vaccinesDue.rows
      .filter((v) => v.days_left <= 30)
      .sort((a, b) => a.days_left - b.days_left),
    month_spending: Number(monthSpend.rows[0].amount),
  });
});

module.exports = router;
