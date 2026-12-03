package battleShip_Enums;

/**
 * 서버와 클라이언트 간에 송수신하는 메시지의 유형을 정의한다.
 * 각 메시지 유형에 따라 요청 및 응답을 구분하고
 * 해당하는 네트워크 통신 로직을 수행한다.
 */
public enum MessageType {

    /** 서버 연결 요청 */
    CONNECT,

    /** 서버 연결 결과 */
    CONNECT_RESULT,

    /** 플레이어 등록 요청 */
    REGISTER_PLAYER,

    /** 플레이어 등록 결과 */
    REGISTER_RESULT,

    /** 플레이어 준비 상태 변경 요청 */
    READY,

    /** 플레이어 준비 상태 변경 결과 */
    READY_RESULT,

    /** 게임 시작 알림 */
    GAME_START,

    /** 함선 배치 요청 */
    PLACE_SHIP,

    /** 함선 이동 및 회전 요청 */
    MOVE_SHIP,

    /** 함선 배치 및 이동 결과 */
    PLACEMENT_RESULT,

    /** 전체 함선 랜덤 배치 요청 및 응답 */
    RANDOM_PLACE,
    RANDOM_PLACE_RESULT,

    /** 상대방 보드에 대한 공격 요청 */
    ATTACK,

    /** 공격 판정 결과 */
    ATTACK_RESULT,

    /** 현재 게임 상태 동기화 */
    GAME_STATE,

    /** 플레이어의 보드 상태 갱신 */
    BOARD_UPDATE,

    /** 현재 공격 턴 정보 갱신 */
    TURN_UPDATE,

    /** 게임 종료 및 승패 결과 알림 */
    GAME_OVER,

    /** 주사위를 통한 선공 및 후공 결정 결과 */
    DICE_RESULT,

    /** 플레이어의 항복 요청 */
    SURRENDER,

    /** 항복 처리 결과 */
    SURRENDER_RESULT,

    /** 플레이어의 재도전 요청 */
    REMATCH_REQUEST,

    /** 재도전 요청 처리 결과 */
    REMATCH_RESULT,

    /** 플레이어 간 이모지 감정 표현 전송 */
    EMOJI,

    /** 서버와의 연결 종료 */
    DISCONNECT,

    /** 서버 재접속 요청 */
    RECONNECT,

    /** 잘못된 요청 및 통신 오류 알림 */
    ERROR
}