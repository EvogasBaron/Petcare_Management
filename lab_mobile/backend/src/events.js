// Bus sự kiện nội bộ: tầng nghiệp vụ phát sự kiện, tầng socket lắng nghe để đẩy realtime.
const { EventEmitter } = require('events');

module.exports = new EventEmitter();
