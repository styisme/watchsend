package org.watchsend.util;

import java.security.MessageDigest;

/**
 * 会话核对码（1.22.0）。
 *
 * 为什么要这个：现有的身份校验全是「机器验、人看不见」——
 * https 模式靠证书指纹固定 + TOFU，明文模式靠 info.fingerprint。
 * 一旦同网段有人冒充（把自己的服务挂到对方刚下线的 IP 上），
 * 除了"指纹变了"这种事后提示，用户没有任何可当场核对的东西。
 *
 * 做法：一次握手涉及两个指纹，两端手里各有一份（自己一份、对端一份）。
 * 把两个指纹按字典序排序后拼接，做 SHA-256，取前 4 字节折成 4 位十进制。
 * 字典序的意义：接收端是 (本机, 对端)，发送端是 (对端, 本机)，
 * 排序后两端拼接结果完全相同，于是算出的码必然相同。
 * 发送端把自己算的码和接收端响应里的 verify 比对，不一致就中止——
 * 这一条能拦住"响应在链路上被改写"；两个界面显示同一个码，则能拦住肉眼可辨的中间人。
 *
 * 任一指纹缺失（例如旧客户端明文模式没给 fingerprint）时返回 null，
 * 界面就不显示核对码——宁可显示"无"，也不给一个看起来像已校验的假码。
 */
public final class SessionCode {

    private SessionCode() {}

    public static String of(String selfFingerprint, String peerFingerprint) {
        if (selfFingerprint == null || peerFingerprint == null) return null;
        String a = selfFingerprint.trim().toLowerCase(java.util.Locale.US);
        String b = peerFingerprint.trim().toLowerCase(java.util.Locale.US);
        if (a.length() == 0 || b.length() == 0) return null;
        try {
            String joined;
            if (a.compareTo(b) <= 0) joined = a + "|" + b;
            else joined = b + "|" + a;

            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest(joined.getBytes("UTF-8"));

            // 取前 4 字节折成无符号 32 位，再压到 0-9999。
            // 不用 hashCode：字符串 hashCode 在不同 JVM 上虽一致，但这里的输入是十六进制指纹，
            // 直接用摘要前 4 字节分布更均匀，也不依赖任何运行时实现细节。
            long v = ((long) (d[0] & 0xFF) << 24)
                    | ((long) (d[1] & 0xFF) << 16)
                    | ((long) (d[2] & 0xFF) << 8)
                    | (long) (d[3] & 0xFF);
            v = v % 10000L;

            String s = Long.toString(v);
            while (s.length() < 4) s = "0" + s;
            return s;
        } catch (Throwable t) {
            return null;
        }
    }
}
