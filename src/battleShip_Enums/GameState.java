package battleShip_Enums;

/**
 * 배틀쉽 게임의 진행 상태를 나타내는 Enum.
 * Represents the current state of the Battleship game.
 */
public enum GameState {
    /** 플레이어 등록 대기 / Waiting for players */
    WAITING,

    /** 함선 배치 및 준비 단계 / Ship placement and preparation */
    PLACING,

    /** 게임 진행 중 / Game in progress */
    PLAYING,

    /** 게임 종료 / Game finished */
    FINISHED
    }
