package battleShip_Network;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

import java.util.HashMap;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;

import battleShip.GameManager;
import battleShip.Player;
import battleShip_DTOs.Message;
import battleShip_Enums.MessageType;
import battleShip_Enums.GameState;

import battleShip.Coordinate;
import battleShip_DTOs.PlacementResult;
import battleShip_DTOs.ShipPlacement;
import battleShip_Enums.ShipType;
import battleShip_Enums.Direction;
import battleShip_Enums.ErrorCode;

import battleShip_DTOs.AttackResult;
import battleShip_DTOs.GameResult;
import battleShip_DTOs.BoardView;
import battleShip_Enums.AttackStatus;

import battleShip_DTOs.DiceResult;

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

    private final Map<ClientHandler, String> accounts = new HashMap<>();

    /** 기존 경기의 연결 종료 처리 여부 */
    private boolean resetPending = false;
    
    /** 재도전에 동의한 클라이언트 목록 */
    private final Set<ClientHandler> rematchRequests = new HashSet<>();
    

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
                        System.out.println(java.time.OffsetDateTime.now() + " [PVP] REJECT remote=" + socket.getRemoteSocketAddress() + " active=" + clients.size() + " resetPending=" + resetPending);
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
     *
     * 등록된 플레이어의 연결이 종료되면 상대방에게
     * 연결 종료 정보를 전달하고 현재 세션을 정리한다.
     *
     * 모든 연결이 종료되면 새로운 경기를 준비한다.
     *
     * @param client 연결이 종료된 클라이언트
     */
    public synchronized void removeClient(
            ClientHandler client) {

        if (!clients.remove(client)) return;
        accounts.remove(client);

        // 기존 재도전 요청 제거
        rematchRequests.remove(client);

        Player removed = players.remove(client);

        // 등록된 플레이어가 연결을 종료한 경우
        if (removed != null && !resetPending) {

            resetPending = true;

            // 기존 경기의 상태 확인
            GameState previousState =
                    gameManager.getGameState();

            Message message =
                    new Message(MessageType.DISCONNECT);

            message.put("gameId",
                    gameManager.getGameId());

            message.put("playerId",
                    removed.getId());

            message.put("reason",
                    "OPPONENT_DISCONNECTED");

            message.put("gameState",
                    previousState.name());

            message.put("message",
                    "상대 플레이어의 연결이 종료되었습니다.");

            // 상대방에게 연결 종료 사실 전달
            broadcast(message);

            // 기존 경기의 연결 정리
            for (ClientHandler other : clients) {
                other.close();
            }

            System.out.println("플레이어 연결 종료: "
                    + removed.getId());
        }

        // 모든 연결이 종료되면 게임 초기화
        if (clients.isEmpty() && resetPending) {

            gameManager.initializeGame();

            players.clear();
            rematchRequests.clear();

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
     *
     * 전달받은 계정 ID가 데이터베이스에 존재하는지
     * 확인하고 동일 계정의 중복 참가를 방지한다.
     *
     * 이미 등록된 클라이언트는 기존 플레이어 정보를 반환한다.
     *
     * @param client 등록을 요청한 클라이언트
     * @param accountId 등록할 사용자 계정 ID
     * @throws IOException 등록 결과 전송 중 오류 발생 시
     */
    public synchronized void registerPlayer(
            ClientHandler client, String accountId)
            throws IOException {

        Message response =
                new Message(MessageType.REGISTER_RESULT);

        // 세션 초기화 중이거나 유효하지 않은 연결인지 확인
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

            String account;

            // 계정 ID가 전달되었는지 확인
            if (accountId == null || accountId.isBlank()) {

                response.put("success", "false");
                response.put("message", "로그인 계정 정보가 없습니다.");

                client.sendMessage(response);
                return;
            }

            // DB에 계정이 존재하는지 확인
            try {

                account = new battleShip_DB.UserDao()
                        .findAccount(accountId);

            } catch (IllegalArgumentException e) {

                response.put("success", "false");
                response.put("message", "올바르지 않은 계정 ID입니다.");

                client.sendMessage(response);
                return;

            } catch (java.sql.SQLException | IllegalStateException e) {

                System.err.println(
                        "계정 확인 실패: " + e.getMessage());

                response.put("success", "false");
                response.put("message", "데이터베이스 연결에 실패했습니다.");

                client.sendMessage(response);
                return;
            }

            // 존재하지 않는 계정
            if (account == null) {

                response.put("success", "false");
                response.put("message", "존재하지 않는 계정입니다.");

                client.sendMessage(response);
                return;
            }

            // 동일 계정의 중복 참가 방지
            if (accounts.containsValue(account)) {

                response.put("success", "false");
                response.put("message", "이미 접속 중인 계정입니다.");

                client.sendMessage(response);
                return;
            }

            // 기존 Main Logic을 이용하여 플레이어 등록
            player = gameManager.registerPlayer();

            if (player == null) {

                response.put("success", "false");
                response.put("message", "플레이어 등록 실패");

                client.sendMessage(response);
                return;
            }

            // 로그인 계정과 네트워크 플레이어 연결
            accounts.put(client, account);
            players.put(client, player);
        }

        // 등록 결과 전송
        response.put("success", "true");
        response.put("playerId", player.getId());
        response.put("gameId", gameManager.getGameId());
        response.put("message", "플레이어 등록 성공");

        client.sendMessage(response);

        // 신규 플레이어가 등록된 경우에만
        // 전체 플레이어에게 게임 상태 전송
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
            if (client.isClosed()) continue;

            try {

                client.sendMessage(message);

            } catch (IOException e) {

                client.logFailure("SEND_FAILED", e);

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

        Message response = new Message(MessageType.READY_RESULT);

        Player player = players.get(client);

        if (player == null || resetPending) {

            response.put("success", "false");
            response.put("message", "준비 요청을 처리할 수 없습니다.");

            client.sendMessage(response);
            return;
        }

        String playerId = player.getId();

        boolean success = gameManager.setPlayerReady(playerId);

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

        if (gameManager.getGameState() == GameState.PLAYING) {

            broadcastDiceResult();

            Message start = new Message(MessageType.GAME_START);

            start.put("gameId", gameManager.getGameId());

            start.put("currentTurnPlayerId", gameManager.getCurrentTurnPlayerId());

            broadcast(start);

            // 전투 시작 시 초기 보드 상태 동기화
            sendBoardUpdates();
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

    /** 전체 함선을 서버에서 재배치하고 요청자에게만 위치를 반환한다. */
    public synchronized void randomPlaceFleet(ClientHandler client) throws IOException {
        Message response = new Message(MessageType.RANDOM_PLACE_RESULT);
        response.put("gameId", gameManager.getGameId());
        Player player = players.get(client);
        List<ShipPlacement> fleet = null;
        if (player != null && !resetPending) {
            fleet = gameManager.randomPlaceAllShips(player.getId());
        }
        boolean success = fleet != null && fleet.size() == 10;
        response.put("success", String.valueOf(success));
        if (success) {
            response.put("count", String.valueOf(fleet.size()));
            for (int i = 0; i < fleet.size(); i++) {
                ShipPlacement ship = fleet.get(i);
                String key = "ship" + i + ".";
                response.put(key + "id", ship.getShipId());
                response.put(key + "type", ship.getType().name());
                response.put(key + "row", String.valueOf(ship.getStartRow()));
                response.put(key + "col", String.valueOf(ship.getStartCol()));
                response.put(key + "direction", ship.getDirection().name());
            }
            System.out.println("랜덤 배치 완료: " + player.getId());
        } else {
            response.put("message", "Random placement failed or is not available now.");
        }
        client.sendMessage(response);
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
    
    /**
     * 클라이언트의 공격 요청을 처리한다.
     * 기존 GameManager를 통해 공격 결과를 판정하고
     * 공격 결과 및 변경된 게임 상태를 전달한다.
     *
     * @param client 공격을 요청한 클라이언트
     * @param message 공격 좌표가 포함된 메시지
     * @throws IOException 결과 전송 중 오류 발생 시
     */
    public synchronized void attack(
            ClientHandler client, Message message)
            throws IOException {

        Player player = players.get(client);

        if (player == null || resetPending) {

            Message response =
                    new Message(MessageType.ATTACK_RESULT);

            response.put("status", "INVALID");
            response.put("errorCode", "INVALID_GAME_STATE");

            client.sendMessage(response);
            return;
        }

        int row;
        int col;

        try {

            row = Integer.parseInt(message.get("row"));
            col = Integer.parseInt(message.get("col"));

        } catch (IllegalArgumentException e) {

            Message response =
                    new Message(MessageType.ATTACK_RESULT);

            response.put("status", "INVALID");
            response.put("errorCode", "INVALID_INPUT");

            client.sendMessage(response);
            return;
        }

        Coordinate target = new Coordinate(row, col);

        String previousTurn =
                gameManager.getCurrentTurnPlayerId();

        // 기존 게임 로직을 이용하여 공격 처리
        AttackResult result = gameManager.attack(
                player.getId(), target);

        Message response =
                new Message(MessageType.ATTACK_RESULT);

        response.put("gameId", gameManager.getGameId());
        response.put("attackerId", player.getId());
        response.put("row", String.valueOf(row));
        response.put("col", String.valueOf(col));
        response.put("status", result.getStatus().name());
        response.put("sunkShipId", result.getSunkShipId());

        response.put("errorCode",
                result.getErrorCode() == null
                        ? null
                        : result.getErrorCode().name());

        // 잘못된 공격 결과는 요청한 플레이어에게만 전송
        if (result.getStatus() == AttackStatus.INVALID) {

            client.sendMessage(response);
            return;
        }

        // 정상적인 공격 결과는 양쪽 플레이어에게 전송
        broadcast(response);

        // 변경된 보드 상태 전달
        sendBoardUpdates();

        // 게임 종료 여부 확인
        if (gameManager.isGameOver()) {

            broadcastGameOver(player.getId());

        } else {

            String currentTurn =
                    gameManager.getCurrentTurnPlayerId();

            // 턴이 변경된 경우에만 TURN_UPDATE 전송
            if (!java.util.Objects.equals(
                    previousTurn, currentTurn)) {

                broadcastTurn();
            }
        }

        broadcastGameState();
    }
    
    /**
     * 현재 공격 턴 정보를 모든 플레이어에게 전달한다.
     */
    private void broadcastTurn() {

        Message message =
                new Message(MessageType.TURN_UPDATE);

        message.put("gameId", gameManager.getGameId());

        message.put("currentTurnPlayerId",
                gameManager.getCurrentTurnPlayerId());

        broadcast(message);
    }
    
    /**
     * 종료된 경기의 결과를 모든 플레이어에게 전달한다.
     *
     * @param winnerId 승리한 플레이어의 ID
     */
    private void broadcastGameOver(String winnerId) {

        GameResult result =
                gameManager.finishGame(winnerId);

        if (result == null) {
            return;
        }

        Message message =
                new Message(MessageType.GAME_OVER);

        message.put("gameId", result.getGameId());
        String winner = null;
        String loser = null;
        for (Map.Entry<ClientHandler, Player> entry : players.entrySet()) {
            String slot = entry.getValue().getId();
            if (slot.equals(result.getWinnerId())) winner = accounts.get(entry.getKey());
            if (slot.equals(result.getLoserId())) loser = accounts.get(entry.getKey());
        }
        boolean saved = false;
        if (winner != null && loser != null) {
            try {
                new battleShip_DB.GameResultDao().saveNetworkMatch(result, winner, loser);
                saved = true;
            } catch (java.sql.SQLException | IllegalStateException e) {
                System.err.println("전적 저장 실패 " + result.getGameId() + ": " + e.getMessage());
            }
        }
        message.put("historySaved", Boolean.toString(saved));
        message.put("winnerId", result.getWinnerId());
        message.put("loserId", result.getLoserId());

        message.put("durationSeconds",
                String.valueOf(result.getDurationSeconds()));

        message.put("totalTurns",
                String.valueOf(result.getTotalTurns()));

        message.put("finishedAt", result.getFinishedAt());

        broadcast(message);
    }
    
    /**
     * 각 플레이어에게 자신의 보드와
     * 상대방의 공개 가능한 보드 상태를 전달한다.
     */
    private void sendBoardUpdates() {

        for (Map.Entry<ClientHandler, Player> entry
                : players.entrySet()) {

            ClientHandler client = entry.getKey();
            Player player = entry.getValue();

            Player opponent = null;

            for (Player other : players.values()) {

                if (!other.getId().equals(player.getId())) {

                    opponent = other;
                    break;
                }
            }

            Message message =
                    new Message(MessageType.BOARD_UPDATE);

            message.put("gameId", gameManager.getGameId());

            message.put("playerId", player.getId());

            BoardView ownBoard =
                    player.getBoard().getOwnBoardView();

            message.put("boardSize",
                    String.valueOf(ownBoard.getSize()));

            message.put("ownBoard", encodeBoard(ownBoard));

            if (opponent != null) {

                BoardView opponentBoard;

                if (gameManager.isGameOver()) {

                    opponentBoard = opponent.getBoard()
                            .getRevealedBoardView();

                } else {

                    opponentBoard = opponent.getBoard()
                            .getPublicBoardView();
                }

                message.put("opponentBoard",
                        encodeBoard(opponentBoard));
            }

            try {

                if (client.isClosed()) continue;
                client.sendMessage(message);

            } catch (IOException e) {

                client.logFailure("BOARD_SEND_FAILED", e);

                client.close();
            }
        }
    }
    
    /**
     * 보드의 각 칸 상태를 문자열로 변환한다.
     *
     * @param board 변환할 보드 객체
     * @return 행 우선 순서로 변환된 보드 상태 문자열
     */
    private String encodeBoard(BoardView board) {

        StringBuilder builder = new StringBuilder();

        for (int row = 0; row < board.getSize(); row++) {

            for (int col = 0; col < board.getSize(); col++) {

                builder.append(board.getCellState(row, col));
            }
        }

        return builder.toString();
    }
    
    
    /**
     * 서버에서 결정된 주사위 결과와 선공 플레이어 정보를
     * 등록된 모든 플레이어에게 전달한다.
     *
     * 기존 Main Logic의 DiceResult를 활용하며,
     * 서버에서 별도로 주사위를 굴리지 않는다.
     */
    private void broadcastDiceResult() {

        DiceResult result = gameManager.getDiceResult();

        if (result == null) {
            return;
        }

        Message message =
                new Message(MessageType.DICE_RESULT);

        message.put("gameId", gameManager.getGameId());

        message.put("player1Id",
                result.getPlayer1Id());

        message.put("player2Id",
                result.getPlayer2Id());

        message.put("player1Roll",
                String.valueOf(result.getPlayer1Roll()));

        message.put("player2Roll",
                String.valueOf(result.getPlayer2Roll()));

        message.put("firstPlayerId",
                result.getFirstPlayerId());

        broadcast(message);
    }
    
    
    /**
     * 클라이언트의 항복 요청을 처리한다.
     *
     * 기존 GameManager의 항복 처리 기능을 활용하여
     * 승자와 패자를 결정하고 경기 종료 결과를 동기화한다.
     *
     * @param client 항복을 요청한 클라이언트
     * @throws IOException 결과 전송 중 오류 발생 시
     */
    public synchronized void surrender(
            ClientHandler client) throws IOException {

        Player player = players.get(client);

        Message response =
                new Message(MessageType.SURRENDER_RESULT);

        // 플레이어 등록 및 게임 진행 상태 확인
        if (player == null || resetPending
                || gameManager.getGameState()
                        != GameState.PLAYING) {

            response.put("success", "false");
            response.put("message",
                    "현재 항복할 수 없는 상태입니다.");

            client.sendMessage(response);
            return;
        }

        // 기존 Main Logic을 이용하여 항복 처리
        GameResult result =
                gameManager.surrender(player.getId());

        if (result == null) {

            response.put("success", "false");
            response.put("message", "항복 처리 실패");

            client.sendMessage(response);
            return;
        }

        // 항복 요청 처리 결과 전송
        response.put("success", "true");
        response.put("gameId", result.getGameId());
        response.put("playerId", player.getId());
        response.put("winnerId", result.getWinnerId());
        response.put("loserId", result.getLoserId());
        response.put("message", "항복 처리 완료");

        try {
            client.sendMessage(response);
        } catch (IOException e) {
            client.close();
        }

        // 경기 종료 후 양쪽 보드 상태 갱신
        sendBoardUpdates();

        // 양쪽 플레이어에게 경기 종료 결과 전달
        broadcastGameOver(result.getWinnerId());

        // 최종 게임 상태 동기화
        broadcastGameState();

        System.out.println("플레이어 항복: "
                + player.getId());

        System.out.println("승리 플레이어: "
                + result.getWinnerId());
    }
    
    /**
     * 클라이언트의 재도전 요청을 처리한다.
     *
     * 경기가 종료된 상태에서만 재도전을 요청할 수 있으며,
     * 두 플레이어가 모두 동의한 경우 새로운 경기를 시작한다.
     *
     * @param client 재도전을 요청한 클라이언트
     * @throws IOException 결과 전송 중 오류 발생 시
     */
    public synchronized void requestRematch(
            ClientHandler client) throws IOException {

        Player player = players.get(client);

        Message response =
                new Message(MessageType.REMATCH_RESULT);

        // 재도전 요청 가능 여부 확인
        if (player == null || resetPending
                || players.size() != 2
                || gameManager.getGameState()
                        != GameState.FINISHED) {

            response.put("success", "false");
            response.put("message",
                    "현재 재도전할 수 없는 상태입니다.");

            client.sendMessage(response);
            return;
        }

        // 재도전 동의 등록
        rematchRequests.add(client);

        System.out.println("재도전 요청: "
                + player.getId());

        // 두 플레이어가 모두 동의했는지 확인
        if (rematchRequests.size() == 2) {

            resetForRematch();

        } else {

            response.put("success", "true");
            response.put("gameId", gameManager.getGameId());
            response.put("playerId", player.getId());

            response.put("requestCount",
                    String.valueOf(rematchRequests.size()));

            response.put("started", "false");

            response.put("message",
                    "상대방의 재도전 동의를 기다리고 있습니다.");

            broadcast(response);
        }
    }
    
    /**
     * 기존 클라이언트 연결을 유지하면서
     * 새로운 경기를 생성한다.
     *
     * 기존 플레이어 ID를 유지하고,
     * 새로운 Player 객체와 보드를 생성한다.
     */
    private void resetForRematch() {

        String previousGameId = gameManager.getGameId();

        // 기존 플레이어 등록 순서 유지
        List<ClientHandler> orderedClients =
                new ArrayList<>(players.keySet());

        orderedClients.sort((a, b) ->
                players.get(a).getId().compareTo(
                        players.get(b).getId()));

        // 기존 경기 데이터 초기화
        gameManager.initializeGame();

        players.clear();
        rematchRequests.clear();

        // 기존 연결을 유지한 채 플레이어 재등록
        for (ClientHandler client : orderedClients) {

            Player player = gameManager.registerPlayer();

            // 정상적인 초기화에서는 발생하지 않아야 함
            if (player == null) {

                resetPending = true;

                for (ClientHandler connected : clients) {
                    connected.close();
                }

                return;
            }

            players.put(client, player);
        }

        Message response =
                new Message(MessageType.REMATCH_RESULT);

        response.put("success", "true");
        response.put("started", "true");
        response.put("previousGameId", previousGameId);
        response.put("gameId", gameManager.getGameId());
        response.put("message", "새로운 경기가 생성되었습니다.");

        broadcast(response);

        // 초기화된 게임 상태 및 보드 전달
        broadcastGameState();
        sendBoardUpdates();

        System.out.println("재도전 경기 생성 완료");

        System.out.println("새로운 경기 ID: "
                + gameManager.getGameId());
    }
    
    /**
     * 클라이언트의 이모지 전송 요청을 처리한다.
     *
     * 게임이 진행 중인 경우에만 이모지를 전송할 수 있으며,
     * 허용된 스티커 유형을 확인한 후 상대방에게 전달한다.
     *
     * @param client 이모지를 전송한 클라이언트
     * @param message 이모지 정보가 포함된 메시지
     * @throws IOException 메시지 전송 중 오류 발생 시
     */
    public synchronized void sendEmoji(
            ClientHandler client, Message message)
            throws IOException {

        Player player = players.get(client);

        // 플레이어 등록 및 게임 상태 확인
        if (player == null || resetPending
                || players.size() != 2
                || gameManager.getGameState()
                        != GameState.PLAYING) {

            Message error =
                    new Message(MessageType.ERROR);

            error.put("message",
                    "현재 이모지를 전송할 수 없는 상태입니다.");

            client.sendMessage(error);
            return;
        }

        String emoji = message.get("emoji");

        // 기존 GUI에서 사용하는 스티커 유형 검증
        if (emoji == null
                || !(emoji.equals("LOSER")
                || emoji.equals("COOL")
                || emoji.equals("SHOCK")
                || emoji.equals("ANGRY")
                || emoji.equals("CRY")
                || emoji.equals("GG"))) {

            Message error =
                    new Message(MessageType.ERROR);

            error.put("message",
                    "지원하지 않는 이모지입니다.");

            client.sendMessage(error);
            return;
        }

        // 송신자를 포함한 모든 플레이어에게 전달할 메시지 생성
        Message response =
                new Message(MessageType.EMOJI);

        response.put("gameId", gameManager.getGameId());
        response.put("playerId", player.getId());
        response.put("emoji", emoji);

        // 송신자를 포함한 양쪽 플레이어에게 이모지 전달
        broadcast(response);

        System.out.println("이모지 전송: "
                + player.getId() + " / " + emoji);
    }
}