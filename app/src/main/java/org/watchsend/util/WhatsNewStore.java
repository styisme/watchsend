package org.watchsend.util;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * 「更新后提示新版本内容」的版本间状态（1.22.9）。
 *
 * 对齐来源：LocalSend 上游 app/lib/provider/whats_new_provider.dart
 * commit e843158c（feat: show a banner in the receive tab instead of a popup for
 * what's new after an update）。
 *
 * 上游行为：启动时比较 version 与「上次记下的 version」，若升级且本地 changelog
 * 里有该版本的条目，就在接收页角落挂一条可关闭的横幅，点开看更新说明。
 * 手表侧不做常驻横幅（接收页本来就窄），改为：只在升级后第一次进入主界面时
 * 于顶部插一行提示，点它打开一页单列更新说明，点 × 直接关掉。
 *
 * 首次安装不提示（没有「上一版」可比），避免新用户一进来就被说明页面挡住。
 */
public final class WhatsNewStore {

    private static final String PREF = "oldsend";
    /** 上次实际看到的版本号（升级后才推进）。 */
    private static final String KEY_SEEN = "whatsnew_seen_version";
    /** 已经手动关掉的版本号，同一版本不再重复提示。 */
    private static final String KEY_DISMISSED = "whatsnew_dismissed_version";

    private WhatsNewStore() {}

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    /**
     * 升级后应提示的版本号；不需要提示时返回 null。
     * 只认「当前版本比记住的版本更新」这一种情况，降级/同版本都不提示。
     */
    public static String pendingVersion(Context c, String currentVersion) {
        if (c == null || currentVersion == null || currentVersion.length() == 0) return null;
        String seen = prefs(c).getString(KEY_SEEN, null);
        String dismissed = prefs(c).getString(KEY_DISMISSED, null);
        if (seen == null) {
            // 首次安装：只记下当前版本，不提示。
            markSeen(c, currentVersion);
            return null;
        }
        if (!isNewer(currentVersion, seen)) return null;
        if (currentVersion.equals(dismissed)) return null;
        return currentVersion;
    }

    /** 记下「用户已经知道这个版本」。横幅消失后调用。 */
    public static void markSeen(Context c, String version) {
        if (c == null || version == null) return;
        prefs(c).edit().putString(KEY_SEEN, version).apply();
    }

    /** 用户主动关掉了提示：同一版本下次启动不再出现。 */
    public static void dismiss(Context c, String version) {
        if (c == null || version == null) return;
        prefs(c).edit().putString(KEY_DISMISSED, version)
                .putString(KEY_SEEN, version).apply();
    }

    /**
     * 比较两个点分版本号，current 是否比 base 新。
     * 容错：段数不同按缺位补 0；非数字段按 0 处理，解析失败一律视为「不更新」，
     * 宁可少提示一次也不要因为脏数据每次启动都弹。
     */
    public static boolean isNewer(String current, String base) {
        int[] a = parse(current);
        int[] b = parse(base);
        if (a == null || b == null) return false;
        for (int i = 0; i < 3; i++) {
            if (a[i] != b[i]) return a[i] > b[i];
        }
        return false;
    }

    private static int[] parse(String v) {
        if (v == null) return null;
        String s = v.trim();
        if (s.startsWith("v") || s.startsWith("V")) s = s.substring(1);
        // 去掉可能带的 "-beta"/" (code)" 尾巴，只留点分段
        int cut = s.length();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (!(ch >= '0' && ch <= '9') && ch != '.') { cut = i; break; }
        }
        s = s.substring(0, cut);
        if (s.length() == 0) return null;
        String[] parts = s.split("\\.");
        int[] out = new int[3];
        for (int i = 0; i < out.length && i < parts.length; i++) {
            try {
                out[i] = Integer.parseInt(parts[i]);
            } catch (NumberFormatException e) {
                out[i] = 0;
            }
        }
        return out;
    }
}
