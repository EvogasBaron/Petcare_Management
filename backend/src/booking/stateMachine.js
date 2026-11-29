/**
 * Máy trạng thái của lịch hẹn.
 *
 *  PENDING ──clinic xác nhận──► CONFIRMED ──clinic hoàn thành──► COMPLETED
 *     │  └──clinic từ chối──► REJECTED          │
 *     └──user/clinic/system hủy──► CANCELLED ◄──┘ (user chỉ được hủy trước giờ hẹn ≥ 2h)
 */
const { HttpError } = require('../utils/httpError');

const STATUS = Object.freeze({
  PENDING: 'PENDING',
  CONFIRMED: 'CONFIRMED',
  REJECTED: 'REJECTED',
  CANCELLED: 'CANCELLED',
  COMPLETED: 'COMPLETED',
});

/** Trạng thái còn "giữ chỗ" (tham gia ràng buộc chống trùng) */
const ACTIVE_STATUSES = [STATUS.PENDING, STATUS.CONFIRMED];

const USER_CANCEL_MIN_HOURS = 2;

/**
 * from → to → danh sách vai trò được phép + điều kiện bổ sung (guard)
 * guard(ctx) trả về chuỗi lỗi nếu không thỏa, ngược lại trả về null.
 */
const TRANSITIONS = {
  PENDING: {
    CONFIRMED: { roles: ['clinic'] },
    REJECTED: { roles: ['clinic'] },
    CANCELLED: { roles: ['user', 'clinic', 'system'] },
  },
  CONFIRMED: {
    COMPLETED: {
      roles: ['clinic'],
      guard: ({ startAt, now }) => (now < startAt ? 'Chưa đến giờ hẹn, không thể hoàn thành' : null),
    },
    CANCELLED: {
      roles: ['user', 'clinic', 'system'],
      guard: ({ role, startAt, now }) =>
        role === 'user' && startAt - now < USER_CANCEL_MIN_HOURS * 3600 * 1000
          ? `Chỉ được hủy trước giờ hẹn ít nhất ${USER_CANCEL_MIN_HOURS} giờ`
          : null,
    },
  },
  REJECTED: {},
  CANCELLED: {},
  COMPLETED: {},
};

/** Ném HttpError nếu chuyển trạng thái không hợp lệ */
function assertTransition(from, to, ctx) {
  const rule = TRANSITIONS[from]?.[to];
  if (!rule) {
    throw new HttpError(409, `Không thể chuyển lịch hẹn từ ${from} sang ${to}`);
  }
  if (!rule.roles.includes(ctx.role)) {
    throw new HttpError(403, `Vai trò ${ctx.role} không được chuyển ${from} → ${to}`);
  }
  const err = rule.guard?.(ctx);
  if (err) throw new HttpError(409, err);
}

function allowedNextStatuses(from, role) {
  return Object.entries(TRANSITIONS[from] || {})
    .filter(([, rule]) => rule.roles.includes(role))
    .map(([to]) => to);
}

module.exports = { STATUS, ACTIVE_STATUSES, TRANSITIONS, assertTransition, allowedNextStatuses };
