package battleShip_Network;

import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.security.cert.CertificateException;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.Arrays;
import javax.net.ssl.*;

/** TLS for account traffic. The client trusts only the bundled server certificate. */
final class AccountTls {
    private AccountTls() {}

    static SSLServerSocket serverSocket() throws IOException {
        String location = System.getenv("BATTLESHIP_TLS_KEYSTORE");
        String secret = System.getenv("BATTLESHIP_TLS_PASSWORD");
        if (location == null || location.isBlank() || secret == null || secret.isEmpty()) {
            throw new IOException("Set BATTLESHIP_TLS_KEYSTORE and BATTLESHIP_TLS_PASSWORD.");
        }
        char[] password = secret.toCharArray();
        try {
            KeyStore store = KeyStore.getInstance("PKCS12");
            try (InputStream in = Files.newInputStream(Path.of(location))) {
                store.load(in, password);
            }
            KeyManagerFactory km = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
            km.init(store, password);
            SSLContext context = SSLContext.getInstance("TLS");
            context.init(km.getKeyManagers(), null, null);
            SSLServerSocket socket = (SSLServerSocket) context.getServerSocketFactory().createServerSocket();
            socket.setEnabledProtocols(new String[]{"TLSv1.3", "TLSv1.2"});
            return socket;
        } catch (GeneralSecurityException e) {
            throw new IOException("Cannot initialize account server TLS", e);
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    static SSLSocket clientSocket() throws IOException {
        try {
            X509Certificate pinned;
            try (InputStream in = AccountTls.class.getResourceAsStream("server.crt")) {
                if (in == null) throw new IOException("Missing bundled server.crt");
                pinned = (X509Certificate) CertificateFactory.getInstance("X.509").generateCertificate(in);
            }
            X509TrustManager trust = new X509TrustManager() {
                public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[]{pinned}; }
                public void checkClientTrusted(X509Certificate[] chain, String authType) throws CertificateException {
                    throw new CertificateException("Client certificate authentication not supported");
                }
                public void checkServerTrusted(X509Certificate[] chain, String authType) throws CertificateException {
                    if (chain == null || chain.length == 0 || !pinned.equals(chain[0])) {
                        throw new CertificateException("Unexpected account server certificate");
                    }
                    pinned.checkValidity();
                    chain[0].checkValidity();
                }
            };
            SSLContext context = SSLContext.getInstance("TLS");
            context.init(null, new TrustManager[]{trust}, null);
            SSLSocket socket = (SSLSocket) context.getSocketFactory().createSocket();
            socket.setEnabledProtocols(new String[]{"TLSv1.3", "TLSv1.2"});
            return socket;
        } catch (GeneralSecurityException e) {
            throw new IOException("Cannot initialize account client TLS", e);
        }
    }
}
