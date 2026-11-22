package battleShip_DB;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class DatabaseConnection {
    private DatabaseConnection() {}

    public static Connection open() throws SQLException {
        return DriverManager.getConnection(setting("BATTLESHIP_DB_URL"),
                setting("BATTLESHIP_DB_USER"), setting("BATTLESHIP_DB_PASSWORD"));
    }

    private static String setting(String name) {
        String value = System.getenv(name);
        if (value == null) {
            throw new IllegalStateException("Eclipse 실행 설정에 " + name + " 값을 입력하세요.");
        }
        return value;
    }
}
