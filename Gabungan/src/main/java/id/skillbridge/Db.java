package id.skillbridge;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/** Koneksi database. Kredensial TIDAK ditulis di kode supaya aman di-push ke GitHub.
 *  Sumber, berurutan: (1) environment variable, (2) file db.local.properties (tidak di-commit).
 *  Kunci yang dibaca: SKILLBRIDGE_DB_URL, SKILLBRIDGE_DB_USER, SKILLBRIDGE_DB_PASSWORD. */
public final class Db {
    private static final String DEFAULT_URL = "jdbc:postgresql://localhost:5432/skillbridge";
    private static final String DEFAULT_USER = "postgres";
    private static final String DEFAULT_PASS = "password";

    public static int userId;
    public static String userName;

    private static final Properties LOCAL = loadLocal();

    private Db() {
    }

    public static Connection get() throws SQLException {
        return DriverManager.getConnection(
                setting("SKILLBRIDGE_DB_URL"),
                setting("SKILLBRIDGE_DB_USER"),
                setting("SKILLBRIDGE_DB_PASSWORD"));
    }

    private static String setting(String name) throws SQLException {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) value = LOCAL.getProperty(name);
        if (value == null || value.isBlank()) {
            throw new SQLException("Pengaturan " + name + " belum diisi. Isi environment variable atau file "
                    + "db.local.properties (lihat README.md).");
        }
        return value.trim();
    }

    private static Properties loadLocal() {
        Properties p = new Properties();
        Path file = Path.of("db.local.properties");
        if (Files.isRegularFile(file)) {
            try (InputStream in = Files.newInputStream(file)) {
                p.load(in);
            } catch (IOException ignored) {
                // file lokal rusak: abaikan, pesan jelas muncul saat pengaturan dibaca
            }
        }
        return p;
    }
}