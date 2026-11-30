package org.watchsend.util;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * 文本发送历史（1.15.0，开关 text_history 默认开）。
 *
 * 手表上打字很痛苦，剪贴板发完就没了等于每次都要重新复制一遍。
 * 这里只留最近 20 条、单条最多 500 字符，全存在本地偏好里（不上传、不外发），
 * 清空入口在列表底部，开关关掉后不再记录也不显示。
 */
public final class TextHistory {

    private static final String KEY = "text_history";
    private static final int MAX = 20;
    private static final int MAX_LEN = 500;

    private TextHistory() {}

    private static SharedPreferences prefs(Context c) {
        return c == null ? null : c.getSharedPreferences("oldsend", Context.MODE_PRIVATE);
    }

    public static boolean enabled(Context c) {
        SharedPreferences p = prefs(c);
        return p != null && p.getBoolean("text_history", true);
    }

    /** 记录一条；同样的文本连续出现只更新时间，不重复占位。 */
    public static void add(Context c, String text) {
        if (c == null || text == null) return;
        if (!enabled(c)) return;
        String t = text.trim();
        if (t.length() == 0) return;
        if (t.length() > MAX_LEN) t = t.substring(0, MAX_LEN);
        try {
            JSONArray arr = raw(c);
            // 已有相同内容：提到最前
            JSONArray next = new JSONArray();
            next.put(item(t, System.currentTimeMillis()));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                if (t.equals(o.optString("text", ""))) continue;
                next.put(o);
                if (next.length() >= MAX) break;
            }
            prefs(c).edit().putString(KEY, next.toString()).commit();
        } catch (Throwable ignored) {}
    }

    public static JSONArray list(Context c) {
        JSONArray arr = raw(c);
        JSONArray out = new JSONArray();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null) out.put(o);
        }
        return out;
    }

    public static int count(Context c) {
        return list(c).length();
    }

    public static void removeAt(Context c, int index) {
        try {
            JSONArray arr = raw(c);
            JSONArray next = new JSONArray();
            for (int i = 0; i < arr.length(); i++) {
                if (i != index) next.put(arr.get(i));
            }
            prefs(c).edit().putString(KEY, next.toString()).commit();
        } catch (Throwable ignored) {}
    }

    public static void clear(Context c) {
        if (c == null) return;
        prefs(c).edit().remove(KEY).commit();
    }

    private static JSONArray raw(Context c) {
        SharedPreferences p = prefs(c);
        if (p == null) return new JSONArray();
        try {
            String s = p.getString(KEY, "");
            if (s == null || s.length() == 0) return new JSONArray();
            JSONArray arr = new JSONArray(s);
            return arr == null ? new JSONArray() : arr;
        } catch (Throwable t) {
            return new JSONArray();
        }
    }

    private static JSONObject item(String text, long ts) {
        JSONObject o = new JSONObject();
        try {
            o.put("text", text);
            o.put("ts", ts);
        } catch (Throwable ignored) {}
        return o;
    }
}
