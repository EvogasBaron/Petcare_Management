const test = require('node:test');
const assert = require('node:assert/strict');
const { mergeIntervals, subtractIntervals, overlaps, isContained } = require('../src/booking/intervals');

const iv = (start, end) => ({ start, end });

test('mergeIntervals: gộp khoảng chồng lấn và nối tiếp', () => {
  assert.deepEqual(mergeIntervals([iv(5, 6), iv(1, 3), iv(2, 5), iv(8, 9)]), [iv(1, 6), iv(8, 9)]);
});

test('mergeIntervals: khoảng nằm trọn trong khoảng khác', () => {
  assert.deepEqual(mergeIntervals([iv(1, 10), iv(2, 3), iv(4, 5)]), [iv(1, 10)]);
});

test('mergeIntervals: bỏ khoảng rỗng, không sửa mảng đầu vào', () => {
  const input = [iv(3, 3), iv(1, 2)];
  assert.deepEqual(mergeIntervals(input), [iv(1, 2)]);
  assert.deepEqual(input, [iv(3, 3), iv(1, 2)]);
});

test('subtractIntervals: ví dụ ca sáng/chiều trừ lịch bận', () => {
  // 8h-12h, 13h-17h trừ 9h-10h và 11h30-14h
  const base = [iv(480, 720), iv(780, 1020)];
  const busy = [iv(540, 600), iv(690, 840)];
  assert.deepEqual(subtractIntervals(base, busy), [iv(480, 540), iv(600, 690), iv(840, 1020)]);
});

test('subtractIntervals: bận phủ kín → rỗng', () => {
  assert.deepEqual(subtractIntervals([iv(0, 10)], [iv(-5, 20)]), []);
});

test('subtractIntervals: không có lịch bận → giữ nguyên', () => {
  assert.deepEqual(subtractIntervals([iv(0, 10), iv(20, 30)], []), [iv(0, 10), iv(20, 30)]);
});

test('subtractIntervals: một khoảng bận cắt qua nhiều khoảng base', () => {
  assert.deepEqual(subtractIntervals([iv(0, 10), iv(20, 30)], [iv(5, 25)]), [iv(0, 5), iv(25, 30)]);
});

test('subtractIntervals: lịch bận chạm biên (nửa mở) không cắt', () => {
  assert.deepEqual(subtractIntervals([iv(10, 20)], [iv(0, 10), iv(20, 30)]), [iv(10, 20)]);
});

test('overlaps / isContained', () => {
  assert.equal(overlaps(iv(0, 10), iv(9, 12)), true);
  assert.equal(overlaps(iv(0, 10), iv(10, 12)), false); // chỉ chạm biên
  assert.equal(isContained(iv(2, 4), [iv(0, 1), iv(1, 5)]), true);
  assert.equal(isContained(iv(2, 6), [iv(0, 5)]), false);
});
