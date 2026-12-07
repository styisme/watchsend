package org.watchsend;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.widget.RemoteViews;

public class QuickWidgetProvider extends AppWidgetProvider {
    
    public static final String ACTION_TOGGLE_SERVICE = "org.watchsend.ACTION_TOGGLE_SERVICE";

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        for (int appWidgetId : appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId);
        }
    }

    public static void updateAppWidget(Context context, AppWidgetManager appWidgetManager, int appWidgetId) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_main);

        // 图标按动态取色重新渲染（RemoteViews 只能塞位图）；取不到动态色时图标仍是原来的绿
        try {
            int px = (int) (56 * context.getResources().getDisplayMetrics().density);
            views.setImageViewBitmap(R.id.widget_icon, org.watchsend.uikit.AppIcon.toBitmap(context, px));
        } catch (Throwable ignored) {}
        
        // 1. 点击图标区域拉起 App
        Intent launchIntent = new Intent(context, MainActivity.class);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) flags |= 67108864; // FLAG_IMMUTABLE 数值，防止某些版本找不到符号
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent piLaunch = PendingIntent.getActivity(context, 0, launchIntent, flags);
        views.setOnClickPendingIntent(R.id.widget_launch, piLaunch);
        
        // 2. 点击底部按钮切换服务状态
        Intent toggleIntent = new Intent(context, QuickWidgetProvider.class);
        toggleIntent.setAction(ACTION_TOGGLE_SERVICE);
        PendingIntent piToggle = PendingIntent.getBroadcast(context, 1, toggleIntent, flags);
        views.setOnClickPendingIntent(R.id.widget_toggle_btn, piToggle);

        // 3. 检查服务是否在运行 (通过 OldSendService 的静态变量)
        boolean isRunning = OldSendService.isServiceRunning;
        
        if (isRunning) {
            views.setTextViewText(R.id.widget_status, "● 运行中");
            // 状态文字跟随动态强调色；取不到时保持原来的深绿
            views.setTextColor(R.id.widget_status, org.watchsend.uikit.UikitColor.getToneColor(
                    context, org.watchsend.util.ThemeUtils.isDarkMode(context),
                    "system_accent1_700", "system_accent1_200", 0xFF388E3C));
            views.setTextViewText(R.id.widget_toggle_btn, "停止服务");
            views.setInt(R.id.widget_toggle_btn, "setBackgroundResource", R.drawable.watch_btn_send);
        } else {
            views.setTextViewText(R.id.widget_status, "○ 已停止");
            views.setTextColor(R.id.widget_status, 0xFF666666);
            views.setTextViewText(R.id.widget_toggle_btn, "启动服务");
            views.setInt(R.id.widget_toggle_btn, "setBackgroundResource", R.drawable.watch_btn_primary);
        }

        appWidgetManager.updateAppWidget(appWidgetId, views);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (ACTION_TOGGLE_SERVICE.equals(intent.getAction())) {
            boolean isRunning = OldSendService.isServiceRunning;
            Intent serviceIntent = new Intent(context, OldSendService.class);
            if (isRunning) {
                context.stopService(serviceIntent);
            } else {
                if (Build.VERSION.SDK_INT >= 26) {
                    context.startForegroundService(serviceIntent);
                } else {
                    context.startService(serviceIntent);
                }
            }
            // 发送全局广播刷新 UI
            sendUpdateBroadcast(context);
        }
    }

    public static void sendUpdateBroadcast(Context context) {
        // 1.22.7：部分定制 ROM（小天才一类）把 AppWidget 服务裁掉了，
        // getInstance() 返回 null 或 getAppWidgetIds 抛 IllegalArgumentException，
        // 而这里原来是在 Service.onDestroy 里被调用的，抛出去就等于「关服务必闪退」。
        try {
            android.appwidget.AppWidgetManager awm = AppWidgetManager.getInstance(context);
            if (awm == null) return;
            Intent intent = new Intent(context, QuickWidgetProvider.class);
            intent.setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE);
            int[] ids = awm.getAppWidgetIds(new ComponentName(context, QuickWidgetProvider.class));
            if (ids == null) return;
            intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids);
            context.sendBroadcast(intent);
        } catch (Throwable ignored) {}
    }
}
