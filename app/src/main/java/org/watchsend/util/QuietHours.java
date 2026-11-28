package org.watchsend.util;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Calendar;

/**
 * 夜间静默（设置项 quiet_hours，默认关闭）。
 *
 * 手表夜里充电时服务一直在监听、组播也一直回包，一晚上掉 8~12% 电；
 * 而凌晨三点几乎不会有人推文件给手表。这里在设定时段内直接停掉 HTTP/组播监听，
 * 到点自动恢复，不销毁前台服务，所以切回来是秒级、不用重新走一遍启动流程。
 *
 * 时段支持跨午夜（默认 23:00 → 07:00，start > end 就按跨天算）。
 */
public final class QuietHours {

    public static final int DEFAULT_START = 23;
    public static final int DEFAULT_END = 7;

    private QuietHours() {}

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences("oldsend", Context.MODE_PRIVATE);
    }

    public static boolean isEnabled(Context ctx) {
        if (ctx == null) return false;
        return prefs(ctx).getBoolean("quiet_hours", false);
    }

    public static int startHour(Context ctx) {
        if (ctx == null) return DEFAULT_START;
        return clamp(prefs(ctx).getInt("quiet_start", DEFAULT_START));
    }

    public static int endHour(Context ctx) {
        if (ctx == null) return DEFAULT_END;
        return clamp(prefs(ctx).getInt("quiet_end", DEFAULT_END));
    }

    public static void setStartHour(Context ctx, int hour) {
        prefs(ctx).edit().putInt("quiet_start", clamp(hour)).commit();
    }

    public static void setEndHour(Context ctx, int hour) {
        prefs(ctx).edit().putInt("quiet_end", clamp(hour)).commit();
    }

    /** 当前是否处于静默时段。 */
    public static boolean isNow(Context ctx) {
        if (!isEnabled(ctx)) return false;
        int start = startHour(ctx);
        int end = endHour(ctx);
        if (start == end) return false;
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (start < end) return hour >= start && hour < end;
        // 跨午夜：23:00 → 07:00 表示 >=23 或 <7
        return hour >= start || hour < end;
    }

    /** “23:00 - 07:00”，设置页副标题用。 */
    public static String describe(Context ctx) {
        return two(startHour(ctx)) + ":00 - " + two(endHour(ctx)) + ":00";
    }

    private static String two(int h) { return h < 10 ? "0" + h : String.valueOf(h); }

    private static int clamp(int h) {
        if (h < 0) return 0;
        if (h > 23) return 23;
        return h;
    }
}
