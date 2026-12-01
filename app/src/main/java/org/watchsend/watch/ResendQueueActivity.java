package org.watchsend.watch;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.watchsend.R;
import org.watchsend.transfer.ResendQueue;
import org.watchsend.util.I18nManager;
import org.watchsend.util.ThemeUtils;

import java.io.File;
import java.util.List;

/**
 * 待重发队列可视化（1.14.0）。
 *
 * 1.12.0 起有重发队列，但入口只是主页一句"有 N 个待重发"，重发完第一条就看不到剩下的。
 * 这里把队列摊开：每条一个设备、列出文件数与总大小，点一下重发这条，长按删掉，底部清空。
 */
public class ResendQueueActivity extends Activity {

    private static final int RC_DELETE = 6060;
    private static final int RC_CLEAR = 6061;

    private LinearLayout container;
    private int pendingIndex = -1;
    private boolean clearingAll;

    public static void show(Activity a) {
        a.startActivity(new Intent(a, ResendQueueActivity.class));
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

    @Override
    protected void onResume() {
        super.onResume();
        if (container != null) render();
    }

    private void render() {
        container.removeAllViews();
        boolean isDark = ThemeUtils.isDarkMode(this);
        List<ResendQueue.Entry> entries = ResendQueue.list(this);

        TextView title = new TextView(this);
        title.setText(I18nManager.get("resend_queue") + " · " + ResendQueue.count(this));
        title.setTextSize(13);
        title.setTextColor(isDark ? 0xFFAAAAAA : 0xFF666666);
        title.setGravity(org.watchsend.uikit.RtlSupport.startGravity());
        title.setPadding(dp(12), dp(10), dp(12), dp(6));
        container.addView(title);

        if (entries.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(I18nManager.get("resend_empty"));
            empty.setTextSize(14);
            empty.setTextColor(isDark ? 0xFF888888 : 0xFF999999);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(16), dp(28), dp(16), dp(28));
            container.addView(empty);
            return;
        }

        for (int i = 0; i < entries.size(); i++) {
            container.addView(buildRow(entries.get(i), i, isDark));
        }

        Button clear = new Button(this);
        clear.setText(I18nManager.get("clear_all"));
        clear.setTextSize(15);
        clear.setTextColor(0xFFD32F2F);
        clear.setBackground(WatchUiUtils.getPillBackground(this));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(46));
        lp.topMargin = dp(12);
        lp.bottomMargin = dp(12);
        clear.setLayoutParams(lp);
        clear.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                WatchHardwareUtils.vibrate(ResendQueueActivity.this, WatchHardwareUtils.HAPTIC_LIGHT);
                clearingAll = true;
                org.watchsend.uikit.UikitFullConfirmActivity.show(ResendQueueActivity.this,
                        I18nManager.get("clear_all"), I18nManager.get("clear_all_confirm"), RC_CLEAR);
            }
        });
        container.addView(clear);
    }

    private View buildRow(final ResendQueue.Entry e, final int index, boolean isDark) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(dp(14), dp(10), dp(14), dp(10));
        row.setBackground(WatchUiUtils.getPillBackground(this));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        row.setLayoutParams(lp);

        TextView name = new TextView(this);
        name.setText(e.device != null && e.device.alias != null ? e.device.alias : "?");
        name.setTextSize(15);
        name.setTypeface(null, android.graphics.Typeface.BOLD);
        name.setTextColor(isDark ? 0xFFE0E0E0 : 0xFF1C1B1F);
        org.watchsend.uikit.TextFit.wrap(name, 1);
        name.setGravity(org.watchsend.uikit.RtlSupport.startGravity());
        row.addView(name);

        long total = 0;
        for (String p : e.paths) total += new File(p).length();
        TextView meta = new TextView(this);
        // 1.16.0：带上失败归类，一眼看出是网络超时还是对端拒绝/空间不足
        String reason = e.reason == null || e.reason.length() == 0
                ? "" : " · " + I18nManager.get(e.reason);
        meta.setText(e.paths.size() + " · " + formatSize(total) + reason);
        meta.setTextSize(12);
        meta.setTextColor(isDark ? 0xFFAAAAAA : 0xFF666666);
        meta.setPadding(0, dp(2), 0, 0);
        meta.setGravity(org.watchsend.uikit.RtlSupport.startGravity());
        row.addView(meta);

        row.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                WatchHardwareUtils.vibrate(ResendQueueActivity.this, WatchHardwareUtils.HAPTIC_LIGHT);
                try {
                    Intent i = new Intent(ResendQueueActivity.this, org.watchsend.TransferActivity.class);
                    i.putExtra("mode", 0);
                    i.putExtra("device", e.device);
                    i.putStringArrayListExtra("files", new java.util.ArrayList<String>(e.paths));
                    startActivity(i);
                } catch (Throwable t) {
                    Toast.makeText(ResendQueueActivity.this, "Error: " + t, Toast.LENGTH_SHORT).show();
                }
            }
        });
        row.setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View v) {
                WatchHardwareUtils.vibrate(ResendQueueActivity.this, WatchHardwareUtils.HAPTIC_LIGHT);
                clearingAll = false;
                pendingIndex = index;
                org.watchsend.uikit.UikitFullConfirmActivity.show(ResendQueueActivity.this,
                        I18nManager.get("delete"),
                        (e.device != null ? e.device.alias : "?") + "\n" + I18nManager.get("delete_confirm"), RC_DELETE);
                return true;
            }
        });
        return row;
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK) return;
        if (requestCode == RC_DELETE && pendingIndex >= 0) {
            ResendQueue.removeAt(this, pendingIndex);
            pendingIndex = -1;
            render();
        } else if (requestCode == RC_CLEAR && clearingAll) {
            ResendQueue.clear(this);
            clearingAll = false;
            render();
        }
    }

    private String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        if (bytes < 1024L * 1024 * 1024) return String.format("%.1f MB", bytes / (1024.0 * 1024));
        return String.format("%.2f GB", bytes / (1024.0 * 1024 * 1024));
    }

    private int dp(int val) { return (int) (val * getResources().getDisplayMetrics().density); }
}
