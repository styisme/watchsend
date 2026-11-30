package org.watchsend.util;

import android.content.Context;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Date;
import java.util.Locale;

/**
 * 日志环形缓冲 + 落盘（1.15.0，开关 log_file 默认开）。
 *
 * 原来 OldSendService.log() 只把字符串丢给界面上的滚动条，锁屏一次就没了，
 * 排查「对方连不上」「收到一半失败」这类问题基本靠猜。
 * 这里同时保留内存最近 2000 行（给页面实时看）和文件（给导出用），
 * 文件超过 256KB 就只留最近一半，避免长期跑把存储写满。
 *
 * 注意：日志里会出现 IP、文件名、设备名，导出前页面会提示这一点。
 */
public final class LogRing {

    private static int WRITE_COUNT;

    private static final int MAX_LINES = 2000;
    private static final long MAX_FILE_BYTES = 256L * 1024;
    private static final String FILE_NAME = "watchsend.log";

    private static final ArrayDeque<String> BUF = new ArrayDeque<String>();
    private static final SimpleDateFormat TS =
            new SimpleDateFormat("MM-dd HH:mm:ss", Locale.US);

    private LogRing() {}

    public static boolean enabled(Context c) {
        if (c == null) return false;
        return c.getSharedPreferences("oldsend", Context.MODE_PRIVATE)
                .getBoolean("log_file", true);
    }

    /** 追加一行。写文件失败不影响主流程，也绝不能让日志把传输拖慢。 */
    public static void append(Context c, String msg) {
        if (msg == null) return;
        String line = TS.format(new Date()) + " " + msg;
        synchronized (BUF) {
            BUF.addLast(line);
            while (BUF.size() > MAX_LINES) BUF.removeFirst();
        }
        if (c == null || !enabled(c)) return;
        FileOutputStream fos = null;
        try {
            File f = file(c);
            // 每 8 行才 stat 一次体积，避免每行日志都多一次磁盘访问
            if (f != null && (WRITE_COUNT++ % 8 == 0) && f.length() > MAX_FILE_BYTES) trim(f);
            fos = new FileOutputStream(f, true);
            fos.write((line + "\n").getBytes("UTF-8"));
        } catch (Throwable ignored) {
        } finally {
            if (fos != null) try { fos.close(); } catch (Throwable ignored) {}
        }
    }

    /** 内存里的最近日志（页面展示用，进程重启后为空）。 */
    public static String snapshot() {
        synchronized (BUF) {
            StringBuilder sb = new StringBuilder();
            for (String s : BUF) sb.append(s).append('\n');
            return sb.toString();
        }
    }

    /** 导出用：优先读文件（含重启前的记录），文件为空时退回内存。 */
    public static String dump(Context c) {
        try {
            File f = file(c);
            if (f != null && f.isFile() && f.length() > 0) {
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                java.io.FileInputStream fis = new java.io.FileInputStream(f);
                byte[] buf = new byte[8192];
                int n;
                while ((n = fis.read(buf)) > 0) bo.write(buf, 0, n);
                fis.close();
                return bo.toString("UTF-8");
            }
        } catch (Throwable ignored) {}
        return snapshot();
    }

    public static void clear(Context c) {
        synchronized (BUF) {
            BUF.clear();
        }
        try {
            File f = file(c);
            if (f != null && f.exists()) f.delete();
        } catch (Throwable ignored) {}
    }

    public static File file(Context c) {
        if (c == null) return null;
        return new File(c.getFilesDir(), FILE_NAME);
    }

    /** 超限时只保留后半段：读进内存，丢掉前面一半再重写。 */
    private static void trim(File f) {
        try {
            java.io.BufferedReader r = new java.io.BufferedReader(
                    new java.io.InputStreamReader(new java.io.FileInputStream(f), "UTF-8"));
            ArrayDeque<String> keep = new ArrayDeque<String>();
            String line;
            while ((line = r.readLine()) != null) {
                keep.addLast(line);
                while (keep.size() > 1000) keep.removeFirst();
            }
            r.close();
            PrintStream ps = new PrintStream(new FileOutputStream(f, false), true, "UTF-8");
            for (String s : keep) ps.println(s);
            ps.close();
        } catch (Throwable ignored) {}
    }
}
