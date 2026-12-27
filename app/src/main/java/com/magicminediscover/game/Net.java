package com.magicminediscover.game;

import java.io.DataInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.security.SecureRandom;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.LinkedBlockingQueue;

import javax.net.ssl.SSLSocketFactory;

/**
 * Connexion au serveur multijoueur : un client WebSocket minimal (ws:// ou wss://), sans bibliotheque.
 * Deux fils d'execution (lecture, ecriture) ; le jeu ne fait que deposer et relever des messages, sans jamais attendre le reseau.
 */
final class Net {
    static final int CONNECTING = 0, OPEN = 1, CLOSED = 2;

    /** Message recu : texte (commande du serveur) ou donnees (jeu). */
    static final class Msg {
        String text;
        byte[] bin;
    }

    volatile int state = CONNECTING;
    volatile String error = "";
    private final ConcurrentLinkedQueue<Msg> in = new ConcurrentLinkedQueue<Msg>();
    private final LinkedBlockingQueue<byte[]> out = new LinkedBlockingQueue<byte[]>();
    private final SecureRandom rnd = new SecureRandom();
    private volatile Socket sock;
    private static final byte[] STOP = new byte[0];

    Net(final String url) {
        Thread t = new Thread(new Runnable() {
            public void run() {
                reader(url);
            }
        }, "net-lecture");
        t.setDaemon(true);
        t.start();
    }

    Msg poll() {
        return in.poll();
    }

    void sendText(String s) {
        try {
            out.offer(frame(1, s.getBytes("UTF-8")));
        } catch (Exception ignored) {
            // UTF-8 existe toujours
        }
    }

    void sendBin(byte[] b, int len) {
        out.offer(frame(2, len == b.length ? b : java.util.Arrays.copyOf(b, len)));
    }

    void close() {
        state = CLOSED;
        out.offer(STOP);
        try {
            if (sock != null) sock.close();
        } catch (Exception ignored) {
            // deja ferme
        }
    }

    /** Trame envoyee par un client : toujours masquee. */
    private byte[] frame(int op, byte[] d) {
        int n = d.length, h = n < 126 ? 2 : n < 65536 ? 4 : 10;
        byte[] f = new byte[h + 4 + n];
        f[0] = (byte) (0x80 | op);
        if (n < 126) {
            f[1] = (byte) (0x80 | n);
        } else if (n < 65536) {
            f[1] = (byte) (0x80 | 126);
            f[2] = (byte) (n >> 8);
            f[3] = (byte) n;
        } else {
            f[1] = (byte) (0x80 | 127);
            f[6] = (byte) (n >> 24);
            f[7] = (byte) (n >> 16);
            f[8] = (byte) (n >> 8);
            f[9] = (byte) n;
        }
        byte[] m = new byte[4];
        rnd.nextBytes(m);
        System.arraycopy(m, 0, f, h, 4);
        for (int i = 0; i < n; i++) f[h + 4 + i] = (byte) (d[i] ^ m[i & 3]);
        return f;
    }

    private void fail(String why) {
        if (state != CLOSED) error = why;
        state = CLOSED;
        out.offer(STOP);
    }

    private void reader(String url) {
        try {
            URI u = URI.create(url);
            boolean tls = "wss".equals(u.getScheme());
            int port = u.getPort() > 0 ? u.getPort() : tls ? 443 : 80;
            Socket s = new Socket();
            sock = s;
            // le serveur gratuit met jusqu'a une minute a se reveiller
            s.connect(new InetSocketAddress(u.getHost(), port), 75000);
            s.setTcpNoDelay(true);
            s.setSoTimeout(75000);
            if (tls) {
                javax.net.ssl.SSLSocket ss = (javax.net.ssl.SSLSocket) ((SSLSocketFactory) SSLSocketFactory.getDefault()).createSocket(s, u.getHost(), port, true);
                // le certificat doit etre celui du serveur demande, pas seulement un certificat valable
                boolean checked = false;
                try {
                    javax.net.ssl.SSLParameters sp = ss.getSSLParameters();
                    sp.setEndpointIdentificationAlgorithm("HTTPS");
                    ss.setSSLParameters(sp);
                    checked = true;
                } catch (Throwable old) {
                    // anciens Android : verification faite juste apres, a la main
                }
                ss.startHandshake();
                if (!checked && !javax.net.ssl.HttpsURLConnection.getDefaultHostnameVerifier().verify(u.getHost(), ss.getSession())) {
                    throw new java.io.IOException("certificat");
                }
                s = ss;
                sock = s;
            }
            final OutputStream os = s.getOutputStream();
            InputStream is = s.getInputStream();
            byte[] kb = new byte[16];
            rnd.nextBytes(kb);
            String path = u.getRawPath() == null || u.getRawPath().isEmpty() ? "/" : u.getRawPath();
            String req = "GET " + path + " HTTP/1.1\r\nHost: " + u.getHost() + "\r\nUpgrade: websocket\r\nConnection: Upgrade\r\nSec-WebSocket-Key: "
                    + b64(kb) + "\r\nSec-WebSocket-Version: 13\r\n\r\n";
            os.write(req.getBytes("US-ASCII"));
            os.flush();
            // lecture de l'en-tete de reponse, jusqu'a la ligne vide
            StringBuilder head = new StringBuilder();
            int c, run = 0;
            while (run < 4 && (c = is.read()) >= 0) {
                head.append((char) c);
                run = (c == '\r' && (run == 0 || run == 2)) || (c == '\n' && (run == 1 || run == 3)) ? run + 1 : 0;
                if (head.length() > 8000) break;
            }
            if (head.indexOf(" 101 ") < 0) {
                fail("serveur");
                s.close();
                return;
            }
            s.setSoTimeout(60000);
            state = OPEN;
            Thread w = new Thread(new Runnable() {
                public void run() {
                    try {
                        while (true) {
                            byte[] f = out.take();
                            if (f == STOP) return;
                            os.write(f);
                            os.flush();
                        }
                    } catch (Exception e) {
                        fail("envoi");
                    }
                }
            }, "net-ecriture");
            w.setDaemon(true);
            w.start();
            DataInputStream d = new DataInputStream(is);
            java.io.ByteArrayOutputStream part = new java.io.ByteArrayOutputStream();
            int partOp = 1;
            while (state == OPEN) {
                int b0 = d.readUnsignedByte(), b1 = d.readUnsignedByte();
                long n = b1 & 127;
                if (n == 126) n = d.readUnsignedShort();
                else if (n == 127) n = d.readLong();
                if (n < 0 || n > 4 * 1024 * 1024) throw new java.io.IOException("trame trop grande");
                byte[] data = new byte[(int) n];
                d.readFully(data);
                int op = b0 & 15;
                boolean fin = (b0 & 0x80) != 0;
                if (op == 8) break;
                if (op == 9) {
                    out.offer(frame(10, data));
                    continue;
                }
                if (op == 10) continue;
                if (op == 0) {
                    part.write(data);
                    if (!fin) continue;
                    data = part.toByteArray();
                    part.reset();
                    op = partOp;
                } else if (!fin) {
                    part.reset();
                    part.write(data);
                    partOp = op;
                    continue;
                }
                Msg m = new Msg();
                if (op == 1) m.text = new String(data, "UTF-8");
                else m.bin = data;
                in.add(m);
            }
            fail("ferme");
            s.close();
        } catch (Throwable e) {
            fail(e instanceof java.net.SocketTimeoutException ? "delai" : "reseau");
        }
    }

    private static String b64(byte[] b) {
        final String A = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < b.length; i += 3) {
            int v = (b[i] & 255) << 16 | (i + 1 < b.length ? (b[i + 1] & 255) << 8 : 0) | (i + 2 < b.length ? b[i + 2] & 255 : 0);
            s.append(A.charAt(v >> 18 & 63)).append(A.charAt(v >> 12 & 63)).append(i + 1 < b.length ? A.charAt(v >> 6 & 63) : '=').append(i + 2 < b.length ? A.charAt(v & 63) : '=');
        }
        return s.toString();
    }
}
