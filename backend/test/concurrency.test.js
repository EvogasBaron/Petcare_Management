/**
 * TEST TÍCH HỢP ĐỒNG THỜI cho ★1 – cần PostgreSQL đã seed.
 * Chạy:  INTEGRATION=1 DATABASE_URL=postgres://... node --test test/concurrency.test.js
 *
 * Bắn 20 request đặt CÙNG một slot của CÙNG một bác sĩ cùng lúc
 * → kỳ vọng đúng 1 request thành công (201), 19 request nhận 409.
 */
const test = require('node:test');
const assert = require('node:assert/strict');
const http = require('http');

const skip = process.env.INTEGRATION !== '1' && 'đặt INTEGRATION=1 để chạy (cần CSDL)';

test('20 request đặt cùng một slot → chỉ 1 thành công', { skip }, async () => {
  process.env.NODE_ENV = 'test';
  const app = require('../src/app');
  const { pool } = require('../src/db');
  const server = http.createServer(app).listen(0);
  const base = `http://127.0.0.1:${server.address().port}/api`;

  const call = async (method, path, body, token, headers = {}) => {
    const res = await fetch(base + path, {
      method,
      headers: { 'Content-Type': 'application/json', ...(token && { Authorization: `Bearer ${token}` }), ...headers },
      body: body && JSON.stringify(body),
    });
    return { status: res.status, body: await res.json().catch(() => null) };
  };

  try {
    const login = await call('POST', '/auth/login', { email: 'user@petcare.vn', password: '123456' });
    assert.equal(login.status, 200, 'cần chạy npm run db:seed trước');
    const token = login.body.token;
    const pets = await call('GET', '/pets', null, token);
    const clinic = await call('GET', '/clinics/1');
    const service = clinic.body.services[0];
    const doctor = clinic.body.doctors[0];

    // tìm ngày gần nhất còn slot
    let slot;
    for (let i = 1; i <= 7 && !slot; i++) {
      const date = new Date(Date.now() + i * 86400000 + 7 * 3600000).toISOString().slice(0, 10);
      const r = await call('GET', `/clinics/1/slots?serviceId=${service.id}&doctorId=${doctor.id}&date=${date}`);
      slot = r.body.slots?.[0];
    }
    assert.ok(slot, 'không tìm được slot trống');

    const results = await Promise.all(
      Array.from({ length: 20 }, (_, i) =>
        call(
          'POST',
          '/appointments',
          { petId: pets.body[0].id, clinicId: 1, serviceId: service.id, doctorId: doctor.id, startAt: slot.start_at },
          token,
          { 'Idempotency-Key': `concurrency-${Date.now()}-${i}` },
        ),
      ),
    );
    const created = results.filter((r) => r.status === 201);
    const conflicts = results.filter((r) => r.status === 409);
    console.log(`201: ${created.length}, 409: ${conflicts.length}`);
    assert.equal(created.length, 1);
    assert.equal(conflicts.length, 19);

    // dọn dẹp: hủy lịch vừa tạo
    await call('PATCH', `/appointments/${created[0].body.id}/status`, { status: 'CANCELLED' }, token);
  } finally {
    server.close();
    await pool.end();
  }
});
