package battleShip_DTOs;

import battleShip_Enums.MessageType;
import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * 서버와 클라이언트 간의 데이터 송수신에 사용하는 메시지 객체이다.
 *
 * 메시지 유형은 MessageType으로 구분하며,
 * 전달할 데이터는 문자열 형태의 Key-Value 구조로 저장한다.
 *
 * Serializable 인터페이스를 구현하여
 * 네트워크를 통한 객체의 직렬화 및 전송을 지원한다.
 */
public class Message implements Serializable {

    /** 객체 직렬화 시 클래스의 버전을 식별하는 고유 번호 */
    private static final long serialVersionUID = 1L;

    /** 메시지의 유형 */
    private final MessageType type;

    /** 메시지에 포함되는 데이터 */
    private final Map<String, String> data;

    /**
     * 지정된 메시지 유형을 가지는 메시지 객체를 생성한다.
     * 메시지 데이터를 저장할 빈 HashMap을 초기화한다.
     *
     * @param type 생성할 메시지의 유형
     */
    public Message(MessageType type) {
        this.type = type;
        this.data = new HashMap<>();
    }

    /**
     * 현재 메시지의 유형을 반환한다.
     *
     * @return 메시지의 유형
     */
    public MessageType getType() {
        return type;
    }

    /**
     * 메시지에 데이터를 추가한다.
     * 동일한 Key가 존재하는 경우 기존 값을 새로운 값으로 변경한다.
     *
     * @param key 데이터를 식별하는 Key
     * @param value 저장할 데이터의 값
     */
    public void put(String key, String value) {
        data.put(key, value);
    }

    /**
     * 지정된 Key에 해당하는 데이터를 반환한다.
     *
     * @param key 조회할 데이터의 Key
     * @return 해당 Key의 값, 존재하지 않는 경우 null
     */
    public String get(String key) {
        return data.get(key);
    }

    /**
     * 메시지에 포함된 전체 데이터를 반환한다.
     * 외부에서 원본 데이터를 직접 수정하지 못하도록
     * 새로운 HashMap 객체를 생성하여 반환한다.
     *
     * @return 메시지 데이터의 복사본
     */
    public Map<String, String> getData() {
        return new HashMap<>(data);
    }
}