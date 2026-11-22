/**
 * Tạo dữ liệu demo.  Chạy: npm run db:seed
 * ⚠️ XÓA TOÀN BỘ dữ liệu cũ trước khi seed.
 *
 * Tài khoản (mật khẩu đều là 123456):
 *   admin@petcare.vn      – Admin
 *   user@petcare.vn       – Người nuôi thú cưng
 *   user2@petcare.vn      – Người nuôi thú cưng
 *   clinic1@petcare.vn …  – Phòng khám 1..10
 */
const fs = require('fs');
const path = require('path');
const bcrypt = require('bcryptjs');
const { pool } = require('../db');

const PASSWORD = '123456';

// Tên phòng khám là tên giả định; tọa độ quanh các quận ở TP.HCM
const CLINICS = [
  ['Phòng khám thú y An Tâm', '45 Lê Thánh Tôn, Quận 1, TP.HCM', 10.7769, 106.7009],
  ['Bệnh viện thú y Hạnh Phúc', '120 Võ Văn Tần, Quận 3, TP.HCM', 10.7765, 106.6880],
  ['Pet Clinic Bình Thạnh', '88 Xô Viết Nghệ Tĩnh, Bình Thạnh, TP.HCM', 10.8030, 106.7110],
  ['Thú y Phú Nhuận', '210 Phan Đăng Lưu, Phú Nhuận, TP.HCM', 10.8000, 106.6800],
  ['Phòng khám Thú cưng Tân Bình', '15 Cộng Hòa, Tân Bình, TP.HCM', 10.8015, 106.6527],
  ['Bệnh viện thú y Nam Sài Gòn', '300 Nguyễn Thị Thập, Quận 7, TP.HCM', 10.7385, 106.7180],
  ['Thú y Đại học Làng', '12 Đường số 6, Linh Trung, Thủ Đức, TP.HCM', 10.8700, 106.8030],
  ['Phòng khám Pet Care Gò Vấp', '77 Quang Trung, Gò Vấp, TP.HCM', 10.8387, 106.6653],
  ['Thú y 3 Tháng 2', '500 Đường 3 Tháng 2, Quận 10, TP.HCM', 10.7680, 106.6670],
  ['Phòng khám thú y Bình Tân', '25 Tên Lửa, Bình Tân, TP.HCM', 10.7530, 106.6150],
];

const SERVICES = [
  ['Khám tổng quát', 150000, 30],
  ['Tiêm phòng vaccine', 200000, 15],
  ['Tẩy giun', 80000, 15],
  ['Tắm và vệ sinh', 250000, 60],
  ['Siêu âm', 300000, 30],
  ['Xét nghiệm máu', 350000, 45],
];

const DOCTOR_NAMES = [
  'BS. Nguyễn Minh Khoa', 'BS. Trần Thu Hà', 'BS. Lê Quốc Bảo', 'BS. Phạm Ngọc Lan',
  'BS. Võ Thanh Tùng', 'BS. Đặng Mỹ Linh', 'BS. Huỳnh Gia Huy', 'BS. Bùi Khánh Vy',
];

// Thứ 2 – Thứ 7: ca sáng 08:00-11:30, ca chiều 13:30-17:30. Chủ nhật: 08:00-12:00
const SHIFTS = [
  ...[1, 2, 3, 4, 5, 6].flatMap((d) => [
    [d, '08:00', '11:30'],
    [d, '13:30', '17:30'],
  ]),
  [0, '08:00', '12:00'],
];

async function main() {
  const client = await pool.connect();
  const hash = await bcrypt.hash(PASSWORD, 10);
  try {
    await client.query(fs.readFileSync(path.join(__dirname, '../../db/schema.sql'), 'utf8'));
    await client.query('BEGIN');
    await client.query(`TRUNCATE users, pets, clinics, appointments, conversations RESTART IDENTITY CASCADE`);

    const insertUser = async (email, name, role, phone) =>
      (
        await client.query(
          `INSERT INTO users (email, password_hash, full_name, role, phone) VALUES ($1,$2,$3,$4,$5) RETURNING id`,
          [email, hash, name, role, phone],
        )
      ).rows[0].id;

    await insertUser('admin@petcare.vn', 'Quản trị viên', 'admin', '0900000000');
    const user1 = await insertUser('user@petcare.vn', 'Nguyễn Văn An', 'user', '0901234567');
    const user2 = await insertUser('user2@petcare.vn', 'Trần Thị Bình', 'user', '0907654321');

    // Thú cưng
    const pets = [];
    for (const [owner, name, species, breed, gender, birth] of [
      [user1, 'Milu', 'dog', 'Poodle', 'male', '2023-03-12'],
      [user1, 'Mướp', 'cat', 'Mèo ta', 'female', '2022-08-01'],
      [user2, 'Lucky', 'dog', 'Corgi', 'male', '2024-01-20'],
    ]) {
      const { rows } = await client.query(
        `INSERT INTO pets (owner_id, name, species, breed, gender, birth_date) VALUES ($1,$2,$3,$4,$5,$6) RETURNING id`,
        [owner, name, species, breed, gender, birth],
      );
      pets.push({ id: rows[0].id, owner });
    }
    // Cân nặng 6 tháng gần nhất của Milu
    for (const [i, w] of [4.1, 4.3, 4.6, 4.8, 5.0, 5.1].entries()) {
      await client.query(
        `INSERT INTO pet_weights (pet_id, weight_kg, measured_on)
         VALUES ($1, $2, (CURRENT_DATE - make_interval(months => $3))::date)`,
        [pets[0].id, w, 5 - i],
      );
    }
    await client.query(
      `INSERT INTO vaccinations (pet_id, vaccine_name, given_on, next_due_on, place) VALUES
        ($1, 'Vaccine 7 bệnh', CURRENT_DATE - 300, CURRENT_DATE - 272, 'Phòng khám thú y An Tâm'),
        ($1, 'Vaccine dại', CURRENT_DATE - 340, CURRENT_DATE + 25, 'Phòng khám thú y An Tâm'),
        ($2, 'Vaccine 4 bệnh', CURRENT_DATE - 60, CURRENT_DATE + 305, 'Thú y Phú Nhuận')`,
      [pets[0].id, pets[1].id],
    );

    // Chi tiêu 6 tháng gần nhất của user1
    for (let m = 5; m >= 0; m--) {
      for (const [cat, amount, note, petIdx] of [
        ['food', 450000 + m * 10000, 'Hạt Royal Canin 2kg', 0],
        ['food', 200000, 'Pate cho mèo', 1],
        ['grooming', m % 2 ? 250000 : 0, 'Tắm spa', 0],
        ['accessory', m === 2 ? 320000 : 0, 'Vòng cổ + dây dắt', 0],
        ['medicine', m === 4 ? 150000 : 0, 'Thuốc nhỏ gáy trị ve', 1],
      ]) {
        if (amount === 0) continue;
        await client.query(
          `INSERT INTO expenses (owner_id, pet_id, category, amount, spent_on, note)
           VALUES ($1, $2, $3, $4, (date_trunc('month', CURRENT_DATE) - make_interval(months => $5) + interval '4 days')::date, $6)`,
          [user1, pets[petIdx].id, cat, amount, m, note],
        );
      }
    }

    // Phòng khám + bác sĩ + lịch làm việc + dịch vụ
    const clinicIds = [];
    for (const [i, [name, address, lat, lng]] of CLINICS.entries()) {
      const owner = await insertUser(`clinic${i + 1}@petcare.vn`, `Chủ ${name}`, 'clinic', `09110000${String(i).padStart(2, '0')}`);
      const { rows } = await client.query(
        `INSERT INTO clinics (owner_id, name, address, phone, description, lat, lng, status)
         VALUES ($1,$2,$3,$4,$5,$6,$7,'approved') RETURNING id`,
        [owner, name, address, `02838${String(100000 + i * 1111).slice(0, 6)}`,
          'Khám chữa bệnh, tiêm phòng, spa cho chó mèo. Đội ngũ bác sĩ giàu kinh nghiệm.', lat, lng],
      );
      const clinicId = rows[0].id;
      clinicIds.push(clinicId);

      for (let k = 0; k < 2; k++) {
        const d = await client.query(
          `INSERT INTO doctors (clinic_id, name, specialty) VALUES ($1,$2,$3) RETURNING id`,
          [clinicId, DOCTOR_NAMES[(i * 2 + k) % DOCTOR_NAMES.length], k === 0 ? 'Nội khoa' : 'Ngoại khoa'],
        );
        for (const [wd, s, e] of SHIFTS) {
          await client.query(
            `INSERT INTO doctor_schedules (doctor_id, weekday, start_time, end_time) VALUES ($1,$2,$3,$4)`,
            [d.rows[0].id, wd, s, e],
          );
        }
      }
      for (const [sname, price, dur] of SERVICES) {
        await client.query(
          `INSERT INTO services (clinic_id, name, price, duration_min) VALUES ($1,$2,$3,$4)`,
          [clinicId, sname, price, dur],
        );
      }
    }

    // Lịch hẹn quá khứ (đã hoàn thành) cho phòng khám 1 → có dữ liệu thống kê & đánh giá
    const svc = await client.query(`SELECT id, name, price, duration_min FROM services WHERE clinic_id = $1`, [clinicIds[0]]);
    const doc = await client.query(`SELECT id FROM doctors WHERE clinic_id = $1 ORDER BY id`, [clinicIds[0]]);
    const comments = ['Bác sĩ rất tận tình', 'Phòng khám sạch sẽ', 'Giá hợp lý', 'Phục vụ nhanh', null];
    for (let dayAgo = 28; dayAgo >= 1; dayAgo--) {
      const n = (dayAgo * 7) % 4; // 0..3 lịch mỗi ngày
      for (let j = 0; j < n; j++) {
        const s = svc.rows[(dayAgo + j) % svc.rows.length];
        const pet = pets[(dayAgo + j) % pets.length];
        const status = (dayAgo + j) % 6 === 0 ? 'CANCELLED' : 'COMPLETED';
        const { rows } = await client.query(
          `INSERT INTO appointments (user_id, pet_id, clinic_id, doctor_id, service_id, service_name, price, during, status)
           VALUES ($1,$2,$3,$4,$5,$6,$7,
                   tstzrange(date_trunc('day', now() AT TIME ZONE 'Asia/Ho_Chi_Minh') AT TIME ZONE 'Asia/Ho_Chi_Minh'
                               - make_interval(days => $8) + make_interval(hours => 8 + $9 * 2),
                             date_trunc('day', now() AT TIME ZONE 'Asia/Ho_Chi_Minh') AT TIME ZONE 'Asia/Ho_Chi_Minh'
                               - make_interval(days => $8) + make_interval(hours => 8 + $9 * 2, mins => $10), '[)'),
                   $11) RETURNING id`,
          [pet.owner, pet.id, clinicIds[0], doc.rows[j % 2].id, s.id, s.name, s.price, dayAgo, j, s.duration_min, status],
        );
        if (status === 'COMPLETED' && (dayAgo + j) % 3 === 0) {
          await client.query(
            `INSERT INTO reviews (appointment_id, clinic_id, user_id, rating, comment) VALUES ($1,$2,$3,$4,$5)`,
            [rows[0].id, clinicIds[0], pet.owner, 4 + ((dayAgo + j) % 2), comments[(dayAgo + j) % comments.length]],
          );
        }
      }
    }
    await client.query(
      `UPDATE clinics c SET rating_avg = COALESCE(r.avg, 0), rating_count = COALESCE(r.cnt, 0)
         FROM (SELECT clinic_id, ROUND(avg(rating), 2) AS avg, count(*) AS cnt FROM reviews GROUP BY clinic_id) r
        WHERE r.clinic_id = c.id`,
    );

    await client.query('COMMIT');
    console.log('✅ Seed xong. Mật khẩu mọi tài khoản: 123456');
    console.log('   admin@petcare.vn · user@petcare.vn · user2@petcare.vn · clinic1..10@petcare.vn');
  } catch (err) {
    await client.query('ROLLBACK').catch(() => {});
    console.error('❌ Seed lỗi:', err);
    process.exitCode = 1;
  } finally {
    client.release();
    await pool.end();
  }
}

main();
