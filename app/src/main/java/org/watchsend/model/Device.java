package org.watchsend.model;

import org.json.JSONObject;

import org.watchsend.util.IpUtil;

public class Device implements java.io.Serializable {
    public String alias;
    public String version;
    public String deviceModel;
    public String deviceType;
    public String fingerprint;
    public String ip;
    public int port;
    public boolean https;
    public boolean download;
    /**
     * 对端 TLS 证书的 SHA-256 指纹（TOFU 记录）。
     * 只有 https 设备才需要；协议里 info 的 fingerprint 在 HTTPS 模式下按官方规范被忽略，
     * 设备身份以证书为准（server_cert_verifier.rs）。
     */
    public String certFingerprint;

    public static Device fromJson(JSONObject o, String ip) {
        Device d = new Device();
        // 双栈监听下 IPv4 对端会以 ::ffff:a.b.c.d 上报，统一还原成纯 IPv4，保证去重与身份匹配一致
        d.ip = IpUtil.canonical(ip);
        d.alias = o.optString("alias", "unknown");
        d.version = o.optString("version", "");
        d.deviceModel = o.optString("deviceModel", "");
        d.deviceType = o.optString("deviceType", "mobile");
        d.fingerprint = o.optString("fingerprint", "");
        d.port = o.optInt("port", 53317);
        String proto = o.optString("protocol", "http");
        d.https = "https".equalsIgnoreCase(proto);
        d.download = o.optBoolean("download", false);
        return d;
    }

    /**
     * 设备身份：官方在 https 模式下以对端证书指纹为准（info.fingerprint 被忽略），
     * 明文模式下才用协议里的指纹，最后退回 IP。收藏/黑白名单/快速保存都按它匹配。
     */
    public String identity() {
        if (https && certFingerprint != null && certFingerprint.length() > 0) return certFingerprint;
        if (fingerprint != null && fingerprint.length() > 0) return fingerprint;
        return ip == null ? "" : ip;
    }

    public String url(String path) {
        String formatIp = ip;
        if (formatIp == null) formatIp = "";
        
        // 去除可能已经带有的方括号
        if (formatIp.startsWith("[")) formatIp = formatIp.substring(1);
        if (formatIp.endsWith("]")) formatIp = formatIp.substring(0, formatIp.length() - 1);

        // 如果包含冒号，说明是 IPv6，必须用方括号包裹
        if (formatIp.contains(":")) {
            formatIp = "[" + formatIp + "]";
        }
        return (https ? "https" : "http") + "://" + formatIp + ":" + port + path;
    }

    @Override
    public String toString() {
        return alias + " @ " + ip + ":" + port;
    }
}
