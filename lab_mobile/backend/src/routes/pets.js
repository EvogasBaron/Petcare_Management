const express = require('express');
const { z } = require('zod');
const { query } = require('../db');
const { requireAuth, requireRole } = require('../middleware/auth');
const { validate } = require('../middleware/validate');
const { HttpError } = require('../utils/httpError');
const { suggestNextDue } = require('../utils/vaccineRules');

const router = express.Router();
router.use(requireAuth, requireRole('user'));

const dateStr = z.string().regex(/^\d{4}-\d{2}-\d{2}$/, 'Định dạng ngày YYYY-MM-DD');
const id = z.coerce.number().int().positive();

/** Đảm bảo thú cưng thuộc về người đang đăng nhập */
async function ownPet(req) {
  const petId = id.parse(req.params.petId);
  const { rows } = await query('SELECT * FROM pets WHERE id = $1 AND owner_id = $2', [petId, req.user.id]);
  if (!rows[0]) throw new HttpError(404, 'Không tìm thấy thú cưng');
  return rows[0];
}

// ===================== PETS =====================
const petSchema = z.object({
  name: z.string().trim().min(1, 'Vui lòng nhập tên').max(50),
  species: z.enum(['dog', 'cat', 'other']),
  breed: z.string().trim().max(50).nullable().optional(),
  gender: z.enum(['male', 'female', 'unknown']).default('unknown'),
  birthDate: dateStr.nullable().optional(),
  avatarUrl: z.string().max(500).nullable().optional(),
  note: z.string().max(1000).nullable().optional(),
});

router.get('/', async (req, res) => {
  const { rows } = await query(
    `SELECT p.*,
            (SELECT weight_kg FROM pet_weights w WHERE w.pet_id = p.id
              ORDER BY measured_on DESC, id DESC LIMIT 1) AS latest_weight_kg,
            (SELECT min(next_due_on) FROM vaccinations v
              WHERE v.pet_id = p.id AND v.next_due_on >= CURRENT_DATE) AS next_vaccine_due_on
       FROM pets p WHERE p.owner_id = $1 ORDER BY p.created_at`,
    [req.user.id],
  );
  res.json(rows);
});

router.post('/', validate(petSchema), async (req, res) => {
  const b = req.valid.body;
  const { rows } = await query(
    `INSERT INTO pets (owner_id, name, species, breed, gender, birth_date, avatar_url, note)
     VALUES ($1, $2, $3, $4, $5, $6, $7, $8) RETURNING *`,
    [req.user.id, b.name, b.species, b.breed ?? null, b.gender, b.birthDate ?? null, b.avatarUrl ?? null, b.note ?? null],
  );
  res.status(201).json(rows[0]);
});

router.get('/:petId', async (req, res) => {
  res.json(await ownPet(req));
});

router.put('/:petId', validate(petSchema), async (req, res) => {
  const pet = await ownPet(req);
  const b = req.valid.body;
  const { rows } = await query(
    `UPDATE pets SET name=$2, species=$3, breed=$4, gender=$5, birth_date=$6,
            avatar_url=$7, note=$8, updated_at=now()
      WHERE id=$1 RETURNING *`,
    [pet.id, b.name, b.species, b.breed ?? null, b.gender, b.birthDate ?? null, b.avatarUrl ?? null, b.note ?? null],
  );
  res.json(rows[0]);
});

router.delete('/:petId', async (req, res) => {
  const pet = await ownPet(req);
  const active = await query(
    `SELECT 1 FROM appointments WHERE pet_id = $1 AND status IN ('PENDING','CONFIRMED') LIMIT 1`,
    [pet.id],
  );
  if (active.rows[0]) throw new HttpError(409, 'Thú cưng đang có lịch hẹn, hãy hủy lịch trước');
  await query('DELETE FROM pets WHERE id = $1', [pet.id]);
  res.status(204).end();
});

// ===================== CÂN NẶNG =====================
router.get('/:petId/weights', async (req, res) => {
  const pet = await ownPet(req);
  const { rows } = await query(
    'SELECT * FROM pet_weights WHERE pet_id = $1 ORDER BY measured_on, id',
    [pet.id],
  );
  res.json(rows);
});

router.post(
  '/:petId/weights',
  validate(z.object({ weightKg: z.number().positive().max(200), measuredOn: dateStr })),
  async (req, res) => {
    const pet = await ownPet(req);
    const { rows } = await query(
      'INSERT INTO pet_weights (pet_id, weight_kg, measured_on) VALUES ($1, $2, $3) RETURNING *',
      [pet.id, req.valid.body.weightKg, req.valid.body.measuredOn],
    );
    res.status(201).json(rows[0]);
  },
);

router.delete('/:petId/weights/:id', async (req, res) => {
  const pet = await ownPet(req);
  await query('DELETE FROM pet_weights WHERE id = $1 AND pet_id = $2', [id.parse(req.params.id), pet.id]);
  res.status(204).end();
});

// ===================== TIÊM PHÒNG =====================
const vaccSchema = z.object({
  vaccineName: z.string().trim().min(1).max(100),
  givenOn: dateStr,
  nextDueOn: dateStr.nullable().optional(), // bỏ trống → server tự gợi ý
  place: z.string().max(200).nullable().optional(),
  note: z.string().max(1000).nullable().optional(),
});

router.get('/:petId/vaccinations', async (req, res) => {
  const pet = await ownPet(req);
  const { rows } = await query(
    'SELECT * FROM vaccinations WHERE pet_id = $1 ORDER BY given_on DESC, id DESC',
    [pet.id],
  );
  res.json(rows);
});

router.post('/:petId/vaccinations', validate(vaccSchema), async (req, res) => {
  const pet = await ownPet(req);
  const b = req.valid.body;
  const nextDue = b.nextDueOn === undefined ? suggestNextDue(b.vaccineName, b.givenOn) : b.nextDueOn;
  const { rows } = await query(
    `INSERT INTO vaccinations (pet_id, vaccine_name, given_on, next_due_on, place, note)
     VALUES ($1, $2, $3, $4, $5, $6) RETURNING *`,
    [pet.id, b.vaccineName, b.givenOn, nextDue, b.place ?? null, b.note ?? null],
  );
  res.status(201).json(rows[0]);
});

router.put('/:petId/vaccinations/:id', validate(vaccSchema), async (req, res) => {
  const pet = await ownPet(req);
  const b = req.valid.body;
  const { rows } = await query(
    `UPDATE vaccinations SET vaccine_name=$3, given_on=$4, next_due_on=$5, place=$6, note=$7
      WHERE id=$1 AND pet_id=$2 RETURNING *`,
    [id.parse(req.params.id), pet.id, b.vaccineName, b.givenOn, b.nextDueOn ?? null, b.place ?? null, b.note ?? null],
  );
  if (!rows[0]) throw new HttpError(404, 'Không tìm thấy mũi tiêm');
  res.json(rows[0]);
});

router.delete('/:petId/vaccinations/:id', async (req, res) => {
  const pet = await ownPet(req);
  await query('DELETE FROM vaccinations WHERE id = $1 AND pet_id = $2', [id.parse(req.params.id), pet.id]);
  res.status(204).end();
});

// ===================== NHẬT KÝ SỨC KHỎE =====================
const logSchema = z.object({
  title: z.string().trim().min(1).max(200),
  note: z.string().max(2000).nullable().optional(),
  loggedAt: z.string().datetime({ offset: true }).optional(),
  imageUrls: z.array(z.string().max(500)).max(6).default([]),
});

router.get('/:petId/health-logs', async (req, res) => {
  const pet = await ownPet(req);
  const { rows } = await query(
    'SELECT * FROM health_logs WHERE pet_id = $1 ORDER BY logged_at DESC, id DESC',
    [pet.id],
  );
  res.json(rows);
});

router.post('/:petId/health-logs', validate(logSchema), async (req, res) => {
  const pet = await ownPet(req);
  const b = req.valid.body;
  const { rows } = await query(
    `INSERT INTO health_logs (pet_id, logged_at, title, note, image_urls)
     VALUES ($1, COALESCE($2::timestamptz, now()), $3, $4, $5) RETURNING *`,
    [pet.id, b.loggedAt ?? null, b.title, b.note ?? null, b.imageUrls],
  );
  res.status(201).json(rows[0]);
});

router.delete('/:petId/health-logs/:id', async (req, res) => {
  const pet = await ownPet(req);
  await query('DELETE FROM health_logs WHERE id = $1 AND pet_id = $2', [id.parse(req.params.id), pet.id]);
  res.status(204).end();
});

module.exports = router;
