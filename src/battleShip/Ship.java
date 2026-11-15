package battleShip;

import java.util.ArrayList;
import java.util.List;

import battleShip_Enums.ShipType;

/**
 * 배틀쉽 게임의 함선 한 척을 나타내는 클래스.
 * Represents a single ship in the Battleship game.
 * 
 * 함선의 종류, 위치, 피격 상태를 관리한다.
 * Manages the ship's type, positions, and hit records.
 */
public class Ship {
    
    private final String shipId;
    private final ShipType type;
    private List<Coordinate> positions;
    private List<Coordinate> hitPositions;

    /**
     * 함선을 생성하고 피격 기록을 초기화한다.
     * Creates a ship and initializes its hit records.
     *
     * 전달받은 좌표 목록은 복사하여 저장한다.
     * Stores a copy of the provided position list.
     *
     * @param shipId 함선 고유 ID / Unique ship ID
     * @param type 함선 종류 / Ship type
     * @param positions 초기 점유 좌표 / Initial ship positions
     */
    public Ship(String shipId, ShipType type, List<Coordinate> positions) {
        this.shipId = shipId;
        this.type = type;
        this.positions = new ArrayList<>(positions);
        this.hitPositions = new ArrayList<>();
    }

    /**
     * 함선의 고유 ID를 반환한다.
     * Returns the unique ship ID.
     *
     * @return 함선 ID / Ship ID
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
     * 
     * @return 점유 칸 수 / Number of occupied cells
     */
    public int getSize() {
        return positions.size();
    }

    /**
     * 함선의 점유 좌표 목록을 반환한다.
     * Returns the ship's occupied positions.
     *
     * 외부에서 원본 목록을 변경하지 못하도록 복사본을 반환한다.
     * Returns a copy to prevent external modification.
     *
     * @return 점유 좌표 목록의 복사본 / Copy of occupied positions
     */
    public List<Coordinate> getPositions() {
        return new ArrayList<>(positions);
    }

    /**
     * 게임 시작 전 함선의 위치를 변경한다.
     * Updates ship positions before the game starts.
     *
     * Board에서 배치 유효성을 확인한 후 호출해야 한다.
     * Call only after Board validates the placement.
     *
     * @param positions 새로운 점유 좌표 / New ship positions
     */
    public void setPositions(List<Coordinate> positions) {
        this.positions = new ArrayList<>(positions);
    }

    /**
     * 함선이 특정 좌표를 차지하는지 확인한다.
     * Checks whether the ship occupies a given coordinate.
     *
     * @param target 확인할 좌표 / Coordinate to check
     * @return 포함하면 true, 아니면 false
     *         true if occupied, otherwise false
     */
    public boolean contains(Coordinate target) {
        if (target == null) return false;

        for (Coordinate pos : positions) {
            if (target.equals(pos)) return true;
        }

        return false;
    }

    /**
     * 공격받은 좌표의 피격 상태를 기록한다.
     * Records a hit at the given coordinate.
     *
     * 함선에 포함되지 않거나 이미 피격된 좌표는 기록하지 않는다.
     * Rejects coordinates outside the ship or already hit.
     *
     * @param target 공격받은 좌표 / Attacked coordinate
     * @return 새로운 피격 기록에 성공하면 true, 아니면 false
     *         true if a new hit is recorded, otherwise false
     */
    public boolean receiveHit(Coordinate target) {
        if (target == null) return false;

        // 중복 피격 검사
        for (Coordinate hit : hitPositions) {
            if (target.equals(hit)) return false;
        }

        // 유효한 피격 기록
        if (contains(target)) {
            hitPositions.add(target);
            return true;
        }

        return false;
    }

    /**
     * 함선의 모든 칸이 피격되었는지 확인한다.
     * Checks whether all occupied cells have been hit.
     *
     * 점유 좌표가 없으면 침몰한 것으로 판단하지 않는다.
     * A ship with no occupied cells is not considered sunk.
     *
     * @return 침몰했으면 true, 아니면 false
     *         true if sunk, otherwise false
     */
    public boolean isSunk() {
        return positions.size() > 0
                && positions.size() == hitPositions.size();
    }
}
