package org.watchsend.util;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

/**
 * 跨网直连的信令（1.21.0）。
 *
 * 思路：公共中转那条通道慢，但它有一个别的通道没有的优点——一定通。
 * 所以只用它来传"几百字节的握手信息"，真正的文件走两台设备之间的 TCP 直连。
 * 也就是：6 位码不变，双方各自把"我外面能被连到的地址"发到自己的 topic，
 * 然后读对方的 topic，谁先看到谁的地址就去连，连上之后立刻满带宽。
 *
 * 地址从哪来：能自动开洞的走 UPnP / NAT-PMP 拿到公网 ip:port；
 * 有公网 IPv6 的直接用 [v6]:port。都拿不到就没有候选，函数会返回空列表，
 * 调用方据此提示"直连不可用，已走中转"——绝不假装成功。
 */
public class DirectLink {

    /** 信令 topic，与文件中转的 wsx2_ 前缀分开，避免两种消息互相干扰。 */
    private static final String SIGNAL_BASE = "https://ntfy.sh/wsx2d_";

    public static class Cand {
        public String host;
        public int port;
        /** upnp / pmp / v6 */
        public String type;

        public Cand(String host, int port, String type) {
            this.host = host;
            this.port = port;
            this.type = type;
        }

        public String label() { return type + " " + host + ":" + port; }
    }

    public static class Setup {
        public boolean inboundReady;   // 本机在公网上真的能被连进来
        public List<Cand> cands = new ArrayList<Cand>();
        public String message = "";
    }

    /**
     * 接收方开洞：先试 UPnP，失败再试 NAT-PMP，两个都不行就退到 IPv6。
     * 这个调用会阻塞 3–8 秒（SSDP 等响应），必须放在线程里跑。
     */
    public static Setup prepareInbound(Context ctx, int port, int leaseSec) {
        Setup s = new Setup();
        UpnpClient.Result u = UpnpClient.mapPort(ctx, port, leaseSec);
        if (u.ok && u.externalIp != null) {
            s.cands.add(new Cand(u.externalIp, u.externalPort, "upnp"));
            s.inboundReady = true;
            s.message = "upnp";
        } else {
            NatPmpClient.Result n = NatPmpClient.mapPort(ctx, port, leaseSec);
            if (n.ok && n.externalIp != null) {
                s.cands.add(new Cand(n.externalIp, n.externalPort, "pmp"));
                s.inboundReady = true;
                s.message = "pmp";
            } else {
                // 两个都没成，把原因留给调用方提示；先看看有没有公网 IPv6 能救
                s.message = (u.message != null ? u.message : "") + "/" + (n.message != null ? n.message : "");
            }
        }
        addV6(s, port);
        return s;
    }

    /** 发送方：不需要开洞（是它主动连出去），但如果路由器已经映射过，也把自己的地址发出去备用。 */
    public static Setup prepareOutbound(int port) {
        Setup s = new Setup();
        addV6(s, port);
        return s;
    }

    /** 公网 IPv6 才能直连；fe80(链路本地)/fc00(fd 内网) 一律不算。 */
    private static void addV6(Setup s, int port) {
        try {
            String v6 = org.watchsend.OldSendService.getIpv6();
            if (v6 == null) return;
            String low = v6.toLowerCase();
            if (low.startsWith("fe") || low.startsWith("fc") || low.startsWith("fd")) return;
            s.cands.add(new Cand(v6, port, "v6"));
        } catch (Throwable ignored) {
        }
    }

    /** 把自己的候选地址发布到自己的信令 topic（几百字节，一秒内到达）。 */
    public static boolean publish(String pin, String role, List<Cand> cands) {
        try {
            JSONObject o = new JSONObject();
            o.put("r", role);
            o.put("ts", System.currentTimeMillis());
            JSONArray arr = new JSONArray();
            for (Cand c : cands) {
                JSONObject j = new JSONObject();
                j.put("h", c.host);
                j.put("p", c.port);
                j.put("t", c.type);
                arr.put(j);
            }
            o.put("c", arr);

            HttpURLConnection conn = (HttpURLConnection) new URL(SIGNAL_BASE + pin + "_" + role).openConnection();
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            OutputStream os = conn.getOutputStream();
            os.write(o.toString().getBytes("UTF-8"));
            os.flush();
            os.close();
            int code = conn.getResponseCode();
            conn.disconnect();
            return code < 300;
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * 轮询对方的信令 topic，直到拿到候选或超时。
     * 之所以用轮询而不是长连接：手表上长连接容易被系统掐，轮询每 2 秒一次足够，
     * 而且能顺手在超时前多次重试（对方可能晚几秒才发布）。
     */
    public static List<Cand> fetch(String pin, String peerRole, int timeoutSec, CancelFlag cancel) {
        long deadline = System.currentTimeMillis() + timeoutSec * 1000L;
        while (System.currentTimeMillis() < deadline) {
            if (cancel != null && cancel.isCancelled()) return new ArrayList<Cand>();
            List<Cand> got = pollOnce(pin, peerRole);
            if (!got.isEmpty()) return got;
            try { Thread.sleep(2000); } catch (InterruptedException ignored) {}
        }
        return new ArrayList<Cand>();
    }

    /** 单次读取：取最近 60 秒内的消息里最新的一条候选。 */
    private static List<Cand> pollOnce(String pin, String peerRole) {
        List<Cand> out = new ArrayList<Cand>();
        HttpURLConnection conn = null;
        try {
            URL url = new URL(SIGNAL_BASE + pin + "_" + peerRole + "/json?poll=1&since=60s");
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(15000);
            InputStream is = conn.getInputStream();
            BufferedReader br = new BufferedReader(new InputStreamReader(is, "UTF-8"));
            String line;
            long bestTs = 0;
            JSONObject best = null;
            while ((line = br.readLine()) != null) {
                if (line.trim().length() == 0) continue;
                try {
                    JSONObject o = new JSONObject(line);
                    String msg = o.optString("message", "");
                    if (msg.length() == 0) continue;
                    JSONObject body = new JSONObject(msg);
                    long ts = body.optLong("ts", 0);
                    if (ts > bestTs) { bestTs = ts; best = body; }
                } catch (Throwable ignored) {
                }
            }
            br.close();
            is.close();
            if (best != null) {
                JSONArray arr = best.optJSONArray("c");
                if (arr != null) {
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject j = arr.optJSONObject(i);
                        if (j == null) continue;
                        String h = j.optString("h", "");
                        int p = j.optInt("p", 0);
                        if (h.length() == 0 || p <= 0) continue;
                        out.add(new Cand(h, p, j.optString("t", "?")));
                    }
                }
            }
        } catch (Throwable ignored) {
        } finally {
            if (conn != null) try { conn.disconnect(); } catch (Throwable ignored) {}
        }
        return out;
    }

    /**
     * 逐个候选做 TCP 探活，返回第一个连得上的 host:port；全不通返回 null。
     * 3 秒超时是有讲究的：跨网到不通的地址通常是"包被丢弃"，等太久会让用户以为卡死。
     */
    public static Cand probeFirstReachable(List<Cand> cands, CancelFlag cancel) {
        for (Cand c : cands) {
            if (cancel != null && cancel.isCancelled()) return null;
            if (UpnpClient.probe(stripBrackets(c.host), c.port, 3000)) {
                return c;
            }
        }
        return null;
    }

    /** 把候选拆成 host / port 两段，供 Uploader 用。 */
    public static String stripBrackets(String h) {
        return h.replace("[", "").replace("]", "");
    }

    public interface CancelFlag {
        boolean isCancelled();
    }
}
