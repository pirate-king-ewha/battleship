package battleShip;

import java.util.ArrayList;
import java.util.List;

import battleShip_DTOs.AttackResult;
import battleShip_DTOs.BoardView;
import battleShip_DTOs.PlacementResult;
import battleShip_Enums.AttackStatus;
import battleShip_Enums.Direction;
import battleShip_Enums.ErrorCode;
import battleShip_Enums.ShipType;

import java.util.Random;
import battleShip_DTOs.ShipPlacement;

/**
 * 배틀쉽 게임에서 한 플레이어의 보드를 관리하는 클래스.
 * Manages a player's board in the Battleship game.
 *
 * 함선의 배치와 이동, 공격 기록, 보드 상태 조회를 담당한다.
 * Handles ship placement, movement, attack records, and board views.
 */
public class Board {

    private final int size;
    private final List<Ship> ships;
    private final boolean[][] attacked;
    private final boolean[][] autoRevealed; // 추가

    /**
     * 지정한 크기의 빈 보드를 생성한다.
     * Creates an empty board of the given size.
     *
     * @param size 보드의 한 변의 크기 / Number of rows and columns
     */
    public Board(int size) {
        this.size = size;
        this.ships = new ArrayList<>();
        this.attacked = new boolean[size][size];
        this.autoRevealed = new boolean[size][size]; // 추가
    }

    /**
     * 함선을 지정한 위치에 배치할 수 있는지 확인한다.
     * Checks whether a ship can be placed at the given position.
     *
     * 보드 범위, 다른 함선과의 겹침 및 인접 여부를 검사한다.
     * Checks boundaries, overlap, and adjacency with other ships.
     *
     * @param type 함선 종류 / Ship type
     * @param pos 시작 좌표 / Starting coordinate
     * @param direction 배치 방향 / Placement direction
     * @return 배치 가능하면 true, 아니면 false / true if placement is valid
     */
    public boolean canPlaceShip(ShipType type, Coordinate pos,
                                Direction direction) {
        if (type == null || pos == null || direction == null) {
            return false;
        }
        
        // 추가: 함선 종류별 최대 배치 수량 검사
        if (countShipsOfType(type) >= getMaxShipCount(type)) {
            return false;
        }

        List<Coordinate> positions = createPositions(type, pos, direction);

        for (Coordinate current : positions) {
            if (!current.isValid(size)) {
                return false;
            }
        }
        
        //중복된 위치에 함선이 있는지 확인
        if (isOverlapping(positions, null)) {
            return false;
        }
        
        //인접한 위치에 함선이 있는지 확인
        if (isAdjacent(positions, null)) {
            return false;
        }

        return true;
    }

    /**
     * 새로운 함선을 보드에 배치한다.
     * Places a new ship on the board.
     *
     * 배치에 성공하면 함선을 생성하여 목록에 추가한다.
     * On success, creates a ship and adds it to the board.
     *
     * @param type 함선 종류 / Ship type
     * @param pos 시작 좌표 / Starting coordinate
     * @param direction 배치 방향 / Placement direction
     * @return 성공 여부, 함선 ID 및 오류 코드 / Placement result
     */
    
    
    public PlacementResult placeShip(ShipType type, Coordinate pos,
                                     Direction direction) {
        if (!canPlaceShip(type, pos, direction)) {
            return new PlacementResult(false, null, ErrorCode.INVALID_PLACEMENT);
        }

        List<Coordinate> positions = createPositions(type, pos, direction);
        String shipId = "ship" + (ships.size() + 1);
        Ship ship = new Ship(shipId, type, positions);
        ships.add(ship);

        return new PlacementResult(true, shipId, null);
    }
    
    /**
     * 전체 함선을 무작위로 배치한다.
     * Randomly places the entire fleet.
     *
     * 모든 함선 배치 성공 시 기존 함선을 교체한다.
     * Replaces existing ships only when the entire fleet is placed.
     *
     * @return 함선 배치 정보 목록, 실패 시 null
     *         List of ship placements, or null on failure
     */
    public List<ShipPlacement> randomPlaceAllShips() {

        // 보드 크기 검사 / Check board size
        if (size < ShipType.BATTLESHIP.getSize()) {
            return null;
        }

        // 공격 기록이 있는 보드의 재배치 방지 / Prevent replacing an attacked board
        for (int row = 0; row < size; row++) {
            for (int col = 0; col < size; col++) {
                if (attacked[row][col] || autoRevealed[row][col]) {
                    return null;
                }
            }
        }

        Random random = new Random();

        ShipType[] types = {
            ShipType.BATTLESHIP,
            ShipType.CRUISER,
            ShipType.DESTROYER,
            ShipType.SUBMARINE
        };

        // 전체 배치 최대 100회 시도 / Try up to 100 complete placements
        for (int attempt = 0; attempt < 100; attempt++) {

            Board candidate = new Board(size);
            List<ShipPlacement> placements = new ArrayList<>();

            boolean success = true;

            for (ShipType type : types) {

                int count = getMaxShipCount(type);

                for (int i = 0; i < count; i++) {

                    ShipPlacement placement =
                        candidate.placeRandomShip(type, random);

                    if (placement == null) {
                        success = false;
                        break;
                    }

                    placements.add(placement);
                }

                if (!success) {
                    break;
                }
            }

            // 전체 배치 성공 시 기존 함선 교체 / Replace ships on complete success
            if (success && candidate.allShipsPlaced()) {

                ships.clear();
                ships.addAll(candidate.ships);

                return placements;
            }
        }

        return null;
    }
    
    /**
     * 함선 한 척을 무작위로 배치한다.
     * Randomly places a single ship.
     *
     * @return 배치 정보, 실패 시 null
     *         Ship placement information, or null on failure
     */
    private ShipPlacement placeRandomShip(ShipType type,
                                          Random random) {

        // 함선 한 척당 최대 100회 시도 / Try up to 100 times per ship
        for (int attempt = 0; attempt < 100; attempt++) {

            int row = random.nextInt(size);
            int col = random.nextInt(size);

            Direction direction;

            if (random.nextBoolean()) {
                direction = Direction.HORIZONTAL;
            } else {
                direction = Direction.VERTICAL;
            }

            Coordinate pos = new Coordinate(row, col);

            // 기존 배치 기능 재사용 / Reuse existing placement logic
            PlacementResult result = placeShip(type, pos, direction);

            if (result.isSuccess()) {

                return new ShipPlacement(
                    result.getShipId(),
                    type,
                    row,
                    col,
                    direction
                );
            }
        }

        return null;
    }

    /**
     * 기존 함선의 위치와 방향을 변경한다.
     * Moves an existing ship to a new position and direction.
     *
     * 이동할 함선 자신은 겹침 및 인접 검사에서 제외한다.
     * Excludes the moving ship from overlap and adjacency checks.
     * 게임 시작 후에는 호출하지 않도록 외부에서 제어해야 한다.
     * The caller must prevent movement after the game starts.
     *
     * @param shipId 이동할 함선 ID / ID of the ship to move
     * @param pos 새로운 시작 좌표 / New starting coordinate
     * @param direction 새로운 배치 방향 / New placement direction
     * @return 성공 여부, 함선 ID 및 오류 코드 / Placement result
     */
    public PlacementResult moveShip(String shipId, Coordinate pos,
                                    Direction direction) {
    	
    	//인자 제대로 들어왔는지 확인
        if (shipId == null || pos == null || direction == null) {
            return new PlacementResult(false, shipId, ErrorCode.INVALID_INPUT);
        }

        // 이동할 함선 검색
        Ship targetShip = null;
        for (Ship ship : ships) {
            if (shipId.equals(ship.getId())) {
                targetShip = ship;
                break;
            }
        }

        if (targetShip == null) {
            return new PlacementResult(false, shipId, ErrorCode.SHIP_NOT_FOUND);
        }
        
        // 위치시키고자하는 좌표들
        List<Coordinate> positions = createPositions(
                targetShip.getType(), pos, direction);
        
        //보드 크기 유효한지 확인
        for (Coordinate current : positions) {
            if (!current.isValid(size)) {
                return new PlacementResult(false, shipId, ErrorCode.INVALID_PLACEMENT);
            }
        }

        // 자기 자신을 제외하고 검사
        if (isOverlapping(positions, shipId)) {
            return new PlacementResult(false, shipId, ErrorCode.INVALID_PLACEMENT);
        }

        if (isAdjacent(positions, shipId)) {
            return new PlacementResult(false, shipId, ErrorCode.INVALID_PLACEMENT);
        }
        
        //좌표 세팅
        targetShip.setPositions(positions);
        return new PlacementResult(true, shipId, null);
    }

    /**
     * 이미 공격했거나 자동 공개된 좌표인지 확인한다.
     * Checks whether a coordinate has been attacked
     * or automatically revealed.
     *
     * @param target 확인할 좌표 / Coordinate to check
     * @return 재공격할 수 없는 좌표이면 true
     */
    public boolean isAlreadyAttacked(Coordinate target) {
        if (target == null || !target.isValid(size)) {
            return false;
        }

        return attacked[target.getRow()][target.getCol()]
                || autoRevealed[target.getRow()][target.getCol()];
    }

    /**
     * 지정한 좌표에 대한 공격을 처리한다.
     * Processes an attack at the given coordinate.
     *
     * 중복 공격은 기록하지 않으며, 명중·빗나감·침몰 결과를 반환한다.
     * Rejects duplicate attacks and returns HIT, MISS, or SUNK.
     *
     * @param target 공격 좌표 / Attacked coordinate
     * @return 공격 상태 및 오류 정보 / Attack result
     */
    public AttackResult receiveAttack(Coordinate target) {
    	//조건 오류
        if (target == null || !target.isValid(size)) {
            return new AttackResult(
                    target, AttackStatus.INVALID, null, ErrorCode.INVALID_POSITION);
        }

        if (isAlreadyAttacked(target)) {
            return new AttackResult(
                    target, AttackStatus.INVALID, null, ErrorCode.ALREADY_ATTACKED);
        }
        
        //그 외는 공격 성공 => 받은 공격 좌표에 포함시키기
        attacked[target.getRow()][target.getCol()] = true;

        for (Ship ship : ships) {
            if (ship.contains(target)) { // 함선이 특정 좌표를 포함하는지
                ship.receiveHit(target); // 공격받은 좌표의 피격 상태 기록

                if (ship.isSunk()) {

                    // 추가: 침몰한 함선 주변의 물 칸 자동 공개
                    revealAdjacentWater(ship);

                    return new AttackResult(
                        target, AttackStatus.SUNK, ship.getId(), null);
                }

                return new AttackResult(target, AttackStatus.HIT, null, null);
            }
        }

        return new AttackResult(target, AttackStatus.MISS, null, null);
    }

    /**
     * 정해진 종류와 수량의 함선이 모두 배치되었는지 확인한다.
     * Checks whether all required ships have been placed.
     *
     * 현재 구성: BATTLESHIP 1척, CRUISER 2척,
     * DESTROYER 3척, SUBMARINE 4척 (총 10척, 20칸).
     * Current fleet: 1 battleship, 2 cruisers,
     * 3 destroyers, and 4 submarines (10 ships, 20 cells).
     *
     * @return 모든 함선이 배치되었으면 true / true if the fleet is complete
     */
    public boolean allShipsPlaced() {
        int battleship = 0;
        int cruiser = 0;
        int destroyer = 0;
        int submarine = 0;

        for (Ship ship : ships) {
            if (ship.getSize() != ship.getType().getSize()) {
                return false;
            }

            if (ship.getType() == ShipType.BATTLESHIP) {
                battleship++;
            } else if (ship.getType() == ShipType.CRUISER) {
                cruiser++;
            } else if (ship.getType() == ShipType.DESTROYER) {
                destroyer++;
            } else if (ship.getType() == ShipType.SUBMARINE) {
                submarine++;
            }
        }

        return battleship == 1 && cruiser == 2
                && destroyer == 3 && submarine == 4;
    }

    /**
     * 보드에 배치된 모든 함선이 침몰했는지 확인한다.
     * Checks whether all ships on the board are sunk.
     *
     * 함선이 하나도 없으면 false를 반환한다.
     * Returns false when the board has no ships.
     *
     * @return 모든 함선이 침몰했으면 true / true if all ships are sunk
     */
    public boolean allShipsSunk() {
        if (ships.isEmpty()) {
            return false;
        }

        for (Ship ship : ships) {
            if (!ship.isSunk()) {
                return false;
            }
        }

        return true;
    }
    
    /**
     * 침몰하지 않은 전체 함선 수를 반환한다.
     * Returns the total number of surviving ships.
     */
    public int getRemainingShipCount() {

        int count = 0;

        for (Ship ship : ships) {

            if (!ship.isSunk()) {
                count++;
            }
        }

        return count;
    }
    
    /**
     * 지정된 종류의 생존 함선 수를 반환한다.
     * Returns the number of surviving ships of the given type.
     */
    public int getRemainingShipCount(ShipType type) {

        if (type == null) {
            return -1;
        }

        int count = 0;

        for (Ship ship : ships) {

            if (ship.getType() == type
                    && !ship.isSunk()) {

                count++;
            }
        }

        return count;
    }

    /**
     * 자신의 함선 위치와 공격 기록을 포함한 보드를 반환한다.
     * Returns the owner's board with ship positions and attack records.
     *
     * @return 자신의 보드 표시 데이터 / Owner's board view
     */
    public BoardView getOwnBoardView() {
        return createBoardView(true);
    }

    /**
     * 미공개 함선 위치를 숨긴 보드를 반환한다.
     * Returns a board view with unhit ship positions hidden.
     *
     * @return 상대에게 공개 가능한 보드 데이터 / Public board view
     */
    public BoardView getPublicBoardView() {
        return createBoardView(false);
    }

    /**
     * 모든 함선 위치가 공개된 보드를 반환한다.
     * Returns a board view with all ship positions revealed.
     *
     * 게임 종료 후에만 호출하도록 외부에서 제어해야 한다.
     * The caller must use this only after the game ends.
     *
     * @return 전체 공개 보드 데이터 / Revealed board view
     */
    public BoardView getRevealedBoardView() {
        return createBoardView(true);
    }

    /**
     * 함선 종류, 시작 좌표, 방향으로 점유 좌표 목록을 생성한다.
     * Generates occupied coordinates from the ship type, start, and direction.
     *
     * 범위 및 배치 가능 여부는 검사하지 않는다.
     * Does not validate boundaries or placement rules.
     *
     * @param type 함선 종류 / Ship type
     * @param pos 시작 좌표 / Starting coordinate
     * @param direction 배치 방향 / Placement direction
     * @return 점유 좌표 목록 / List of occupied coordinates
     */
    private List<Coordinate> createPositions(ShipType type, Coordinate pos, Direction direction) {
        List<Coordinate> positions = new ArrayList<>();

        for (int i = 0; i < type.getSize(); i++) {
            int row = pos.getRow();
            int col = pos.getCol();

            if (direction == Direction.HORIZONTAL) {
                col += i;
            } else {
                row += i;
            }

            positions.add(new Coordinate(row, col));
        }

        return positions;
    }

    /**
     * 새 좌표들이 기존 함선과 겹치는지 확인한다.
     * Checks whether the given positions overlap another ship.
     *
     * @param positions 검사할 좌표 목록 / Positions to check
     * @param excludedShipId 검사에서 제외할 함선 ID, 없으면 null
     *                       Ship ID to exclude, or null
     * @return 겹치면 true / true if any position overlaps
     */
    private boolean isOverlapping(List<Coordinate> positions,
                                  String excludedShipId) {
        for (Ship ship : ships) {
            if (excludedShipId != null
                    && excludedShipId.equals(ship.getId())) {
                continue;
            }

            for (Coordinate pos : positions) {
                if (ship.contains(pos)) {
                    return true;
                }
            }
        }

        return false;
    }

    /**
     * 새 좌표들이 기존 함선과 인접하는지 확인한다.
     * Checks whether the given positions touch another ship.
     *
     * 상하좌우와 대각선 방향을 모두 검사한다.
     * Includes horizontal, vertical, and diagonal neighbors.
     *
     * @param positions 검사할 좌표 목록 / Positions to check
     * @param excludedShipId 검사에서 제외할 함선 ID, 없으면 null
     *                       Ship ID to exclude, or null
     * @return 인접하거나 겹치면 true / true if any position touches a ship
     */
    private boolean isAdjacent(List<Coordinate> positions,
                               String excludedShipId) {
        for (Ship ship : ships) {
            if (excludedShipId != null
                    && excludedShipId.equals(ship.getId())) {
                continue;
            }

            for (Coordinate pos : positions) {
                for (Coordinate old : ship.getPositions()) {
                    // 상하좌우 및 대각선 검사 / Check all neighboring cells
                    if (old.getRow() >= pos.getRow() - 1
                            && old.getRow() <= pos.getRow() + 1
                            && old.getCol() >= pos.getCol() - 1
                            && old.getCol() <= pos.getCol() + 1) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    /**
     * 함선 공개 여부에 따라 보드 표시 데이터를 생성한다.
     * Builds a board view with or without hidden ship positions.
     *
     * @param revealShips 미피격 함선 위치 공개 여부 / Whether to reveal unhit ships
     * @return 보드 표시 데이터 / Board view
     */
    private BoardView createBoardView(boolean revealShips) {
        int[][] cells = new int[size][size];

        for (int row = 0; row < size; row++) {
            for (int col = 0; col < size; col++) {
                Coordinate pos = new Coordinate(row, col);
                Ship targetShip = null;

                // 현재 칸에 함선이 있는지 검색
                for (Ship ship : ships) {
                    if (ship.contains(pos)) {
                        targetShip = ship;
                        break;
                    }
                }

                if (attacked[row][col]) {
                    if (targetShip == null) {
                        cells[row][col] = BoardView.MISS;
                    } else if (targetShip.isSunk()) {
                        cells[row][col] = BoardView.SUNK;
                    } else {
                        cells[row][col] = BoardView.HIT;
                    }     
                 // 추가된 부분
                }else if (autoRevealed[row][col]) {
                    cells[row][col] = BoardView.REVEALED_WATER;

                } else if (revealShips && targetShip != null) {
                    cells[row][col] = BoardView.SHIP;
                }
                
                // 나머지 칸은 UNKNOWN(0)
            }
        }

        return new BoardView(cells);
    }
    
    /**
     * 함선 종류별 최대 배치 수량을 반환한다.
     * Returns the maximum allowed count for a ship type.
     */
    private int getMaxShipCount(ShipType type) {
        if (type == ShipType.BATTLESHIP) {
            return 1;
        } else if (type == ShipType.CRUISER) {
            return 2;
        } else if (type == ShipType.DESTROYER) {
            return 3;
        } else if (type == ShipType.SUBMARINE) {
            return 4;
        }

        return 0;
    }

    /**
     * 현재 배치된 특정 종류의 함선 수를 반환한다.
     * Returns the number of placed ships of the given type.
     */
    private int countShipsOfType(ShipType type) {
        int count = 0;

        for (Ship ship : ships) {
            if (ship.getType() == type) {
                count++;
            }
        }

        return count;
    }
    
    /**
     * 침몰한 함선 주변의 물 칸을 자동으로 공개한다.
     * Automatically reveals water cells around a sunk ship.
     *
     * @param sunkShip 침몰한 함선 / Sunk ship
     */
    private void revealAdjacentWater(Ship sunkShip) {

        for (Coordinate pos : sunkShip.getPositions()) {

            // 주변 8방향 검사
            for (int dr = -1; dr <= 1; dr++) {
                for (int dc = -1; dc <= 1; dc++) {

                    int row = pos.getRow() + dr;
                    int col = pos.getCol() + dc;

                    Coordinate neighbor = new Coordinate(row, col);

                    // 보드 범위 밖이면 제외
                    if (!neighbor.isValid(size)) {
                        continue;
                    }

                    // 이미 공격한 칸이면 제외
                    if (attacked[row][col]) {
                        continue;
                    }

                    boolean hasShip = false;

                    // 함선이 존재하는 칸인지 검사
                    for (Ship ship : ships) {
                        if (ship.contains(neighbor)) {
                            hasShip = true;
                            break;
                        }
                    }

                    // 물 칸만 자동 공개
                    if (!hasShip) {
                        autoRevealed[row][col] = true;
                    }
                }
            }
        }
    }
}


