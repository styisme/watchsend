package org.watchsend;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Typeface;
import android.graphics.drawable.ClipDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.*;

import org.watchsend.model.Device;
import org.watchsend.transfer.Uploader;
import org.watchsend.uikit.UikitConfig;
import org.watchsend.util.I18nManager;
import org.watchsend.util.ThemeUtils;
import org.watchsend.watch.WatchUiUtils;
import org.watchsend.watch.WatchHardwareUtils;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TransferActivity extends Activity {

    @Override
    protected void attachBaseContext(android.content.Context newBase) {
        super.attachBaseContext(org.watchsend.watch.WatchUiUtils.wrapScale(newBase));
    }



    public static final String ACTION_UPDATE_PROGRESS = "org.watchsend.UPDATE_PROGRESS";
    public static final String ACTION_TRANSFER_DONE = "org.watchsend.TRANSFER_DONE";

    /** 1.22.0：非 Wi-Fi 下发送超过这个量就提醒一次流量（不拦截，只提示）。 */
    private static final long MOBILE_WARN_BYTES = 20L * 1024L * 1024L;

    private int mode;
    private Device targetDevice;
    /** 一对多广播时的目标设备（长度 > 1 才走广播分支）。 */
    private java.util.ArrayList<Device> broadcastDevices;
    private ArrayList<String> filePaths;
    private long totalSize = 0;
    private long startTime;
    private boolean isDone = false;
    // 低性能模式的进度刷新闸门：只保留"整 1% 变化"或"距上次刷新超过 700ms"的更新
    private int lastPct = -1;
    private long lastProgressAt = 0L;
    /** 对方要求 PIN 时，用户输入后缓存在这里，重试上传时带上。 */
    private String devicePin = null;
    private String receivedFilePath = null;
    private Handler handler = new Handler();
    
    private boolean isDark;
    private int colorMain, colorSec, colorAccent;
    private LinearLayout container;

    /** 本页创建时的外观版本号（见 AppearanceEpoch）：只在传输结束后重建，传输途中不动界面。 */
    private int appearanceEpoch;

    private TextView tvFileName, tvFileIcon, tvFileStatus, tvPercent, tvSpeedSize;
    private ProgressBar pbFile, pbTotal;
    private Button btnAccept, btnReject, btnCancel, btnDone, btnPause;
    
    // 息屏模式监听
    private BroadcastReceiver screenReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (Intent.ACTION_SCREEN_OFF.equals(intent.getAction())) {
                // 微光模式：仅保留包含进度条的 totalCard
                if (container != null) {
                    for (int i = 0; i < container.getChildCount(); i++) {
                        View child = container.getChildAt(i);
                        boolean keep = false;
                        if (child instanceof LinearLayout && pbTotal != null) {
                            keep = ((LinearLayout) child).indexOfChild(pbTotal) >= 0;
                        }
                        child.setVisibility(keep ? View.VISIBLE : View.GONE);
                    }
                }
            } else if (Intent.ACTION_SCREEN_ON.equals(intent.getAction())) {
                if (container != null) {
                    for (int i = 0; i < container.getChildCount(); i++) {
                        container.getChildAt(i).setVisibility(View.VISIBLE);
                    }
                }
            }
        }
    };

    private BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (isDone) return;
            if (ACTION_UPDATE_PROGRESS.equals(intent.getAction())) {
                long current = intent.getLongExtra("current", 0);
                long total = intent.getLongExtra("total", 1);
                String fName = intent.getStringExtra("fileName");
                updateProgress(current, total, fName);
            } else if (ACTION_TRANSFER_DONE.equals(intent.getAction())) {
                boolean ok = intent.getBooleanExtra("ok", false);
                receivedFilePath = intent.getStringExtra("savedFile");
                transferDone(ok);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        
        super.onCreate(savedInstanceState);
        I18nManager.init(this);
        appearanceEpoch = org.watchsend.util.AppearanceEpoch.current(this);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.activity_transfer);
        org.watchsend.uikit.RtlSupport.apply(this);
        ThemeUtils.applyTheme(this);
        WatchUiUtils.applyEntryAnimation(this);
        
        WatchHardwareUtils.keepScreenOn(this, true);

        isDark = ThemeUtils.isDarkMode(this);
        colorMain = isDark ? 0xFFE0E0E0 : 0xFF1C1B1F;
        colorSec = isDark ? 0xFFAAAAAA : 0xFF666666;
        colorAccent = org.watchsend.util.ThemeUtils.getAccentColor(this);

        View root = findViewById(R.id.root_transfer);
        root.setBackgroundColor(isDark ? 0xFF000000 : 0xFFF4F6F8);
        WatchUiUtils.applyRoundPadding(this, root);

        container = (LinearLayout) findViewById(R.id.transfer_container);
        ScrollView scrollView = (ScrollView) findViewById(R.id.transfer_scroll);
        if (scrollView != null && container != null) {
            WatchUiUtils.setupWheelScroll(scrollView, container);
            WatchHardwareUtils.bindRotaryEncoder(scrollView);
        }

        // 注册息屏监听
        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_SCREEN_OFF);
        filter.addAction(Intent.ACTION_SCREEN_ON);
        registerReceiver(screenReceiver, filter);

        handleIntent(getIntent());
    }

    private void handleIntent(Intent intent) {
        mode = intent.getIntExtra("mode", 0);
        isDone = false;
        if (container != null) container.removeAllViews();

        if (mode == 1) {
            buildReceiveRequestUI(intent);
        } else {
            buildTransferProgressUI(intent);
        }
    }

    private void buildReceiveRequestUI(Intent intent) {
        String senderName = intent.getStringExtra("senderName");
        if (senderName == null) senderName = I18nManager.get("unknown_device");

        addMainTitle(I18nManager.get("recv_request"));
        addSection(I18nManager.get("from_device"));
        
        LinearLayout card = createPillCard();
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        
        TextView tvName = new TextView(this);
        tvName.setText(senderName);
        tvName.setTextColor(colorMain);
        tvName.setTextSize(16);
        tvName.setGravity(org.watchsend.uikit.RtlSupport.startGravity());
        tvName.setTypeface(null, Typeface.BOLD);
        tvName.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        row.addView(tvName);
        
        TextView icon = new TextView(this);
        icon.setText("📱");
        icon.setTextSize(24);
        row.addView(icon);
        
        card.addView(row);
        
        TextView desc = new TextView(this);
        String preview = intent.getStringExtra("messagePreview");
        if (preview != null) {
            // 文本消息：直接展示原文，避免用户以为收到的是文件
            desc.setText(preview);
            desc.setTextColor(colorMain);
            desc.setTextSize(14);
            desc.setGravity(org.watchsend.uikit.RtlSupport.startGravity());
            desc.setSingleLine(false);
            desc.setMaxLines(6);
        } else {
            desc.setText(I18nManager.get("wants_to_send_you"));
            desc.setTextColor(colorSec);
            desc.setTextSize(13);
            desc.setGravity(org.watchsend.uikit.RtlSupport.startGravity());
        }
        desc.setPadding(0, dp(8), 0, 0);
        card.addView(desc);

        // 1.22.0：会话核对码。发送端屏幕上会显示同一串 4 位数字，
        // 两张屏幕对着看一眼就知道这次连接有没有被人插在中间。
        // 拿不到码（对端没提供指纹）时这一行不显示，绝不显示"看起来已校验"的假码。
        String sessionCode = intent.getStringExtra("sessionCode");
        if (sessionCode != null && sessionCode.length() > 0) {
            TextView tvCode = new TextView(this);
            tvCode.setText(I18nManager.get("session_code_title") + "  " + sessionCode);
            tvCode.setTextColor(colorAccent);
            tvCode.setTextSize(13);
            tvCode.setTypeface(null, Typeface.BOLD);
            tvCode.setGravity(org.watchsend.uikit.RtlSupport.startGravity());
            tvCode.setPadding(0, dp(6), 0, 0);
            card.addView(tvCode);

            TextView tvCodeHint = new TextView(this);
            tvCodeHint.setText(I18nManager.get("session_code_hint"));
            tvCodeHint.setTextColor(colorSec);
            tvCodeHint.setTextSize(9);
            tvCodeHint.setGravity(org.watchsend.uikit.RtlSupport.startGravity());
            card.addView(tvCodeHint);
        }

        container.addView(card);

        addSection(I18nManager.get("action"));
        
        btnAccept = createButton("✔ " + I18nManager.get("accept"), org.watchsend.uikit.UikitColor.getPrimaryColor(this), org.watchsend.uikit.UikitColor.getOnPrimaryColor(this));
        LinearLayout.LayoutParams accLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(48));
        accLp.bottomMargin = dp(8);
        btnAccept.setLayoutParams(accLp);
        btnAccept.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                WatchHardwareUtils.vibrate(TransferActivity.this, WatchHardwareUtils.HAPTIC_LIGHT);
                if (ReceiveManager.pendingCallback != null) { ReceiveManager.pendingCallback.onResult(true); ReceiveManager.pendingCallback = null; }
                Intent i = getIntent();
                i.putExtra("mode", 2);
                setIntent(i);
                handleIntent(i);
            }
        });
        container.addView(btnAccept);

        btnReject = createButton("✕ " + I18nManager.get("reject"), 0xFFD32F2F, 0xFFFFFFFF);
        LinearLayout.LayoutParams rejLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(48));
        rejLp.bottomMargin = dp(8);
        btnReject.setLayoutParams(rejLp);
        btnReject.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                WatchHardwareUtils.vibrate(TransferActivity.this, WatchHardwareUtils.HAPTIC_LIGHT);
                if (ReceiveManager.pendingCallback != null) { ReceiveManager.pendingCallback.onResult(false); ReceiveManager.pendingCallback = null; }
                finish();
            }
        });
        container.addView(btnReject);
    }

    private void buildTransferProgressUI(Intent intent) {
        if (mode == 2) {
            addMainTitle(I18nManager.get("receiving_title"));
        } else {
            addMainTitle(I18nManager.get("sending_title"));
        }

        targetDevice = (Device) intent.getSerializableExtra("device");
        Object extraDevices = intent.getSerializableExtra("devices");
        if (extraDevices instanceof java.util.ArrayList) {
            //noinspection unchecked
            broadcastDevices = (java.util.ArrayList<Device>) extraDevices;
        }
        filePaths = intent.getStringArrayListExtra("files");

        // 1.22.0 发送端核对码：用「本机指纹 + 对端身份」本地先算一遍，
        // 与接收端确认页显示的是同一串数字。Uploader 在握手时会用同一算法核对响应里的 verify，
        // 不一致就中止上传——这里显示的码本身就是那次核对的预期值。
        String selfCode = org.watchsend.util.SessionCode.of(
                org.watchsend.protocol.Identity.getFingerprint(),
                targetDevice == null ? null : targetDevice.identity());
        if (selfCode != null) {
            TextView tvCode = new TextView(this);
            tvCode.setText(I18nManager.get("session_code_title") + "  " + selfCode);
            tvCode.setTextColor(colorAccent);
            tvCode.setTextSize(11);
            tvCode.setGravity(Gravity.CENTER_HORIZONTAL);
            tvCode.setPadding(0, dp(4), 0, dp(2));
            container.addView(tvCode);
        }

        addSection(I18nManager.get("current_file"));
        
        LinearLayout fileCard = createPillCard();
        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        tvFileName = new TextView(this);
        tvFileName.setText(I18nManager.get("preparing"));
        tvFileName.setTextColor(colorMain);
        tvFileName.setTextSize(15);
        tvFileName.setGravity(org.watchsend.uikit.RtlSupport.startGravity());
        tvFileName.setSingleLine(true);
        tvFileName.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
        tvFileName.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        topRow.addView(tvFileName);

        tvFileIcon = new TextView(this);
        tvFileIcon.setText("📄");
        tvFileIcon.setTextSize(24);
        topRow.addView(tvFileIcon);
        fileCard.addView(topRow);

        tvFileStatus = new TextView(this);
        tvFileStatus.setText(I18nManager.get("transferring"));
        tvFileStatus.setTextColor(colorAccent);
        tvFileStatus.setTextSize(12);
        tvFileStatus.setGravity(org.watchsend.uikit.RtlSupport.startGravity());
        tvFileStatus.setPadding(0, dp(8), 0, dp(8));
        fileCard.addView(tvFileStatus);

        pbFile = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        pbFile.setMax(100);
        pbFile.setProgressDrawable(createProgressDrawable());
        LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(6));
        pbLp.topMargin = dp(8);
        pbFile.setLayoutParams(pbLp);
        fileCard.addView(pbFile);
        container.addView(fileCard);

        addSection(I18nManager.get("total_progress"));
        
        LinearLayout totalCard = createPillCard();
        LinearLayout dataRow = new LinearLayout(this);
        dataRow.setOrientation(LinearLayout.HORIZONTAL);
        dataRow.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout infoCol = new LinearLayout(this);
        infoCol.setOrientation(LinearLayout.VERTICAL);
        infoCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        tvSpeedSize = new TextView(this);
        tvSpeedSize.setText(I18nManager.get("calculating"));
        tvSpeedSize.setTextColor(colorSec);
        tvSpeedSize.setTextSize(12);
        tvSpeedSize.setLineSpacing(0, 1.2f);
        infoCol.addView(tvSpeedSize);
        dataRow.addView(infoCol);

        tvPercent = new TextView(this);
        tvPercent.setText("0%");
        tvPercent.setTextColor(colorAccent);
        tvPercent.setTextSize(24);
        tvPercent.setTypeface(null, Typeface.BOLD);
        dataRow.addView(tvPercent);
        
        totalCard.addView(dataRow);

        pbTotal = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        pbTotal.setMax(100);
        pbTotal.setProgressDrawable(createProgressDrawable());
        LinearLayout.LayoutParams totLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(6));
        totLp.topMargin = dp(12);
        pbTotal.setLayoutParams(totLp);
        totalCard.addView(pbTotal);
        
        container.addView(totalCard);

        addSection(I18nManager.get("action"));

        // 暂停 / 继续（1.13.0）：只对发送生效，接收侧由对端控制节奏，本地停不了；
        // 暂停时保持连接、已发字节不回退，继续后从下一块接着发。
        if (mode != 1) {
            btnPause = createButton("⏸ " + I18nManager.get("pause"), isDark ? 0xFF2C2C2E : 0xFFEEEEEE, 0xFF1976D2);
            LinearLayout.LayoutParams pauseLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(48));
            pauseLp.bottomMargin = dp(8);
            btnPause.setLayoutParams(pauseLp);
            btnPause.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    WatchHardwareUtils.vibrate(TransferActivity.this, WatchHardwareUtils.HAPTIC_LIGHT);
                    if (Uploader.isPaused()) {
                        Uploader.resumeCurrent();
                        btnPause.setText("⏸ " + I18nManager.get("pause"));
                    } else {
                        Uploader.pauseCurrent();
                        btnPause.setText("▶ " + I18nManager.get("resume"));
                    }
                }
            });
            container.addView(btnPause);
        }

        btnCancel = createButton("✕ " + I18nManager.get("cancel"), isDark ? 0xFF2C2C2E : 0xFFEEEEEE, 0xFFD32F2F);
        LinearLayout.LayoutParams cancelLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(48));
        cancelLp.bottomMargin = dp(8);
        btnCancel.setLayoutParams(cancelLp);
        btnCancel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { 
                WatchHardwareUtils.vibrate(TransferActivity.this, WatchHardwareUtils.HAPTIC_LIGHT);
                // 通知对端取消会话（官方 cancelSession），已发出的文件不回滚
                if (mode != 1) Uploader.cancelCurrent();
                finish(); 
            }
        });
        container.addView(btnCancel);

        btnDone = createButton("✔ " + I18nManager.get("completed"), org.watchsend.uikit.UikitColor.getPrimaryColor(this), org.watchsend.uikit.UikitColor.getOnPrimaryColor(this));
        LinearLayout.LayoutParams doneLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(48));
        doneLp.bottomMargin = dp(8);
        btnDone.setLayoutParams(doneLp);
        btnDone.setVisibility(View.GONE);
        btnDone.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        });
        container.addView(btnDone);

        if (mode != 2 && filePaths != null && !filePaths.isEmpty()) {
            tvFileIcon.setText(getIconForFile(new File(filePaths.get(0)).getName()));
            startUpload();
        }
        startTime = System.currentTimeMillis();
    }

    private void addMainTitle(String title) {
        TextView tv = new TextView(this);
        tv.setText(title);
        tv.setTextSize(24);
        org.watchsend.uikit.TextFit.wrap(tv, 2);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(colorMain);
        tv.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(16);
        lp.bottomMargin = dp(16);
        tv.setLayoutParams(lp);
        container.addView(tv);
    }

    private void addSection(String title) {
        TextView tv = new TextView(this);
        tv.setText(title);
        tv.setTextSize(13);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(colorSec);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = dp(8);
        lp.topMargin = dp(12);
        lp.bottomMargin = dp(8);
        tv.setLayoutParams(lp);
        container.addView(tv);
    }

    private LinearLayout createPillCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(WatchUiUtils.getPillBackground(this));
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        card.setLayoutParams(lp);
        return card;
    }

    private Button createButton(String text, int bgColor, int textColor) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setTextColor(textColor);
        btn.setTextSize(15);
        org.watchsend.uikit.TextFit.fitSingleLine(btn, 15, 11);
        btn.setMinHeight(0);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(24));
        bg.setColor(bgColor);
        btn.setBackground(bg);
        return btn;
    }

    private Drawable createProgressDrawable() {
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(3));
        bg.setColor(isDark ? 0xFF3E3E3E : 0xFFE0E0E0);
        bg.setSize(0, dp(6));

        GradientDrawable progress = new GradientDrawable();
        progress.setCornerRadius(dp(3));
        progress.setColor(org.watchsend.uikit.UikitColor.getPrimaryColor(this));
        progress.setSize(0, dp(6));

        // RTL 语言里进度条从右往左推进，方向跟着阅读方向走
        int clipGravity = org.watchsend.uikit.RtlSupport.isRtl() ? Gravity.RIGHT : Gravity.LEFT;
        ClipDrawable clip = new ClipDrawable(progress, clipGravity, ClipDrawable.HORIZONTAL);
        LayerDrawable ld = new LayerDrawable(new Drawable[]{bg, clip});
        ld.setId(0, android.R.id.background);
        ld.setId(1, android.R.id.progress);
        return ld;
    }

    private int dp(float val) { return (int)(val * getResources().getDisplayMetrics().density); }

    private String getIconForFile(String name) {
        String lower = name.toLowerCase();
        if (lower.endsWith(".mp3") || lower.endsWith(".wav") || lower.endsWith(".flac")) return "🎵";
        if (lower.endsWith(".mp4") || lower.endsWith(".mkv") || lower.endsWith(".avi")) return "🎬";
        if (lower.endsWith(".jpg") || lower.endsWith(".png") || lower.endsWith(".jpeg")) return "🖼️";
        if (lower.endsWith(".zip") || lower.endsWith(".rar") || lower.endsWith(".7z")) return "📦";
        if (lower.endsWith(".apk")) return "🤖";
        if (lower.endsWith(".pdf")) return "📕";
        if (lower.endsWith(".txt") || lower.endsWith(".md")) return "📝";
        return "📄";
    }

    /** 401 PIN_REQUIRED 时弹数字键盘，输完带 pin 重试。 */
    private void requestPin() {
        WatchHardwareUtils.vibrate(this, WatchHardwareUtils.HAPTIC_LIGHT);
        org.watchsend.watch.PinPadActivity.show(this, I18nManager.get("enter_pin"), 7101);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 7101 && resultCode == RESULT_OK && data != null) {
            devicePin = data.getStringExtra(org.watchsend.watch.PinPadActivity.EXTRA_PIN);
            startUpload();
        }
    }

    private void startUpload() {
        if (filePaths == null || filePaths.isEmpty()) return;

        // 1.14.0 低电量保护（开关 battery_pause，默认关）：发送前拦一次并说明原因
        if (org.watchsend.util.PowerGuard.shouldPauseSend(this)) {
            int pct = org.watchsend.util.PowerGuard.batteryPercent(this);
            android.widget.Toast.makeText(this, String.format(I18nManager.get("battery_pause_msg"), pct),
                    android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        
        final List<File> files = new ArrayList<File>();
        for (String path : filePaths) {
            files.add(new File(path));
            totalSize += new File(path).length();
        }

        // 1.22.0 移动网络提醒：接收侧早就有「仅 Wi-Fi」闸门（NetGuard），发送侧却什么都不说。
        // 手表常常挂在手机热点以外的蜂窝网上，几百兆发出去用户当月才看到账单。
        // 这里只在「当前不在 Wi-Fi 且总量超过 20 MB」时提示一次，不拦截——
        // 用户既然点了发送，多半就是知道自己在干什么，提醒到位即可。
        if (!org.watchsend.util.NetGuard.isOnWifi(this) && totalSize >= MOBILE_WARN_BYTES) {
            Toast.makeText(this, String.format(I18nManager.get("mobile_data_warn"), formatSize(totalSize)),
                    Toast.LENGTH_LONG).show();
        }

        if (broadcastDevices != null && broadcastDevices.size() > 1) {
            showTransferNotification();
            startBroadcastUpload(files);
            return;
        }
        showTransferNotification();
        
        new Thread(new Runnable() {
            public void run() {
                try {
                    Uploader.uploadFiles(targetDevice, files, devicePin, new Uploader.ProgressCallback() {
                        public void onProgress(final String stage, final long sent, final long total) {
                            handler.post(new Runnable() { public void run() {
                                if (!isDone) {
                                    long accumulated = 0;
                                    String currentName = files.get(0).getName();
                                    int idx = 0;
                                    // 1.22.0：顺便算出这是第几个文件，交给 updateProgress 拼序号
                                    for (int i = 0; i < files.size(); i++) {
                                        accumulated += files.get(i).length();
                                        if (sent <= accumulated) {
                                            currentName = files.get(i).getName();
                                            idx = i + 1;
                                            break;
                                        }
                                    }
                                    updateProgress(sent, total, currentName, idx, files.size());
                                }
                            }});
                        }
                        public void onDone(final boolean ok, final String msg) {
                            handler.post(new Runnable() { public void run() { 
                                if (!ok && msg != null && msg.contains("PIN_REQUIRED") && devicePin == null) {
                                    requestPin();
                                    return;
                                }
                                // 1.22.0：核对码对不上不是网络问题，必须说清楚是安全拦截，
                                // 否则用户会以为是信号差，反复重试
                                if (!ok && msg != null && msg.contains("CODE_MISMATCH")) {
                                    Toast.makeText(TransferActivity.this,
                                            I18nManager.get("session_code_mismatch"), Toast.LENGTH_LONG).show();
                                }
                                if (!isDone) transferDone(ok); 
                            }});
                        }
                    });
                } catch (Exception e) {
                    final String errMsg = e.getMessage();
                    handler.post(new Runnable() { public void run() {
                        Toast.makeText(TransferActivity.this, "Error: " + errMsg, Toast.LENGTH_SHORT).show();
                        finish();
                    }});
                }
            }
        }).start();
    }

    /**
     * 一对多广播：串行发给每台，总进度按"单台字节 × 台数"算。
     * 不并发是刻意的——手表网卡与 CPU 都撑不住 3 台同时拉，串行反而更快也更好观察。
     */
    private void startBroadcastUpload(final List<File> files) {
        final long perDevice = totalSize;
        final int count = broadcastDevices.size();
        totalSize = perDevice * count;
        final long allTotal = totalSize;
        new Thread(new Runnable() {
            public void run() {
                int okCount = 0;
                for (int i = 0; i < count; i++) {
                    if (isDone) break;
                    final Device d = broadcastDevices.get(i);
                    final long base = perDevice * i;
                    final int ordinal = i + 1;
                    handler.post(new Runnable() { public void run() {
                        if (!isDone && tvFileStatus != null) {
                            String alias = d.alias == null ? "" : d.alias;
                            tvFileStatus.setText(alias + "  " + ordinal + "/" + count);
                        }
                    }});
                    boolean ok = Uploader.uploadFilesSync(d, files, null, new Uploader.ProgressCallback() {
                        public void onProgress(String stage, long sent, long total) {
                            final long shown = base + sent;
                            handler.post(new Runnable() { public void run() {
                                if (!isDone) updateProgress(shown, allTotal, files.get(0).getName());
                            }});
                        }
                        public void onDone(boolean success, String msg) {
                            if (!success) OldSendService.log("广播发送失败: " + msg);
                        }
                    });
                    if (ok) okCount++;
                }
                final boolean allOk = okCount == count;
                handler.post(new Runnable() { public void run() { if (!isDone) transferDone(allOk); }});
                if (okCount > 0 && OldSendService.getContext() != null) {
                    OldSendService.getContext().sendBroadcast(
                            new Intent("org.watchsend.TRANSFER_DONE").putExtra("ok", allOk));
                }
            }
        }).start();
    }

    /** 发送时挂一条带"取消"的通知：切走 App 后仍然能中止（已发完的文件不回滚）。 */
    private void showTransferNotification() {
        try {
            android.app.NotificationManager nm =
                    (android.app.NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm == null) return;
            String channelId = "oldsend_channel";
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                android.app.NotificationChannel ch = new android.app.NotificationChannel(
                        channelId, "OldSend后台服务", android.app.NotificationManager.IMPORTANCE_LOW);
                nm.createNotificationChannel(ch);
            }
            Intent cancel = new Intent(this, org.watchsend.NotificationReceiver.class);
            cancel.setAction(org.watchsend.NotificationReceiver.ACTION_CANCEL_TRANSFER);
            android.app.PendingIntent pi = android.app.PendingIntent.getBroadcast(this, 4, cancel,
                    android.app.PendingIntent.FLAG_UPDATE_CURRENT);
            android.app.Notification.Builder b = android.os.Build.VERSION.SDK_INT >= 26
                    ? new android.app.Notification.Builder(this, channelId)
                    : new android.app.Notification.Builder(this);
            b.setSmallIcon(android.R.drawable.stat_sys_upload)
                    .setContentTitle(I18nManager.get("transferring"))
                    .setOngoing(true);
            if (android.os.Build.VERSION.SDK_INT >= 16) {
                b.addAction(android.R.drawable.ic_delete, I18nManager.get("cancel"), pi);
            }
            nm.notify(102, b.build());
        } catch (Throwable ignored) {}
    }

    private void hideTransferNotification() {
        try {
            android.app.NotificationManager nm =
                    (android.app.NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null) nm.cancel(102);
        } catch (Throwable ignored) {}
    }

    /** 文本预览只读前 64KB：手表上几十 MB 的日志全读进内存会直接 OOM。 */
    private String readTextForPreview(File f) {
        try {
            java.io.FileInputStream in = new java.io.FileInputStream(f);
            try {
                int limit = (int) Math.min(f.length(), 64L * 1024);
                byte[] buf = new byte[limit];
                int off = 0;
                while (off < limit) {
                    int n = in.read(buf, off, limit - off);
                    if (n <= 0) break;
                    off += n;
                }
                return new String(buf, 0, off, "UTF-8");
            } finally { in.close(); }
        } catch (Throwable t) { return null; }
    }

    private void updateProgress(long current, long total, String fileName) {
        updateProgress(current, total, fileName, 0, 0);
    }

    /**
     * @param index      当前发的是第几个文件（从 0 开始），批量发送时显示成 "2/5 · name"
     * @param totalCount 本次一共几个文件；0 表示不显示序号
     * 1.22.0：多文件发送原来只显示文件名，一屏看不出"还剩几个"，
     * 文件名前缀带上序号后不用再滑到队列页去数。
     */
    private void updateProgress(long current, long total, String fileName, int index, int totalCount) {
        if (isDone) return;
        if (UikitConfig.isLowPerf(this) && total > 0) {
            // 低性能设备上进度回调可能每几十毫秒一次，全量重绘会让传输页自己拖慢传输；
            // 这里只在百分比进位或超过 700ms 才真正刷 UI。
            int pctNow = (int) (current * 100 / total);
            long now = System.currentTimeMillis();
            if (pctNow == lastPct && now - lastProgressAt < 700) return;
            lastPct = pctNow;
            lastProgressAt = now;
        }
        long elapsed = System.currentTimeMillis() - startTime;
        double speed = current / (elapsed / 1000.0 + 0.1);
        String speedStr = org.watchsend.util.SizeFmt.speed((long) speed);
        
        tvFileIcon.setText(getIconForFile(fileName));
        tvFileName.setText((index > 0 && totalCount > 1)
                ? (index + "/" + totalCount + " · " + fileName)
                : fileName);
        
        if (total > 0) {
            int pct = (int) (current * 100 / total);
            if (pct > 100) pct = 100;
            pbTotal.setProgress(pct);
            pbFile.setProgress(pct);
            
            tvPercent.setText(pct + "%");
            String etaStr = "";
            if (speed > 1 && current < total) {
                long left = (long) ((total - current) / speed);
                etaStr = "  ·  " + I18nManager.get("remaining") + " " + (left < 60 ? left + "s" : (left / 60) + "m" + (left % 60) + "s");
            }
            tvSpeedSize.setText(I18nManager.get("size_label") + formatSize(current) + " / " + formatSize(total) + "\n" + I18nManager.get("speed") + ": " + speedStr + etaStr);
        }
    }

    private void transferDone(boolean ok) {
        hideTransferNotification();
        if (isDone) return;
        isDone = true;

        // 发送方向（mode==0）结束后维护待重发队列：成功的清掉该设备的旧账，失败的把清单存下来
        if (mode == 0) {
            Device dev = (broadcastDevices != null && !broadcastDevices.isEmpty())
                    ? broadcastDevices.get(0) : targetDevice;
            try {
                if (ok) {
                    org.watchsend.transfer.ResendQueue.clearFor(this, dev);
                } else {
                    java.util.List<String> failed = Uploader.getLastFailedPaths();
                    java.util.List<String> fallback = new java.util.ArrayList<String>();
                    if (failed.isEmpty() && filePaths != null) fallback.addAll(filePaths);
                    org.watchsend.transfer.ResendQueue.add(this, dev, failed.isEmpty() ? fallback : failed,
                            org.watchsend.transfer.Uploader.getLastFailReason());
                }
            } catch (Throwable t) {
                OldSendService.log("待重发入队失败: " + t);
            }
        }

        WatchHardwareUtils.vibrate(this, ok ? WatchHardwareUtils.HAPTIC_SUCCESS : WatchHardwareUtils.HAPTIC_ERROR);

        btnCancel.setVisibility(View.GONE);
        if (btnPause != null) btnPause.setVisibility(View.GONE);
        btnDone.setVisibility(View.VISIBLE);
        
        if (ok) {
            addMainTitle(mode == 1 || mode == 2 ? I18nManager.get("recv_completed") : I18nManager.get("send_completed"));
            tvFileStatus.setText(mode == 1 || mode == 2 ? I18nManager.get("saved_to_local") : I18nManager.get("transfer_success"));
            tvFileStatus.setTextColor(org.watchsend.uikit.UikitColor.getAccentColor(this, isDark));
            pbTotal.setProgress(100);
            pbFile.setProgress(100);
            
            // 修复总进度卡在 0% 的 Bug
            if (tvSpeedSize != null && tvPercent != null) {
                tvPercent.setText("100%");
                if (mode == 1 || mode == 2) {
                    tvSpeedSize.setText(I18nManager.get("completed"));
                } else {
                    tvSpeedSize.setText(I18nManager.get("size_label") + formatSize(totalSize) + " / " + formatSize(totalSize) + "\n" + I18nManager.get("speed") + ": --");
                }
                // 1.15.0 校验码（开关 show_checksum 默认开）：只显示发送侧前 8 位，
                // 大文件（>32MB）按协议不预算摘要，此时干脆不显示，不显示假数据
                if (mode == 0 && getSharedPreferences("oldsend", MODE_PRIVATE)
                        .getBoolean("show_checksum", true)) {
                    String sha = Uploader.getLastSha256();
                    if (sha != null && sha.length() >= 8) {
                        tvSpeedSize.setText(tvSpeedSize.getText() + "\n"
                                + I18nManager.get("checksum_label") + ": " + sha.substring(0, 8));
                    }
                }
            }

            // 获取当前完成的文件路径 (接收端用 receivedFilePath，发送端用 filePaths.get(0))
            String currentFilePath = null;
            if (mode == 1 || mode == 2) {
                currentFilePath = receivedFilePath;
            } else if (filePaths != null && !filePaths.isEmpty()) {
                currentFilePath = filePaths.get(0);
            }

            if (currentFilePath != null) {
                final File recvFile = new File(currentFilePath);
                if (recvFile.exists()) {
                    // 1. 如果是 ZIP，注入解压按钮
                    if (recvFile.getName().toLowerCase().endsWith(".zip")) {
                        Button btnUnzip = createButton("📦 " + I18nManager.get("unzip"), isDark ? 0xFF2C2C2E : 0xFFEEEEEE, 0xFF1976D2);
                        LinearLayout.LayoutParams unzipLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(48));
                        unzipLp.bottomMargin = dp(8);
                        btnUnzip.setLayoutParams(unzipLp);
                        btnUnzip.setOnClickListener(new View.OnClickListener() {
                            public void onClick(View v) {
                                Toast.makeText(TransferActivity.this, I18nManager.get("unzipping"), Toast.LENGTH_SHORT).show();
                                new Thread(new Runnable() {
                                    public void run() {
                                        final boolean unzipOk = org.watchsend.util.ZipUtils.unzip(recvFile, recvFile.getParentFile());
                                        handler.post(new Runnable() {
                                            public void run() {
                                                Toast.makeText(TransferActivity.this, unzipOk ? I18nManager.get("unzip_ok") : I18nManager.get("unzip_fail"), Toast.LENGTH_SHORT).show();
                                            }
                                        });
                                    }
                                }).start();
                            }
                        });
                        int idxUnzip = container.indexOfChild(btnDone);
                        container.addView(btnUnzip, idxUnzip);
                    }

                    // 2. 如果是 APK 或普通文件，注入打开/安装按钮
                    final boolean isApk = recvFile.getName().toLowerCase().endsWith(".apk");
                    String btnText = isApk ? "📦 " + I18nManager.get("install_apk") : "📂 " + I18nManager.get("open_file");
                    int btnColor = isApk ? 0xFF1976D2 : org.watchsend.uikit.UikitColor.getPrimaryColor(this);
                    
                    Button btnOpen = createButton(btnText, isDark ? 0xFF2C2C2E : 0xFFEEEEEE, btnColor);
                    LinearLayout.LayoutParams openLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(48));
                    openLp.bottomMargin = dp(8);
                    btnOpen.setLayoutParams(openLp);
                    btnOpen.setOnClickListener(new View.OnClickListener() {
                        public void onClick(View v) {
                            if (isApk && getSharedPreferences("oldsend", MODE_PRIVATE).getBoolean("silent_install", false)) {
                                String cmd = "pm install -r " + recvFile.getAbsolutePath();
                                if (org.watchsend.util.ShellUtils.isRootAvailable()) {
                                    if (org.watchsend.util.ShellUtils.execRootCommand(cmd)) {
                                        Toast.makeText(TransferActivity.this, "Root 静默安装已启动", Toast.LENGTH_SHORT).show();
                                        return;
                                    }
                                }
                                if (org.watchsend.util.ShizukuHelper.isRunning()) {
                                    if (org.watchsend.util.ShizukuHelper.execShell(cmd)) {
                                        Toast.makeText(TransferActivity.this, "Shizuku 静默安装已启动", Toast.LENGTH_SHORT).show();
                                        return;
                                    }
                                }
                                Toast.makeText(TransferActivity.this, "静默安装失败，降级为普通安装", Toast.LENGTH_SHORT).show();
                            }
                            
                            // 图片/文本先就地预览，不依赖手表上有没有装看图或读文本的 App
                            String lower = recvFile.getName().toLowerCase();
                            if (lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png")
                                    || lower.endsWith(".webp") || lower.endsWith(".gif") || lower.endsWith(".bmp")) {
                                org.watchsend.uikit.UikitImageViewerActivity.show(TransferActivity.this,
                                        recvFile.getAbsolutePath());
                                return;
                            }
                            if (lower.endsWith(".txt") || lower.endsWith(".md") || lower.endsWith(".log")
                                    || lower.endsWith(".json") || lower.endsWith(".xml") || lower.endsWith(".csv")) {
                                String text = readTextForPreview(recvFile);
                                if (text != null) {
                                    org.watchsend.uikit.UikitFullTextActivity.show(TransferActivity.this,
                                            recvFile.getName(), text, I18nManager.get("confirm"), 0);
                                    return;
                                }
                            }

                            try {
                                Intent i = new Intent(Intent.ACTION_VIEW);
                                // Android 7+ 传 file:// 会抛 FileUriExposedException，必须走 content://
                                android.net.Uri uri = org.watchsend.util.SafeFileUri.uriFor(TransferActivity.this, recvFile);
                                if (isApk) {
                                    i.setDataAndType(uri, "application/vnd.android.package-archive");
                                } else {
                                    i.setDataAndType(uri, "*/*");
                                }
                                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
                                startActivity(i);
                            } catch (Exception ignored) {
                                Toast.makeText(TransferActivity.this, "Cannot open", Toast.LENGTH_SHORT).show();
                            }
                        }
                    });
                    int idxOpen = container.indexOfChild(btnDone);
                    container.addView(btnOpen, idxOpen);
                }
            }
        } else {
            addMainTitle(I18nManager.get("send_failed"));
            tvFileStatus.setText(I18nManager.get("interrupted"));
            tvFileStatus.setTextColor(0xFFD32F2F);
        }
    }

    private String formatSize(long size) {
        // 十进制单位（对齐 LocalSend 1.18.0）
        return org.watchsend.util.SizeFmt.size(size);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntent(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 外观被改过就重建；但传输进行中（进度靠广播推）重建会丢当前会话，只在已结束时做
        if (isDone && org.watchsend.util.AppearanceEpoch.changed(this, appearanceEpoch)) {
            appearanceEpoch = org.watchsend.util.AppearanceEpoch.current(this);
            recreate();
            return;
        }
        IntentFilter filter = new IntentFilter();
        filter.addAction(ACTION_UPDATE_PROGRESS);
        filter.addAction(ACTION_TRANSFER_DONE);
        registerReceiver(receiver, filter);
    }

    @Override
    protected void onPause() {
        super.onPause();
        unregisterReceiver(receiver);
    }

    @Override
    protected void onDestroy() {
        try { unregisterReceiver(screenReceiver); } catch (Exception ignored) {}
        WatchHardwareUtils.keepScreenOn(this, false);
        super.onDestroy();
    }

    @Override
    public boolean dispatchTouchEvent(android.view.MotionEvent ev) {
        if (WatchUiUtils.handleSwipeBack(this, ev)) return true;
        return super.dispatchTouchEvent(ev);
    }

    @Override
    public void onBackPressed() {
        // 开启“软件内返回”时吞掉返回键，交给界面内横滑退出；关闭时交回系统
        if (org.watchsend.uikit.BackGate.handleBack(this)) return;
        super.onBackPressed();
    }
}
