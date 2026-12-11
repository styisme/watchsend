package org.watchsend.api;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

import org.json.JSONObject;
import org.watchsend.OldSendService;
import org.watchsend.discovery.DeviceStore;
import org.watchsend.http.HttpRequest;
import org.watchsend.http.HttpResponse;
import org.watchsend.http.Router;
import org.watchsend.model.Device;

public class RegisterHandler implements Router.Handler {
    private final String alias;

    public RegisterHandler(String alias) { this.alias = alias; }

    public HttpResponse handle(HttpRequest req) throws Exception {
        if ("POST".equalsIgnoreCase(req.method)) {
            try {
                // register 只带别名/版本/型号等短字段，按上游 SMALL_JSON_BODY_LIMIT（64KB）卡上限
                String body = readAll(req, BodyLimit.SMALL);
                if (body.length() > 0) {
                    JSONObject o = new JSONObject(body);
                    String peerIp = req.remoteAddress.getHostAddress();
                    Device d = Device.fromJson(o, peerIp);
                    DeviceStore.get().addDevice(d);
                    OldSendService.log("register: " + d.alias + " @ " + peerIp);
                }
            } catch (BodyLimit.TooLarge t) {
                // 对齐上游 v2.rs register：请求体超限返回 413，而不是继续解析
                OldSendService.log("register 请求体超限（> " + t.limit + " B），返回 413");
                return HttpResponse.status(413);
            } catch (Exception e) {
                OldSendService.log("register parse: " + e);
            }
        }
        return HttpResponse.json(InfoHandler.buildSelfJson(alias));
    }

    /**
     * 旧签名保留（内部还有调用点）：按 DEFAULT 上限读，实际上限校验下沉到 BodyLimit。
     * 对齐 LocalSend 上游 collect_to_json.rs commit d73532df：任何 JSON 请求体都不再无界读取。
     */
    public static String readAll(HttpRequest req) throws Exception {
        return readAll(req, BodyLimit.DEFAULT);
    }

    /** 带显式上限的读法；超限抛 BodyLimit.TooLarge，由调用方决定回 413 还是忽略。 */
    public static String readAll(HttpRequest req, int limit) throws Exception {
        // chunked 已在 HttpRequest.parse 里解码，长度校验与累计都在 BodyLimit 里做
        return BodyLimit.read(req, limit);
    }

    static String readUntilEof(InputStream in) throws Exception {
        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[16384];
        while (true) {
            int n = in.read(buf, 0, buf.length);
            if (n < 0) break;
            bo.write(buf, 0, n);
        }
        return new String(bo.toByteArray(), "UTF-8");
    }
}
