package battleShip_Network;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

import java.util.HashMap;
import java.util.Map;

import battleShip.GameManager;
import battleShip.Player;
import battleShip_DTOs.Message;
import battleShip_Enums.MessageType;
import battleShip_Enums.GameState;

import battleShip.Coordinate;
import battleShip_DTOs.PlacementResult;
import battleShip_Enums.ShipType;
import battleShip_Enums.Direction;
import battleShip_Enums.ErrorCode;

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
    private final List<ClientHandler> clients = new ArrayList<>();
    
    /** 서버에서 관리하는 공용 게임 매니저 */
    private final GameManager gameManager = new GameManager();

    /** 클라이언트와 등록된 플레이어의 연결 정보 */
    private final Map<ClientHandler, Player> players = new HashMap<>();

    /** 기존 경기의 연결 종료 처리 여부 */
    private boolean resetPending = false;
    

    /**
     * 서버를 실행하고 클라이언트의 접속 요청을 대기한다.
     */
    public void start() {

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {

            System.out.println("서버 실행 완료");
            System.out.println("포트 번호: " + PORT);

            while (true) {

                Socket socket = serverSocket.accept();

                synchronized (this) {

                		if (resetPending || clients.size() >= MAX_PLAYERS) {
                        System.out.println("접속 인원 초과");
                        socket.close();
                        continue;
                    }

                    ClientHandler client = new ClientHandler(socket, this);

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
     * 등록된 플레이어의 연결이 종료되면 현재 세션을 정리한다.
     *
     * @param client 연결이 종료된 클라이언트
     */
    public synchronized void removeClient(
            ClientHandler client) {

        clients.remove(client);

        Player removed = players.remove(client);

        if (removed != null) {

            resetPending = true;

            // 남아 있는 클라이언트의 연결도 종료
            for (ClientHandler other : clients) {
                other.close();
            }
        }

        // 모든 연결 종료 후 새로운 경기 준비
        if (clients.isEmpty() && resetPending) {

            gameManager.initializeGame();

            players.clear();
            resetPending = false;

            System.out.println("게임 상태 초기화 완료");
        }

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
     * 클라이언트를 게임의 플레이어로 등록한다.
     * 이미 등록된 클라이언트는 기존 플레이어 정보를 반환한다.
     *
     * @param client 등록을 요청한 클라이언트
     * @throws IOException 등록 결과 전송 중 오류 발생 시
     */
    public synchronized void registerPlayer(
            ClientHandler client) throws IOException {

        Message response = new Message(MessageType.REGISTER_RESULT);

        if (resetPending || !clients.contains(client)) {

            response.put("success", "false");
            response.put("message", "현재 등록할 수 없습니다.");

            client.sendMessage(response);
            return;
        }

        Player player = players.get(client);

        boolean isNewPlayer = (player == null);

        // 등록되지 않은 클라이언트만 신규 등록
        if (isNewPlayer) {

            player = gameManager.registerPlayer();

            if (player == null) {

                response.put("success", "false");
                response.put("message", "플레이어 등록 실패");

                client.sendMessage(response);
                return;
            }

            players.put(client, player);
        }

        response.put("success", "true");
        response.put("playerId", player.getId());
        response.put("gameId", gameManager.getGameId());
        response.put("message", "플레이어 등록 성공");

        client.sendMessage(response);

        // 신규 플레이어가 등록된 경우에만
        // 전체 플레이어에게 게임 상태를 전송한다.
        if (isNewPlayer) {

         System.out.println("플레이어 등록: "
                 + player.getId());

         broadcastGameState();
        }
    	}
    
    
    /**
     * 등록된 모든 플레이어에게 메시지를 전송한다.
     *
     * @param message 전송할 메시지
     */
    private synchronized void broadcast(Message message) {

        for (ClientHandler client : players.keySet()) {

            try {

                client.sendMessage(message);

            } catch (IOException e) {

                System.out.println("메시지 전송 실패: "
                        + e.getMessage());

                client.close();
            }
        }
    }
    
    /**
     * 현재 경기 상태와 플레이어 준비 상태를
     * 등록된 모든 플레이어에게 전달한다.
     */
    private synchronized void broadcastGameState() {

        Message message =
                new Message(MessageType.GAME_STATE);

        message.put("gameId", gameManager.getGameId());

        message.put("gameState",
                gameManager.getGameState().name());

        message.put("playerCount",
                String.valueOf(players.size()));

        message.put("currentTurnPlayerId",
                gameManager.getCurrentTurnPlayerId());

        for (Player player : players.values()) {

            message.put(
                    player.getId() + "Ready",
                    String.valueOf(player.isReady()));
        }

        broadcast(message);
    }
    
    /**
     * 등록된 플레이어의 준비 완료 요청을 처리한다.
     * 두 플레이어가 모두 준비되면 게임 시작을 시도한다.
     *
     * @param client 준비 완료를 요청한 클라이언트
     * @throws IOException 처리 결과 전송 중 오류 발생 시
     */
    public synchronized void setPlayerReady(
            ClientHandler client) throws IOException {

        Message response =
                new Message(MessageType.READY_RESULT);

        Player player = players.get(client);

        if (player == null || resetPending) {

            response.put("success", "false");
            response.put("message", "준비 요청을 처리할 수 없습니다.");

            client.sendMessage(response);
            return;
        }

        String playerId = player.getId();

        boolean success =
                gameManager.setPlayerReady(playerId);

        response.put("playerId", playerId);
        response.put("success", String.valueOf(success));

        if (!success) {

            response.put("message",
                    "게임 상태 또는 함선 배치를 확인하세요.");

            client.sendMessage(response);
            return;
        }

        response.put("message", "준비 완료");

        // 기존 Main Logic에서 게임 시작 조건을 검증
        gameManager.startGame();

        client.sendMessage(response);

        if (gameManager.getGameState()
                == GameState.PLAYING) {

            Message start =
                    new Message(MessageType.GAME_START);

            start.put("gameId", gameManager.getGameId());

            start.put("currentTurnPlayerId",
                    gameManager.getCurrentTurnPlayerId());

            broadcast(start);
        }

        broadcastGameState();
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
    
    /**
     * 클라이언트의 함선 배치 요청을 처리한다.
     * 기존 GameManager를 통해 배치 가능 여부를 검증하고
     * 배치 결과를 요청한 클라이언트에게 전송한다.
     *
     * @param client 배치를 요청한 클라이언트
     * @param message 함선 종류, 좌표, 방향 정보
     * @throws IOException 결과 전송 중 오류 발생 시
     */
    public synchronized void placeShip(
            ClientHandler client, Message message)
            throws IOException {

        Player player = players.get(client);

        if (player == null || resetPending) {

            sendPlacementResult(client,
                    new PlacementResult(
                            false, null,
                            ErrorCode.INVALID_GAME_STATE));

            return;
        }

        PlacementResult result;

        try {

            ShipType type =
                    ShipType.valueOf(message.get("shipType"));

            int row = Integer.parseInt(message.get("row"));
            int col = Integer.parseInt(message.get("col"));

            Direction direction =
                    Direction.valueOf(message.get("direction"));

            Coordinate position = new Coordinate(row, col);

            result = gameManager.placeShip(
                    player.getId(),
                    type,
                    position,
                    direction
            );

        } catch (IllegalArgumentException |
                NullPointerException e) {

            result = new PlacementResult(
                    false, null, ErrorCode.INVALID_INPUT);
        }

        sendPlacementResult(client, result);

        if (result.isSuccess()) {

            System.out.println("함선 배치 완료: "
                    + player.getId()
                    + ", " + result.getShipId());
        }
    }
    
    /**
     * 클라이언트의 함선 이동 및 회전 요청을 처리한다.
     * 함선 ID를 이용하여 기존 함선의 위치와 방향을 변경한다.
     *
     * @param client 이동을 요청한 클라이언트
     * @param message 함선 ID, 새로운 좌표 및 방향 정보
     * @throws IOException 결과 전송 중 오류 발생 시
     */
    public synchronized void moveShip(
            ClientHandler client, Message message)
            throws IOException {

        Player player = players.get(client);

        if (player == null || resetPending) {

            sendPlacementResult(client,
                    new PlacementResult(
                            false, null,
                            ErrorCode.INVALID_GAME_STATE));

            return;
        }

        PlacementResult result;

        try {

            String shipId = message.get("shipId");

            int row = Integer.parseInt(message.get("row"));
            int col = Integer.parseInt(message.get("col"));

            Direction direction =
                    Direction.valueOf(message.get("direction"));

            Coordinate position = new Coordinate(row, col);

            result = gameManager.moveShip(
                    player.getId(),
                    shipId,
                    position,
                    direction
            );

        } catch (IllegalArgumentException |
                NullPointerException e) {

            result = new PlacementResult(
                    false, null, ErrorCode.INVALID_INPUT);
        }

        sendPlacementResult(client, result);

        if (result.isSuccess()) {

            System.out.println("함선 이동 완료: "
                    + player.getId()
                    + ", " + result.getShipId());
        }
    }
    
    
    /**
     * 함선 배치 및 이동 결과를 클라이언트에게 전송한다.
     *
     * @param client 결과를 수신할 클라이언트
     * @param result 함선 배치 또는 이동 처리 결과
     * @throws IOException 메시지 전송 중 오류 발생 시
     */
    private void sendPlacementResult(
            ClientHandler client,
            PlacementResult result)
            throws IOException {

        Message response =
                new Message(MessageType.PLACEMENT_RESULT);

        response.put("success",
                String.valueOf(result.isSuccess()));

        response.put("shipId", result.getShipId());

        response.put("errorCode",
                result.getErrorCode() == null
                        ? null
                        : result.getErrorCode().name());

        client.sendMessage(response);
    }
}