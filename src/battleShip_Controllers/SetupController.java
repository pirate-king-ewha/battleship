package battleShip_Controllers;

import battleShip.Player;
import battleShip_Enums.GameState;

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

        context.gameState = GameState.PLAYING;

        // 현재는 첫 번째 등록 플레이어가 선공한다.
        // Currently, the first registered player attacks first.
        context.currentTurnPlayerId =
            context.players.get(0).getId();

        context.startedAtMillis =
            System.currentTimeMillis();

        context.totalTurns = 1;
    }
}