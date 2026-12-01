package org.watchsend.util;

import android.content.Context;
import android.net.wifi.WifiManager;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URL;

/**
 * 极简 UPnP IGD 客户端（1.21.0 跨网直连）。
 *
 * 为什么自己写：跨网直连要解决的唯一硬问题就是"我在 NAT 后面，外面连不进来"。
 * UPnP 是家宽路由器上覆盖率最高的自动开洞方式，不需要第三方服务器，也不需要用户进路由器后台。
 * 整个流程只有两步：SSDP 组播找到网关，然后 SOAP 请求它把 53317/TCP 映射到本机。
 *
 * 注意 Android 上必须持有 MulticastLock，否则 WiFi 芯片会过滤掉 239.255.255.250 的组播回包，
 * SSDP 就一个响应都收不到（这是这个问题在手机上最经典的坑）。
 */
public class UpnpClient {

    private static final String SSDP_ADDR = "239.255.255.250";
    private static final int SSDP_PORT = 1900;

    public static class Result {
        public boolean ok;
        /** 映射成功后从网关读回的公网 IPv4，供对方直接连 */
        public String externalIp;
        public int externalPort;
        public String message;
    }

    /** 找到一个 IGD 服务端点：控制 URL 的绝对地址 + 服务类型（WANIPConnection / WANPPPConnection）。 */
    private static class Service {
        String controlUrl;
        String type;
    }

    /**
     * 把本机 port 映射到公网，租期 lease 秒（到期自动回收，避免在路由器里留下永久垃圾规则）。
     * 失败时 message 给出可读原因，调用方据此提示用户。
     */
    public static Result mapPort(Context ctx, int port, int lease) {
        Result r = new Result();
        WifiManager.MulticastLock lock = null;
        try {
            WifiManager wm = (WifiManager) ctx.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if (wm != null) {
                lock = wm.createMulticastLock("watchsend-upnp");
                lock.setReferenceCounted(false);
                // 不 acquire 就收不到 SSDP 回包，这一步不是可选项
                lock.acquire();
            }

            Service svc = discover();
            if (svc == null) {
                r.message = "no_upnp_router";
                return r;
            }

            String localIp = org.watchsend.OldSendService.getLocalIp();
            if (localIp == null || localIp.length() == 0) {
                r.message = "no_local_ip";
                return r;
            }

            String addErr = addPortMapping(svc, localIp, port, lease);
            if (addErr != null) {
                r.message = addErr;
                return r;
            }

            String extIp = getExternalIp(svc);
            if (extIp == null || extIp.length() == 0) {
                r.message = "no_external_ip";
                return r;
            }
            // CGNAT 场景：拿到的"公网地址"是运营商大内网（100.64.0.0/10），外面永远连不进来，
            // 这种要明确告诉用户走中转，别让他对着一个假地址干等。
            if (isCarrierNat(extIp)) {
                r.message = "cgnat";
                return r;
            }

            r.ok = true;
            r.externalIp = extIp;
            r.externalPort = port;
            return r;
        } catch (Throwable t) {
            r.message = "exception:" + t.getClass().getSimpleName();
            return r;
        } finally {
            if (lock != null && lock.isHeld()) {
                try { lock.release(); } catch (Throwable ignored) {}
            }
        }
    }

    /** 退出直连时删掉映射，尽力而为：失败也不影响传输已经完成的事实。 */
    public static void unmapPort(Context ctx, int port) {
        WifiManager.MulticastLock lock = null;
        try {
            WifiManager wm = (WifiManager) ctx.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if (wm != null) {
                lock = wm.createMulticastLock("watchsend-upnp");
                lock.setReferenceCounted(false);
                lock.acquire();
            }
            Service svc = discover();
            if (svc == null) return;
            soap(svc, "DeletePortMapping",
                    "<NewRemoteHost></NewRemoteHost>"
                    + "<NewExternalPort>" + port + "</NewExternalPort>"
                    + "<NewProtocol>TCP</NewProtocol>", 2000);
        } catch (Throwable ignored) {
        } finally {
            if (lock != null && lock.isHeld()) {
                try { lock.release(); } catch (Throwable ignored) {}
            }
        }
    }

    /** CGNAT（运营商级 NAT）：100.64.0.0/10 不是真正的公网地址。 */
    public static boolean isCarrierNat(String ip) {
        try {
            String[] p = ip.split("\\.");
            int a = Integer.parseInt(p[0]);
            int b = Integer.parseInt(p[1]);
            return a == 100 && b >= 64 && b <= 127;
        } catch (Throwable t) {
            return false;
        }
    }

    // ================== SSDP 发现 ==================

    /** 组播 M-SEARCH，收 3 秒响应；返回第一个能提供 WANIP/WANPPP 控制入口的网关。 */
    private static Service discover() {
        DatagramSocket sock = null;
        try {
            sock = new DatagramSocket();
            sock.setSoTimeout(800);
            String msg = "M-SEARCH * HTTP/1.1\r\n"
                    + "HOST: " + SSDP_ADDR + ":" + SSDP_PORT + "\r\n"
                    + "MAN: \"ssdp:discover\"\r\n"
                    + "MX: 2\r\n"
                    // 同时问 IGD 与 IGD v2，部分新路由只回应第二个
                    + "ST: urn:schemas-upnp-org:device:InternetGatewayDevice:1\r\n\r\n";
            byte[] data = msg.getBytes("UTF-8");
            InetAddress group = InetAddress.getByName(SSDP_ADDR);
            // 发两遍：UDP 丢一个包很常见
            for (int i = 0; i < 2; i++) {
                sock.send(new DatagramPacket(data, data.length, group, SSDP_PORT));
            }

            long deadline = System.currentTimeMillis() + 3000;
            byte[] buf = new byte[2048];
            while (System.currentTimeMillis() < deadline) {
                try {
                    DatagramPacket resp = new DatagramPacket(buf, buf.length);
                    sock.receive(resp);
                    String text = new String(resp.getData(), 0, resp.getLength(), "UTF-8");
                    String location = header(text, "location");
                    if (location == null) continue;
                    Service s = parseDescription(location);
                    if (s != null) return s;
                } catch (java.net.SocketTimeoutException te) {
                    // 继续等到 deadline
                }
            }
        } catch (Throwable ignored) {
        } finally {
            if (sock != null) sock.close();
        }
        return null;
    }

    /** 从 SSDP 响应头里取某个字段（大小写不敏感）。 */
    private static String header(String text, String name) {
        String[] lines = text.split("\r\n");
        for (String line : lines) {
            int c = line.indexOf(':');
            if (c <= 0) continue;
            if (line.substring(0, c).trim().equalsIgnoreCase(name)) {
                return line.substring(c + 1).trim();
            }
        }
        return null;
    }

    /** 拉取设备描述 XML，按 serviceType 定位 WAN 连接服务的 controlURL。 */
    private static Service parseDescription(String location) {
        try {
            String xml = get(location, 4000);
            if (xml == null) return null;
            String base = tag(xml, "URLBase");
            String baseUrl = (base != null && base.length() > 0) ? base : rootOf(location);

            String[] types = {
                    "urn:schemas-upnp-org:service:WANIPConnection:1",
                    "urn:schemas-upnp-org:service:WANPPPConnection:1",
                    // v2 设备常见这个 serviceType，动作名与 v1 兼容
                    "urn:schemas-upnp-org:service:WANIPConnection:2"
            };
            for (String t : types) {
                String cu = controlUrlFor(xml, t);
                if (cu == null) continue;
                Service s = new Service();
                s.type = t;
                s.controlUrl = cu.startsWith("http") ? cu : (baseUrl + (cu.startsWith("/") ? "" : "/") + cu);
                return s;
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    /** 在 XML 里找指定 serviceType 所在 <service> 块内的 controlURL。 */
    private static String controlUrlFor(String xml, String serviceType) {
        int at = xml.indexOf(serviceType);
        if (at < 0) return null;
        int end = xml.indexOf("</service>", at);
        if (end < 0) end = Math.min(xml.length(), at + 800);
        String block = xml.substring(at, end);
        return tag(block, "controlURL");
    }

    /** 取第一个同名标签的文本内容（去 CDATA 与空白）。 */
    private static String tag(String xml, String name) {
        try {
            int s = xml.indexOf("<" + name + ">");
            if (s < 0) {
                // 带属性的写法：<controlURL attr="...">
                int s2 = xml.indexOf("<" + name + " ");
                if (s2 < 0) return null;
                int e2 = xml.indexOf(">", s2);
                int close2 = xml.indexOf("</" + name + ">", e2);
                if (close2 < 0) return null;
                return clean(xml.substring(e2 + 1, close2));
            }
            int e = xml.indexOf("</" + name + ">", s);
            if (e < 0) return null;
            return clean(xml.substring(s + name.length() + 2, e));
        } catch (Throwable t) {
            return null;
        }
    }

    private static String clean(String v) {
        String s = v.trim();
        if (s.startsWith("<![CDATA[")) s = s.substring(9);
        if (s.endsWith("]]>")) s = s.substring(0, s.length() - 3);
        return s.trim();
    }

    /** 从 http://host:port/path 取 http://host:port，用于把相对 controlURL 拼成绝对地址。 */
    private static String rootOf(String url) {
        int s = url.indexOf("://");
        if (s < 0) return url;
        int slash = url.indexOf('/', s + 3);
        return slash < 0 ? url : url.substring(0, slash);
    }

    // ================== SOAP ==================

    /** 下发端口映射，成功返回 null，失败返回原因串。 */
    private static String addPortMapping(Service svc, String localIp, int port, int lease) {
        String args = "<NewRemoteHost></NewRemoteHost>"
                + "<NewExternalPort>" + port + "</NewExternalPort>"
                + "<NewProtocol>TCP</NewProtocol>"
                + "<NewInternalPort>" + port + "</NewInternalPort>"
                + "<NewInternalClient>" + localIp + "</NewInternalClient>"
                + "<NewEnabled>1</NewEnabled>"
                + "<NewPortMappingDescription>WatchSend</NewPortMappingDescription>"
                + "<NewLeaseDuration>" + lease + "</NewLeaseDuration>";
        String resp = soap(svc, "AddPortMapping", args, 5000);
        if (resp == null) return "no_response";
        // 有些路由器映射成功却回 500 + 错误码，这里按 UPnP 错误码区分：718 = ConflictInMappingEntry
        int code = upnpError(resp);
        if (code == 0) return null;
        if (code == 718) return "conflict";
        return "router_error_" + code;
    }

    /** 读网关自己的公网 IP。 */
    private static String getExternalIp(Service svc) {
        String resp = soap(svc, "GetExternalIPAddress", "", 4000);
        if (resp == null) return null;
        return tag(resp, "NewExternalIPAddress");
    }

    /** 发一次 SOAP 请求，返回响应体；任何失败都返回 null 而不是抛异常。 */
    private static String soap(Service svc, String action, String args, int timeout) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(svc.controlUrl);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(timeout);
            conn.setReadTimeout(timeout);
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "text/xml; charset=\"utf-8\"");
            conn.setRequestProperty("SOAPAction", "\"" + svc.type + "#" + action + "\"");

            String body = "<?xml version=\"1.0\"?>"
                    + "<s:Envelope xmlns:s=\"http://schemas.xmlsoap.org/soap/envelope/\" "
                    + "s:encodingStyle=\"http://schemas.xmlsoap.org/soap/encoding/\">"
                    + "<s:Body><u:" + action + " xmlns:u=\"" + svc.type + "\">"
                    + args
                    + "</u:" + action + "></s:Body></s:Envelope>";
            OutputStream os = conn.getOutputStream();
            os.write(body.getBytes("UTF-8"));
            os.flush();
            os.close();

            int code = conn.getResponseCode();
            InputStream is = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
            if (is == null) return null;
            StringBuilder sb = new StringBuilder();
            BufferedReader br = new BufferedReader(new InputStreamReader(is, "UTF-8"));
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            br.close();
            is.close();
            // 500 也可能带着 UPnPError，交回上层解析
            return sb.toString();
        } catch (Throwable t) {
            return null;
        } finally {
            if (conn != null) try { conn.disconnect(); } catch (Throwable ignored) {}
        }
    }

    /** 从 SOAP Fault 里取 UPnPError 码，没有则 0。 */
    private static int upnpError(String resp) {
        try {
            String v = tag(resp, "errorCode");
            if (v == null) return 0;
            return Integer.parseInt(v.trim());
        } catch (Throwable t) {
            return 0;
        }
    }

    /** 轻量 HTTP GET（只用于拉设备描述 XML）。 */
    private static String get(String url, int timeout) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(timeout);
            conn.setReadTimeout(timeout);
            conn.setRequestMethod("GET");
            InputStream is = conn.getInputStream();
            StringBuilder sb = new StringBuilder();
            BufferedReader br = new BufferedReader(new InputStreamReader(is, "UTF-8"));
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            br.close();
            is.close();
            return sb.toString();
        } catch (Throwable t) {
            return null;
        } finally {
            if (conn != null) try { conn.disconnect(); } catch (Throwable ignored) {}
        }
    }

    /** TCP 探活：直连候选地址能不能连上，3 秒内见分晓。 */
    public static boolean probe(String host, int port, int timeoutMs) {
        Socket s = null;
        try {
            s = new Socket();
            s.connect(new InetSocketAddress(host, port), timeoutMs);
            return true;
        } catch (Throwable t) {
            return false;
        } finally {
            if (s != null) try { s.close(); } catch (Throwable ignored) {}
        }
    }
}
