package org.watchsend.util;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.List;

/**
 * 常用短语模板（1.16.0）。
 *
 * 和 TextHistory 的区别：历史记的是「发过的」，模板存的是「常发的」——
 * Wi-Fi 密码、地址、配对说明这类每次都要重打的文本，在手表小键盘上敲一遍很痛苦。
 * 存本地 SharedPreferences（JSON 数组），不上传、不联网；最多 20 条，每条 300 字。
 */
public final class TextTemplates {

    private static final String PREF = "oldsend";
    private static final String KEY = "text_templates";
    private static final int MAX_ITEMS = 20;
    private static final int MAX_LEN = 300;

    private TextTemplates() {}

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    /** 读取全部短语，最近添加的在前。解析失败一律当空列表处理，不让坏数据拖垮发送页。 */
    public static List<String> list(Context c) {
        List<String> out = new ArrayList<String>();
        if (c == null) return out;
        try {
            String raw = prefs(c).getString(KEY, "[]");
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length() && out.size() < MAX_ITEMS; i++) {
                String s = arr.optString(i, null);
                if (s != null && s.length() > 0) out.add(s);
            }
        } catch (Throwable ignored) {}
        return out;
    }

    /** 新增一条：去首尾空白、去重、置顶，超出上限时丢掉最旧的一条。 */
    public static void add(Context c, String text) {
        if (c == null || text == null) return;
        String t = text.trim();
        if (t.length() == 0) return;
        if (t.length() > MAX_LEN) t = t.substring(0, MAX_LEN);
        List<String> items = list(c);
        items.remove(t);              // 已存在则先摘掉，再插到首位（去重 + 置顶）
        items.add(0, t);
        while (items.size() > MAX_ITEMS) items.remove(items.size() - 1);
        save(c, items);
    }

    public static void remove(Context c, int index) {
        List<String> items = list(c);
        if (index < 0 || index >= items.size()) return;
        items.remove(index);
        save(c, items);
    }

    public static void clear(Context c) {
        save(c, new ArrayList<String>());
    }

    private static void save(Context c, List<String> items) {
        try {
            JSONArray arr = new JSONArray();
            for (String s : items) arr.put(s);
            prefs(c).edit().putString(KEY, arr.toString()).commit();
        } catch (Throwable ignored) {}
    }
}
