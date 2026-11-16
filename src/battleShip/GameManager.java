
package battleShip;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import battleShip_DTOs.AttackResult;
import battleShip_DTOs.BoardView;
import battleShip_DTOs.GameResult;
import battleShip_DTOs.PlacementResult;
import battleShip_Enums.AttackStatus;
import battleShip_Enums.Direction;
import battleShip_Enums.ErrorCode;
import battleShip_Enums.GameState;
import battleShip_Enums.ShipType;

/**
 * 배틀쉽 게임의 전체 진행을 관리하는 클래스.
 * Manages the overall flow of a Battleship game.
 *
 * 플레이어 등록, 준비 상태, 턴, 공격, 승패를 관리한다.
 * Manages players, readiness, turns, attacks, and game results.
 */
public class GameManager {

    private final int boardSize;
    private final List<Player> players;

    private GameState gameState;
    private String currentTurnPlayerId;
    private long startedAtMillis;
    private int totalTurns;
    private int gameNumber;
    private GameResult gameResult;

    /**
     * 기본 크기(10x10)의 게임 관리자를 생성한다.
     * Creates a game manager with the default 10x10 board.
     */
    public GameManager() {
        this(10);
    }

    /**
     * 지정된 보드 크기의 게임 관리자를 생성한다.
     * Creates a game manager with the specified board size.
     *
     * @param boardSize 보드 한 변의 크기 / Number of rows and columns
     */
    public GameManager(int boardSize) {
        if (boardSize <= 0) {
            throw new IllegalArgumentException("Board size must be positive.");
        }

        this.boardSize = boardSize;
        this.players = new ArrayList<>();
        this.gameNumber = 0;
        initializeGame();
    }

    /**
     * 플레이어를 등록한다. 최대 두 명까지 등록할 수 있다.
     * Registers a player. At most two players can join.
     *
     * @return 생성된 플레이어, 등록 불가능하면 null
     *         Created player, or null if registration is not allowed
     */
    public Player registerPlayer() {
        if (gameState != GameState.WAITING &&
            gameState != GameState.PLACING) {
            return null;
        }

        if (players.size() >= 2) {
            return null;
        }

        String playerId = "player" + (players.size() + 1);
        Player player = new Player(playerId, boardSize);
        players.add(player);

        if (players.size() == 2) {
            gameState = GameState.PLACING;
        }

        return player;
    }

    /**
     * 게임을 초기화한다.
     * Resets the game.
     *
     * 기존 플레이어 등록 및 진행 기록도 초기화한다.
     * Clears registered players and game progress.
     *
     * 초기화 후에는 플레이어를 다시 등록해야 한다.
     * Players must register again after initialization.
     */
    public void initializeGame() {
        players.clear();
        gameState = GameState.WAITING;
        currentTurnPlayerId = null;
        startedAtMillis = 0;
        totalTurns = 0;
        gameResult = null;
        gameNumber++;
    }

    /**
     * 플레이어의 함선 배치 요청을 처리한다.
     * Handles a player's ship placement request.
     *
     * 게임 상태를 확인한 후 Board에 배치를 위임한다.
     * Validates the game state and delegates to Board.
     *
     * @param playerId 플레이어 ID / Player ID
     * @param type 함선 종류 / Ship type
     * @param pos 시작 좌표 / Starting coordinate
     * @param direction 배치 방향 / Placement direction
     * @return 함선 배치 결과 / Placement result
     */
    public PlacementResult placeShip(String playerId, ShipType type,
                                     Coordinate pos, Direction direction) {

        Player player = findPlayer(playerId);

        if (player == null) {
            return new PlacementResult(
                false, null, ErrorCode.PLAYER_NOT_FOUND);
        }

        if (gameState != GameState.PLACING) {
            return new PlacementResult(
                false, null, ErrorCode.INVALID_GAME_STATE);
        }

        if (player.isReady()) {
            return new PlacementResult(
                false, null, ErrorCode.PLAYER_ALREADY_READY);
        }

        return player.getBoard().placeShip(type, pos, direction);
    }

    /**
     * 플레이어의 함선 이동 요청을 처리한다.
     * Handles a player's ship movement request.
     *
     * 게임 상태를 확인한 후 Board에 이동을 위임한다.
     * Validates the game state and delegates to Board.
     *
     * @param playerId 플레이어 ID / Player ID
     * @param shipId 이동할 함선 ID / ID of the ship to move
     * @param pos 새로운 시작 좌표 / New starting coordinate
     * @param direction 새로운 방향 / New placement direction
     * @return 함선 이동 결과 / Placement result
     */
    public PlacementResult moveShip(String playerId, String shipId,
                                    Coordinate pos, Direction direction) {

        Player player = findPlayer(playerId);

        if (player == null) {
            return new PlacementResult(
                false, shipId, ErrorCode.PLAYER_NOT_FOUND);
        }

        if (gameState != GameState.PLACING) {
            return new PlacementResult(
                false, shipId, ErrorCode.INVALID_GAME_STATE);
        }

        if (player.isReady()) {
            return new PlacementResult(
                false, shipId, ErrorCode.PLAYER_ALREADY_READY);
        }

        return player.getBoard().moveShip(shipId, pos, direction);
    }

    /**
     * 함선 배치를 완료한 플레이어를 준비 상태로 변경한다.
     * Marks a player as ready after all ships are placed.
     *
     * @param playerId 플레이어 ID / Player ID
     * @return 준비 처리에 성공하면 true, 아니면 false
     *         true if ready, otherwise false
     */
    public boolean setPlayerReady(String playerId) {

        if (gameState != GameState.PLACING) {
            return false;
        }

        Player player = findPlayer(playerId);

        if (player == null || !player.getBoard().allShipsPlaced()) {
            return false;
        }

        player.setReady(true);
        return true;
    }

    /**
     * 두 플레이어가 모두 준비되면 게임을 시작한다.
     * Starts the game when both players are ready.
     *
     * 첫 번째 등록 플레이어가 먼저 공격한다.
     * The first registered player attacks first.
     */
    public void startGame() {

        if (gameState != GameState.PLACING ||
            players.size() != 2) {
            return;
        }

        for (Player player : players) {
            if (!player.isReady() ||
                !player.getBoard().allShipsPlaced()) {
                return;
            }
        }

        gameState = GameState.PLAYING;
        currentTurnPlayerId = players.get(0).getId();
        startedAtMillis = System.currentTimeMillis();
        totalTurns = 1;
    }

    /**
     * 플레이어의 공격 요청을 처리한다.
     * Handles a player's attack request.
     *
     * 상대 Board에 공격을 전달하고 결과에 따라
     * 턴을 변경하거나 게임을 종료한다.
     *
     * Delegates the attack to the opponent's Board
     * and updates the turn or finishes the game.
     *
     * @param playerId 공격자 ID / Attacker's ID
     * @param target 공격 좌표 / Target coordinate
     * @return 공격 결과 / Attack result
     */
    public AttackResult attack(String playerId, Coordinate target) {

        if (gameState != GameState.PLAYING) {
            return new AttackResult(
                target, AttackStatus.INVALID,
                null, ErrorCode.INVALID_GAME_STATE);
        }

        Player attacker = findPlayer(playerId);

        if (attacker == null) {
            return new AttackResult(
                target, AttackStatus.INVALID,
                null, ErrorCode.PLAYER_NOT_FOUND);
        }

        if (!playerId.equals(currentTurnPlayerId)) {
            return new AttackResult(
                target, AttackStatus.INVALID,
                null, ErrorCode.NOT_YOUR_TURN);
        }

        // 상대 보드에 공격 요청
        Player defender = findOpponent(playerId);
        AttackResult result = defender.getBoard().receiveAttack(target);

        // 정상적인 공격 결과인 경우에만 진행 상태 갱신

        if (result.getStatus() == AttackStatus.HIT ||
            result.getStatus() == AttackStatus.MISS ||
            result.getStatus() == AttackStatus.SUNK) {

            if (defender.getBoard().allShipsSunk()) {
                finishGame(playerId);
            } else {
                updateTurn(result.getStatus());
            }
        }

        return result;
    }

    /**
     * 공격 결과에 따라 턴을 갱신한다.
     * Updates the turn based on the attack status.
     *
     * MISS면 턴을 교체하며, HIT와 SUNK는 추가 공격을 허용한다.
     * MISS switches turns; HIT and SUNK grant another attack.
     *
     * @param status 공격 상태 / Attack status
     */
    public void updateTurn(AttackStatus status) {

        if (gameState != GameState.PLAYING ||
            status != AttackStatus.MISS) {
            return;
        }

        Player opponent = findOpponent(currentTurnPlayerId);

        if (opponent != null) {
            currentTurnPlayerId = opponent.getId();
            totalTurns++;
        }
    }

    /**
     * 게임이 종료되었는지 확인한다.
     * Checks whether the game has finished.
     *
     * @return 종료되었으면 true, 아니면 false
     *         true if finished, otherwise false
     */
    public boolean isGameOver() {
        return gameState == GameState.FINISHED;
    }

    /**
     * 승자를 확정하고 게임 결과를 생성한다.
     * Finalizes the winner and creates a game result.
     *
     * 상대의 모든 함선이 침몰한 경우에만 종료한다.
     * Finishes only when all opposing ships have sunk.
     *
     * @param winnerId 승리자 ID / Winner's ID
     * @return 게임 결과, 종료할 수 없으면 null
     *         Game result, or null if the game cannot finish
     */
    public GameResult finishGame(String winnerId) {

        if (gameState == GameState.FINISHED) {
            return gameResult;
        }

        if (gameState != GameState.PLAYING) {
            return null;
        }

        Player winner = findPlayer(winnerId);
        Player loser = findOpponent(winnerId);

        if (winner == null || loser == null ||
            !loser.getBoard().allShipsSunk()) {
            return null;
        }

        long durationSeconds =
            (System.currentTimeMillis() - startedAtMillis) / 1000;

        gameResult = new GameResult(
            "game" + gameNumber,
            winner.getId(),
            loser.getId(),
            durationSeconds,
            totalTurns,
            LocalDateTime.now().toString()
        );

        gameState = GameState.FINISHED;
        return gameResult;
    }

    /**
     * 게임 종료 후 모든 함선을 공개한 보드를 반환한다.
     * Returns fully revealed boards after the game ends.
     *
     * 진행 중에는 빈 배열을 반환한다.
     * Returns an empty array while the game is running.
     *
     * @return 등록 순서의 보드 배열 또는 빈 배열
     *         Boards in registration order, or an empty array
     */
    public BoardView[] getRevealedBoards() {

        if (gameState != GameState.FINISHED ||
            players.size() != 2) {
            return new BoardView[0];
        }

        BoardView[] views = new BoardView[2];

        views[0] =
            players.get(0).getBoard().getRevealedBoardView();

        views[1] =
            players.get(1).getBoard().getRevealedBoardView();

        return views;
    }

    /**
     * 현재 턴의 플레이어 ID를 반환한다.
     * Returns the current turn player's ID.
     *
     * @return 현재 플레이어 ID, 게임 시작 전에는 null
     *         Current player ID, or null before the game starts
     */
    public String getCurrentTurnPlayerId() {
        return currentTurnPlayerId;
    }

    /**
     * 현재 게임 상태를 반환한다.
     * Returns the current game state.
     *
     * @return 게임 상태 / Game state
     */
    public GameState getGameState() {
        return gameState;
    }

    // 플레이어 ID로 등록된 플레이어를 찾는다.
    private Player findPlayer(String playerId) {

        if (playerId == null) {
            return null;
        }

        for (Player player : players) {
            if (playerId.equals(player.getId())) {
                return player;
            }
        }

        return null;
    }

    // 상대 플레이어를 찾는다.
    private Player findOpponent(String playerId) {

        if (playerId == null) {
            return null;
        }

        for (Player player : players) {
            if (!playerId.equals(player.getId())) {
                return player;
            }
        }

        return null;
    }
}

