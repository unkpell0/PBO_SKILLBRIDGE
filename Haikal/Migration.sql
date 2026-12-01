-- Untuk database yang SUDAH berjalan (data lama tetap aman).
--   psql -U postgres -d skillbridge -f migration.sql

ALTER TABLE users DROP CONSTRAINT IF EXISTS users_role_check;
ALTER TABLE users ADD CONSTRAINT users_role_check CHECK (role IN ('student', 'hr'));

CREATE TABLE IF NOT EXISTS student_profiles (
    user_id  INT PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    campus   VARCHAR(150),
    major    VARCHAR(100),
    semester SMALLINT CHECK (semester BETWEEN 1 AND 14),
    city     VARCHAR(100),
    phone    VARCHAR(20),
    bio      TEXT CHECK (char_length(bio) <= 300)
);

INSERT INTO users (name, email, password_hash, role)
VALUES ('Demo HR', 'hr@skillbridge.id', encode(sha256('demo123'::bytea), 'hex'), 'hr')
ON CONFLICT (email) DO NOTHING;