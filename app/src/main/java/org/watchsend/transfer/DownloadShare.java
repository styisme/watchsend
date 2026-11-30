package org.watchsend.transfer;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Environment;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import org.watchsend.OldSendService;

/**
 * 协议下载 API（LocalSend v2 的 download 能力）的共享目录。
 *
 * 官方实现里，`download:true` 表示"本设备当前有文件可供对端拉取"，
 * 对端通过 POST /v2/prepare-download 取列表、GET /v2/download 取内容
 * （packages/core/src/http/server/mod.rs:647）。
 *
 * 手表端不另做一套"共享清单"界面，直接把已接收文件目录（OldSend 四个媒体目录）
 * 作为可下载源，默认关闭，用户在设置里显式开启后才对局域网暴露。
 */
public class DownloadShare {

    private static final String PREF = "oldsend";
    private static final String KEY = "download_share";

    private static SharedPreferences prefs() {
        Context ctx = OldSendService.getContext();
        if (ctx == null) return null;
        return ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public static boolean isEnabled() {
        SharedPreferences sp = prefs();
        return sp != null && sp.getBoolean(KEY, false);
    }

    public static void setEnabled(boolean enabled) {
        SharedPreferences sp = prefs();
        if (sp != null) sp.edit().putBoolean(KEY, enabled).commit();
    }

    /** 用于协议上报的目录集合，与 FileSaver 的落盘目录保持一致。 */
    public static List<File> dirs() {
        // 与实际落盘目录保持一致（Android 10+ 落应用私有目录，见 FileSaver.getTargetDir）
        return FileSaver.receivedDirs();
    }

    public static List<File> listFiles() {
        List<File> out = new ArrayList<File>();
        for (File dir : dirs()) {
            // 1.15.0：多了「按类型」一层，顶层→类型→日期最多三层，depth 必须够
            collect(dir, out, 3);
        }
        return out;
    }

    /**
     * 递归两层：1.13.0 起接收文件可能落在「按日期」子目录（Pictures/WatchSend/2026-11-28/），
     * 只扫一层的话这些文件在网页端/协议下载里会凭空消失。两层足够，也避免扫穿整个存储。
     */
    private static void collect(File dir, List<File> out, int depth) {
        if (dir == null || depth < 0 || !dir.isDirectory()) return;
        File[] files = dir.listFiles();
        if (files == null) return;
        for (int i = 0; i < files.length; i++) {
            File f = files[i];
            if (f == null) continue;
            if (f.isFile()) {
                if (f.length() > 0) out.add(f);
            } else if (depth > 0) {
                collect(f, out, depth - 1);
            }
        }
    }

    /** 按文件名在共享目录里查找（下载 API 的 fileId 由文件名派生，见 idFor）。 */
    public static File find(String fileName) {
        if (fileName == null || fileName.length() == 0) return null;
        for (File dir : dirs()) {
            if (dir == null) continue;
            File f = new File(dir, fileName);
            if (f.isFile()) return f;
        }
        return null;
    }

    /** 递归按 id 找文件（网页端缩略图/下载用，避免把真实路径暴露成 URL 参数）。1.14.0 */
    public static File findById(String id) {
        if (id == null || id.length() == 0) return null;
        for (File f : listFiles()) {
            if (id.equals(idFor(f))) return f;
        }
        return null;
    }

    /** 递归按文件名找（同名文件取路径最短的一个，保持旧 ?name= 接口兼容）。1.14.0 */
    public static File findRecursive(String fileName) {
        if (fileName == null || fileName.length() == 0) return null;
        File best = null;
        for (File f : listFiles()) {
            if (!f.getName().equals(fileName)) continue;
            if (best == null || f.getAbsolutePath().length() < best.getAbsolutePath().length()) best = f;
        }
        return best;
    }

    /** 相对某个接收目录的路径（形如 2026-11-28/a.jpg），网页端展示与下载定位用。 */
    public static String relPath(File f) {
        for (File dir : dirs()) {
            try {
                String d = dir.getCanonicalPath();
                String p = f.getCanonicalPath();
                if (p.startsWith(d + File.separator)) return p.substring(d.length() + 1);
            } catch (Throwable ignored) {}
        }
        return f.getName();
    }

    /** 稳定的 fileId：文件名 + 长度的 SHA-256 前 16 位，避免路径泄露。 */
    public static String idFor(File f) {
        String digest = org.watchsend.util.CryptoUtils.sha256Hex(
                (f.getName() + "#" + f.length()).getBytes());
        if (digest == null) return f.getName();
        return digest.substring(0, 16);
    }
}
