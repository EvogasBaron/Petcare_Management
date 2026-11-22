/**
 * Sinh danh sách KHUNG GIỜ TRỐNG của một bác sĩ trong một ngày.
 *
 * Các bước:
 *   1. Ca làm việc của thứ(D) → khoảng thời gian tuyệt đối (theo múi giờ phòng khám)  = W
 *   2. Busy = lịch đã đặt ∪ ngày nghỉ   → gộp khoảng
 *   3. Free = W \ Busy                    → trừ khoảng (hai con trỏ)
 *   4. Trong mỗi khoảng Free [s, e): sinh slot t (làm tròn lên bội số step) sao cho t + duration ≤ e
 *   5. Loại slot đã qua hoặc quá sát giờ hiện tại (minLeadMin)
 */
const { mergeIntervals, subtractIntervals } = require('./intervals');

const MINUTE = 60 * 1000;

/** "08:30" hoặc "08:30:00" → số phút tính từ 00:00 */
function parseTimeToMinutes(t) {
  const [h, m] = String(t).split(':').map(Number);
  if (Number.isNaN(h) || Number.isNaN(m) || h < 0 || h > 24 || m < 0 || m > 59) {
    throw new Error(`Giờ không hợp lệ: ${t}`);
  }
  return h * 60 + m;
}

/**
 * "2026-11-20" + độ lệch múi giờ → mốc 00:00 ngày đó (giờ địa phương) dưới dạng UTC ms,
 * kèm thứ trong tuần (0 = Chủ nhật).
 */
function localDayStart(dateStr, utcOffsetMin) {
  const m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(dateStr);
  if (!m) throw new Error(`Ngày không hợp lệ: ${dateStr}`);
  const utcMidnight = Date.UTC(+m[1], +m[2] - 1, +m[3]);
  const check = new Date(utcMidnight);
  if (check.getUTCDate() !== +m[3]) throw new Error(`Ngày không tồn tại: ${dateStr}`);
  return {
    startMs: utcMidnight - utcOffsetMin * MINUTE,
    weekday: check.getUTCDay(),
  };
}

/** Các ca làm việc của ngày → danh sách khoảng tuyệt đối */
function workingIntervalsForDay(schedules, dateStr, utcOffsetMin) {
  const { startMs, weekday } = localDayStart(dateStr, utcOffsetMin);
  const intervals = schedules
    .filter((s) => Number(s.weekday) === weekday)
    .map((s) => ({
      start: startMs + parseTimeToMinutes(s.start_time) * MINUTE,
      end: startMs + parseTimeToMinutes(s.end_time) * MINUTE,
    }));
  return { dayStartMs: startMs, intervals: mergeIntervals(intervals) };
}

/**
 * @param {object}   p
 * @param {string}   p.date          "YYYY-MM-DD" (theo giờ địa phương của phòng khám)
 * @param {number}   p.utcOffsetMin  vd 420 cho UTC+7
 * @param {Array}    p.schedules     [{ weekday, start_time, end_time }]
 * @param {Array}    p.busy          [{ start, end }] (ms) – lịch đã đặt + ngày nghỉ
 * @param {number}   p.durationMin   thời lượng dịch vụ
 * @param {number}  [p.stepMin=15]   bước nhảy giữa các slot
 * @param {number}  [p.now]          thời điểm hiện tại (ms) – truyền vào để dễ test
 * @param {number}  [p.minLeadMin=30] phải đặt trước ít nhất bao nhiêu phút
 * @returns {Array<{start:number,end:number}>}
 */
function generateSlots({
  date,
  utcOffsetMin,
  schedules,
  busy = [],
  durationMin,
  stepMin = 15,
  now = Date.now(),
  minLeadMin = 30,
}) {
  if (!(durationMin > 0)) throw new Error('durationMin phải > 0');
  if (!(stepMin > 0)) throw new Error('stepMin phải > 0');

  const { dayStartMs, intervals: work } = workingIntervalsForDay(schedules, date, utcOffsetMin);
  const free = subtractIntervals(work, busy);

  const step = stepMin * MINUTE;
  const duration = durationMin * MINUTE;
  const earliest = now + minLeadMin * MINUTE;
  const slots = [];

  for (const { start, end } of free) {
    const from = Math.max(start, earliest);
    // làm tròn lên bội số của step tính từ 00:00 → slot luôn "đẹp" (08:00, 08:15, ...)
    let t = dayStartMs + Math.ceil((from - dayStartMs) / step) * step;
    while (t + duration <= end) {
      slots.push({ start: t, end: t + duration });
      t += step;
    }
  }
  return slots;
}

module.exports = { generateSlots, workingIntervalsForDay, localDayStart, parseTimeToMinutes, MINUTE };
