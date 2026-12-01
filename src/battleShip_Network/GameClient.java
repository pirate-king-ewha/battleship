package battleShip_Network;

import java.io.IOException;
import java.io.EOFException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;

import battleShip_DTOs.Message;
import battleShip_Enums.MessageType;

import battleShip_Enums.ShipType;
import battleShip_Enums.Direction;

/**
 * 배틀쉽 게임 서버에 접속하는 클라이언트 클래스이다.
 *
 * 서버와의 연결, 메시지 송수신 및 연결 종료를 관리한다.
 * 서버로부터 수신한 메시지는 NetworkListener를 통해 전달한다.
 */
public class GameClient {

    /** 서버와 연결된 소켓 */
    private Socket socket;

    /** 메시지 수신 스트림 */
    private ObjectInputStream input;

    /** 메시지 송신 스트림 */
    private ObjectOutputStream output;

    /** 메시지 수신 및 연결 종료 이벤트 처리 객체 */
    private final NetworkListener listener;

    /** 서버 연결 상태 */
    private volatile boolean connected = false;
    
    /** 서버 메시지를 수신하는 전용 스레드 */
    private Thread receiverThread;
    
    
    
    /**
     * 서버에 플레이어 등록을 요청한다.
     *
     * @throws IOException 메시지 전송 중 오류 발생 시
     */
    public void registerPlayer() throws IOException {

        Message message =
                new Message(MessageType.REGISTER_PLAYER);

        sendMessage(message);
    }
    

    /**
     * 게임 클라이언트 객체를 생성한다.
     *
     * @param listener 네트워크 이벤트 처리 객체
     */
    public GameClient(NetworkListener listener) {
        this.listener = listener;
    }
    
    
    /**
     * 서버에 플레이어 준비 완료를 요청한다.
     *
     * @throws IOException 메시지 전송 중 오류 발생 시
     */
    public void setReady() throws IOException {

        Message message =
                new Message(MessageType.READY);

        sendMessage(message);
    }

    
    /**
     * 지정된 IP 주소와 포트를 사용하여 서버에 연결한다.
     *
     * 기존 연결 및 수신 스레드의 종료 여부를 확인하여
     * 재접속 과정에서 발생할 수 있는 충돌을 방지한다.
     *
     * @param host 서버의 IP 주소
     * @param port 서버의 포트 번호
     * @throws IOException 서버 연결 중 오류 발생 시
     */
    public synchronized void connect(String host, int port)
            throws IOException {

        if (connected) {
            throw new IOException("이미 연결되어 있습니다.");
        }

        // 기존 수신 스레드가 종료되었는지 확인
        if (receiverThread != null
                && receiverThread.isAlive()) {

            throw new IOException(
                    "이전 연결을 정리 중입니다. 다시 시도해주세요.");
        }

        socket = new Socket();

        try {

            socket.connect(
                    new InetSocketAddress(host, port), 5000);

            // 스트림 초기화 제한 시간 설정
            socket.setSoTimeout(5000);

            output = new ObjectOutputStream(
                    socket.getOutputStream());

            output.flush();

            input = new ObjectInputStream(
                    socket.getInputStream());

            // 허용된 클래스만 역직렬화하도록 제한
            input.setObjectInputFilter(
                    ObjectInputFilter.Config.createFilter(
                            "maxdepth=10;maxarray=256;"
                            + "battleShip_DTOs.Message;"
                            + "battleShip_Enums.MessageType;"
                            + "java.lang.Enum;"
                            + "java.lang.String;"
                            + "java.util.HashMap;"
                            + "java.util.Map$Entry;!*"
                    )
            );

            socket.setSoTimeout(0);

            connected = true;

            // 서버에 연결 요청 메시지 전송
            Message message =
                    new Message(MessageType.CONNECT);

            sendMessage(message);

            // 메시지 수신 전용 스레드 실행
            receiverThread = new Thread(
                    this::receiveMessages);

            receiverThread.start();

        } catch (IOException e) {

            close();

            throw e;
        }
    }

    /**
     * 서버로부터 메시지를 지속적으로 수신한다.
     *
     * 수신한 메시지는 NetworkListener를 통해 전달한다.
     */
    private void receiveMessages() {

        try {

            while (connected) {

                Object received = input.readObject();

                if (received instanceof Message) {

                    Message message = (Message) received;

                    if (listener != null) {
                        listener.onMessageReceived(message);
                    }

                } else {
                    break;
                }
            }

        } catch (EOFException e) {

            System.out.println("서버 연결 종료");

        } catch (IOException | ClassNotFoundException e) {

            if (connected) {
                System.out.println("수신 오류: "
                        + e.getMessage());
            }

        } finally {

            close();

            if (listener != null) {
                listener.onDisconnected();
            }
        }
    }

    /**
     * 지정된 메시지를 서버에 전송한다.
     *
     * @param message 서버에 전송할 메시지
     * @throws IOException 메시지 전송 중 오류 발생 시
     */
    public synchronized void sendMessage(Message message)
            throws IOException {

        if (!connected) {
            throw new IOException("서버에 연결되어 있지 않습니다.");
        }

        output.writeObject(message);
        output.reset();
        output.flush();
    }

    /**
     * 서버에 연결 종료 요청을 전송하고 연결을 종료한다.
     */
    public synchronized void disconnect() {

        try {

            if (connected) {

                Message message =
                        new Message(MessageType.DISCONNECT);

                sendMessage(message);
            }

        } catch (IOException e) {

            System.out.println("연결 종료 요청 오류: "
                    + e.getMessage());

        } finally {

            close();
        }
    }

    /**
     * 소켓을 닫고 연결 상태를 초기화한다.
     */
    private synchronized void close() {

        connected = false;

        try {

            if (socket != null && !socket.isClosed()) {
                socket.close();
            }

        } catch (IOException e) {

            System.out.println("소켓 종료 오류: "
                    + e.getMessage());
        }
    }

    /**
     * 현재 서버와의 연결 상태를 반환한다.
     *
     * @return 연결 상태이면 true, 아니면 false
     */
    public boolean isConnected() {
        return connected;
    }
    
    /**
     * 서버에 새로운 함선의 배치를 요청한다.
     *
     * @param type 배치할 함선의 종류
     * @param row 시작 행 좌표
     * @param col 시작 열 좌표
     * @param direction 함선 배치 방향
     * @throws IOException 메시지 전송 중 오류 발생 시
     */
    public void placeShip(
            ShipType type,
            int row,
            int col,
            Direction direction)
            throws IOException {

        Message message =
                new Message(MessageType.PLACE_SHIP);

        message.put("shipType", type.name());
        message.put("row", String.valueOf(row));
        message.put("col", String.valueOf(col));
        message.put("direction", direction.name());

        sendMessage(message);
    }
    
    /**
     * 서버에 기존 함선의 이동 또는 회전을 요청한다.
     *
     * @param shipId 이동할 함선의 ID
     * @param row 새로운 시작 행 좌표
     * @param col 새로운 시작 열 좌표
     * @param direction 새로운 함선 방향
     * @throws IOException 메시지 전송 중 오류 발생 시
     */
    public void moveShip(
            String shipId,
            int row,
            int col,
            Direction direction)
            throws IOException {

        Message message =
                new Message(MessageType.MOVE_SHIP);

        message.put("shipId", shipId);
        message.put("row", String.valueOf(row));
        message.put("col", String.valueOf(col));
        message.put("direction", direction.name());

        sendMessage(message);
    }
    
    /**
     * 서버에 상대방 보드에 대한 공격을 요청한다.
     *
     * @param row 공격할 행 좌표
     * @param col 공격할 열 좌표
     * @throws IOException 공격 요청 전송 중 오류 발생 시
     */
    public void attack(int row, int col)
            throws IOException {

        Message message =
                new Message(MessageType.ATTACK);

        message.put("row", String.valueOf(row));
        message.put("col", String.valueOf(col));

        sendMessage(message);
    }
    
    /**
     * 서버에 현재 경기의 항복을 요청한다.
     *
     * @throws IOException 항복 요청 전송 중 오류 발생 시
     */
    public void surrender() throws IOException {

        Message message =
                new Message(MessageType.SURRENDER);

        sendMessage(message);
    }
    
    /**
     * 서버에 현재 경기의 재도전을 요청한다.
     *
     * 두 플레이어가 모두 재도전에 동의하면
     * 기존 연결을 유지하면서 새로운 경기가 생성된다.
     *
     * @throws IOException 재도전 요청 전송 중 오류 발생 시
     */
    public void requestRematch() throws IOException {

        Message message =
                new Message(MessageType.REMATCH_REQUEST);

        sendMessage(message);
    }
    
    
    /**
     * 서버에 이모지 전송을 요청한다.
     *
     * 이미지 파일이 아닌 스티커 유형을 전송하며,
     * 서버는 해당 이모지를 상대 플레이어에게 전달한다.
     *
     * @param emoji 전송할 스티커 유형
     * @throws IOException 메시지 전송 중 오류 발생 시
     */
    public void sendEmoji(String emoji)
            throws IOException {

        Message message =
                new Message(MessageType.EMOJI);

        message.put("emoji", emoji);

        sendMessage(message);
    }
}