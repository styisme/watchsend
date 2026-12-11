package org.watchsend;

import android.app.Activity;
import org.watchsend.uikit.UikitFullTextActivity;
import org.watchsend.uikit.UikitFullListActivity;
import org.watchsend.uikit.UikitFullInputActivity;
import org.watchsend.uikit.UikitFullConfirmActivity;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.*;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import org.watchsend.discovery.DeviceStore;
import org.watchsend.discovery.MulticastScanner;
import org.watchsend.model.Device;
import org.watchsend.model.FavoritesStore;
import org.watchsend.model.HistoryStore;
import org.watchsend.ui.DeviceAdapter;
import org.watchsend.util.I18nManager;
import org.watchsend.util.ThemeUtils;
import org.watchsend.watch.WatchUiUtils;
import org.watchsend.watch.WatchSettingsActivity;

public class MainActivity extends Activity implements OldSendService.LogSink, DeviceStore.Listener {
    private boolean currentAppendState = false;

    // ===== uikit 全屏容器回调所需的上下文（异步 onActivityResult 恢复用）=====
    private List<ApplicationInfo> pendingApps;
    private File pendingFolderDir;
    private List<File> pendingFolders;
    private String pendingAclFp;
    private boolean pendingAclIsWl;
    private boolean pendingAclIsBl;
    private String pendingDeviceAlias;
    private String pendingDeviceIp;
    private int pendingDevicePort;
    private File pendingHistoryFile;
    private boolean pendingHistoryIsZip;
    private int pendingHistoryPos;

    @Override
    protected void attachBaseContext(android.content.Context newBase) {
        super.attachBaseContext(org.watchsend.watch.WatchUiUtils.wrapScale(newBase));
    }

    private static final int REQ_FILE = 1001;
    private static final int REQ_MEDIA = 1002;
    /** 1.22.9：更新说明全屏页（只读，回来时不需要做任何事）。 */
    private static final int REQ_WHATSNEW = 5011;

    public static List<Uri> pendingUris = new ArrayList<Uri>();

    private TextView status, statusIp, statusHint, emptyHint;
    /** 1.22.9：升级后的「更新内容」提示行（见 WhatsNewStore / WhatsNewNotes）。 */
    private LinearLayout cardWhatsNew;
    private TextView whatsNewText, whatsNewClose;
    private String whatsNewVersion;
    private LinearLayout layoutSelectedFiles;
    private TextView tvSelectedFile;
    private Button toggleBtn, btnSend, btnHistory, btnCrossNet, btnSettings, btnLog, scanBtn, manualIpBtn, btnAddFilesMore, btnEditFiles;
    private ListView deviceList;
    private DeviceAdapter adapter;
    /** 一对多：本次要发往的设备集合（空/单元素走原来的单发流程）。 */
    private final java.util.ArrayList<Device> pendingSendDevices = new java.util.ArrayList<Device>();
    /** 长按设备弹出的菜单里当前那台。 */
    private Device pendingMenuDevice;
    private ArrayAdapter<String> historyAdapter;
    private final List<String> historyPaths = new ArrayList<String>();
    private Handler handler = new Handler();
    private boolean running = false;
    private boolean pendingAppend = false;
    private boolean historyMode = false;
    private StringBuilder logCache = new StringBuilder();
    
    private String lastLang;
    private boolean lastDark;
    private boolean lastDynamic;
    private float lastScale;
    /** 外观版本号（见 AppearanceEpoch）：形状/下巴/低性能这类项改了 prefs 不会自己重绘。 */
    private int lastAppearanceEpoch;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        
        super.onCreate(savedInstanceState);
        I18nManager.init(this);
        // 服务可能还没起来，先把 application context 交给配置工具兜底
        org.watchsend.util.QuickSave.init(this);
        org.watchsend.model.FavoritesStore.init(this);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.activity_main);
        org.watchsend.uikit.RtlSupport.apply(this);
        ThemeUtils.applyTheme(this);
        WatchUiUtils.applyEntryAnimation(this);

        boolean isDark = ThemeUtils.isDarkMode(this);
        View root = findViewById(R.id.main_root);
        if (root != null) {
            root.setBackgroundColor(isDark ? 0xFF000000 : 0xFFF4F6F8);
            WatchUiUtils.applyRoundPadding(this, root);
        }
        
        ScrollView mainScroll = (ScrollView) findViewById(R.id.main_scroll);
        LinearLayout mainContainer = (LinearLayout) findViewById(R.id.main_container);
        if (mainScroll != null && mainContainer != null) {
            WatchUiUtils.setupWheelScroll(mainScroll, mainContainer);
            org.watchsend.watch.WatchHardwareUtils.bindRotaryEncoder(mainScroll);
        }

        View statusCard = findViewById(R.id.status_card);
        if (statusCard != null) {
            statusCard.setBackgroundResource(isDark ? R.drawable.watch_card_dark : R.drawable.watch_card);
        }

        // 1.22.9：升级后提示本次更新内容（对齐 LocalSend 上游 app/lib/pages/tabs/receive_tab.dart
        // commit e843158c 的 what's-new 横幅）。手表侧不做常驻角落横幅，改为列表顶部一行可关闭提示。
        setupWhatsNew(isDark);

        status = (TextView) findViewById(R.id.status);
        statusIp = (TextView) findViewById(R.id.status_ip);
        // 1.22.5：一句话说明「上方地址是什么」。有用户看到 IP 就以为是 WiFi ADB，
        // 点「启动」后误判成调试开关，这里把用途写在界面上，省一轮解释。
        statusHint = (TextView) findViewById(R.id.status_hint);
        if (statusHint != null) statusHint.setTextColor(isDark ? 0xFF8A8A8A : 0xFF8C8C8C);
        
        // 强制动态颜色，防止被 ThemeUtils 的白底白字逻辑误伤
        if (status != null) status.setTextColor(isDark ? 0xFFE0E0E0 : 0xFF1C1B1F);
        if (statusIp != null) statusIp.setTextColor(isDark ? 0xFFAAAAAA : 0xFF666666);
        statusIp.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (running) {
                    String ip = OldSendService.getLocalIp();
                    ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                    cm.setPrimaryClip(ClipData.newPlainText("WatchSend", "http://" + ip + ":" + svcPort()));
                    toast(I18nManager.get("copied_hint"));
                    org.watchsend.watch.WatchHardwareUtils.vibrate(MainActivity.this, org.watchsend.watch.WatchHardwareUtils.HAPTIC_LIGHT);
                }
            }
        });
        statusIp.setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View v) {
                if (running) showBigUrlDialog();
                return true;
            }
        });
        emptyHint = (TextView) findViewById(R.id.empty_hint);
        if (emptyHint != null) {
            // 向上找父容器 FrameLayout，强制替换背景
            android.view.View parent = (android.view.View) emptyHint.getParent();
            if (parent != null) {
                parent.setBackgroundResource(isDark ? R.drawable.watch_card_dark : R.drawable.watch_card);
            }
            emptyHint.setTextColor(isDark ? 0xFFAAAAAA : 0xFF999999);
        }
        toggleBtn = (Button) findViewById(R.id.toggle);
        btnSend = (Button) findViewById(R.id.btn_send);
        btnHistory = (Button) findViewById(R.id.btn_history);
        btnCrossNet = (Button) findViewById(R.id.btn_cross_net);
        btnSettings = (Button) findViewById(R.id.btn_settings);
        btnLog = (Button) findViewById(R.id.btn_log);
        scanBtn = (Button) findViewById(R.id.scan);
        manualIpBtn = (Button) findViewById(R.id.btn_manual_ip);
        deviceList = (ListView) findViewById(R.id.devices);
        
        layoutSelectedFiles = (LinearLayout) findViewById(R.id.layout_selected_files);
        if (layoutSelectedFiles != null && isDark) {
            layoutSelectedFiles.setBackgroundResource(R.drawable.watch_card_dark);
        }
        tvSelectedFile = (TextView) findViewById(R.id.tv_selected_file);
        if (tvSelectedFile != null && isDark) {
            tvSelectedFile.setTextColor(0xFFE0E0E0);
        }
        btnAddFilesMore = (Button) findViewById(R.id.btn_add_files_more);
        btnEditFiles = (Button) findViewById(R.id.btn_edit_files);

        if (btnEditFiles != null) {
            btnEditFiles.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { startActivity(new Intent(MainActivity.this, SelectListActivity.class)); }
            });
        }
        if (btnAddFilesMore != null) {
            btnAddFilesMore.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { showSendTypeDialog(true); }
            });
        }

        adapter = new DeviceAdapter(this);
        historyAdapter = new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1);
        deviceList.setAdapter(adapter);

        OldSendService.setSink(this);
        DeviceStore.get().setListener(this);

        toggleBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { org.watchsend.watch.WatchHardwareUtils.vibrate(MainActivity.this, org.watchsend.watch.WatchHardwareUtils.HAPTIC_LIGHT); toggleService(); }
        });
        btnSend.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { org.watchsend.watch.WatchHardwareUtils.vibrate(MainActivity.this, org.watchsend.watch.WatchHardwareUtils.HAPTIC_LIGHT); showSendTypeDialog(false); }
        });
        // 长按发送 = 把剪贴板直接发给上次那台设备（1.12.0）：
        // 手表上复制完一个链接/验证码，最常做的就是扔给手机，不该再走“选类型→选设备→确认”三步
        if (btnSend != null) {
            btnSend.setOnLongClickListener(new View.OnLongClickListener() {
                public boolean onLongClick(View v) {
                    sendClipboardToLast();
                    return true;
                }
            });
        }
        btnHistory.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { toggleHistory(); }
        });
        btnCrossNet.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { org.watchsend.watch.WatchHardwareUtils.vibrate(MainActivity.this, org.watchsend.watch.WatchHardwareUtils.HAPTIC_LIGHT); startActivity(new Intent(MainActivity.this, CrossNetActivity.class)); }
        });
        btnSettings.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { startActivity(new Intent(MainActivity.this, WatchSettingsActivity.class)); }
        });
        btnLog.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showLogDialog(); }
        });
        scanBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { doScan(); }
        });
        manualIpBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showManualIpDialog(); }
        });

        deviceList.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            public void onItemClick(AdapterView<?> parent, View view, int pos, long id) {
                if (historyMode) { openHistoryFile(pos); return; }
                Device target = adapter.getItem(pos);
                if (pendingUris.isEmpty()) { toast(I18nManager.get("not_selected")); return; }
                log("Sending to: " + target.alias);
                sendToDevice(target);
            }
        });
        deviceList.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            public boolean onItemLongClick(AdapterView<?> parent, View view, int pos, long id) {
                if (historyMode) {
                    showHistoryMenu(pos);
                    return true;
                }
                // 长按先给菜单：设备详情，或把当前已选文件一口气发给全部在线设备
                Device d = adapter.getItem(pos);
                pendingMenuDevice = d;
                int n = adapter.getCount();
                String[] items = {
                        I18nManager.get("device_details"),
                        I18nManager.get("send_all_devices") + " (" + n + ")"
                };
                UikitFullListActivity.show(MainActivity.this, d.alias, items, 5030);
                return true;
            }
        });


        // 应用 MD3 动态主色到主操作按钮（不再用"是否等于默认绿"判断，
        // 壁纸取色落在绿色系时旧写法会把动态色整块跳过）
        applyPrimaryToToggleButton();

        updateStatus();
        applyI18n();
        checkAndRequestPermission();
        handleIntent(getIntent());
        recordConfigState();
        maybeAutoStartByWifi();
        maybePromptResend();
        if (getIntent() != null && getIntent().getBooleanExtra("auto_scan", false)) doScan();
    }

    /** 服务被手动停过之后，回到已记住的网络再打开 App 时补一次自动启动。 */
    private void maybeAutoStartByWifi() {
        try {
            android.content.SharedPreferences sp = getSharedPreferences("oldsend", MODE_PRIVATE);
            if (!sp.getBoolean("auto_wifi", false)) return;
            if (OldSendService.isServiceRunning) return;
            String ssid = OldSendService.currentWifiSsid();
            if (ssid == null || ssid.length() == 0) return;
            if (!OldSendService.autoWifiSsids(this).contains(ssid)) return;
            log("已连上记住的网络「" + ssid + "」，自动启动服务");
            android.content.Intent svc = new android.content.Intent(this, OldSendService.class);
            if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(svc); else startService(svc);
        } catch (Throwable ignored) {}
    }

    private void recordConfigState() {
        android.content.SharedPreferences sp = getSharedPreferences("oldsend", MODE_PRIVATE);
        lastLang = sp.getString("app_lang", "system");
        // 主题以 theme_mode（auto/light/dark）为准；旧实现读 dark_mode 布尔，
        // 改 theme_mode 时检测不到变化，主界面不会重建、颜色停在旧主题。
        lastDark = ThemeUtils.isDarkMode(this);
        lastDynamic = org.watchsend.uikit.UikitConfig.isDynamicColorEnabled(this);
        lastScale = sp.getFloat("ui_scale", 1.0f);
        lastAppearanceEpoch = org.watchsend.util.AppearanceEpoch.current(this);
    }

    private void applyI18n() {
        boolean isDark = ThemeUtils.isDarkMode(this);
        if (btnSend != null) btnSend.setText(I18nManager.get("send"));
        applySendButtonStyle(isDark);

        // 动态取色开启时，文字与底色都走系统色调；关闭时这两个取值正好等于原来的
        // 深绿/浅绿与浅绿/墨绿底，所以不需要再分支。
        boolean dynamic = org.watchsend.uikit.UikitColor.isDynamicColorEnabled(this);
        int txtColor = org.watchsend.uikit.UikitColor.getAccentColor(this, isDark);
        int bgRes = isDark ? R.drawable.watch_btn_secondary_dark : R.drawable.watch_btn_secondary;

        if (btnHistory != null) { btnHistory.setTextColor(txtColor); setSecondaryBg(btnHistory, isDark, dynamic, bgRes); }
        if (btnCrossNet != null) { btnCrossNet.setTextColor(txtColor); setSecondaryBg(btnCrossNet, isDark, dynamic, bgRes); }
        if (btnSettings != null) { btnSettings.setTextColor(txtColor); setSecondaryBg(btnSettings, isDark, dynamic, bgRes); }
        if (scanBtn != null) { scanBtn.setTextColor(txtColor); setSecondaryBg(scanBtn, isDark, dynamic, bgRes); }
        if (manualIpBtn != null) { manualIpBtn.setTextColor(txtColor); setSecondaryBg(manualIpBtn, isDark, dynamic, bgRes); }
        if (btnLog != null) { btnLog.setTextColor(isDark ? 0xFFAAAAAA : 0xFF666666); }
        if (btnHistory != null) btnHistory.setText(I18nManager.get("record"));
        if (btnCrossNet != null) btnCrossNet.setText(I18nManager.get("cross_net"));
        if (btnSettings != null) btnSettings.setText(I18nManager.get("settings"));
        if (btnLog != null) btnLog.setText(I18nManager.get("log"));
        if (scanBtn != null) scanBtn.setText(I18nManager.get("scan"));
        if (manualIpBtn != null) manualIpBtn.setText("+ " + I18nManager.get("add_ip"));
        if (emptyHint != null) emptyHint.setText(I18nManager.get("no_device_scan"));
        if (toggleBtn != null) toggleBtn.setText(running ? I18nManager.get("stop_service") : I18nManager.get("start_service"));
        if (btnAddFilesMore != null) {
            btnAddFilesMore.setText(I18nManager.get("add"));
            // 原来固定用 watch_btn_primary 的深绿，紧挨着动态主色的发送按钮就"一深一浅"
            stylePrimaryPill(btnAddFilesMore, isDark, R.drawable.watch_btn_primary, 0xFF2E7D32, 26);
        }
        if (btnEditFiles != null) btnEditFiles.setText(I18nManager.get("edit"));
        
        updateStatus();
    }

    /**
     * 次要按钮底色：动态取色开启时按系统 accent1 的容器色重建（圆角与按压态保留），
     * 关闭时沿用原来的 drawable，行为与旧版一致。
     */
    /**
     * 发送按钮：动态取色可用时用主色（按下态取深一档），不可用时保持原来那套蓝
     * （#1976D2 / 按下 #1565C0），避免"没取到色就变成别的颜色"。
     */
    /**
     * 主操作按钮的统一样式（启动/停止、发送、追加都走这里）：
     * 动态取色可用 → 主色底 + 按下态深/浅一档，文字按亮度取黑/白；
     * 不可用 → 回到各自原来的背景 + 白字，不会出现"半截动态半截静态"。
     */
    private void stylePrimaryPill(android.widget.TextView v, boolean isDark,
                                  int fallbackRes, int fallbackPressed, int radiusDp) {
        if (v == null) return;
        if (!org.watchsend.uikit.UikitColor.isDynamicColorEnabled(this)) {
            v.setBackgroundResource(fallbackRes);
            v.setTextColor(0xFFFFFFFF);
            return;
        }
        int radius = dp(radiusDp);
        android.graphics.drawable.GradientDrawable n = new android.graphics.drawable.GradientDrawable();
        n.setCornerRadius(radius);
        n.setColor(org.watchsend.uikit.UikitColor.getPrimaryColor(this));
        android.graphics.drawable.GradientDrawable p = new android.graphics.drawable.GradientDrawable();
        p.setCornerRadius(radius);
        p.setColor(org.watchsend.uikit.UikitColor.getToneColor(this, isDark,
                "system_accent1_700", "system_accent1_300", fallbackPressed));
        android.graphics.drawable.StateListDrawable sl = new android.graphics.drawable.StateListDrawable();
        sl.addState(new int[]{android.R.attr.state_pressed}, p);
        sl.addState(new int[0], n);
        v.setBackground(sl);
        v.setTextColor(org.watchsend.uikit.UikitColor.getOnPrimaryColor(this));
    }

    private void applySendButtonStyle(boolean isDark) {
        stylePrimaryPill(btnSend, isDark, R.drawable.watch_btn_send, 0xFF1565C0, 26);
    }

    /** 启动/停止大按钮：动态色关闭时回到原来的 watch_btn_primary 绿。 */
    private void applyPrimaryToToggleButton() {
        stylePrimaryPill(toggleBtn, ThemeUtils.isDarkMode(this),
                R.drawable.watch_btn_primary, 0xFF2E7D32, 26);
    }

    private void setSecondaryBg(android.widget.TextView v, boolean isDark, boolean dynamic, int bgRes) {
        if (!dynamic) { v.setBackgroundResource(bgRes); return; }
        int radius = (int) (23 * getResources().getDisplayMetrics().density);
        android.graphics.drawable.GradientDrawable normal = new android.graphics.drawable.GradientDrawable();
        normal.setCornerRadius(radius);
        normal.setColor(org.watchsend.uikit.UikitColor.getContainerColor(this, isDark));
        android.graphics.drawable.GradientDrawable pressed = new android.graphics.drawable.GradientDrawable();
        pressed.setCornerRadius(radius);
        pressed.setColor(org.watchsend.uikit.UikitColor.getContainerPressedColor(this, isDark));
        android.graphics.drawable.StateListDrawable sl = new android.graphics.drawable.StateListDrawable();
        sl.addState(new int[]{android.R.attr.state_pressed}, pressed);
        sl.addState(new int[0], normal);
        v.setBackground(sl);
    }

    /**
     * 统一读"服务实际监听的端口"。
     * 1.22.7：首页 IP 行、点击复制、二维码/大字地址此前都写死 53317，
     * 用户在设置里把端口改成别的（如 5555）后，服务按新端口起来，界面却仍显示 53317，
     * 照着这个地址去连必然连不上，还以为服务没启动。
     */
    private int svcPort() {
        return getSharedPreferences("oldsend", MODE_PRIVATE).getInt("port", Protocol.DEFAULT_PORT);
    }

    private void updateStatus() {        if (status == null) return;
        String ip = OldSendService.getLocalIp();
        if (ip != null && ip.length() > 15) ip = ip.substring(0, 12) + "...";
        status.setText(running ? I18nManager.get("running") : I18nManager.get("stopped"));
        statusIp.setText(I18nManager.get("ip_prefix") + ip + ":" + svcPort());
        if (statusHint != null) statusHint.setText(I18nManager.get("home_hint"));
    }

    private void checkAndRequestPermission() {
        if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.READ_EXTERNAL_STORAGE, android.Manifest.permission.WRITE_EXTERNAL_STORAGE}, 1001);
        }
    }

    private void toggleService() {
        // 1.22.5：startService/stopService 在定制 ROM 上会抛（后台启动被限制、组件被裁剪）。
        // 原来没有兜底，用户点了「启动」看到的就是一次「应用已停止运行」，且没有任何原因提示。
        try {
            // 1.22.7：停止改走 OldSendService.stopServer()，先标记「用户主动停」再 stopService，
            // 否则自愈闹钟会把刚关掉的服务 15 分钟内又拉起来，用户以为「关了没反应」。
            if (running) { OldSendService.stopServer(this); running = false; }
            else { startService(new Intent(this, OldSendService.class)); running = true; }
        } catch (Throwable t) {
            running = false;
            OldSendService.logThrow("启动/停止服务", t);
            toast(I18nManager.get("start_failed"));
        }

        // 应用 MD3 动态主色到主操作按钮（不再用"是否等于默认绿"判断，
        // 壁纸取色落在绿色系时旧写法会把动态色整块跳过）
        applyPrimaryToToggleButton();

        updateStatus();
        applyI18n();
    }

    private void showSendTypeDialog(final boolean isAppend) {
        currentAppendState = isAppend;
        final String[] items = {
            I18nManager.get("file"), I18nManager.get("media"), I18nManager.get("app"),
            I18nManager.get("folder"), I18nManager.get("text"), I18nManager.get("clipboard"),
            // 1.16.0：常用短语——常发的 Wi-Fi 密码/地址不用每次在小键盘上重敲
            I18nManager.get("text_tpl")
        };
        UikitFullListActivity.show(this, I18nManager.get("send_file_title"), items, 5001);
    }

    private void pickFile(boolean isMedia, boolean append) {
        pendingAppend = append;
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("*/*");
        i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        if (isMedia) i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"image/*","video/*","audio/*"});
        startActivityForResult(Intent.createChooser(i, "Select"), isMedia ? REQ_MEDIA : REQ_FILE);
    }

    private void pickApp(boolean append) {
        pendingAppend = append;
        PackageManager pm = getPackageManager();
        List<PackageInfo> packages = pm.getInstalledPackages(0);
        final List<ApplicationInfo> apps = new ArrayList<ApplicationInfo>();
        List<String> names = new ArrayList<String>();
        for (PackageInfo pkg : packages) {
            ApplicationInfo app = pkg.applicationInfo;
            if ((app.flags & ApplicationInfo.FLAG_SYSTEM) == 0) {
                apps.add(app); names.add(app.loadLabel(pm).toString());
            }
        }
        if (names.isEmpty()) { toast(I18nManager.get("no_app")); return; }
        pendingApps = apps;
        UikitFullListActivity.show(this, I18nManager.get("select_app"), names.toArray(new String[0]), 5010);
    }

    private void pickFolder(boolean append) {
        pendingAppend = append;
        showFolderSelector(android.os.Environment.getExternalStorageDirectory());
    }

    private void showFolderSelector(final File dir) {
        final File[] files = dir.listFiles();
        if (files == null) return;
        List<String> folderNames = new ArrayList<String>();
        final List<File> folders = new ArrayList<File>();
        folderNames.add(I18nManager.get("select_folder_send"));
        for (File f : files) {
            if (f.isDirectory() && !f.isHidden()) {
                folderNames.add(I18nManager.get("folder_prefix") + f.getName());
                folders.add(f);
            }
        }
        pendingFolderDir = dir;
        pendingFolders = folders;
        UikitFullListActivity.show(this, dir.getName().isEmpty() ? "/" : dir.getName(), folderNames.toArray(new String[0]), 5011);
    }

    private void getAllFiles(File dir, List<File> out) {
        File[] fs = dir.listFiles(); if (fs == null) return;
        for (File f : fs) { if (f.isDirectory()) getAllFiles(f, out); else out.add(f); }
    }

    private void showSendTextDialog(final boolean append) {
        pendingAppend = append;
        UikitFullInputActivity.show(this, I18nManager.get("input_text"), "", null, 5015);
    }

    /**
     * 1.16.0：常用短语选择。
     * 没有短语时直接提示，不弹一个空列表——手表上点来点去很费劲。
     */
    private void showTemplatePicker() {
        java.util.List<String> tpls = org.watchsend.util.TextTemplates.list(this);
        if (tpls.isEmpty()) {
            toast(I18nManager.get("tpl_empty"));
            return;
        }
        UikitFullListActivity.show(this, I18nManager.get("text_tpl"),
                tpls.toArray(new String[tpls.size()]), 5002);
    }

    /** 把一段文本写成临时 txt 进待发列表，文本输入与短语选择共用这一条路径。 */
    private void sendTextAsFile(String text) {
        if (text == null || text.length() == 0) return;
        try {
            File f = new File(getCacheDir(), "text_" + System.currentTimeMillis() + ".txt");
            FileOutputStream fos = new FileOutputStream(f);
            fos.write(text.getBytes("UTF-8"));
            fos.close();
            // 1.15.0 的历史只记用户手打的文本；1.16.0 短语发送也记一条，方便回看
            try { org.watchsend.util.TextHistory.add(this, text); } catch (Throwable ignored) {}
            if (!pendingAppend) pendingUris.clear();
            pendingUris.add(Uri.fromFile(f));
            onFilesPicked();
        } catch (Exception e) {
            toast(I18nManager.get("save_fail"));
        }
    }

    private void sendClipboard(final boolean append) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        ClipData clip = cm.getPrimaryClip();
        if (clip != null && clip.getItemCount() > 0) {
            CharSequence text = clip.getItemAt(0).coerceToText(this);
            if (text != null && text.length() > 0) {
                try {
                    File f = new File(getCacheDir(), "clip_" + System.currentTimeMillis() + ".txt");
                    FileOutputStream fos = new FileOutputStream(f);
                    fos.write(text.toString().getBytes("UTF-8")); fos.close();
                    // 1.15.0：文本发送历史（开关 text_history），最多 20 条，去重后置顶
                    try { org.watchsend.util.TextHistory.add(this, text.toString()); } catch (Throwable ignored) {}
                    if (!append) pendingUris.clear();
                    pendingUris.add(Uri.fromFile(f));
                    onFilesPicked();
                    return;
                } catch (Exception ignored) {}
            }
        }
        toast(I18nManager.get("clipboard_empty"));
    }

    private void onFilesPicked() {
        if (historyMode) exitHistoryMode();
        updateSelectedFilesUI();
        log("Selected " + pendingUris.size() + " files");
    }

    private void updateSelectedFilesUI() {
        if (pendingUris == null || pendingUris.isEmpty()) {
            if (layoutSelectedFiles != null) layoutSelectedFiles.setVisibility(View.GONE);
        } else {
            if (layoutSelectedFiles != null) layoutSelectedFiles.setVisibility(View.VISIBLE);
            long totalSize = 0;
            for (Uri u : pendingUris) {
                try {
                    android.database.Cursor c = getContentResolver().query(u, null, null, null, null);
                    if (c != null && c.moveToFirst()) {
                        int sizeIdx = c.getColumnIndex(android.provider.OpenableColumns.SIZE);
                        if (sizeIdx != -1) totalSize += c.getLong(sizeIdx);
                        c.close();
                    }
                } catch (Exception ignored) {}
            }
            String sizeStr = org.watchsend.util.SizeFmt.size(totalSize);
            if (tvSelectedFile != null) {
                tvSelectedFile.setText(String.format(java.util.Locale.US, I18nManager.get("selected_files_fmt"), pendingUris.size(), (totalSize > 0 ? sizeStr : I18nManager.get("unknown_size"))));
            }
        }
    }

    

        

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == 5020) {
            if (adapter != null) adapter.notifyDataSetChanged();
            return;
        }
        // 5030 长按设备菜单：设备详情 / 发给全部在线设备
        if (requestCode == 5030 && resultCode == RESULT_OK && data != null) {
            int p = data.getIntExtra(UikitFullListActivity.EXTRA_RESULT_INDEX, -1);
            if (p == 0 && pendingMenuDevice != null) {
                org.watchsend.watch.DeviceDetailActivity.show(MainActivity.this, pendingMenuDevice, 5020);
            } else if (p == 1) {
                if (pendingUris.isEmpty()) { toast(I18nManager.get("not_selected")); return; }
                java.util.ArrayList<Device> all = new java.util.ArrayList<Device>(DeviceStore.get().snapshot());
                if (all.size() <= 1) { toast(I18nManager.get("no_device")); return; }
                confirmThenSend(all);
            }
            return;
        }
        // 5021 已选文件确认页回包
        if (requestCode == 5021 && resultCode == RESULT_OK && data != null) {
            int[] kept = data.getIntArrayExtra(org.watchsend.watch.SelectedFilesActivity.EXTRA_RESULT_KEPT);
            if (kept != null && kept.length > 0) {
                ArrayList<Uri> filtered = new ArrayList<Uri>();
                for (int idx : kept) if (idx >= 0 && idx < pendingUris.size()) filtered.add(pendingUris.get(idx));
                pendingUris.clear();
                pendingUris.addAll(filtered);
                if (pendingSendDevice != null) startTransfer(pendingSendDevice);
            }
            return;
        }

        // 5001 主类型选择列表
        if (requestCode == 5001 && resultCode == RESULT_OK) {
            int pos = data.getIntExtra(UikitFullListActivity.EXTRA_RESULT_INDEX, -1);
            if (pos >= 0) {
                if (pos == 0) pickFile(false, currentAppendState);
                else if (pos == 1) pickFile(true, currentAppendState);
                else if (pos == 2) pickApp(currentAppendState);
                else if (pos == 3) pickFolder(currentAppendState);
                else if (pos == 4) showSendTextDialog(currentAppendState);
                else if (pos == 5) sendClipboard(currentAppendState);
                else if (pos == 6) showTemplatePicker();
            }
            return;
        }

        // 5002 常用短语选择（1.16.0）
        if (requestCode == 5002 && resultCode == RESULT_OK) {
            int pos = data.getIntExtra(UikitFullListActivity.EXTRA_RESULT_INDEX, -1);
            java.util.List<String> tpls = org.watchsend.util.TextTemplates.list(this);
            if (pos >= 0 && pos < tpls.size()) sendTextAsFile(tpls.get(pos));
            return;
        }

        // 5010 选择应用
        if (requestCode == 5010 && resultCode == RESULT_OK) {
            int pos = data.getIntExtra(UikitFullListActivity.EXTRA_RESULT_INDEX, -1);
            if (pos >= 0 && pendingApps != null && pos < pendingApps.size()) {
                if (!pendingAppend) pendingUris.clear();
                pendingUris.add(Uri.fromFile(new File(pendingApps.get(pos).sourceDir)));
                onFilesPicked();
            }
            return;
        }

        // 5011 文件夹选择
        if (requestCode == 5011 && resultCode == RESULT_OK) {
            int pos = data.getIntExtra(UikitFullListActivity.EXTRA_RESULT_INDEX, -1);
            if (pos == 0) {
                List<File> all = new ArrayList<File>();
                getAllFiles(pendingFolderDir, all);
                if (all.isEmpty()) { toast(I18nManager.get("empty_folder")); return; }
                if (!pendingAppend) pendingUris.clear();
                for (File f : all) pendingUris.add(Uri.fromFile(f));
                onFilesPicked();
            } else if (pos > 0 && pendingFolders != null && pos - 1 < pendingFolders.size()) {
                showFolderSelector(pendingFolders.get(pos - 1));
            }
            return;
        }

        // 5012 手动添加 IP
        if (requestCode == 5012 && resultCode == RESULT_OK) {
            String text = data.getStringExtra(UikitFullInputActivity.EXTRA_RESULT_TEXT);
            if (text != null && text.length() > 0) {
                String ip = text.trim();
                if (!ip.matches("^([01]?\\d\\d?|2[0-4]\\d|25[0-5])\\.([01]?\\d\\d?|2[0-4]\\d|25[0-5])\\.([01]?\\d\\d?|2[0-4]\\d|25[0-5])\\.([01]?\\d\\d?|2[0-4]\\d|25[0-5])$")) {
                    toast(I18nManager.get("ip_format_error")); return;
                }
                Device d = new Device();
                d.alias = I18nManager.get("manual_device");
                d.ip = ip; d.port = 53317; d.https = false;
                DeviceStore.get().addDevice(d);
                log("Manual add: " + ip);
            }
            return;
        }

        // 5013 设备菜单：白名单 / 黑名单 / 收藏
        if (requestCode == 5013 && resultCode == RESULT_OK) {
            int p = data.getIntExtra(UikitFullListActivity.EXTRA_RESULT_INDEX, -1);
            if (p == 0) {
                toggleList("whitelist", pendingAclFp, pendingAclIsWl);
            } else if (p == 1) {
                toggleList("blacklist", pendingAclFp, pendingAclIsBl);
            } else if (p == 2) {
                boolean added = FavoritesStore.toggle(pendingAclFp, pendingDeviceAlias, pendingDeviceIp, pendingDevicePort);
                toast(added ? I18nManager.get("favorite_added") : I18nManager.get("favorite_removed"));
            }
            return;
        }

        // 5014 历史记录菜单
        if (requestCode == 5014 && resultCode == RESULT_OK) {
            int p = data.getIntExtra(UikitFullListActivity.EXTRA_RESULT_INDEX, -1);
            // 首位是"重新发送"，其余索引整体后移一位
            int shareIdx = pendingHistoryIsZip ? 2 : 1;
            int delIdx = pendingHistoryIsZip ? 3 : 2;
            if (p == 0) {
                // 重新发送：直接把历史里的文件塞回待发送列表，退回设备列表让用户点设备即可
                if (pendingHistoryFile == null || !pendingHistoryFile.exists() || pendingHistoryFile.length() <= 0) {
                    toast(I18nManager.get("file_not_found"));
                } else if (pendingUris == null) {
                    toast(I18nManager.get("file_not_found"));
                } else {
                    File f = pendingHistoryFile;
                    // 部分历史条目是解压后的目录（path 指向目录时不能当文件发）
                    if (f.isDirectory()) {
                        toast(I18nManager.get("file_not_found"));
                        return;
                    }
                    exitHistoryMode();
                    pendingUris.clear();
                    pendingUris.add(android.net.Uri.fromFile(f));
                    onFilesPicked();
                    toast(I18nManager.get("choose_device_to_send"));
                }
            } else if (pendingHistoryIsZip && p == 1) {
                toast(I18nManager.get("unzipping"));
                new Thread(new Runnable() {
                    public void run() {
                        final boolean ok = org.watchsend.util.ZipUtils.unzip(pendingHistoryFile, pendingHistoryFile.getParentFile());
                        handler.post(new Runnable() {
                            public void run() { toast(ok ? I18nManager.get("unzip_ok") : I18nManager.get("unzip_fail")); }
                        });
                    }
                }).start();
            } else if (p == shareIdx) {
                if (pendingHistoryFile.exists()) {
                    Intent i = new Intent(Intent.ACTION_SEND);
                    i.setType("*/*");
                    // 同样避开 file:// 暴露（Android 7+ 会抛 FileUriExposedException）
                    android.net.Uri uri = org.watchsend.util.SafeFileUri.uriFor(MainActivity.this, pendingHistoryFile);
                    i.putExtra(Intent.EXTRA_STREAM, uri);
                    // 关键：系统只按 data/ClipData 授予临时读权限，仅塞 EXTRA_STREAM 时
                    // 接收方拿到 Uri 之后读会抛 SecurityException（分享看起来成功、实际打不开）
                    i.setClipData(android.content.ClipData.newRawUri("", uri));
                    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(Intent.createChooser(i, I18nManager.get("share_file")));
                } else toast(I18nManager.get("file_not_found"));
            } else if (p == delIdx) {
                UikitFullConfirmActivity.show(this, I18nManager.get("delete_record"), I18nManager.get("delete_confirm"), 5016);
            }
            return;
        }

        // 5015 发送文本
        if (requestCode == 5015 && resultCode == RESULT_OK) {
            String text = data.getStringExtra(UikitFullInputActivity.EXTRA_RESULT_TEXT);
            if (text == null || text.length() == 0) return;
            sendTextAsFile(text);
            return;
        }

        // 5041 待重发确认：确认后直接把队列里那台设备的文件重发一遍
        if (requestCode == 5041) {
            if (resultCode == RESULT_OK) startResend();
            else org.watchsend.transfer.ResendQueue.clear(this);
            return;
        }

        // 5016 确认删除历史记录
        if (requestCode == 5016 && resultCode == RESULT_OK) {            HistoryStore.get().remove(MainActivity.this, historyPaths.get(pendingHistoryPos));
            refreshHistory();
            return;
        }

        // 5002 日志 / 5017 URL 展示：纯展示，无需后续处理
        if (requestCode == 5002 || requestCode == 5017) return;

        // 原有系统文件选择
        if ((requestCode != REQ_FILE && requestCode != REQ_MEDIA) || resultCode != RESULT_OK || data == null) return;
        if (!pendingAppend) pendingUris.clear();
        if (data.getClipData() != null) {
            int count = data.getClipData().getItemCount();
            for (int i = 0; i < count; i++) pendingUris.add(data.getClipData().getItemAt(i).getUri());
        } else if (data.getData() != null) pendingUris.add(data.getData());
        onFilesPicked();
    }

    private Device pendingSendDevice = null;

    /** 长按“发送”：把当前剪贴板文本直接推给上次发送过的设备。 */
    private void sendClipboardToLast() {
        org.watchsend.watch.WatchHardwareUtils.vibrate(this, org.watchsend.watch.WatchHardwareUtils.HAPTIC_LIGHT);
        Device last = org.watchsend.transfer.ResendQueue.lastDevice(this);
        if (last == null) { toast(I18nManager.get("no_device")); return; }
        String text = null;
        try {
            android.content.ClipboardManager cm =
                    (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null && cm.hasPrimaryClip() && cm.getPrimaryClip() != null
                    && cm.getPrimaryClip().getItemCount() > 0) {
                CharSequence cs = cm.getPrimaryClip().getItemAt(0).coerceToText(this);
                if (cs != null) text = cs.toString();
            }
        } catch (Throwable ignored) {}
        if (text == null || text.trim().length() == 0) { toast(I18nManager.get("clipboard_empty")); return; }
        try {
            File f = new File(getCacheDir(), "clipboard_" + System.currentTimeMillis() + ".txt");
            FileOutputStream fos = new FileOutputStream(f);
            fos.write(text.getBytes("UTF-8"));
            fos.close();
            try { org.watchsend.util.TextHistory.add(this, text); } catch (Throwable ignored) {}
            Intent i = new Intent(this, TransferActivity.class);
            i.putExtra("mode", 0);
            i.putExtra("device", last);
            ArrayList<String> paths = new ArrayList<String>();
            paths.add(f.getAbsolutePath());
            i.putStringArrayListExtra("files", paths);
            startActivity(i);
        } catch (Throwable t) {
            toast("Error: " + t);
        }
    }

    /**
     * 上次发送有失败文件时，进来问一句要不要重发（1.12.0 待重发队列的入口）。
     *
     * 1.19.0：不只报"失败了"，把上次的失败归类翻译成一句能照做的下一步。
     * 手表屏幕就这么点，所以只给一条最相关的建议，不铺排查清单。
     */
    private void maybePromptResend() {
        try {
            java.util.List<org.watchsend.transfer.ResendQueue.Entry> entries =
                    org.watchsend.transfer.ResendQueue.list(this);
            if (entries.isEmpty()) return;
            int n = 0;
            for (org.watchsend.transfer.ResendQueue.Entry en : entries) n += en.size();
            if (n <= 0) return;
            org.watchsend.transfer.ResendQueue.Entry e = entries.get(0);
            String reason = (e.reason == null || e.reason.length() == 0)
                    ? "" : I18nManager.get(e.reason);
            String advice = adviceFor(e.reason);
            String msg = String.format(java.util.Locale.US, I18nManager.get("resend_queue_fmt"), n)
                    + (reason.length() > 0 ? "\n" + reason : "")
                    + (advice.length() > 0 ? "\n" + advice : "");
            org.watchsend.uikit.UikitFullConfirmActivity.show(this,
                    I18nManager.get("resend_queue"), msg, 5041);
        } catch (Throwable ignored) {}
    }

    /** 失败归类 → 下一步动作。键名见 Uploader.classify()。 */
    private String adviceFor(String reason) {
        if ("reason_timeout".equals(reason)) return I18nManager.get("advice_timeout");
        if ("reason_nospace".equals(reason)) return I18nManager.get("advice_nospace");
        if ("reason_pin".equals(reason)) return I18nManager.get("advice_pin");
        if ("reason_rejected".equals(reason)) return I18nManager.get("advice_rejected");
        return I18nManager.get("advice_generic");
    }

    private void startResend() {
        try {
            java.util.List<org.watchsend.transfer.ResendQueue.Entry> entries =
                    org.watchsend.transfer.ResendQueue.list(this);
            if (entries.isEmpty()) return;
            org.watchsend.transfer.ResendQueue.Entry e = entries.get(0);
            Intent i = new Intent(this, TransferActivity.class);
            i.putExtra("mode", 0);
            i.putExtra("device", e.device);
            i.putStringArrayListExtra("files", new ArrayList<String>(e.paths));
            startActivity(i);
        } catch (Throwable t) {
            toast("Error: " + t);
        }
    }

    /** 官方 selected_files_page 语义：先把要发的清单摆出来，可逐个移除，再确认。 */
    private void sendToDevice(final Device device) {
        java.util.ArrayList<Device> one = new java.util.ArrayList<Device>();
        one.add(device);
        // 记住这台：长按“发送”发剪贴板时不用再选一次设备
        try { org.watchsend.transfer.ResendQueue.setLastDevice(this, device); } catch (Throwable ignored) {}
        confirmThenSend(one);
    }

    /** 选定设备集合后先走一次已选文件确认页，再进传输页（一对多与单发共用）。 */
    private void confirmThenSend(final java.util.ArrayList<Device> targets) {
        if (pendingUris.isEmpty() || targets == null || targets.isEmpty()) return;
        pendingSendDevices.clear();
        pendingSendDevices.addAll(targets);
        pendingSendDevice = targets.get(0);
        // 一对多也把第一台记为"上次设备"，长按发送才有着落
        try { org.watchsend.transfer.ResendQueue.setLastDevice(this, targets.get(0)); } catch (Throwable ignored) {}
        try {
            ArrayList<String> names = new ArrayList<String>();
            long[] sizes = new long[pendingUris.size()];
            for (int i = 0; i < pendingUris.size(); i++) {
                Uri u = pendingUris.get(i);
                names.add(queryDisplayName(u));
                sizes[i] = sizeOf(u);
            }
            org.watchsend.watch.SelectedFilesActivity.show(this, names, sizes, 5021);
        } catch (Throwable t) {
            // 取名字/大小失败就直接走原流程，不能让确认页挡住发送
            startTransfer(targets.get(0));
        }
    }

    private long sizeOf(Uri u) {
        try {
            if ("file".equals(u.getScheme())) return new File(u.getPath()).length();
            android.content.res.AssetFileDescriptor fd = getContentResolver().openAssetFileDescriptor(u, "r");
            if (fd != null) { long len = fd.getLength(); fd.close(); return len; }
        } catch (Throwable ignored) {}
        return 0;
    }

    private void startTransfer(final Device device) {
        final java.util.ArrayList<Device> targets =
                pendingSendDevices.isEmpty() ? null : new java.util.ArrayList<Device>(pendingSendDevices);
        new Thread(new Runnable() {
            public void run() {
                final List<File> files = new ArrayList<File>();
                for (Uri u : pendingUris) {
                    try {
                        File cached = copyToCache(u, queryDisplayName(u));
                        // 开了"发送前压缩图片"时，图片在这里就缩小，后续传输拿到的是小图
                        files.add(org.watchsend.util.ImageCompressor.maybeCompress(MainActivity.this, cached));
                    } catch (Exception e) { log("Read failed: " + e); }
                }
                runOnUiThread(new Runnable() {
                    public void run() {
                        pendingUris.clear();
                        updateSelectedFilesUI();
                        Intent i = new Intent(MainActivity.this, TransferActivity.class);
                        i.putExtra("mode", 0);
                        i.putExtra("device", device);
                        ArrayList<String> paths = new ArrayList<String>();
                        for (File f : files) paths.add(f.getAbsolutePath());
                        i.putStringArrayListExtra("files", paths);
                        if (targets != null && targets.size() > 1) {
                            i.putExtra("devices", new java.util.ArrayList<Device>(targets));
                        }
                        startActivity(i);
                    }
                });
            }
        }).start();
    }

    private String queryDisplayName(Uri uri) {
        if ("file".equals(uri.getScheme())) return new File(uri.getPath()).getName();
        String name = null; android.database.Cursor c = null;
        try { c = getContentResolver().query(uri, new String[]{"_display_name"}, null, null, null); if (c != null && c.moveToFirst()) name = c.getString(0); }
        catch (Exception ignored) {} finally { if (c != null) try { c.close(); } catch (Exception ignored) {} }
        if (name == null) name = uri.getLastPathSegment();
        return name == null ? "file" : name;
    }

    private File copyToCache(Uri uri, String name) throws Exception {
        if ("file".equals(uri.getScheme())) return new File(uri.getPath());
        InputStream in = getContentResolver().openInputStream(uri);
        String safe = name.replace("/", "_").replace("\\","_").replace(":","_").replace("*","_").replace("?","_").replace("\"","_").replace("<","_").replace(">","_").replace("|","_");
        File out = new File(getCacheDir(), safe);
        FileOutputStream fos = new FileOutputStream(out);
        byte[] buf = new byte[65536]; int n;
        while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
        in.close(); fos.close();
        return out;
    }

    private void doScan() {
        log("Scanning..."); toast(I18nManager.get("empty_scanning"));
        MulticastScanner.scanAsync(new MulticastScanner.Callback() {
            public void onDevice(Device d) { DeviceStore.get().addDevice(d); log("Found: " + d.alias); }
            public void onFinished() { log("Scan finished"); }
        });
    }

    private void showManualIpDialog() {
        UikitFullInputActivity.show(this, I18nManager.get("input_address"), "", null, 5012);
    }

    private void showAclMenu(final Device d) {
        pendingAclFp = d.identity();
        pendingAclIsWl = OldSendService.getPrefStringGlobal("whitelist", "").contains(pendingAclFp);
        pendingAclIsBl = OldSendService.getPrefStringGlobal("blacklist", "").contains(pendingAclFp);
        pendingDeviceAlias = d.alias;
        pendingDeviceIp = d.ip;
        pendingDevicePort = d.port;
        boolean fav = FavoritesStore.isFavorite(pendingAclFp);
        String[] items = new String[]{
            pendingAclIsWl ? I18nManager.get("remove_whitelist") : I18nManager.get("add_whitelist"),
            pendingAclIsBl ? I18nManager.get("remove_blacklist") : I18nManager.get("add_blacklist"),
            fav ? I18nManager.get("remove_favorite") : I18nManager.get("add_favorite")
        };
        UikitFullListActivity.show(this, d.alias, items, 5013);
    }

    private void toggleList(String key, String fp, boolean exists) {
        String current = OldSendService.getPrefStringGlobal(key, "");
        if (exists) current = current.replace(fp + ",", "").replace(fp, "");
        else current += fp + ",";
        getSharedPreferences("oldsend", MODE_PRIVATE).edit().putString(key, current).commit();
        toast(exists ? I18nManager.get("removed") : I18nManager.get("added_to_list"));
    }

    private void toggleHistory() {
        if (historyMode) exitHistoryMode(); else enterHistoryMode();
    }

    private void enterHistoryMode() {
        historyMode = true;
        btnHistory.setText(I18nManager.get("return_to_devices"));
        deviceList.setAdapter(historyAdapter);
        refreshHistory();
        setListViewHeightBasedOnChildren(deviceList);
    }

    private void exitHistoryMode() {
        historyMode = false;
        btnHistory.setText(I18nManager.get("record"));
        deviceList.setAdapter(adapter);
        refreshDevices();
    }

    private void refreshHistory() {
        historyAdapter.clear(); historyPaths.clear();
        List<HistoryStore.Record> list = HistoryStore.get().snapshot();
        for (HistoryStore.Record r : list) {
            String sizeStr = org.watchsend.util.SizeFmt.size(r.size);
            String when = r.ts > 0 ? org.watchsend.util.DateFmt.shortDateTime(r.ts) : r.time;
            historyAdapter.add(when + " · " + r.fileName + "\n" + sizeStr);
            historyPaths.add(r.path);
        }
        historyAdapter.notifyDataSetChanged();
        emptyHint.setText(historyPaths.isEmpty() ? I18nManager.get("no_record") : "");
        emptyHint.setVisibility(historyPaths.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void openHistoryFile(int pos) {
        File f = new File(historyPaths.get(pos));
        if (!f.exists()) { toast(I18nManager.get("file_not_found")); return; }
        // 类型推断走 util/MimeOpen（对齐 LocalSend 上游 FileOpener.kt commit 033d975）。
        // 原来这里硬写 "application/*"——它不是合法 MIME，系统只按前缀匹配，等于让查看器瞎猜。
        if (!org.watchsend.util.MimeOpen.view(this, f)) {
            toast(I18nManager.get("cannot_open"));
        }
    }


    private void showBigUrlDialog() {
        String ip = OldSendService.getLocalIp();
        String url = "http://" + ip + ":" + svcPort();
        // 官方 web_share_page 的二维码：电脑摄像头直接扫，省去在手表上抄地址
        org.watchsend.watch.WebShareQrActivity.show(this, url);
    }

    private void showHistoryMenu(final int pos) {
        final File f = new File(historyPaths.get(pos));
        final boolean isZip = f.exists() && f.getName().toLowerCase().endsWith(".zip");
        pendingHistoryFile = f;
        pendingHistoryIsZip = isZip;
        pendingHistoryPos = pos;
        // 首位固定"重新发送"：历史记录里最常用的动作，省掉重新选文件的四五步
        String[] items = isZip ?
            new String[]{I18nManager.get("resend"), I18nManager.get("unzip"), I18nManager.get("share_file"), I18nManager.get("delete_record")} :
            new String[]{I18nManager.get("resend"), I18nManager.get("share_file"), I18nManager.get("delete_record")};
        UikitFullListActivity.show(this, historyAdapter.getItem(pos).split("\n")[0], items, 5014);
    }

    private void showLogDialog() {
        // 1.22.5：上次若崩过，把崩溃报告顶在业务日志前面。
        // 用户反馈闪退时往往只会说「点了就没了」，这段堆栈才是能定位的东西。
        StringBuilder sb = new StringBuilder();
        String crash = org.watchsend.util.CrashLog.read(this);
        if (crash.length() > 0) sb.append(crash).append("\n");
        sb.append(logCache.toString());
        UikitFullTextActivity.show(this, I18nManager.get("log"), sb.toString(), I18nManager.get("confirm"), false, true, 5002);
    }

    public void onChanged() { if (!historyMode) refreshDevices(); }

    private void refreshDevices() {
        if (historyMode) return;
        adapter.setData(DeviceStore.get().snapshot());
        emptyHint.setVisibility(adapter.getCount() == 0 ? View.VISIBLE : View.GONE);
        setListViewHeightBasedOnChildren(deviceList);
    }

    private void setListViewHeightBasedOnChildren(ListView lv) {
        ListAdapter la = lv.getAdapter(); if (la == null) return;
        int total = 0;
        for (int i = 0; i < la.getCount(); i++) {
            View item = la.getView(i, null, lv);
            item.measure(0, 0); total += item.getMeasuredHeight();
        }
        ViewGroup.LayoutParams lp = lv.getLayoutParams();
        lp.height = total + lv.getDividerHeight() * Math.max(0, la.getCount() - 1);
        lv.setLayoutParams(lp);
    }

    public void log(final String msg) {
        handler.post(new Runnable() {
            public void run() {
                logCache.append(msg).append("\n");
                if (logCache.length() > 4000) logCache.delete(0, logCache.length() - 4000);
                // 若日志页正处于打开的实时模式，同步追加并滚动到底部
                UikitFullTextActivity live = UikitFullTextActivity.getLiveInstance();
                if (live != null) live.appendLive(msg + "\n");
            }
        });
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    /**
     * 1.22.9：升级后的一次性「更新内容」提示。
     *
     * 设计取舍：
     *  - 只比版本号、只提示一次：上次记住的版本 < 当前版本才出现；首次安装只记版本不提示，
     *    否则新用户第一次打开就多一步要关；
     *  - 说明文案来自 assets/whatsnew.txt（很短的曲线），不做 Markdown 渲染，
     *    解析失败就直接不显示，保证主界面启动不受影响；
     *  - 点整行 = 已读并打开全屏说明（复用 UikitFullTextActivity，单列滚动，圆屏可读）；
     *  - 点 ✕ = 只关提示，同版本不再出现（写 dismissed 版本号）。
     */
    private void setupWhatsNew(boolean isDark) {
        try {
            cardWhatsNew = (LinearLayout) findViewById(R.id.card_whats_new);
            whatsNewText = (TextView) findViewById(R.id.whats_new_text);
            whatsNewClose = (TextView) findViewById(R.id.whats_new_close);
            if (cardWhatsNew == null || whatsNewText == null) return;
            if (isDark) cardWhatsNew.setBackgroundResource(R.drawable.watch_card_dark);

            final String current = BuildConfig.VERSION_NAME;
            final String pending = org.watchsend.util.WhatsNewStore.pendingVersion(this, current);
            if (pending == null) return;
            final String body = org.watchsend.util.WhatsNewNotes.body(this, pending);
            if (body == null) {
                // 该版本没有说明条目：直接记为已读，避免以后每次都查一遍
                org.watchsend.util.WhatsNewStore.markSeen(this, current);
                return;
            }
            whatsNewVersion = pending;
            whatsNewText.setText(org.watchsend.util.I18nManager.get("whats_new_banner")
                    + " v" + pending + " \u00b7 "
                    + org.watchsend.util.I18nManager.get("whats_new_title") + " \u203a");
            whatsNewText.setTextColor(isDark ? 0xFFA5D6A7 : 0xFF1B5E20);
            cardWhatsNew.setVisibility(View.VISIBLE);

            cardWhatsNew.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    org.watchsend.util.WhatsNewStore.dismiss(MainActivity.this, whatsNewVersion);
                    cardWhatsNew.setVisibility(View.GONE);
                    UikitFullTextActivity.show(MainActivity.this,
                            org.watchsend.util.I18nManager.get("whats_new_title") + " v" + whatsNewVersion,
                            body, org.watchsend.util.I18nManager.get("confirm"), false, REQ_WHATSNEW);
                }
            });
            if (whatsNewClose != null) {
                whatsNewClose.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        org.watchsend.util.WhatsNewStore.dismiss(MainActivity.this, whatsNewVersion);
                        cardWhatsNew.setVisibility(View.GONE);
                    }
                });
            }
        } catch (Throwable t) {
            // 提示条属于锦上添花，任何异常都不该带崩主界面
            if (cardWhatsNew != null) cardWhatsNew.setVisibility(View.GONE);
        }
    }


    @Override protected void onNewIntent(Intent intent) { super.onNewIntent(intent); setIntent(intent); handleIntent(intent); }

    private void handleIntent(Intent intent) {
        if (intent == null) return;
        String action = intent.getAction();
        if (Intent.ACTION_SEND.equals(action)) {
            Uri uri = (Uri) intent.getParcelableExtra(Intent.EXTRA_STREAM);
            if (uri != null) { pendingUris.clear(); pendingUris.add(uri); onFilesPicked(); }
        } else if (Intent.ACTION_SEND_MULTIPLE.equals(action)) {
            ArrayList<Uri> uris = intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
            if (uris != null) { pendingUris.clear(); pendingUris.addAll(uris); onFilesPicked(); }
        }
    }

    @Override protected void onResume() {
        super.onResume();
        android.content.SharedPreferences sp = getSharedPreferences("oldsend", MODE_PRIVATE);
        String curLang = sp.getString("app_lang", "system");
        boolean curDark = ThemeUtils.isDarkMode(this);
        boolean curDynamic = org.watchsend.uikit.UikitConfig.isDynamicColorEnabled(this);
        float curScale = sp.getFloat("ui_scale", 1.0f);

        // 形状 / 下巴避让 / 低性能模式这类项用版本号统一判断：
        // 以前主界面只比对语言、深浅色、动态取色、字号，改完屏幕形状回来仍是旧布局，
        // 用户只能杀掉进程重开才看到效果（1.21.1 修正）
        if (org.watchsend.util.AppearanceEpoch.changed(this, lastAppearanceEpoch)) {
            lastAppearanceEpoch = org.watchsend.util.AppearanceEpoch.current(this);
            // 与下面语言/主题分支一致，等这一帧绘制完再重建，避免窗口还没稳定就自我重建
            new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(new Runnable() {
                public void run() {
                    recreate();
                }
            }, 100);
            return;
        }

        if (!curLang.equals(lastLang) || curDark != lastDark
                || curDynamic != lastDynamic || curScale != lastScale) {
            new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(new Runnable() {
                public void run() {
                    recreate();
                }
            }, 100);
            return;
        }
        
        applyI18n();
        updateSelectedFilesUI();
        if (!historyMode) refreshDevices();
        updateStatus();
    }

    @Override protected void onDestroy() {
        OldSendService.setSink(null);
        DeviceStore.get().setListener(null);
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
    private int dp(int val) {
        return (int)(val * getResources().getDisplayMetrics().density);
    }
}

