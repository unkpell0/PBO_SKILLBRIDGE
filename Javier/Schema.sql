-- Database SkillBridge (Registrasi/Login, Profil, Keahlian, Bukti, Master Data, Rekrutmen)
-- Cara pakai:
--   createdb -U postgres skillbridge
--   psql -U postgres -d skillbridge -f schema.sql
-- PERHATIAN: file ini menghapus dan membuat ulang semua tabel.
-- Kalau database sudah berisi data, pakai migration.sql.

DROP TABLE IF EXISTS recruitment_actions, evidence_skills, evidence, user_skills, career_skills,
                     student_profiles, users, careers, skills CASCADE;

CREATE TABLE skills (
    id   SERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE
);
CREATE UNIQUE INDEX skills_name_lower_uk ON skills (lower(name));

CREATE TABLE careers (
    id          SERIAL PRIMARY KEY,
    name        VARCHAR(100) NOT NULL UNIQUE,
    description TEXT
);
CREATE UNIQUE INDEX careers_name_lower_uk ON careers (lower(name));

-- Skill WAJIB per karier. Hanya pemetaan: tanpa bobot, prioritas, atau skor.
CREATE TABLE career_skills (
    career_id INT NOT NULL REFERENCES careers(id) ON DELETE CASCADE,
    skill_id  INT NOT NULL REFERENCES skills(id)  ON DELETE CASCADE,
    PRIMARY KEY (career_id, skill_id)
);

CREATE TABLE users (
    id               SERIAL PRIMARY KEY,
    name             VARCHAR(100) NOT NULL,
    email            VARCHAR(150) NOT NULL UNIQUE,
    password_hash    CHAR(64)     NOT NULL,           -- SHA-256 hex
    role             VARCHAR(10)  NOT NULL DEFAULT 'student'
                     CHECK (role IN ('student', 'hr', 'admin')),
    target_career_id INT REFERENCES careers(id) ON DELETE SET NULL   -- dipakai form 3 (anggota lain)
);

CREATE TABLE student_profiles (
    user_id   INT PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    campus    VARCHAR(150),
    major     VARCHAR(100),
    semester  SMALLINT CHECK (semester BETWEEN 1 AND 14),
    city      VARCHAR(100),
    phone     VARCHAR(20),
    bio       TEXT CHECK (char_length(bio) <= 300),
    is_public BOOLEAN NOT NULL DEFAULT FALSE          -- HR hanya melihat profil publik
);

CREATE TABLE user_skills (
    user_id  INT NOT NULL REFERENCES users(id)  ON DELETE CASCADE,
    skill_id INT NOT NULL REFERENCES skills(id) ON DELETE CASCADE,
    status   VARCHAR(10) NOT NULL DEFAULT 'candidate'
             CHECK (status IN ('candidate', 'confirmed')),
    PRIMARY KEY (user_id, skill_id)
);

CREATE TABLE evidence (
    id      SERIAL PRIMARY KEY,
    user_id INT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    type    VARCHAR(20)  NOT NULL
            CHECK (type IN ('CV', 'Project', 'Portfolio', 'Sertifikat')),
    title   VARCHAR(200) NOT NULL,
    url     TEXT,
    CONSTRAINT evidence_id_user_uk UNIQUE (id, user_id)
);

CREATE TABLE evidence_skills (
    evidence_id INT NOT NULL,
    user_id     INT NOT NULL,
    skill_id    INT NOT NULL,
    PRIMARY KEY (evidence_id, skill_id),
    FOREIGN KEY (evidence_id, user_id) REFERENCES evidence (id, user_id) ON DELETE CASCADE,
    FOREIGN KEY (user_id, skill_id)    REFERENCES user_skills (user_id, skill_id) ON DELETE CASCADE
);

-- Keputusan rekrutmen oleh HR: satu baris = satu pengiriman (riwayat bertambah, tidak diubah).
-- CHECK memastikan kolom wajib terisi sesuai jenisnya.
CREATE TABLE recruitment_actions (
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
CREATE INDEX ra_candidate_idx ON recruitment_actions (candidate_id, hr_id);

-- ---------- Data awal ----------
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

-- Akun uji (password semuanya: demo123)
INSERT INTO users (name, email, password_hash, role) VALUES
 ('Demo Mahasiswa', 'demo@skillbridge.id',  encode(sha256('demo123'::bytea), 'hex'), 'student'),
 ('Demo HR',        'hr@skillbridge.id',    encode(sha256('demo123'::bytea), 'hex'), 'hr'),
 ('Demo Admin',     'admin@skillbridge.id', encode(sha256('demo123'::bytea), 'hex'), 'admin'),
 ('Sari Wulandari', 'sari@skillbridge.id',  encode(sha256('demo123'::bytea), 'hex'), 'student'),
 ('Budi Santoso',   'budi@skillbridge.id',  encode(sha256('demo123'::bytea), 'hex'), 'student')
ON CONFLICT (email) DO NOTHING;

-- Dua kandidat contoh untuk demo HR: Sari publik, Budi privat (tidak boleh terlihat HR)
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
