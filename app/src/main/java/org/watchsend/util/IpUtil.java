package org.watchsend.util;

/**
 * 对端地址规范化工具。
 *
 * 背景（对齐 LocalSend 上游 server/src/util/ip.rs commit 89aacaac「group IPv4-mapped peers by their IPv4 address」）：
 * 本项目服务端在支持双栈时会直接绑 "::"（见 http/HttpServer.java），内核把 IPv4 连接以
 * IPv4-mapped IPv6 形式（::ffff:a.b.c.d）交上来。这个地址本质上是 IPv4 对端，但如果按原样当作
 * 身份/分组键，会出现两类问题：
 *   1. 同一台设备经不同路径（HTTP register 走双栈监听 vs 组播/网段扫描走纯 IPv4）上报的地址
 *      一个是 ::ffff:192.168.1.5、一个是 192.168.1.5，DeviceStore 去重失效，列表里出现重复设备；
 *   2. 上游/官方的分组语义里 mapped 形式前四段恒为零，若按 IPv6 分组会把互不相干的设备
 *      （包括回环 ::1）并成一组。
 * 因此凡是以“对端 IP”作身份键的地方，都应先过一遍 canonical()，把它还原成纯 IPv4 字面量。
 *
 * 设计取舍：纯字符串处理，不引入一次性 InetAddress 解析（getByName 可能触发 DNS 解析，在
 * 手表弱网/离线环境下会阻塞）；只处理 RFC 4291 的 mapped 前缀，不改变其它 IPv6 的书写形式。
 */
public final class IpUtil {

    private IpUtil() {}

    /**
     * 把 IPv4-mapped IPv6（::ffff:a.b.c.d）还原为 a.b.c.d；其它输入原样返回。
     * 容错：null/空串返回原值；带方括号的写法会先去掉方括号；前缀大小写不敏感；
     * 若映射段不是合法的点分四段 IPv4（例如 ::ffff:1:2 这种压缩十六进制写法），保持原样，
     * 交由调用方按 IPv6 处理，绝不抛异常。
     */
    public static String canonical(String ip) {
        if (ip == null) return null;
        String s = ip.trim();
        if (s.length() == 0) return ip;

        // 去掉 [::ffff:1.2.3.4] 这类方括号写法
        if (s.charAt(0) == '[' && s.charAt(s.length() - 1) == ']') {
            s = s.substring(1, s.length() - 1);
        }

        if (!s.regionMatches(true, 0, "::ffff:", 0, 7)) return ip;

        String tail = s.substring(7);
        String v4 = dottedQuad(tail);
        return v4 != null ? v4 : ip;
    }

    /** 严格校验 a.b.c.d：四段、每段 0-255、无前导零歧义则放行；不合法返回 null。 */
    private static String dottedQuad(String tail) {
        int partCount = 0;
        int start = 0;
        for (int i = 0; i <= tail.length(); i++) {
            if (i == tail.length() || tail.charAt(i) == '.') {
                if (i == start) return null;
                if (i - start > 3) return null;
                int v = 0;
                for (int k = start; k < i; k++) {
                    char c = tail.charAt(k);
                    if (c < '0' || c > '9') return null;
                    v = v * 10 + (c - '0');
                }
                if (v > 255) return null;
                partCount++;
                start = i + 1;
            }
        }
        return partCount == 4 ? tail : null;
    }

    /** 判断是否为 IPv6 字面量（含映射形式），供 URL 拼接时决定是否加方括号。 */
    public static boolean isIpv6(String ip) {
        return ip != null && ip.indexOf(':') >= 0;
    }
}
