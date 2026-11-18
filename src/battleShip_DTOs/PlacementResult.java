
package battleShip_DTOs;

import battleShip_Enums.ErrorCode;

/**
 * 함선 배치 및 이동 결과를 전달하는 DTO 클래스.
 * Represents the result of placing or moving a ship.
 *
 * 배치 성공 여부, 함선 ID, 오류 코드를 저장한다.
 * Stores the success status, ship ID, and error code.
 */
public class PlacementResult {

    private boolean success;
    private String shipId;
    private ErrorCode errorCode;

    /**
     * 함선 배치 또는 이동 결과 객체를 생성한다.
     * Creates a result object for ship placement or movement.
     *
     * @param success 성공 여부 / Whether the operation succeeded
     * @param shipId 대상 함선 ID / ID of the target ship
     * @param errorCode 오류 코드 / Error code, or null if successful
     */
    public PlacementResult(boolean success, String shipId, ErrorCode errorCode) {
        this.success = success;
        this.shipId = shipId;
        this.errorCode = errorCode;
    }

    /**
     * 함선 배치 또는 이동의 성공 여부를 반환한다.
     * Returns whether the placement or movement succeeded.
     *
     * @return 성공하면 true, 실패하면 false
     *         true if successful, otherwise false
     */
    public boolean isSuccess() {
        return success;
    }

    /**
     * 대상 함선의 ID를 반환한다.
     * Returns the ID of the target ship.
     *
     * 실패한 경우 null일 수 있다.
     * May be null if the operation failed.
     *
     * @return 함선 ID / Ship ID
     */
    public String getShipId() {
        return shipId;
    }

    /**
     * 오류 코드를 반환한다.
     * Returns the error code.
     *
     * 성공한 경우 null을 반환한다.
     * Returns null if the operation succeeded.
     *
     * @return 오류 코드 / Error code
     */
    public ErrorCode getErrorCode() {
        return errorCode;
    }
}
