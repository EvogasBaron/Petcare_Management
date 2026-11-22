const express = require('express');
const cors = require('cors');
const config = require('./config');
const { query } = require('./db');
const { notFound, errorHandler } = require('./middleware/error');

const app = express();
app.set('trust proxy', true);
app.use(cors());
app.use(express.json({ limit: '1mb' }));

// Log ngắn gọn mỗi request
app.use((req, res, next) => {
  const t = Date.now();
  res.on('finish', () => {
    if (process.env.NODE_ENV !== 'test') {
      console.log(`${req.method} ${req.originalUrl} ${res.statusCode} ${Date.now() - t}ms`);
    }
  });
  next();
});

app.get('/api/health', async (_req, res) => {
  await query('SELECT 1');
  res.json({ ok: true, time: new Date().toISOString() });
});

app.use('/uploads', express.static(config.uploadDir, { maxAge: '7d', index: false }));

app.use('/api/auth', require('./routes/auth'));
app.use('/api/users', require('./routes/users'));
app.use('/api/pets', require('./routes/pets'));
app.use('/api/clinics', require('./routes/clinics'));
app.use('/api/partner', require('./routes/partner'));
app.use('/api/appointments', require('./routes/appointments'));
app.use('/api/chat', require('./routes/chat').router);
app.use('/api/stats', require('./routes/stats'));
app.use('/api/admin', require('./routes/admin'));
app.use('/api/upload', require('./routes/upload'));
app.use('/api/expenses', require('./routes/expenses'));
app.use('/api/home', require('./routes/home'));

app.use(notFound);
app.use(errorHandler);

module.exports = app;
