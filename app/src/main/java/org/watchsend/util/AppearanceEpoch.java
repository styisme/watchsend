package org.watchsend.util;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * 外观变更纪元（appearance epoch）。
 *
 * 背景：主题 / 语言 / UI 缩放 / 屏幕形状 / 下巴避让 / 低性能模式这些设置，本质只写进
 * SharedPreferences，已经画好的界面不会自己重绘；以前只能靠"杀进程再打开"才看到效果。
 * 这里用一个自增计数器当作"外观版本号"：
 *   1) 任何写入外观类设置的代码在写完后调用 {@link #bump(Context)}；
 *   2) 每个界面的 onCreate 记下 {@link #current(Context)}，onResume 时比对，发现版本号变了就
 *      recreate()，于是界面在回到前台的那一刻就换成新样式，不必重启软件。
 *
 * 用版本号而不是逐字段 diff 的好处：新增外观项时只要 bump 一次，所有界面自动跟上，
 * 不会出现"改了 A 项忘了让 B 界面刷新"的遗漏。
 */
public final class AppearanceEpoch {

    /** 与全项目的偏好文件保持一致（旧名 oldsend，历史原因未改）。 */
    private static final String PREFS = "oldsend";
    private static final String KEY = "appearance_epoch";

    private AppearanceEpoch() {}

    /** 当前外观版本号；从未改过外观时为 0。 */
    public static int current(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY, 0);
    }

    /** 外观变了：版本号 +1，已经打开的其它界面会在下次 onResume 自我重建。 */
    public static void bump(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        // 用 commit 而非 apply：紧接着就要 recreate/重绘，必须保证读到的是新值
        sp.edit().putInt(KEY, sp.getInt(KEY, 0) + 1).commit();
    }

    /** 界面侧自检：返回 true 表示外观已变，调用方应 recreate 并把新版本号存回。 */
    public static boolean changed(Context ctx, int lastEpoch) {
        return current(ctx) != lastEpoch;
    }
}
