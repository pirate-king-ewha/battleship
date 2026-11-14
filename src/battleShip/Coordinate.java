package battleShip;


/**
 * 배틀쉽 게임 보드의 좌표(row, col)를 나타내는 클래스.
 * 하나의 Coordinate 객체는 보드의 한 칸을 의미한다.
 * 좌표는 0부터 시작하며, 생성 후 변경할 수 없다.
 */
public class Coordinate {
	// 행(row)과 열(col) 좌표
	private final int row;
	private final int col;
	
	//주어진 행과 열로 좌표 객체를 생성한다.
	public Coordinate(int row, int col){
		this.row = row;
		this.col = col;
	}
	
	// 행, 열 getter 메서드
	public int getRow() { return row; };
	public int getCol() { return col; };
	
	
	//좌표가 주어진 크기의 보드 범위 내에 있는지 확인한다.
	public boolean isValid(int size) { 
		if (row<size && row>=0 && col<size && col>=0) {
			return true;
		}else return false;
		
		}
		
	// 다른 Coordinate 객체와 행, 열 좌표가 같은지 비교한다.
	public boolean equals(Coordinate other) {
	    return other != null && row == other.row && col == other.col;
	}
	
	//나중에 구현
	public int hashCode() {return 1;};

}
