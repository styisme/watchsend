package org.watchsend.util;

import android.content.Context;
import android.content.SharedPreferences;

import org.watchsend.OldSendService;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 接收目录自动清理（1.14.0，开关 auto_clean 默认关）。
 *
 * 按日期分目录之后，旧文件只会越堆越多，手表空间又小。
 * 两条规则同时生效：① 超过 N 天没更新的删掉；② 总占用超过上限时，从最旧的开始删到上限以内。
 * 正在接收/续传的文件 mtime 是刚刚，不会被规则①误删；排序也让它排在最后，规则②轮不到它。
 */
public final class AutoCleaner {

    private AutoCleaner() {}

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("oldsend", Context.MODE_PRIVATE);
    }

    public static boolean enabled(Context c) {
        return c != null && prefs(c).getBoolean("auto_clean", false);
    }

    public static void setEnabled(Context c, boolean v) {
        if (c != null) prefs(c).edit().putBoolean("auto_clean", v).commit();
    }

    /** 保留天数，默认 7。 */
    public static int days(Context c) {
        int d = prefs(c).getInt("auto_clean_days", 7);
        return d < 1 ? 7 : d;
    }

    public static void setDays(Context c, int d) {
        if (c != null) prefs(c).edit().putInt("auto_clean_days", d).commit();
    }

    /** 接收目录总占用上限（MB），默认 500；0 = 不限。 */
    public static int maxMb(Context c) {
        int m = prefs(c).getInt("auto_clean_max_mb", 500);
        return m < 0 ? 0 : m;
    }

    public static void setMaxMb(Context c, int mb) {
        if (c != null) prefs(c).edit().putInt("auto_clean_max_mb", mb).commit();
    }

    /** 每天最多跑一次：服务每次启动都会调，不防抖的话等于每次开机扫全盘。 */
    public static void runIfDue(Context c) {
        if (c == null || !enabled(c)) return;
        String today = new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date());
        if (today.equals(prefs(c).getString("auto_clean_day", ""))) return;
        prefs(c).edit().putString("auto_clean_day", today).commit();
        int n = run(c);
        if (n > 0) OldSendService.log("自动清理: 删除 " + n + " 个旧文件");
    }

    /** 立即执行一次，返回删除的文件数。 */
    public static int run(Context c) {
        if (c == null) return 0;
        List<File> files = new ArrayList<File>(org.watchsend.transfer.DownloadShare.listFiles());
        Collections.sort(files, OLD_FIRST);
        int deleted = 0;

        long cutoff = System.currentTimeMillis() - days(c) * 24L * 3600L * 1000L;
        for (File f : files) {
            if (f.lastModified() < cutoff && f.delete()) deleted++;
        }

        int limitMb = maxMb(c);
        if (limitMb > 0) {
            List<File> rest = new ArrayList<File>(org.watchsend.transfer.DownloadShare.listFiles());
            Collections.sort(rest, OLD_FIRST);
            long total = 0;
            for (File f : rest) total += f.length();
            long limit = limitMb * 1024L * 1024L;
            for (File f : rest) {
                if (total <= limit) break;
                long len = f.length();
                if (f.delete()) {
                    total -= len;
                    deleted++;
                }
            }
        }
        return deleted;
    }

    private static final Comparator<File> OLD_FIRST = new Comparator<File>() {
        public int compare(File a, File b) {
            long x = a.lastModified(), y = b.lastModified();
            return x < y ? -1 : (x > y ? 1 : 0);
        }
    };
}
