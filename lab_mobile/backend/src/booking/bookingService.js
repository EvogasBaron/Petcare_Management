/**
 * ★1 SMART BOOKING ENGINE – tầng nghiệp vụ (có truy cập CSDL)
 *
 *  - getAvailableSlots : sinh khung giờ trống (1 bác sĩ hoặc "bác sĩ bất kỳ")
 *  - createAppointment : đặt lịch an toàn khi có nhiều người đặt đồng thời
 *  - changeStatus      : chuyển trạng thái theo máy trạng thái
 *  - expireStale       : tự hủy lịch PENDING đã quá giờ (gọi từ cron)
 */
const { query, withTransaction } = require('../db');
const config = require('../config');
const events = require('../events');
const { HttpError } = require('../utils/httpError');
const { generateSlots, localDayStart, MINUTE } = require('./slotGenerator');
const { STATUS, ACTIVE_STATUSES, assertTransition } = require('./stateMachine');

const DAY = 24 * 60 * MINUTE;
const EXCLUSION_VIOLATION = '23P01'; // mã lỗi PostgreSQL khi vi phạm EXCLUDE constraint

// Câu SELECT dùng chung để trả về lịch hẹn kèm tên thú cưng / phòng khám / bác sĩ
const APPOINTMENT_SELECT = `
  SELECT a.id, a.user_id, a.pet_id, a.clinic_id, a.doctor_id, a.service_id,
         a.service_name, a.price, lower(a.during) AS start_at, upper(a.during) AS end_at,
         a.status, a.note, a.cancel_reason, a.created_at, a.updated_at,
         p.name AS pet_name, p.species AS pet_species, p.avatar_url AS pet_avatar_url,
         c.name AS clinic_name, c.address AS clinic_address, c.phone AS clinic_phone,
         d.name AS doctor_name,
         u.full_name AS user_name, u.phone AS user_phone,
         EXISTS (SELECT 1 FROM reviews r WHERE r.appointment_id = a.id) AS reviewed
    FROM appointments a
    JOIN pets p    ON p.id = a.pet_id
    JOIN clinics c ON c.id = a.clinic_id
    JOIN doctors d ON d.id = a.doctor_id
    JOIN users u   ON u.id = a.user_id`;

async function getAppointment(id, db = { query }) {
  const { rows } = await db.query(`${APPOINTMENT_SELECT} WHERE a.id = $1`, [id]);
  return rows[0] || null;
}

// ------------------------------------------------------------------ helpers

/** Ngày địa phương (YYYY-MM-DD) của một thời điểm UTC ms */
function toLocalDate(ms, utcOffsetMin) {
  return new Date(ms + utcOffsetMin * MINUTE).toISOString().slice(0, 10);
}

async function loadClinicAndService(db, clinicId, serviceId) {
  const { rows } = await db.query(
    `SELECT c.id AS clinic_id, c.name AS clinic_name, c.status, c.utc_offset_min,
            s.id AS service_id, s.name AS service_name, s.price, s.duration_min
       FROM clinics c
       JOIN services s ON s.clinic_id = c.id AND s.id = $2 AND s.is_active
      WHERE c.id = $1`,
    [clinicId, serviceId],
  );
  const row = rows[0];
  if (!row) throw new HttpError(404, 'Không tìm thấy phòng khám hoặc dịch vụ');
  if (row.status !== 'approved') throw new HttpError(409, 'Phòng khám chưa được duyệt');
  return row;
}

async function loadDoctors(db, clinicId, doctorId) {
  const params = [clinicId];
  let sql = 'SELECT id, name FROM doctors WHERE clinic_id = $1 AND is_active';
  if (doctorId) {
    params.push(doctorId);
    sql += ' AND id = $2';
  }
  const { rows } = await db.query(sql + ' ORDER BY id', params);
  if (doctorId && rows.length === 0) throw new HttpError(404, 'Không tìm thấy bác sĩ');
  return rows;
}

/** Dữ liệu cần để sinh slot cho các bác sĩ trong khoảng [fromMs, toMs) */
async function loadDoctorAvailabilityData(db, doctorIds, fromMs, toMs) {
  const range = [new Date(fromMs).toISOString(), new Date(toMs).toISOString()];
  const [schedules, booked, timeOff] = await Promise.all([
    db.query(
      `SELECT doctor_id, weekday, start_time, end_time
         FROM doctor_schedules WHERE doctor_id = ANY($1)`,
      [doctorIds],
    ),
    db.query(
      `SELECT doctor_id, lower(during) AS s, upper(during) AS e
         FROM appointments
        WHERE doctor_id = ANY($1) AND status = ANY($2)
          AND during && tstzrange($3, $4)`,
      [doctorIds, ACTIVE_STATUSES, ...range],
    ),
    db.query(
      `SELECT doctor_id, lower(during) AS s, upper(during) AS e
         FROM doctor_time_off
        WHERE doctor_id = ANY($1) AND during && tstzrange($2, $3)`,
      [doctorIds, ...range],
    ),
  ]);

  const byDoctor = new Map(doctorIds.map((id) => [id, { schedules: [], busy: [], load: 0 }]));
  for (const r of schedules.rows) byDoctor.get(r.doctor_id).schedules.push(r);
  for (const r of booked.rows) {
    const d = byDoctor.get(r.doctor_id);
    d.busy.push({ start: r.s.getTime(), end: r.e.getTime() });
    d.load += 1; // số lịch đã nhận trong ngày → dùng để cân bằng tải
  }
  for (const r of timeOff.rows) {
    byDoctor.get(r.doctor_id).busy.push({ start: r.s.getTime(), end: r.e.getTime() });
  }
  return byDoctor;
}

function assertBookableDate(date, utcOffsetMin, now) {
  const today = toLocalDate(now, utcOffsetMin);
  const last = toLocalDate(now + config.booking.maxDaysAhead * DAY, utcOffsetMin);
  if (date < today) throw new HttpError(400, 'Không thể đặt lịch cho ngày đã qua');
  if (date > last) {
    throw new HttpError(400, `Chỉ được đặt trước tối đa ${config.booking.maxDaysAhead} ngày`);
  }
}

/** Sinh slot cho từng bác sĩ trong 1 ngày */
function slotsPerDoctor(doctors, data, { date, utcOffsetMin, durationMin, now }) {
  return doctors.map((doc) => {
    const d = data.get(doc.id);
    return {
      doctor: doc,
      load: d.load,
      slots: generateSlots({
        date,
        utcOffsetMin,
        schedules: d.schedules,
        busy: d.busy,
        durationMin,
        stepMin: config.booking.stepMin,
        minLeadMin: config.booking.minLeadMin,
        now,
      }),
    };
  });
}

// ------------------------------------------------------------------ public API

/**
 * Khung giờ trống. Nếu không truyền doctorId → gộp slot của mọi bác sĩ
 * (mỗi slot kèm danh sách bác sĩ còn rảnh).
 */
async function getAvailableSlots({ clinicId, serviceId, doctorId, date, now = Date.now() }) {
  const info = await loadClinicAndService({ query }, clinicId, serviceId);
  assertBookableDate(date, info.utc_offset_min, now);

  const doctors = await loadDoctors({ query }, clinicId, doctorId);
  if (doctors.length === 0) return { date, durationMin: info.duration_min, slots: [] };

  const { startMs } = localDayStart(date, info.utc_offset_min);
  const data = await loadDoctorAvailabilityData(
    { query },
    doctors.map((d) => d.id),
    startMs,
    startMs + DAY,
  );
  const perDoctor = slotsPerDoctor(doctors, data, {
    date,
    utcOffsetMin: info.utc_offset_min,
    durationMin: info.duration_min,
    now,
  });

  // Gộp theo thời điểm bắt đầu
  const merged = new Map();
  for (const { doctor, slots } of perDoctor) {
    for (const s of slots) {
      if (!merged.has(s.start)) merged.set(s.start, { ...s, doctors: [] });
      merged.get(s.start).doctors.push({ id: doctor.id, name: doctor.name });
    }
  }

  const slots = [...merged.values()]
    .sort((a, b) => a.start - b.start)
    .map((s) => ({
      start_at: new Date(s.start).toISOString(),
      end_at: new Date(s.end).toISOString(),
      doctors: s.doctors,
    }));

  return { date, durationMin: info.duration_min, price: info.price, slots };
}

/**
 * Đặt lịch.
 *
 * An toàn đồng thời theo 2 lớp:
 *   1. Kiểm tra trong ứng dụng: slot phải nằm trong danh sách slot trống vừa sinh ra.
 *   2. Ràng buộc EXCLUDE trong CSDL: nếu 2 transaction cùng vượt qua bước 1,
 *      transaction COMMIT sau sẽ bị PostgreSQL từ chối (lỗi 23P01) → trả 409.
 *
 * "Bác sĩ bất kỳ": thử lần lượt các bác sĩ còn rảnh, ưu tiên người có ÍT lịch nhất
 * trong ngày (cân bằng tải). Mỗi lần thử nằm trong một SAVEPOINT để thất bại
 * không làm hỏng cả transaction.
 */
async function createAppointment(user, input, idempotencyKey, now = Date.now()) {
  if (idempotencyKey) {
    const { rows } = await query(
      'SELECT id FROM appointments WHERE idempotency_key = $1 AND user_id = $2',
      [idempotencyKey, user.id],
    );
    if (rows[0]) return { appointment: await getAppointment(rows[0].id), replayed: true };
  }

  const startMs = new Date(input.startAt).getTime();
  if (Number.isNaN(startMs)) throw new HttpError(400, 'startAt không hợp lệ');

  const id = await withTransaction(async (client) => {
    // FOR UPDATE khóa dòng thú cưng → hai yêu cầu đặt lịch cho CÙNG một thú cưng
    // sẽ chạy tuần tự, nên phép kiểm tra trùng giờ bên dưới không bị race condition.
    const pet = await client.query(
      'SELECT id FROM pets WHERE id = $1 AND owner_id = $2 FOR UPDATE',
      [input.petId, user.id],
    );
    if (!pet.rows[0]) throw new HttpError(404, 'Không tìm thấy thú cưng của bạn');

    const info = await loadClinicAndService(client, input.clinicId, input.serviceId);
    const date = toLocalDate(startMs, info.utc_offset_min);
    assertBookableDate(date, info.utc_offset_min, now);
    const endMs = startMs + info.duration_min * MINUTE;

    // Một thú cưng không thể có mặt ở hai lịch hẹn chồng giờ (kể cả khác phòng khám)
    const petBusy = await client.query(
      `SELECT 1 FROM appointments
        WHERE pet_id = $1 AND status IN ('PENDING','CONFIRMED')
          AND during && tstzrange($2, $3, '[)')
        LIMIT 1`,
      [input.petId, new Date(startMs).toISOString(), new Date(endMs).toISOString()],
    );
    if (petBusy.rows[0]) {
      throw new HttpError(409, 'Thú cưng này đã có lịch hẹn khác trùng khung giờ');
    }

    const doctors = await loadDoctors(client, input.clinicId, input.doctorId);
    const { startMs: dayStart } = localDayStart(date, info.utc_offset_min);
    const data = await loadDoctorAvailabilityData(
      client,
      doctors.map((d) => d.id),
      dayStart,
      dayStart + DAY,
    );

    const candidates = slotsPerDoctor(doctors, data, {
      date,
      utcOffsetMin: info.utc_offset_min,
      durationMin: info.duration_min,
      now,
    })
      .filter((c) => c.slots.some((s) => s.start === startMs))
      .sort((a, b) => a.load - b.load || a.doctor.id - b.doctor.id);

    if (candidates.length === 0) {
      throw new HttpError(409, 'Khung giờ này không còn trống, vui lòng chọn giờ khác');
    }

    for (const { doctor } of candidates) {
      await client.query('SAVEPOINT try_doctor');
      try {
        const { rows } = await client.query(
          `INSERT INTO appointments
             (user_id, pet_id, clinic_id, doctor_id, service_id, service_name, price,
              during, note, idempotency_key)
           VALUES ($1, $2, $3, $4, $5, $6, $7, tstzrange($8, $9, '[)'), $10, $11)
           RETURNING id`,
          [
            user.id,
            input.petId,
            input.clinicId,
            doctor.id,
            info.service_id,
            info.service_name,
            info.price,
            new Date(startMs).toISOString(),
            new Date(endMs).toISOString(),
            input.note || null,
            idempotencyKey || null,
          ],
        );
        await client.query('RELEASE SAVEPOINT try_doctor');
        return rows[0].id;
      } catch (err) {
        await client.query('ROLLBACK TO SAVEPOINT try_doctor');
        if (err.code !== EXCLUSION_VIOLATION) throw err;
        // bác sĩ này vừa bị người khác đặt mất → thử bác sĩ kế tiếp
      }
    }
    throw new HttpError(409, 'Khung giờ vừa có người khác đặt, vui lòng chọn giờ khác');
  });

  const appointment = await getAppointment(id);
  events.emit('appointment:changed', appointment);
  return { appointment, replayed: false };
}

/**
 * Đổi trạng thái lịch hẹn. actor = { id, role, clinic_id } hoặc { role: 'system' }.
 * Dùng SELECT ... FOR UPDATE để khóa dòng, tránh 2 thao tác cùng lúc trên một lịch.
 */
async function changeStatus(actor, appointmentId, toStatus, reason, now = Date.now()) {
  await withTransaction(async (client) => {
    const { rows } = await client.query(
      `SELECT a.*, lower(a.during) AS start_at, c.name AS clinic_name
         FROM appointments a JOIN clinics c ON c.id = a.clinic_id
        WHERE a.id = $1 FOR UPDATE OF a`,
      [appointmentId],
    );
    const appt = rows[0];
    if (!appt) throw new HttpError(404, 'Không tìm thấy lịch hẹn');

    if (actor.role === 'user' && appt.user_id !== actor.id) {
      throw new HttpError(404, 'Không tìm thấy lịch hẹn');
    }
    if (actor.role === 'clinic' && appt.clinic_id !== actor.clinic_id) {
      throw new HttpError(404, 'Không tìm thấy lịch hẹn');
    }

    assertTransition(appt.status, toStatus, {
      role: actor.role,
      startAt: appt.start_at.getTime(),
      now,
    });

    await client.query(
      `UPDATE appointments
          SET status = $2, cancel_reason = COALESCE($3, cancel_reason), updated_at = now()
        WHERE id = $1`,
      [appointmentId, toStatus, reason || null],
    );

    // Khám xong → tự ghi vào nhật ký sức khỏe của thú cưng
    if (toStatus === STATUS.COMPLETED) {
      await client.query(
        `INSERT INTO health_logs (pet_id, logged_at, title, note, appointment_id)
         VALUES ($1, $2, $3, $4, $5)`,
        [
          appt.pet_id,
          appt.start_at,
          `Khám: ${appt.service_name}`,
          `Tại ${appt.clinic_name}${reason ? ` – ${reason}` : ''}`,
          appt.id,
        ],
      );
      // ...và tự ghi một khoản chi "Khám thú y" vào sổ chi tiêu của chủ nuôi
      await client.query(
        `INSERT INTO expenses (owner_id, pet_id, category, amount, spent_on, note, appointment_id)
         SELECT $1, $2, 'vet', $3, (lower(a.during) AT TIME ZONE 'Asia/Ho_Chi_Minh')::date, $4, a.id
           FROM appointments a WHERE a.id = $5 AND $3 > 0
         ON CONFLICT (appointment_id) DO NOTHING`,
        [appt.user_id, appt.pet_id, appt.price, `${appt.service_name} – ${appt.clinic_name}`, appt.id],
      );
    }
  });

  const appointment = await getAppointment(appointmentId);
  events.emit('appointment:changed', appointment);
  return appointment;
}

/** Cron: tự hủy các lịch PENDING mà giờ hẹn đã trôi qua */
async function expireStale() {
  const { rows } = await query(
    `UPDATE appointments
        SET status = 'CANCELLED', cancel_reason = 'Phòng khám không xác nhận kịp', updated_at = now()
      WHERE status = 'PENDING' AND lower(during) < now()
      RETURNING id`,
  );
  for (const r of rows) events.emit('appointment:changed', await getAppointment(r.id));
  return rows.length;
}

module.exports = {
  APPOINTMENT_SELECT,
  getAppointment,
  getAvailableSlots,
  createAppointment,
  changeStatus,
  expireStale,
  toLocalDate,
};
