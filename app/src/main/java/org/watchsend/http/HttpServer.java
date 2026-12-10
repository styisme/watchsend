package org.watchsend.http;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import javax.net.ssl.SSLContext;

import org.watchsend.OldSendService;

/**
 * 极简 HTTP(S) 服务端。
 *
 * 对齐官方对连接的约束（packages/core/src/http/server/connection_limit.rs）：
 * 官方是总 64 / 每 IP 8，手表资源更紧张，这里取总 16 / 每 IP 6，
 * 防止单个对端（或恶意脚本）把文件描述符和线程吃光。
 */
public class HttpServer {

    private static final int MAX_CONNECTIONS = 16;
    private static final int MAX_CONNECTIONS_PER_IP = 6;

    private final int port;
    private final Router router;
    private final SSLContext sslContext;
    private ServerSocket server;
    private volatile boolean running;

    private final AtomicInteger total = new AtomicInteger(0);
    private final Map<String, Integer> perIp = new HashMap<String, Integer>();

    /** 1.22.0：本次监听是否拿到了 IPv6 双栈（false 表示只有 IPv4）。 */
    private volatile boolean dualStack;
    /** 双栈自检期间的时间窗：这个窗口内的本机回环探测连接直接丢弃，避免在日志里刷错误。 */
    private volatile long probeUntil;

    public HttpServer(int port, Router router, SSLContext sslContext) {
        this.port = port;
        this.router = router;
        this.sslContext = sslContext;
    }

    private ServerSocket createServerSocket() throws IOException {
        if (sslContext != null) return sslContext.getServerSocketFactory().createServerSocket();
        return new ServerSocket();
    }

    /** 设置项 ipv6_dual（默认开）：关掉就回到纯 IPv4 监听，给个别机型留后路。 */
    public static boolean isDualStackEnabled() {
        return org.watchsend.OldSendService.getPrefBooleanGlobal("ipv6_dual", true);
    }

    public void start() throws IOException {
        running = true;
        // 1.22.0：先试 IPv6 双栈，失败或被自检证明丢了 IPv4 才回退，回退路径与 1.21.1 完全一致
        if (isDualStackEnabled() && startDualStack()) return;
        startV4Only();
    }

    private void startV4Only() throws IOException {
        running = true;
        server = createServerSocket();
        server.setReuseAddress(true);
        server.bind(new InetSocketAddress(port));
        dualStack = false;
        acceptLoop();
        OldSendService.log("监听: IPv4 端口 " + port);
    }

    /**
     * IPv6 双栈监听。
     *
     * 为什么不是"两个 socket 各绑一栈"：Linux 默认 bindv6only=0，只绑 0.0.0.0 的那个 socket
     * 不接受 IPv6 连接，而再绑一个 "::" 又会和已有的 0.0.0.0 冲突（EADDRINUSE）。
     * 所以只能反过来：直接绑 "::"，让内核把 IPv4-mapped 连接一起交上来。
     *
     * 但个别内核是 bindv6only=1，那样绑 "::" 会悄悄丢掉 IPv4——局域网的主要玩法就没了。
     * 因此绑完必须自检：真去连一次 127.0.0.1，连不通就立刻 close 并回退。
     * 自检走的是本机回环，不影响外部设备。
     */
    private boolean startDualStack() {
        ServerSocket s6 = null;
        try {
            s6 = createServerSocket();
            s6.setReuseAddress(true);
            s6.bind(new InetSocketAddress(java.net.InetAddress.getByName("::"), port));
        } catch (Throwable t) {
            if (s6 != null) {
                try { s6.close(); } catch (Throwable ignored) {}
            }
            OldSendService.log("IPv6 绑定失败，改用 IPv4: " + t.getMessage());
            return false;
        }
        server = s6;
        dualStack = true;
        acceptLoop();

        probeUntil = System.currentTimeMillis() + 3000L;
        boolean v4ok = probeLoopbackV4(port);
        if (v4ok) {
            OldSendService.log("监听: IPv6 双栈 :: 端口 " + port);
            return true;
        }
        OldSendService.log("双栈绑定后 IPv4 不可达，回退为仅 IPv4");
        stop();
        return false;
    }

    /** 本机 IPv4 回环连接探测：只证明"127.0.0.1 能不能连到这个端口"。 */
    private boolean probeLoopbackV4(int port) {
        Socket s = null;
        try {
            s = new Socket();
            s.connect(new InetSocketAddress(java.net.InetAddress.getByName("127.0.0.1"), port), 800);
            return true;
        } catch (Throwable t) {
            return false;
        } finally {
            try { if (s != null) s.close(); } catch (Throwable ignored) {}
        }
    }

    private void acceptLoop() {
        Thread t = new Thread(new Runnable() {
            public void run() {
                while (running) {
                    try {
                        final Socket s = server.accept();
                        // 双栈自检的那一次回环连接：静默丢弃，别在日志里留一条假的连接错误
                        if (s.getInetAddress() != null && s.getInetAddress().isLoopbackAddress()
                                && System.currentTimeMillis() < probeUntil) {
                            try { s.close(); } catch (Throwable ignored) {}
                            continue;
                        }
                        // 单 IP 并发上限按规范化后的地址计数，避免同一对端以 ::ffff:a.b.c.d 与 a.b.c.d 两类键各占一份配额
                        final String ip = s.getInetAddress() == null ? "" : org.watchsend.util.IpUtil.canonical(s.getInetAddress().getHostAddress());
                        if (!acquire(ip)) {
                            reject(s);
                            continue;
                        }
                        Thread th = new Thread(new Runnable() {
                            public void run() {
                                try { handle(s); } finally { release(ip); }
                            }
                        }, "http-conn");
                        th.setDaemon(true);
                        th.start();
                    } catch (IOException e) {
                        if (running) OldSendService.log("accept: " + e.getMessage());
                    }
                }
            }
        }, "http-accept");
        t.setDaemon(true);
        t.start();
    }

    private synchronized boolean acquire(String ip) {
        if (total.get() >= MAX_CONNECTIONS) return false;
        Integer n = perIp.get(ip);
        int cur = n == null ? 0 : n.intValue();
        if (cur >= MAX_CONNECTIONS_PER_IP) return false;
        total.incrementAndGet();
        perIp.put(ip, Integer.valueOf(cur + 1));
        return true;
    }

    private synchronized void release(String ip) {
        total.decrementAndGet();
        Integer n = perIp.get(ip);
        if (n == null) return;
        int cur = n.intValue() - 1;
        if (cur <= 0) perIp.remove(ip);
        else perIp.put(ip, Integer.valueOf(cur));
    }

    /** 超限时直接回 503 并断开，不解析请求体，避免被拖住资源。 */
    private void reject(Socket s) {
        try {
            // 超限连接必须在限定时间内处理完：TLS 模式下 s 是未握手的 SSLSocket，
            // 往它写明文会触发阻塞式握手，把 accept 线程永久卡死 → 整个服务不再接新连接。
            s.setSoTimeout(3000);
            if (s instanceof javax.net.ssl.SSLSocket) return;
            OutputStream out = s.getOutputStream();
            String body = "{\"error\":\"too many connections\"}";
            out.write(("HTTP/1.1 503 Service Unavailable\r\n"
                    + "Content-Type: application/json; charset=utf-8\r\n"
                    + "Content-Length: " + body.getBytes("UTF-8").length + "\r\n"
                    + "Connection: close\r\n\r\n" + body).getBytes("UTF-8"));
            out.flush();
        } catch (Exception ignored) {
        } finally {
            try { s.close(); } catch (Exception ignored) {}
        }
    }

    private void handle(Socket s) {
        try {
            s.setSoTimeout(300000);
            String peerFp = null;
            if (s instanceof javax.net.ssl.SSLSocket) {
                javax.net.ssl.SSLSocket ss = (javax.net.ssl.SSLSocket) s;
                try {
                    ss.startHandshake();
                    peerFp = peerFingerprint(ss);
                } catch (Exception e) {
                    OldSendService.log("TLS 握手失败: " + e);
                    return;
                }
            }
            InputStream in = new BufferedInputStream(s.getInputStream(), 8192);
            OutputStream out = new BufferedOutputStream(s.getOutputStream(), 8192);
            HttpRequest req = HttpRequest.parse(in, s.getInetAddress());
            req.peerCertFingerprint = peerFp;
            HttpResponse resp = router.dispatch(req);
            resp.writeTo(out);
            out.flush();
        } catch (Exception e) {
            OldSendService.log("conn error: " + e);
        } finally {
            try { s.close(); } catch (Exception ignored) {}
        }
    }

    /** 官方在 https 模式下用对端证书指纹代表发送方身份（server_cert_verifier.rs）。 */
    private static String peerFingerprint(javax.net.ssl.SSLSocket ss) {
        try {
            java.security.cert.Certificate[] certs = ss.getSession().getPeerCertificates();
            if (certs != null && certs.length > 0) {
                return org.watchsend.util.SelfSignedCert.fingerprintOf(certs[0].getEncoded());
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    public void stop() {
        running = false;
        try { if (server != null) server.close(); } catch (Exception ignored) {}
    }
}
