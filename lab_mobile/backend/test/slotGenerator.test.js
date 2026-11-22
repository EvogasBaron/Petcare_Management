const test = require('node:test');
const assert = require('node:assert/strict');
const { generateSlots, localDayStart } = require('../src/booking/slotGenerator');

const VN = 420; // UTC+7
// 2026-11-20 là Thứ 6 (weekday 5)
const DATE = '2026-11-20';
const { startMs: DAY0 } = localDayStart(DATE, VN);
const at = (hhmm) => {
  const [h, m] = hhmm.split(':').map(Number);
  return DAY0 + (h * 60 + m) * 60000;
};
const fmt = (slots) =>
  slots.map((s) => {
    const mins = (s.start - DAY0) / 60000;
    return `${String(Math.floor(mins / 60)).padStart(2, '0')}:${String(mins % 60).padStart(2, '0')}`;
  });

const SCHEDULE = [
  { weekday: 5, start_time: '08:00', end_time: '10:00' },
  { weekday: 5, start_time: '13:30:00', end_time: '15:00:00' },
  { weekday: 6, start_time: '08:00', end_time: '12:00' }, // thứ 7 – không được dùng
];
const LONG_AGO = Date.UTC(2026, 0, 1);

test('localDayStart: 00:00 giờ VN = 17:00 UTC hôm trước, đúng thứ', () => {
  const { startMs, weekday } = localDayStart(DATE, VN);
  assert.equal(new Date(startMs).toISOString(), '2026-11-19T17:00:00.000Z');
  assert.equal(weekday, 5);
});

test('localDayStart: từ chối ngày không tồn tại', () => {
  assert.throws(() => localDayStart('2026-02-30', VN));
  assert.throws(() => localDayStart('20-11-2026', VN));
});

test('sinh slot 30 phút, bước 15 phút, 2 ca', () => {
  const slots = generateSlots({ date: DATE, utcOffsetMin: VN, schedules: SCHEDULE, durationMin: 30, now: LONG_AGO });
  assert.deepEqual(fmt(slots), [
    '08:00', '08:15', '08:30', '08:45', '09:00', '09:15', '09:30',
    '13:30', '13:45', '14:00', '14:15', '14:30',
  ]);
});

test('slot không vượt quá giờ kết thúc ca', () => {
  const slots = generateSlots({ date: DATE, utcOffsetMin: VN, schedules: SCHEDULE, durationMin: 60, now: LONG_AGO });
  assert.deepEqual(fmt(slots), ['08:00', '08:15', '08:30', '08:45', '09:00', '13:30', '13:45', '14:00']);
});

test('trừ lịch đã đặt: không slot nào chồng lên 08:30-09:00', () => {
  const busy = [{ start: at('08:30'), end: at('09:00') }];
  const slots = generateSlots({ date: DATE, utcOffsetMin: VN, schedules: SCHEDULE, busy, durationMin: 30, now: LONG_AGO });
  assert.deepEqual(fmt(slots).slice(0, 4), ['08:00', '09:00', '09:15', '09:30']);
  for (const s of slots) assert.ok(!(s.start < busy[0].end && busy[0].start < s.end));
});

test('lịch bận lệch phút (08:10-08:40) → slot sau được làm tròn lên 08:45', () => {
  const busy = [{ start: at('08:10'), end: at('08:40') }];
  const slots = generateSlots({ date: DATE, utcOffsetMin: VN, schedules: SCHEDULE, busy, durationMin: 30, now: LONG_AGO });
  assert.deepEqual(fmt(slots).slice(0, 2), ['08:45', '09:00']);
});

test('ngày nghỉ cả ngày → không có slot', () => {
  const busy = [{ start: DAY0, end: DAY0 + 24 * 3600000 }];
  assert.deepEqual(generateSlots({ date: DATE, utcOffsetMin: VN, schedules: SCHEDULE, busy, durationMin: 15, now: LONG_AGO }), []);
});

test('ngày không có ca làm việc → không có slot', () => {
  assert.deepEqual(generateSlots({ date: '2026-11-22', utcOffsetMin: VN, schedules: SCHEDULE, durationMin: 15, now: LONG_AGO }), []);
});

test('bỏ slot quá khứ và slot cách hiện tại < 30 phút', () => {
  const now = at('08:50'); // sớm nhất 09:20 → làm tròn 09:30
  const slots = generateSlots({ date: DATE, utcOffsetMin: VN, schedules: SCHEDULE, durationMin: 30, now });
  assert.equal(fmt(slots)[0], '09:30');
});

test('tham số không hợp lệ', () => {
  assert.throws(() => generateSlots({ date: DATE, utcOffsetMin: VN, schedules: SCHEDULE, durationMin: 0 }));
});
