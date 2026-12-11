import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Koneksi database + sesi pengguna yang sedang masuk.
 *  Nilai koneksi bisa diganti lewat environment variable tanpa mengubah kode:
 *  SKILLBRIDGE_DB_URL, SKILLBRIDGE_DB_USER, SKILLBRIDGE_DB_PASSWORD. */
public final class Db {
    private static final String DEFAULT_URL = "jdbc:postgresql://localhost:5432/pbo_skillbridge";
    private static final String DEFAULT_USER = "postgres";
    private static final String DEFAULT_PASS = "1234";

    public static int userId;
    public static String userName;

    private Db() {
    }

    public static Connection get() throws SQLException {
        return DriverManager.getConnection(
                env("SKILLBRIDGE_DB_URL", DEFAULT_URL),
                env("SKILLBRIDGE_DB_USER", DEFAULT_USER),
                env("SKILLBRIDGE_DB_PASSWORD", DEFAULT_PASS));
    }

    private static String env(String name, String fallback) {
        String v = System.getenv(name);
        return v == null || v.isBlank() ? fallback : v;
    }
}
