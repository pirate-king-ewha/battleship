package battleShip_Network;

import battleShip_DTOs.GameResult;
import java.io.*;
import java.net.*;
import javax.net.ssl.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Client for the account service on port 5001; no direct JDBC access. */
public final class AccountClient implements AutoCloseable {
    public static final int PORT = 5001;
    private final Socket socket;
    private final DataInputStream in;
    private final DataOutputStream out;
    private String accountId;

    public AccountClient(String host) throws IOException {
        this(host, PORT);
    }

    public AccountClient(String host, int port) throws IOException {
        socket = AccountTls.clientSocket();
        try {
            socket.connect(new InetSocketAddress(host, port), 5000);
            socket.setSoTimeout(15000);
            ((SSLSocket) socket).startHandshake();
            in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
            out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
        } catch (IOException | RuntimeException e) {
            try { socket.close(); } catch (IOException ignored) { }
            throw e;
        }
    }

    public synchronized void register(String id, char[] password) throws IOException {
        credentials("REGISTER", id, password);
    }

    public synchronized String login(String id, char[] password) throws IOException {
        accountId = null;
        accountId = credentials("LOGIN", id, password);
        return accountId;
    }

    private String credentials(String command, String id, char[] password) throws IOException {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(password, "password");
        try {
            out.writeUTF(command);
            out.writeUTF(id);
            out.writeUTF(new String(password));
            out.flush();
            return reply();
        } catch (IOException e) {
            closeAfterFailure();
            throw e;
        }
    }

    public synchronized List<GameResult> getHistory() throws IOException {
        try {
            out.writeUTF("HISTORY");
            out.flush();
            reply();
            int count = in.readInt();
            if (count < 0 || count > 50) throw new IOException("Invalid history size.");
            List<GameResult> results = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                results.add(new GameResult(in.readUTF(), in.readUTF(), in.readUTF(),
                        in.readLong(), in.readInt(), in.readUTF()));
            }
            return results;
        } catch (IOException e) {
            closeAfterFailure();
            throw e;
        }
    }

    public synchronized void saveBotMatch(GameResult result, String localSlot) throws IOException {
        Objects.requireNonNull(result, "result");
        Objects.requireNonNull(localSlot, "localSlot");
        try {
            out.writeUTF("SAVE_BOT_MATCH");
            out.writeUTF(result.getGameId());
            out.writeUTF(result.getWinnerId());
            out.writeUTF(result.getLoserId());
            out.writeLong(result.getDurationSeconds());
            out.writeInt(result.getTotalTurns());
            out.writeUTF(result.getFinishedAt());
            out.writeUTF(localSlot);
            out.flush();
            reply();
        } catch (IOException e) {
            closeAfterFailure();
            throw e;
        }
    }

    public synchronized void logout() throws IOException {
        accountId = null;
        try {
            out.writeUTF("LOGOUT");
            out.flush();
            reply();
        } catch (IOException e) {
            closeAfterFailure();
            throw e;
        }
    }

    public synchronized String getAccountId() { return accountId; }

    /** A local socket check cannot guarantee that the remote server is still connected. */
    public synchronized boolean isConnected() {
        return socket.isConnected() && !socket.isClosed();
    }

    private String reply() throws IOException {
        boolean success = in.readBoolean();
        String message = in.readUTF();
        if (!success) throw new IllegalArgumentException(message);
        return message;
    }

    private void closeAfterFailure() {
        accountId = null;
        try { socket.close(); } catch (IOException ignored) { }
    }

    @Override
    public synchronized void close() throws IOException {
        // Closing TCP also clears the server-side connection's login state.
        accountId = null;
        socket.close();
    }
}
