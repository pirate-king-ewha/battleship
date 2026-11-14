package battleShip;

import java.util.ArrayList;
import java.util.List;

/**
 * 배틀쉽 게임의 함선 한 척을 나타내는 클래스.
 * Represents a single ship in the Battleship game.
 * 함선의 종류, 위치, 피격 상태를 관리한다.
 * Manages the ship's type, positions, and hit records.
 */
public class Ship {

    // 함선 ID와 종류 / Ship ID and type
    private final String shipId;
    private final ShipType type;

    // 점유 좌표와 피격 좌표 / Occupied and hit positions
    private List<Coordinate> positions;
    private List<Coordinate> hitPositions;

    /**
     * 함선을 생성하고 피격 기록을 초기화한다.
     * Creates a ship and initializes its hit records.
     *
     * @param shipId Unique ship ID
     * @param type Ship type
     * @param positions Initial ship positions
     */
    public Ship(String shipId, ShipType type,
                List<Coordinate> positions) {
        this.shipId = shipId;
        this.type = type;
        this.positions = new ArrayList<>(positions);
        this.hitPositions = new ArrayList<>();
    }

    /**
     * 함선 ID를 반환한다.
     * Returns the ship ID.
     */
    public String getId() {
        return shipId;
    }

    /**
     * 함선 종류를 반환한다.
     * Returns the ship type.
     */
    public ShipType getType() {
        return type;
    }

    /**
     * 함선이 차지하는 칸의 개수를 반환한다.
     * Returns the number of occupied cells.
     */
    public int getSize() {
        return positions.size();
    }

    /**
     * 함선 좌표 목록의 복사본을 반환한다.
     * Returns a copy of the ship's positions.
     *
     * @return Copy of occupied positions
     */
    public List<Coordinate> getPositions() {
        return new ArrayList<>(positions);
    }

    /**
     * 함선 위치를 변경하고 피격 기록을 초기화한다.
     * Updates ship positions and clears hit records.
     *
     * Board에서 배치 유효성을 확인한 후에만 호출한다.
     * Call only after Board validates the placement.
     * 게임 시작 후에는 호출하지 않는다.
     * Must not be called after the game starts.
     *
     * @param positions New ship positions
     */
    public void setPositions(List<Coordinate> positions) {
        this.positions = new ArrayList<>(positions);
        this.hitPositions.clear();
    }

    /**
     * 함선이 특정 좌표를 차지하는지 확인한다.
     * Checks whether the ship occupies a coordinate.
     *
     * @param target Coordinate to check
     * @return true if the ship occupies the coordinate
     */
    public boolean contains(Coordinate target) {
        if (target == null) return false;

        for (Coordinate pos : positions) {
            if (target.equals(pos)) return true;
        }

        return false;
    }

    /**
     * 새로운 피격을 기록하고 중복 피격을 방지한다.
     * Records a new hit and prevents duplicate hits.
     *
     * @param target Attacked coordinate
     * @return true if a new hit is recorded
     */
    public boolean receiveHit(Coordinate target) {
        if (target == null) return false;

        // 중복 피격 검사 / Check for duplicate hits
        for (Coordinate hit : hitPositions) {
            if (target.equals(hit)) return false;
        }

        // 유효한 피격 기록 / Record a valid hit
        if (contains(target)) {
            hitPositions.add(target);
            return true;
        }

        return false;
    }

    /**
     * 함선의 모든 칸이 피격되었는지 확인한다.
     * Checks whether all ship cells have been hit.
     *
     * @return true if the ship is sunk
     */
    public boolean isSunk() {
        return positions.size() > 0
                && positions.size() == hitPositions.size();
    }
}
