package org.watchsend;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * 服务自愈的闹钟回调：只在“用户想让它跑、它却没跑”时拉起。
 *
 * 不在这里做任何 UI，也不做重试计数——15 分钟一次的尝试足够，
 * 系统若在深度睡眠，第二次闹钟自然会把上一次错过的补上。
 */
public class GuardReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null) return;
        try {
            if (!org.watchsend.util.ServiceGuard.isEnabled(context)) {
                org.watchsend.util.ServiceGuard.cancel(context);
                return;
            }
            if (OldSendService.isServiceRunning) return;      // 活着，无需干预
            if (!org.watchsend.util.ServiceGuard.isUserStarted(context)) return;  // 用户主动停过
            if (org.watchsend.util.QuietHours.isNow(context)) {
                OldSendService.log("静默时段，跳过自愈拉起");
                return;
            }
            OldSendService.log("服务已被系统回收，自愈拉起");
            Intent svc = new Intent(context, OldSendService.class);
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                context.startForegroundService(svc);
            } else {
                context.startService(svc);
            }
        } catch (Throwable t) {
            OldSendService.log("自愈拉起失败: " + t);
        }
    }
}
