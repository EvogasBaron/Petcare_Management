const express = require('express');
const { z } = require('zod');
const { query } = require('../db');
const { requireAuth } = require('../middleware/auth');
const { validate } = require('../middleware/validate');

const router = express.Router();
router.use(requireAuth);

const profileSchema = z.object({
  fullName: z.string().trim().min(1).max(100).optional(),
  phone: z.string().trim().max(20).nullable().optional(),
  avatarUrl: z.string().max(500).nullable().optional(),
});

router.patch('/me', validate(profileSchema), async (req, res) => {
  const b = req.valid.body;
  const { rows } = await query(
    `UPDATE users SET
        full_name  = COALESCE($2, full_name),
        phone      = CASE WHEN $3::boolean THEN $4 ELSE phone END,
        avatar_url = CASE WHEN $5::boolean THEN $6 ELSE avatar_url END
      WHERE id = $1
      RETURNING id, email, full_name, phone, avatar_url, role, created_at`,
    [req.user.id, b.fullName ?? null, 'phone' in b, b.phone ?? null, 'avatarUrl' in b, b.avatarUrl ?? null],
  );
  res.json({ ...rows[0], clinic_id: req.user.clinic_id });
});

module.exports = router;
