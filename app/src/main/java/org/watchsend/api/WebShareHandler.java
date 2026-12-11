package org.watchsend.api;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;
import org.watchsend.OldSendService;
import org.watchsend.http.HttpRequest;
import org.watchsend.http.HttpResponse;
import org.watchsend.http.Router;
import org.watchsend.transfer.FileSaver;
import android.os.Environment;
import android.content.ClipboardManager;

public class WebShareHandler implements Router.Handler {

    public HttpResponse handle(HttpRequest req) throws Exception {
        if (!OldSendService.getPrefBooleanGlobal("web_enable", true)) return HttpResponse.status(404);

        // 网页接口与协议接口共用同一套 PIN 策略：开启后所有 /web/* 都必须带 pin，
        // 页面本身（/ 与 /index.html）放行，否则用户没法在网页里输入 PIN。
        if (req.path != null && req.path.startsWith("/web/") && !checkPin(req)) {
            HttpResponse res = HttpResponse.status(401);
            res.headers.put("X-LocalSend-Pin", "true");
            try { res.body = "{\"error\":\"pin_required\"}".getBytes("UTF-8"); } catch (Exception ignored) {}
            OldSendService.log("网页端 PIN 拦截: " + req.path);
            return res;
        }

        if (req.path.equals("/") || req.path.equals("/index.html")) {
            HttpResponse resp = new HttpResponse();
            resp.contentType = "text/html; charset=utf-8";
            try {
                java.io.InputStream is = OldSendService.getContext().getAssets().open("index.html");
                java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = is.read(buf)) > 0) bos.write(buf, 0, n);
                is.close();
                resp.body = bos.toByteArray();
            } catch (Exception e) {
                resp.body = "<h1>Error loading Web UI</h1>".getBytes("UTF-8");
            }
            return resp;
        }

        if (req.path.equals("/web/info") && req.method.equalsIgnoreCase("GET")) {
            JSONObject info = new JSONObject();
            info.put("alias", OldSendService.getAlias(null));
            return HttpResponse.json(info.toString());
        }

        // 网页端语言表（1.13.0）：直接复用手机端的 52 语种目录，避免 HTML 里再抄一份会过期的列表。
        // 没翻译的语种由前端回退英文（t() 里 i18n.en 兜底），下拉不会出现空白项。
        if (req.path.equals("/web/i18n/langs") && req.method.equalsIgnoreCase("GET")) {
            org.json.JSONArray arr = new org.json.JSONArray();
            for (int i = 1; i < org.watchsend.util.I18nManager.langCount(); i++) {
                JSONObject o = new JSONObject();
                o.put("code", org.watchsend.util.I18nManager.codeAt(i));
                o.put("label", org.watchsend.util.I18nManager.labelAt(i));
                arr.put(o);
            }
            return HttpResponse.json(arr.toString());
        }
        
        // 剪贴板双向同步 GET
        if (req.path.equals("/web/clipboard") && req.method.equalsIgnoreCase("GET")) {
            try {
                ClipboardManager cm = (ClipboardManager) OldSendService.getContext().getSystemService(android.content.Context.CLIPBOARD_SERVICE);
                if (cm.hasPrimaryClip() && cm.getPrimaryClip().getItemCount() > 0) {
                    CharSequence text = cm.getPrimaryClip().getItemAt(0).coerceToText(OldSendService.getContext());
                    HttpResponse resp = new HttpResponse();
                    resp.contentType = "text/plain; charset=utf-8";
                    resp.body = (text != null ? text.toString() : "").getBytes("UTF-8");
                    return resp;
                }
            } catch (Exception e) {}
            return HttpResponse.json("null");
        }

        // 剪贴板双向同步 POST
        if (req.path.equals("/web/text") && req.method.equalsIgnoreCase("POST")) {
            // 本机网页端只发一小段文本；同样套上限，避免被篡改的页面把大包塞进剪贴板接口
            String body;
            try {
                body = RegisterHandler.readAll(req, BodyLimit.WEB_JSON);
            } catch (BodyLimit.TooLarge t) {
                OldSendService.log("/web/text 请求体超限（> " + t.limit + " B），返回 413");
                return HttpResponse.status(413);
            }
            try {
                JSONObject obj = new JSONObject(body);
                String text = obj.optString("text", "");
                if (!text.isEmpty()) {
                    ClipboardManager cm = (ClipboardManager) OldSendService.getContext().getSystemService(android.content.Context.CLIPBOARD_SERVICE);
                    cm.setPrimaryClip(android.content.ClipData.newPlainText("OldSend", text));
                    // 1.15.0：网页端发来的文本同样进历史，省得手机上复制一遍
                    try { org.watchsend.util.TextHistory.add(OldSendService.getContext(), text); } catch (Throwable ignored) {}
                }
            } catch (Exception e) {}
            return HttpResponse.json("{\"status\":\"ok\"}");
        }
        
        // 1.15.0 文本历史（只读）：网页端把这 20 条列出来，点一下就能重发
        if (req.path.equals("/web/text/history") && req.method.equalsIgnoreCase("GET")) {
            org.json.JSONArray arr = org.watchsend.util.TextHistory.list(OldSendService.getContext());
            org.json.JSONObject o = new org.json.JSONObject();
            try { o.put("items", arr); } catch (Exception e) {}
            return HttpResponse.json(o.toString());
        }

        // 1.15.0 日志：在线看一遍（纯文本，浏览器直接显示），导出走下载
        if (req.path.equals("/web/log") && req.method.equalsIgnoreCase("GET")) {
            HttpResponse resp = new HttpResponse();
            resp.contentType = "text/plain; charset=utf-8";
            String dump = org.watchsend.util.LogRing.dump(OldSendService.getContext());
            if (dump == null) dump = "";
            byte[] bytes;
            try { bytes = dump.getBytes("UTF-8"); } catch (Exception e) { bytes = new byte[0]; }
            resp.body = bytes;
            resp.contentLength = bytes.length;
            return resp;
        }
        if (req.path.equals("/web/log/export") && req.method.equalsIgnoreCase("GET")) {
            File lf = org.watchsend.util.LogRing.file(OldSendService.getContext());
            if (lf == null || !lf.exists() || !lf.isFile() || lf.length() == 0) {
                // 1.22.7：日志文件还没落盘（刚开机就崩、或落盘开关被关掉）时改成直接吐内存里
                // 最近 2000 行，保证「导出日志」这个按钮任何情况下都不是 404。
                String dump = org.watchsend.util.LogRing.dump(OldSendService.getContext());
                if (dump == null || dump.length() == 0) return HttpResponse.status(404);
                byte[] bytes;
                try { bytes = dump.getBytes("UTF-8"); } catch (Exception e) { bytes = new byte[0]; }
                HttpResponse resp = new HttpResponse();
                resp.contentType = "text/plain; charset=utf-8";
                resp.headers.put("Content-Disposition",
                        "attachment; filename=\"watchsend-log-" + new java.text.SimpleDateFormat(
                                "yyyyMMdd-HHmm", java.util.Locale.US).format(new java.util.Date()) + ".txt\"");
                resp.body = bytes;
                resp.contentLength = bytes.length;
                return resp;
            }
            HttpResponse resp = new HttpResponse();
            resp.contentType = "text/plain; charset=utf-8";
            resp.headers.put("Content-Disposition",
                    "attachment; filename=\"watchsend-log-" + new java.text.SimpleDateFormat(
                            "yyyyMMdd-HHmm", java.util.Locale.US).format(new java.util.Date()) + ".txt\"");
            resp.stream = new FileInputStream(lf);
            resp.contentLength = lf.length();
            return resp;
        }

        // 文件上传接口
        if (req.path.equals("/web/upload") && req.method.equalsIgnoreCase("POST")) {
            Map<String, String> q = req.getQueryParams();
            String fileName = q.get("name");
            if (fileName == null) fileName = "web_" + System.currentTimeMillis();
            
            String filterStr = OldSendService.getPrefStringGlobal("filter_ext", "exe,bat,cmd,vbs,sh");
            if (filterStr.length() > 0) {
                String lower = fileName.toLowerCase();
                String[] exts = filterStr.split(",");
                for (String ext : exts) {
                    if (lower.endsWith("." + ext.trim())) {
                        OldSendService.log("Web拦截自定义后缀: " + fileName);
                        return HttpResponse.status(403);
                    }
                }
            }

            File target = FileSaver.createTarget(fileName, OldSendService.getPrefBooleanGlobal("save_album", true));
            // 网页端上传同样要过空间闸门：浏览器里传 1GB 视频到手表，写穿存储的后果一样
            if (!org.watchsend.util.DiskGuard.canAccept(target.getParentFile(), req.contentLength)) {
                OldSendService.log("Web上传拒绝：空间不足，剩余 "
                        + org.watchsend.util.DiskGuard.describe(target.getParentFile()));
                return HttpResponse.status(507);
            }
            FileOutputStream fos = new FileOutputStream(target);
            try {
                InputStream in = req.body;
                byte[] buf = new byte[65536];
                long remaining = req.contentLength > 0 ? req.contentLength : Long.MAX_VALUE;
                while (remaining > 0) {
                    int max = (int) Math.min(buf.length, remaining);
                    int n = in.read(buf, 0, max);
                    if (n < 0) break;
                    fos.write(buf, 0, n);
                    remaining -= n;
                }
            } finally {
                try { fos.close(); } catch (Exception ignored) {}
            }
            // 与协议上传一致：落盘后交给媒体库索引（私有目录也要能在相册里看到）
            FileSaver.publish(target);
            return HttpResponse.json("{\"status\":\"ok\"}");
        }
        
        // 反向索要文件列表
        if (req.path.equals("/web/files") && req.method.equalsIgnoreCase("GET")) {
            JSONArray arr = new JSONArray();
            try {
                // 1.14.0：改用 DownloadShare.listFiles() 递归取（原来只扫一层，开了"按日期分目录"后网页端就永远空）
                java.util.List<File> files = org.watchsend.transfer.DownloadShare.listFiles();
                for (File f : files) {
                    if (f == null || !f.isFile()) continue;
                    String name = f.getName();
                    JSONObject obj = new JSONObject();
                    obj.put("name", name);
                    obj.put("rel", org.watchsend.transfer.DownloadShare.relPath(f));
                    obj.put("id", org.watchsend.transfer.DownloadShare.idFor(f));
                    obj.put("size", f.length());
                    obj.put("img", isImageName(name));
                    obj.put("thumb", isImageName(name)
                            && OldSendService.getPrefBooleanGlobal("thumb_enable", true));
                    arr.put(obj);
                }
            } catch (Throwable t) {
                OldSendService.log("Web files error: " + t.getMessage());
            }
            return HttpResponse.json(arr.toString());
        }

        // 缩略图（1.14.0）：?id= 定位文件，最长边缩到 160px 输出 JPEG。
        // 只在缩略图开关打开时提供；非图片、过大文件一律 404，前端 onerror 会退回文件图标。
        if (req.path.equals("/web/thumb") && req.method.equalsIgnoreCase("GET")) {
            if (!OldSendService.getPrefBooleanGlobal("thumb_enable", true)) return HttpResponse.status(404);
            Map<String, String> q = req.getQueryParams();
            File f = org.watchsend.transfer.DownloadShare.findById(q.get("id"));
            if (f == null || !isImageName(f.getName()) || f.length() > 24L * 1024 * 1024) {
                return HttpResponse.status(404);
            }
            try {
                android.graphics.BitmapFactory.Options bounds = new android.graphics.BitmapFactory.Options();
                bounds.inJustDecodeBounds = true;
                android.graphics.BitmapFactory.decodeFile(f.getAbsolutePath(), bounds);
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return HttpResponse.status(404);
                int sample = 1;
                while (Math.max(bounds.outWidth, bounds.outHeight) / sample > 320) sample *= 2;
                android.graphics.BitmapFactory.Options opts = new android.graphics.BitmapFactory.Options();
                opts.inSampleSize = sample;
                android.graphics.Bitmap bmp = android.graphics.BitmapFactory.decodeFile(f.getAbsolutePath(), opts);
                if (bmp == null) return HttpResponse.status(404);
                java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
                bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 72, bo);
                byte[] bytes = bo.toByteArray();
                bmp.recycle();
                HttpResponse resp = new HttpResponse();
                resp.contentType = "image/jpeg";
                resp.headers.put("Cache-Control", "max-age=600");
                resp.stream = new java.io.ByteArrayInputStream(bytes);
                resp.contentLength = bytes.length;
                return resp;
            } catch (Throwable t) {
                OldSendService.log("Web thumb error: " + t.getMessage());
                return HttpResponse.status(404);
            }
        }
        
        // 打包下载（1.16.0）：?ids=a,b,c 多选打成一个 zip，省得在电脑上一个个点。
        // 先写进 cache 再以普通文件流返回：ZipOutputStream 不能直接往 HttpResponse 的 InputStream 里写，
        // 而全量塞 ByteArrayOutputStream 在几十个大文件时会把进程内存打爆。
        if (req.path.equals("/web/download/zip") && req.method.equalsIgnoreCase("GET")) {
            Map<String, String> q = req.getQueryParams();
            String ids = q.get("ids");
            if (ids == null || ids.length() == 0) return HttpResponse.status(400);
            java.util.List<File> picked = new java.util.ArrayList<File>();
            for (String id : ids.split(",")) {
                if (picked.size() >= 60) break;          // 单次封顶，防止有人拿它当打包机
                File f = org.watchsend.transfer.DownloadShare.findById(id.trim());
                if (f != null && f.isFile()) picked.add(f);
            }
            if (picked.isEmpty()) return HttpResponse.status(404);
            File tmp = null;
            try {
                File cache = OldSendService.getContext().getCacheDir();
                tmp = new File(cache, "webzip_" + System.currentTimeMillis() + ".zip");
                java.util.zip.ZipOutputStream zos = new java.util.zip.ZipOutputStream(
                        new java.io.BufferedOutputStream(new java.io.FileOutputStream(tmp)));
                java.util.Set<String> used = new java.util.HashSet<String>();
                try {
                    for (File f : picked) {
                        String rel = org.watchsend.transfer.DownloadShare.relPath(f);
                        if (rel == null || rel.length() == 0) rel = f.getName();
                        rel = rel.replace('\\', '/');
                        while (rel.startsWith("/")) rel = rel.substring(1);
                        if (rel.contains("..")) rel = f.getName();      // 双保险：绝不让 zip 内出现穿越路径
                        String entry = rel;
                        int n = 1;
                        while (!used.add(entry)) {                      // 同名文件加序号，避免互相覆盖
                            entry = rel + " (" + (n++) + ")";
                        }
                        zos.putNextEntry(new java.util.zip.ZipEntry(entry));
                        java.io.FileInputStream in = new java.io.FileInputStream(f);
                        try {
                            byte[] buf = new byte[8192];
                            int len;
                            while ((len = in.read(buf)) > 0) zos.write(buf, 0, len);
                        } finally {
                            try { in.close(); } catch (Throwable ignored) {}
                        }
                        zos.closeEntry();
                    }
                } finally {
                    try { zos.close(); } catch (Throwable ignored) {}
                }
                String stamp = new java.text.SimpleDateFormat("yyyyMMdd-HHmm", java.util.Locale.US)
                        .format(new java.util.Date());
                HttpResponse resp = new HttpResponse();
                resp.contentType = "application/zip";
                resp.headers.put("Content-Disposition",
                        "attachment; filename=\"watchsend-" + stamp + ".zip\"");
                resp.stream = new FileInputStream(tmp);
                resp.contentLength = tmp.length();
                return resp;
            } catch (Throwable t) {
                OldSendService.log("Web zip error: " + t.getMessage());
                if (tmp != null) try { tmp.delete(); } catch (Throwable ignored) {}
                return HttpResponse.status(500);
            }
        }

        // 下载文件接口
        if (req.path.equals("/web/download") && req.method.equalsIgnoreCase("GET")) {
            Map<String, String> q = req.getQueryParams();
            // 1.14.0：优先用 id（不传路径，天然免疫穿越）；旧 ?name= 走递归查找保持兼容
            File byId = org.watchsend.transfer.DownloadShare.findById(q.get("id"));
            if (byId != null && byId.isFile()) {
                HttpResponse resp = new HttpResponse();
                resp.contentType = "application/octet-stream";
                resp.headers.put("Content-Disposition", "attachment; filename=\"" + byId.getName() + "\"");
                resp.stream = new FileInputStream(byId);
                resp.contentLength = byId.length();
                return resp;
            }
            String name = q.get("name");
            if (name != null) {
                // 关键：先净化文件名。否则 ?name=../../../../data/data/... 可穿越目录读任意文件，
                // 而网页端只需 PIN 即可访问，等于一个局域网任意文件读取口子。
                name = FileSaver.sanitize(name);
                java.util.List<File> dirs = FileSaver.receivedDirs();
                for (File dir : dirs) {
                    File f = new File(dir, name);
                    // 二次确认：真实路径必须仍在目标目录内
                    try {
                        if (!f.getCanonicalPath().startsWith(dir.getCanonicalPath() + File.separator)) continue;
                    } catch (Exception e) { continue; }
                    if (f.exists() && f.isFile()) {
                        HttpResponse resp = new HttpResponse();
                        resp.contentType = "application/octet-stream";
                        resp.headers.put("Content-Disposition", "attachment; filename=\"" + f.getName() + "\"");
                        resp.stream = new FileInputStream(f);
                        resp.contentLength = f.length();
                        return resp;
                    }
                }
            }
        }
        return HttpResponse.status(404);
    }

    private static boolean isImageName(String n) {
        if (n == null) return false;
        String s2 = n.toLowerCase();
        return s2.endsWith(".jpg") || s2.endsWith(".jpeg") || s2.endsWith(".png")
                || s2.endsWith(".webp") || s2.endsWith(".bmp") || s2.endsWith(".gif");
    }

    /** 网页端 PIN 校验：?pin= 或 X-LocalSend-Pin 头，二者任一正确即放行。 */
    private static boolean checkPin(HttpRequest req) {
        if (!OldSendService.getPrefBooleanGlobal("use_pin", false)) return true;
        Map<String, String> q = req.getQueryParams();
        String pin = q.get("pin");
        if (pin == null) pin = req.headers.get("x-localsend-pin");
        return pin != null && pin.equals(OldSendService.getPin());
    }
}
