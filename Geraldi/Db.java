import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Utilitas koneksi database PostgreSQL via JDBC dan penyimpanan sesi pengguna aktif.
 * Kredensial database dibaca dari environment variable agar tidak tertanam di kode.
 */
public class Db {
    // Sesi pengguna aktif yang diisi setelah login berhasil (atau lewat akun demo)
    public static int userId;
    public static String userName;

    /**
     * Membuka koneksi baru ke database menggunakan kredensial dari environment variable:
     * SKILLBRIDGE_DB_URL, SKILLBRIDGE_DB_USER, dan SKILLBRIDGE_DB_PASSWORD.
     */
    public static Connection get() throws SQLException {
        return DriverManager.getConnection(
                requiredEnv("SKILLBRIDGE_DB_URL"),
                requiredEnv("SKILLBRIDGE_DB_USER"),
                requiredEnv("SKILLBRIDGE_DB_PASSWORD"));
    }

    /** Membaca environment variable wajib; melempar SQLException jika belum diatur atau kosong. */
    private static String requiredEnv(String name) throws SQLException {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new SQLException("Environment variable " + name + " is not set.");
        }
        return value;
    }

    /**
     * Mengisi sesi pengguna dengan akun demo (tanpa melalui form login),
     * berguna untuk pengujian cepat form mahasiswa.
     */
    public static void useDemoUser() throws SQLException {
        try (Connection c = get();
             PreparedStatement ps = c.prepareStatement("SELECT id, name FROM users WHERE email = ?")) {
            ps.setString(1, "demo@skillbridge.id");
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("Akun demo belum ada. Jalankan schema.sql dulu.");
                userId = rs.getInt(1);
                userName = rs.getString(2);
            }
        }
    }
}

/**
 * Item sederhana untuk JComboBox: menyimpan ID database di balik layar,
 * sementara yang ditampilkan ke pengguna adalah teks label-nya.
 */
record Item(int id, String label) {
    @Override
    public String toString() {
        return label;
    }
}
