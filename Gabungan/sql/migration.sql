-- Untuk database yang SUDAH berjalan (data lama tetap aman). Aman dijalankan berulang.
--   psql -U postgres -d skillbridge -f migration.sql

-- ---------- Master data ----------
CREATE TABLE IF NOT EXISTS skills (
    id   SERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE
);
CREATE UNIQUE INDEX IF NOT EXISTS skills_name_lower_uk ON skills (lower(name));

CREATE TABLE IF NOT EXISTS careers (
    id          SERIAL PRIMARY KEY,
    name        VARCHAR(100) NOT NULL UNIQUE,
    description TEXT
);
CREATE UNIQUE INDEX IF NOT EXISTS careers_name_lower_uk ON careers (lower(name));

CREATE TABLE IF NOT EXISTS career_skills (
    career_id INT NOT NULL REFERENCES careers(id) ON DELETE CASCADE,
    skill_id  INT NOT NULL REFERENCES skills(id)  ON DELETE CASCADE,
    PRIMARY KEY (career_id, skill_id)
);

-- ---------- Pengguna ----------
ALTER TABLE users DROP CONSTRAINT IF EXISTS users_role_check;
ALTER TABLE users ADD CONSTRAINT users_role_check CHECK (role IN ('student', 'hr', 'admin'));
ALTER TABLE users ADD COLUMN IF NOT EXISTS target_career_id INT REFERENCES careers(id) ON DELETE SET NULL;

CREATE TABLE IF NOT EXISTS student_profiles (
    user_id  INT PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    campus   VARCHAR(150),
    major    VARCHAR(100),
    semester SMALLINT CHECK (semester BETWEEN 1 AND 14),
    city     VARCHAR(100),
    phone    VARCHAR(20),
    bio      TEXT CHECK (char_length(bio) <= 300)
);
ALTER TABLE student_profiles ADD COLUMN IF NOT EXISTS is_public BOOLEAN NOT NULL DEFAULT FALSE;

-- ---------- Keahlian & bukti ----------
CREATE TABLE IF NOT EXISTS user_skills (
    user_id  INT NOT NULL REFERENCES users(id)  ON DELETE CASCADE,
    skill_id INT NOT NULL REFERENCES skills(id) ON DELETE CASCADE,
    status   VARCHAR(10) NOT NULL DEFAULT 'candidate'
             CHECK (status IN ('candidate', 'confirmed')),
    PRIMARY KEY (user_id, skill_id)
);

CREATE TABLE IF NOT EXISTS evidence (
    id      SERIAL PRIMARY KEY,
    user_id INT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    type    VARCHAR(20)  NOT NULL
            CHECK (type IN ('CV', 'Project', 'Portfolio', 'Sertifikat')),
    title   VARCHAR(200) NOT NULL,
    url     TEXT
);

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'evidence_id_user_uk') THEN
        ALTER TABLE evidence ADD CONSTRAINT evidence_id_user_uk UNIQUE (id, user_id);
    END IF;
END $$;

CREATE TABLE IF NOT EXISTS evidence_skills (
    evidence_id INT NOT NULL,
    user_id     INT NOT NULL,
    skill_id    INT NOT NULL,
    PRIMARY KEY (evidence_id, skill_id),
    FOREIGN KEY (evidence_id, user_id) REFERENCES evidence (id, user_id) ON DELETE CASCADE,
    FOREIGN KEY (user_id, skill_id)    REFERENCES user_skills (user_id, skill_id) ON DELETE CASCADE
);

-- ---------- Rekrutmen ----------
CREATE TABLE IF NOT EXISTS recruitment_actions (
    id           SERIAL PRIMARY KEY,
    hr_id        INT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    candidate_id INT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    type         VARCHAR(10) NOT NULL CHECK (type IN ('shortlist', 'interview', 'offer')),
    job_title    VARCHAR(150),
    interview_at TIMESTAMP,
    mode         VARCHAR(7) CHECK (mode IN ('online', 'offline')),
    location     VARCHAR(300),
    note         VARCHAR(500),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ra_interview_chk CHECK (type <> 'interview'
        OR (interview_at IS NOT NULL AND mode IS NOT NULL AND location IS NOT NULL)),
    CONSTRAINT ra_offer_chk CHECK (type <> 'offer' OR job_title IS NOT NULL)
);
CREATE INDEX IF NOT EXISTS ra_candidate_idx ON recruitment_actions (candidate_id, hr_id);

-- ---------- Data awal (hanya menambah yang belum ada) ----------
INSERT INTO skills (name) VALUES
 ('Java'), ('PHP'), ('SQL'), ('PostgreSQL'), ('REST API'), ('Git'),
 ('HTML'), ('CSS'), ('JavaScript'), ('Figma'), ('Laravel'), ('Problem Solving')
ON CONFLICT DO NOTHING;

INSERT INTO careers (name, description) VALUES
 ('Backend Developer',  'Membangun logika server, API, dan database.'),
 ('Frontend Developer', 'Membangun antarmuka web yang interaktif dan responsif.'),
 ('UI/UX Designer',     'Merancang pengalaman dan tampilan produk digital.')
ON CONFLICT DO NOTHING;

INSERT INTO career_skills (career_id, skill_id)
SELECT c.id, s.id FROM (VALUES
 ('Backend Developer','Java'), ('Backend Developer','SQL'), ('Backend Developer','PostgreSQL'),
 ('Backend Developer','REST API'), ('Backend Developer','Git'),
 ('Frontend Developer','HTML'), ('Frontend Developer','CSS'), ('Frontend Developer','JavaScript'),
 ('Frontend Developer','Git'),
 ('UI/UX Designer','Figma'), ('UI/UX Designer','CSS'), ('UI/UX Designer','Problem Solving')
) AS m(career, skill)
JOIN careers c ON c.name = m.career
JOIN skills  s ON s.name = m.skill
ON CONFLICT DO NOTHING;

INSERT INTO users (name, email, password_hash, role) VALUES
 ('Demo HR',        'hr@skillbridge.id',    encode(sha256('demo123'::bytea), 'hex'), 'hr'),
 ('Demo Admin',     'admin@skillbridge.id', encode(sha256('demo123'::bytea), 'hex'), 'admin'),
 ('Sari Wulandari', 'sari@skillbridge.id',  encode(sha256('demo123'::bytea), 'hex'), 'student'),
 ('Budi Santoso',   'budi@skillbridge.id',  encode(sha256('demo123'::bytea), 'hex'), 'student')
ON CONFLICT (email) DO NOTHING;

INSERT INTO student_profiles (user_id, campus, major, semester, city, bio, is_public)
SELECT u.id, v.campus, v.major, v.sem, v.city, v.bio, v.pub FROM (VALUES
 ('sari@skillbridge.id', 'Politeknik Negeri Malang', 'Teknik Informatika', 5::smallint, 'Malang',
  'Tertarik pada pengembangan backend dan basis data.', true),
 ('budi@skillbridge.id', 'Universitas Brawijaya', 'Sistem Informasi', 3::smallint, 'Surabaya',
  'Sedang belajar web dasar.', false)
) AS v(email, campus, major, sem, city, bio, pub)
JOIN users u ON u.email = v.email
ON CONFLICT (user_id) DO NOTHING;

INSERT INTO user_skills (user_id, skill_id, status)
SELECT u.id, s.id, 'confirmed' FROM (VALUES
 ('sari@skillbridge.id','Java'), ('sari@skillbridge.id','SQL'),
 ('sari@skillbridge.id','PostgreSQL'), ('sari@skillbridge.id','Git'),
 ('budi@skillbridge.id','HTML'), ('budi@skillbridge.id','CSS')
) AS v(email, skill)
JOIN users  u ON u.email = v.email
JOIN skills s ON s.name  = v.skill
ON CONFLICT DO NOTHING;
