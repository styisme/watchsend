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
import org.watchsend.util.ThemeUtils;
import org.watchsend.util.TransferStats;

/**
 * 传输统计详情（1.14.0）。
 * 全部数据来自本机 SharedPreferences，不上报、不联网。
 */
public class TransferStatsActivity extends Activity {

    private static final int RC_RESET = 6070;

    private LinearLayout container;

    public static void show(Activity a) {
        a.startActivity(new Intent(a, TransferStatsActivity.class));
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

        addRow(I18nManager.get("stat_sent"),
                TransferStats.sentCount(this) + " · " + TransferStats.size(TransferStats.sentBytes(this)), isDark);
        addRow(I18nManager.get("stat_recv"),
                TransferStats.recvCount(this) + " · " + TransferStats.size(TransferStats.recvBytes(this)), isDark);

        TextView head = new TextView(this);
        head.setText(I18nManager.get("stat_recent7"));
        head.setTextSize(13);
        head.setTextColor(isDark ? 0xFFAAAAAA : 0xFF666666);
        head.setPadding(dp(12), dp(14), dp(12), dp(6));
        head.setGravity(org.watchsend.uikit.RtlSupport.startGravity());
        container.addView(head);

        String[][] rows = TransferStats.recent7(this);
        for (int i = 0; i < rows.length; i++) {
            long s = 0, r = 0;
            try { s = Long.parseLong(rows[i][1]); } catch (Throwable ignored) {}
            try { r = Long.parseLong(rows[i][2]); } catch (Throwable ignored) {}
            if (s == 0 && r == 0) continue;   // 零流量的日子不占行
            addRow(rows[i][0], "↑ " + TransferStats.size(s) + "   ↓ " + TransferStats.size(r), isDark);
        }

        // 1.16.0：按设备明细（谁发得最多、谁收得最多），按总流量降序
        TextView devHead = new TextView(this);
        devHead.setText(I18nManager.get("dev_stats"));
        devHead.setTextSize(13);
        devHead.setTextColor(isDark ? 0xFFAAAAAA : 0xFF666666);
        devHead.setPadding(dp(12), dp(14), dp(12), dp(6));
        devHead.setGravity(org.watchsend.uikit.RtlSupport.startGravity());
        container.addView(devHead);

        String[][] devs = TransferStats.deviceList(this);
        if (devs.length == 0) {
            TextView empty = new TextView(this);
            empty.setText(I18nManager.get("dev_empty"));
            empty.setTextSize(12);
            empty.setTextColor(isDark ? 0xFF777777 : 0xFF999999);
            empty.setPadding(dp(14), dp(8), dp(14), dp(8));
            empty.setGravity(org.watchsend.uikit.RtlSupport.startGravity());
            container.addView(empty);
        }
        for (int i = 0; i < devs.length && i < 10; i++) {
            long sc = 0, sb = 0, rc = 0, rb = 0;
            try {
                sc = Long.parseLong(devs[i][1]);
                sb = Long.parseLong(devs[i][2]);
                rc = Long.parseLong(devs[i][3]);
                rb = Long.parseLong(devs[i][4]);
            } catch (Throwable ignored) {}
            StringBuilder v = new StringBuilder();
            if (sc > 0) v.append("↑ ").append(sc).append(" · ").append(TransferStats.size(sb));
            if (rc > 0) {
                if (v.length() > 0) v.append("   ");
                v.append("↓ ").append(rc).append(" · ").append(TransferStats.size(rb));
            }
            addRow(devs[i][0], v.toString(), isDark);
        }

        Button reset = new Button(this);
        reset.setText(I18nManager.get("stat_reset"));
        reset.setTextSize(15);
        reset.setTextColor(0xFFD32F2F);
        reset.setBackground(WatchUiUtils.getPillBackground(this));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(46));
        lp.topMargin = dp(12);
        lp.bottomMargin = dp(12);
        reset.setLayoutParams(lp);
        reset.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                org.watchsend.uikit.UikitFullConfirmActivity.show(TransferStatsActivity.this,
                        I18nManager.get("stat_reset"), I18nManager.get("stat_reset_confirm"), RC_RESET);
            }
        });
        container.addView(reset);
    }

    private void addRow(String label, String value, boolean isDark) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(dp(14), dp(10), dp(14), dp(10));
        row.setBackground(WatchUiUtils.getPillBackground(this));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(6);
        row.setLayoutParams(lp);

        TextView t1 = new TextView(this);
        t1.setText(label);
        t1.setTextSize(14);
        t1.setTextColor(isDark ? 0xFFE0E0E0 : 0xFF1C1B1F);
        org.watchsend.uikit.TextFit.wrap(t1, 2);
        t1.setGravity(org.watchsend.uikit.RtlSupport.startGravity());
        row.addView(t1);

        TextView t2 = new TextView(this);
        t2.setText(value);
        t2.setTextSize(12);
        t2.setTextColor(isDark ? 0xFFAAAAAA : 0xFF666666);
        t2.setPadding(0, dp(2), 0, 0);
        t2.setGravity(org.watchsend.uikit.RtlSupport.startGravity());
        row.addView(t2);

        container.addView(row);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == RC_RESET && resultCode == RESULT_OK) {
            TransferStats.reset(this);
            render();
        }
    }

    private int dp(int val) { return (int) (val * getResources().getDisplayMetrics().density); }
}
