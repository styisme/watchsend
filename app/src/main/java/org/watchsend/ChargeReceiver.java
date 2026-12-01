package org.watchsend;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * 电源状态广播接收器（1.16.0）。
 *
 * 用 Manifest 静态注册而不是只靠服务内动态注册：服务没跑的时候插电也要能把它拉起来，
 * 否则「充电自动接收」只在服务本来就在跑时有效，等于没做。
 * 这里只做状态转发，真正的启停判定全在 ChargeGuard 里（含「只还原自己开的」逻辑）。
 */
public class ChargeReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null) return;
        String action = intent.getAction();
        boolean plugged;
        if (Intent.ACTION_POWER_CONNECTED.equals(action)) {
            plugged = true;
        } else if (Intent.ACTION_POWER_DISCONNECTED.equals(action)) {
            plugged = false;
        } else {
            return;
        }
        try {
            org.watchsend.util.ChargeGuard.onPowerChanged(context.getApplicationContext(), plugged);
        } catch (Throwable ignored) {
            // 广播里抛异常会被系统记成 ANR 风险，这里一律吞掉并交给日志
            try { OldSendService.log("ChargeReceiver error: " + ignored.getMessage()); } catch (Throwable t2) {}
        }
    }
}
