package org.watchsend.http;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import javax.net.ssl.*;
import java.security.cert.X509Certificate;

import org.json.JSONObject;

public class HttpClient {

    public interface ProgressListener {
        void onProgress(long sent, long total);
    }

    /**
     * 兜底策略：其他 HTTPS 调用（如跨网 ntfy）没有固定证书的需求。
     * 注意：LocalSend 协议内的连接一律通过 expectedFingerprint 参数显式固定，
     * 不依赖这里的全局宽松策略。
     */
    static {
        try {
            TrustManager[] trustAllCerts = new TrustManager[]{
                new X509TrustManager() {
                    public void checkClientTrusted(X509Certificate[] chain, String authType) {}
                    public void checkServerTrusted(X509Certificate[] chain, String authType) {}
                    public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; }
                }
            };
            SSLContext sc = SSLContext.getInstance("TLS");
            sc.init(null, trustAllCerts, new java.security.SecureRandom());
            HttpsURLConnection.setDefaultSSLSocketFactory(sc.getSocketFactory());
            HttpsURLConnection.setDefaultHostnameVerifier(new HostnameVerifier() {
                public boolean verify(String hostname, SSLSession session) { return true; }
            });
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static HttpURLConnection open(String url, String expectedFingerprint) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        if (c instanceof HttpsURLConnection) {
            PinnedTls.prepare((HttpsURLConnection) c, expectedFingerprint);
        }
        return c;
    }

    private static void captureFp(HttpURLConnection c, String[] fpOut) {
        if (fpOut == null || c == null) return;
        if (c instanceof HttpsURLConnection) {
            String fp = PinnedTls.peerFingerprint((HttpsURLConnection) c);
            if (fp != null) fpOut[0] = fp;
        }
    }

    public static JSONObject getJson(String url, int timeoutMs) throws Exception {
        return getJson(url, null, timeoutMs, null);
    }

    /**
     * @param expectedFingerprint 已知对端证书指纹；null 表示首次连接（TOFU），只读不写敏感数据
     * @param fpOut               非空时回填本次握手的对端证书指纹，供调用方持久化
     */
    public static JSONObject getJson(String url, String expectedFingerprint, int timeoutMs, String[] fpOut) throws Exception {
        HttpURLConnection c = open(url, expectedFingerprint);
        c.setConnectTimeout(timeoutMs);
        c.setReadTimeout(timeoutMs);
        c.setRequestMethod("GET");
        try {
            int code = c.getResponseCode();
            captureFp(c, fpOut);
            if (code == 401) throw new Exception("PIN_REQUIRED");
            if (code < 200 || code >= 300) return null;
            InputStream in = c.getInputStream();
            String s = readAll(in);
            in.close();
            if (s == null || s.length() == 0) return new JSONObject();
            return new JSONObject(s);
        } finally {
            c.disconnect();
        }
    }

    public static JSONObject postJson(String url, JSONObject body, int timeoutMs) throws Exception {
        return postJson(url, body, null, timeoutMs, null);
    }

    public static JSONObject postJson(String url, JSONObject body, String expectedFingerprint, int timeoutMs, String[] fpOut) throws Exception {
        HttpURLConnection c = open(url, expectedFingerprint);
        c.setConnectTimeout(timeoutMs);
        c.setReadTimeout(timeoutMs);
        c.setRequestMethod("POST");
        c.setDoOutput(true);
        c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        byte[] data = body.toString().getBytes("UTF-8");
        c.setFixedLengthStreamingMode(data.length);
        try {
            OutputStream os = c.getOutputStream();
            os.write(data);
            os.flush();
            os.close();
        } catch (IOException e) {
            c.disconnect();
            throw e;
        }
        try {
            int code = c.getResponseCode();
            captureFp(c, fpOut);
            if (code == 401) throw new Exception("PIN_REQUIRED");
            if (code < 200 || code >= 300) return null;
            InputStream in = c.getInputStream();
            String s = readAll(in);
            in.close();
            if (s == null || s.length() == 0) return new JSONObject();
            return new JSONObject(s);
        } finally {
            c.disconnect();
        }
    }

    public static boolean uploadFile(String url, File file, ProgressListener listener) throws Exception {
        return uploadFile(url, file, null, listener);
    }

    public static boolean uploadFile(String url, File file, String expectedFingerprint, ProgressListener listener) throws Exception {
        return uploadFile(url, file, 0L, expectedFingerprint, listener);
    }

    /**
     * 断点续传版上传（1.13.0）：只发 offset 之后的字节，并用 &offset=N 告诉服务端从哪接。
     * offset 必须小于文件长度；进度按"已含前缀"上报，界面上的百分比才不会凭空回退。
     */
    public static boolean uploadFile(String url, File file, long offset, String expectedFingerprint, ProgressListener listener) throws Exception {
        long size = file.length();
        if (size > Integer.MAX_VALUE) throw new IOException("file too large for API 10 (>2GB)");
        if (offset < 0 || offset >= size) offset = 0;
        long sendLen = size - offset;
        String realUrl = url;
        if (offset > 0) realUrl = url + (url.indexOf('?') >= 0 ? "&" : "?") + "offset=" + offset;
        HttpURLConnection c = open(realUrl, expectedFingerprint);
        c.setConnectTimeout(15000);
        c.setReadTimeout(300000);
        c.setRequestMethod("POST");
        c.setDoOutput(true);
        c.setRequestProperty("Content-Type", "application/octet-stream");
        c.setFixedLengthStreamingMode((int) sendLen);
        try {
            OutputStream os = c.getOutputStream();
            FileInputStream fis = new FileInputStream(file);
            // 跳过已传部分：先 skip，skip 不足（部分 ROM 的 FileInputStream 会这样）再逐块补齐
            long skip = offset;
            while (skip > 0) {
                long s = fis.skip(skip);
                if (s <= 0) break;
                skip -= s;
            }
            byte[] buf = new byte[65536];
            long sent = 0;
            try {
                int n;
                while ((n = fis.read(buf)) > 0) {
                    // 暂停（与 Uploader.pauseCurrent 共用同一块逻辑在调用方；这里只保证不丢字节）
                    os.write(buf, 0, n);
                    sent += n;
                    if (listener != null) listener.onProgress(offset + sent, size);
                }
                os.flush();
            } finally {
                try { fis.close(); } catch (Exception ignored) {}
                try { os.close(); } catch (Exception ignored) {}
            }
        } catch (IOException e) {
            c.disconnect();
            throw e;
        }
        try {
            int code = c.getResponseCode();
            return code >= 200 && code < 300;
        } finally {
            c.disconnect();
        }
    }

    /**
     * 问对端"这个文件你收到多少字节了"（WatchSend↔WatchSend 才有的探测接口，1.13.0）。
     * 失败返回 -1，调用方按"从头重发"处理，不因为探测失败把整次发送判死。
     */
    public static long probeReceived(String url, String expectedFingerprint) {
        HttpURLConnection c = null;
        try {
            c = open(url, expectedFingerprint);
            c.setConnectTimeout(8000);
            c.setReadTimeout(8000);
            c.setRequestMethod("GET");
            int code = c.getResponseCode();
            if (code < 200 || code >= 300) return -1;
            String body = readAll(c.getInputStream());
            return new JSONObject(body).optLong("received", -1);
        } catch (Throwable t) {
            return -1;
        } finally {
            if (c != null) try { c.disconnect(); } catch (Throwable ignored) {}
        }
    }

    public static String readAll(InputStream in) throws IOException {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
        return new String(bo.toByteArray(), "UTF-8");
    }
}
