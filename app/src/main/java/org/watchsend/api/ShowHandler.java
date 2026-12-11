package org.watchsend.api;

import org.json.JSONObject;
import org.watchsend.OldSendService;
import org.watchsend.http.HttpRequest;
import org.watchsend.http.HttpResponse;
import org.watchsend.http.Router;

/**
 * POST /api/localsend/v1/show（v1 专属端点）
 *
 * 对齐 LocalSend 上游 packages/localsend_isolates/lib/api_route_builder.dart commit 44f48f1：
 * 路由表里声明了 show，但服务端（packages/core/src/http/server/v2.rs）未实现，
 * 官方客户端对 404 的处理是「忽略，继续发送」。
 *
 * v1 时代的语义是：发送方先把自身 info 推过来，接收方据此弹出「有设备要发文件」的提示。
 * WatchSend 是手表，弹全屏确认会打断用户，且真正的接收确认已经在 prepare-upload
 * （PIN 校验 + 接收策略）那一步完成，所以这里只做「接受并回自身 info」：
 * 既不阻塞对端发送，也不额外放宽任何鉴权，比直接 404 让老客户端多等一次超时更友好。
 */
public class ShowHandler implements Router.Handler {

    private final String alias;

    public ShowHandler(String alias) { this.alias = alias; }

    public HttpResponse handle(HttpRequest req) throws Exception {
        if (!"POST".equalsIgnoreCase(req.method)) return HttpResponse.status(405);
        // 请求体只用来记日志：字段缺失/类型不符都不该让这个「打招呼」端点失败
        try {
            // 对齐上游 internal.rs 的 SHOW_BODY_LIMIT（16MB）：v1 show 可能带启动参数列表
            String body = RegisterHandler.readAll(req, BodyLimit.SHOW);
            if (body.length() > 0) {
                JSONObject o = new JSONObject(body);
                String peer = o.optString("alias", "");
                if (peer.length() > 0) OldSendService.log("v1 show: " + peer + " 请求发起传输");
            }
        } catch (BodyLimit.TooLarge t) {
            // 超限不再当「打招呼」放过去：上游对超限 body 也是 413
            OldSendService.log("v1 show 请求体超限（> " + t.limit + " B），返回 413");
            return HttpResponse.status(413);
        } catch (Throwable ignored) {
        }
        // 回自身 info，老客户端拿到后按 v1 流程继续 prepare-upload
        return HttpResponse.json(InfoHandler.buildSelfJson(alias));
    }
}
