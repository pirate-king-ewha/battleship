package battleShip_Controllers;

import battleShip.Player;
import battleShip_Enums.GameState;
import java.util.Random;
import battleShip_DTOs.DiceResult;

/**
 * 플레이어 등록, 준비 상태 및 게임 시작을 관리한다.
 * Manages player registration, readiness, and game start.
 */
public class SetupController {

    private final GameContext context;

    public SetupController(GameContext context) {
        this.context = context;
    }

    // ===== 플레이어 등록 / Player Registration =====

    /**
     * 최대 두 명까지 등록하며, 등록 불가 시 null을 반환한다.
     * Registers up to two players; returns null if unavailable.
     */
    public Player registerPlayer() {

        if (context.gameState != GameState.WAITING &&
            context.gameState != GameState.PLACING) {
            return null;
        }

        if (context.players.size() >= 2) {
            return null;
        }

        String playerId =
            "player" + (context.players.size() + 1);

        Player player =
            new Player(playerId, context.boardSize);

        context.players.add(player);

        // 두 플레이어가 등록되면 배치 단계로 전환한다.
        // Enter the placement phase once both players join.
        if (context.players.size() == 2) {
            context.gameState = GameState.PLACING;
        }

        return player;
    }

    /**
     * 경기 초기화 후에는 플레이어를 다시 등록해야 한다.
     * Players must register again after a game reset.
     */
    public void initializeGame() {
        context.reset();
    }

    // ===== 준비 및 시작 / Readiness and Start =====

    /**
     * 모든 함선이 배치된 경우에만 준비 완료 처리한다.
     * Marks a player as ready only after all ships are placed.
     */
    public boolean setPlayerReady(String playerId) {

        if (context.gameState != GameState.PLACING) {
            return false;
        }

        Player player = context.findPlayer(playerId);

        if (player == null ||
            !player.getBoard().allShipsPlaced()) {
            return false;
        }

        player.setReady(true);

        return true;
    }

    /**
     * 두 플레이어의 준비 상태와 함선 배치를 확인한 후 시작한다.
     * Starts the game after validating readiness and ship placement.
     */
    public void startGame() {

        if (context.gameState != GameState.PLACING ||
            context.players.size() != 2) {
            return;
        }

        for (Player player : context.players) {
            if (!player.isReady() ||
                !player.getBoard().allShipsPlaced()) {
                return;
            }
        }

        DiceResult result = rollDiceForFirstTurn();

        if (result == null) {
            return;
        }

        context.gameState = GameState.PLAYING;
        context.currentTurnPlayerId = result.getFirstPlayerId();
        context.startedAtMillis = System.currentTimeMillis();
        context.totalTurns = 1;
    }
    
    /**
     * 동점이 나오지 않을 때까지 주사위를 굴려 선공을 결정한다.
     * Rolls dice until there is no tie and decides the first player.
     */
    private DiceResult rollDiceForFirstTurn() {

        if (context.players.size() != 2) {
            return null;
        }

        Player player1 = context.players.get(0);
        Player player2 = context.players.get(1);

        Random random = new Random();

        int roll1;
        int roll2;

        do {
            roll1 = random.nextInt(6) + 1;
            roll2 = random.nextInt(6) + 1;
        } while (roll1 == roll2);

        String firstPlayerId;

        if (roll1 > roll2) {
            firstPlayerId = player1.getId();
        } else {
            firstPlayerId = player2.getId();
        }

        DiceResult result = new DiceResult(
            player1.getId(),
            player2.getId(),
            roll1,
            roll2,
            firstPlayerId
        );

        context.diceResult = result;

        return result;
    }
    
    /**
     * 최근 주사위 결과를 반환한다.
     * Returns the latest dice result.
     */
    public DiceResult getDiceResult() {
        return context.getDiceResult();
    }
}