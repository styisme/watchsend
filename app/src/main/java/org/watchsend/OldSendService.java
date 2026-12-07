package org.watchsend;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.wifi.WifiManager;
import android.net.ConnectivityManager;
import android.net.NetworkRequest;
import android.content.BroadcastReceiver;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Collections;
import org.watchsend.api.*;
import org.watchsend.api.WebShareHandler;
import org.watchsend.discovery.MulticastListener;
import org.watchsend.http.HttpServer;
import org.watchsend.http.Router;
import org.watchsend.protocol.Identity;
import org.watchsend.model.HistoryStore;
import org.watchsend.util.I18nManager;

public class OldSendService extends Service {
    public static boolean isServiceRunning = false;
    public interface LogSink { void log(String msg); }
    private static LogSink sink;
    public static void setSink(LogSink s) { sink = s; }
    public static void log(String msg) {
        LogSink s = sink;
        if (s != null) s.log(msg);
        // 1.15.0：同时进环形缓冲/文件，锁屏或重启后还能导出排查
        try { org.watchsend.util.LogRing.append(appContext, msg); } catch (Throwable ignored) {}
    }

    /**
     * 记录一次被兜住的异常（1.22.5）。
     *
     * 不是崩溃、但同样会让功能失灵的那类失败（前台通知被 ROM 拒绝、启动某一步初始化失败），
     * 以前只有一句「启动失败: java.lang.XxxException」不带堆栈，看不出是哪一行。
     * 这里把完整堆栈塞进环形日志，用户导出后可以直接定位。
     */
    public static void logThrow(String where, Throwable t) {
        if (t == null) { log(where + " 失败: (null)"); return; }
        try {
            java.io.StringWriter sw = new java.io.StringWriter();
            java.io.PrintWriter pw = new java.io.PrintWriter(sw);
            t.printStackTrace(pw);
            pw.flush();
            log(where + " 失败: " + sw.toString());
        } catch (Throwable ignored) {
            log(where + " 失败: " + t);
        }
    }

    private HttpServer httpServer;
    private MulticastListener multicastListener;

    // ===== 空闲停服（设置项 idle_stop_server，默认关闭）=====
    /** 熄屏后静默多久停掉监听。选 3 分钟：足够覆盖"看完就熄屏"的短暂离开，又不至于半夜一直挂着。 */
    private static final long IDLE_STOP_DELAY_MS = 3L * 60 * 1000;
    /** 停服前发现仍有传输在进行时，最多再往后顺延多久一次。 */
    private static final long IDLE_STOP_RECHECK_MS = 60L * 1000;
    private final Handler idleHandler = new Handler(Looper.getMainLooper());
    private Runnable idleStopTask;
    private BroadcastReceiver screenReceiver;
    private volatile boolean listeningStopped = false;
    private volatile boolean destroyed = false;
    /** 当前正在进行的接收传输数，>0 时不允许空闲停服（否则会把传到一半的文件硬掐断）。 */
    private static volatile int activeTransfers = 0;

    public static void beginTransfer() { activeTransfers++; }
    public static void endTransfer() { if (activeTransfers > 0) activeTransfers--; }
    public static boolean hasActiveTransfer() { return activeTransfers > 0; }
    public static boolean isListeningStopped() { return sInstance != null && sInstance.listeningStopped; }
    private static volatile OldSendService sInstance;
    private WifiManager.MulticastLock multicastLock;

    // ===== 网络变化自动启停（设置项 auto_wifi）=====
    /** NetworkCallback 在 API 21 才有；用 Object 持有，避免低版本类加载时解析到不存在的类型。 */
    private Object netCallback;
    // ===== 低电量停服（设置项 battery_stop）=====
    private BroadcastReceiver batteryReceiver;
    /** 夜间静默用：每分钟对表，见 setupQuietWatcher。 */
    private BroadcastReceiver timeReceiver;
    /** 当前这次"停监听"是静默造成的，而不是低电量/熄屏空闲造成的。 */
    private volatile boolean stoppedByQuiet = false;
    private static final int LOW_BATTERY_LIMIT = 15;
    private static final int LOW_BATTERY_NOTIFY_ID = 101;

    public static boolean getPrefBooleanGlobal(String key, boolean def) {
        Context ctx = getContext();
        if (ctx == null) return def;
        return ctx.getSharedPreferences("oldsend", Context.MODE_PRIVATE).getBoolean(key, def);
    }
    
    public static String getPrefStringGlobal(String key, String def) {
        Context ctx = getContext();
        if (ctx == null) return def;
        return ctx.getSharedPreferences("oldsend", Context.MODE_PRIVATE).getString(key, def);
    }
    
    /** 默认 PIN，必须与设置页展示/编辑用的默认值一致（此前这里是 1234、设置页显示 0000，用户照着输必然 401）。 */
    public static final String DEFAULT_PIN = "0000";

    public static String getPin() {
        Context ctx = getContext();
        if (ctx == null) return "0000";
        return ctx.getSharedPreferences("oldsend", Context.MODE_PRIVATE).getString("pin_code", DEFAULT_PIN);
    }

    private static Context appContext;
    public static Context getContext() { return appContext; }

    /** 1.14.0 通知栏进度条上的"取消"走这里（只对发送有效，接收由对端控制）。 */
    public static final String ACTION_CANCEL_TRANSFER = "org.watchsend.service.CANCEL_TRANSFER";
    /** 1.15.0 通知栏上的暂停/继续（发送侧才有意义，接收节奏在对端手里）。 */
    public static final String ACTION_PAUSE_TRANSFER = "org.watchsend.service.PAUSE_TRANSFER";
    public static final String ACTION_RESUME_TRANSFER = "org.watchsend.service.RESUME_TRANSFER";

    /** 传输结束后把 id=1 的通知还给常驻内容；服务已经没了就直接撤掉，避免留一条假进度。 */
    public static void refreshForeground() {
        OldSendService inst = sInstance;
        Context ctx = appContext;
        if (inst != null) {
            try { inst.startForegroundNotification(); return; } catch (Throwable ignored) {}
        }
        if (ctx != null) {
            try {
                NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
                if (nm != null) nm.cancel(1);
            } catch (Throwable ignored) {}
        }
    }
    @Override public void onCreate() {
        super.onCreate();
        sInstance = this;
        appContext = this;
        // 1.22.5：三步初始化各自兜底。
        // 起因：小天才等定制 ROM 在「前台服务 + 常驻通知」上比 AOSP 更严格（限制通知渠道、
        // 或直接拒绝 startForeground），原来任何一步抛异常都会让用户点了「启动」后
        // 应用当场停止运行，界面连一句失败提示都留不下。现在单步失败只记日志并继续，
        // 由 catch 里的 logThrow 把堆栈写进环形日志与 crash.log，便于用户回传。
        try { Identity.init(getApplicationContext()); } catch (Throwable t) { logThrow("Identity.init", t); }
        try { HistoryStore.get().init(this); } catch (Throwable t) { logThrow("HistoryStore.init", t); }
        try { startForegroundNotification(); } catch (Throwable t) { logThrow("startForeground", t); }
        setupIdleStopWatcher();
        setupNetworkWatcher();
        setupBatteryWatcher();
        setupQuietWatcher();
        // 清一次缓存：压缩图与原图同名、拷进 cache 的待发文件都只增不减（1.12.0）
        try { org.watchsend.util.CacheCleaner.clean(this); } catch (Throwable ignored) {}
        // 接收目录自动清理（1.14.0，开关 auto_clean，默认关）：每天最多跑一次
        try { org.watchsend.util.AutoCleaner.runIfDue(this); } catch (Throwable ignored) {}
        // 自愈闹钟是"服务死了才用得上"的东西，必须在服务活着时排上
        org.watchsend.util.ServiceGuard.schedule(this);
    }

    /** 当前连着的 WiFi 名称；未连 WiFi 或系统隐藏 SSID（无定位权限）时返回 null。 */
    public static String currentWifiSsid() {
        Context ctx = getContext();
        if (ctx == null) return null;
        try {
            WifiManager wm = (WifiManager) ctx.getSystemService(Context.WIFI_SERVICE);
            if (wm == null) return null;
            String ssid = wm.getConnectionInfo().getSSID();
            if (ssid == null) return null;
            if (ssid.length() > 1 && ssid.startsWith("\"") && ssid.endsWith("\"")) {
                ssid = ssid.substring(1, ssid.length() - 1);
            }
            if (ssid.length() == 0 || "<unknown ssid>".equals(ssid) || "0x".equals(ssid)) return null;
            return ssid;
        } catch (Throwable t) { return null; }
    }

    public static java.util.Set<String> autoWifiSsids(Context ctx) {
        if (ctx == null) return new java.util.HashSet<String>();
        return ctx.getSharedPreferences("oldsend", Context.MODE_PRIVATE)
                .getStringSet("auto_wifi_ssids", new java.util.HashSet<String>());
    }

    public static void setAutoWifiSsids(Context ctx, java.util.Set<String> list) {
        if (ctx == null) return;
        java.util.Set<String> copy = list == null ? new java.util.HashSet<String>() : new java.util.HashSet<String>(list);
        ctx.getSharedPreferences("oldsend", Context.MODE_PRIVATE).edit()
                .putStringSet("auto_wifi_ssids", copy).commit();
    }

    @android.annotation.TargetApi(21)
    private static class NetWatcher extends ConnectivityManager.NetworkCallback {
        private final OldSendService host;
        NetWatcher(OldSendService h) { host = h; }
        @Override public void onAvailable(android.net.Network network) { host.postNetworkCheck(); }
        @Override public void onLost(android.net.Network network) { host.postNetworkCheck(); }
    }

    private void setupNetworkWatcher() {
        if (Build.VERSION.SDK_INT < 21) return;
        try {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return;
            NetWatcher watcher = new NetWatcher(this);
            cm.registerNetworkCallback(new NetworkRequest.Builder().build(), watcher);
            netCallback = watcher;
        } catch (Throwable t) { log("网络监听注册失败: " + t); }
    }

    private void unregisterNetworkWatcher() {
        if (Build.VERSION.SDK_INT < 21 || netCallback == null) return;
        try {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm != null) cm.unregisterNetworkCallback((ConnectivityManager.NetworkCallback) netCallback);
        } catch (Throwable ignored) {}
        netCallback = null;
    }

    /** 网络刚切换时 SSID 往往还没就绪，延迟一拍再判断。 */
    void postNetworkCheck() {
        idleHandler.postDelayed(new Runnable() {
            public void run() { applyAutoWifi(); }
        }, 1200);
    }

    private void applyAutoWifi() {
        if (destroyed) return;
        if (!getPrefBooleanGlobal("auto_wifi", false)) return;
        // 静默时段内不要因为"连上了记住的网络"就把监听重新拉起来
        if (org.watchsend.util.QuietHours.isNow(this)) return;
        String ssid = currentWifiSsid();
        if (ssid == null || ssid.length() == 0) return;
        java.util.Set<String> list = autoWifiSsids(this);
        if (list.contains(ssid)) {
            if (httpServer == null && !hasActiveTransfer()) {
                log("已连上记住的网络「" + ssid + "」，恢复监听");
                listeningStopped = false;
                restartServer(this);
            }
        } else if (httpServer != null && !hasActiveTransfer()) {
            // 离开已记住的网络就暂停监听，等回到白名单网络再自动起
            log("已离开记住的网络（当前「" + ssid + "」），暂停监听");
            stopListeningForIdle();
        }
    }

    private void setupBatteryWatcher() {
        batteryReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                if (!getPrefBooleanGlobal("battery_stop", false)) return;
                if (destroyed || httpServer == null) return;
                int level = intent.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1);
                int scale = intent.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, -1);
                int status = intent.getIntExtra(android.os.BatteryManager.EXTRA_STATUS, -1);
                boolean charging = status == android.os.BatteryManager.BATTERY_STATUS_CHARGING
                        || status == android.os.BatteryManager.BATTERY_STATUS_FULL;
                if (level < 0 || scale <= 0 || charging) return;
                int pct = level * 100 / scale;
                if (pct > LOW_BATTERY_LIMIT) return;
                if (hasActiveTransfer()) { log("电量 " + pct + "%，仍有传输，暂不停服"); return; }
                stopListeningForIdle();
                log("电量 " + pct + "%，已暂停监听（充电或亮屏后恢复）");
                notifyLowBattery(pct);
            }
        };
        try {
            registerReceiver(batteryReceiver, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        } catch (Throwable t) { log("电量监听注册失败: " + t); }
    }

    /**
     * 夜间静默（设置项 quiet_hours）：用 ACTION_TIME_TICK 每分钟对一次表。
     *
     * 为什么不用 AlarmManager：静默只是"到点停/到点起"两件事，精度到分钟足够，
     * 而 TIME_TICK 只在屏幕亮着时发——熄屏时本来也没人传文件，漏几拍无所谓；
     * 真正需要的是熄屏省电，用一个每分钟的唤醒闹钟去省电反而更耗电。
     */
    private void setupQuietWatcher() {
        timeReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) { applyQuiet(); }
        };
        IntentFilter f = new IntentFilter(Intent.ACTION_TIME_TICK);
        f.addAction(Intent.ACTION_TIME_CHANGED);
        f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        try { registerReceiver(timeReceiver, f); } catch (Throwable t) { log("静默时段监听注册失败: " + t); }
    }

    private void applyQuiet() {
        if (destroyed) return;
        boolean quiet = org.watchsend.util.QuietHours.isNow(this);
        if (quiet) {
            if (httpServer != null && !hasActiveTransfer()) {
                log("进入静默时段（" + org.watchsend.util.QuietHours.describe(this) + "），暂停监听");
                stopListeningForIdle();
                stoppedByQuiet = true;
            }
        } else if (stoppedByQuiet && listeningStopped && !hasActiveTransfer()) {
            stoppedByQuiet = false;
            listeningStopped = false;
            log("静默时段结束，恢复监听");
            restartServer(this);
        }
    }

    private void notifyLowBattery(int pct) {
        try {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(this, "oldsend_channel")
                    : new Notification.Builder(this);
            b.setSmallIcon(android.R.drawable.ic_dialog_alert)
             .setContentTitle(I18nManager.get("battery_stop"))
             .setContentText(pct + "%")
             .setAutoCancel(true);
            nm.notify(LOW_BATTERY_NOTIFY_ID, b.build());
        } catch (Throwable ignored) {}
    }

    /**
     * 注册熄屏/亮屏监听（必须动态注册，SCREEN_OFF 没有静态声明方式）。
     * 只在 Service 存活期间注册，Service 结束随 onDestroy 注销。
     */
    private void setupIdleStopWatcher() {
        screenReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                String action = intent == null ? null : intent.getAction();
                if (Intent.ACTION_SCREEN_OFF.equals(action)) {
                    scheduleIdleStop();
                } else if (Intent.ACTION_SCREEN_ON.equals(action) || Intent.ACTION_USER_PRESENT.equals(action)) {
                    cancelIdleStop();
                    // 熄屏时停过的监听，亮屏立刻恢复，避免用户回来发现"搜不到设备"；
                    // 但静默时段里亮屏看一眼时间不该把接收重新开起来
                    if (listeningStopped && !org.watchsend.util.QuietHours.isNow(OldSendService.this)) {
                        listeningStopped = false;
                        log("亮屏，恢复监听");
                        restartServer(OldSendService.this);
                    }
                }
            }
        };
        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_SCREEN_OFF);
        f.addAction(Intent.ACTION_SCREEN_ON);
        f.addAction(Intent.ACTION_USER_PRESENT);
        try { registerReceiver(screenReceiver, f); } catch (Throwable t) { log("熄屏监听注册失败: " + t); }
    }

    /** 熄屏后开始倒计时；设置项关闭时直接忽略。 */
    private void scheduleIdleStop() {
        if (!getPrefBooleanGlobal("idle_stop_server", false)) return;
        cancelIdleStop();
        idleStopTask = new Runnable() {
            @Override public void run() {
                idleStopTask = null;
                if (!getPrefBooleanGlobal("idle_stop_server", false)) return;
                if (destroyed) return;
                if (hasActiveTransfer()) {
                    log("仍有传输在进行，空闲停服顺延");
                    idleHandler.postDelayed(new Runnable() {
                        @Override public void run() {
                            if (destroyed) return;
                            if (hasActiveTransfer()) scheduleIdleStopNow(); else scheduleIdleStop();
                        }
                    }, IDLE_STOP_RECHECK_MS);
                    return;
                }
                stopListeningForIdle();
            }
        };
        idleHandler.postDelayed(idleStopTask, IDLE_STOP_DELAY_MS);
    }

    /** 顺延到点后的再次检查：仍忙就继续等，不忙就停。 */
    private void scheduleIdleStopNow() {
        if (hasActiveTransfer()) {
            idleHandler.postDelayed(new Runnable() {
                @Override public void run() { if (hasActiveTransfer()) scheduleIdleStopNow(); else stopListeningForIdle(); }
            }, IDLE_STOP_RECHECK_MS);
        } else {
            stopListeningForIdle();
        }
    }

    private void cancelIdleStop() {
        if (idleStopTask != null) { idleHandler.removeCallbacks(idleStopTask); idleStopTask = null; }
    }

    /** 真正停掉 HTTP/组播监听，但保留前台服务与通知，方便亮屏后原地恢复。 */
    private void stopListeningForIdle() {
        if (httpServer == null && multicastListener == null) return;
        try { if (httpServer != null) httpServer.stop(); } catch (Throwable ignored) {}
        try { if (multicastListener != null) multicastListener.stop(); } catch (Throwable ignored) {}
        if (multicastLock != null) { try { multicastLock.release(); } catch (Throwable ignored) {} multicastLock = null; }
        httpServer = null;
        multicastListener = null;
        listeningStopped = true;
        log("熄屏空闲，已暂停监听（亮屏或打开应用后恢复）");
    }
    
    public static void showReceiveNotification(String alias, int count) {
        Context ctx = getContext();
        if (ctx == null) return;
        android.app.NotificationManager nm = (android.app.NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;

        String channelId = "oldsend_receive";
        if (Build.VERSION.SDK_INT >= 26) {
            android.app.NotificationChannel channel = new android.app.NotificationChannel(channelId, "接收文件", android.app.NotificationManager.IMPORTANCE_HIGH);
            nm.createNotificationChannel(channel);
        }

        Intent acceptIntent = new Intent(ctx, NotificationReceiver.class);
        acceptIntent.setAction(NotificationReceiver.ACTION_ACCEPT);
        android.app.PendingIntent acceptPi = android.app.PendingIntent.getBroadcast(ctx, 1, acceptIntent, android.app.PendingIntent.FLAG_UPDATE_CURRENT);

        Intent rejectIntent = new Intent(ctx, NotificationReceiver.class);
        rejectIntent.setAction(NotificationReceiver.ACTION_REJECT);
        android.app.PendingIntent rejectPi = android.app.PendingIntent.getBroadcast(ctx, 2, rejectIntent, android.app.PendingIntent.FLAG_UPDATE_CURRENT);

        android.app.Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            b = new android.app.Notification.Builder(ctx, channelId);
        } else {
            b = new android.app.Notification.Builder(ctx);
        }
        b.setSmallIcon(android.R.drawable.stat_sys_download)
         .setContentTitle(I18nManager.get("receive_request"))
         .setContentText("【" + alias + "】 " + count + " files")
         .setAutoCancel(true);
        if (Build.VERSION.SDK_INT >= 16) {
            b.addAction(android.R.drawable.ic_input_add, I18nManager.get("accept"), acceptPi);
            b.addAction(android.R.drawable.ic_delete, I18nManager.get("reject"), rejectPi);
        }

        nm.notify(100, b.build());
    }

    public static String getAlias(Context ctx) {
        if (ctx == null) return Build.MODEL;
        SharedPreferences sp = ctx.getSharedPreferences("oldsend", Context.MODE_PRIVATE);
        String saved = sp.getString("alias", "");
        if (saved != null && saved.length() > 0) return saved;
        // 首次启动：生成随语言变化的随机别名（官方 alias_generator 的语义），
        // 否则同型号手表在同网段里全是 Build.MODEL，列表里分不清谁是谁。
        String generated;
        try {
            generated = org.watchsend.util.AliasGenerator.generate();
        } catch (Throwable t) {
            generated = Build.MODEL;
        }
        if (generated == null || generated.length() == 0) generated = Build.MODEL;
        sp.edit().putString("alias", generated).commit();
        return generated;
    }

    public static void setAlias(Context ctx, String name) {
        SharedPreferences sp = ctx.getSharedPreferences("oldsend", Context.MODE_PRIVATE);
        sp.edit().putString("alias", name).commit();
    }

    public static String getLocalIp() {
        // 默认优先返回 IPv4 用于局域网组播
        String v4 = getIpv4();
        if (v4 != null) return v4;
        String v6 = getIpv6();
        if (v6 != null) return v6;
        return "0.0.0.0";
    }

    public static String getIpv4() {
        // 1.19.0 对齐项（上游 1.17.0 的 filter network interfaces 的变形版）：
        // 手表常同时挂着 WiFi、蜂窝和热点，默认取第一个非回环地址很容易选中 rmnet（蜂窝），
        // 对方在同一局域网里就永远连不上。设置里选过网卡就优先用它，没选仍走原来的"第一个"。
        String prefer = getPrefStringGlobal("iface_filter", "");
        try {
            String fallback = null;
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (ni.isLoopback() || !ni.isUp()) continue;
                for (InetAddress a : Collections.list(ni.getInetAddresses())) {
                    if (a.isLoopbackAddress() || a.getHostAddress().indexOf(':') >= 0) continue;
                    String ip = a.getHostAddress();
                    if (prefer.length() > 0 && prefer.equals(ni.getName())) return ip;
                    if (fallback == null) fallback = ip;
                }
            }
            return fallback;
        } catch (Exception ignored) {}
        return null;
    }

    /** 可选网卡列表（只列有 IPv4 的），给设置页做选择器用。 */
    public static java.util.List<String> listInterfaceNames() {
        java.util.List<String> out = new java.util.ArrayList<String>();
        try {
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (ni.isLoopback() || !ni.isUp()) continue;
                boolean hasV4 = false;
                for (InetAddress a : Collections.list(ni.getInetAddresses())) {
                    if (!a.isLoopbackAddress() && a.getHostAddress().indexOf(':') < 0) { hasV4 = true; break; }
                }
                if (hasV4) out.add(ni.getName());
            }
        } catch (Exception ignored) {}
        return out;
    }

    public static String getIpv6() {
        try {
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (ni.isLoopback() || !ni.isUp()) continue;
                for (InetAddress a : Collections.list(ni.getInetAddresses())) {
                    if (!a.isLoopbackAddress() && a.getHostAddress().indexOf(':') >= 0) {
                        String ip = a.getHostAddress();
                        if (!ip.startsWith("fe80")) return ip;
                    }
                }
            }
        } catch (Exception ignored) {}
        return null;
    }

    @Override public IBinder onBind(Intent intent) { return null; }
    
    private void startForegroundNotification() {
        try {
            startForegroundNotificationFull();
        } catch (Throwable t) {
            // 1.22.5 兜底：定制 ROM（小天才等）可能拒绝带渠道/带按钮的通知，
            // 前台服务又必须有通知，否则服务刚起就被系统收走。这里退到最朴素的样式再试一次，
            // 两种都失败也只记日志，不再让整个进程跟着挂掉。
            logThrow("startForeground(带按钮)", t);
            // Notification.Builder.build() 要到 API 16；更老的设备没有前台服务这套限制，
            // 直接跳过兜底。这个版本闸门同时也是 lint 能识别的最小版本判断，避免新增 NewApi 报警。
            if (Build.VERSION.SDK_INT >= 16) {
                try {
                    String ch = "oldsend_fallback";
                    if (Build.VERSION.SDK_INT >= 26) {
                        NotificationManager nm2 = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
                        if (nm2 != null) nm2.createNotificationChannel(
                                new NotificationChannel(ch, "OldSend", NotificationManager.IMPORTANCE_MIN));
                    }
                    Notification.Builder b = Build.VERSION.SDK_INT >= 26
                            ? new Notification.Builder(this, ch)
                            : new Notification.Builder(this);
                    b.setContentTitle(I18nManager.get("service_running"))
                     .setSmallIcon(android.R.drawable.stat_sys_download_done);
                    startForeground(1, b.build());
                    log("前台通知已用最简样式启动");
                } catch (Throwable t2) {
                    logThrow("startForeground(最简)", t2);
                }
            }
        }
    }

    /** 正常路径：渠道 + 标题 + 「停止服务」按钮。抛出交给 startForegroundNotification 兜底。 */
    private void startForegroundNotificationFull() {
        String channelId = "oldsend_channel";
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(channelId, "OldSend后台服务", NotificationManager.IMPORTANCE_LOW);
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.createNotificationChannel(channel);
        }

        Intent intent = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT);

        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= 26) {
            builder = new Notification.Builder(this, channelId);
        } else {
            builder = new Notification.Builder(this);
        }
        // 常驻通知直接给"停止服务"，不必再钻三层设置页去关
        Intent stopIntent = new Intent(this, OldSendService.class);
        stopIntent.setAction(ACTION_STOP);
        PendingIntent stopPi = PendingIntent.getService(this, 3, stopIntent, PendingIntent.FLAG_UPDATE_CURRENT);
        builder.setContentTitle(I18nManager.get("service_running"))
               .setContentText(I18nManager.get("service_ready"))
               .setSmallIcon(android.R.drawable.stat_sys_download_done)
               .setContentIntent(pi);
        try {
            // addAction 的 int 图标重载是 API 16 才有，低版本直接不带按钮
            if (Build.VERSION.SDK_INT >= 16) {
                builder.addAction(android.R.drawable.ic_menu_close_clear_cancel,
                        I18nManager.get("stop_service"), stopPi);
            }
        } catch (Throwable ignored) {}

        startForeground(1, builder.build());
    }

    /** 改端口 / 切 HTTPS 后必须让监听真正按新配置重开，否则设置里改了等于没改。 */
    public static final String ACTION_RESTART = "org.watchsend.service.RESTART";
    public static final String ACTION_STOP = "org.watchsend.service.STOP";

    /** 彻底停掉前台服务（通知栏、磁贴、设置页共用）。 */
    public static void stopServer(Context ctx) {
        if (ctx == null) return;
        // 记住"是用户主动停的"：自愈闹钟据此不再把服务拉起来
        org.watchsend.util.ServiceGuard.setUserStarted(ctx, false);
        try { ctx.stopService(new Intent(ctx, OldSendService.class)); } catch (Throwable ignored) {}
    }

    public static void restartServer(Context ctx) {
        if (ctx == null) return;
        Intent i = new Intent(ctx, OldSendService.class);
        i.setAction(ACTION_RESTART);
        ctx.startService(i);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_CANCEL_TRANSFER.equals(intent.getAction())) {
            log("通知栏取消传输");
            org.watchsend.transfer.Uploader.cancelCurrent();
            org.watchsend.util.TransferNotify.clear();
            return START_NOT_STICKY;
        }
        if (intent != null && ACTION_PAUSE_TRANSFER.equals(intent.getAction())) {
            log("通知栏暂停传输");
            org.watchsend.transfer.Uploader.pauseCurrent();
            org.watchsend.util.TransferNotify.markPaused(true);
            return START_NOT_STICKY;
        }
        if (intent != null && ACTION_RESUME_TRANSFER.equals(intent.getAction())) {
            log("通知栏继续传输");
            org.watchsend.transfer.Uploader.resumeCurrent();
            org.watchsend.util.TransferNotify.markPaused(false);
            return START_NOT_STICKY;
        }
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            log("收到停止指令，结束服务");
            stopSelf();
            return START_NOT_STICKY;
        }
        isServiceRunning = true;
        // 走到这里说明是"启动/重建"而不是停止，自愈闹钟据此判断用户是否希望它在跑
        org.watchsend.util.ServiceGuard.setUserStarted(this, true);
        // 先拆掉旧监听（同一个 Service 实例里重建，避免 stop/start 竞态导致"服务已在运行中"直接返回）
        if (intent != null && ACTION_RESTART.equals(intent.getAction())) {
            try { if (httpServer != null) httpServer.stop(); } catch (Exception ignored) {}
            try { if (multicastListener != null) multicastListener.stop(); } catch (Exception ignored) {}
            if (multicastLock != null) { try { multicastLock.release(); } catch (Exception ignored) {} multicastLock = null; }
            httpServer = null; multicastListener = null;
            log("配置变更，重建监听");
        }
        if (getContext() != null) {
            // 1.22.5：磁贴/小部件广播在一些 ROM 上会抛（组件被裁剪、TileService 不可用），
            // 它们只是「顺手刷新图标状态」，绝不能因此把服务启动整体带崩。
            try { QuickWidgetProvider.sendUpdateBroadcast(getContext()); } catch (Throwable t) { logThrow("小部件刷新", t); }
            try { org.watchsend.watch.QuickScanTileService.requestRefresh(getContext()); } catch (Throwable t) { logThrow("磁贴刷新", t); }
        }
        if (httpServer != null && multicastListener != null) {
            log("服务已在运行中");
            return START_STICKY;
        }
        try {
            if (Build.VERSION.SDK_INT >= 12) {
                try {
                    WifiManager wm = (WifiManager) getSystemService(Context.WIFI_SERVICE);
                    multicastLock = wm.createMulticastLock("oldsend");
                    multicastLock.setReferenceCounted(false);
                    multicastLock.acquire();
                } catch (Exception e) { log("multicast lock: " + e); }
            }
            String alias = getAlias(this);
            SessionStore store = new SessionStore();
            DownloadSessionStore downloadStore = new DownloadSessionStore();
            Router router = new Router();
            // 兼容 V2
            router.register(Protocol.V2_PREFIX + "/info", new InfoHandler(alias));
            router.register(Protocol.V2_PREFIX + "/register", new RegisterHandler(alias));
            router.register(Protocol.V2_PREFIX + "/prepare-upload", new PrepareUploadHandler(store));
            router.register(Protocol.V2_PREFIX + "/upload", new UploadHandler(store));
            router.register(Protocol.V2_PREFIX + "/cancel", new CancelHandler(store));
            // 官方 v2 下载 API（对方来取文件），仅在设置里开启共享下载后生效
            router.register(Protocol.V2_PREFIX + "/prepare-download", new PrepareDownloadHandler(downloadStore));
            router.register(Protocol.V2_PREFIX + "/download", new DownloadHandler(downloadStore));
            
            // 兼容老设备 V1
            // 对齐 LocalSend 上游 packages/localsend_isolates/lib/api_route_builder.dart
            // commit 44f48f1 —— v1 的 prepare-upload/upload 在协议里叫 send-request / send。
            // 之前这里注册的是 prepare-upload、upload，等于 v1 老客户端打 send-request 会 404，
            // 1.17.0 起两个名字都注册：legacy 名为准，v2 名保留作别名（部分第三方客户端会直打）。
            String V1_PREFIX = Protocol.V1_PREFIX;
            router.register(V1_PREFIX + "/info", new InfoHandler(alias));
            router.register(V1_PREFIX + "/register", new RegisterHandler(alias));
            router.register(V1_PREFIX + "/send-request", new PrepareUploadHandler(store));
            router.register(V1_PREFIX + "/prepare-upload", new PrepareUploadHandler(store));
            router.register(V1_PREFIX + "/send", new UploadHandler(store));
            router.register(V1_PREFIX + "/upload", new UploadHandler(store));
            router.register(V1_PREFIX + "/cancel", new CancelHandler(store));
            // v1 的 show：官方服务端未实现（404），这里回自身 info 并放行，不阻塞老客户端
            router.register(V1_PREFIX + "/show", new ShowHandler(alias));
            // v1 的下载两段与 v2 同构（sessionId + fileId→token），直接复用同一批 handler
            router.register(V1_PREFIX + "/prepare-download", new PrepareDownloadHandler(downloadStore));
            router.register(V1_PREFIX + "/download", new DownloadHandler(downloadStore));

            // 1.16.0：v3 发现接口提前占位（只开放无副作用的 info/register）。
            // 上游 v3 路由尚未启用，这里不映射上传/下载，避免 v3 客户端跳过 v3 的 nonce 校验走上 v2 逻辑。
            router.register(Protocol.V3_PREFIX + "/info", new InfoHandler(alias));
            router.register(Protocol.V3_PREFIX + "/register", new RegisterHandler(alias));
            WebShareHandler webHandler = new WebShareHandler();
            router.register("/", webHandler);
            router.register("/index.html", webHandler);
            router.register("/web-upload", webHandler);
            // 补齐 v1.2 网页端所有 API 路由
            router.register("/web/info", webHandler);
            router.register("/web/clipboard", webHandler);
            router.register("/web/text", webHandler);
            router.register("/web/files", webHandler);
            router.register("/web/upload", webHandler);
            router.register("/web/download", webHandler);

            boolean useHttps = getSharedPreferences("oldsend", MODE_PRIVATE).getBoolean("use_https", false);
            javax.net.ssl.SSLContext sslContext = useHttps ? TlsHelper.getServerSSLContext(this) : null;
            int port = getSharedPreferences("oldsend", MODE_PRIVATE).getInt("port", Protocol.DEFAULT_PORT);
            httpServer = new HttpServer(port, router, sslContext);
            httpServer.start();
            log((useHttps ? "HTTPS" : "HTTP") + " 服务已启动，端口: " + port);

            multicastListener = new MulticastListener(port, alias);
            multicastListener.start();
            log("组播服务已启动: " + Protocol.MULTICAST_GROUP + ":" + Protocol.DEFAULT_PORT);
            log("本机IP: " + getLocalIp());
        } catch (Throwable t) {
            // 1.22.5：原来只 catch Exception，OutOfMemoryError / NoClassDefFoundError 这类
            // 会直接穿透成「应用已停止运行」。现在一并记下堆栈并按「服务未就绪」处理，
            // 让界面能显示失败原因而不是整个进程消失。
            logThrow("启动监听", t);
        }
        // 启动完成后立刻对一次静默时段：凌晨被自愈/自启拉起来时不该开监听
        applyQuiet();
        org.watchsend.util.ServiceGuard.schedule(this);
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        // 1.22.7：关服务时闪退的根因就在这里——下面每一步都可能抛（定制 ROM 裁掉广播组件、
        // TileService 不可用、MulticastLock 已被回收、网络回调已注销），而 onDestroy
        // 是在主线程收尾的，任何一处抛出去就是用户看到的「应用已停止运行」。
        // 1.22.5 只加固了启动路径，收尾路径漏了，这次逐步兜住，保证一定能关掉。
        destroyed = true;
        try { cancelIdleStop(); } catch (Throwable t) { logThrow("停止空闲计时", t); }
        if (screenReceiver != null) { try { unregisterReceiver(screenReceiver); } catch (Throwable ignored) {} screenReceiver = null; }
        if (batteryReceiver != null) { try { unregisterReceiver(batteryReceiver); } catch (Throwable ignored) {} batteryReceiver = null; }
        if (timeReceiver != null) { try { unregisterReceiver(timeReceiver); } catch (Throwable ignored) {} timeReceiver = null; }
        try { unregisterNetworkWatcher(); } catch (Throwable t) { logThrow("注销网络监听", t); }
        sInstance = null;
        isServiceRunning = false;
        if (getContext() != null) {
            // 这两步只是顺手刷新磁贴/小部件图标，组件被裁剪时抛异常绝不能把服务收尾带崩
            try { QuickWidgetProvider.sendUpdateBroadcast(getContext()); } catch (Throwable t) { logThrow("小部件刷新", t); }
            try { org.watchsend.watch.QuickScanTileService.requestRefresh(getContext()); } catch (Throwable t) { logThrow("磁贴刷新", t); }
        }
        try { if (httpServer != null) httpServer.stop(); } catch (Throwable ignored) {}
        try { if (multicastListener != null) multicastListener.stop(); } catch (Throwable ignored) {}
        try { if (multicastLock != null) multicastLock.release(); } catch (Throwable ignored) {}
        httpServer = null; multicastListener = null;
        try { log("服务已停止"); } catch (Throwable ignored) {}
        try { super.onDestroy(); } catch (Throwable ignored) {}
    }
}
