package org.watchsend.transfer;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

import org.json.JSONArray;
import org.json.JSONObject;
import org.watchsend.OldSendService;
import org.watchsend.model.Device;

/**
 * 发送失败的文件就落在这里，等用户决定什么时候重发。
 *
 * 1.11.0 的重试只覆盖“一次传输内”抖动（同一文件重试两次 1s/2s），
 * 但手表 WiFi 断开重连动辄几十秒，那层根本兜不住，最后只留一句“部分文件上传失败”，
 * 文件清单也随之丢失。现在把失败文件复制进 `filesDir/resend/`（不是 cache，避免被清），
 * 连目标设备信息一起存，主界面下次进来问一句“要不要重发”，重发不用重新选文件、找设备。
 *
 * 存 JSON 而不是 Serializable：SharedPreferences 里放序列化对象在版本升级换字段时会直接崩。
 */
public final class ResendQueue {

    private static final String PREF = "oldsend";
    private static final String KEY_QUEUE = "resend_queue";
    private static final String KEY_LAST_DEVICE = "last_device";
    private static final String DIR = "resend";
    /** 队列上限：手表留 20 个文件足够，再多说明该整批重发而不是零散攒。 */
    private static final int MAX_FILES = 20;

    private ResendQueue() {}

    /** 一个“目标设备 + 一堆没发成的文件”的条目。 */
    public static final class Entry {
        public Device device;
        public final List<String> paths = new ArrayList<String>();
        /** 1.16.0：失败归类（i18n 键），老数据/未知时为空串。 */
        public String reason = "";

        public int size() { return paths.size(); }
    }

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public static void add(Context ctx, Device device, List<String> failedPaths) {
        add(ctx, device, failedPaths, null);
    }

    public static void add(Context ctx, Device device, List<String> failedPaths, String reason) {
        if (ctx == null || device == null || failedPaths == null) return;
        List<String> copied = new ArrayList<String>();
        File dir = new File(ctx.getFilesDir(), DIR);
        if (!dir.exists()) dir.mkdirs();
        for (String p : failedPaths) {
            if (p == null) continue;
            File src = new File(p);
            if (!src.isFile()) continue;
            File dst = new File(dir, System.currentTimeMillis() + "_" + src.getName());
            if (copy(src, dst)) copied.add(dst.getAbsolutePath());
        }
        if (copied.isEmpty()) return;

        List<Entry> all = list(ctx);
        Entry target = null;
        for (Entry e : all) {
            if (e.device != null && sameDevice(e.device, device)) { target = e; break; }
        }
        if (target == null) {
            target = new Entry();
            target.device = device;
            all.add(target);
        }
        for (String p : copied) {
            if (target.paths.size() >= MAX_FILES) break;
            target.paths.add(p);
        }
        // 1.16.0：记下这次的失败归类；同设备再次失败会覆盖成最新原因
        if (reason != null && reason.length() > 0) target.reason = reason;
        save(ctx, all);
        OldSendService.log("已加入待重发: " + copied.size() + " 个文件 → "
                + (device.alias == null ? device.ip : device.alias));
    }

    public static int count(Context ctx) {
        int n = 0;
        for (Entry e : list(ctx)) n += e.paths.size();
        return n;
    }

    public static List<Entry> list(Context ctx) {
        List<Entry> out = new ArrayList<Entry>();
        if (ctx == null) return out;
        String raw = prefs(ctx).getString(KEY_QUEUE, "");
        if (raw == null || raw.length() == 0) return out;
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                Entry e = new Entry();
                JSONObject d = o.optJSONObject("device");
                if (d == null) continue;
                e.device = deviceFromJson(d);
                e.reason = o.optString("reason", "");
                JSONArray ps = o.optJSONArray("paths");
                if (ps != null) {
                    for (int j = 0; j < ps.length(); j++) {
                        String p = ps.optString(j, null);
                        if (p != null && new File(p).isFile()) e.paths.add(p);
                    }
                }
                if (e.paths.size() > 0) out.add(e);
            }
        } catch (Throwable t) {
            OldSendService.log("待重发队列解析失败: " + t);
        }
        return out;
    }

    /** 按目标设备清空（重发成功后调用）。 */
    public static void clearFor(Context ctx, Device device) {
        if (ctx == null || device == null) return;
        List<Entry> all = list(ctx);
        List<Entry> keep = new ArrayList<Entry>();
        for (Entry e : all) {
            if (e.device != null && sameDevice(e.device, device)) {
                deleteFiles(e);
            } else {
                keep.add(e);
            }
        }
        save(ctx, keep);
    }

    /** 队列可视化页用：删掉第 index 条（连同它复制的临时文件）。1.14.0 */
    public static void removeAt(Context ctx, int index) {
        if (ctx == null) return;
        List<Entry> all = list(ctx);
        if (index < 0 || index >= all.size()) return;
        deleteFiles(all.remove(index));
        save(ctx, all);
    }

    public static void clear(Context ctx) {
        if (ctx == null) return;
        for (Entry e : list(ctx)) deleteFiles(e);
        prefs(ctx).edit().remove(KEY_QUEUE).commit();
    }

    /** 启动时清一次：文件被用户自己删掉后，队列里不能留幽灵条目。 */
    public static void pruneMissing(Context ctx) {
        if (ctx == null) return;
        List<Entry> all = list(ctx);
        List<Entry> keep = new ArrayList<Entry>();
        for (Entry e : all) {
            if (e.paths.size() > 0) keep.add(e); else deleteFiles(e);
        }
        save(ctx, keep);
    }

    // ── 上次发送目标：磁贴长按/发送键长按“发剪贴板”要用 ──

    public static void setLastDevice(Context ctx, Device d) {
        if (ctx == null || d == null) return;
        try { prefs(ctx).edit().putString(KEY_LAST_DEVICE, deviceToJson(d).toString()).commit(); }
        catch (Throwable ignored) {}
    }

    public static Device lastDevice(Context ctx) {
        if (ctx == null) return null;
        String raw = prefs(ctx).getString(KEY_LAST_DEVICE, "");
        if (raw == null || raw.length() == 0) return null;
        try { return deviceFromJson(new JSONObject(raw)); } catch (Throwable t) { return null; }
    }

    // ── 内部 ──

    private static void save(Context ctx, List<Entry> all) {
        JSONArray arr = new JSONArray();
        for (Entry e : all) {
            if (e.device == null || e.paths.isEmpty()) continue;
            try {
                JSONObject o = new JSONObject();
                o.put("device", deviceToJson(e.device));
                JSONArray ps = new JSONArray();
                for (String p : e.paths) ps.put(p);
                o.put("paths", ps);
                if (e.reason != null && e.reason.length() > 0) o.put("reason", e.reason);
                arr.put(o);
            } catch (Throwable ignored) {}
        }
        prefs(ctx).edit().putString(KEY_QUEUE, arr.toString()).commit();
    }

    private static void deleteFiles(Entry e) {
        for (String p : e.paths) {
            try { new File(p).delete(); } catch (Throwable ignored) {}
        }
    }

    private static boolean sameDevice(Device a, Device b) {
        if (a == null || b == null) return false;
        if (a.ip != null && a.ip.equals(b.ip) && a.port == b.port) return true;
        String fa = a.fingerprint, fb = b.fingerprint;
        return fa != null && fa.length() > 0 && fa.equals(fb);
    }

    private static boolean copy(File src, File dst) {
        FileInputStream in = null;
        FileOutputStream out = null;
        try {
            in = new FileInputStream(src);
            out = new FileOutputStream(dst);
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return dst.length() > 0;
        } catch (Throwable t) {
            try { dst.delete(); } catch (Throwable ignored) {}
            return false;
        } finally {
            if (in != null) try { in.close(); } catch (Throwable ignored) {}
            if (out != null) try { out.close(); } catch (Throwable ignored) {}
        }
    }

    public static JSONObject deviceToJson(Device d) throws Exception {
        JSONObject o = new JSONObject();
        o.put("alias", d.alias == null ? "" : d.alias);
        o.put("version", d.version == null ? "" : d.version);
        o.put("deviceModel", d.deviceModel == null ? "" : d.deviceModel);
        o.put("deviceType", d.deviceType == null ? "mobile" : d.deviceType);
        o.put("fingerprint", d.fingerprint == null ? "" : d.fingerprint);
        o.put("ip", d.ip == null ? "" : d.ip);
        o.put("port", d.port);
        o.put("https", d.https);
        o.put("download", d.download);
        o.put("certFingerprint", d.certFingerprint == null ? "" : d.certFingerprint);
        return o;
    }

    public static Device deviceFromJson(JSONObject o) {
        Device d = new Device();
        d.alias = o.optString("alias", "unknown");
        d.version = o.optString("version", "");
        d.deviceModel = o.optString("deviceModel", "");
        d.deviceType = o.optString("deviceType", "mobile");
        d.fingerprint = o.optString("fingerprint", "");
        d.ip = o.optString("ip", "");
        d.port = o.optInt("port", 53317);
        d.https = o.optBoolean("https", false);
        d.download = o.optBoolean("download", false);
        d.certFingerprint = o.optString("certFingerprint", "");
        return d;
    }
}
