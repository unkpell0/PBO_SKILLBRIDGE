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

    /** Untuk modul TANPA form masuk (folder anggota lain): pakai akun uji dari schema.sql. */
    public static void devLogin(String email) throws java.sql.SQLException {
        try (java.sql.Connection c = Db.get();
             java.sql.PreparedStatement ps = c.prepareStatement("SELECT id, name, role FROM users WHERE email = ?")) {
            ps.setString(1, email);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new java.sql.SQLException("Akun uji " + email + " belum ada. Jalankan schema.sql dulu.");
                Db.userId = rs.getInt(1);
                Db.userName = rs.getString(2);
                role = rs.getString(3);
            }
        }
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
