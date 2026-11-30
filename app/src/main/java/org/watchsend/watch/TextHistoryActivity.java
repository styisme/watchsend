package org.watchsend.watch;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;
import org.watchsend.util.ThemeUtils;
import org.watchsend.uikit.UikitFullConfirmActivity;
import org.watchsend.util.I18nManager;
import org.watchsend.util.TextHistory;

import java.util.List;

/**
 * 文本发送历史（1.15.0，开关 text_history 默认开）。
 *
 * 手表上打一行字要按半天，发完就没了等于每次重新来过。
 * 这页把最近 20 条列出来：点一条复制到剪贴板（接着按发送走原流程），长按删这条，底部清空。
 * 不做"点一条直接发" —— 发送要选设备，还得知道发给谁，放在这页里会让一次误触变成一次误发。
 */
public class TextHistoryActivity extends Activity {

    private static final int RC_DELETE = 6090;
    private static final int RC_CLEAR = 6091;

    private LinearLayout container;
    private TextView tvEmpty;
    private int pendingIndex = -1;

    public static void show(Activity a) {
        a.startActivity(new Intent(a, TextHistoryActivity.class));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        I18nManager.init(this);
        boolean isDark = ThemeUtils.isDarkMode(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(8), dp(8), dp(8), dp(8));
        root.setBackgroundColor(isDark ? 0xFF101010 : 0xFFF7F7F7);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(10), dp(6), dp(10), dp(12));

        TextView tvTitle = new TextView(this);
        tvTitle.setText(I18nManager.get("text_history"));
        tvTitle.setTextSize(16);
        tvTitle.setTypeface(null, Typeface.BOLD);
        tvTitle.setTextColor(isDark ? 0xFFE0E0E0 : 0xFF1C1B1F);
        tvTitle.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        header.addView(tvTitle);

        Button btnClose = new Button(this);
        btnClose.setText(I18nManager.get("close"));
        btnClose.setTextSize(12);
        btnClose.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        });
        header.addView(btnClose);
        root.addView(header);

        ScrollView sv = new ScrollView(this);
        container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        sv.addView(container);
        sv.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        root.addView(sv);

        tvEmpty = new TextView(this);
        tvEmpty.setText(I18nManager.get("text_history_empty"));
        tvEmpty.setTextSize(13);
        tvEmpty.setTextColor(isDark ? 0xFF999999 : 0xFF666666);
        tvEmpty.setGravity(Gravity.CENTER);
        tvEmpty.setPadding(0, dp(24), 0, 0);
        container.addView(tvEmpty);

        setContentView(root);
        render();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (container != null) render();
    }

    private void render() {
        if (container == null) return;
        container.removeAllViews();
        boolean isDark = ThemeUtils.isDarkMode(this);
        JSONArray arr = TextHistory.list(this);
        if (arr.length() == 0) {
            container.addView(tvEmpty);
            return;
        }
        for (int i = 0; i < arr.length(); i++) {
            final JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            final int index = i;
            final String text = o.optString("text", "");
            container.addView(buildRow(text, o.optLong("ts", 0), index, isDark));
        }
        // 清空按钮固定放底部，和列表一起滚也行，但固定更符合"危险操作不随手点"
        Button clear = new Button(this);
        clear.setText(I18nManager.get("clear_all"));
        clear.setTextSize(13);
        clear.setLayoutParams(margins(dp(4)));
        clear.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                UikitFullConfirmActivity.show(TextHistoryActivity.this,
                        I18nManager.get("clear_all"), I18nManager.get("text_history_clear_confirm"), RC_CLEAR);
            }
        });
        container.addView(clear);
    }

    private View buildRow(final String text, long ts, final int index, boolean isDark) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(dp(12), dp(9), dp(12), dp(9));
        row.setBackground(WatchUiUtils.getPillBackground(this));
        row.setLayoutParams(margins(dp(4)));

        TextView tv = new TextView(this);
        tv.setText(text.replace('\n', ' '));
        tv.setTextSize(13);
        tv.setTextColor(isDark ? 0xFFE0E0E0 : 0xFF1C1B1F);
        org.watchsend.uikit.TextFit.wrap(tv, 3);
        tv.setGravity(org.watchsend.uikit.RtlSupport.startGravity());
        row.addView(tv);

        TextView meta = new TextView(this);
        meta.setText(ts > 0 ? new java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.US)
                .format(new java.util.Date(ts)) : "");
        meta.setTextSize(10);
        meta.setTextColor(isDark ? 0xFF888888 : 0xFF888888);
        meta.setPadding(0, dp(2), 0, 0);
        row.addView(meta);

        row.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                    if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("WatchSend", text));
                    Toast.makeText(TextHistoryActivity.this,
                            I18nManager.get("copied"), Toast.LENGTH_SHORT).show();
                } catch (Throwable ignored) {}
            }
        });
        row.setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View v) {
                pendingIndex = index;
                UikitFullConfirmActivity.show(TextHistoryActivity.this,
                        I18nManager.get("delete"), I18nManager.get("text_history_delete_confirm"), RC_DELETE);
                return true;
            }
        });
        return row;
    }

    private LinearLayout.LayoutParams margins(int dp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp;
        return lp;
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK) return;
        if (requestCode == RC_DELETE) {
            if (pendingIndex >= 0) TextHistory.removeAt(this, pendingIndex);
            pendingIndex = -1;
            render();
        } else if (requestCode == RC_CLEAR) {
            TextHistory.clear(this);
            render();
        }
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }
}
