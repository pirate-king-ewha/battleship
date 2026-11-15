package battleShip_DTOs;

/**
 * 게임 종료 결과를 저장하는 DTO.
 * Stores the final game result for database records.
 */
public class GameResult {

    // 게임 및 플레이어 ID / Game and player IDs
    private final String gameId;
    private final String winnerId;
    private final String loserId;

    // 게임 진행 기록 / Game statistics
    private final long durationSeconds;
    private final int totalTurns;

    // 게임 종료 시각 / Game finish time
    private final String finishedAt;

    /**
     * 게임 종료 결과 객체를 생성한다.
     * Creates a game result.
     *
     * @param gameId Unique game ID
     * @param winnerId Winner's ID
     * @param loserId Loser's ID
     * @param durationSeconds Game duration in seconds
     * @param totalTurns Total number of turns
     * @param finishedAt Game finish time
     */
    public GameResult(String gameId, String winnerId,
                      String loserId, long durationSeconds,
                      int totalTurns, String finishedAt) {

        this.gameId = gameId;
        this.winnerId = winnerId;
        this.loserId = loserId;
        this.durationSeconds = durationSeconds;
        this.totalTurns = totalTurns;
        this.finishedAt = finishedAt;
    }

    /** 게임 ID 반환 / Returns the game ID. */
    public String getGameId() {
        return gameId;
    }

    /** 승리자 ID 반환 / Returns the winner's ID. */
    public String getWinnerId() {
        return winnerId;
    }

    /** 패배자 ID 반환 / Returns the loser's ID. */
    public String getLoserId() {
        return loserId;
    }

    /** 게임 진행 시간 반환 / Returns duration in seconds. */
    public long getDurationSeconds() {
        return durationSeconds;
    }

    /** 전체 턴 수 반환 / Returns the total turns. */
    public int getTotalTurns() {
        return totalTurns;
    }

    /** 게임 종료 시각 반환 / Returns the finish time. */
    public String getFinishedAt() {
        return finishedAt;
    }
}
