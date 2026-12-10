-- Untuk database yang SUDAH berjalan (data lama tetap aman). Aman dijalankan berulang.
--   psql -U postgres -d skillbridge -f sql/migration.sql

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
CREATE TABLE IF NOT EXISTS users (
    id               SERIAL PRIMARY KEY,
    name             VARCHAR(100) NOT NULL,
    email            VARCHAR(150) NOT NULL UNIQUE,
    password_hash    CHAR(64)     NOT NULL,
    role             VARCHAR(10)  NOT NULL DEFAULT 'student'
                     CHECK (role IN ('student', 'hr', 'admin')),
    target_career_id INT REFERENCES careers(id) ON DELETE SET NULL
);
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
    type         VARCHAR(10) NOT NULL
                 CHECK (type IN ('shortlist', 'interview', 'offer', 'reject', 'accepted', 'declined')),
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

-- Satu jenis keputusan hanya boleh dikirim sekali per kandidat per HR.
-- Baris duplikat lama (jika ada) dipangkas dulu, sisakan yang paling awal.
DELETE FROM recruitment_actions a USING recruitment_actions b
WHERE a.hr_id = b.hr_id AND a.candidate_id = b.candidate_id AND a.type = b.type AND a.id > b.id;
CREATE UNIQUE INDEX IF NOT EXISTS ra_hr_candidate_type_uk ON recruitment_actions (hr_id, candidate_id, type);

-- Jenis keputusan: shortlist (data lama), interview, offer, reject (HR menolak),
-- declined (kandidat menolak tawaran).
ALTER TABLE recruitment_actions DROP CONSTRAINT IF EXISTS recruitment_actions_type_check;
ALTER TABLE recruitment_actions ADD CONSTRAINT recruitment_actions_type_check
    CHECK (type IN ('shortlist', 'interview', 'offer', 'reject', 'accepted', 'declined'));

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
 ('Demo Mahasiswa', 'demo@skillbridge.id',  encode(sha256('demo123'::bytea), 'hex'), 'student'),
 ('Demo HR',        'hr@skillbridge.id',    encode(sha256('demo123'::bytea), 'hex'), 'hr'),
 ('Demo Admin',     'admin@skillbridge.id', encode(sha256('demo123'::bytea), 'hex'), 'admin'),
 ('Sari Wulandari', 'sari@skillbridge.id',  encode(sha256('demo123'::bytea), 'hex'), 'student'),
 ('Budi Santoso',   'budi@skillbridge.id',  encode(sha256('demo123'::bytea), 'hex'), 'student')
ON CONFLICT (email) DO NOTHING;

-- ---------- Kandidat contoh (semua profil publik, password demo123) ----------
-- Belum ada baris recruitment_actions: riwayat keputusan kosong untuk semua kandidat.
INSERT INTO users (name, email, password_hash, role) VALUES
 ('Sari Wulandari',   'sari@skillbridge.id',   encode(sha256('demo123'::bytea), 'hex'), 'student'),
 ('Budi Santoso',     'budi@skillbridge.id',   encode(sha256('demo123'::bytea), 'hex'), 'student'),
 ('Andi Pratama',     'andi@skillbridge.id',   encode(sha256('demo123'::bytea), 'hex'), 'student'),
 ('Maya Kusuma',      'maya@skillbridge.id',   encode(sha256('demo123'::bytea), 'hex'), 'student'),
 ('Rizky Hidayat',    'rizky@skillbridge.id',  encode(sha256('demo123'::bytea), 'hex'), 'student'),
 ('Nadia Salsabila',  'nadia@skillbridge.id',  encode(sha256('demo123'::bytea), 'hex'), 'student'),
 ('Fajar Nugroho',    'fajar@skillbridge.id',  encode(sha256('demo123'::bytea), 'hex'), 'student'),
 ('Dewi Anggraini',   'dewi@skillbridge.id',   encode(sha256('demo123'::bytea), 'hex'), 'student')
ON CONFLICT (email) DO NOTHING;

INSERT INTO student_profiles (user_id, campus, major, semester, city, bio, is_public)
SELECT u.id, v.campus, v.major, v.sem, v.city, v.bio, true FROM (VALUES
 ('sari@skillbridge.id',  'Politeknik Negeri Malang',     'Teknik Informatika',  5::smallint, 'Malang',
  'Tertarik pada pengembangan backend dan basis data.'),
 ('budi@skillbridge.id',  'Universitas Brawijaya',        'Sistem Informasi',    3::smallint, 'Surabaya',
  'Sedang belajar web dasar.'),
 ('andi@skillbridge.id',  'Universitas Indonesia',        'Ilmu Komputer',       6::smallint, 'Depok',
  'Fokus backend Java dan perancangan REST API.'),
 ('maya@skillbridge.id',  'Institut Teknologi Bandung',   'Teknik Informatika',  4::smallint, 'Bandung',
  'Suka membangun antarmuka web yang rapi dan responsif.'),
 ('rizky@skillbridge.id', 'Universitas Gadjah Mada',      'Sistem Informasi',    7::smallint, 'Yogyakarta',
  'Terbiasa mengerjakan aplikasi Laravel dan query SQL.'),
 ('nadia@skillbridge.id', 'Universitas Airlangga',        'Sistem Informasi',    5::smallint, 'Surabaya',
  'Tertarik pada desain antarmuka dan riset pengguna.'),
 ('fajar@skillbridge.id', 'Politeknik Negeri Jakarta',    'Teknik Komputer',     3::smallint, 'Jakarta',
  'Belajar JavaScript dan dasar pengembangan frontend.'),
 ('dewi@skillbridge.id',  'Universitas Diponegoro',       'Teknik Informatika',  8::smallint, 'Semarang',
  'Pengalaman magang backend dan optimasi basis data.')
) AS v(email, campus, major, sem, city, bio)
JOIN users u ON u.email = v.email
ON CONFLICT (user_id) DO NOTHING;

INSERT INTO user_skills (user_id, skill_id, status)
SELECT u.id, s.id, 'confirmed' FROM (VALUES
 ('sari@skillbridge.id','Java'), ('sari@skillbridge.id','SQL'),
 ('sari@skillbridge.id','PostgreSQL'), ('sari@skillbridge.id','Git'),
 ('budi@skillbridge.id','HTML'), ('budi@skillbridge.id','CSS'),
 ('andi@skillbridge.id','Java'), ('andi@skillbridge.id','REST API'), ('andi@skillbridge.id','PostgreSQL'), ('andi@skillbridge.id','Git'),
 ('maya@skillbridge.id','HTML'), ('maya@skillbridge.id','CSS'), ('maya@skillbridge.id','JavaScript'), ('maya@skillbridge.id','Figma'),
 ('rizky@skillbridge.id','PHP'), ('rizky@skillbridge.id','Laravel'), ('rizky@skillbridge.id','SQL'), ('rizky@skillbridge.id','Git'),
 ('nadia@skillbridge.id','Figma'), ('nadia@skillbridge.id','CSS'), ('nadia@skillbridge.id','Problem Solving'),
 ('fajar@skillbridge.id','JavaScript'), ('fajar@skillbridge.id','HTML'), ('fajar@skillbridge.id','Git'),
 ('dewi@skillbridge.id','Java'), ('dewi@skillbridge.id','PostgreSQL'), ('dewi@skillbridge.id','SQL'),
 ('dewi@skillbridge.id','REST API'), ('dewi@skillbridge.id','Problem Solving')
) AS v(email, skill)
JOIN users  u ON u.email = v.email
JOIN skills s ON s.name  = v.skill
ON CONFLICT DO NOTHING;

-- Tidak ada INSERT ke recruitment_actions: semua kandidat mulai tanpa keputusan.
