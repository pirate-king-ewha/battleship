package battleShip_Network;

import java.io.IOException;
import java.util.Scanner;

import battleShip_DTOs.Message;
import battleShip_Enums.MessageType;

/**
 * GUI 없이 서버 연결, 플레이어 등록 및 준비 상태
 * 송수신 기능을 테스트하기 위한 클래스이다.
 */
public class NetworkTest {

    /**
     * 네트워크 통신 테스트를 실행한다.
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

                System.out.println(
                        "서버와 연결이 종료되었습니다.");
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

                System.out.println();
                System.out.println("1. 메시지 전송 테스트");
                System.out.println("2. 연결 종료");
                System.out.println("3. 플레이어 등록");
                System.out.println("4. 준비 완료");

                String command = scanner.nextLine();

                switch (command) {

                    case "1":

                        Message message =
                                new Message(MessageType.CONNECT);

                        client.sendMessage(message);

                        break;

                    case "2":

                        client.disconnect();

                        break;

                    case "3":

                        client.registerPlayer();

                        break;

                    case "4":

                        client.setReady();

                        break;

                    default:

                        System.out.println(
                                "잘못된 입력입니다.");

                        break;
                }
            }

        } catch (IOException | IllegalArgumentException e) {

            System.out.println("오류 유형: "
                    + e.getClass().getSimpleName());

            System.out.println("오류 내용: "
                    + e.getMessage());

        } finally {

            client.disconnect();
            scanner.close();
        }
    }
}