package org.watchsend;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import java.io.File;
import java.util.concurrent.CountDownLatch;

public class NotificationReceiver extends BroadcastReceiver {
    public static final String ACTION_ACCEPT = "org.watchsend.ACCEPT";
    public static final String ACTION_REJECT = "org.watchsend.REJECT";
    public static final String ACTION_CANCEL_TRANSFER = "org.watchsend.CANCEL_TRANSFER";
    /** 接收完成通知上的“打开”/“分享”（1.12.0）。 */
    public static final String ACTION_OPEN_RECEIVED = "org.watchsend.OPEN_RECEIVED";
    public static final String ACTION_SHARE_RECEIVED = "org.watchsend.SHARE_RECEIVED";

    public static CountDownLatch waitingLatch = null;
    public static boolean[] waitingResult = null;

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        // 传输通知上的"取消"：直接置位发送器，不依赖接收确认的等待闸门
        if (ACTION_CANCEL_TRANSFER.equals(action)) {
            org.watchsend.transfer.Uploader.cancelCurrent();
            return;
        }
        if (ACTION_OPEN_RECEIVED.equals(action) || ACTION_SHARE_RECEIVED.equals(action)) {
            handleOpenShare(context, intent, ACTION_SHARE_RECEIVED.equals(action));
            return;
        }

        if (waitingLatch == null || waitingResult == null) return;

        if (ACTION_ACCEPT.equals(action)) {
            waitingResult[0] = true;
            waitingLatch.countDown();
        } else if (ACTION_REJECT.equals(action)) {
            waitingResult[0] = false;
            waitingLatch.countDown();
        }
    }

    /**
     * 打开/分享刚收下的文件。
     *
     * 必须走 FileProvider：Android 7+ 把 file:// 交给别的应用会直接抛 FileUriExposedException，
     * 通知里点“打开”就会静默失败。
     */
    private void handleOpenShare(Context ctx, Intent intent, boolean share) {
        String path = intent.getStringExtra("path");
        if (path == null) return;
        File f = new File(path);
        if (!f.isFile()) return;
        Uri uri = org.watchsend.util.FileProviderEx.uriFor(ctx, f);
        String mime = org.watchsend.transfer.Uploader.guessMime(f.getName());
        if (!share) {
            // 打开走 util/MimeOpen：类型推断与「打不开就退通配」的兜底都在那一处
            // （对齐 LocalSend 上游 FileOpener.kt commit 033d975）
            if (!org.watchsend.util.MimeOpen.view(ctx, f)) {
                OldSendService.log("打开失败（可能没装能处理 " + mime + " 的应用）");
            }
            return;
        }
        try {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType(mime);
            i.putExtra(Intent.EXTRA_STREAM, uri);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                    | Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            ctx.startActivity(i);
        } catch (Throwable t) {
            OldSendService.log("分享失败（可能没装能处理 " + mime + " 的应用）: " + t);
        }
    }
}
