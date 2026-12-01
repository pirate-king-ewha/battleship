package battleShip_Network;

import battleShip_DTOs.Message;

/**
 * 서버로부터 수신한 메시지와 연결 종료 이벤트를
 * 외부 클래스에 전달하기 위한 인터페이스이다.
 *
 * 네트워크 통신과 GUI 처리를 분리하기 위해 사용한다.
 */
public interface NetworkListener {

    /**
     * 서버로부터 메시지를 수신했을 때 호출된다.
     *
     * @param message 서버로부터 수신한 메시지
     */
    void onMessageReceived(Message message);

    /**
     * 서버와의 연결이 종료되었을 때 호출된다.
     */
    void onDisconnected();
}