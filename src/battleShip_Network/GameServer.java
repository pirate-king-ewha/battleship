package battleShip_Network;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

/**
 * 배틀쉽 게임의 서버를 관리하는 클래스이다.
 *
 * 클라이언트의 접속 요청을 수신하고 최대 2명의
 * 플레이어가 연결될 수 있도록 관리한다.
 */
public class GameServer {

    /** 서버의 기본 포트 번호 */
    private static final int PORT = 5000;

    /** 최대 접속 가능 플레이어 수 */
    private static final int MAX_PLAYERS = 2;

    /** 현재 접속한 클라이언트 목록 */
    private final List<ClientHandler> clients =
            new ArrayList<>();

    /**
     * 서버를 실행하고 클라이언트의 접속 요청을 대기한다.
     */
    public void start() {

        try (ServerSocket serverSocket =
                new ServerSocket(PORT)) {

            System.out.println("서버 실행 완료");
            System.out.println("포트 번호: " + PORT);

            while (true) {

                Socket socket = serverSocket.accept();

                synchronized (this) {

                    if (clients.size() >= MAX_PLAYERS) {
                        System.out.println("접속 인원 초과");
                        socket.close();
                        continue;
                    }

                    ClientHandler client =
                            new ClientHandler(socket, this);

                    clients.add(client);

                    System.out.println("클라이언트 연결 완료");
                    System.out.println("현재 접속 인원: "
                            + clients.size());

                    Thread thread = new Thread(client);
                    thread.start();
                }
            }

        } catch (IOException e) {
            System.out.println("서버 오류: " + e.getMessage());
        }
    }

    /**
     * 연결이 종료된 클라이언트를 목록에서 제거한다.
     *
     * @param client 제거할 클라이언트
     */
    public synchronized void removeClient(
            ClientHandler client) {

        clients.remove(client);

        System.out.println("클라이언트 연결 종료");
        System.out.println("현재 접속 인원: "
                + clients.size());
    }

    /**
     * 현재 서버에 연결된 클라이언트 수를 반환한다.
     *
     * @return 현재 접속 인원
     */
    public synchronized int getClientCount() {
        return clients.size();
    }

    /**
     * 배틀쉽 게임 서버를 실행한다.
     *
     * @param args 명령행 인수
     */
    public static void main(String[] args) {

        GameServer server = new GameServer();
        server.start();
    }
}