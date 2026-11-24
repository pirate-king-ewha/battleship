package battleShip_DTOs;

/**
 * GUI에 전달할 보드 상태를 저장하는 DTO.
 * Stores board data to be displayed in the GUI.
 */
public class BoardView {

    // 각 칸의 상태 / Cell states
    public static final int UNKNOWN = 0;
    public static final int SHIP = 1;
    public static final int MISS = 2;
    public static final int HIT = 3;
    public static final int SUNK = 4;
    public static final int REVEALED_WATER = 5; // 추가

    // 보드 크기와 셀 데이터 / Board size and cell data
    private final int size;
    private final int[][] cells;

    /**
     * 보드 표시 데이터를 생성한다.
     * Creates board display data.
     *
     * @param cells Board cell states
     */
    public BoardView(int[][] cells) {
        this.size = cells.length;
        this.cells = new int[size][size];

        // 외부 배열과 분리하기 위해 복사
        // Copy the array to prevent external modification.
        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                this.cells[r][c] = cells[r][c];
            }
        }
    }

    /** 보드 크기 반환 / Returns the board size. */
    public int getSize() {
        return size;
    }

    /**
     * 특정 칸의 상태를 반환한다.
     * Returns the state of a specific cell.
     */
    public int getCellState(int row, int col) {
        return cells[row][col];
    }

    /**
     * 보드 데이터의 복사본을 반환한다.
     * Returns a copy of the board data.
     */
    public int[][] getCells() {
        int[][] copy = new int[size][size];

        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                copy[r][c] = cells[r][c];
            }
        }

        return copy;
    }
}
