package battleShip_Controllers;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import battleShip.Player;
import battleShip_DTOs.GameResult;
import battleShip_DTOs.DiceResult;
import battleShip_Enums.GameState;
import battleShip_Enums.GameMode;


/**
 * Controller들이 공유하는 게임 상태와 데이터를 관리한다.
 * Manages game state and data shared by controllers.
 */
public class GameContext {

    final int boardSize;
    final List<Player> players;
    final GameMode gameMode;

    GameState gameState;
    String currentTurnPlayerId;
    long startedAtMillis;
    int totalTurns;
    String gameId;
    GameResult gameResult;
    DiceResult diceResult;

    public GameContext(int boardSize) {
        this(boardSize, GameMode.PVP);
    }

    public GameContext(int boardSize, GameMode gameMode) {

        if (boardSize <= 0) {
            throw new IllegalArgumentException(
                "Board size must be positive.");
        }

        if (gameMode == null) {
            throw new IllegalArgumentException(
                "Game mode must not be null.");
        }

        this.boardSize = boardSize;
        this.players = new ArrayList<>();
        this.gameMode = gameMode;
    }

    // ===== 게임 초기화 / Game Reset =====

    /**
     * 기존 경기 데이터를 초기화하고 새로운 UUID를 생성한다.
     * Clears previous game data and generates a new UUID.
     */
    void reset() {
        players.clear();
        gameState = GameState.WAITING;
        currentTurnPlayerId = null;
        startedAtMillis = 0;
        totalTurns = 0;
        gameResult = null;
        diceResult = null;

        gameId = UUID.randomUUID().toString();
    }

    // ===== 플레이어 검색 / Player Lookup =====

    /**
     * ID에 해당하는 플레이어를 찾으며, 없으면 null을 반환한다.
     * Finds a player by ID, or returns null if not found.
     */
    Player findPlayer(String playerId) {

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

    /**
     * 주어진 ID와 다른 플레이어를 반환한다.
     * Returns the player whose ID differs from the given ID.
     */
    Player findOpponent(String playerId) {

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

    // ===== 상태 조회 / State Access =====

    public GameState getGameState() {
        return gameState;
    }

    public String getCurrentTurnPlayerId() {
        return currentTurnPlayerId;
    }

    public String getGameId() {
        return gameId;
    }
    
    public DiceResult getDiceResult() {
        return diceResult;
    }
    
    /**
     * 현재 대전 모드를 반환한다.
     * Returns the current game mode.
     */
    public GameMode getGameMode() {
        return gameMode;
    }

    /**
     * 컴퓨터 플레이어의 ID를 반환한다.
     * Returns the computer player's ID.
     */
    public String getBotPlayerId() {

        if (gameMode != GameMode.PVE || players.size() != 2) {
            return null;
        }

        return players.get(1).getId();
    }
}