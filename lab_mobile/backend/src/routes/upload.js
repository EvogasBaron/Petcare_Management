/** Upload ảnh (avatar, ảnh thú cưng, ảnh nhật ký, ảnh chat). Trả về URL tĩnh. */
const express = require('express');
const fs = require('fs');
const path = require('path');
const crypto = require('crypto');
const multer = require('multer');
const config = require('../config');
const { requireAuth } = require('../middleware/auth');
const { HttpError } = require('../utils/httpError');

fs.mkdirSync(config.uploadDir, { recursive: true });

const ALLOWED = { 'image/jpeg': '.jpg', 'image/png': '.png', 'image/webp': '.webp' };

const upload = multer({
  storage: multer.diskStorage({
    destination: config.uploadDir,
    // Tên file ngẫu nhiên → không đoán được, không ghi đè, không path traversal
    filename: (_req, file, cb) => cb(null, crypto.randomUUID() + ALLOWED[file.mimetype]),
  }),
  limits: { fileSize: 5 * 1024 * 1024, files: 1 },
  fileFilter: (_req, file, cb) =>
    ALLOWED[file.mimetype] ? cb(null, true) : cb(new HttpError(400, 'Chỉ chấp nhận ảnh JPG/PNG/WEBP')),
});

/** Kiểm tra "magic bytes" để chắc chắn file thật sự là ảnh (không tin Content-Type từ client) */
function looksLikeImage(filePath) {
  const buf = Buffer.alloc(12);
  const fd = fs.openSync(filePath, 'r');
  fs.readSync(fd, buf, 0, 12, 0);
  fs.closeSync(fd);
  const jpg = buf[0] === 0xff && buf[1] === 0xd8 && buf[2] === 0xff;
  const png = buf.subarray(0, 8).equals(Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]));
  const webp = buf.subarray(0, 4).toString() === 'RIFF' && buf.subarray(8, 12).toString() === 'WEBP';
  return jpg || png || webp;
}

const router = express.Router();

router.post('/', requireAuth, upload.single('file'), (req, res) => {
  if (!req.file) throw new HttpError(400, 'Thiếu file (field "file")');
  if (!looksLikeImage(req.file.path)) {
    fs.unlinkSync(req.file.path);
    throw new HttpError(400, 'File không phải ảnh hợp lệ');
  }
  const relative = `/uploads/${path.basename(req.file.path)}`;
  const base = config.publicBaseUrl || `${req.protocol}://${req.get('host')}`;
  res.status(201).json({ url: base + relative, path: relative });
});

module.exports = router;
