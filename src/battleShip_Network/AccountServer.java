package battleShip_Network;

import battleShip_DB.AccountService;
import battleShip_DTOs.GameResult;
import java.io.*;
import java.net.*;
import javax.net.ssl.*;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.*;

/** Account requests only; PVP continues to use GameServer. */
public final class AccountServer {
    public static final int PORT = 5001;
    private static final int MAX_CLIENTS = 16;
    private static final int READ_TIMEOUT_MS = 0; // Persistent local account sessions

    public static void main(String[] args) throws IOException {
        // Loopback by default for local development. LAN binding is explicit.
        String host = args.length == 0 ? "127.0.0.1" : args[0];
        ExecutorService workers = new ThreadPoolExecutor(
                MAX_CLIENTS, MAX_CLIENTS, 0L, TimeUnit.MILLISECONDS,
                new SynchronousQueue<>(), new ThreadPoolExecutor.AbortPolicy());
        try (SSLServerSocket server = AccountTls.serverSocket()) {
            server.bind(new InetSocketAddress(host, PORT));
            System.out.println("AccountServer listening on " + host + ":" + PORT);
            while (true) {
                Socket socket = server.accept();
                try {
                    workers.execute(() -> handleTlsClient((SSLSocket) socket));
                } catch (RejectedExecutionException e) {
                    socket.close();
                }
            }
        } finally {
            workers.shutdownNow();
        }
    }

    private static void handleTlsClient(SSLSocket socket) {
        try (SSLSocket client = socket) {
            client.setSoTimeout(10000);
            client.startHandshake();
            client.setSoTimeout(READ_TIMEOUT_MS);
            handleClient(client);
        } catch (IOException e) {
            System.err.println(java.time.OffsetDateTime.now() + " [ACCOUNT] TLS_FAILED remote=" + socket.getRemoteSocketAddress() + " " + e);
        }
    }

    private static void handleClient(Socket socket) {
        // Login state belongs to this connection, not to a global variable.
        String accountId = null;
        String lastCommand = "NONE";
        AccountService service = new AccountService();
        try (Socket client = socket;
             DataInputStream in = new DataInputStream(new BufferedInputStream(client.getInputStream()));
             DataOutputStream out = new DataOutputStream(new BufferedOutputStream(client.getOutputStream()))) {
            while (true) {
                String command = in.readUTF();
                lastCommand = switch (command) {
                    case "REGISTER", "LOGIN", "HISTORY", "SAVE_BOT_MATCH", "LOGOUT", "QUIT" -> command;
                    default -> "UNKNOWN";
                };
                switch (command) {
                    case "REGISTER": {
                        String id = in.readUTF();
                        char[] password = in.readUTF().toCharArray();
                        try {
                            service.register(id, password);
                            reply(out, true, "Account created.");
                        } catch (IllegalArgumentException e) {
                            reply(out, false, e.getMessage());
                        } catch (SQLException | IllegalStateException e) {
                            databaseError(out, e);
                        } finally {
                            Arrays.fill(password, '\0');
                        }
                        break;
                    }
                    case "LOGIN": {
                        String id = in.readUTF();
                        char[] password = in.readUTF().toCharArray();
                        accountId = null;
                        try {
                            accountId = service.login(id, password);
                            reply(out, true, accountId);
                        } catch (IllegalArgumentException e) {
                            reply(out, false, e.getMessage());
                        } catch (SQLException | IllegalStateException e) {
                            databaseError(out, e);
                        } finally {
                            Arrays.fill(password, '\0');
                        }
                        break;
                    }
                    case "HISTORY": {
                        if (accountId == null) {
                            reply(out, false, "Login required.");
                            break;
                        }
                        List<GameResult> results;
                        try {
                            results = service.getHistory(accountId);
                        } catch (SQLException | IllegalStateException e) {
                            databaseError(out, e);
                            break;
                        }
                        out.writeBoolean(true);
                        out.writeUTF("History loaded.");
                        out.writeInt(results.size());
                        for (GameResult result : results) {
                            out.writeUTF(result.getGameId());
                            out.writeUTF(result.getWinnerId());
                            out.writeUTF(result.getLoserId());
                            out.writeLong(result.getDurationSeconds());
                            out.writeInt(result.getTotalTurns());
                            out.writeUTF(result.getFinishedAt());
                        }
                        out.flush();
                        break;
                    }
                    case "SAVE_BOT_MATCH": {
                        String gameId = in.readUTF();
                        String winner = in.readUTF();
                        String loser = in.readUTF();
                        long duration = in.readLong();
                        int turns = in.readInt();
                        String finishedAt = in.readUTF();
                        String localSlot = in.readUTF();
                        if (accountId == null) {
                            reply(out, false, "Login required.");
                            break;
                        }
                        try {
                            java.util.UUID.fromString(gameId);
                            java.time.LocalDateTime.parse(finishedAt);
                            if (duration < 0 || turns < 0 || winner.equals(loser)
                                    || !(localSlot.equals(winner) || localSlot.equals(loser))) {
                                throw new IllegalArgumentException("Invalid match result.");
                            }
                            GameResult result = new GameResult(gameId, winner, loser, duration, turns, finishedAt);
                            service.saveBotMatch(result, accountId, localSlot);
                            reply(out, true, "Match saved.");
                        } catch (IllegalArgumentException | java.time.DateTimeException e) {
                            reply(out, false, "Invalid match result.");
                        } catch (SQLException | IllegalStateException e) {
                            databaseError(out, e);
                        }
                        break;
                    }
                    case "LOGOUT":
                        accountId = null;
                        reply(out, true, "Logged out.");
                        break;
                    case "QUIT":
                        reply(out, true, "Disconnected.");
                        return;
                    default:
                        reply(out, false, "Unknown account command.");
                        return;
                }
            }
        } catch (EOFException | SocketTimeoutException e) {
            System.out.println(java.time.OffsetDateTime.now() + " [ACCOUNT] END remote=" + socket.getRemoteSocketAddress() + " last=" + lastCommand + " " + e.getClass().getSimpleName());
        } catch (IOException e) {
            System.err.println(java.time.OffsetDateTime.now() + " [ACCOUNT] IO_FAILED remote=" + socket.getRemoteSocketAddress() + " last=" + lastCommand + " " + e);
        }
    }

    private static void reply(DataOutputStream out, boolean success, String message) throws IOException {
        out.writeBoolean(success);
        out.writeUTF(message == null ? "" : message);
        out.flush();
    }

    private static void databaseError(DataOutputStream out, Exception error) throws IOException {
        // Do not expose connection details or credentials to the client.
        System.err.println("Account database error: " + error.getClass().getSimpleName());
        reply(out, false, "Database operation failed.");
    }
}
