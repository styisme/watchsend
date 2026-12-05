package org.watchsend.util;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import java.io.File;

/**
 * 用系统查看器打开一个已落盘的文件。
 *
 * 对齐 LocalSend 上游 app/android/app/src/main/kotlin/org/localsend/localsend_app/FileOpener.kt
 * commit 033d975。上游的类型推断顺序是：
 *   扩展名表 → provider 上报类型（排除 application/octet-stream）→ "*\/*"
 *
 * 与上游的唯一差别（手表形态所迫，属变形移植）：
 * 上游直接 startActivity，失败就抛给 UI 层；手表上没装对应查看器的概率远高于桌面端，
 * 所以这里在第一次 startActivity 失败时，再用 "*\/*" 重试一次，
 * 都不行才返回 false 让调用方提示「无法打开」。语义与上游一致，只是把兜底提前到了打开动作上。
 */
public class MimeOpen {

    /** 推断这次打开会用的 MIME；无法判断时返回 "*\/*"。 */
    public static String resolveType(Context ctx, Uri uri, String pathOrName) {
        String byTable = MimeTypes.byExtension(pathOrName);
        if (byTable != null) return byTable;
        // 表里没有：问 provider（我们自己的 FileProviderEx 会走 MimeTypeMap，
        // 别家 provider 会读它自己的库）。octet-stream 一律视为「没答」，因为没人处理它。
        try {
            String reported = ctx.getContentResolver().getType(uri);
            if (reported != null && reported.length() > 0 && !MimeTypes.OCTET.equals(reported)) {
                return reported;
            }
        } catch (Exception ignored) {
            // provider 抛异常（已卸载/权限问题）不致命，继续走通配兜底
        }
        return MimeTypes.ANY;
    }

    public static boolean view(Context ctx, File f) {
        return view(ctx, f, null);
    }

    /**
     * @param typeOut 可选出参，长度 >= 1 时回填最终使用的 MIME（便于日志/提示定位到底试了哪种）
     * @return 是否成功把文件交给了某个应用
     */
    public static boolean view(Context ctx, File f, String[] typeOut) {
        if (ctx == null || f == null || !f.isFile()) return false;
        Uri uri;
        try {
            // Android 7+ 不允许把 file:// 交给别的应用，统一走 content:// FileProvider
            uri = SafeFileUri.uriFor(ctx, f);
        } catch (Exception e) {
            return false;
        }
        String type = resolveType(ctx, uri, f.getName());
        if (typeOut != null && typeOut.length > 0) typeOut[0] = type;
        if (startView(ctx, uri, type)) return true;
        // 表推断错、或该类型在本机没有处理者：改用通配让系统挑任意能打开的应用
        if (!MimeTypes.ANY.equals(type) && startView(ctx, uri, MimeTypes.ANY)) {
            if (typeOut != null && typeOut.length > 0) typeOut[0] = MimeTypes.ANY;
            return true;
        }
        return false;
    }

    private static boolean startView(Context ctx, Uri uri, String type) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(uri, type);
            SafeFileUri.grantRead(i);
            // 从通知/服务里调用时没有 Activity 栈，必须带 NEW_TASK；Activity 内调用加上也无害
            if (!(ctx instanceof Activity)) {
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            }
            ctx.startActivity(i);
            return true;
        } catch (Exception e) {
            // ActivityNotFoundException / SecurityException 都当「这条类型打不开」，交给调用方兜底
            return false;
        }
    }
}
