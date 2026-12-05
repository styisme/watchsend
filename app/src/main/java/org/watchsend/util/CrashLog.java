package org.watchsend.util;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.os.Build;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 全局崩溃兜底（1.22.5）
 *
 * 为什么要有它：HiWear 上有用户反馈「小天才 D3 开启低性能模式后点『启动』应用直接停止运行」，
 * 但此前应用里没有任何崩溃落盘，「日志」页只有主动打的业务日志，崩溃那一瞬的内容随进程一起消失。
 * 没有堆栈就只能靠猜测机型/ROM 差异，因此先把「能拿到堆栈」这件事补上。
 *
 * 做法：接管线程默认的 UncaughtExceptionHandler，把堆栈、机型、系统版本、应用版本、
 * 是否低性能模式，以及崩溃前最后几十行业务日志写进 files/crash.log（覆盖式，只留最近一次，截断 32KB）。
 *
 * 关键取舍：**只记录，不吞异常**。写完把异常交回原 handler，系统「已停止运行」弹窗、
 * OEM 的崩溃统计都保持原行为。若在这里吞掉异常，用户看到的是「点了没反应」，
 * 比闪退更难排查，也容易让服务在半初始化状态下继续跑。
 *
 * 隐私：只写机型/系统版本/应用版本/线程名与堆栈；尾段日志来自 LogRing，可能含局域网 IP 和文件名，
 * 应用内的日志导出入口对此已有提示，这里不再额外扩大收集范围。
 */
public final class CrashLog {

    private static final String FILE_NAME = "crash.log";
    /** 单份报告上限。手表存储紧张，只留最近一次崩溃，且截断到 32KB 足够放完整堆栈。 */
    private static final long MAX_BYTES = 32L * 1024L;
    /** 崩溃前日志只取尾部，太多会把真正的堆栈挤到截断线之外。 */
    private static final int TAIL_LINES = 40;

    /**
     * 只存 Application Context（install 里 getApplicationContext() 归一过），生命周期与进程相同，
     * 不存在泄漏；lint 的 StaticFieldLeak 只按「静态持有 Context」一刀切，这里按规则显式豁免。
     */
    @SuppressLint("StaticFieldLeak")
    private static volatile Context sApp;
    private static volatile boolean sInstalled;

    private CrashLog() {}

    /** 在 Application.onCreate 里调一次；重复调用是空操作（多进程时每个进程各自装一份）。 */
    public static void install(Context ctx) {
        if (ctx == null || sInstalled) return;
        sApp = ctx.getApplicationContext();
        final Thread.UncaughtExceptionHandler prev = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override public void uncaughtException(Thread t, Throwable e) {
                // 记录本身绝不能再抛：否则会把用户推到「应用无响应」而不是一次干净的重启
                try { save(t, e); } catch (Throwable ignored) {}
                if (prev != null) {
                    try { prev.uncaughtException(t, e); } catch (Throwable ignored) {}
                }
            }
        });
        sInstalled = true;
    }

    private static void save(Thread t, Throwable e) {
        Context ctx = sApp;
        StringBuilder sb = new StringBuilder(4096);
        sb.append("=== WatchSend 崩溃报告 ===\n");
        sb.append("时间: ")
          .append(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date()))
          .append('\n');
        sb.append("版本: ").append(versionName(ctx)).append('\n');
        sb.append("机型: ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL)
          .append(" / Android ").append(Build.VERSION.RELEASE)
          .append(" (SDK ").append(Build.VERSION.SDK_INT).append(")\n");
        sb.append("线程: ").append(t == null ? "?" : t.getName()).append('\n');
        sb.append("低性能模式: ").append(isLowPerf(ctx) ? "开" : "关").append('\n');
        sb.append("--- 堆栈 ---\n").append(stack(e)).append('\n');

        String tail = tailOfLog(ctx);
        if (tail.length() > 0) sb.append("--- 崩溃前日志 ---\n").append(tail);
        write(ctx, sb.toString());

        // 顺手进环形日志：下次启动在应用内「日志」页里也能看到「上次崩过」
        try {
            LogRing.append(ctx, "崩溃已记录: " + e.getClass().getName()
                    + (e.getMessage() == null ? "" : " (" + e.getMessage() + ")"));
        } catch (Throwable ignored) {}
    }

    private static String stack(Throwable e) {
        if (e == null) return "(null)";
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        e.printStackTrace(pw);
        pw.flush();
        // 链式 cause 已在 printStackTrace 里展开，这里只需截断到文件上限以内
        String s = sw.toString();
        int cap = (int) (MAX_BYTES - 1024);
        return s.length() > cap ? s.substring(0, cap) + "\n...(已截断)" : s;
    }

    private static String tailOfLog(Context ctx) {
        try {
            String all = LogRing.snapshot();
            if (all == null || all.length() == 0) return "";
            String[] lines = all.split("\n");
            int from = lines.length > TAIL_LINES ? lines.length - TAIL_LINES : 0;
            StringBuilder sb = new StringBuilder();
            for (int i = from; i < lines.length; i++) sb.append(lines[i]).append('\n');
            return sb.toString();
        } catch (Throwable ignored) {
            return "";
        }
    }

    private static boolean isLowPerf(Context ctx) {
        try {
            return org.watchsend.uikit.UikitConfig.isLowPerf(ctx);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static String versionName(Context ctx) {
        if (ctx == null) return "?";
        try {
            PackageInfo pi = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0);
            return pi.versionName + "(" + pi.versionCode + ")";
        } catch (Throwable ignored) {
            return "?";
        }
    }

    private static void write(Context ctx, String text) {
        if (ctx == null) return;
        FileOutputStream fos = null;
        try {
            byte[] data = text.getBytes("UTF-8");
            if (data.length > MAX_BYTES) {
                // 理论上堆栈已截断，这里再兜一层，避免极端递归堆栈写出超大文件
                byte[] cut = new byte[(int) MAX_BYTES];
                System.arraycopy(data, data.length - cut.length, cut, 0, cut.length);
                data = cut;
            }
            fos = new FileOutputStream(file(ctx), false);
            fos.write(data);
            fos.flush();
        } catch (Throwable ignored) {
        } finally {
            if (fos != null) try { fos.close(); } catch (Throwable ignored) {}
        }
    }

    public static File file(Context ctx) {
        if (ctx == null) return null;
        return new File(ctx.getFilesDir(), FILE_NAME);
    }

    /** 有没有历史崩溃报告（界面据此决定要不要在日志页顶部加一段）。 */
    public static boolean has(Context ctx) {
        try {
            File f = file(ctx);
            return f != null && f.isFile() && f.length() > 0;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** 读最近一次崩溃报告；没有或读失败返回空串。 */
    public static String read(Context ctx) {
        File f = file(ctx);
        if (f == null || !f.isFile()) return "";
        FileInputStream fis = null;
        try {
            fis = new FileInputStream(f);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = fis.read(buf)) > 0) bo.write(buf, 0, n);
            return bo.toString("UTF-8");
        } catch (Throwable ignored) {
            return "";
        } finally {
            if (fis != null) try { fis.close(); } catch (Throwable ignored) {}
        }
    }

    public static void clear(Context ctx) {
        try {
            File f = file(ctx);
            if (f != null && f.exists()) f.delete();
        } catch (Throwable ignored) {}
    }
}
