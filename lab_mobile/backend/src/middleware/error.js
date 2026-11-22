const { HttpError } = require('../utils/httpError');

function notFound(req, _res, next) {
  next(new HttpError(404, `Không tìm thấy ${req.method} ${req.originalUrl}`));
}

// eslint-disable-next-line no-unused-vars
function errorHandler(err, _req, res, _next) {
  if (err instanceof HttpError) {
    return res.status(err.status).json({ error: err.message, details: err.details });
  }
  // Lỗi multer (file quá lớn, sai định dạng...)
  if (err.name === 'MulterError') {
    return res.status(400).json({ error: `Lỗi upload: ${err.message}` });
  }
  // Lỗi ràng buộc PostgreSQL
  if (err.code === '23505') return res.status(409).json({ error: 'Dữ liệu đã tồn tại' });
  if (err.code === '23503') return res.status(400).json({ error: 'Dữ liệu tham chiếu không tồn tại' });
  if (err.code === '22P02') return res.status(400).json({ error: 'Định dạng dữ liệu không hợp lệ' });
  if (err.type === 'entity.parse.failed') return res.status(400).json({ error: 'JSON không hợp lệ' });

  console.error(err);
  res.status(500).json({ error: 'Lỗi máy chủ' });
}

module.exports = { notFound, errorHandler };
