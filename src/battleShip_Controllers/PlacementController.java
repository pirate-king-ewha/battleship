package battleShip_Controllers;

import battleShip.Coordinate;
import battleShip.Player;
import battleShip_DTOs.PlacementResult;
import battleShip_Enums.Direction;
import battleShip_Enums.ErrorCode;
import battleShip_Enums.GameState;
import battleShip_Enums.ShipType;

/**
 * 함선 배치 및 이동 요청을 검증하고 Board에 위임한다.
 * Validates placement and movement requests and delegates to Board.
 */
public class PlacementController {

    private final GameContext context;

    public PlacementController(GameContext context) {
        this.context = context;
    }

    /**
     * 배치 단계에서 준비 완료 전인 경우에만 배치할 수 있다.
     * Allows placement only during the placement phase and before readiness.
     */
    public PlacementResult placeShip(
            String playerId, ShipType type,
            Coordinate pos, Direction direction) {

        Player player = context.findPlayer(playerId);

        if (player == null) {
            return new PlacementResult(
                false, null, ErrorCode.PLAYER_NOT_FOUND);
        }

        if (context.gameState != GameState.PLACING) {
            return new PlacementResult(
                false, null, ErrorCode.INVALID_GAME_STATE);
        }

        if (player.isReady()) {
            return new PlacementResult(
                false, null, ErrorCode.PLAYER_ALREADY_READY);
        }

        return player.getBoard().placeShip(
            type, pos, direction);
    }

    /**
     * 배치 단계에서 준비 완료 전인 경우에만 이동할 수 있다.
     * Allows movement only during the placement phase and before readiness.
     */
    public PlacementResult moveShip(
            String playerId, String shipId,
            Coordinate pos, Direction direction) {

        Player player = context.findPlayer(playerId);

        if (player == null) {
            return new PlacementResult(
                false, shipId, ErrorCode.PLAYER_NOT_FOUND);
        }

        if (context.gameState != GameState.PLACING) {
            return new PlacementResult(
                false, shipId, ErrorCode.INVALID_GAME_STATE);
        }

        if (player.isReady()) {
            return new PlacementResult(
                false, shipId, ErrorCode.PLAYER_ALREADY_READY);
        }

        return player.getBoard().moveShip(
            shipId, pos, direction);
    }
}