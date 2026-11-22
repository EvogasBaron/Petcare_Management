/** Sổ chi tiêu nuôi thú cưng + tổng hợp theo danh mục / theo tháng (cho biểu đồ) */
const express = require('express');
const { z } = require('zod');
const { query } = require('../db');
const { requireAuth, requireRole } = require('../middleware/auth');
const { validate } = require('../middleware/validate');
const { HttpError } = require('../utils/httpError');

const router = express.Router();
router.use(requireAuth, requireRole('user'));

const id = z.coerce.number().int().positive();
const dateStr = z.string().regex(/^\d{4}-\d{2}-\d{2}$/, 'Định dạng ngày YYYY-MM-DD');
const CATEGORIES = ['food', 'vet', 'accessory', 'grooming', 'medicine', 'other'];

const expenseSchema = z.object({
  petId: id.nullable().optional(),
  category: z.enum(CATEGORIES),
  amount: z.number().int().positive().max(1_000_000_000),
  spentOn: dateStr,
  note: z.string().trim().max(300).nullable().optional(),
});

async function assertOwnPet(userId, petId) {
  if (!petId) return;
  const { rows } = await query('SELECT 1 FROM pets WHERE id = $1 AND owner_id = $2', [petId, userId]);
  if (!rows[0]) throw new HttpError(404, 'Không tìm thấy thú cưng');
}

// GET /api/expenses?from=&to=&petId=&category=
router.get(
  '/',
  validate(
    z.object({ from: dateStr.optional(), to: dateStr.optional(), petId: id.optional(), category: z.enum(CATEGORIES).optional() }),
    'query',
  ),
  async (req, res) => {
    const { from, to, petId, category } = req.valid.query;
    const { rows } = await query(
      `SELECT e.*, p.name AS pet_name FROM expenses e LEFT JOIN pets p ON p.id = e.pet_id
        WHERE e.owner_id = $1
          AND ($2::date IS NULL OR e.spent_on >= $2) AND ($3::date IS NULL OR e.spent_on <= $3)
          AND ($4::bigint IS NULL OR e.pet_id = $4) AND ($5::text IS NULL OR e.category = $5)
        ORDER BY e.spent_on DESC, e.id DESC LIMIT 500`,
      [req.user.id, from ?? null, to ?? null, petId ?? null, category ?? null],
    );
    res.json(rows);
  },
);

// GET /api/expenses/summary?from=2026-06-01&to=2026-11-30[&petId=]
router.get(
  '/summary',
  validate(z.object({ from: dateStr, to: dateStr, petId: id.optional() }), 'query'),
  async (req, res) => {
    const { from, to, petId } = req.valid.query;
    const params = [req.user.id, from, to, petId ?? null];
    const where = `owner_id = $1 AND spent_on BETWEEN $2 AND $3 AND ($4::bigint IS NULL OR pet_id = $4)`;
    const [total, byCategory, byMonth] = await Promise.all([
      query(`SELECT COALESCE(sum(amount), 0)::bigint AS total, count(*)::int AS count FROM expenses WHERE ${where}`, params),
      query(
        `SELECT category, sum(amount)::bigint AS amount FROM expenses WHERE ${where}
          GROUP BY category ORDER BY amount DESC`,
        params,
      ),
      query(
        `SELECT to_char(m, 'YYYY-MM') AS month, COALESCE(sum(e.amount), 0)::bigint AS amount
           FROM generate_series(date_trunc('month', $2::date), date_trunc('month', $3::date), interval '1 month') m
           LEFT JOIN expenses e ON date_trunc('month', e.spent_on) = m
                AND e.owner_id = $1 AND e.spent_on BETWEEN $2 AND $3 AND ($4::bigint IS NULL OR e.pet_id = $4)
          GROUP BY m ORDER BY m`,
        params,
      ),
    ]);
    const num = (rows) => rows.map((r) => ({ ...r, amount: Number(r.amount) }));
    res.json({
      from,
      to,
      total: Number(total.rows[0].total),
      count: total.rows[0].count,
      by_category: num(byCategory.rows),
      by_month: num(byMonth.rows),
    });
  },
);

router.post('/', validate(expenseSchema), async (req, res) => {
  const b = req.valid.body;
  await assertOwnPet(req.user.id, b.petId);
  const { rows } = await query(
    `INSERT INTO expenses (owner_id, pet_id, category, amount, spent_on, note)
     VALUES ($1, $2, $3, $4, $5, $6) RETURNING *`,
    [req.user.id, b.petId ?? null, b.category, b.amount, b.spentOn, b.note ?? null],
  );
  res.status(201).json(rows[0]);
});

router.put('/:id', validate(expenseSchema), async (req, res) => {
  const b = req.valid.body;
  await assertOwnPet(req.user.id, b.petId);
  const { rows } = await query(
    `UPDATE expenses SET pet_id=$3, category=$4, amount=$5, spent_on=$6, note=$7
      WHERE id=$1 AND owner_id=$2 RETURNING *`,
    [id.parse(req.params.id), req.user.id, b.petId ?? null, b.category, b.amount, b.spentOn, b.note ?? null],
  );
  if (!rows[0]) throw new HttpError(404, 'Không tìm thấy khoản chi');
  res.json(rows[0]);
});

router.delete('/:id', async (req, res) => {
  await query('DELETE FROM expenses WHERE id = $1 AND owner_id = $2', [id.parse(req.params.id), req.user.id]);
  res.status(204).end();
});

module.exports = router;
