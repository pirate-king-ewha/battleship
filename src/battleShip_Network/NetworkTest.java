package battleShip_Network;

import java.io.IOException;
import java.util.Scanner;

import battleShip_DTOs.Message;
import battleShip_Enums.MessageType;

/**
 * GUI 없이 서버 연결 및 메시지 송수신 기능을
 * 테스트하기 위한 클래스이다.
 */
public class NetworkTest {

    /**
     * 네트워크 연결 테스트를 실행한다.
     *
     * @param args 명령행 인수
     */
    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);

        NetworkListener listener = new NetworkListener() {

            @Override
            public void onMessageReceived(Message message) {

                System.out.println("수신 유형: "
                        + message.getType());

                System.out.println("수신 데이터: "
                        + message.getData());
            }

            @Override
            public void onDisconnected() {

                System.out.println("서버와 연결이 종료되었습니다.");
            }
        };

        GameClient client = new GameClient(listener);

        try {

            System.out.print("서버 IP 입력: ");
            String host = scanner.nextLine();

            System.out.print("서버 포트 입력: ");
            int port = Integer.parseInt(scanner.nextLine());

            client.connect(host, port);

            while (client.isConnected()) {

                System.out.println("1. 메시지 전송 테스트");
                System.out.println("2. 연결 종료");

                String command = scanner.nextLine();

                if (command.equals("1")) {

                    Message message =
                            new Message(MessageType.CONNECT);

                    client.sendMessage(message);

                } else if (command.equals("2")) {

                    client.disconnect();
                    break;

                } else {

                    System.out.println("잘못된 입력입니다.");
                }
            }

        } catch (IOException | IllegalArgumentException e) {

            System.out.println("오류 유형: "
                    + e.getClass().getSimpleName());

            System.out.println("오류 내용: "
                    + e.getMessage());
        }finally {

            client.disconnect();
            scanner.close();
        }
    }
}