const jwt = require('jsonwebtoken');
const config = require('../config');
const { query } = require('../db');
const { HttpError } = require('../utils/httpError');

function signToken(user) {
  return jwt.sign({ sub: user.id, role: user.role }, config.jwtSecret, {
    expiresIn: config.jwtExpiresIn,
  });
}

function verifyToken(token) {
  try {
    return jwt.verify(token, config.jwtSecret);
  } catch {
    throw new HttpError(401, 'Token không hợp lệ hoặc đã hết hạn');
  }
}

/**
 * Bắt buộc đăng nhập. Header: Authorization: Bearer <jwt>
 * Đọc lại user từ CSDL để chặn tài khoản đã bị khóa ngay lập tức.
 */
async function requireAuth(req, _res, next) {
  const header = req.headers.authorization || '';
  const [scheme, token] = header.split(' ');
  if (scheme !== 'Bearer' || !token) throw new HttpError(401, 'Chưa đăng nhập');

  const payload = verifyToken(token);
  const { rows } = await query(
    `SELECT u.id, u.email, u.full_name, u.role, u.is_locked, c.id AS clinic_id
       FROM users u LEFT JOIN clinics c ON c.owner_id = u.id
      WHERE u.id = $1`,
    [payload.sub],
  );
  const user = rows[0];
  if (!user) throw new HttpError(401, 'Tài khoản không tồn tại');
  if (user.is_locked) throw new HttpError(403, 'Tài khoản đã bị khóa');

  req.user = user;
  next();
}

/** Phân quyền theo vai trò (RBAC). Dùng sau requireAuth. */
function requireRole(...roles) {
  return (req, _res, next) => {
    if (!roles.includes(req.user.role)) {
      throw new HttpError(403, 'Bạn không có quyền thực hiện thao tác này');
    }
    next();
  };
}

/** Dành cho route của phòng khám: bắt buộc tài khoản clinic đã tạo hồ sơ phòng khám */
function requireClinic(req, _res, next) {
  if (req.user.role !== 'clinic') throw new HttpError(403, 'Chỉ dành cho phòng khám');
  if (!req.user.clinic_id) throw new HttpError(409, 'Bạn chưa tạo hồ sơ phòng khám');
  next();
}

module.exports = { signToken, verifyToken, requireAuth, requireRole, requireClinic };
