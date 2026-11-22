/**
 * Chat User ↔ Phòng khám.
 * REST: tải danh sách hội thoại + lịch sử tin nhắn (phân trang theo id).
 * Gửi tin realtime qua Socket.IO (src/socket/index.js); REST POST dùng khi socket mất kết nối.
 */
const express = require('express');
const { z } = require('zod');
const { query } = require('../db');
const { requireAuth, requireRole } = require('../middleware/auth');
const { validate } = require('../middleware/validate');
const { HttpError } = require('../utils/httpError');
const events = require('../events');

const router = express.Router();
router.use(requireAuth, requireRole('user', 'clinic'));

const id = z.coerce.number().int().positive();

/** Kiểm tra người dùng hiện tại có thuộc hội thoại không */
async function loadConversationFor(user, conversationId) {
  const { rows } = await query('SELECT * FROM conversations WHERE id = $1', [conversationId]);
  const conv = rows[0];
  const member =
    conv &&
    ((user.role === 'user' && conv.user_id === user.id) ||
      (user.role === 'clinic' && conv.clinic_id === user.clinic_id));
  if (!member) throw new HttpError(404, 'Không tìm thấy cuộc trò chuyện');
  return conv;
}

/** Lưu tin nhắn + cập nhật hội thoại; dùng chung cho REST và Socket */
async function saveMessage(user, conversationId, { body, imageUrl }) {
  const conv = await loadConversationFor(user, conversationId);
  if (!body && !imageUrl) throw new HttpError(400, 'Tin nhắn trống');
  const { rows } = await query(
    `INSERT INTO messages (conversation_id, sender_id, body, image_url)
     VALUES ($1, $2, $3, $4) RETURNING *`,
    [conv.id, user.id, body || null, imageUrl || null],
  );
  await query(
    'UPDATE conversations SET last_message = $2, last_message_at = now() WHERE id = $1',
    [conv.id, body || '[Hình ảnh]'],
  );
  const message = rows[0];
  events.emit('message:new', { conversation: conv, message });
  return message;
}

router.get('/conversations', async (req, res) => {
  const isUser = req.user.role === 'user';
  const { rows } = await query(
    `SELECT cv.id, cv.user_id, cv.clinic_id, cv.last_message, cv.last_message_at,
            c.name AS clinic_name, c.image_url AS clinic_image_url,
            u.full_name AS user_name, u.avatar_url AS user_avatar_url,
            (SELECT count(*)::int FROM messages m
              WHERE m.conversation_id = cv.id AND m.sender_id <> $1 AND m.read_at IS NULL) AS unread_count
       FROM conversations cv
       JOIN clinics c ON c.id = cv.clinic_id
       JOIN users u   ON u.id = cv.user_id
      WHERE ${isUser ? 'cv.user_id = $2' : 'cv.clinic_id = $2'}
      ORDER BY cv.last_message_at DESC NULLS LAST`,
    [req.user.id, isUser ? req.user.id : req.user.clinic_id],
  );
  res.json(rows);
});

// Người dùng mở chat với một phòng khám (tạo nếu chưa có)
router.post('/conversations', requireRole('user'), validate(z.object({ clinicId: id })), async (req, res) => {
  const { rows } = await query(
    `INSERT INTO conversations (user_id, clinic_id) VALUES ($1, $2)
     ON CONFLICT (user_id, clinic_id) DO UPDATE SET user_id = EXCLUDED.user_id
     RETURNING *`,
    [req.user.id, req.valid.body.clinicId],
  );
  res.json(rows[0]);
});

// Lịch sử: ?before=<messageId>&limit=30 (mới nhất trước)
router.get(
  '/conversations/:id/messages',
  validate(
    z.object({ before: id.optional(), limit: z.coerce.number().int().min(1).max(100).default(30) }),
    'query',
  ),
  async (req, res) => {
    const conv = await loadConversationFor(req.user, id.parse(req.params.id));
    const { before, limit } = req.valid.query;
    const { rows } = await query(
      `SELECT * FROM messages WHERE conversation_id = $1 AND ($2::bigint IS NULL OR id < $2)
        ORDER BY id DESC LIMIT $3`,
      [conv.id, before ?? null, limit],
    );
    res.json(rows);
  },
);

router.post(
  '/conversations/:id/messages',
  validate(z.object({ body: z.string().trim().max(2000).optional(), imageUrl: z.string().max(500).optional() })),
  async (req, res) => {
    res.status(201).json(await saveMessage(req.user, id.parse(req.params.id), req.valid.body));
  },
);

router.post('/conversations/:id/read', async (req, res) => {
  const conv = await loadConversationFor(req.user, id.parse(req.params.id));
  await query(
    'UPDATE messages SET read_at = now() WHERE conversation_id = $1 AND sender_id <> $2 AND read_at IS NULL',
    [conv.id, req.user.id],
  );
  res.json({ ok: true });
});

module.exports = { router, saveMessage, loadConversationFor };
