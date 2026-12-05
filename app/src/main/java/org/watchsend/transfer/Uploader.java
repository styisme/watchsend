package org.watchsend.transfer;

import java.io.File;
import android.content.Intent;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.json.JSONObject;
import org.watchsend.OldSendService;
import org.watchsend.Protocol;
import org.watchsend.api.InfoHandler;
import org.watchsend.http.HttpClient;
import org.watchsend.model.Device;
import org.watchsend.protocol.Identity;
import org.watchsend.util.CryptoUtils;
import org.watchsend.util.TrustStore;

public class Uploader {
    public interface ProgressCallback {
        void onProgress(String stage, long sent, long total);
        void onDone(boolean ok, String msg);
    }

    /** 当前正在进行的会话（用于"本地取消时通知对端"，官方 cancelSession 语义）。 */
    private static volatile Device activeTarget;
    private static volatile String activeSessionId;
    /** 1.15.0：本次发送算出的第一个 sha256，完成页拿它显示短校验码。 */
    private static volatile String lastSha256;
    /** 1.22.0：本次握手算出的会话核对码（两端应显示同一个值）。 */
    private static volatile String lastSessionCode;
    private static volatile boolean cancelRequested;
    /**
     * 暂停标记（1.13.0）。暂停时写线程原地等待，已发字节不回退、连接不断开；
     * 超过 4 分钟自动恢复，避免撞上 300s 读超时把整个文件判失败。
     */
    private static volatile boolean pauseRequested;

    /**
     * 用户点取消：立刻置位停止标记，并向对端 POST /v2/cancel。
     * 已发完的文件不可回滚，但对端能立即释放会话，不必等 10 分钟 TTL。
     */
    public static boolean isCancelRequested() { return cancelRequested; }

    public static boolean isPaused() { return pauseRequested; }

    /** 最近一次发送的 sha256（没有或超限未算时为 null）。 */
    public static String getLastSha256() { return lastSha256; }

    /** 1.22.0：最近一次握手算出的会话核对码；为 null 表示两端指纹不全，无法比对。 */
    public static String getLastSessionCode() { return lastSessionCode; }

    /** 暂停当前发送：写线程在下一个 64KB 块前停住，不关闭连接。 */
    public static void pauseCurrent() { pauseRequested = true; }

    /** 继续发送：与暂停成对，取消时也会清掉暂停位。 */
    public static void resumeCurrent() { pauseRequested = false; }

    public static void cancelCurrent() {
        lastSha256 = null;
        cancelRequested = true;
        pauseRequested = false;
        final Device t = activeTarget;
        final String sid = activeSessionId;
        if (t == null || sid == null) return;
        new Thread(new Runnable() {
            public void run() {
                try {
                    JSONObject body = new JSONObject();
                    body.put("sessionId", sid);
                    HttpClient.postJson(t.url(Protocol.routeFor(t.version, "cancel")), body, t.https ? t.certFingerprint : null, 5000, null);
                    OldSendService.log("已通知对端取消会话: " + sid);
                } catch (Exception e) {
                    OldSendService.log("通知取消失败: " + e.getMessage());
                }
            }
        }).start();
    }

    /** 摘要只在不超过这个体积时才预算，避免手表为几十 MB 的文件读两遍。 */
    private static final long SHA_MAX_BYTES = 32L * 1024 * 1024;
    /** 文本消息内联上限，与官方 message_preview 保持一致。 */
    private static final long TEXT_PREVIEW_MAX = 16L * 1024;

    /**
     * 本次传输里重试耗尽仍失败的文件（1.12.0 待重发队列的数据源）。
     * 界面只拿到一句“部分文件上传失败”，不记清单就没法重发。
     */
    private static final java.util.List<String> lastFailedPaths =
            java.util.Collections.synchronizedList(new java.util.ArrayList<String>());

    public static java.util.List<String> getLastFailedPaths() {
        return new java.util.ArrayList<String>(lastFailedPaths);
    }

    /** 1.16.0：本次传输最后一次失败的归类结果（i18n 键），写进待重发队列。 */
    private static volatile String lastFailReason = "reason_unknown";

    public static String getLastFailReason() {
        return lastFailReason;
    }

    /**
     * 把异常归类成四类最常见原因。HTTP 状态码没有结构化暴露出来，
     * 只能从消息文本里认（HttpClient 抛的异常会把状态码拼在 message 里）。
     */
    static String classify(Throwable e) {
        if (e == null) return "reason_unknown";
        String msg = e.getMessage() == null ? "" : e.getMessage().toLowerCase(java.util.Locale.US);
        if (e instanceof java.net.SocketTimeoutException || msg.contains("timeout") || msg.contains("timed out")) {
            return "reason_timeout";
        }
        if (msg.contains("507")) return "reason_nospace";
        if (msg.contains("401") || msg.contains("pin")) return "reason_pin";
        if (msg.contains("403") || msg.contains("reject")) return "reason_rejected";
        return "reason_unknown";
    }

    public static void uploadFiles(final Device target, final List<File> files, final ProgressCallback cb) {
        uploadFiles(target, files, null, cb);
    }

    /**
     * 串行发送（一对多广播用）：在当前线程里跑完这一台，返回是否全部成功。
     * 成功收尾不回调 onDone，交给外层循环统一结束 UI；失败消息仍转发，便于提示哪台被拒。
     */
    public static boolean uploadFilesSync(final Device target, List<File> files, String pin, final ProgressCallback cb) {
        final boolean[] ok = new boolean[]{false};
        ProgressCallback wrapper = new ProgressCallback() {
            public void onProgress(String stage, long sent, long total) {
                if (cb != null) cb.onProgress(stage, sent, total);
            }
            public void onDone(boolean success, String msg) {
                ok[0] = success;
                if (cb != null && !success) cb.onDone(false, (target.alias == null ? "" : target.alias) + ": " + msg);
            }
        };
        try {
            doUpload(target, files, pin, wrapper);
        } catch (Exception e) {
            OldSendService.log("broadcast upload fail: " + target.alias + " " + e);
            return false;
        }
        return ok[0];
    }

    public static void uploadFiles(final Device target, final List<File> files, final String pin, final ProgressCallback cb) {
        new Thread(new Runnable() {
            public void run() {
                try { doUpload(target, files, pin, cb); } catch (Exception e) { if (cb != null) cb.onDone(false, e.toString()); }
            }
        }).start();
    }

    static void doUpload(Device target, List<File> files, String pin, final ProgressCallback cb) throws Exception {
        if (files.isEmpty()) return;

        cancelRequested = false;
        pauseRequested = false;
        lastFailedPaths.clear();
        activeTarget = target;
        activeSessionId = null;
        JSONObject info = buildInfo(target);
        JSONObject filesJson = new JSONObject();
        long totalSize = 0;
        String[] fileIds = new String[files.size()];
        boolean textMessage = isTextMessage(files);
        String preview = textMessage ? readTextPreview(files.get(0)) : null;

        for (int i = 0; i < files.size(); i++) {
            File f = files.get(i);
            String id = UUID.randomUUID().toString().replace("-", "");
            fileIds[i] = id;
            totalSize += f.length();
            JSONObject fileDto = new JSONObject();
            fileDto.put("id", id); fileDto.put("fileName", f.getName());
            fileDto.put("size", f.length());
            fileDto.put("fileType", textMessage ? "text" : guessMime(f.getName()));
            // 大文件不预算摘要：双方按官方语义把它当可选字段
            if (f.length() <= SHA_MAX_BYTES) {
                String sha = CryptoUtils.sha256File(f);
                if (sha != null) {
                    fileDto.put("sha256", sha);
                    if (lastSha256 == null) lastSha256 = sha;
                }
            }
            JSONObject meta = new JSONObject();
            meta.put("modified", CryptoUtils.iso8601(f.lastModified()));
            fileDto.put("metadata", meta);
            if (preview != null) fileDto.put("preview", preview);
            filesJson.put(id, fileDto);
        }

        JSONObject prepareBody = new JSONObject();
        prepareBody.put("info", info); prepareBody.put("files", filesJson);

        cb.onProgress("准备上传", 0, totalSize);
        String prepareUrl = target.url(Protocol.routeFor(target.version, "prepare-upload"));
        if (pin != null && pin.length() > 0) prepareUrl += "?pin=" + pin;

        // HTTPS：优先用已记住的指纹做固定校验；首次（null）只读一次握手取指纹再落库（TOFU）
        String knownFp = target.certFingerprint;
        if (knownFp == null || knownFp.length() == 0) knownFp = TrustStore.get(target.ip, target.port);
        String[] fpOut = new String[1];
        JSONObject resp;
        try {
            resp = HttpClient.postJson(prepareUrl, prepareBody, knownFp, 15000, fpOut);
        } catch (Exception e) {
            // 指纹不匹配时 TLS 握手阶段就会失败，这里明确告知而不是笼统报错
            if (target.https && knownFp != null && knownFp.length() > 0) {
                cb.onDone(false, "对方证书指纹已变化，已拒绝连接（可能被冒充）");
                return;
            }
            cb.onDone(false, "连接失败: " + e.getMessage());
            return;
        }
        if (target.https && fpOut[0] != null) {
            if (knownFp == null || knownFp.length() == 0) TrustStore.put(target.ip, target.port, fpOut[0]);
            target.certFingerprint = fpOut[0];
        }
        if (resp == null) { cb.onDone(false, "对方拒绝接收"); return; }

        // 1.22.0 核对码校验：对端用「它的指纹 + 我们的指纹」算，我们用「我们的 + 它的」算，
        // SessionCode 内部按字典序排序，所以两端结果必然相同。
        // 响应里的 verify 与本地算的不一致，说明这份响应在链路上被改写（或者对方并不是它自称的身份）——
        // 此时直接中止，不进入上传阶段，避免把文件交给冒名者。
        String expectCode = org.watchsend.util.SessionCode.of(
                org.watchsend.protocol.Identity.getFingerprint(), target.identity());
        String remoteCode = resp.optString("verify", "");
        if (expectCode != null && remoteCode.length() > 0 && !expectCode.equals(remoteCode)) {
            OldSendService.log("核对码不一致，中止上传: 本地 " + expectCode + " / 对端 " + remoteCode);
            cb.onDone(false, "CODE_MISMATCH");
            return;
        }
        lastSessionCode = expectCode != null ? expectCode : remoteCode;
        if (lastSessionCode != null) OldSendService.log("会话核对码: " + lastSessionCode);
        String sessionId = resp.optString("sessionId", null);
        activeSessionId = sessionId;
        JSONObject respFiles = resp.optJSONObject("files");
        if (sessionId == null || respFiles == null) { cb.onDone(false, "响应无效"); return; }
        // 1.13.0：对端已存的部分（仅 WatchSend 会返回，官方端没有这个字段 → 全部按 0）
        final JSONObject respExisting = resp.optJSONObject("existing");

        final AtomicLong totalSent = new AtomicLong(0);
        final AtomicLong lastProgress = new AtomicLong(0);
        ExecutorService pool = Executors.newFixedThreadPool(3);
        final long finalTotalSize = totalSize;
        final boolean[] hasError = new boolean[]{false};
        final String fpForUpload = target.https ? (target.certFingerprint != null ? target.certFingerprint : knownFp) : null;

        for (int i = 0; i < files.size(); i++) {
            final File f = files.get(i);
            final String fileId = fileIds[i];
            final String token = respFiles.optString(fileId, null);
            if (token == null) continue;
            final String uploadUrl = target.url(Protocol.routeFor(target.version, "upload"))
                    + "?sessionId=" + enc(sessionId) + "&fileId=" + enc(fileId) + "&token=" + enc(token);

            // 对端已经有完整同名文件：直接跳过，别为了一份早就收到的文件再占一轮带宽
            long have = respExisting != null ? respExisting.optLong(fileId, 0) : 0;
            if (have > 0 && have >= f.length()) {
                OldSendService.log("对端已有完整文件，跳过: " + f.getName());
                totalSent.addAndGet(f.length());
                continue;
            }
            final long firstOffset = have > 0 ? have : 0;

            pool.execute(new Runnable() {
                public void run() {
                    if (cancelRequested) return;  // 取消后不再发后续文件
                    boolean ok = false;
                    long offset = firstOffset;
                    // 手表 WiFi 抖动很常见：失败后同一文件再试两次（1s、2s 退避）。
                    // 1.13.0 起重试前先问对端收到多少，从断点接着发；对端是官方实现时探测失败，
                    // 自动退回"整文件重发"，行为与旧版一致。
                    for (int attempt = 1; attempt <= 3 && !ok && !cancelRequested; attempt++) {
                        try {
                            final long base = offset;
                            ok = HttpClient.uploadFile(uploadUrl, f, offset, fpForUpload, new HttpClient.ProgressListener() {
                                public void onProgress(long sent, long fileSize) {
                                    long done = totalSent.get();
                                    long shown = done + sent;
                                    if (cb != null && shown > lastProgress.get()) {
                                        lastProgress.set(shown);
                                        cb.onProgress("发送中", shown, finalTotalSize);
                                        // 1.14.0 通知栏进度（开关 notif_progress）
                                        android.content.Context nctx = OldSendService.getContext();
                                        int pct = finalTotalSize > 0 ? (int) (shown * 100L / finalTotalSize) : -1;
                                        org.watchsend.util.TransferNotify.progress(nctx,
                                                org.watchsend.util.I18nManager.get("sending_title"),
                                                f.getName(), pct, true);
                                    }
                                }
                            });
                        } catch (Exception e) {
                            ok = false;
                            // 1.16.0：留下失败归类，待重发队列里能显示"为什么失败"，
                            // 而不是只有一句"部分文件上传失败"
                            lastFailReason = classify(e);
                            OldSendService.log("upload fail (try " + attempt + "): " + f.getName() + " " + e);
                        }
                        if (!ok) {
                            if (attempt < 3) {
                                OldSendService.log("重试 " + f.getName() + " 第 " + attempt + " 次失败，稍后重发");
                                try { Thread.sleep(1000L * attempt); } catch (InterruptedException ignored) {}
                                long resumed = HttpClient.probeReceived(uploadUrl, fpForUpload);
                                if (resumed >= 0 && resumed < f.length()) {
                                    offset = resumed;
                                    OldSendService.log("断点续传 " + f.getName() + "：从 " + offset + " 字节继续");
                                }
                            } else {
                                hasError[0] = true;
                                lastFailedPaths.add(f.getAbsolutePath());
                            }
                        }
                    }
                    if (ok) totalSent.addAndGet(f.length());
                }
            });
        }

        pool.shutdown();
        pool.awaitTermination(1, TimeUnit.HOURS);

        org.watchsend.util.TransferNotify.clear();
        android.content.Context statCtx = OldSendService.getContext();
        if (!hasError[0]) {
            org.watchsend.util.TransferStats.addSent(statCtx, totalSent.get());
            // 1.16.0：按设备记账，方便回看「到底谁发得最多」
            org.watchsend.util.TransferStats.addSentDev(statCtx, target.alias, totalSent.get());
            org.watchsend.util.AutoCleaner.runIfDue(statCtx);
        }
        if (hasError[0]) {
            cb.onDone(false, "部分文件上传失败");
        } else {
            cb.onDone(true, "发送成功");
        }
        if (OldSendService.getContext() != null) {
            OldSendService.getContext().sendBroadcast(
                new Intent("org.watchsend.TRANSFER_DONE").putExtra("ok", true));
        }
    }

    private static boolean isTextMessage(List<File> files) {
        if (files.size() != 1) return false;
        File f = files.get(0);
        if (f.length() > TEXT_PREVIEW_MAX) return false;
        String n = f.getName().toLowerCase();
        return n.endsWith(".txt") || n.endsWith(".md") || n.endsWith(".log");
    }

    private static String readTextPreview(File f) {
        try {
            java.io.FileInputStream in = new java.io.FileInputStream(f);
            try {
                byte[] buf = new byte[(int) f.length()];
                int off = 0;
                while (off < buf.length) {
                    int n = in.read(buf, off, buf.length - off);
                    if (n <= 0) break;
                    off += n;
                }
                return new String(buf, 0, off, "UTF-8");
            } finally { in.close(); }
        } catch (Exception e) {
            return null;
        }
    }

    static boolean uploadFile(String url, File file, final long baseSent, final long finalTotalSize, final ProgressCallback cb) throws Exception {
        long size = file.length();
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(15000); c.setReadTimeout(300000);
        c.setRequestMethod("POST"); c.setDoOutput(true);
        c.setRequestProperty("Content-Type", "application/octet-stream");
        c.setFixedLengthStreamingMode((int) size);
        try {
            OutputStream os = c.getOutputStream();
            FileInputStream fis = new FileInputStream(file);
            byte[] buf = new byte[65536];
            int n;
            long fileSent = 0;
            // 省电：低性能模式 / 低电量时按 bps 上限给字节流做节流（未限速时该对象是空操作）
            org.watchsend.util.TransferThrottle throttle =
                    org.watchsend.util.TransferThrottle.create(org.watchsend.OldSendService.getContext());
            while ((n = fis.read(buf)) > 0) {
                // 暂停：原地等，最多等 4 分钟（服务端读超时 300s），超时自动续传后续块，
                // 避免用户睡了一觉回来发现文件被判失败。
                long pausedAt = 0;
                while (pauseRequested && !cancelRequested) {
                    if (pausedAt == 0) pausedAt = System.currentTimeMillis();
                    if (System.currentTimeMillis() - pausedAt > 240000L) { pauseRequested = false; break; }
                    try { Thread.sleep(200); } catch (InterruptedException ignored) {}
                }
                if (cancelRequested) break;
                os.write(buf, 0, n); fileSent += n;
                throttle.onBytes(n);
                if (cb != null) cb.onProgress("发送中", baseSent + fileSent, finalTotalSize);
            }
            os.flush(); fis.close(); os.close();
        } catch (Exception e) { c.disconnect(); throw e; }
        try { return c.getResponseCode() >= 200 && c.getResponseCode() < 300; }
        finally { c.disconnect(); }
    }

    /**
     * 发送方的自述信息：protocol / port / download 必须与真实监听状态一致，
     * 否则对方会按明文或"不可下载"处理（官方 2.x 默认 https，写死 http 会直接不可互通）。
     */
    static JSONObject buildInfo(Device target) throws Exception {
        JSONObject o = new JSONObject();
        o.put("alias", OldSendService.getAlias(null));
        o.put("version", Protocol.VERSION);
        o.put("deviceModel", "Android " + android.os.Build.VERSION.RELEASE);
        o.put("deviceType", "mobile");
        o.put("fingerprint", Identity.getFingerprint());
        o.put("port", InfoHandler.selfPort());
        o.put("protocol", InfoHandler.selfProtocol());
        o.put("download", DownloadShare.isEnabled());
        return o;
    }

    /**
     * 协议里的 fileType（发送侧上送、prepare-download 也用它）。
     *
     * 对齐 LocalSend 上游 FileOpener.kt commit 033d975 的扩展名表：原来这里只认 5 种扩展名，
     * 其余一律 application/octet-stream，对方（桌面端 LocalSend）拿到 octet-stream 只能显示通用图标；
     * 换成与打开逻辑同一张表后，收发两侧对同一文件名的类型判断终于一致。
     * 表里没有的仍是 octet-stream——协议字段宁可保守，也不能编一个对方不认的类型。
     */
    public static String guessMime(String name) {
        String mime = org.watchsend.util.MimeTypes.byExtension(name);
        return mime != null ? mime : org.watchsend.util.MimeTypes.OCTET;
    }

    static String enc(String s) { try { return java.net.URLEncoder.encode(s, "UTF-8"); } catch (Exception e) { return s; } }
}
