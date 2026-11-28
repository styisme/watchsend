package org.watchsend.util;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;

import org.watchsend.OldSendService;

/**
 * 服务自愈守护（设置项 service_guard，默认开启）。
 *
 * 1.11.0 的 Notes 里自己承认过这个洞：“服务被系统彻底回收后不再监听网络变化，
 * 需靠开机自启或打开 App 补启”。Wear OS 的省电策略会在熄屏一段时间后清掉前台服务，
 * 于是手表在抽屉里躺着就永远收不到手机推来的文件，用户以为坏了。
 *
 * 这里用 AlarmManager 每 15 分钟醒一次（不精确、可被系统合并，够用且极省电），
 * 检查“用户希望它在跑、但它确实没跑”这一种情况才拉起。
 * 用户主动停止会把 user_started 置 false，因此不会出现“我明明关了它又自己开”的错觉。
 */
public final class ServiceGuard {

    public static final String ACTION_GUARD = "org.watchsend.GUARD";

    private static final long INTERVAL_MS = 15L * 60 * 1000;

    private ServiceGuard() {}

    public static boolean isEnabled(Context ctx) {
        if (ctx == null) return false;
        return ctx.getSharedPreferences("oldsend", Context.MODE_PRIVATE)
                .getBoolean("service_guard", true);
    }

    /** 用户是否希望服务在跑（由启动/停止入口维护，不随 onDestroy 变化）。 */
    public static boolean isUserStarted(Context ctx) {
        if (ctx == null) return false;
        return ctx.getSharedPreferences("oldsend", Context.MODE_PRIVATE)
                .getBoolean("user_started", false);
    }

    public static void setUserStarted(Context ctx, boolean started) {
        if (ctx == null) return;
        ctx.getSharedPreferences("oldsend", Context.MODE_PRIVATE)
                .edit().putBoolean("user_started", started).commit();
    }

    public static void schedule(Context ctx) {
        if (ctx == null || !isEnabled(ctx)) return;
        try {
            AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            am.setInexactRepeating(AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    SystemClock.elapsedRealtime() + INTERVAL_MS, INTERVAL_MS, pending(ctx));
            OldSendService.log("服务自愈已排程（每 15 分钟检查）");
        } catch (Throwable t) {
            OldSendService.log("自愈排程失败: " + t);
        }
    }

    public static void cancel(Context ctx) {
        if (ctx == null) return;
        try {
            AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
            if (am != null) am.cancel(pending(ctx));
        } catch (Throwable ignored) {}
    }

    private static PendingIntent pending(Context ctx) {
        Intent i = new Intent(ctx, org.watchsend.GuardReceiver.class);
        i.setAction(ACTION_GUARD);
        return PendingIntent.getBroadcast(ctx, 77, i, PendingIntent.FLAG_UPDATE_CURRENT);
    }
}
