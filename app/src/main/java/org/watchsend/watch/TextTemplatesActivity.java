package org.watchsend.watch;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.watchsend.R;
import org.watchsend.util.I18nManager;
import org.watchsend.util.TextTemplates;
import org.watchsend.util.ThemeUtils;

import java.util.List;

/**
 * 常用短语管理（1.16.0）。
 *
 * 交互刻意做得极简：点条目=删除（带确认），底部一个「添加短语」按钮调系统输入页。
 * 手表上没有多选、拖拽、排序这些概念，条目最多 20 条，够用即可。
 */
public class TextTemplatesActivity extends Activity {

    private static final int RC_INPUT = 6101;
    private static final int RC_DELETE = 6102;

    private LinearLayout container;
    private int pendingDelete = -1;

    public static void show(Activity a) {
        a.startActivity(new Intent(a, TextTemplatesActivity.class));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        I18nManager.init(this);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.activity_watch_settings);
        org.watchsend.uikit.RtlSupport.apply(this);
        ThemeUtils.applyTheme(this);
        WatchUiUtils.applyEntryAnimation(this);

        boolean isDark = ThemeUtils.isDarkMode(this);
        View root = findViewById(R.id.settings_root);
        if (root != null) {
            root.setBackgroundColor(isDark ? 0xFF000000 : 0xFFF4F6F8);
            WatchUiUtils.applyRoundPadding(this, root);
            View header = findViewById(R.id.settings_header);
            if (header != null && WatchHardwareUtils.isRoundScreen(root)) header.setVisibility(View.GONE);
        }
        container = (LinearLayout) findViewById(R.id.settings_container);
        ScrollView scrollView = (ScrollView) findViewById(R.id.settings_scroll);
        if (scrollView != null && container != null) {
            WatchUiUtils.setupWheelScroll(scrollView, container);
            WatchHardwareUtils.bindRotaryEncoder(scrollView);
        }
        findViewById(R.id.btn_back).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        });
        render();
    }

    private void render() {
        container.removeAllViews();
        boolean isDark = ThemeUtils.isDarkMode(this);
        List<String> items = TextTemplates.list(this);

        if (items.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(I18nManager.get("tpl_empty"));
            empty.setTextSize(13);
            empty.setTextColor(isDark ? 0xFF999999 : 0xFF777777);
            empty.setPadding(dp(14), dp(12), dp(14), dp(12));
            empty.setGravity(org.watchsend.uikit.RtlSupport.startGravity());
            container.addView(empty);
        }
        for (int i = 0; i < items.size(); i++) {
            addRow(i, items.get(i), isDark);
        }

        Button add = new Button(this);
        add.setText("+ " + I18nManager.get("tpl_add"));
        add.setTextSize(15);
        add.setBackground(WatchUiUtils.getPillBackground(this));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(46));
        lp.topMargin = dp(12);
        lp.bottomMargin = dp(12);
        add.setLayoutParams(lp);
        add.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                org.watchsend.uikit.UikitFullInputActivity.show(TextTemplatesActivity.this,
                        I18nManager.get("tpl_add"), "", null, RC_INPUT);
            }
        });
        container.addView(add);
    }

    private void addRow(final int index, String text, boolean isDark) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(dp(14), dp(10), dp(14), dp(10));
        row.setBackground(WatchUiUtils.getPillBackground(this));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(6);
        row.setLayoutParams(lp);

        TextView t = new TextView(this);
        // 长文本截断展示，避免一条短语把整屏占满；完整内容点开后进发送流程才用得到
        String show = text.length() > 60 ? text.substring(0, 60) + "…" : text;
        t.setText(show);
        t.setTextSize(13);
        t.setTextColor(isDark ? 0xFFE0E0E0 : 0xFF1C1B1F);
        t.setGravity(org.watchsend.uikit.RtlSupport.startGravity());
        org.watchsend.uikit.TextFit.wrap(t, 3);
        row.addView(t);

        row.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                pendingDelete = index;
                org.watchsend.uikit.UikitFullConfirmActivity.show(TextTemplatesActivity.this,
                        I18nManager.get("tpl_manage"), I18nManager.get("delete_confirm"), RC_DELETE);
            }
        });
        container.addView(row);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == RC_INPUT && resultCode == RESULT_OK && data != null) {
            String text = data.getStringExtra(org.watchsend.uikit.UikitFullInputActivity.EXTRA_RESULT_TEXT);
            if (text != null && text.trim().length() > 0) {
                TextTemplates.add(this, text);
                render();
            }
            return;
        }
        if (requestCode == RC_DELETE && resultCode == RESULT_OK) {
            if (pendingDelete >= 0) TextTemplates.remove(this, pendingDelete);
            pendingDelete = -1;
            render();
        }
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }
}
