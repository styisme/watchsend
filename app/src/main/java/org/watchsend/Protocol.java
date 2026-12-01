package org.watchsend;

public class Protocol {
    public static final String VERSION = "1.18.2";
    public static final String PROTOCOL_VERSION = "2.2";
    public static final int DEFAULT_PORT = 53317;
    public static final String MULTICAST_GROUP = "224.0.0.167";
    public static final String V2_PREFIX = "/api/localsend/v2";

    /**
     * 1.17.0：v1 前缀。对齐 LocalSend 上游
     * packages/localsend_isolates/lib/api_route_builder.dart commit 44f48f1 的 v1 定义。
     * 上游规则：客户端 version == "1.0" 时打 v1，其余打 v2；这里放宽到所有 1.x，
     * 因为 1.9 之类的过渡版本同样只会认 v1 路径。
     */
    public static final String V1_PREFIX = "/api/localsend/v1";

    /** 上游 v1 用 legacy 名：prepareUpload → send-request，upload → send，其余同名。 */
    public static String v1Name(String endpoint) {
        if ("prepare-upload".equals(endpoint)) return "send-request";
        if ("upload".equals(endpoint)) return "send";
        return endpoint;
    }

    /** 目标设备是否只认 v1（本地地址栏设备列表里 version 由 info 的 version 字段填充）。 */
    public static boolean isLegacyV1(String deviceVersion) {
        return deviceVersion != null && deviceVersion.startsWith("1.");
    }

    /**
     * 按目标设备版本拼出完整路径。
     * v2 设备 → /api/localsend/v2/<endpoint>；v1 设备 → /api/localsend/v1/<legacy 名>。
     * 客户端所有对外请求（prepare-upload/upload/cancel/info）都走这里，避免再散落硬编码前缀。
     */
    public static String routeFor(String deviceVersion, String endpoint) {
        if (isLegacyV1(deviceVersion)) return V1_PREFIX + "/" + v1Name(endpoint);
        return V2_PREFIX + "/" + endpoint;
    }

    /**
     * 1.16.0：v3 前缀占位。
     * 上游 localsend/localsend 的 v3.rs 目前只有 nonce_exchange 与 register，且源码里标着
     * 「TODO: not wired up yet」——真正的 v3 路由尚未启用，协议语义（nonce 挑战 + 证书校验）
     * 与 v2 不同。这里只提前暴露 v3 的 info/register（无副作用的发现接口），
     * 其余 v3 路径仍返回 404，不假装支持，避免对端按 v3 流程发起而落到 v2 逻辑上跳过校验。
     */
    public static final String V3_PREFIX = "/api/localsend/v3";
}
