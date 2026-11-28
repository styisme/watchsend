package org.watchsend.watch;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.watchsend.OldSendService;
import org.watchsend.R;
import org.watchsend.transfer.DownloadShare;
import org.watchsend.util.I18nManager;
import org.watchsend.util.ThemeUtils;

import java.net.InetSocketAddress;
import java.net.Socket;

/**
 * 网络自检（1.14.0）。
 *
 * 手表上"传不过去"最常见的原因就那几种：服务没起、端口被别的进程占、连的是 5G 频段而电脑在 2.4G、
 * 或者 WiFi 开了 AP 隔离。以前这些只能靠猜，这里把关键参数一屏列出来，再给一个"本机回环连接"自检：
 * 连自己都连不上，就说明是服务侧的问题，不用再去折腾对端。
 *
 * 只看本机回环 + 配置，不做外网探测，避免把用户网络结构发到任何地方。
 */
public class NetworkDiagnoseActivity extends Activity {

    private LinearLayout container;
    private TextView tvCheck;
    private volatile boolean checking;

    public static void show(Activity a) {
        a.startActivity(new Intent(a, NetworkDiagnoseActivity.class));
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
        build();
        runCheck();
    }

    private SharedPreferences prefs() {
        return getSharedPreferences("oldsend", MODE_PRIVATE);
    }

    private void build() {
        container.removeAllViews();
        boolean isDark = ThemeUtils.isDarkMode(this);

        int port = prefs().getInt("port", 53317);
        boolean https = prefs().getBoolean("use_https", false);

        addRow(I18nManager.get("diag_service"),
                OldSendService.isServiceRunning ? I18nManager.get("diag_on") : I18nManager.get("diag_off"), isDark);
        addRow(I18nManager.get("port"), String.valueOf(port), isDark);
        addRow(I18nManager.get("diag_protocol"), https ? "HTTPS" : "HTTP", isDark);
        addRow(I18nManager.get("diag_local_ip"),
                OldSendService.isServiceRunning ? OldSendService.getLocalIp() : "-", isDark);
        addRow(I18nManager.get("web_enable"),
                OldSendService.getPrefBooleanGlobal("web_enable", true) ? I18nManager.get("diag_on") : I18nManager.get("diag_off"), isDark);
        addRow(I18nManager.get("download_share"),
                DownloadShare.isEnabled() ? I18nManager.get("diag_on") : I18nManager.get("diag_off"), isDark);
        addRow(I18nManager.get("diag_pin"),
                OldSendService.getPrefBooleanGlobal("use_pin", false) ? I18nManager.get("diag_on") : I18nManager.get("diag_off"), isDark);

        tvCheck = new TextView(this);
        tvCheck.setText(I18nManager.get("diag_checking"));
        tvCheck.setTextSize(13);
        tvCheck.setTextColor(isDark ? 0xFFAAAAAA : 0xFF666666);
        tvCheck.setPadding(dp(16), dp(10), dp(16), dp(6));
        tvCheck.setGravity(org.watchsend.uikit.RtlSupport.startGravity());
        container.addView(tvCheck);

        Button again = new Button(this);
        again.setText(I18nManager.get("diag_retest"));
        again.setTextSize(15);
        again.setTextColor(isDark ? 0xFFE0E0E0 : 0xFF1C1B1F);
        again.setBackground(WatchUiUtils.getPillBackground(this));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(46));
        lp.topMargin = dp(6);
        lp.bottomMargin = dp(10);
        again.setLayoutParams(lp);
        again.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { runCheck(); }
        });
        container.addView(again);

        TextView tip = new TextView(this);
        tip.setText(I18nManager.get("diag_tip"));
        tip.setTextSize(12);
        tip.setTextColor(isDark ? 0xFF999999 : 0xFF888888);
        tip.setPadding(dp(16), 0, dp(16), dp(14));
        tip.setGravity(org.watchsend.uikit.RtlSupport.startGravity());
        container.addView(tip);
    }

    /** 只测本机回环端口：TCP 能连上说明监听是活的，与其他设备/防火墙无关。 */
    private void runCheck() {
        if (checking) return;
        checking = true;
        if (tvCheck != null) tvCheck.setText(I18nManager.get("diag_checking"));
        final int port = prefs().getInt("port", 53317);
        final Handler h = new Handler();
        new Thread(new Runnable() {
            public void run() {
                final long t0 = System.currentTimeMillis();
                boolean ok = false;
                String err = "";
                Socket s = new Socket();
                try {
                    s.connect(new InetSocketAddress("127.0.0.1", port), 2000);
                    ok = s.isConnected();
                } catch (Throwable t) {
                    err = t.getClass().getSimpleName();
                } finally {
                    try { s.close(); } catch (Throwable ignored) {}
                }
                final boolean okf = ok;
                final String errf = err;
                final long ms = System.currentTimeMillis() - t0;
                h.post(new Runnable() {
                    public void run() {
                        checking = false;
                        if (tvCheck != null) {
                            tvCheck.setText(okf
                                    ? String.format(java.util.Locale.US, I18nManager.get("diag_ok_fmt"), ms)
                                    : I18nManager.get("diag_fail") + (errf.length() > 0 ? " (" + errf + ")" : ""));
                            tvCheck.setTextColor(okf ? 0xFF2E7D32 : 0xFFC62828);
                        }
                    }
                });
            }
        }).start();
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
        t1.setTypeface(null, Typeface.BOLD);
        t1.setTextColor(isDark ? 0xFFE0E0E0 : 0xFF1C1B1F);
        org.watchsend.uikit.TextFit.wrap(t1, 2);
        t1.setGravity(org.watchsend.uikit.RtlSupport.startGravity());
        row.addView(t1);

        TextView t2 = new TextView(this);
        t2.setText(value);
        t2.setTextSize(12);
        t2.setTextColor(isDark ? 0xFFAAAAAA : 0xFF666666);
        t2.setPadding(0, dp(2), 0, 0);
        org.watchsend.uikit.TextFit.wrap(t2, 2);
        t2.setGravity(org.watchsend.uikit.RtlSupport.startGravity());
        row.addView(t2);

        container.addView(row);
    }

    private int dp(int val) { return (int) (val * getResources().getDisplayMetrics().density); }
}
