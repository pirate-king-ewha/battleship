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
        String sql = "INSERT INTO game_results (" + COLUMNS + ") VALUES (?, ?, ?, ?, ?, ?)";
        LocalDateTime finishedAt = LocalDateTime.parse(result.getFinishedAt())
                .truncatedTo(ChronoUnit.MICROS);
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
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
        if (limit < 1) {
            throw new IllegalArgumentException("조회 건수는 1 이상이어야 합니다.");
        }
        String sql = "SELECT " + COLUMNS + " FROM game_results "
                + "ORDER BY finished_at DESC, game_id DESC LIMIT ?";
        List<GameResult> results = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, limit);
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
