const { Pool, types } = require('pg');
const config = require('./config');

// DATE (OID 1082) → giữ nguyên chuỗi "YYYY-MM-DD", tránh lệch ngày do múi giờ
types.setTypeParser(1082, (v) => v);
// NUMERIC (OID 1700) → number (giá tiền, cân nặng, điểm đánh giá)
types.setTypeParser(1700, (v) => (v === null ? null : Number(v)));
// BIGINT (OID 20) → number (id không vượt quá 2^53)
types.setTypeParser(20, (v) => (v === null ? null : Number(v)));

const pool = new Pool({ connectionString: config.databaseUrl, max: 20 });

/** Chạy một câu SQL đơn lẻ **/
function query(text, params) {
  return pool.query(text, params);
}

/**
 * Chạy fn(client) trong một transaction.
 * Lỗi → ROLLBACK và ném lại lỗi; thành công → COMMIT.
 */
async function withTransaction(fn) {
  const client = await pool.connect();
  try {
    await client.query('BEGIN');
    const result = await fn(client);
    await client.query('COMMIT');
    return result;
  } catch (err) {
    await client.query('ROLLBACK').catch(() => {});
    throw err;
  } finally {
    client.release();
  }
}

module.exports = { pool, query, withTransaction };
