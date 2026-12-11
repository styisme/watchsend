package org.watchsend.http;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public class HttpResponse {
    public int status = 200;
    public String contentType = "application/json; charset=utf-8";
    public byte[] body = new byte[0];
    public InputStream stream = null;
    public long contentLength = -1;
    public Map<String, String> headers = new HashMap<String, String>();

    public static HttpResponse json(String s) {
        HttpResponse r = new HttpResponse();
        try { r.body = s.getBytes("UTF-8"); } catch (Exception e) {}
        return r;
    }

    public static HttpResponse status(int code) {
        HttpResponse r = new HttpResponse();
        r.status = code;
        return r;
    }

    public void writeTo(OutputStream out) throws IOException {
        out.write(("HTTP/1.1 " + status + " " + reasonOf(status) + "\r\n").getBytes("UTF-8"));
        out.write(("Content-Type: " + contentType + "\r\n").getBytes("UTF-8"));
        if (contentLength >= 0) {
            out.write(("Content-Length: " + contentLength + "\r\n").getBytes("UTF-8"));
        } else {
            out.write(("Content-Length: " + body.length + "\r\n").getBytes("UTF-8"));
        }
        Iterator<Map.Entry<String, String>> it = headers.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, String> e = it.next();
            out.write((e.getKey() + ": " + e.getValue() + "\r\n").getBytes("UTF-8"));
        }
        out.write("Connection: close\r\n\r\n".getBytes("UTF-8"));
        
        if (stream != null) {
            byte[] buf = new byte[65536];
            int n;
            try {
                while ((n = stream.read(buf)) > 0) out.write(buf, 0, n);
            } finally { stream.close(); }
        } else {
            out.write(body);
        }
    }

    private static String reasonOf(int status) {
        if (status == 200) return "OK";
        if (status == 204) return "No Content";
        if (status == 206) return "Partial Content";
        if (status == 400) return "Bad Request";
        // 1.22.10：请求体超过上限（对齐上游 collect_to_json.rs commit d73532df 的 413 语义）
        if (status == 413) return "Payload Too Large";
        if (status == 403) return "Forbidden";
        if (status == 404) return "Not Found";
        if (status == 405) return "Method Not Allowed";
        if (status == 416) return "Range Not Satisfiable";
        if (status == 500) return "Internal Server Error";
        if (status == 501) return "Not Implemented";
        if (status == 503) return "Service Unavailable";
        if (status == 507) return "Insufficient Storage";
        return "Unknown";
    }
}
