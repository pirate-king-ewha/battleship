package battleShip_DB;

import java.security.*;
import java.sql.*;
import java.util.Arrays;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class UserDao {
    private static String normalize(String input) {
        if (input == null || !input.trim().matches("[A-Za-z0-9_]{1,64}")) {
            throw new IllegalArgumentException("ID는 영문, 숫자, 밑줄 1~64자로 입력하세요.");
        }
        return input.trim();
    }

    private static byte[] hash(char[] password, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, 600000, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        } finally {
            spec.clearPassword();
        }
    }

    public void register(String input, char[] password) throws SQLException {
        String id = normalize(input);
        if (password.length == 0) throw new IllegalArgumentException("비밀번호를 입력하세요.");
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        try (Connection c = DatabaseConnection.open();
             PreparedStatement s = c.prepareStatement("INSERT INTO users(user_id,salt,password_hash) VALUES (?,?,?)")) {
            s.setString(1, id);
            s.setBytes(2, salt);
            s.setBytes(3, hash(password, salt));
            s.executeUpdate();
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) throw new IllegalArgumentException("이미 사용 중인 아이디입니다.");
            throw e;
        }
    }

    public String login(String input, char[] password) throws SQLException {
        String id = normalize(input);
        try (Connection c = DatabaseConnection.open();
             PreparedStatement s = c.prepareStatement("SELECT salt,password_hash FROM users WHERE user_id=?")) {
            s.setString(1, id);
            try (ResultSet rows = s.executeQuery()) {
                if (rows.next()) {
                    byte[] actual = hash(password, rows.getBytes(1));
                    try {
                        if (MessageDigest.isEqual(actual, rows.getBytes(2))) return id;
                    } finally {
                        Arrays.fill(actual, (byte) 0);
                    }
                }
            }
        }
        throw new IllegalArgumentException("아이디 또는 비밀번호를 확인하세요.");
    }
    
    /**
     * 데이터베이스에 존재하는 사용자 계정을 조회한다.
     *
     * @param input 조회할 사용자 계정 ID
     * @return 계정이 존재하면 해당 ID, 존재하지 않으면 null
     * @throws SQLException 데이터베이스 조회 중 오류 발생 시
     */
    public String findAccount(String input) throws SQLException {

        // 기존 계정 ID 형식 검사
        String id = normalize(input);

        String sql =
                "SELECT user_id FROM users WHERE user_id = ?";

        try (Connection c = DatabaseConnection.open();
             PreparedStatement s = c.prepareStatement(sql)) {

            s.setString(1, id);

            try (ResultSet rows = s.executeQuery()) {

                if (rows.next()) {

                    return rows.getString("user_id");
                }
            }
        }

        return null;
    }

    public String issueLanTicket(String input, char[] password) throws SQLException {
        String id = login(input, password);
        String token = java.util.UUID.randomUUID().toString();
        String sql = "INSERT INTO lan_login_tickets(user_id,token_hash,expires_at) "
                + "VALUES (?,UNHEX(SHA2(?,256)),CURRENT_TIMESTAMP + INTERVAL 60 SECOND) "
                + "ON DUPLICATE KEY UPDATE token_hash=VALUES(token_hash),expires_at=VALUES(expires_at)";
        try (Connection c = DatabaseConnection.open(); PreparedStatement s = c.prepareStatement(sql)) {
            s.setString(1, id);
            s.setString(2, token);
            s.executeUpdate();
        }
        return token;
    }

    public String consumeLanTicket(String token) throws SQLException {
        if (token == null || token.length() != 36) return null;
        String sql = "SELECT user_id FROM lan_login_tickets WHERE token_hash=UNHEX(SHA2(?,256)) "
                + "AND expires_at>CURRENT_TIMESTAMP FOR UPDATE";
        try (Connection c = DatabaseConnection.open()) {
            c.setAutoCommit(false);
            try (PreparedStatement lookup = c.prepareStatement(sql);
                 PreparedStatement remove = c.prepareStatement("DELETE FROM lan_login_tickets WHERE user_id=?")) {
                lookup.setString(1, token);
                String id;
                try (ResultSet rows = lookup.executeQuery()) {
                    if (!rows.next()) {
                        c.rollback();
                        return null;
                    }
                    id = rows.getString(1);
                }
                remove.setString(1, id);
                remove.executeUpdate();
                c.commit();
                return id;
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }
}
