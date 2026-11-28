package org.watchsend.util;

import java.io.File;

/**
 * 接收前的空间闸门。
 *
 * 手表存储常只有 4~8GB，系统镜像与表盘吃掉大半，可用空间往往只剩几百 MB。
 * 以前对方推一个 1.2GB 的视频，我们会一路写到底，系统随后开始杀进程、表盘卡死，
 * 而发送端要到传完才收到失败。现在在 prepare-upload 阶段就按“要写的总量 + 余量”判断，
 * 不够直接 507 拒收，对方立刻能看到失败，不用传十分钟才断。
 */
public final class DiskGuard {

    /** 给系统留的绝对余量：16MB，够系统写日志、表盘缓存等。 */
    private static final long MIN_RESERVE = 16L * 1024 * 1024;
    /** 相对余量：可用空间的 5%，避免把大容量设备也卡在 16MB 这种一刀切上。 */
    private static final long RESERVE_RATIO_DIV = 20;

    private DiskGuard() {}

    /** 目标目录可写字节数；取不到时返回 -1（调用方按“不拦”处理，不能因为读不到 StatFs 就拒收）。 */
    public static long usableBytes(File dir) {
        if (dir == null) return -1;
        try {
            if (!dir.exists()) dir.mkdirs();
            return dir.getUsableSpace();
        } catch (Throwable t) {
            return -1;
        }
    }

    public static long reserve(long usable) {
        long byRatio = usable / RESERVE_RATIO_DIV;
        return byRatio > MIN_RESERVE ? byRatio : MIN_RESERVE;
    }

    /**
     * 是否还能接收 need 字节。
     * need 未知（<=0）时只要求“还有一点余量”，不能因为对端没报大小就无限放行。
     */
    public static boolean canAccept(File dir, long need) {
        long usable = usableBytes(dir);
        if (usable < 0) return true;
        long reserve = reserve(usable);
        if (need <= 0) return usable > reserve;
        return usable - need > reserve;
    }

    /** 人类可读的剩余空间，仅用于日志/提示。 */
    public static String describe(File dir) {
        long usable = usableBytes(dir);
        if (usable < 0) return "?";
        if (usable >= 1024L * 1024 * 1024) {
            return String.format(java.util.Locale.US, "%.1f GB", usable / 1024.0 / 1024 / 1024);
        }
        return String.format(java.util.Locale.US, "%.0f MB", usable / 1024.0 / 1024);
    }
}
