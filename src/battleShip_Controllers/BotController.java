package battleShip_Controllers;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import battleShip.Coordinate;
import battleShip_DTOs.AttackResult;
import battleShip_DTOs.BoardView;
import battleShip_Enums.AttackStatus;
import battleShip_Enums.ErrorCode;
import battleShip_Enums.GameMode;
import battleShip_Enums.GameState;

/**
 * 컴퓨터 플레이어의 공격 행동을 관리한다.
 * Manages the computer player's attack behavior.
 */
public class BotController {

    private final GameContext context;
    private final BattleController battleController;
    private final Random random;

    public BotController(GameContext context,
                         BattleController battleController) {

        this.context = context;
        this.battleController = battleController;
        this.random = new Random();
    }

    /**
     * 컴퓨터의 공격 가능 좌표 중 하나를 선택한다.
     * Selects a random available attack coordinate.
     */
    private Coordinate selectAttackCoordinate(String botId) {

        BoardView view =
            battleController.getOpponentBoardView(botId);

        if (view == null) {
            return null;
        }

        List<Coordinate> availableTargets = new ArrayList<>();

        // 공격 가능한 좌표를 수집한다.
        // Collect available attack coordinates.
        for (int row = 0; row < view.getSize(); row++) {
            for (int col = 0; col < view.getSize(); col++) {

                if (view.getCellState(row, col)
                        == BoardView.UNKNOWN) {

                    availableTargets.add(
                        new Coordinate(row, col));
                }
            }
        }

        if (availableTargets.isEmpty()) {
            return null;
        }

        int index = random.nextInt(availableTargets.size());

        return availableTargets.get(index);
    }

    /**
     * 컴퓨터의 턴에서 한 번의 공격을 수행한다.
     * Performs one attack during the computer's turn.
     */
    public AttackResult performBotAttack() {

        if (context.getGameMode() != GameMode.PVE ||
            context.getGameState() != GameState.PLAYING) {

            return new AttackResult(
                null, AttackStatus.INVALID,
                null, ErrorCode.INVALID_GAME_STATE);
        }

        String botId = context.getBotPlayerId();

        if (botId == null) {
            return new AttackResult(
                null, AttackStatus.INVALID,
                null, ErrorCode.PLAYER_NOT_FOUND);
        }

        if (!botId.equals(context.getCurrentTurnPlayerId())) {
            return new AttackResult(
                null, AttackStatus.INVALID,
                null, ErrorCode.NOT_YOUR_TURN);
        }

        Coordinate target = selectAttackCoordinate(botId);

        if (target == null) {
            return new AttackResult(
                null, AttackStatus.INVALID,
                null, ErrorCode.INVALID_GAME_STATE);
        }

        // 실제 공격 판정은 BattleController에 위임한다.
        // Delegate attack processing to BattleController.
        return battleController.attack(botId, target);
    }
}