package battleShip_Network;

import java.io.IOException;
import java.io.EOFException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

import battleShip_DTOs.Message;
import battleShip_Enums.MessageType;

/**
 * 서버에 접속한 개별 클라이언트의 통신을 처리하는 클래스이다.
 *
 * Runnable 인터페이스를 구현하여 각 클라이언트의
 * 메시지 송수신을 독립적인 스레드에서 수행한다.
 */
public class ClientHandler implements Runnable {

    /** 클라이언트와 연결된 소켓 */
    private final Socket socket;

    /** 현재 클라이언트를 관리하는 서버 */
    private final GameServer server;

    /** 메시지 수신 스트림 */
    private ObjectInputStream input;

    /** 메시지 송신 스트림 */
    private ObjectOutputStream output;

    /**
     * 클라이언트 통신 처리 객체를 생성한다.
     *
     * @param socket 클라이언트와 연결된 소켓
     * @param server 클라이언트를 관리하는 서버
     */
    public ClientHandler(Socket socket, GameServer server) {
        this.socket = socket;
        this.server = server;
    }

    /**
     * 클라이언트와의 통신을 시작하고
     * 수신된 메시지를 지속적으로 처리한다.
     */
    @Override
    public void run() {

        try {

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

            while (!socket.isClosed()) {

                Object received = input.readObject();

                if (received instanceof Message) {

                    Message message = (Message) received;
                    handleMessage(message);

                } else {
                    break;
                }
            }

        } catch (EOFException e) {

            System.out.println("클라이언트 접속 종료");

        } catch (IOException | ClassNotFoundException e) {

            System.out.println("통신 오류: " + e.getMessage());

        } finally {

            close();
            server.removeClient(this);
        }
    }

    /**
     * 클라이언트로부터 수신한 메시지를 처리한다.
     * 메시지 유형에 따라 서버의 해당 기능을 호출한다.
     *
     * @param message 클라이언트가 전송한 메시지
     * @throws IOException 메시지 송신 중 오류 발생 시
     */
    private void handleMessage(Message message)
            throws IOException {

        System.out.println("수신 메시지: "
                + message.getType());

        if (message.getType() == null) {

            Message response =
                    new Message(MessageType.ERROR);

            response.put("message", "메시지 유형이 없습니다.");

            sendMessage(response);
            return;
        }

        switch (message.getType()) {

            case CONNECT:

                Message response =
                        new Message(MessageType.CONNECT_RESULT);

                response.put("success", "true");
                response.put("message", "서버 연결 성공");

                sendMessage(response);

                break;

            case REGISTER_PLAYER:

                server.registerPlayer(this);

                break;

            case READY:

                server.setPlayerReady(this);

                break;

            case DISCONNECT:

                close();

                break;
                
                
            case PLACE_SHIP:

                server.placeShip(this, message);

                break;

            case MOVE_SHIP:

                server.moveShip(this, message);

                break;
                
            case ATTACK:

                server.attack(this, message);

                break;
                
            case SURRENDER:

                server.surrender(this);

                break;
                
           
            case REMATCH_REQUEST:

                server.requestRematch(this);

                break;
                
            case EMOJI:

                server.sendEmoji(this, message);

                break;
                

            default:

                Message error =
                        new Message(MessageType.ERROR);

                error.put("message",
                        "아직 지원하지 않는 요청");

                sendMessage(error);

                break;
        }
    }

    /**
     * 지정된 메시지를 클라이언트에게 전송한다.
     *
     * @param message 전송할 메시지
     * @throws IOException 메시지 전송 중 오류 발생 시
     */
    public synchronized void sendMessage(Message message)
            throws IOException {

        output.writeObject(message);
        output.reset();
        output.flush();
    }

    /**
     * 클라이언트와의 소켓 연결을 종료한다.
     */
    public void close() {

        try {

            if (!socket.isClosed()) {
                socket.close();
            }

        } catch (IOException e) {

            System.out.println("연결 종료 오류: "
                    + e.getMessage());
        }
    }
}
