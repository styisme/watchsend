package org.watchsend.util;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import org.watchsend.NotificationReceiver;

/**
 * 接收完成通知（带“打开 / 分享”）。
 *
 * 1.11.0 只发一条“已收到”，点进去就是 App 首页，用户想看图还得自己翻相册；
 * 手表上翻相册比手机麻烦得多，所以这里把动作直接挂在通知上：
 * 点“打开”＝用系统查看器（我们内置的图片/文本查看器优先，见 TransferActivity），
 * 点“分享”＝走 ACTION_SEND 交给任何已安装的分享目标。
 */
public final class ReceiveNotifier {

    public static final int ID = 103;

    private ReceiveNotifier() {}

    public static void notifyDone(Context ctx, String fileName, String path) {
        notifyDone(ctx, fileName, path, false);
    }

    /**
     * @param isPackage 1.22.0：收到的是 apk/apks/xapk 时单独走一套文案。
     *                  手表上一条"已收到"很容易被顺手点开，安装包必须在通知里就说清是什么、要不要装。
     */
    public static void notifyDone(Context ctx, String fileName, String path, boolean isPackage) {
        if (ctx == null || path == null) return;
        try {
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            String channelId = "oldsend_receive";
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel ch = new NotificationChannel(channelId,
                        "接收文件", NotificationManager.IMPORTANCE_HIGH);
                nm.createNotificationChannel(ch);
            }

            Intent open = new Intent(ctx, NotificationReceiver.class);
            open.setAction(NotificationReceiver.ACTION_OPEN_RECEIVED);
            open.putExtra("path", path);
            open.putExtra("name", fileName);
            PendingIntent openPi = PendingIntent.getBroadcast(ctx, 5, open,
                    PendingIntent.FLAG_UPDATE_CURRENT);

            Intent share = new Intent(ctx, NotificationReceiver.class);
            share.setAction(NotificationReceiver.ACTION_SHARE_RECEIVED);
            share.putExtra("path", path);
            share.putExtra("name", fileName);
            PendingIntent sharePi = PendingIntent.getBroadcast(ctx, 6, share,
                    PendingIntent.FLAG_UPDATE_CURRENT);

            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(ctx, channelId)
                    : new Notification.Builder(ctx);
            b.setSmallIcon(android.R.drawable.stat_sys_download_done)
                    .setContentTitle(I18nManager.get(isPackage ? "recv_package_title" : "recv_completed"))
                    .setContentText(fileName == null ? "" : fileName)
                    .setAutoCancel(true)
                    .setContentIntent(openPi);
            if (isPackage) {
                // 长文本放不下就折行：手表通知可展开，展开后能看到这句提醒
                Notification.BigTextStyle big = new Notification.BigTextStyle();
                big.bigText((fileName == null ? "" : fileName) + "\n" + I18nManager.get("recv_package_hint"));
                if (Build.VERSION.SDK_INT >= 16) b.setStyle(big);
            }
            if (Build.VERSION.SDK_INT >= 16) {
                b.addAction(android.R.drawable.ic_menu_view, I18nManager.get("open_file"), openPi);
                b.addAction(android.R.drawable.ic_menu_share, I18nManager.get("share_file"), sharePi);
            }
            nm.notify(ID, b.build());
        } catch (Throwable ignored) {}
    }

    public static void cancel(Context ctx) {
        if (ctx == null) return;
        try {
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.cancel(ID);
        } catch (Throwable ignored) {}
    }

    /**
     * 空间不够时拒收，得让手表这侧的人知道原因，否则对方只说“发送失败”，
     * 用户会以为网络坏了。
     */
    public static void notifyLowSpace(Context ctx, String freeDesc) {
        if (ctx == null) return;
        try {
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            String channelId = "oldsend_alert";
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel ch = new NotificationChannel(channelId,
                        "存储与警告", NotificationManager.IMPORTANCE_HIGH);
                nm.createNotificationChannel(ch);
            }
            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(ctx, channelId)
                    : new Notification.Builder(ctx);
            b.setSmallIcon(android.R.drawable.stat_sys_warning)
                    .setContentTitle(I18nManager.get("low_space_refused"))
                    .setContentText(freeDesc == null ? "" : freeDesc)
                    .setAutoCancel(true);
            nm.notify(104, b.build());
        } catch (Throwable ignored) {}
    }
}
