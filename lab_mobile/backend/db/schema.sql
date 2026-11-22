-- PetCare – PostgreSQL schema
-- btree_gist cho phép dùng toán tử "=" trên cột thường trong EXCLUDE USING gist
CREATE EXTENSION IF NOT EXISTS btree_gist;

-- ============ TÀI KHOẢN ============
CREATE TABLE IF NOT EXISTS users (
  id            BIGSERIAL PRIMARY KEY,
  email         TEXT NOT NULL UNIQUE,
  password_hash TEXT NOT NULL,
  full_name     TEXT NOT NULL,
  phone         TEXT,
  avatar_url    TEXT,
  role          TEXT NOT NULL DEFAULT 'user' CHECK (role IN ('user', 'clinic', 'admin')),
  is_locked     BOOLEAN NOT NULL DEFAULT FALSE,
  created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Mã OTP quên mật khẩu (lưu dạng hash, hết hạn sau 10 phút)
CREATE TABLE IF NOT EXISTS password_resets (
  id         BIGSERIAL PRIMARY KEY,
  user_id    BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  otp_hash   TEXT NOT NULL,
  expires_at TIMESTAMPTZ NOT NULL,
  used       BOOLEAN NOT NULL DEFAULT FALSE
);

-- ============ THÚ CƯNG ============
CREATE TABLE IF NOT EXISTS pets (
  id         BIGSERIAL PRIMARY KEY,
  owner_id   BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  name       TEXT NOT NULL,
  species    TEXT NOT NULL CHECK (species IN ('dog', 'cat', 'other')),
  breed      TEXT,
  gender     TEXT CHECK (gender IN ('male', 'female', 'unknown')),
  birth_date DATE,
  avatar_url TEXT,
  note       TEXT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_pets_owner ON pets(owner_id);

CREATE TABLE IF NOT EXISTS pet_weights (
  id          BIGSERIAL PRIMARY KEY,
  pet_id      BIGINT NOT NULL REFERENCES pets(id) ON DELETE CASCADE,
  weight_kg   NUMERIC(6,2) NOT NULL CHECK (weight_kg > 0),
  measured_on DATE NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_weights_pet ON pet_weights(pet_id, measured_on);

CREATE TABLE IF NOT EXISTS vaccinations (
  id           BIGSERIAL PRIMARY KEY,
  pet_id       BIGINT NOT NULL REFERENCES pets(id) ON DELETE CASCADE,
  vaccine_name TEXT NOT NULL,
  given_on     DATE NOT NULL,
  next_due_on  DATE,
  place        TEXT,
  note         TEXT
);
CREATE INDEX IF NOT EXISTS idx_vacc_pet ON vaccinations(pet_id);

-- ============ PHÒNG KHÁM ============
CREATE TABLE IF NOT EXISTS clinics (
  id             BIGSERIAL PRIMARY KEY,
  owner_id       BIGINT NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
  name           TEXT NOT NULL,
  address        TEXT NOT NULL,
  phone          TEXT,
  description    TEXT,
  image_url      TEXT,
  lat            DOUBLE PRECISION NOT NULL,
  lng            DOUBLE PRECISION NOT NULL,
  utc_offset_min INT NOT NULL DEFAULT 420,   -- Asia/Ho_Chi_Minh = UTC+7
  status         TEXT NOT NULL DEFAULT 'pending' CHECK (status IN ('pending', 'approved', 'rejected')),
  rating_avg     NUMERIC(3,2) NOT NULL DEFAULT 0,
  rating_count   INT NOT NULL DEFAULT 0,
  created_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_clinics_geo ON clinics(lat, lng);

CREATE TABLE IF NOT EXISTS doctors (
  id         BIGSERIAL PRIMARY KEY,
  clinic_id  BIGINT NOT NULL REFERENCES clinics(id) ON DELETE CASCADE,
  name       TEXT NOT NULL,
  specialty  TEXT,
  avatar_url TEXT,
  is_active  BOOLEAN NOT NULL DEFAULT TRUE
);

-- Lịch làm việc hằng tuần: mỗi ngày có thể có nhiều ca (vd. sáng + chiều)
CREATE TABLE IF NOT EXISTS doctor_schedules (
  id         BIGSERIAL PRIMARY KEY,
  doctor_id  BIGINT NOT NULL REFERENCES doctors(id) ON DELETE CASCADE,
  weekday    SMALLINT NOT NULL CHECK (weekday BETWEEN 0 AND 6),  -- 0 = Chủ nhật
  start_time TIME NOT NULL,
  end_time   TIME NOT NULL,
  CHECK (start_time < end_time)
);
CREATE INDEX IF NOT EXISTS idx_sched_doctor ON doctor_schedules(doctor_id, weekday);

-- Ngày nghỉ / giờ bận đột xuất
CREATE TABLE IF NOT EXISTS doctor_time_off (
  id        BIGSERIAL PRIMARY KEY,
  doctor_id BIGINT NOT NULL REFERENCES doctors(id) ON DELETE CASCADE,
  during    TSTZRANGE NOT NULL,
  reason    TEXT
);

CREATE TABLE IF NOT EXISTS services (
  id           BIGSERIAL PRIMARY KEY,
  clinic_id    BIGINT NOT NULL REFERENCES clinics(id) ON DELETE CASCADE,
  name         TEXT NOT NULL,
  price        NUMERIC(12,0) NOT NULL CHECK (price >= 0),
  duration_min INT NOT NULL CHECK (duration_min BETWEEN 5 AND 480),
  is_active    BOOLEAN NOT NULL DEFAULT TRUE
);

-- ============ LỊCH HẸN (★ Smart Booking Engine) ============
CREATE TABLE IF NOT EXISTS appointments (
  id              BIGSERIAL PRIMARY KEY,
  user_id         BIGINT NOT NULL REFERENCES users(id),
  pet_id          BIGINT NOT NULL REFERENCES pets(id),
  clinic_id       BIGINT NOT NULL REFERENCES clinics(id),
  doctor_id       BIGINT NOT NULL REFERENCES doctors(id),
  service_id      BIGINT NOT NULL REFERENCES services(id),
  service_name    TEXT NOT NULL,
  price           NUMERIC(12,0) NOT NULL,
  during          TSTZRANGE NOT NULL,
  status          TEXT NOT NULL DEFAULT 'PENDING'
                  CHECK (status IN ('PENDING', 'CONFIRMED', 'REJECTED', 'CANCELLED', 'COMPLETED')),
  note            TEXT,
  cancel_reason   TEXT,
  idempotency_key TEXT UNIQUE,
  created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
  -- Không cho 2 lịch hẹn còn hiệu lực của CÙNG 1 bác sĩ chồng giờ nhau.
  -- Ràng buộc nằm ở tầng CSDL nên đúng cả khi nhiều request đến đồng thời.
  CONSTRAINT no_double_booking EXCLUDE USING gist (
    doctor_id WITH =,
    during    WITH &&
  ) WHERE (status IN ('PENDING', 'CONFIRMED'))
);
CREATE INDEX IF NOT EXISTS idx_appt_user   ON appointments(user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_appt_clinic ON appointments(clinic_id, status);

-- ============ SỨC KHỎE ============
CREATE TABLE IF NOT EXISTS health_logs (
  id             BIGSERIAL PRIMARY KEY,
  pet_id         BIGINT NOT NULL REFERENCES pets(id) ON DELETE CASCADE,
  logged_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
  title          TEXT NOT NULL,
  note           TEXT,
  image_urls     TEXT[] NOT NULL DEFAULT '{}',
  appointment_id BIGINT REFERENCES appointments(id) ON DELETE SET NULL
);
CREATE INDEX IF NOT EXISTS idx_health_pet ON health_logs(pet_id, logged_at DESC);

-- ============ ĐÁNH GIÁ ============
CREATE TABLE IF NOT EXISTS reviews (
  id             BIGSERIAL PRIMARY KEY,
  appointment_id BIGINT NOT NULL UNIQUE REFERENCES appointments(id),
  clinic_id      BIGINT NOT NULL REFERENCES clinics(id) ON DELETE CASCADE,
  user_id        BIGINT NOT NULL REFERENCES users(id),
  rating         SMALLINT NOT NULL CHECK (rating BETWEEN 1 AND 5),
  comment        TEXT,
  created_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_reviews_clinic ON reviews(clinic_id, created_at DESC);

-- ============ CHI TIÊU NUÔI THÚ CƯNG ============
CREATE TABLE IF NOT EXISTS expenses (
  id             BIGSERIAL PRIMARY KEY,
  owner_id       BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  pet_id         BIGINT REFERENCES pets(id) ON DELETE SET NULL,
  category       TEXT NOT NULL CHECK (category IN ('food', 'vet', 'accessory', 'grooming', 'medicine', 'other')),
  amount         NUMERIC(12,0) NOT NULL CHECK (amount > 0),
  spent_on       DATE NOT NULL,
  note           TEXT,
  -- lịch khám hoàn thành tự sinh khoản chi; UNIQUE để không ghi trùng
  appointment_id BIGINT UNIQUE REFERENCES appointments(id) ON DELETE SET NULL,
  created_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_expenses_owner ON expenses(owner_id, spent_on DESC);

-- ============ CHAT ============
CREATE TABLE IF NOT EXISTS conversations (
  id              BIGSERIAL PRIMARY KEY,
  user_id         BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  clinic_id       BIGINT NOT NULL REFERENCES clinics(id) ON DELETE CASCADE,
  last_message    TEXT,
  last_message_at TIMESTAMPTZ,
  UNIQUE (user_id, clinic_id)
);

CREATE TABLE IF NOT EXISTS messages (
  id              BIGSERIAL PRIMARY KEY,
  conversation_id BIGINT NOT NULL REFERENCES conversations(id) ON DELETE CASCADE,
  sender_id       BIGINT NOT NULL REFERENCES users(id),
  body            TEXT,
  image_url       TEXT,
  created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
  read_at         TIMESTAMPTZ,
  CHECK (body IS NOT NULL OR image_url IS NOT NULL)
);
CREATE INDEX IF NOT EXISTS idx_messages_conv ON messages(conversation_id, id DESC);
