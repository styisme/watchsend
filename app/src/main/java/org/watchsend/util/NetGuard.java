package org.watchsend.util;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;

/**
 * 网络类型判断（1.14.0）。
 *
 * 场景：手表接在手机热点上走蜂窝、或者用跨网 P2P 时对端可能从公网打进来，
 * 这时一份 500MB 的包会把流量吃光。设置项「仅 Wi-Fi 接收」就是拦住这种接收：
 * 当前不在 Wi-Fi 且文件超过阈值（阈值 0 表示一律拒收）就直接回 403，让发送方知道是策略拒绝，不是网络故障。
 */
public final class NetGuard {

    private NetGuard() {}

    public static boolean isWifiOnlyRecvEnabled(Context c) {
        return c != null && c.getSharedPreferences("oldsend", Context.MODE_PRIVATE)
                .getBoolean("wifi_only_recv", false);
    }

    /** 阈值（MB），默认 10；0 表示非 Wi-Fi 一律拒收。 */
    public static long wifiOnlyLimitMb(Context c) {
        if (c == null) return 10;
        long v = c.getSharedPreferences("oldsend", Context.MODE_PRIVATE)
                .getInt("wifi_only_limit_mb", 10);
        return v < 0 ? 0 : v;
    }

    public static void setLimitMb(Context c, int mb) {
        if (c != null) c.getSharedPreferences("oldsend", Context.MODE_PRIVATE)
                .edit().putInt("wifi_only_limit_mb", mb).commit();
    }

    /** 当前活动网络是否是 Wi-Fi；取不到信息时按"是"处理，宁可放行也不要误拦。 */
    public static boolean isOnWifi(Context c) {
        if (c == null) return true;
        try {
            ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return true;
            NetworkInfo ni = cm.getActiveNetworkInfo();
            if (ni == null) return true;
            return ni.isConnected() && ni.getType() == ConnectivityManager.TYPE_WIFI;
        } catch (Throwable t) {
            return true;
        }
    }

    /** 接收策略判断：是否该拒绝这次上传。 */
    public static boolean shouldReject(Context c, long fileSize) {
        if (!isWifiOnlyRecvEnabled(c)) return false;
        if (isOnWifi(c)) return false;
        long limitMb = wifiOnlyLimitMb(c);
        if (limitMb == 0) return true;
        return fileSize > limitMb * 1024L * 1024L;
    }
}
