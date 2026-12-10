# SkillBridge (Java Swing + JDBC + PostgreSQL)

Gabungan 8 form dari 4 anggota menjadi satu aplikasi.

| No | Form | Peran | Kelas | Pembuat |
|----|------|-------|-------|---------|
| 1 | Registrasi & Login | Semua | `AuthForm` | Haikal |
| 2 | Edit Profil | Mahasiswa | `ProfilForm` | Haikal |
| 3 | Pemilihan Target Karier | Mahasiswa | `TargetKarierForm` | Marvel |
| 4 | Unggah & Review CV (ATS) | Mahasiswa | `CvReviewForm` | Marvel |
| 5 | Manajemen Keahlian | Mahasiswa | `SkillsForm` | Javier |
| 6 | Tambah Bukti (Evidence) | Mahasiswa | `EvidenceForm` | Javier |
| 7 | Master Karier & Skill | Admin | `MasterForm` | Geraldi |
| 8 | Keputusan & Undangan Rekrutmen | HR | `RecruitmentForm` | Geraldi |

## Menjalankan

1. Buat database dan isi skema (menghapus & membuat ulang tabel):
   ```
   createdb -U postgres skillbridge
   psql -U postgres -d skillbridge -f sql/schema.sql
   ```
   Jika database sudah berisi data, pakai `sql/migration.sql`.
2. Koneksi default: `jdbc:postgresql://localhost:5432/skillbridge`, user `postgres`, password `1234`.
   Ubah tanpa menyentuh kode lewat environment variable `SKILLBRIDGE_DB_URL`,
   `SKILLBRIDGE_DB_USER`, `SKILLBRIDGE_DB_PASSWORD`.
3. Jalankan (butuh JDK 17+ dan Maven; dependensi PostgreSQL & PDFBox diunduh otomatis):
   ```
   mvn compile exec:java
   ```
   atau `./mvnw compile exec:java` (Windows: `mvnw.cmd compile exec:java`).

## Akun uji (password semuanya `demo123`)

| Peran | Email |
|-------|-------|
| Mahasiswa | demo@skillbridge.id |
| HR | hr@skillbridge.id |
| Admin | admin@skillbridge.id |
| Mahasiswa contoh (profil publik) | sari@skillbridge.id |
| Mahasiswa contoh (profil privat) | budi@skillbridge.id |

Mahasiswa masuk ke Profil, HR ke Rekrutmen, Admin ke Master Data. Admin tidak bisa
mendaftar lewat form; akunnya dibuat lewat SQL (lihat akun uji di `schema.sql`).

## Struktur

- `src/main/java` : semua kelas (default package), `Main` adalah titik masuk.
- `sql/` : `schema.sql` dan `migration.sql`.
- `Nav.java` memegang nomor form 0-8 di atas; `Theme.topBar` membuat menu sesuai peran.
- File yang diunggah di form Bukti disalin ke folder `uploads/<id user>/`.
