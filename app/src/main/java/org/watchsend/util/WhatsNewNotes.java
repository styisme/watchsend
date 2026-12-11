package org.watchsend.util;

import android.content.Context;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

/**
 * 更新说明的内嵌文案源（1.22.9）。
 *
 * 为什么不用现成的 CHANGELOG.md：那份文件只进仓库、不打进 APK，几百行里挑当前版本
 * 还要现场解析 Markdown；手表端只需要「本次更新最值得说的两三条」，所以单独维护
 * 一份很小的 assets/whatsnew.txt，由发版流程在每次发版时追加一行。
 *
 * 文件格式（一行一条，制表符分段）：
 *   版本号 \t 要点1 ;; 要点2 ;; 要点3
 * 解析容错：空行、缺列、缺版本、文件不存在一律跳过，读不到就当作「没有说明」，
 * 不抛异常——提示条本身是锦上添花的功能，不能因为它让主界面启动失败。
 */
public final class WhatsNewNotes {

    private static final String ASSET = "whatsnew.txt";

    private WhatsNewNotes() {}

    /**
     * 该版本的更新说明正文（已排版成逐行 "• " 列表）；没有则返回 null。
     */
    public static String body(Context c, String version) {
        if (c == null || version == null) return null;
        String raw = readAsset(c);
        if (raw == null) return null;
        String[] lines = raw.split("\n");
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.length() == 0 || line.startsWith("#")) continue;
            int tab = line.indexOf('\t');
            if (tab <= 0) continue;
            String ver = line.substring(0, tab).trim();
            if (!version.equals(ver)) continue;
            String rest = line.substring(tab + 1).trim();
            if (rest.length() == 0) return null;
            String[] bullets = rest.split(";;");
            StringBuilder sb = new StringBuilder();
            for (int j = 0; j < bullets.length; j++) {
                String b = bullets[j].trim();
                if (b.length() == 0) continue;
                if (sb.length() > 0) sb.append('\n');
                sb.append("\u2022 ").append(b);
            }
            return sb.length() == 0 ? null : sb.toString();
        }
        return null;
    }

    private static String readAsset(Context c) {
        InputStream in = null;
        try {
            in = c.getAssets().open(ASSET);
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            return new String(bos.toByteArray(), "UTF-8");
        } catch (Exception e) {
            // 资源缺失/编码异常都按「没有说明」处理，不影响主界面
            return null;
        } finally {
            if (in != null) {
                try { in.close(); } catch (Exception ignored) {}
            }
        }
    }
}
