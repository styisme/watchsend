package org.watchsend.util;

import java.util.Locale;

/**
 * 体积与速度显示。
 *
 * 对齐 LocalSend 1.18.0 起的做法（CHANGELOG：use decimal units for file sizes, 1 GB = 1000 MB），
 * 统一走十进制换算：手机文件管理器、macOS、iOS 显示的都是这一套，
 * 之前全用 1024 会把同一个安装包显示成 621.6 KB，而不是系统里的 636.8 KB。
 */
public class SizeFmt {

    /** 文件体积：636818 → "636.8 KB"。小于 1 KB 时直接给字节数，避免 0.5 KB 这种没法用的值。 */
    public static String size(long bytes) {
        if (bytes < 1000) return bytes + " B";
        if (bytes < 1000L * 1000) return String.format(Locale.US, "%.1f KB", bytes / 1000.0);
        if (bytes < 1000L * 1000 * 1000) return String.format(Locale.US, "%.1f MB", bytes / (1000.0 * 1000));
        return String.format(Locale.US, "%.2f GB", bytes / (1000.0 * 1000 * 1000));
    }

    /** 传输速度：显示到 KB/s、MB/s，保留一位小数就够看。 */
    public static String speed(long bytesPerSecond) {
        if (bytesPerSecond <= 0) return "--";
        if (bytesPerSecond < 1000) return bytesPerSecond + " B/s";
        if (bytesPerSecond < 1000L * 1000) return String.format(Locale.US, "%.0f KB/s", bytesPerSecond / 1000.0);
        return String.format(Locale.US, "%.1f MB/s", bytesPerSecond / (1000.0 * 1000));
    }

    /** 日志页那种只要粗略数字的场景：不保留小数，省版面。 */
    public static String sizeShort(long bytes) {
        if (bytes < 1000) return bytes + " B";
        if (bytes < 1000L * 1000) return ((bytes + 500) / 1000) + " KB";
        return String.format(Locale.US, "%.1f MB", bytes / (1000.0 * 1000));
    }
}
