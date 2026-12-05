package org.watchsend.util;

import java.util.HashMap;
import java.util.Locale;

/**
 * 扩展名 → MIME 类型映射表。
 *
 * 对齐 LocalSend 上游 app/android/app/src/main/kotlin/org/localsend/localsend_app/FileOpener.kt
 * commit 033d975（"fix(android): can't open files with unrecognized extensions"）。
 *
 * 上游这条修复的结论是：**扩展名表必须优先于系统 provider 上报的类型**。
 * 因为 provider 会把 .conf / .json 之类统一报成 application/octet-stream，
 * 而几乎没有应用注册处理 octet-stream，点「打开」必然落到「没有可用应用」。
 * 所以推断顺序是：本表 → provider 上报类型（且排除 octet-stream）→ "*\/*"。
 *
 * 本表逐个照抄上游 FileOpener.kt 的 when 分支，不做本地改写：
 * 发送侧上送的 fileType 与接收侧打开时用的类型必须一致，否则对方按 fileType
 * 判断出来的图标/动作会和我们自己的打开行为对不上。
 */
public class MimeTypes {

    /** 未知类型的兜底：协议侧（fileType）用它，打开时不会直接用它。 */
    public static final String OCTET = "application/octet-stream";

    /** 系统「任意类型」通配，作为打开文件的最后一级兜底。 */
    public static final String ANY = "*/*";

    private static final HashMap<String, String> MAP = new HashMap<String, String>();

    static {
        MAP.put("3gp", "video/3gpp");
        MAP.put("torrent", "application/x-bittorrent");
        MAP.put("kml", "application/vnd.google-earth.kml+xml");
        MAP.put("gpx", "application/gpx+xml");
        MAP.put("apk", "application/vnd.android.package-archive");
        MAP.put("asf", "video/x-ms-asf");
        MAP.put("avi", "video/x-msvideo");
        MAP.put("bin", OCTET);
        MAP.put("class", OCTET);
        MAP.put("exe", OCTET);
        MAP.put("bmp", "image/bmp");
        MAP.put("c", "text/plain");
        MAP.put("conf", "text/plain");
        MAP.put("cpp", "text/plain");
        MAP.put("doc", "application/msword");
        MAP.put("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document");
        MAP.put("xls", "application/vnd.ms-excel");
        MAP.put("csv", "application/vnd.ms-excel");
        MAP.put("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        MAP.put("gif", "image/gif");
        MAP.put("gtar", "application/x-gtar");
        MAP.put("gz", "application/x-gzip");
        MAP.put("h", "text/plain");
        MAP.put("htm", "text/html");
        MAP.put("html", "text/html");
        MAP.put("jar", "application/java-archive");
        MAP.put("java", "text/plain");
        MAP.put("jpeg", "image/jpeg");
        MAP.put("jpg", "image/jpeg");
        MAP.put("js", "application/x-javascript");
        MAP.put("log", "text/plain");
        MAP.put("m3u", "audio/x-mpegurl");
        MAP.put("m4a", "audio/mp4a-latm");
        MAP.put("m4b", "audio/mp4a-latm");
        MAP.put("m4p", "audio/mp4a-latm");
        MAP.put("m4u", "video/vnd.mpegurl");
        MAP.put("m4v", "video/x-m4v");
        MAP.put("mov", "video/quicktime");
        MAP.put("mp2", "audio/x-mpeg");
        MAP.put("mp3", "audio/x-mpeg");
        MAP.put("mp4", "video/mp4");
        MAP.put("mpc", "application/vnd.mpohun.certificate");
        MAP.put("mpe", "video/mpeg");
        MAP.put("mpeg", "video/mpeg");
        MAP.put("mpg", "video/mpeg");
        MAP.put("mpg4", "video/mp4");
        MAP.put("mpga", "audio/mpeg");
        MAP.put("msg", "application/vnd.ms-outlook");
        MAP.put("ogg", "audio/ogg");
        MAP.put("pdf", "application/pdf");
        MAP.put("png", "image/png");
        MAP.put("pps", "application/vnd.ms-powerpoint");
        MAP.put("ppt", "application/vnd.ms-powerpoint");
        MAP.put("pptx", "application/vnd.openxmlformats-officedocument.presentationml.presentation");
        MAP.put("prop", "text/plain");
        MAP.put("rc", "text/plain");
        MAP.put("rmvb", "audio/x-pn-realaudio");
        MAP.put("rtf", "application/rtf");
        MAP.put("sh", "text/plain");
        MAP.put("tar", "application/x-tar");
        MAP.put("tgz", "application/x-compressed");
        MAP.put("txt", "text/plain");
        MAP.put("wav", "audio/x-wav");
        MAP.put("wma", "audio/x-ms-wma");
        MAP.put("wmv", "audio/x-ms-wmv");
        MAP.put("wps", "application/vnd.ms-works");
        MAP.put("xml", "text/plain");
        MAP.put("z", "application/x-compress");
        MAP.put("zip", "application/x-zip-compressed");
        // 上游表里没有、但手表上常收到的几种，补上后仍属"表优先"的同一策略
        MAP.put("webp", "image/webp");
        MAP.put("md", "text/plain");
        MAP.put("json", "application/json");
        MAP.put("opus", "audio/opus");
        MAP.put("flac", "audio/flac");
        MAP.put("mkv", "video/x-matroska");
        MAP.put("webm", "video/webm");
        MAP.put("epub", "application/epub+zip");
    }

    private MimeTypes() {
    }

    /**
     * 按文件名推断 MIME；命中返回类型，未命中返回 null。
     *
     * 返回 null 而不是 octet-stream，是刻意的：调用方需要区分「表里有」和「表里没有」，
     * 后者要再问 provider，最后才兜通配。上游 getFileType() 改返回 String? 也是这个道理。
     */
    public static String byExtension(String pathOrName) {
        if (pathOrName == null) return null;
        String name = pathOrName;
        // 传入的可能是完整路径，先把目录部分切掉，避免目录名里的点被当成扩展名
        int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        if (slash >= 0) name = name.substring(slash + 1);
        int dot = name.lastIndexOf('.');
        if (dot < 0 || dot == name.length() - 1) return null;
        return MAP.get(name.substring(dot + 1).toLowerCase(Locale.ROOT));
    }
}
