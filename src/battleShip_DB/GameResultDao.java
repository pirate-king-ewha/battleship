package battleShip_DB;

import battleShip_DTOs.GameResult;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

public class GameResultDao {
    private static final String COLUMNS =
            "game_id, winner_id, loser_id, duration_seconds, total_turns, finished_at";

    /** 같은 경기 ID를 다시 저장하면 기본 키 중복 예외가 발생한다. */
    public void save(GameResult result) throws SQLException {
        try (Connection connection = DatabaseConnection.open()) {
            insert(connection, result);
        }
    }

    public void saveBotMatch(GameResult result, String accountId, String localSlot) throws SQLException {
        boolean won = localSlot.equals(result.getWinnerId());
        GameResult recorded = new GameResult(result.getGameId(), won ? accountId : "[BOT]",
                won ? "[BOT]" : accountId, result.getDurationSeconds(), result.getTotalTurns(), result.getFinishedAt());
        saveForAccounts(recorded, accountId);
    }

    public void saveNetworkMatch(GameResult result, String winner, String loser) throws SQLException {
        if (winner.equals(loser)) throw new IllegalArgumentException("두 참가자가 동일합니다.");
        GameResult recorded = new GameResult(result.getGameId(), winner, loser,
                result.getDurationSeconds(), result.getTotalTurns(), result.getFinishedAt());
        saveForAccounts(recorded, winner, loser);
    }

    private void saveForAccounts(GameResult recorded, String... accounts) throws SQLException {
        try (Connection c = DatabaseConnection.open()) {
            c.setAutoCommit(false);
            try {
                insert(c, recorded);
                try (PreparedStatement link = c.prepareStatement("INSERT INTO game_accounts(game_id,user_id) VALUES (?,?)")) {
                    link.setString(1, recorded.getGameId());
                    for (String account : accounts) {
                        link.setString(2, account);
                        link.executeUpdate();
                    }
                }
                c.commit();
            } catch (SQLException ex) {
                c.rollback();
                if (ex.getErrorCode() == 1062) {
                    for (String account : accounts) {
                        if (!alreadyRecorded(c, recorded, account)) throw ex;
                    }
                    return;
                }
                throw ex;
            }
        }
    }

    private boolean alreadyRecorded(Connection c, GameResult result, String accountId) throws SQLException {
        String sql = "SELECT 1 FROM game_results JOIN game_accounts USING(game_id) "
                + "WHERE game_id=? AND user_id=? AND BINARY winner_id=? AND BINARY loser_id=?";
        try (PreparedStatement s = c.prepareStatement(sql)) {
            s.setString(1, result.getGameId());
            s.setString(2, accountId);
            s.setString(3, result.getWinnerId());
            s.setString(4, result.getLoserId());
            try (ResultSet rows = s.executeQuery()) { return rows.next(); }
        }
    }

    private void insert(Connection connection, GameResult result) throws SQLException {
        String sql = "INSERT INTO game_results (" + COLUMNS + ") VALUES (?, ?, ?, ?, ?, ?)";
        LocalDateTime finishedAt = LocalDateTime.parse(result.getFinishedAt())
                .truncatedTo(ChronoUnit.MICROS);
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, result.getGameId());
            statement.setString(2, result.getWinnerId());
            statement.setString(3, result.getLoserId());
            statement.setLong(4, result.getDurationSeconds());
            statement.setInt(5, result.getTotalTurns());
            statement.setObject(6, finishedAt);
            statement.executeUpdate();
        }
    }

    public List<GameResult> findRecent(int limit) throws SQLException {
        return recent(null, limit);
    }

    public List<GameResult> findForAccount(String id, int limit) throws SQLException {
        return recent(java.util.Objects.requireNonNull(id), limit);
    }

    private List<GameResult> recent(String id, int limit) throws SQLException {
        if (limit < 1) {
            throw new IllegalArgumentException("조회 건수는 1 이상이어야 합니다.");
        }
        String sql = "SELECT " + COLUMNS + " FROM game_results "
                + (id == null ? "" : "JOIN game_accounts USING(game_id) WHERE user_id=? ")
                + "ORDER BY finished_at DESC, game_id DESC LIMIT ?";
        List<GameResult> results = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            int index = 1;
            if (id != null) statement.setString(index++, id);
            statement.setInt(index, limit);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    results.add(new GameResult(
                            rows.getString("game_id"), rows.getString("winner_id"),
                            rows.getString("loser_id"), rows.getLong("duration_seconds"),
                            rows.getInt("total_turns"),
                            rows.getObject("finished_at", LocalDateTime.class).toString()));
                }
            }
        }
        return results;
    }
}
