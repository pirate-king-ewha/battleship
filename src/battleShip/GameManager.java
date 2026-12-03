package battleShip;

import battleShip_Controllers.GameContext;
import battleShip_Controllers.SetupController;
import battleShip_Controllers.PlacementController;

import java.util.List;

import battleShip_Controllers.BattleController;
import battleShip_Controllers.BotController;

import battleShip_DTOs.AttackResult;
import battleShip_DTOs.BoardView;
import battleShip_DTOs.GameResult;
import battleShip_DTOs.PlacementResult;
import battleShip_DTOs.DiceResult;
import battleShip_DTOs.ShipPlacement;

import battleShip_Enums.AttackStatus;
import battleShip_Enums.Direction;
import battleShip_Enums.GameState;
import battleShip_Enums.ShipType;
import battleShip_Enums.GameMode;

/**
 * 게임의 통합 진입점으로, 각 Controller에 기능을 위임한다.
 * Acts as a facade and delegates operations to controllers.
 */
public class GameManager {

    private final GameContext context;
    private final SetupController setupController;
    private final PlacementController placementController;
    private final BattleController battleController;
    private final BotController botController;

    public GameManager() {
        this(10, GameMode.PVP);
    }

    public GameManager(int boardSize) {
        this(boardSize, GameMode.PVP);
    }

    public GameManager(GameMode gameMode) {
        this(10, gameMode);
    }

    public GameManager(int boardSize, GameMode gameMode) {

        // 모든 Controller가 하나의 GameContext를 공유한다.
        // All controllers share a single GameContext.
        context = new GameContext(boardSize, gameMode);

        setupController = new SetupController(context);
        placementController = new PlacementController(context);
        battleController = new BattleController(context);

        // 추가
        botController = new BotController(context, battleController);

        initializeGame();
    }

    // ===== 게임 준비 / Game Setup =====

    /**
     * 최대 두 명까지 등록하며, 등록 불가 시 null을 반환한다.
     * Registers up to two players; returns null if unavailable.
     */
    public Player registerPlayer() {
        return setupController.registerPlayer();
    }

    /**
     * 게임 상태와 플레이어를 초기화하고 새 UUID를 생성한다.
     * Resets game state and players, and generates a new UUID.
     */
    public void initializeGame() {
        setupController.initializeGame();
    }
    
    /**
     * 게임 시작 전 경기 취소 요청을 처리한다.
     * Handles a request to cancel the game before battle.
     */
    public boolean cancelGame() {

        return setupController.cancelGame();
    }

    /**
     * 모든 함선이 배치된 경우에만 준비 완료 처리한다.
     * Marks a player as ready only after all ships are placed.
     */
    public boolean setPlayerReady(String playerId) {
        return setupController.setPlayerReady(playerId);
    }
    
    /**
     * 컴퓨터의 함선을 자동 배치하고 준비 상태로 변경한다.
     * Automatically prepares the bot's fleet.
     */
    public boolean prepareBotFleet() {

        return setupController.prepareBotFleet();
    }

    /**
     * 플레이어의 준비 상태를 조회한다.
     * Returns the player's ready status.
     */
    public boolean isPlayerReady(String playerId) {

        return setupController.isPlayerReady(playerId);
    }

    /**
     * 게임 시작 가능 여부를 확인한다.
     * Checks whether the game can start.
     */
    public boolean canStartGame() {

        return setupController.canStartGame();
    }

    /**
     * 두 플레이어가 모두 준비되면 게임을 시작한다.
     * Starts the game when both players are ready.
     */
    public void startGame() {
        setupController.startGame();
    }
    
    /**
     * 주사위 선공 결정 결과를 반환한다.
     * Returns the dice result for the first turn.
     */
    public DiceResult getDiceResult() {
        return setupController.getDiceResult();
    }

    // ===== 함선 배치 / Ship Placement =====

    /**
     * 배치 단계에서 준비 완료 전인 경우에만 배치할 수 있다.
     * Allows placement only during setup and before readiness.
     */
    public PlacementResult placeShip(
            String playerId, ShipType type,
            Coordinate pos, Direction direction) {

        return placementController.placeShip(
            playerId, type, pos, direction);
    }
    
    /**
     * 플레이어의 전체 함선을 랜덤 배치한다.
     * Randomly places a player's entire fleet.
     */
    public List<ShipPlacement> randomPlaceAllShips(String playerId) {

        return placementController.randomPlaceAllShips(playerId);
    }

    /**
     * 준비 완료 전 배치된 함선을 이동하거나 회전한다.
     * Moves or rotates a placed ship before the player is ready.
     */
    public PlacementResult moveShip(
            String playerId, String shipId,
            Coordinate pos, Direction direction) {

        return placementController.moveShip(
            playerId, shipId, pos, direction);
    }

    // ===== 전투 진행 / Battle =====

    /**
     * HIT와 SUNK는 게임 종료 전까지 추가 공격을 허용한다.
     * MISS는 턴을 교체하고, INVALID는 현재 턴을 유지한다.
     * HIT and SUNK grant another attack unless the game ends.
     * MISS switches turns; INVALID preserves the turn.
     */
    public AttackResult attack(
            String playerId, Coordinate target) {

        return battleController.attack(playerId, target);
    }
    
    /**
     * 컴퓨터의 자동 공격을 수행한다.
     * Performs an automatic attack by the computer.
     */
    public AttackResult performBotAttack() {
        return botController.performBotAttack();
    }

    /**
     * attack()에서 자동 호출되므로 외부에서 중복 호출하지 않는다.
     * Called automatically by attack(); avoid duplicate calls.
     */
    public void updateTurn(AttackStatus status) {
        battleController.updateTurn(status);
    }

    public GameResult surrender(String playerId) {
        return battleController.surrender(playerId);
    }

    public boolean isGameOver() {
        return battleController.isGameOver();
    }

    /**
     * 상대 함선이 모두 침몰한 경우 경기 결과를 생성한다.
     * 종료된 경기는 기존 결과를, 종료 불가 시 null을 반환한다.
     * Finalizes the game when all opposing ships are sunk.
     * Returns the existing result if finished, or null if invalid.
     */
    public GameResult finishGame(String winnerId) {
        return battleController.finishGame(winnerId);
    }

    /**
     * 종료 후 공개된 두 보드를 반환하며, 종료 전에는 빈 배열을 반환한다.
     * Returns both revealed boards, or an empty array before game over.
     */
    public BoardView[] getRevealedBoards() {
        return battleController.getRevealedBoards();
    }

    // ===== 게임 상태 조회 / Game State =====

    public String getCurrentTurnPlayerId() {
        return context.getCurrentTurnPlayerId();
    }

    public GameState getGameState() {
        return context.getGameState();
    }
    
    /**
     * 현재 대전 모드를 반환한다.
     * Returns the current game mode.
     */
    public GameMode getGameMode() {
        return context.getGameMode();
    }

    /**
     * 컴퓨터 플레이어의 ID를 반환한다.
     * Returns the computer player's ID.
     */
    public String getBotPlayerId() {
        return context.getBotPlayerId();
    }

    /**
     * 경기 초기화 전까지 동일한 UUID를 유지한다.
     * Returns the same UUID until the game is reset.
     */
    public String getGameId() {
        return context.getGameId();
    }
    
    // ===== 보드 상태 조회 / Board View Access =====

    /**
     * 자신의 전체 보드를 반환하며, 플레이어가 없으면 null을 반환한다.
     * Returns the player's full board, or null if not found.
     */
    public BoardView getOwnBoardView(String playerId) {
        return battleController.getOwnBoardView(playerId);
    }

    /**
     * 상대방의 공개 보드를 반환하며, 조회 불가 시 null을 반환한다.
     * Returns the opponent's public board, or null if unavailable.
     */
    public BoardView getOpponentBoardView(String playerId) {
        return battleController.getOpponentBoardView(playerId);
    }
    
    /**
     * 전체 공격 횟수 조회 / Returns total shots
     */
    public int getTotalShots(String playerId) {

        return battleController.getTotalShots(playerId);
    }

    /**
     * 명중 횟수 조회 / Returns successful hits
     */
    public int getHitShots(String playerId) {

        return battleController.getHitShots(playerId);
    }

    /**
     * 명중률 조회 / Returns hit accuracy
     */
    public double getHitAccuracy(String playerId) {

        return battleController.getHitAccuracy(playerId);
    }

    /**
     * 전체 생존 함선 수 조회 / Returns surviving ship count
     */
    public int getRemainingShipCount(String playerId) {

        return battleController.getRemainingShipCount(playerId);
    }

    /**
     * 종류별 생존 함선 수 조회 / Returns surviving ships by type
     */
    public int getRemainingShipCount(String playerId,
                                     ShipType type) {

        return battleController.getRemainingShipCount(
            playerId, type);
    }
}
