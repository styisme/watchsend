package org.watchsend.util;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;

import org.watchsend.uikit.UikitConfig;

/**
 * 传输层的省电策略：给上传/接收的字节流设速率上限。
 *
 * 为什么不在 UI 层做：手表传大文件时，真正吃电的是 Wi-Fi 射频长时间满速发射，
 * 限速的作用是把峰值功率压下来、让 SoC 有机会进低功耗态，而不是让界面少刷几帧。
 */
public final class PowerGuard {

    /** 低性能模式下的传输上限：2 MB/s。常见手表的 Wi-Fi 实际吞吐也就 2~3 MB/s，损失有限。 */
    public static final int LOW_PERF_BPS = 2 * 1024 * 1024;
    /** 电量低于该百分比时进一步限速，避免"传完文件表也关机了"。 */
    public static final int LOW_BATTERY_PCT = 15;
    /** 低电量下的上限：512 KB/s。 */
    public static final int LOW_BATTERY_BPS = 512 * 1024;
    /**
     * 手动“低速模式”（设置项 slow_mode，默认关闭）的上限：1.5 MB/s。
     * 与低性能模式的区别是：低性能模式关的是 UI 动画、顺带限速；
     * 这里只限速、不动界面，适合“想边充电边传大文件、但不想让表烫手”的场景。
     */
    public static final int SLOW_MODE_BPS = 1536 * 1024;

    /** 限速滑块的范围与默认值（MB/s），设置页与这里共用，避免两边写死不同数值。 */
    public static final float RATE_MIN_MBPS = 0.1f;
    public static final float RATE_MAX_MBPS = 5.0f;
    public static final float RATE_DEFAULT_MBPS = 1.5f;

    /** 把任意输入夹到合法区间，滑块/旧偏好/异常值都走这里。 */
    public static float clampMbps(float v) {
        if (v < RATE_MIN_MBPS) return RATE_MIN_MBPS;
        if (v > RATE_MAX_MBPS) return RATE_MAX_MBPS;
        return v;
    }

    private PowerGuard() {}

    /**
     * 当前允许的最大传输速率（字节/秒），0 表示不限速。
     * 规则：正常设备 + 电量充足 → 不限；低性能模式 → 2MB/s；电量低于 15% 且未充电 → 512KB/s。
     * 同时命中时取更小的那个。
     */
    public static int maxBytesPerSecond(Context ctx) {
        if (ctx == null) return 0;
        int bps = 0;
        if (UikitConfig.isLowPerf(ctx)) bps = LOW_PERF_BPS;

        // 低速模式：只限速、不动 UI，独立于低性能模式
        android.content.SharedPreferences sp = ctx.getSharedPreferences("oldsend", Context.MODE_PRIVATE);
        if (sp.getBoolean("slow_mode", false)) {
            // 1.15.0：阈值可调（rate_limit_mbps，0.1~5.0 MB/s，默认 1.5 = 旧版固定值）
            int custom = (int) (clampMbps(sp.getFloat("rate_limit_mbps", 1.5f)) * 1024 * 1024);
            bps = (bps == 0 || custom < bps) ? custom : bps;
        }

        int pct = batteryPercent(ctx);
        if (pct >= 0 && pct < LOW_BATTERY_PCT && !isCharging(ctx)) {
            bps = (bps == 0 || LOW_BATTERY_BPS < bps) ? LOW_BATTERY_BPS : bps;
        }
        return bps;
    }

    /**
     * 低电量暂停发送（1.14.0，开关 battery_pause 默认关）。
     * 和已有的"低电量自动限速"分工不同：限速是照常传但慢一点，这个开关是电量真撑不住时先拦一次，
     * 让用户插上电再发，避免传到一半关机留下半截文件。
     * 充电中永不拦；电量读不到（-1）按放行处理，不误伤。
     */
    public static boolean shouldPauseSend(Context ctx) {
        if (!ctx.getSharedPreferences("oldsend", Context.MODE_PRIVATE).getBoolean("battery_pause", false)) return false;
        if (isCharging(ctx)) return false;
        int pct = batteryPercent(ctx);
        if (pct < 0) return false;
        int threshold = ctx.getSharedPreferences("oldsend", Context.MODE_PRIVATE).getInt("battery_pause_pct", 20);
        return pct < threshold;
    }

    public static int batteryPausePct(Context ctx) {
        return ctx.getSharedPreferences("oldsend", Context.MODE_PRIVATE).getInt("battery_pause_pct", 20);
    }

    /** 当前电量百分比，取不到时返回 -1（不传 receiver 读 sticky 广播，无需权限）。 */
    public static int batteryPercent(Context ctx) {
        try {
            Intent i = ctx.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (i == null) return -1;
            int level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
            if (level < 0 || scale <= 0) return -1;
            return (int) (level * 100L / scale);
        } catch (Throwable t) {
            return -1;
        }
    }

    /** 是否在充电（充电时不按低电量限速）。 */
    public static boolean isCharging(Context ctx) {
        try {
            Intent i = ctx.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (i == null) return false;
            int status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
            return status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL;
        } catch (Throwable t) {
            return false;
        }
    }
}
