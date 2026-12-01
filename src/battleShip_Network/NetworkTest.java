package battleShip_Network;

import java.io.IOException;
import java.util.Scanner;

import battleShip_DTOs.Message;
import battleShip_Enums.MessageType;

import battleShip_Enums.ShipType;
import battleShip_Enums.Direction;

/**
 * GUI 없이 서버 연결, 플레이어 등록 및 준비 상태
 * 송수신 기능을 테스트하기 위한 클래스이다.
 */
public class NetworkTest {
	
	/**
	 * 네트워크 통합 테스트를 위해 모든 함선을
	 * 미리 지정된 좌표에 일괄 배치하도록 요청한다.
	 *
	 * 기존 GameClient의 함선 배치 메서드를 사용하여
	 * 각 함선의 배치 요청을 서버에 전송한다.
	 *
	 * @param client 서버에 연결된 게임 클라이언트
	 * @throws IOException 배치 요청 전송 중 오류 발생 시
	 */
	private static void placeAllShips(GameClient client)
	        throws IOException {

	    Direction dir = Direction.HORIZONTAL;

	    // 전함 1개
	    client.placeShip(ShipType.BATTLESHIP, 0, 0, dir);

	    // 순양함 2개
	    client.placeShip(ShipType.CRUISER, 0, 6, dir);
	    client.placeShip(ShipType.CRUISER, 2, 0, dir);

	    // 구축함 3개
	    client.placeShip(ShipType.DESTROYER, 2, 5, dir);
	    client.placeShip(ShipType.DESTROYER, 4, 0, dir);
	    client.placeShip(ShipType.DESTROYER, 4, 4, dir);

	    // 잠수함 4개
	    client.placeShip(ShipType.SUBMARINE, 6, 0, dir);
	    client.placeShip(ShipType.SUBMARINE, 6, 3, dir);
	    client.placeShip(ShipType.SUBMARINE, 6, 6, dir);
	    client.placeShip(ShipType.SUBMARINE, 8, 0, dir);

	    System.out.println("함선 10개 배치 요청 전송 완료");
	}
	
	/**
	 * 테스트용 고정 배치 좌표에 연속 공격을 요청한다.
	 *
	 * 상대방이 테스트용 일괄 배치 기능을 사용하고
	 * 현재 플레이어의 공격 턴인 경우에 사용한다.
	 *
	 * @param client 서버에 연결된 게임 클라이언트
	 * @throws IOException 공격 요청 전송 중 오류 발생 시
	 */
	private static void attackAllShips(GameClient client)
	        throws IOException {

	    // 전함 공격
	    for (int col = 0; col < 4; col++) {
	        client.attack(0, col);
	    }

	    // 순양함 공격
	    for (int col = 6; col < 9; col++) {
	        client.attack(0, col);
	    }

	    for (int col = 0; col < 3; col++) {
	        client.attack(2, col);
	    }

	    // 구축함 공격
	    client.attack(2, 5);
	    client.attack(2, 6);

	    client.attack(4, 0);
	    client.attack(4, 1);

	    client.attack(4, 4);
	    client.attack(4, 5);

	    // 잠수함 공격
	    client.attack(6, 0);
	    client.attack(6, 3);
	    client.attack(6, 6);
	    client.attack(8, 0);

	    System.out.println("연속 공격 요청 전송 완료");
	}
	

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
                System.out.println("5. 함선 배치");
                System.out.println("6. 함선 이동 및 회전");
                System.out.println("7. 테스트용 함선 일괄 배치");
                System.out.println("8. 공격");
                System.out.println("9. 테스트용 연속 공격");
                System.out.println("10. 항복");
                System.out.println("11. 재도전");
                System.out.println("12. 이모지 전송");
                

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
                        
                    case "5": {

                        try {

                            System.out.print(
                                    "함선 종류(BATTLESHIP/CRUISER/"
                                    + "DESTROYER/SUBMARINE): ");

                            ShipType type =
                                    ShipType.valueOf(
                                            scanner.nextLine().trim().toUpperCase());

                            System.out.print("행 좌표: ");
                            int row = Integer.parseInt(scanner.nextLine());

                            System.out.print("열 좌표: ");
                            int col = Integer.parseInt(scanner.nextLine());

                            System.out.print(
                                    "방향(HORIZONTAL/VERTICAL): ");

                            Direction direction =
                                    Direction.valueOf(
                                            scanner.nextLine().trim().toUpperCase());

                            client.placeShip(type, row, col, direction);

                        } catch (IllegalArgumentException e) {

                            System.out.println("잘못된 배치 입력입니다.");
                        }

                        break;
                    }

                    case "6": {

                        try {

                            System.out.print("함선 ID: ");
                            String shipId = scanner.nextLine();

                            System.out.print("새로운 행 좌표: ");
                            int row = Integer.parseInt(scanner.nextLine());

                            System.out.print("새로운 열 좌표: ");
                            int col = Integer.parseInt(scanner.nextLine());

                            System.out.print(
                                    "방향(HORIZONTAL/VERTICAL): ");

                            Direction direction =
                                    Direction.valueOf(
                                            scanner.nextLine().trim().toUpperCase());

                            client.moveShip(shipId, row, col, direction);

                        } catch (IllegalArgumentException e) {

                            System.out.println("잘못된 이동 입력입니다.");
                        }

                        break;
                    }
                    
                    case "7":

                        placeAllShips(client);

                        break;
                        
                    case "8": {

                        try {

                            System.out.print("공격할 행 좌표: ");
                            int row = Integer.parseInt(scanner.nextLine());

                            System.out.print("공격할 열 좌표: ");
                            int col = Integer.parseInt(scanner.nextLine());

                            client.attack(row, col);

                        } catch (IllegalArgumentException e) {

                            System.out.println("잘못된 공격 좌표입니다.");
                        }

                        break;
                    }

                    case "9":

                        attackAllShips(client);

                        break;
                        
                    case "10":

                        client.surrender();

                        break;
                    
                    case "11":

                        client.requestRematch();

                        break;
                    
                    case "12": {

                        System.out.print(
                                "이모지 종류(LOSER/COOL/SHOCK/"
                                + "ANGRY/CRY/GG): ");

                        String emoji =
                                scanner.nextLine().trim().toUpperCase();

                        client.sendEmoji(emoji);

                        break;
                    }
                    
                    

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