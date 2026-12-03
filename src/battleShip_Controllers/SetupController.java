package battleShip_Controllers;

import battleShip.Player;
import battleShip_Enums.GameState;
import java.util.Random;
import battleShip_DTOs.DiceResult;
import battleShip_Enums.GameMode;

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
    
    /**
     * 게임 시작 전 현재 경기를 취소한다.
     * Cancels the current game before the battle starts.
     *
     * @return 취소 성공 여부 / Whether cancellation succeeded
     */
    public boolean cancelGame() {

        // 함선 배치 단계에서만 허용 / Allow only during placement
        if (context.gameState != GameState.PLACING) {
            return false;
        }

        // 기존 세션 초기화 기능 재사용 / Reuse session reset
        initializeGame();

        return true;
    }

    // ===== 준비 및 시작 / Readiness and Start =====

    /**
     * 컴퓨터의 함선을 자동 배치하고 준비 상태로 변경한다.
     * Automatically places the bot's fleet and marks it as ready.
     *
     * @return 준비 성공 여부 / Whether the bot is ready
     */
    public boolean prepareBotFleet() {

        // PvE 모드 및 배치 단계 검사 / Validate mode and phase
        if (context.getGameMode() != GameMode.PVE
                || context.gameState != GameState.PLACING) {
            return false;
        }

        // 컴퓨터 플레이어 확인 / Find the bot player
        String botId = context.getBotPlayerId();
        Player bot = context.findPlayer(botId);

        if (bot == null) {
            return false;
        }

        // 이미 준비된 경우 기존 상태 유지 / Preserve ready state
        if (bot.isReady()) {
            return bot.getBoard().allShipsPlaced();
        }

        // 함선이 부족하면 전체 랜덤 배치 / Randomly place incomplete fleet
        if (!bot.getBoard().allShipsPlaced()) {

            if (bot.getBoard().randomPlaceAllShips() == null) {
                return false;
            }
        }

        // 기존 Ready 처리 재사용 / Reuse existing Ready logic
        return setPlayerReady(botId);
    }
    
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
     * 특정 플레이어의 준비 상태를 조회한다.
     * Checks whether a specific player is ready.
     */
    public boolean isPlayerReady(String playerId) {

        Player player = context.findPlayer(playerId);

        if (player == null) {
            return false;
        }

        return player.isReady();
    }
    
    /**
     * 게임을 시작할 수 있는 상태인지 확인한다.
     * Checks whether the game can be started.
     */
    public boolean canStartGame() {

        // 게임 상태 및 플레이어 수 검사 / Validate state and player count
        if (context.gameState != GameState.PLACING
                || context.players.size() != 2) {
            return false;
        }

        // 두 플레이어의 준비 상태 검사 / Check both players
        for (Player player : context.players) {

            if (!player.isReady()
                    || !player.getBoard().allShipsPlaced()) {
                return false;
            }
        }

        return true;
    }

    /**
     * 두 플레이어의 준비 상태와 함선 배치를 확인한 후 시작한다.
     * Starts the game after validating readiness and ship placement.
     */
    public void startGame() {

    	if (!canStartGame()) {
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