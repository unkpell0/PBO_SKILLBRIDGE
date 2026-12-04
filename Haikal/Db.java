import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class Db {
    public static int userId;
    public static String userName;

    private Db() {
    }

    public static Connection get() throws SQLException {
        return DriverManager.getConnection(
                requiredEnv("SKILLBRIDGE_DB_URL"),
                requiredEnv("SKILLBRIDGE_DB_USER"),
                requiredEnv("SKILLBRIDGE_DB_PASSWORD"));
    }

    private static String requiredEnv(String name) throws SQLException {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new SQLException("Environment variable " + name + " is not set.");
        }
        return value;
    }
}
