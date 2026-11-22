package battleShip_DB;

import battleShip_DTOs.GameResult;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.UUID;

public class DatabaseDemo {
    public static void main(String[] args) throws SQLException {
        try (Connection connection = DatabaseConnection.open();
             Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("SELECT 1")) {
            if (rows.next()) {
                System.out.println("DB 연결 확인: " + rows.getInt(1));
            }
        }
        GameResultDao dao = new GameResultDao();
        if (args.length == 1 && args[0].equals("sample")) {
            // 실제 게임에서는 GameManager가 전달한 ID를 사용한다.
            String id = UUID.randomUUID().toString();
            dao.save(new GameResult(id, "player1", "player2", 180, 12,
                    LocalDateTime.now().toString()));
            System.out.println("연습 경기 저장 완료: " + id);
        }
        System.out.println("최근 경기 (최대 10건)");
        for (GameResult game : dao.findRecent(10)) {
            System.out.printf("%s | 승자 %s | 패자 %s | %d초 | %d턴 | %s%n",
                    game.getGameId(), game.getWinnerId(), game.getLoserId(),
                    game.getDurationSeconds(), game.getTotalTurns(), game.getFinishedAt());
        }
    }
}
