package org.watchsend.api;

import java.util.Iterator;
import java.util.Map;
import org.json.JSONObject;
import org.watchsend.OldSendService;
import org.watchsend.ReceiveManager;
import org.watchsend.http.HttpRequest;
import org.watchsend.http.HttpResponse;
import org.watchsend.http.Router;
import org.watchsend.transfer.FileSaver;
import org.watchsend.util.DiskGuard;

public class PrepareUploadHandler implements Router.Handler {
    private final SessionStore store;

    public PrepareUploadHandler(SessionStore store) { this.store = store; }

    public HttpResponse handle(HttpRequest req) throws Exception {
        if (!"POST".equalsIgnoreCase(req.method)) return HttpResponse.status(405);
        
        // 1. 验证 PIN
        boolean usePin = OldSendService.getPrefBooleanGlobal("use_pin", false);
        String expectedPin = OldSendService.getPin();
        if (usePin) {
            Map<String, String> q = req.getQueryParams();
            String clientPin = q.get("pin");
            // 1.17.0：部分实现把 PIN 放 header（X-LocalSend-Pin）而不是 query，v1 老客户端也有这种写法。
            // 两种都认，但校验强度不变——仍然必须完全等于本机 PIN。
            if (clientPin == null) clientPin = req.headers.get("x-localsend-pin");
            if (clientPin == null || !clientPin.equals(expectedPin)) {
                HttpResponse res = HttpResponse.status(401);
                res.headers.put("X-LocalSend-Pin", "true");
                OldSendService.log("拦截：对方未提供正确的 PIN");
                return res;
            }
        }

        // 对齐上游 v2.rs prepare-upload 的 PREPARE_UPLOAD_BODY_LIMIT（64MB）：条目随文件数增长，
        // 超限说明不是正常客户端，回 413 而不是继续解析（commit e81861cb / d73532df）
        String body;
        try {
            body = RegisterHandler.readAll(req, BodyLimit.PREPARE_UPLOAD);
        } catch (BodyLimit.TooLarge t) {
            OldSendService.log("prepare-upload 请求体超限（> " + t.limit + " B），返回 413");
            return HttpResponse.status(413);
        }
        JSONObject o = new JSONObject(body);
        JSONObject files = o.optJSONObject("files");
        if (files == null) files = new JSONObject();

        String senderAlias = org.watchsend.util.I18nManager.get("unknown_device");
        // 身份优先级与官方一致：HTTPS 用对端证书指纹；明文用 info.fingerprint；最后退回 IP
        String senderFingerprint = req.peerCertFingerprint;
        if (senderFingerprint == null || senderFingerprint.length() == 0) {
            // 回退到 IP 时同样要规范化：否则同一设备在双栈/纯 IPv4 两条上报路径下会得到两个身份
            senderFingerprint = org.watchsend.util.IpUtil.canonical(req.remoteAddress.getHostAddress());
        }

        JSONObject info = o.optJSONObject("info");
        if (info != null) {
            senderAlias = info.optString("alias", "未知设备");
            if (req.peerCertFingerprint == null || req.peerCertFingerprint.length() == 0) {
                String f = info.optString("fingerprint", "");
                if (!f.isEmpty()) senderFingerprint = f;
            }
        }
        senderFingerprint = org.watchsend.util.CryptoUtils.normalizeFingerprint(senderFingerprint);

        // 1.22.0 会话核对码（对齐 LocalSend 上游 server/v2.rs 的 prepare-upload 响应，
        // 我们多一个未声明字段 verify，官方客户端与任何旧版本都会忽略它，兼容性不受影响）。
        // 值由「本机指纹 + 发送方指纹」算出，发送端用同一算法能算出同样的值：
        // 发送端一旦发现响应里的 verify 与本地算的不一致，就会中止上传（说明响应被改过）。
        String sessionCode = org.watchsend.util.SessionCode.of(
                org.watchsend.protocol.Identity.getFingerprint(), senderFingerprint);
        
        String blacklist = OldSendService.getPrefStringGlobal("blacklist", "");
        if (blacklist.contains(senderFingerprint)) {
            OldSendService.log("黑名单拦截: " + senderAlias);
            return HttpResponse.status(403);
        }

        int fileCount = files.length();
        OldSendService.log("收到请求: " + senderAlias + " 请求发送 " + fileCount + " 个文件");

        // 2. 快速保存三态（off/on/paired），旧 auto_save / auto_accept_whitelist 由 QuickSave 兼容推导
        String previewForAsk = null;
        Iterator<?> pit = files.keys();
        while (pit.hasNext()) {
            JSONObject pf = files.optJSONObject((String) pit.next());
            if (pf == null) continue;
            if ("text".equals(pf.optString("fileType", ""))) {
                String pv = pf.optString("preview", null);
                // 官方 message_preview 规定：超过 16KB 的预览不内联，按普通 .txt 文件对待
                if (pv != null && pv.length() <= 16384) { previewForAsk = pv; break; }
            }
        }

        boolean autoSave = org.watchsend.util.QuickSave.shouldAutoAccept(senderFingerprint);
        boolean accepted = true;
        if (!autoSave) {
            // 1.22.0：把核对码一起交给确认界面，让用户在点头之前就能对一眼
            accepted = ReceiveManager.askUser(senderAlias, fileCount, previewForAsk, sessionCode);
        } else {
            OldSendService.log("快速保存放行: " + senderAlias + " (mode=" + org.watchsend.util.QuickSave.getMode() + ")");
        }

        if (!accepted) {
            OldSendService.log("已拒绝 " + senderAlias + " 的发送请求");
            return HttpResponse.status(403);
        }

        // 空间闸门（1.12.0）：先按对方声明的总量算，不够就不建立会话。
        // 放在建会话之前是有意的——建了会话对方就会开始传，传一半才 ENOSPC 对双方都更难收拾。
        long declared = 0;
        Iterator<?> sit = files.keys();
        while (sit.hasNext()) {
            JSONObject sf = files.optJSONObject((String) sit.next());
            if (sf == null) continue;
            long s = sf.optLong("size", -1);
            if (s > 0) declared += s;
        }
        java.io.File probe = FileSaver.createTarget("space_probe.tmp",
                OldSendService.getPrefBooleanGlobal("save_album", true)).getParentFile();
        if (!DiskGuard.canAccept(probe, declared)) {
            OldSendService.log("拒绝接收：空间不足，剩余 " + DiskGuard.describe(probe)
                    + "，需要 " + declared + " 字节");
            org.watchsend.util.ReceiveNotifier.notifyLowSpace(OldSendService.getContext(),
                    DiskGuard.describe(probe));
            return HttpResponse.status(507);
        }

        UploadSession session = store.create(req.remoteAddress.getHostAddress(), senderAlias);
        JSONObject respFiles = new JSONObject();
        // 1.13.0 发送端断点续传：把"目标位置已存在多少字节"告诉发送方（WatchSend↔WatchSend 才认这个字段，
        // 官方客户端会忽略未知字段）。已有部分比声明大小还大时不复用，按 0 算（接收端会另起 "(1)" 文件）。
        JSONObject existingObj = new JSONObject();
        Iterator<?> it = files.keys();
        while (it.hasNext()) {
            String fileId = (String) it.next();
            JSONObject f = files.getJSONObject(fileId);
            String fileName = f.optString("fileName", fileId);
            String filterStr = OldSendService.getPrefStringGlobal("filter_ext", "exe,bat,cmd,vbs,sh");
            if (filterStr.length() > 0) {
                String lower = fileName.toLowerCase();
                String[] exts = filterStr.split(",");
                for (String ext : exts) {
                    if (lower.endsWith("." + ext.trim())) {
                        OldSendService.log("拦截自定义后缀文件: " + fileName);
                        return HttpResponse.status(403);
                    }
                }
            }
            long size = f.optLong("size", -1);
            String token = Long.toHexString(System.nanoTime() ^ (long) (Math.random() * 1e18));
            // 官方 2.x 的可选字段：sha256 用于接收端校验，metadata.modified 用于还原时间
            String sha = f.optString("sha256", null);
            String modified = null;
            JSONObject meta = f.optJSONObject("metadata");
            if (meta != null) modified = meta.optString("modified", null);
            String preview = f.optString("preview", null);
            session.addFile(fileId, fileName, size, token, sha, modified, preview);
            respFiles.put(fileId, token);

            long have = 0;
            try {
                java.io.File dst = FileSaver.createResumeTarget(fileName,
                        OldSendService.getPrefBooleanGlobal("save_album", true), size);
                if (dst != null && dst.isFile()) have = dst.length();
            } catch (Throwable ignored) {
            }
            existingObj.put(fileId, (size > 0 && have > 0 && have < size) ? have : 0);
        }

        JSONObject resp = new JSONObject();
        resp.put("sessionId", session.sessionId);
        resp.put("files", respFiles);
        resp.put("existing", existingObj);
        // 1.22.0：核对码只在两端都拿得到指纹时才有值；null 就不写，避免出现空字符串被误判
        if (sessionCode != null && sessionCode.length() > 0) resp.put("verify", sessionCode);
        return HttpResponse.json(resp.toString());
    }
}
