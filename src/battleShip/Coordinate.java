
package battleShip;

/**
 * 배틀쉽 게임 보드의 좌표(row, col)를 나타내는 클래스.
 * Represents a coordinate (row, col) on the Battleship board.
 *
 * 하나의 Coordinate 객체는 보드의 한 칸을 의미한다.
 * 좌표는 0부터 시작하며, 생성 후 변경할 수 없다.
 *
 * Each Coordinate object represents a single board cell.
 * Coordinates are zero-based and cannot be modified after creation.
 */
public class Coordinate {

    private final int row;
    private final int col;

    /**
     * 주어진 행과 열로 좌표 객체를 생성한다.
     * Creates a coordinate with the given row and column.
     *
     * @param row 행 좌표 / Row index
     * @param col 열 좌표 / Column index
     */
    public Coordinate(int row, int col) {
        this.row = row;
        this.col = col;
    }

    /**
     * 행 좌표를 반환한다.
     * Returns the row index.
     *
     * @return 행 좌표 / Row index
     */
    public int getRow() {
        return row;
    }

    /**
     * 열 좌표를 반환한다.
     * Returns the column index.
     *
     * @return 열 좌표 / Column index
     */
    public int getCol() {
        return col;
    }

    /**
     * 좌표가 주어진 크기의 보드 범위 내에 있는지 확인한다.
     * Checks whether the coordinate is within the board boundaries.
     *
     * 보드의 좌표 범위는 0부터 size - 1까지이다.
     * Valid coordinates range from 0 to size - 1.
     *
     * @param size 보드의 한 변의 크기 / Board size
     * @return 범위 내에 있으면 true, 아니면 false
     *         true if valid, otherwise false
     */
    public boolean isValid(int size) {
        if (row < size && row >= 0 && col < size && col >= 0) {
            return true;
        } else {
            return false;
        }
    }

    /**
     * 다른 Coordinate 객체와 행, 열 좌표가 같은지 비교한다.
     * Compares row and column values with another Coordinate.
     *
     * @param other 비교할 좌표 / Coordinate to compare
     * @return 두 좌표가 같으면 true, 아니면 false
     *         true if both coordinates are equal, otherwise false
     */
    public boolean equals(Coordinate other) {
        return other != null && row == other.row && col == other.col;
    }

    // TODO: 해시 코드 구현 개선 / Improve hash code implementation
    public int hashCode() {
        return 1;
    }
}
