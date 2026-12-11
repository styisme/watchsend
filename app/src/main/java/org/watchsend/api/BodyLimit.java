package org.watchsend.api;

import java.io.ByteArrayOutputStream;

import org.watchsend.http.HttpRequest;

/**
 * 请求体大小上限（对齐 LocalSend 上游 packages/core/src/http/server/common/collect_to_json.rs
 * commit d73532df「fix: limit the size of JSON request bodies in the HTTP server」，v2.rs / v3.rs
 * commit e81861cb 中 register 用 SMALL_JSON_BODY_LIMIT、prepare-upload 用 PREPARE_UPLOAD_BODY_LIMIT，
 * internal.rs 的 show 用 SHOW_BODY_LIMIT，超限一律 413 Payload Too Large）。
 *
 * 为什么必须在「读之前」卡：{@code HttpRequest.parse} 只把 Content-Length 记到字段里，真正分配内存
 * 发生在读取时。不设上限的话，同一网段里任何人都能声明一个 2GB 的 Content-Length 让进程 OOM——
 * 手表堆比桌面小得多，这个攻击面比上游更要紧。所以两种情形都拦：
 *   1) 声明了 Content-Length 且已超限 → 连 body 都不读，直接抛 TooLarge（由 handler 回 413）；
 *   2) chunked（Content-Length 为 -1）→ 边读边累计，一旦超限立刻停止读取，不继续吞内存。
 */
public final class BodyLimit {
    /** register / info 这类只带几个短字段的请求；与上游 SMALL_JSON_BODY_LIMIT 同为 64KB。 */
    public static final int SMALL = 64 * 1024;
    /** prepare-upload：随文件条数增长（每条约几百字节），文本消息还会内联成 preview；与上游一样给 64MB。 */
    public static final int PREPARE_UPLOAD = 64 * 1024 * 1024;
    /** v1 show：v1 时代会带启动参数（可能上千个路径），与上游 SHOW_BODY_LIMIT 同为 16MB。 */
    public static final int SHOW = 16 * 1024 * 1024;
    /** 网页端 /web/text 这类本机自用 JSON，浏览器不会发大包，按 SMALL 收紧即可。 */
    public static final int WEB_JSON = 64 * 1024;
    /** 兜底默认：未显式指定时沿用 prepare-upload 的宽松值，避免误伤未知调用点。 */
    public static final int DEFAULT = PREPARE_UPLOAD;

    private BodyLimit() {
    }

    /** 请求体超限。用异常而非返回值穿透：handler 本来就有 try/catch，不必逐层改签名。 */
    public static class TooLarge extends Exception {
        public final int limit;

        public TooLarge(int limit) {
            super("body over " + limit + " bytes");
            this.limit = limit;
        }
    }

    /**
     * 读出请求体全文，超过 {@code limit} 抛 TooLarge。
     * 正常路径返回 UTF-8 字符串（与原 RegisterHandler.readAll 行为一致）。
     */
    public static String read(HttpRequest req, int limit) throws Exception {
        if (!req.chunked) {
            if (req.contentLength <= 0) return "";
            // 先看声明长度：超限就一个字节都不读，省得为敌意请求分配缓冲
            if (req.contentLength > limit) throw new TooLarge(limit);
            byte[] buf = new byte[(int) req.contentLength];
            int off = 0;
            while (off < buf.length) {
                int n = req.body.read(buf, off, buf.length - off);
                if (n < 0) break;
                off += n;
            }
            return new String(buf, 0, off, "UTF-8");
        }
        // chunked：分块解码已在 HttpRequest.parse 里完成，这里没有长度可看，只能边读边数
        ByteArrayOutputStream bo = new ByteArrayOutputStream(8192);
        byte[] buf = new byte[16384];
        int total = 0;
        while (true) {
            int n = req.body.read(buf, 0, buf.length);
            if (n < 0) break;
            total += n;
            if (total > limit) throw new TooLarge(limit);
            bo.write(buf, 0, n);
        }
        return new String(bo.toByteArray(), "UTF-8");
    }
}
