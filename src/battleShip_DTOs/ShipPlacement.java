package battleShip_DTOs;

import battleShip_Enums.Direction;
import battleShip_Enums.ShipType;

/**
 * 함선 배치 정보를 전달하는 DTO.
 * DTO containing ship placement information.
 */
public class ShipPlacement {

    private final String shipId;
    private final ShipType type;
    private final int startRow;
    private final int startCol;
    private final Direction direction;

    public ShipPlacement(String shipId, ShipType type,
                         int startRow, int startCol,
                         Direction direction) {

        this.shipId = shipId;
        this.type = type;
        this.startRow = startRow;
        this.startCol = startCol;
        this.direction = direction;
    }

    public String getShipId() {
        return shipId;
    }

    public ShipType getType() {
        return type;
    }

    public int getStartRow() {
        return startRow;
    }

    public int getStartCol() {
        return startCol;
    }

    public Direction getDirection() {
        return direction;
    }
}