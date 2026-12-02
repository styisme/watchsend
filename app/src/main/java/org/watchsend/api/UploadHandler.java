package org.watchsend.api;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Map;

import org.json.JSONObject;
import org.watchsend.OldSendService;
import org.watchsend.http.HttpRequest;
import org.watchsend.http.HttpResponse;
import org.watchsend.http.Router;
import org.watchsend.model.HistoryStore;
import org.watchsend.transfer.FileSaver;
import org.watchsend.util.CryptoUtils;

public class UploadHandler implements Router.Handler {
    private final SessionStore store;

    public UploadHandler(SessionStore store) { this.store = store; }

    public HttpResponse handle(HttpRequest req) throws Exception {
        // 1.13.0 断点续传：发送方在重试前先问一句"你收到多少了"。
        // 只支持 GET，字段与 POST 相同（sessionId/fileId/token），对官方客户端无影响。
        if ("GET".equalsIgnoreCase(req.method)) return probeReceived(req);
        if (!"POST".equalsIgnoreCase(req.method)) return HttpResponse.status(405);
        // 计入"传输进行中"，空闲停服时不会把传到一半的请求掐断
        OldSendService.beginTransfer();
        try {
            return handleLocked(req);
        } finally {
            OldSendService.endTransfer();
        }
    }

    /** 返回该文件已落盘的可续传字节数（不含"已传完"的情况：传完返回 0，让对方决定跳过或重传）。 */
    private HttpResponse probeReceived(HttpRequest req) throws Exception {
        Map<String, String> q = req.getQueryParams();
        String sessionId = q.get("sessionId");
        String fileId = q.get("fileId");
        String token = q.get("token");
        if (sessionId == null || fileId == null || token == null) return HttpResponse.status(400);
        UploadSession session = store.get(sessionId);
        if (session == null) return HttpResponse.status(400);
        UploadSession.FileEntry entry = session.getFile(fileId);
        if (entry == null || !entry.token.equals(token)) return HttpResponse.status(403);
        long have = 0;
        try {
            File dst = FileSaver.createResumeTarget(entry.fileName,
                    OldSendService.getPrefBooleanGlobal("save_album", true), entry.size);
            if (dst != null && dst.isFile()) have = dst.length();
        } catch (Throwable ignored) {
        }
        if (entry.size > 0 && have >= entry.size) have = 0;
        JSONObject o = new JSONObject();
        o.put("received", have);
        o.put("size", entry.size);
        return HttpResponse.json(o.toString());
    }

    private HttpResponse handleLocked(HttpRequest req) throws Exception {
        Map<String, String> q = req.getQueryParams();
        String sessionId = q.get("sessionId");
        String fileId = q.get("fileId");
        String token = q.get("token");

        if (sessionId == null || fileId == null || token == null) return HttpResponse.status(400);
        UploadSession session = store.get(sessionId);
        if (session == null) return HttpResponse.status(400);
        UploadSession.FileEntry entry = session.getFile(fileId);
        if (entry == null || !entry.token.equals(token)) return HttpResponse.status(403);

        // 1.14.0 仅 Wi-Fi 接收（开关 wifi_only_recv，默认关）：蜂窝下超阈值直接拒收
        if (org.watchsend.util.NetGuard.shouldReject(OldSendService.getContext(), entry.size)) {
            OldSendService.log("拒收: 非 Wi-Fi 且超过阈值 " + entry.fileName + " (" + entry.size + " 字节)");
            return HttpResponse.status(403);
        }

        boolean saveAlbum = OldSendService.getPrefBooleanGlobal("save_album", true);
        // 用支持续传的目标：上次没传完的同名文件会被复用而不是另存 "(1)"
        File target = FileSaver.createResumeTarget(entry.fileName, saveAlbum, entry.size);
        OldSendService.log("上传: " + entry.fileName + " -> " + target.getAbsolutePath());

        long written = 0;
        long existingSize = 0;
        if (target.exists()) existingSize = target.length();

        // 写入前的最后一道空间闸门（prepare 阶段已经拦过总量，这里防的是：
        // 期间别的东西又写满了盘、或对端声明的 size 不实）。缺口按“还差多少字节”算，
        // 续传时已落盘的部分不重复计。
        long need = entry.size > 0 ? Math.max(0, entry.size - existingSize) : req.contentLength;
        if (!org.watchsend.util.DiskGuard.canAccept(target.getParentFile(), need)) {
            OldSendService.log("接收中止：空间不足，剩余 "
                    + org.watchsend.util.DiskGuard.describe(target.getParentFile())
                    + "，还差 " + need + " 字节");
            org.watchsend.util.ReceiveNotifier.notifyLowSpace(OldSendService.getContext(),
                    org.watchsend.util.DiskGuard.describe(target.getParentFile()));
            return HttpResponse.status(507);
        }

        MessageDigest digest = null;
        try { digest = MessageDigest.getInstance("SHA-256"); } catch (Exception ignored) {}

        // 1.13.0：发送方可以用 &offset=N 声明"前 N 字节已在你这儿，我从 N 开始发"，
        // 这样断点重连时不必把整个文件重发一遍（官方客户端不带这个参数，走下面的 skip 兼容路径）。
        long clientOffset = -1;
        try {
            String offStr = q.get("offset");
            if (offStr != null) clientOffset = Long.parseLong(offStr);
        } catch (Throwable ignored) {
        }
        if (clientOffset > 0) {
            if (entry.size > 0 && clientOffset > entry.size) return HttpResponse.status(400);
            // 与本地实际长度对不上：说明期间被改动过，让发送方重新探测，别把两份数据拼成坏文件
            if (clientOffset != existingSize) {
                OldSendService.log("续传偏移不匹配: 客户端 " + clientOffset + " / 本地 " + existingSize);
                return HttpResponse.status(409);
            }
        }

        // 如果存在并且大小小于总大小，则断点续传（追加模式）
        FileOutputStream fos = new FileOutputStream(target, existingSize > 0);
        try {
            if (clientOffset > 0) {
                if (digest != null) feedDigest(digest, target, clientOffset);
                written = clientOffset;
                long remaining = req.contentLength > 0 ? req.contentLength
                        : (entry.size > 0 ? entry.size - clientOffset : Long.MAX_VALUE);
                InputStream in = req.body;
                byte[] buf = new byte[65536];
                org.watchsend.util.TransferThrottle throttle =
                        org.watchsend.util.TransferThrottle.create(OldSendService.getContext());
                if (remaining <= 0) remaining = Long.MAX_VALUE;
                while (remaining > 0) {
                    int max = (int) Math.min(buf.length, remaining);
                    int n = in.read(buf, 0, max);
                    if (n <= 0) break;
                    fos.write(buf, 0, n);
                    throttle.onBytes(n);
                    if (digest != null) digest.update(buf, 0, n);
                    written += n;
                    android.content.Intent intent = new android.content.Intent("org.watchsend.UPDATE_PROGRESS");
                    intent.putExtra("current", written);
                    intent.putExtra("total", entry.size > 0 ? entry.size : clientOffset + remaining);
                    intent.putExtra("fileName", entry.fileName);
                    OldSendService.getContext().sendBroadcast(intent);
                    remaining -= n;
                }
                OldSendService.log("断点续传: 从 " + clientOffset + " 字节继续，本次写入 "
                        + (written - clientOffset) + " 字节");
            } else {
            long remaining = req.contentLength > 0 ? req.contentLength : entry.size;
            if (existingSize > 0 && remaining > 0) {
                OldSendService.log("断点续传追加: 已存在 " + existingSize + " 字节");
                // 追加模式下摘要要从已落盘的前缀算起，否则校验必然失败
                if (digest != null) feedDigest(digest, target, existingSize);
                written = existingSize;
                long toSkip = existingSize;
                while (toSkip > 0) {
                    long s = req.body.skip(toSkip);
                    if (s <= 0) break;
                    toSkip -= s;
                }
                remaining -= existingSize;
            }
            InputStream in = req.body;
            byte[] buf = new byte[65536];
            // 省电：接收同样按上限节流（低性能 2MB/s、低电量 512KB/s；未限速时为空操作）
            org.watchsend.util.TransferThrottle throttle =
                    org.watchsend.util.TransferThrottle.create(OldSendService.getContext());
            if (remaining <= 0) remaining = Long.MAX_VALUE;
            while (remaining > 0) {
                int max = (int) Math.min(buf.length, remaining);
                int n = in.read(buf, 0, max);
                if (n <= 0) break;
                fos.write(buf, 0, n);
                throttle.onBytes(n);
                if (digest != null) digest.update(buf, 0, n);
                written += n;
                android.content.Intent intent = new android.content.Intent("org.watchsend.UPDATE_PROGRESS");
                intent.putExtra("current", written);
                intent.putExtra("total", entry.size > 0 ? entry.size : req.contentLength);
                intent.putExtra("fileName", entry.fileName);
                OldSendService.getContext().sendBroadcast(intent);
                // 1.14.0 通知栏进度（接收侧不给取消按钮，节奏由发送方控制）
                long totalForNotify = entry.size > 0 ? entry.size : req.contentLength;
                int pctForNotify = totalForNotify > 0 ? (int) (written * 100L / totalForNotify) : -1;
                org.watchsend.util.TransferNotify.progress(OldSendService.getContext(),
                        org.watchsend.util.I18nManager.get("receiving_title"),
                        entry.fileName, pctForNotify, false);
                remaining -= n;
            }
            }
        } finally {
            try { fos.close(); } catch (Exception ignored) {}
        }

        // 长度没到：保留已落盘部分等对方续传，但这次绝不能算成功（旧实现只打日志就继续往下走，
        // 会带着半截文件写历史、发 TRANSFER_DONE 成功广播，界面上看起来"收完了"）
        if (entry.size > 0 && written != entry.size) {
            OldSendService.log("接收不完整: " + entry.fileName + " (" + written + "/" + entry.size + ")，保留残文件待续传");
            return HttpResponse.status(400);
        }

        // 完整性校验：发送方提供了 sha256 时逐字节比对（官方 crypto/hash.rs 同等语义）
        if (entry.sha256 != null && digest != null) {
            String actual = CryptoUtils.hex(digest.digest());
            if (!actual.equalsIgnoreCase(CryptoUtils.normalizeFingerprint(entry.sha256))) {
                OldSendService.log("校验失败: " + entry.fileName + " 期望 " + entry.sha256 + " 实际 " + actual);
                target.delete();
                return HttpResponse.status(400);
            }
        }
        // 还原修改时间（metadata.modified 是 RFC3339）
        if (entry.modified != null) {
            long ms = CryptoUtils.parseIso8601(entry.modified);
            if (ms > 0) target.setLastModified(ms);
        }

        OldSendService.log("接收完成: " + entry.fileName + " (" + written + " 字节)");
        org.watchsend.util.TransferNotify.clear();
        org.watchsend.util.TransferStats.addRecv(OldSendService.getContext(), written);
        // 1.16.0：同步记一份「按设备」的接收账。会话里可能没带 alias（旧客户端/未知设备），兜底成未知设备
        org.watchsend.util.TransferStats.addRecvDev(OldSendService.getContext(), session.peerAlias, written);
        org.watchsend.util.AutoCleaner.runIfDue(OldSendService.getContext());
        // Android 10+ 落在应用私有目录时，通知媒体库索引，相册/文件管理器才看得见
        FileSaver.publish(target);
        // 完成通知带“打开/分享”，手表上不必再翻相册找文件（1.12.0）
        // 1.22.0：安装包单独走一套文案。手表屏幕小，一条"已收到"很容易让人顺手点开安装，
        // 这里把"这是安装包、先确认来源"直接写进通知正文，比事后解释有用。
        String lowerName = entry.fileName == null ? "" : entry.fileName.toLowerCase();
        boolean isPackage = lowerName.endsWith(".apk") || lowerName.endsWith(".apks")
                || lowerName.endsWith(".xapk");
        org.watchsend.util.ReceiveNotifier.notifyDone(OldSendService.getContext(),
                entry.fileName, target.getAbsolutePath(), isPackage);
        OldSendService.getContext().sendBroadcast(new android.content.Intent("org.watchsend.TRANSFER_DONE").putExtra("ok", true).putExtra("savedFile", target.getAbsolutePath()));

        // 记录到历史：时分跟随系统 12/24 小时制（对齐 LocalSend 1.19.0 的时间格式项）
        String timeStr = org.watchsend.util.DateFmt.shortDateTime(System.currentTimeMillis());
        boolean saveHistory = OldSendService.getPrefBooleanGlobal("save_history", true);
        if (saveHistory) {
            HistoryStore.get().add(OldSendService.getContext(), new HistoryStore.Record(entry.fileName, target.getAbsolutePath(), written, timeStr, true, System.currentTimeMillis()));
        }

        // 文本消息：优先用发送方内联的 preview，避免再从磁盘读一遍；否则按 .txt 读文件。
        // 超过 16KB 的 preview 说明对方是旧版本/异常实现，按官方语义当普通文件处理，不内联展示。
        String text = entry.preview;
        if (text != null && text.length() > 16384) {
            OldSendService.log("预览超过 16KB，按普通文件接收: " + entry.fileName);
            text = null;
        } else if (text == null && entry.fileName.toLowerCase().endsWith(".txt") && written < 10 * 1024) {
            FileInputStream fis = null;
            try {
                fis = new FileInputStream(target);
                byte[] bytes = new byte[(int) written];
                int off = 0;
                while (off < bytes.length) {
                    int n = fis.read(bytes, off, bytes.length - off);
                    if (n < 0) break;
                    off += n;
                }
                text = new String(bytes, 0, off, "UTF-8");
            } catch (Exception e) {
                OldSendService.log("读取文本失败: " + e);
            } finally {
                if (fis != null) try { fis.close(); } catch (Exception ignored) {}
            }
        }
        if (text != null && text.length() > 0 && text.length() < 10 * 1024) {
            try {
                android.content.ClipboardManager cm = (android.content.ClipboardManager)
                        OldSendService.getContext().getSystemService(android.content.Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(android.content.ClipData.newPlainText("OldSend", text));
                OldSendService.log("文本已自动复制到剪贴板");
            } catch (Exception e) {
                OldSendService.log("自动复制失败: " + e);
            }
        }

        session.markDone(fileId);
        if (session.allDone()) store.remove(sessionId);

        JSONObject resp = new JSONObject();
        resp.put("sessionId", sessionId);
        return HttpResponse.json(resp.toString());
    }

    /** 把已存在的文件前缀喂给摘要对象，仅在断点续传追加时需要。 */
    private static void feedDigest(MessageDigest digest, File f, long limit) {
        FileInputStream fis = null;
        try {
            fis = new FileInputStream(f);
            byte[] buf = new byte[65536];
            long left = limit;
            while (left > 0) {
                int n = fis.read(buf, 0, (int) Math.min(buf.length, left));
                if (n <= 0) break;
                digest.update(buf, 0, n);
                left -= n;
            }
        } catch (Exception e) {
            OldSendService.log("摘要续算失败: " + e);
        } finally {
            if (fis != null) try { fis.close(); } catch (Exception ignored) {}
        }
    }
}
