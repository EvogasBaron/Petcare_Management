/**
 * Realtime bằng Socket.IO.
 *  - Xác thực JWT ngay lúc bắt tay (handshake.auth.token)
 *  - Mỗi người dùng vào phòng "user:<id>", tài khoản phòng khám vào thêm "clinic:<id>"
 *  - Sự kiện client → server:  message:send { conversationId, body?, imageUrl? }  (có ack)
 *                              typing { conversationId }
 *  - Sự kiện server → client:  message:new, appointment:updated, typing
 */
const { Server } = require('socket.io');
const { verifyToken } = require('../middleware/auth');
const { query } = require('../db');
const events = require('../events');
const { saveMessage, loadConversationFor } = require('../routes/chat');

function initSocket(httpServer) {
  const io = new Server(httpServer, { cors: { origin: '*' } });

  io.use(async (socket, next) => {
    try {
      const payload = verifyToken(socket.handshake.auth?.token || socket.handshake.query?.token);
      const { rows } = await query(
        `SELECT u.id, u.role, u.is_locked, c.id AS clinic_id
           FROM users u LEFT JOIN clinics c ON c.owner_id = u.id WHERE u.id = $1`,
        [payload.sub],
      );
      if (!rows[0] || rows[0].is_locked) return next(new Error('unauthorized'));
      socket.user = rows[0];
      next();
    } catch {
      next(new Error('unauthorized'));
    }
  });

  io.on('connection', (socket) => {
    const { user } = socket;
    socket.join(`user:${user.id}`);
    if (user.clinic_id) socket.join(`clinic:${user.clinic_id}`);

    socket.on('message:send', async (payload, ack) => {
      try {
        const message = await saveMessage(user, Number(payload?.conversationId), {
          body: typeof payload?.body === 'string' ? payload.body.trim().slice(0, 2000) : undefined,
          imageUrl: typeof payload?.imageUrl === 'string' ? payload.imageUrl.slice(0, 500) : undefined,
        });
        ack?.({ ok: true, message });
      } catch (err) {
        ack?.({ ok: false, error: err.message });
      }
    });

    socket.on('typing', async (payload) => {
      try {
        const conv = await loadConversationFor(user, Number(payload?.conversationId));
        const target = user.role === 'user' ? `clinic:${conv.clinic_id}` : `user:${conv.user_id}`;
        socket.to(target).emit('typing', { conversationId: conv.id, userId: user.id });
      } catch {
        /* bỏ qua */
      }
    });
  });

  // Phát tin nhắn mới tới cả 2 phía
  events.on('message:new', ({ conversation, message }) => {
    io.to(`user:${conversation.user_id}`)
      .to(`clinic:${conversation.clinic_id}`)
      .emit('message:new', { ...message, conversation_id: conversation.id });
  });

  // Lịch hẹn đổi trạng thái → báo cho người đặt và phòng khám
  events.on('appointment:changed', (appt) => {
    if (!appt) return;
    io.to(`user:${appt.user_id}`).to(`clinic:${appt.clinic_id}`).emit('appointment:updated', appt);
  });

  return io;
}

module.exports = { initSocket };
