const cron = require('node-cron');
const { expireStale } = require('../booking/bookingService');

function startJobs() {
  // Mỗi 5 phút: hủy các lịch PENDING đã quá giờ hẹn mà phòng khám chưa xác nhận
  cron.schedule('*/5 * * * *', async () => {
    try {
      const n = await expireStale();
      if (n > 0) console.log(`[cron] Đã tự hủy ${n} lịch hẹn quá hạn`);
    } catch (err) {
      console.error('[cron] expireStale lỗi:', err.message);
    }
  });
}

module.exports = { startJobs };
