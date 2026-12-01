-- Database untuk bagian Registrasi/Login dan Edit Profil (anggota 1)
-- Cara pakai:
--   createdb -U postgres skillbridge
--   psql -U postgres -d skillbridge -f schema.sql
-- PERHATIAN: file ini menghapus dan membuat ulang tabelnya.
-- Kalau database sudah berisi data, pakai migration.sql.

DROP TABLE IF EXISTS student_profiles, users CASCADE;

CREATE TABLE users (
    id            SERIAL PRIMARY KEY,
    name          VARCHAR(100) NOT NULL,
    email         VARCHAR(150) NOT NULL UNIQUE,
    password_hash CHAR(64)     NOT NULL,           -- SHA-256 hex
    role          VARCHAR(10)  NOT NULL DEFAULT 'student'
                  CHECK (role IN ('student', 'hr'))
);

CREATE TABLE student_profiles (
    user_id  INT PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    campus   VARCHAR(150),
    major    VARCHAR(100),
    semester SMALLINT CHECK (semester BETWEEN 1 AND 14),
    city     VARCHAR(100),
    phone    VARCHAR(20),
    bio      TEXT CHECK (char_length(bio) <= 300)
);

-- Akun uji (password keduanya: demo123)
INSERT INTO users (name, email, password_hash, role) VALUES
 ('Demo Mahasiswa', 'demo@skillbridge.id', encode(sha256('demo123'::bytea), 'hex'), 'student'),
 ('Demo HR',        'hr@skillbridge.id',   encode(sha256('demo123'::bytea), 'hex'), 'hr');