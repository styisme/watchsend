package org.watchsend.util;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import org.watchsend.OldSendService;

/**
 * 充电自动接收（1.16.0）。
 *
 * 场景：晚上把手表往充电座上一放，正好把白天攒的文件收进来；拔下来就恢复成原来的状态。
 * 关键点是「只还原自己开的」——如果用户本来就是手动开着的，拔电不能顺手给人关掉。
 * 因此插电启动时打一个 charge_auto_started 标记，只有这个标记在，拔电才停服。
 */
public final class ChargeGuard {

    private static final String PREF = "oldsend";
    private static final String KEY_SWITCH = "charge_recv";
    private static final String KEY_MARK = "charge_auto_started";

    private ChargeGuard() {}

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public static boolean enabled(Context c) {
        return c != null && prefs(c).getBoolean(KEY_SWITCH, false);
    }

    /**
     * 电源状态变化入口。由 ChargeReceiver（Manifest 静态注册）与运行中的服务共同调用，
     * 重复调用是安全的：已经在跑就不再启，标记也只在真正由本模块启动时写。
     */
    public static void onPowerChanged(Context c, boolean plugged) {
        if (c == null || !enabled(c)) return;
        try {
            boolean running = OldSendService.isServiceRunning;
            if (plugged) {
                if (!running) {
                    prefs(c).edit().putBoolean(KEY_MARK, true).commit();
                    Intent i = new Intent(c, OldSendService.class);
                    if (Build.VERSION.SDK_INT >= 26) {
                        c.startForegroundService(i);
                    } else {
                        c.startService(i);
                    }
                    OldSendService.log("充电自动开启接收");
                }
            } else {
                if (running && prefs(c).getBoolean(KEY_MARK, false)) {
                    prefs(c).edit().putBoolean(KEY_MARK, false).commit();
                    OldSendService.stopServer(c);
                    OldSendService.log("拔电，关闭由充电开启的接收");
                } else {
                    // 不是本模块开的，或者已经被人手动关了，标记一并清掉，避免下次误判
                    prefs(c).edit().putBoolean(KEY_MARK, false).commit();
                }
            }
        } catch (Throwable t) {
            OldSendService.log("充电自动接收失败: " + t.getMessage());
        }
    }

    /** 用户在设置里把开关关掉时，清掉残留标记，防止下一次拔电去关一个不是自己开的服务。 */
    public static void onSwitchOff(Context c) {
        if (c == null) return;
        prefs(c).edit().putBoolean(KEY_MARK, false).commit();
    }
}
