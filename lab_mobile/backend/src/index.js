const http = require('http');
const config = require('./config');
const app = require('./app');
const { initSocket } = require('./socket');
const { startJobs } = require('./jobs');

const server = http.createServer(app);
initSocket(server);
startJobs();

server.listen(config.port, '0.0.0.0', () => {
  console.log(`PetCare API đang chạy tại http://0.0.0.0:${config.port}`);
});
