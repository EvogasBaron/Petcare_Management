require('dotenv').config();

function required(name, fallback) {
  const v = process.env[name] ?? fallback;
  if (v === undefined) throw new Error(`Thiếu biến môi trường ${name}`);
  return v;
}

module.exports = {
  port: Number(process.env.PORT || 3000),
  databaseUrl: required('DATABASE_URL', 'postgres://petcare:petcare@localhost:5432/petcare'),
  jwtSecret: required('JWT_SECRET', 'dev-secret-change-me'),
  jwtExpiresIn: process.env.JWT_EXPIRES_IN || '7d',
  publicBaseUrl: process.env.PUBLIC_BASE_URL || '', // vd http://20.1.2.3:3000 (để ghép URL ảnh)
  uploadDir: process.env.UPLOAD_DIR || require('path').join(__dirname, '..', 'uploads'),
  booking: {
    stepMin: Number(process.env.SLOT_STEP_MIN || 15),
    minLeadMin: Number(process.env.SLOT_MIN_LEAD_MIN || 30),
    maxDaysAhead: Number(process.env.BOOKING_MAX_DAYS_AHEAD || 30),
  },
};
