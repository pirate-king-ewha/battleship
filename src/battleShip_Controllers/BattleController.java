package battleShip_Controllers;

import java.time.LocalDateTime;

import battleShip.Coordinate;
import battleShip.Player;
import battleShip_DTOs.AttackResult;
import battleShip_DTOs.BoardView;
import battleShip_DTOs.GameResult;
import battleShip_Enums.AttackStatus;
import battleShip_Enums.ErrorCode;
import battleShip_Enums.GameState;
import battleShip_Enums.ShipType;

/**
 * 공격 처리, 턴 관리 및 경기 종료를 담당한다.
 * Manages attacks, turns, and game completion.
 */
public class BattleController {

    private final GameContext context;

    public BattleController(GameContext context) {
        this.context = context;
    }

    // ===== 공격 처리 / Attack Handling =====

    /**
     * 공격 요청을 검증하고 결과에 따라 게임 상태를 갱신한다.
     * Validates attacks and updates game state based on the result.
     */
    public AttackResult attack(
            String playerId, Coordinate target) {

        if (context.gameState != GameState.PLAYING) {
            return new AttackResult(
                target, AttackStatus.INVALID,
                null, ErrorCode.INVALID_GAME_STATE);
        }

        Player attacker = context.findPlayer(playerId);

        if (attacker == null) {
            return new AttackResult(
                target, AttackStatus.INVALID,
                null, ErrorCode.PLAYER_NOT_FOUND);
        }

        if (!playerId.equals(context.currentTurnPlayerId)) {
            return new AttackResult(
                target, AttackStatus.INVALID,
                null, ErrorCode.NOT_YOUR_TURN);
        }

        Player defender = context.findOpponent(playerId);

        AttackResult result =
            defender.getBoard().receiveAttack(target);
        
        if (result.getStatus() != AttackStatus.INVALID) {

            // 공격 통계 갱신 / Update attack statistics
            attacker.recordAttack(result.getStatus());

            // 이하 기존 승패 판단 및 턴 전환 코드 유지
        }

        // 유효한 공격만 게임 진행 상태에 반영한다.
        // Only valid attacks affect game progression.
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

    // ===== 턴 관리 / Turn Management =====

    /**
     * MISS인 경우에만 턴을 교체한다.
     * Switches turns only when the attack results in a MISS.
     */
    public void updateTurn(AttackStatus status) {

        if (context.gameState != GameState.PLAYING ||
            status != AttackStatus.MISS) {
            return;
        }

        Player opponent =
            context.findOpponent(context.currentTurnPlayerId);

        if (opponent != null) {
            context.currentTurnPlayerId = opponent.getId();
            context.totalTurns++;
        }
    }

    // ===== 경기 종료 / Game Completion =====

    public boolean isGameOver() {
        return context.gameState == GameState.FINISHED;
    }

    /**
     * 상대 함선이 모두 침몰하면 경기 결과를 생성한다.
     * Creates a game result when all opposing ships are sunk.
     */
    public GameResult finishGame(String winnerId) {

        // 이미 종료된 경기의 결과를 다시 생성하지 않는다.
        // Reuse the result if the game has already finished.
        if (context.gameState == GameState.FINISHED) {
            return context.gameResult;
        }

        if (context.gameState != GameState.PLAYING) {
            return null;
        }

        Player winner = context.findPlayer(winnerId);
        Player loser = context.findOpponent(winnerId);

        if (winner == null || loser == null ||
            !loser.getBoard().allShipsSunk()) {
            return null;
        }

        return recordResult(winner, loser);
    }

    public GameResult surrender(String playerId) {
        Player loser = context.findPlayer(playerId);
        Player winner = context.findOpponent(playerId);
        if (context.gameState != GameState.PLAYING || loser == null || winner == null) return null;
        return recordResult(winner, loser);
    }

    private GameResult recordResult(Player winner, Player loser) {
        long durationSeconds =
            (System.currentTimeMillis()
            - context.startedAtMillis) / 1000;

        context.gameResult = new GameResult(
            context.gameId,
            winner.getId(),
            loser.getId(),
            durationSeconds,
            context.totalTurns,
            LocalDateTime.now().toString()
        );

        context.gameState = GameState.FINISHED;

        return context.gameResult;
    }

    // ===== 종료 후 보드 공개 / Board Reveal =====

    /**
     * 경기 종료 후에만 모든 함선의 위치를 공개한다.
     * Reveals all ship positions only after the game finishes.
     */
    public BoardView[] getRevealedBoards() {

        if (context.gameState != GameState.FINISHED ||
            context.players.size() != 2) {
            return new BoardView[0];
        }

        BoardView[] views = new BoardView[2];

        views[0] = context.players.get(0)
            .getBoard().getRevealedBoardView();

        views[1] = context.players.get(1)
            .getBoard().getRevealedBoardView();

        return views;
    }
    
    // ===== 보드 상태 조회 / Board View Access =====

    /**
     * 자신의 전체 보드 상태를 반환한다.
     * Returns the player's full board view.
     */
    public BoardView getOwnBoardView(String playerId) {

        Player player = context.findPlayer(playerId);

        if (player == null) {
            return null;
        }

        return player.getBoard().getOwnBoardView();
    }

    /**
     * 상대방의 미공격 함선 위치를 제외한 보드를 반환한다.
     * Returns the opponent's public board view, hiding unhit ships.
     */
    public BoardView getOpponentBoardView(String playerId) {

        Player player = context.findPlayer(playerId);

        if (player == null) {
            return null;
        }

        Player opponent = context.findOpponent(playerId);

        if (opponent == null) {
            return null;
        }

        return opponent.getBoard().getPublicBoardView();
    }
    
    /**
     * 플레이어의 전체 공격 횟수를 조회한다.
     * Returns the player's total shots.
     */
    public int getTotalShots(String playerId) {

        Player player = context.findPlayer(playerId);

        if (player == null) {
            return -1;
        }

        return player.getTotalShots();
    }

    /**
     * 플레이어의 명중 횟수를 조회한다.
     * Returns the player's successful hits.
     */
    public int getHitShots(String playerId) {

        Player player = context.findPlayer(playerId);

        if (player == null) {
            return -1;
        }

        return player.getHitShots();
    }

    /**
     * 플레이어의 명중률을 조회한다.
     * Returns the player's hit accuracy.
     */
    public double getHitAccuracy(String playerId) {

        Player player = context.findPlayer(playerId);

        if (player == null) {
            return -1.0;
        }

        return player.getHitAccuracy();
    }

    /**
     * 플레이어의 전체 생존 함선 수를 조회한다.
     * Returns the player's total surviving ships.
     */
    public int getRemainingShipCount(String playerId) {

        Player player = context.findPlayer(playerId);

        if (player == null) {
            return -1;
        }

        return player.getBoard().getRemainingShipCount();
    }

    /**
     * 플레이어의 종류별 생존 함선 수를 조회한다.
     * Returns the player's surviving ships by type.
     */
    public int getRemainingShipCount(String playerId,
                                     ShipType type) {

        Player player = context.findPlayer(playerId);

        if (player == null || type == null) {
            return -1;
        }

        return player.getBoard().getRemainingShipCount(type);
    }
    
}
