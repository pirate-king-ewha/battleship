package battleShip;

/**
 * 배틀쉽 게임의 플레이어를 나타내는 클래스.
 * Represents a player in the Battleship game.
 *
 * 플레이어 ID, 소유한 보드, 준비 상태를 관리한다.
 * Manages the player's ID, board, and ready status.
 */
public class Player {
	private final String id;
	private final Board board;
	private boolean ready;
	
	/**
     * 플레이어를 생성하고 보드 및 준비 상태를 초기화한다.
     * Creates a player and initializes the board and ready status.
     *
     * @param id 플레이어 고유 ID / Unique player ID
     */
	public Player(String id, int boardSize){
		this.id = id;
		this.board = new Board(boardSize);
		this.ready = false;
	}
	
	/**
     * 플레이어의 고유 ID를 반환한다.
     * Returns the player's unique ID.
     *
     * @return 플레이어 ID / Player ID
     */
	public String getId() {
		return id;
	}
	
	/**
     * 플레이어가 소유한 보드를 반환한다.
     * Returns the board owned by the player.
     *
     * @return 플레이어 보드 / Player's board
     */
	public Board getBoard() {
		return board;
	}
	
	/**
     * 플레이어의 준비 상태를 확인한다.
     * Checks whether the player is ready.
     *
     * @return 준비 상태이면 true, 아니면 false
     *         true if ready, otherwise false
     */
	public boolean isReady() {
		return ready;
	}
	
	/**
     * 플레이어의 준비 상태를 변경한다.
     * Updates the player's ready status.
     *
     * @param ready 변경할 준비 상태 / New ready status
     */
	public void setReady(boolean ready) {
		this.ready = ready;
	}
	

}
