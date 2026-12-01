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

    /**
     * 1.16.0：按设备的收发统计。
     * 总量只能回答「用了多少流量」，回答不了「谁发得最多、谁总失败」，
     * 所以给每台设备单独计数。键里存设备名，值存次数与字节。
     * 设备名可能带空格/emoji/超长，直接做键会污染 SharedPreferences，
     * 这里只保留字母数字与 _-，再截断到 20 字符，原始名另存一份用于展示。
     */
    public static void addSentDev(Context c, String device, long bytes) {
        addDev(c, device, bytes, true);
    }

    public static void addRecvDev(Context c, String device, long bytes) {
        addDev(c, device, bytes, false);
    }

    private static void addDev(Context c, String device, long bytes, boolean sent) {
        if (c == null || bytes < 0) return;
        try {
            SharedPreferences p = prefs(c);
            String safe = safeDev(device);
            String key = "st_dev_" + safe;
            p.edit()
                    .putString(key + "_name", device == null ? "" : device)
                    .putLong(key + (sent ? "_sc" : "_rc"), p.getLong(key + (sent ? "_sc" : "_rc"), 0) + 1)
                    .putLong(key + (sent ? "_sb" : "_rb"), p.getLong(key + (sent ? "_sb" : "_rb"), 0) + bytes)
                    .commit();
        } catch (Throwable ignored) {}
    }

    /** 只保留字母/数字/_-，避免设备名里的空白、斜杠、emoji 把键搞坏。 */
    private static String safeDev(String device) {
        if (device == null) return "unknown";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < device.length() && sb.length() < 20; i++) {
            char ch = device.charAt(i);
            if ((ch >= 'a' && ch <= 'z') || (ch >= 'A' && ch <= 'Z') || (ch >= '0' && ch <= '9')
                    || ch == '_' || ch == '-') {
                sb.append(ch);
            } else if (ch > 127) {
                // 非 ASCII（中文/emoji）用码点哈希，保证不同设备名不互相覆盖
                sb.append('x').append(Integer.toHexString(ch & 0xFFFF));
            }
        }
        return sb.length() == 0 ? "unknown" : sb.toString();
    }

    /**
     * 按设备的统计清单，按总流量从多到少排序。
     * 返回每行 {设备名, 发送次数, 发送字节, 接收次数, 接收字节}。
     */
    public static String[][] deviceList(Context c) {
        if (c == null) return new String[0][];
        SharedPreferences p = prefs(c);
        java.util.List<String[]> list = new java.util.ArrayList<String[]>();
        // 先收集所有设备前缀（发送计数 _sc 与接收计数 _rc 各存一份，避免重复）
        java.util.Set<String> bases = new java.util.HashSet<String>();
        for (String k : p.getAll().keySet()) {
            if (!k.startsWith("st_dev_")) continue;
            if (k.endsWith("_sc") || k.endsWith("_rc")) bases.add(k.substring(0, k.length() - 3));
        }
        for (String base : bases) {
            long sc = p.getLong(base + "_sc", 0), sb = p.getLong(base + "_sb", 0);
            long rc = p.getLong(base + "_rc", 0), rb = p.getLong(base + "_rb", 0);
            if (sc == 0 && rc == 0) continue;
            String name = p.getString(base + "_name", "");
            if (name == null || name.length() == 0) name = I18nManager.get("unknown_device");
            list.add(new String[]{name, String.valueOf(sc), String.valueOf(sb), String.valueOf(rc), String.valueOf(rb)});
        }
        java.util.Collections.sort(list, new java.util.Comparator<String[]>() {
            public int compare(String[] a, String[] b) {
                long va = 0, vb = 0;
                try { va = Long.parseLong(a[2]) + Long.parseLong(a[4]); } catch (Throwable ignored) {}
                try { vb = Long.parseLong(b[2]) + Long.parseLong(b[4]); } catch (Throwable ignored) {}
                return va < vb ? 1 : (va > vb ? -1 : 0);
            }
        });
        return list.toArray(new String[list.size()][]);
    }

    /**
     * 1.16.0：今日收发流量的一行摘要，给磁贴副标题用。
     * 磁贴可显示文字很短，用 K/M 简写；今天没传过东西时返回空串，让调用方回退成原来的 ON/OFF 文案。
     */
    public static String todayFlow(Context c) {
        if (c == null) return "";
        String k = today();
        long s = prefs(c).getLong("st_sd_" + k, 0);
        long r = prefs(c).getLong("st_rd_" + k, 0);
        if (s <= 0 && r <= 0) return "";
        StringBuilder sb = new StringBuilder();
        if (s > 0) sb.append("↑").append(brief(s));
        if (r > 0) {
            if (sb.length() > 0) sb.append(" ");
            sb.append("↓").append(brief(r));
        }
        return sb.toString();
    }

    /** 磁贴用的极简体积：只保留一位小数，不带空格。 */
    private static String brief(long bytes) {
        if (bytes < 1024) return bytes + "B";
        if (bytes < 1024 * 1024) return String.format(Locale.US, "%.1fK", bytes / 1024.0);
        if (bytes < 1024L * 1024 * 1024) return String.format(Locale.US, "%.1fM", bytes / (1024.0 * 1024));
        return String.format(Locale.US, "%.1fG", bytes / (1024.0 * 1024 * 1024));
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
                if (k.startsWith("st_sd_") || k.startsWith("st_rd_") || k.startsWith("st_dev_")) e.remove(k);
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
