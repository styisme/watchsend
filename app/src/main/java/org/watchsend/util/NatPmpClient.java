package org.watchsend.util;

import android.content.Context;
import android.net.DhcpInfo;
import android.net.wifi.WifiManager;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;

/**
 * 极简 NAT-PMP 客户端（1.21.0 跨网直连的备选通路）。
 *
 * UPnP 覆盖率最高，但不少路由器（OpenWrt 默认配置、部分 Mesh 子路由、部分运营商定制网关）
 * 关掉了 UPnP 却开着 NAT-PMP。两套都试，直连成功率能明显抬一截。
 *
 * NAT-PMP 是 12 字节级别的二进制协议，比 SOAP 轻得多：
 *   请求 [0, 2, 0,0, 内网端口, 建议外网端口, 租期]
 *   响应 [0, 130, 结果, epoch, 内网端口, 实际外网端口, 租期]
 * 公网地址还要单独发 [0, 0] 问一次。
 */
public class NatPmpClient {

    private static final int PMP_PORT = 5351;

    public static class Result {
        public boolean ok;
        public String externalIp;
        public int externalPort;
        public String message;
    }

    /** 把本机 port 通过 NAT-PMP 映射出去，租期 lease 秒。 */
    public static Result mapPort(Context ctx, int port, int lease) {
        Result r = new Result();
        DatagramSocket sock = null;
        try {
            InetAddress gw = gateway(ctx);
            if (gw == null) {
                r.message = "no_gateway";
                return r;
            }
            sock = new DatagramSocket();
            sock.setSoTimeout(3000);

            String extIp = requestPublicAddress(sock, gw);
            if (extIp == null) {
                r.message = "no_public_addr";
                return r;
            }
            if (UpnpClient.isCarrierNat(extIp)) {
                // 运营商大内网：映射出来也是假的公网地址
                r.message = "cgnat";
                return r;
            }

            byte[] req = new byte[12];
            req[0] = 0;            // version
            req[1] = 2;            // opcode = map TCP
            req[2] = 0; req[3] = 0; // reserved
            putShort(req, 4, port); // internal port
            putShort(req, 6, port); // suggested external port（建议同名，便于对方填固定端口）
            putInt(req, 8, lease);

            sock.send(new DatagramPacket(req, req.length, gw, PMP_PORT));
            byte[] buf = new byte[16];
            DatagramPacket resp = new DatagramPacket(buf, buf.length);
            sock.receive(resp);

            int resultCode = ((buf[2] & 0xFF) << 8) | (buf[3] & 0xFF);
            if (buf[1] != (byte) 130 || resultCode != 0) {
                r.message = "pmp_error_" + resultCode;
                return r;
            }
            int mappedPort = ((buf[10] & 0xFF) << 8) | (buf[11] & 0xFF);

            r.ok = true;
            r.externalIp = extIp;
            r.externalPort = mappedPort;
            return r;
        } catch (Throwable t) {
            r.message = "exception:" + t.getClass().getSimpleName();
            return r;
        } finally {
            if (sock != null) sock.close();
        }
    }

    /** 请求公网地址： [0,0] → 12 字节响应，末尾 4 字节是 IP。 */
    private static String requestPublicAddress(DatagramSocket sock, InetAddress gw) {
        try {
            byte[] req = new byte[]{0, 0};
            sock.send(new DatagramPacket(req, req.length, gw, PMP_PORT));
            byte[] buf = new byte[12];
            DatagramPacket resp = new DatagramPacket(buf, buf.length);
            sock.receive(resp);
            int resultCode = ((buf[2] & 0xFF) << 8) | (buf[3] & 0xFF);
            if (buf[1] != (byte) 128 || resultCode != 0) return null;
            return (buf[8] & 0xFF) + "." + (buf[9] & 0xFF) + "." + (buf[10] & 0xFF) + "." + (buf[11] & 0xFF);
        } catch (Throwable t) {
            return null;
        }
    }

    /** 取默认网关：优先 DHCP 信息，拿不到再读路由表（部分 ROM 的 DhcpInfo 是 0）。 */
    private static InetAddress gateway(Context ctx) {
        try {
            WifiManager wm = (WifiManager) ctx.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if (wm != null) {
                DhcpInfo d = wm.getDhcpInfo();
                if (d != null && d.gateway != 0) {
                    // DhcpInfo 里是小端存放的 int
                    String ip = (d.gateway & 0xFF) + "." + ((d.gateway >> 8) & 0xFF) + "."
                            + ((d.gateway >> 16) & 0xFF) + "." + ((d.gateway >> 24) & 0xFF);
                    return InetAddress.getByName(ip);
                }
            }
        } catch (Throwable ignored) {
        }
        String fromRoute = routeGateway();
        if (fromRoute != null) {
            try { return InetAddress.getByName(fromRoute); } catch (Throwable ignored) {}
        }
        return null;
    }

    /** /proc/net/route 第二列是目标（00000000 为默认路由），第三列是小端网关地址。 */
    private static String routeGateway() {
        java.io.BufferedReader br = null;
        try {
            br = new java.io.BufferedReader(new java.io.FileReader("/proc/net/route"));
            String line = br.readLine();
            while ((line = br.readLine()) != null) {
                String[] p = line.trim().split("\\s+");
                if (p.length < 3) continue;
                if (!"00000000".equals(p[1])) continue;
                long g = Long.parseLong(p[2], 16);
                return (g & 0xFF) + "." + ((g >> 8) & 0xFF) + "." + ((g >> 16) & 0xFF) + "." + ((g >> 24) & 0xFF);
            }
        } catch (Throwable ignored) {
        } finally {
            if (br != null) try { br.close(); } catch (Throwable ignored) {}
        }
        return null;
    }

    private static void putShort(byte[] b, int off, int v) {
        b[off] = (byte) ((v >> 8) & 0xFF);
        b[off + 1] = (byte) (v & 0xFF);
    }

    private static void putInt(byte[] b, int off, int v) {
        b[off] = (byte) ((v >> 24) & 0xFF);
        b[off + 1] = (byte) ((v >> 16) & 0xFF);
        b[off + 2] = (byte) ((v >> 8) & 0xFF);
        b[off + 3] = (byte) (v & 0xFF);
    }
}
