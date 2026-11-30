package org.watchsend.util;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import org.watchsend.OldSendService;

/**
 * 传输进度上通知栏（1.14.0 起，开关 notif_progress 默认开）。
 *
 * 之前进度只在传输页里，退出应用或锁屏就看不到还剩多少；
 * 这里复用前台服务那条常驻通知（id 固定 1），把标题/进度条换掉，
 * 传完再调 OldSendService.refreshForeground() 恢复常驻内容。
 * 不对通知做 startForeground，避免和服务的所有权打架。
 *
 * 1.15.0：发送侧多了「暂停/继续」，和 1.13.0 的暂停功能打通，
 * 不用点亮屏幕再进传输页去按。
 */
public final class TransferNotify {

    private static final int ID = 1;
    private static final String CHANNEL = "oldsend_channel";
    /** 节流：非满进度最多 300ms 刷一次，手表通知栏高频刷新会明显拖慢系统。 */
    private static long lastPush;
    /** 暂停状态与最近一次内容：切暂停/继续要按原样重绘，否则按钮和文字会对不上。 */
    private static boolean paused;
    private static String lastTitle;
    private static String lastText;
    private static int lastPct = -1;
    private static boolean lastShowCancel;

    private TransferNotify() {}

    public static boolean enabled(Context ctx) {
        // 取不到 Context 时按"开"处理：进度信息本身无害
        if (ctx == null) return true;
        return ctx.getSharedPreferences("oldsend", Context.MODE_PRIVATE)
                .getBoolean("notif_progress", true);
    }

    public static boolean isPaused() {
        return paused;
    }

    /**
     * @param pct        0..100，-1 表示不确定进度（只显示文字）
     * @param showCancel 是否带"取消/暂停"按钮（接收侧不给，取消由发送方发起）
     */
    public static void progress(Context ctx, String title, String text, int pct, boolean showCancel) {
        if (ctx == null || !enabled(ctx)) return;
        long now = System.currentTimeMillis();
        if (pct >= 0 && pct < 100 && now - lastPush < 300) {
            // 节流时也要记住最新内容，暂停/继续重绘才不会画回旧百分比
            lastTitle = title; lastText = text; lastPct = pct; lastShowCancel = showCancel;
            return;
        }
        lastPush = now;
        lastTitle = title; lastText = text; lastPct = pct; lastShowCancel = showCancel;
        push(ctx);
    }

    /** 通知栏按下暂停/继续后，服务侧改状态并刷新同一条通知。 */
    public static void markPaused(boolean value) {
        paused = value;
        Context ctx = OldSendService.getContext();
        if (ctx != null && lastTitle != null) push(ctx);
    }

    private static void push(Context ctx) {
        try {
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(ctx, CHANNEL)
                    : new Notification.Builder(ctx);
            b.setContentTitle(lastTitle)
                    .setContentText(lastText)
                    .setSmallIcon(android.R.drawable.stat_sys_download)
                    .setOngoing(true);
            if (lastPct >= 0) b.setProgress(100, Math.max(0, Math.min(100, lastPct)), false);
            if (lastShowCancel && Build.VERSION.SDK_INT >= 16) {
                // 1.15.0：暂停/继续与取消并列，暂停时按钮切换成"继续"
                Intent pi = new Intent(ctx, OldSendService.class);
                pi.setAction(paused ? OldSendService.ACTION_RESUME_TRANSFER
                        : OldSendService.ACTION_PAUSE_TRANSFER);
                PendingIntent pausePi = PendingIntent.getService(ctx, 11, pi, PendingIntent.FLAG_UPDATE_CURRENT);
                b.addAction(paused ? android.R.drawable.ic_media_play : android.R.drawable.ic_media_pause,
                        I18nManager.get(paused ? "resume" : "pause"), pausePi);

                Intent ci = new Intent(ctx, OldSendService.class);
                ci.setAction(OldSendService.ACTION_CANCEL_TRANSFER);
                PendingIntent cancelPi = PendingIntent.getService(ctx, 9, ci, PendingIntent.FLAG_UPDATE_CURRENT);
                b.addAction(android.R.drawable.ic_menu_close_clear_cancel, I18nManager.get("cancel"), cancelPi);
            }
            nm.notify(ID, b.build());
        } catch (Throwable ignored) {
            // 通知失败绝不能影响传输本身
        }
    }

    /** 传输结束：把 id=1 还给常驻通知（服务在跑时由服务重建，不在跑就撤掉）。 */
    public static void clear() {
        paused = false;
        lastTitle = null;
        lastText = null;
        lastPct = -1;
        lastShowCancel = false;
        try { OldSendService.refreshForeground(); } catch (Throwable ignored) {}
    }
}
