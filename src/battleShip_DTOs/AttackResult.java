package battleShip_DTOs;

import battleShip.Coordinate;
import battleShip_Enums.AttackStatus;
import battleShip_Enums.ErrorCode;

/**
 * 공격 결과를 전달하는 DTO.
 * Stores and transfers the result of an attack.
 */
public class AttackResult {

    // 공격 좌표 / Attacked coordinate
    private final Coordinate coordinate;

    // 공격 상태 / Attack status
    private final AttackStatus status;

    // 침몰한 함선 ID / Sunk ship ID
    private final String sunkShipId;

    // 오류 코드 / Error code
    private final ErrorCode errorCode;

    /**
     * 공격 결과 객체를 생성한다.
     * Creates an attack result.
     *
     * @param coordinate Attacked coordinate
     * @param status Attack status
     * @param sunkShipId ID of the sunk ship, or null
     * @param errorCode Error code, or null
     */
    public AttackResult(Coordinate coordinate, AttackStatus status,
                        String sunkShipId, ErrorCode errorCode) {
        this.coordinate = coordinate;
        this.status = status;
        this.sunkShipId = sunkShipId;
        this.errorCode = errorCode;
    }

    /** 공격 좌표 반환 / Returns the attacked coordinate. */
    public Coordinate getCoordinate() {
        return coordinate;
    }

    /** 공격 상태 반환 / Returns the attack status. */
    public AttackStatus getStatus() {
        return status;
    }

    /** 침몰한 함선 ID 반환 / Returns the sunk ship ID. */
    public String getSunkShipId() {
        return sunkShipId;
    }

    /** 오류 코드 반환 / Returns the error code. */
    public ErrorCode getErrorCode() {
        return errorCode;
    }
}
