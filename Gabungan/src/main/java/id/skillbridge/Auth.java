package id.skillbridge;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Sesi peran + hashing password. Dipisah supaya Db.java (berisi password database-mu) tidak perlu diubah. */
public final class Auth {
    private Auth() {
    }

    public static String role; // "student" atau "hr"

    public static void clear() {
        Db.userId = 0;
        Db.userName = null;
        role = null;
    }

    // Harus identik dengan sha256() di schema.sql agar akun seed bisa login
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
