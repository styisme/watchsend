package org.watchsend;

public class Protocol {
    public static final String VERSION = "1.18.2";
    public static final String PROTOCOL_VERSION = "2.2";
    public static final int DEFAULT_PORT = 53317;
    public static final String MULTICAST_GROUP = "224.0.0.167";
    public static final String V2_PREFIX = "/api/localsend/v2";

    /**
     * 1.16.0：v3 前缀占位。
     * 上游 localsend/localsend 的 v3.rs 目前只有 nonce_exchange 与 register，且源码里标着
     * 「TODO: not wired up yet」——真正的 v3 路由尚未启用，协议语义（nonce 挑战 + 证书校验）
     * 与 v2 不同。这里只提前暴露 v3 的 info/register（无副作用的发现接口），
     * 其余 v3 路径仍返回 404，不假装支持，避免对端按 v3 流程发起而落到 v2 逻辑上跳过校验。
     */
    public static final String V3_PREFIX = "/api/localsend/v3";
}
