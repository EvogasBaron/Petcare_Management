const test = require('node:test');
const assert = require('node:assert/strict');
const { assertTransition, allowedNextStatuses } = require('../src/booking/stateMachine');

const H = 3600 * 1000;
const now = Date.UTC(2026, 10, 20, 0, 0);

test('clinic xác nhận lịch PENDING', () => {
  assert.doesNotThrow(() => assertTransition('PENDING', 'CONFIRMED', { role: 'clinic', startAt: now + 5 * H, now }));
});

test('user không được tự xác nhận', () => {
  assert.throws(() => assertTransition('PENDING', 'CONFIRMED', { role: 'user', startAt: now + 5 * H, now }), { status: 403 });
});

test('không thể quay lại từ trạng thái kết thúc', () => {
  for (const from of ['COMPLETED', 'CANCELLED', 'REJECTED']) {
    assert.throws(() => assertTransition(from, 'PENDING', { role: 'clinic', startAt: now, now }), { status: 409 });
  }
});

test('user hủy lịch CONFIRMED: được nếu còn ≥ 2 giờ, bị chặn nếu < 2 giờ', () => {
  assert.doesNotThrow(() => assertTransition('CONFIRMED', 'CANCELLED', { role: 'user', startAt: now + 3 * H, now }));
  assert.throws(() => assertTransition('CONFIRMED', 'CANCELLED', { role: 'user', startAt: now + 1 * H, now }), { status: 409 });
  // phòng khám thì vẫn hủy được
  assert.doesNotThrow(() => assertTransition('CONFIRMED', 'CANCELLED', { role: 'clinic', startAt: now + 1 * H, now }));
});

test('chỉ hoàn thành được khi đã tới giờ hẹn', () => {
  assert.throws(() => assertTransition('CONFIRMED', 'COMPLETED', { role: 'clinic', startAt: now + H, now }), { status: 409 });
  assert.doesNotThrow(() => assertTransition('CONFIRMED', 'COMPLETED', { role: 'clinic', startAt: now - H, now }));
});

test('allowedNextStatuses theo vai trò', () => {
  assert.deepEqual(allowedNextStatuses('PENDING', 'clinic').sort(), ['CANCELLED', 'CONFIRMED', 'REJECTED']);
  assert.deepEqual(allowedNextStatuses('PENDING', 'user'), ['CANCELLED']);
  assert.deepEqual(allowedNextStatuses('COMPLETED', 'clinic'), []);
});
