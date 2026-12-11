import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Menyimpan peran sesi aktif dan utilitas hashing password. */
public final class Auth {
    private Auth() {
    }

    /** Peran pengguna yang sedang login: "student", "admin", atau "hr" (null jika belum masuk). */
    public static String role;

    /** Menghapus seluruh data sesi pengguna saat logout atau ketika peran tidak valid. */
    public static void clear() {
        Db.userId = 0;
        Db.userName = null;
        role = null;
    }

    /**
     * Menghasilkan hash SHA-256 dalam format heksadesimal huruf kecil.
     * Harus identik dengan fungsi sha256() di schema.sql agar akun seed dapat login.
     */
    public static String sha256(String s) {
        try {
            byte[] h = MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : h) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
