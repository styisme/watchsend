package org.watchsend.util;

import android.content.Context;
import android.content.SharedPreferences;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * 传输统计（1.14.0，纯本地计数，不做埋点上报）。
 *
 * 只记四件事：累计发送次数/字节、累计接收次数/字节，外加按日的收发字节（保留 8 天做"最近 7 天"）。
 * 手表上最实际的用途是"这个月到底把多少流量花在传文件上了"。
 */
public final class TransferStats {


    private TransferStats() {}

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("oldsend", Context.MODE_PRIVATE);
    }

    private static String today() {
        return new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date());
    }

    public static void addSent(Context c, long bytes) {
        add(c, "st_sent_count", "st_sent_bytes", "st_sd_", bytes);
    }

    public static void addRecv(Context c, long bytes) {
        add(c, "st_recv_count", "st_recv_bytes", "st_rd_", bytes);
    }

    private static void add(Context c, String cntKey, String bytesKey, String dayPrefix, long bytes) {
        if (c == null || bytes < 0) return;
        try {
            SharedPreferences p = prefs(c);
            p.edit()
                    .putLong(cntKey, p.getLong(cntKey, 0) + 1)
                    .putLong(bytesKey, p.getLong(bytesKey, 0) + bytes)
                    .putLong(dayPrefix + today(), p.getLong(dayPrefix + today(), 0) + bytes)
                    .commit();
        } catch (Throwable ignored) {}
    }

    public static long sentCount(Context c) { return prefs(c).getLong("st_sent_count", 0); }
    public static long sentBytes(Context c) { return prefs(c).getLong("st_sent_bytes", 0); }
    public static long recvCount(Context c) { return prefs(c).getLong("st_recv_count", 0); }
    public static long recvBytes(Context c) { return prefs(c).getLong("st_recv_bytes", 0); }

    /** 最近 7 天（含今天）每天：{日期标签, 发送字节, 接收字节}。 */
    public static String[][] recent7(Context c) {
        String[][] out = new String[7][3];
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, -6);
        SimpleDateFormat key = new SimpleDateFormat("yyyyMMdd", Locale.US);
        SimpleDateFormat label = new SimpleDateFormat("MM-dd", Locale.US);
        for (int i = 0; i < 7; i++) {
            String k = key.format(cal.getTime());
            out[i][0] = label.format(cal.getTime());
            out[i][1] = String.valueOf(prefs(c).getLong("st_sd_" + k, 0));
            out[i][2] = String.valueOf(prefs(c).getLong("st_rd_" + k, 0));
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }
        return out;
    }

    /** 设置页那一行显示用的短摘要：发送 12 次 / 接收 8 次。 */
    public static String summary(Context c) {
        if (c == null) return "0 / 0";
        return sentCount(c) + " / " + recvCount(c);
    }

    public static void reset(Context c) {
        if (c == null) return;
        try {
            SharedPreferences p = prefs(c);
            SharedPreferences.Editor e = p.edit();
            for (String k : new String[]{"st_sent_count", "st_sent_bytes", "st_recv_count", "st_recv_bytes"}) {
                e.remove(k);
            }
            for (String k : p.getAll().keySet()) {
                if (k.startsWith("st_sd_") || k.startsWith("st_rd_")) e.remove(k);
            }
            e.commit();
        } catch (Throwable ignored) {}
    }

    public static String size(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format(Locale.US, "%.1f KB", bytes / 1024.0);
        if (bytes < 1024L * 1024 * 1024) return String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024));
        return String.format(Locale.US, "%.2f GB", bytes / (1024.0 * 1024 * 1024));
    }
}
