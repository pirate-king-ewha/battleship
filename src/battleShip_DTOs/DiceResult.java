package battleShip_DTOs;

/**
 * 주사위 선공 결정 결과를 저장한다.
 * Stores the dice result for deciding the first turn.
 */
public class DiceResult {

    private final String player1Id;
    private final String player2Id;
    private final int player1Roll;
    private final int player2Roll;
    private final String firstPlayerId;

    public DiceResult(String player1Id, String player2Id,
                      int player1Roll, int player2Roll,
                      String firstPlayerId) {
        this.player1Id = player1Id;
        this.player2Id = player2Id;
        this.player1Roll = player1Roll;
        this.player2Roll = player2Roll;
        this.firstPlayerId = firstPlayerId;
    }

    public String getPlayer1Id() {
        return player1Id;
    }

    public String getPlayer2Id() {
        return player2Id;
    }

    public int getPlayer1Roll() {
        return player1Roll;
    }

    public int getPlayer2Roll() {
        return player2Roll;
    }

    public String getFirstPlayerId() {
        return firstPlayerId;
    }
}