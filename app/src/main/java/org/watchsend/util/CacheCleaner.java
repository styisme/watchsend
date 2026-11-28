package org.watchsend.util;

import android.content.Context;

import java.io.File;

import org.watchsend.OldSendService;
import org.watchsend.transfer.ResendQueue;

/**
 * 缓存清理。
 *
 * 两处垃圾必须清：
 * ① `ImageCompressor` 把压缩结果写到 `getCacheDir()`，压缩过的图与原件同名（.jpg），
 *    发完就再也没人引用，几百张之后 cache 会占满；
 * ② `MainActivity.copyToCache` 把 content:// 选来的文件整份拷进 cache，
 *    系统虽然会按配额回收，但手表 cache 配额很小，回收不及时就会 ENOSPC。
 *
 * 只按“多久没被改过”删除，正在发送/续传的文件 mtime 是刚刚，不会被误删；
 * 待重发队列的文件已经复制到 `filesDir/resend/`，不受这里影响。
 */
public final class CacheCleaner {

    private static final long MAX_AGE_MS = 72L * 60 * 60 * 1000;
    /** 单个文件超过这个大小且不是今天写的，优先清掉（手表上 100MB 的临时文件就是事故）。 */
    private static final long BIG_FILE = 100L * 1024 * 1024;

    private CacheCleaner() {}

    public static void clean(Context ctx) {
        if (ctx == null) return;
        try { sweep(ctx.getCacheDir()); } catch (Throwable ignored) {}
        try {
            File ext = ctx.getExternalCacheDir();
            if (ext != null) sweep(ext);
        } catch (Throwable ignored) {}
        ResendQueue.pruneMissing(ctx);
    }

    private static void sweep(File dir) {
        if (dir == null || !dir.isDirectory()) return;
        File[] fs = dir.listFiles();
        if (fs == null) return;
        long now = System.currentTimeMillis();
        int removed = 0;
        long freed = 0;
        for (File f : fs) {
            if (f == null || f.isDirectory()) continue;
            long age = now - f.lastModified();
            boolean stale = age > MAX_AGE_MS;
            boolean bigAndOld = f.length() > BIG_FILE && age > 6L * 60 * 60 * 1000;
            if (!stale && !bigAndOld) continue;
            long len = f.length();
            if (f.delete()) { removed++; freed += len; }
        }
        if (removed > 0) {
            OldSendService.log("缓存清理: " + removed + " 个文件, "
                    + String.format(java.util.Locale.US, "%.1f MB", freed / 1024.0 / 1024));
        }
    }
}
