package org.watchsend.watch;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import java.io.File;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.*;

import org.watchsend.MainActivity;
import org.watchsend.OldSendService;
import org.watchsend.R;
import org.watchsend.util.I18nManager;
import org.watchsend.util.QuickSave;
import org.watchsend.model.FavoritesStore;
import org.watchsend.transfer.DownloadShare;
import org.watchsend.util.ThemeUtils;
import org.watchsend.uikit.UikitFullListActivity;
import org.watchsend.uikit.UikitFullInputActivity;
import org.watchsend.uikit.UikitFullTextActivity;
import org.watchsend.uikit.UikitFullSliderActivity;
import org.watchsend.uikit.UikitCompatSwitch;
import org.watchsend.uikit.UikitConfig;

public class WatchSettingsActivity extends Activity {

    @Override
    protected void attachBaseContext(android.content.Context newBase) {
        super.attachBaseContext(org.watchsend.watch.WatchUiUtils.wrapScale(newBase));
    }


    private LinearLayout container;
    private String pendingAclKey;
    /** 6032 里当前 WiFi 列表的条目文本，选择后按这个串反推要加/要删哪个 SSID。 */
    private String[] pendingWifiEntries;
    /** 接收位置选择器的值（6040 回传下标 → 存值）。 */
    private String[] pendingRecvLoc;

    /** 本页创建时的外观版本号，onResume 发现变了就重建（见 AppearanceEpoch）。 */
    private int appearanceEpoch;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        
        super.onCreate(savedInstanceState);
        I18nManager.init(this);
        appearanceEpoch = org.watchsend.util.AppearanceEpoch.current(this);
        // 设置页可能被直接打开（服务尚未启动），快速保存/收藏都要能读到配置
        org.watchsend.util.QuickSave.init(this);
        org.watchsend.model.FavoritesStore.init(this);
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
            
            // 在圆屏模式下隐藏顶部返回栏，依赖滑动返回
            View header = findViewById(R.id.settings_header);
            if (header != null && org.watchsend.watch.WatchHardwareUtils.isRoundScreen(root)) {
                header.setVisibility(View.GONE);
            }
        }

        container = (LinearLayout) findViewById(R.id.settings_container);
        ScrollView scrollView = (ScrollView) findViewById(R.id.settings_scroll);
        if (scrollView != null && container != null) {
            WatchUiUtils.setupWheelScroll(scrollView, container);
            org.watchsend.watch.WatchHardwareUtils.bindRotaryEncoder(scrollView);
        }
        findViewById(R.id.btn_back).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        });
        buildSettings();

        // 设置项改成即时生效后会频繁 recreate，页面上有几十项，
        // 不恢复滚动位置就会每次都跳回顶部，用户得重新滚到刚才那一项。
        // recreate() 会走 onSaveInstanceState，这里把上次的滚动位置还原回去。
        if (savedInstanceState != null && scrollView != null) {
            final int y = savedInstanceState.getInt("settings_scroll_y", 0);
            if (y > 0) {
                final ScrollView target = scrollView;
                target.post(new Runnable() {
                    public void run() {
                        target.scrollTo(0, y);
                    }
                });
            }
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        // 记住滚动位置，recreate 后由 onCreate 还原
        View sv = findViewById(R.id.settings_scroll);
        if (sv instanceof ScrollView) {
            outState.putInt("settings_scroll_y", ((ScrollView) sv).getScrollY());
        }
    }

    private android.content.SharedPreferences prefs() {
        return getSharedPreferences("oldsend", MODE_PRIVATE);
    }

    private interface SwitchHandler { void onChanged(boolean v); }

    private SwitchHandler saveTo(final String key) {
        return new SwitchHandler() {
            public void onChanged(boolean v) { prefs().edit().putBoolean(key, v).commit(); }
        };
    }

    private void buildSettings() {
        container.removeAllViews();

        // ── 通用：外观 → 交互 → 性能与省电，按“最常调”在前排列 ──
        addSection(I18nManager.get("general"));

        // 主题模式 (深/浅/自动)
        addItem(I18nManager.get("theme_mode"), currentThemeLabel(), new View.OnClickListener() {
            public void onClick(View v) { pickTheme(); }
        });

        // 语言
        addItem(I18nManager.get("language"), currentLangLabel(), new View.OnClickListener() {
            public void onClick(View v) { pickLang(); }
        });

        // UI 大小：圆表觉得字挤时最先调的就是它，归到外观组
        addItem(I18nManager.get("ui_size"), getUiSizeLabel(), new View.OnClickListener() {
            public void onClick(View v) { pickUiSize(); }
        });

        // 屏幕形状选择 (自动/强制圆/强制方)
        addItem(I18nManager.get("screen_shape"), currentShapeLabel(), new View.OnClickListener() {
            public void onClick(View v) { pickShape(); }
        });

        // 底部下巴避让 (针对 Moto 360 等有黑边的圆表)
        // 下巴避让只影响布局，以前只存偏好不重绘，用户必须重开软件才看到变化（1.21.1 修正）
        addSwitch(I18nManager.get("chin_padding"), I18nManager.get("chin_padding_desc"), prefs().getBoolean("chin_padding", false), new SwitchHandler() {
            public void onChanged(boolean v) {
                prefs().edit().putBoolean("chin_padding", v).commit();
                org.watchsend.util.AppearanceEpoch.bump(WatchSettingsActivity.this);
                recreate();
            }
        });

        // 动态取色 (仅在 Android 12+ 显示)
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            addSwitch(I18nManager.get("dynamic_color"), I18nManager.get("dynamic_color_desc"), prefs().getBoolean("dynamic_color", true), new SwitchHandler() {
                public void onChanged(boolean v) { prefs().edit().putBoolean("dynamic_color", v).commit(); org.watchsend.util.AppearanceEpoch.bump(WatchSettingsActivity.this); recreate(); }
            });
        }

        // 启用软件内返回：开启后页面内滑动接管，系统返回不再直接退出
        addSwitch(I18nManager.get("swipe_back"), I18nManager.get("swipe_back_desc"),
                UikitConfig.isSwipeBackEnabled(this), new SwitchHandler() {
                    public void onChanged(boolean v) { UikitConfig.setSwipeBackEnabled(WatchSettingsActivity.this, v); }
                });

        // 低性能模式
        // 开关要显示“实际生效值”：未手动设置过时由 UikitConfig 按设备能力自动判定，
        // 这里若仍读 prefs 默认 false，会出现“开关关着但动画已经关了”的割裂。
        addSwitch(I18nManager.get("low_perf_mode"), I18nManager.get("low_perf_desc"),
                UikitConfig.isLowPerf(this), new SwitchHandler() {
                    public void onChanged(boolean v) {
                        // 走 UikitConfig 的 setter，保证"手动设置"与"自动判定"两条路径的判断一致
                        UikitConfig.setLowPerf(WatchSettingsActivity.this, v);
                        // 动画开关在界面创建时读取，不重建就要等下次开软件才生效（1.21.1 修正）
                        org.watchsend.util.AppearanceEpoch.bump(WatchSettingsActivity.this);
                        recreate();
                    }
                });

        // 熄屏空闲暂停服务（默认关闭：开启后会牺牲“对方随时推过来都能收到”的可靠性换续航）
        addSwitch(I18nManager.get("idle_stop_server"), I18nManager.get("idle_stop_server_desc"),
                prefs().getBoolean("idle_stop_server", false), saveTo("idle_stop_server"));

        // 低电量停服：15% 且未充电时停止监听，避免手表在兜底电上把网卡耗干
        addSwitch(I18nManager.get("battery_stop"), I18nManager.get("battery_stop_desc"),
                prefs().getBoolean("battery_stop", false), saveTo("battery_stop"));

        // 低速模式：只给传输限速（1.5 MB/s），不动界面，避免手表传大文件时烫手（1.12.0）
        addSwitch(I18nManager.get("slow_mode"), I18nManager.get("slow_mode_desc"),
                prefs().getBoolean("slow_mode", false), new SwitchHandler() {
                    public void onChanged(boolean v) {
                        prefs().edit().putBoolean("slow_mode", v).commit();
                        // 阈值项只在开启时出现，关掉就收起来，设置页别太长
                        recreate();
                    }
                });
        // 1.15.0：限速阈值可调（0.1~5.0 MB/s，默认 1.5 = 旧版固定值）
        if (prefs().getBoolean("slow_mode", false)) {
            addItem("    " + I18nManager.get("rate_limit"), rateLimitLabel(), new View.OnClickListener() {
                public void onClick(View v) {
                    float mbps = org.watchsend.util.PowerGuard.clampMbps(
                            prefs().getFloat("rate_limit_mbps", org.watchsend.util.PowerGuard.RATE_DEFAULT_MBPS));
                    UikitFullSliderActivity.show(WatchSettingsActivity.this, I18nManager.get("rate_limit"),
                            mbps, org.watchsend.util.PowerGuard.RATE_MIN_MBPS,
                            org.watchsend.util.PowerGuard.RATE_MAX_MBPS, 6095);
                }
            });
        }

        // 夜间静默：到点停监听、到点自动恢复；起止时间只在开启时显示，避免设置页过长
        addSwitch(I18nManager.get("quiet_hours"), I18nManager.get("quiet_hours_desc"),
                org.watchsend.util.QuietHours.isEnabled(this), new SwitchHandler() {
                    public void onChanged(boolean v) {
                        prefs().edit().putBoolean("quiet_hours", v).commit();
                        recreate();
                    }
                });
        if (org.watchsend.util.QuietHours.isEnabled(this)) {
            addItem(I18nManager.get("quiet_start"), hourLabel(org.watchsend.util.QuietHours.startHour(this)),
                    new View.OnClickListener() { public void onClick(View v) { pickQuietHour(true); } });
            addItem(I18nManager.get("quiet_end"), hourLabel(org.watchsend.util.QuietHours.endHour(this)),
                    new View.OnClickListener() { public void onClick(View v) { pickQuietHour(false); } });
        }

        // ── 传输：先定接收策略，再定落到哪里 ──
        addSection(I18nManager.get("transfer_settings"));
        // 三态取代原来的两个开关（旧 auto_save / auto_accept_whitelist 仍被 QuickSave 读取，升级不突变）
        addItem(I18nManager.get("quick_save"), QuickSave.label(QuickSave.getMode()), new View.OnClickListener() {
            public void onClick(View v) { pickQuickSave(); }
        });
        addItem(I18nManager.get("favorites"), String.valueOf(FavoritesStore.count()), new View.OnClickListener() {
            public void onClick(View v) { manageFavorites(); }
        });
        addSwitch(I18nManager.get("save_album"), I18nManager.get("save_album_desc"), OldSendService.getPrefBooleanGlobal("save_album", true), saveTo("save_album"));
        // 接收位置三选（1.13.0）：auto / 统一进 Received / 尽量进相册
        addItem(I18nManager.get("recv_location"), recvLocationLabel(), new View.OnClickListener() {
            public void onClick(View v) { pickRecvLocation(); }
        });
        // 按日期分子目录：找当天收到的文件不用在几百个文件里翻
        addSwitch(I18nManager.get("recv_by_date"), I18nManager.get("recv_by_date_desc"),
                prefs().getBoolean("recv_by_date", false), saveTo("recv_by_date"));
        // 已接收文件管理器：手表上没有好用的文件浏览器，列表 + 删除放在版本内
        addItem(I18nManager.get("received_files"), new View.OnClickListener() {
            public void onClick(View v) { org.watchsend.watch.ReceivedFilesActivity.show(WatchSettingsActivity.this); }
        });
        addSwitch(I18nManager.get("save_history"), I18nManager.get("save_history_desc"), OldSendService.getPrefBooleanGlobal("save_history", true), saveTo("save_history"));
        // 发送前压缩图片：手表屏幕就 320px，原图传上去纯属浪费带宽
        addSwitch(I18nManager.get("compress_image"), I18nManager.get("compress_image_desc"),
                OldSendService.getPrefBooleanGlobal("compress_image", false), saveTo("compress_image"));

        // ── 1.15.0：图片预览 / 按类型分目录 / 校验码 / 文本发送历史
        // 默认值原则：纯显示增强默认开，会改落盘结构或留痕的默认关/按用户显式打开
        addSwitch(I18nManager.get("img_preview"), I18nManager.get("img_preview_desc"),
                prefs().getBoolean("img_preview", true), saveTo("img_preview"));
        addSwitch(I18nManager.get("recv_by_type"), I18nManager.get("recv_by_type_desc"),
                prefs().getBoolean("recv_by_type", false), saveTo("recv_by_type"));
        addSwitch(I18nManager.get("show_checksum"), I18nManager.get("show_checksum_desc"),
                prefs().getBoolean("show_checksum", true), saveTo("show_checksum"));
        addSwitch(I18nManager.get("text_history"), I18nManager.get("text_history_desc"),
                prefs().getBoolean("text_history", true), saveTo("text_history"));
        // 1.16.0：充电自动接收。关掉时顺手清掉"本次是充电启动"的标记，避免下次拔电误关
        addSwitch(I18nManager.get("charge_recv"), I18nManager.get("charge_recv_desc"),
                prefs().getBoolean("charge_recv", false), new SwitchHandler() {
                    public void onChanged(boolean v) {
                        prefs().edit().putBoolean("charge_recv", v).commit();
                        if (!v) org.watchsend.util.ChargeGuard.onSwitchOff(WatchSettingsActivity.this);
                    }
                });
        addItem(I18nManager.get("text_history_open"),
                String.valueOf(org.watchsend.util.TextHistory.count(this)), new View.OnClickListener() {
                    public void onClick(View v) { org.watchsend.watch.TextHistoryActivity.show(WatchSettingsActivity.this); }
                });
        // 1.16.0：常用短语模板（发送页「常用短语」里可直接选用）
        addItem(I18nManager.get("tpl_manage"),
                String.valueOf(org.watchsend.util.TextTemplates.list(this).size()), new View.OnClickListener() {
                    public void onClick(View v) { org.watchsend.watch.TextTemplatesActivity.show(WatchSettingsActivity.this); }
                });

        // ── 1.14.0：传输行为开关。默认值都取"不改变现有体验"的一侧，只有通知进度和缩略图默认开
        //（它们只是显示增强，不会多花流量或删文件）
        addSwitch(I18nManager.get("notif_progress"), I18nManager.get("notif_progress_desc"),
                prefs().getBoolean("notif_progress", true), saveTo("notif_progress"));
        addSwitch(I18nManager.get("thumb_enable"), I18nManager.get("thumb_enable_desc"),
                prefs().getBoolean("thumb_enable", true), saveTo("thumb_enable"));

        // 仅 Wi-Fi 接收：蜂窝下超过阈值的文件直接拒收（默认关，否则会突然收不了大文件）
        addSwitch(I18nManager.get("wifi_only_recv"), I18nManager.get("wifi_only_recv_desc"),
                prefs().getBoolean("wifi_only_recv", false), new SwitchHandler() {
                    public void onChanged(boolean v) {
                        prefs().edit().putBoolean("wifi_only_recv", v).commit();
                        recreate();
                    }
                });
        if (prefs().getBoolean("wifi_only_recv", false)) {
            addItem("    " + I18nManager.get("wifi_only_limit"), wifiLimitLabel(), new View.OnClickListener() {
                public void onClick(View v) { pickWifiLimit(); }
            });
        }

        // 自动清理：先按天数删过期，再按总容量从最旧的删（默认关，删用户文件必须显式打开）
        addSwitch(I18nManager.get("auto_clean"), I18nManager.get("auto_clean_desc"),
                prefs().getBoolean("auto_clean", false), new SwitchHandler() {
                    public void onChanged(boolean v) {
                        prefs().edit().putBoolean("auto_clean", v).commit();
                        recreate();
                    }
                });
        if (prefs().getBoolean("auto_clean", false)) {
            addItem("    " + I18nManager.get("clean_days"), cleanDaysLabel(), new View.OnClickListener() {
                public void onClick(View v) { pickCleanDays(); }
            });
            addItem("    " + I18nManager.get("clean_max"), cleanMaxLabel(), new View.OnClickListener() {
                public void onClick(View v) { pickCleanMax(); }
            });
        }

        // 低电量暂停发送：和"低电量限速"互补，这个是硬拦（默认关）
        addSwitch(I18nManager.get("battery_pause"), I18nManager.get("battery_pause_desc"),
                prefs().getBoolean("battery_pause", false), new SwitchHandler() {
                    public void onChanged(boolean v) {
                        prefs().edit().putBoolean("battery_pause", v).commit();
                        recreate();
                    }
                });
        if (prefs().getBoolean("battery_pause", false)) {
            addItem("    " + I18nManager.get("battery_pause_th"), pctLabel(org.watchsend.util.PowerGuard.batteryPausePct(this)), new View.OnClickListener() {
                public void onClick(View v) { pickBatteryPct(); }
            });
        }

        // 待重发队列：以前只有进主页时提示一条，现在能逐条看、逐条删、点进去重发
        addItem(I18nManager.get("resend_queue"), String.valueOf(org.watchsend.transfer.ResendQueue.count(this)), new View.OnClickListener() {
            public void onClick(View v) { org.watchsend.watch.ResendQueueActivity.show(WatchSettingsActivity.this); }
        });
        // 传输统计：累计收发条数/体积 + 最近 7 天
        addItem(I18nManager.get("stat_title"), org.watchsend.util.TransferStats.summary(this), new View.OnClickListener() {
            public void onClick(View v) { org.watchsend.watch.TransferStatsActivity.show(WatchSettingsActivity.this); }
        });

        // ── 网络与自动化：先协议与端口，再网页端（入口紧跟二维码），最后自启 ──
        addSection(I18nManager.get("network"));
        addSwitch(I18nManager.get("https_enable"), I18nManager.get("https_enable_desc"), prefs().getBoolean("use_https", false), new SwitchHandler() {
            public void onChanged(boolean v) {
                prefs().edit().putBoolean("use_https", v).commit();
                // 只存偏好不会改已有监听，必须重建，否则开关看起来生效、实际仍是旧协议
                org.watchsend.OldSendService.restartServer(WatchSettingsActivity.this);
            }
        });
        addItem(I18nManager.get("port"), String.valueOf(prefs().getInt("port", 53317)), new View.OnClickListener() {
            public void onClick(View v) { editPort(); }
        });
        // 网卡过滤（对齐 LocalSend 1.17.0 的高级设置项）：手表常同时挂 WiFi/蜂窝/热点，
        // 默认取的常常是蜂窝地址，同一局域网里的对方就永远连不上。这里允许指定走哪张网卡。
        addItem(I18nManager.get("net_iface"), ifaceLabel(), new View.OnClickListener() {
            public void onClick(View v) { pickIface(); }
        });
        addSwitch(I18nManager.get("web_enable"), I18nManager.get("web_enable_desc"), OldSendService.getPrefBooleanGlobal("web_enable", true), saveTo("web_enable"));
        addItem("▦ " + I18nManager.get("web_qr"), new View.OnClickListener() {
            public void onClick(View v) {
                // 网页端二维码：电脑摄像头扫一下就能打开，不必在手表上抄地址
                // 1.22.7：二维码里的端口必须跟实际监听端口一致（用户可能改过端口）
                org.watchsend.watch.WebShareQrActivity.show(WatchSettingsActivity.this,
                        "http://" + OldSendService.getLocalIp() + ":" + prefs().getInt("port", org.watchsend.Protocol.DEFAULT_PORT));
            }
        });
        addSwitch(I18nManager.get("download_share"), I18nManager.get("download_share_desc"), DownloadShare.isEnabled(), new SwitchHandler() {
            public void onChanged(boolean v) { DownloadShare.setEnabled(v); }
        });
        addSwitch(I18nManager.get("auto_start"), I18nManager.get("auto_start_desc"), OldSendService.getPrefBooleanGlobal("auto_start", false), saveTo("auto_start"));

        // 服务自愈：被系统回收后由闹钟每 15 分钟检查并拉起（1.12.0，默认开）
        addSwitch(I18nManager.get("service_guard"), I18nManager.get("service_guard_desc"),
                org.watchsend.util.ServiceGuard.isEnabled(this), new SwitchHandler() {
                    public void onChanged(boolean v) {
                        prefs().edit().putBoolean("service_guard", v).commit();
                        if (v) org.watchsend.util.ServiceGuard.schedule(WatchSettingsActivity.this);
                        else org.watchsend.util.ServiceGuard.cancel(WatchSettingsActivity.this);
                    }
                });

        // 按 WiFi 自动启停：连上记住的网络就开监听，离开就停，手表最省电的一档
        addSwitch(I18nManager.get("auto_wifi"), I18nManager.get("auto_wifi_desc"),
                prefs().getBoolean("auto_wifi", false), saveTo("auto_wifi"));
        addItem(I18nManager.get("auto_wifi_list"), autoWifiSummary(), new View.OnClickListener() {
            public void onClick(View v) { pickAutoWifi(); }
        });

        // 网络自检（1.14.0）：服务在跑、端口能连通、地址与 PIN 一眼可见，省掉"到底是谁的问题"
        addItem(I18nManager.get("diag_title"), diagSummary(), new View.OnClickListener() {
            public void onClick(View v) { org.watchsend.watch.NetworkDiagnoseActivity.show(WatchSettingsActivity.this); }
        });

        // ── 设备与安全：身份 → 口令（开关与取值相邻）→ 拦截规则 ──
        addSection(I18nManager.get("device_security"));
        addItem(I18nManager.get("set_name"), OldSendService.getAlias(this), new View.OnClickListener() {
            public void onClick(View v) { editName(); }
        });
        addSwitch(I18nManager.get("use_pin"), I18nManager.get("use_pin_desc"), OldSendService.getPrefBooleanGlobal("use_pin", false), saveTo("use_pin"));
        addItem(I18nManager.get("modify_pin"), prefs().getString("pin_code", org.watchsend.OldSendService.DEFAULT_PIN), new View.OnClickListener() {
            public void onClick(View v) { editPin(); }
        });
        addItem(I18nManager.get("filter_ext_title"), OldSendService.getPrefStringGlobal("filter_ext", "exe,bat,cmd,vbs,sh"), new View.OnClickListener() {
            public void onClick(View v) { editFilter(); }
        });
        addItem(I18nManager.get("manage_acl"), new View.OnClickListener() {
            public void onClick(View v) { manageAcl(); }
        });
        // 网页地址二维码（1.20.0 改）：以前编码 watchsend://pair?...，除了自家 App 谁都打不开，
        // 扫码到浏览器只会得到"不支持的协议"。改成 http://ip:port/，任何手机相机扫一下就能进网页端。
        addItem("▦ " + I18nManager.get("pair_qr"), new View.OnClickListener() {
            public void onClick(View v) { showPairQr(); }
        });

        // 极客模式 (Root/Shizuku)
        if (org.watchsend.util.ShellUtils.isRootAvailable() || org.watchsend.util.ShellUtils.isShizukuAvailable()) {
            addSection(I18nManager.get("geek_mode"));
            addSwitch(I18nManager.get("silent_install") + " (Beta)", I18nManager.get("silent_install_desc"), prefs().getBoolean("silent_install", false), saveTo("silent_install"));
            // 1.15.0：日志环形缓冲（内存 2000 行 + 文件 ≤256KB），这里只给"导出/清空"两个动作
            addSwitch(I18nManager.get("log_file"), I18nManager.get("log_file_desc"),
                    prefs().getBoolean("log_file", true), saveTo("log_file"));
            addItem(I18nManager.get("export_log"), logSummary(), new View.OnClickListener() {
                public void onClick(View v) { exportLog(); }
            });
            // 1.18.0：对齐 LocalSend 上游 CHANGELOG 1.19.0「feat: add a copy button to the log screens」
            // commit 44f48f18 —— 手表上系统分享常常没有可用目标（exportLog 会退到提示），
            // 复制到剪贴板是最省事的一条路：复制完可以直接在聊天框粘贴发给对方。
            addItem(I18nManager.get("log_copy"), new View.OnClickListener() {
                public void onClick(View v) { copyLog(); }
            });
            addItem(I18nManager.get("clear_logs"), new View.OnClickListener() {
                public void onClick(View v) {
                    org.watchsend.util.LogRing.clear(WatchSettingsActivity.this);
                    android.widget.Toast.makeText(WatchSettingsActivity.this,
                            I18nManager.get("logs_cleared"), android.widget.Toast.LENGTH_SHORT).show();
                    recreate();
                }
            });
        }

        // ── 其他：不可逆操作与信息页 ──
        addSection(I18nManager.get("other"));
        // 电池优化白名单（1.13.0）：只做跳转引导，不申请 REQUEST_IGNORE_BATTERY_OPTIMIZATIONS 权限，
        // 由用户在系统设置里亲手加入，避免上架审核和"后台常驻"争议。
        addItem(I18nManager.get("battery_opt"), isIgnoringBattery() ? I18nManager.get("battery_opt_on") : I18nManager.get("battery_opt_off"),
                new View.OnClickListener() {
                    public void onClick(View v) {
                        try {
                            startActivity(new Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
                        } catch (Throwable t) {
                            // 部分手表 ROM 没有这个页面，退到应用详情页的电池设置
                            try {
                                startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        android.net.Uri.parse("package:" + getPackageName())));
                            } catch (Throwable ignored) {}
                        }
                    }
                });
        addItem(I18nManager.get("backup"), new View.OnClickListener() {
            public void onClick(View v) { backupDialog(); }
        });
        addItem(I18nManager.get("about"), new View.OnClickListener() {
            public void onClick(View v) { aboutDialog(); }
        });
    }

    private String hourLabel(int h) { return (h < 10 ? "0" + h : String.valueOf(h)) + ":00"; }

    /** 网页地址二维码：内容就是本机网页端入口，手机相机扫码直接进页面，不需要装 App。 */
    private void showPairQr() {
        String ip = OldSendService.getLocalIp();
        int port = prefs().getInt("port", 53317);
        if (ip == null || ip.length() == 0) {
            android.widget.Toast.makeText(this, I18nManager.get("ipv6_not_found"), android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        // 网页端没开的话，扫出来是 404，比"协议不支持"更让人困惑，先提醒去开。
        // 默认值必须与服务端判断（WebShareHandler 里 getPrefBooleanGlobal 的 true）一致，
        // 否则从没动过这个开关的用户会被误报"请先开启网页分享"（1.21.1 修正）
        if (!OldSendService.getPrefBooleanGlobal("web_enable", true)) {
            android.widget.Toast.makeText(this, I18nManager.get("web_off_hint"), android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        org.watchsend.watch.WebShareQrActivity.show(this, "http://" + ip + ":" + port + "/");
    }

    /** 是否已被系统豁免电池优化：判断不了就当没加入，让用户自己去点，不会误报"已完成"。 */
    private boolean isIgnoringBattery() {
        try {
            android.os.PowerManager pm = (android.os.PowerManager) getSystemService(android.content.Context.POWER_SERVICE);
            return pm != null && pm.isIgnoringBatteryOptimizations(getPackageName());
        } catch (Throwable t) {
            return false;
        }
    }

    /** 接收位置：值 → 显示文案。 */
    private String recvLocationLabel() {
        String mode = prefs().getString("recv_location", "auto");
        if ("received".equals(mode)) return I18nManager.get("recv_loc_received");
        if ("album".equals(mode)) return I18nManager.get("recv_loc_album");
        return I18nManager.get("recv_loc_auto");
    }

    private void pickRecvLocation() {
        final String[] values = {"auto", "received", "album"};
        String[] labels = {I18nManager.get("recv_loc_auto"), I18nManager.get("recv_loc_received"), I18nManager.get("recv_loc_album")};
        pendingRecvLoc = values;
        UikitFullListActivity.show(this, I18nManager.get("recv_location"), labels, 6040);
    }

    /** 静默起止时间：24 个整点，手表上逐项选比系统 TimePicker 快得多。 */
    private void pickQuietHour(final boolean start) {
        String[] items = new String[24];
        for (int h = 0; h < 24; h++) items[h] = hourLabel(h);
        UikitFullListActivity.show(this,
                I18nManager.get(start ? "quiet_start" : "quiet_end"), items, start ? 6033 : 6034);
    }

    private String autoWifiSummary() {
        java.util.Set<String> list = OldSendService.autoWifiSsids(this);
        if (list.isEmpty()) return I18nManager.get("list_empty");
        StringBuilder sb = new StringBuilder();
        for (String x : list) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(x);
        }
        return sb.toString();
    }

    /** 记住的网络列表：当前连着的那个可以直接加/移，已记住的点一下就删除。 */
    private void pickAutoWifi() {
        String cur = OldSendService.currentWifiSsid();
        java.util.Set<String> list = OldSendService.autoWifiSsids(this);
        java.util.ArrayList<String> entries = new java.util.ArrayList<String>();
        if (cur != null) entries.add((list.contains(cur) ? "✓ " : "+ ") + cur);
        for (String x : list) {
            if (cur == null || !x.equals(cur)) entries.add("- " + x);
        }
        if (entries.isEmpty()) {
            Toast.makeText(this, I18nManager.get("list_empty"), Toast.LENGTH_SHORT).show();
            return;
        }
        pendingWifiEntries = entries.toArray(new String[0]);
        UikitFullListActivity.show(this, I18nManager.get("auto_wifi_list"), pendingWifiEntries, 6032);
    }

    private String currentShapeLabel() {
        int shape = prefs().getInt("screen_shape", 0);
        if (shape == 1) return I18nManager.get("shape_round");
        if (shape == 2) return I18nManager.get("shape_square");
        return I18nManager.get("shape_auto");
    }

    private String getUiSizeLabel() {
        float scale = prefs().getFloat("ui_scale", 1.0f);
        if (scale <= 0.85f) return I18nManager.get("ui_size_small");
        if (scale >= 1.15f) return I18nManager.get("ui_size_large");
        return I18nManager.get("ui_size_medium");
    }


    private String currentThemeLabel() {
        String mode = prefs().getString("theme_mode", "auto");
        if ("dark".equals(mode)) return I18nManager.get("theme_dark");
        if ("light".equals(mode)) return I18nManager.get("theme_light");
        return I18nManager.get("theme_auto");
    }

    private void pickTheme() {
        final String[] items = {I18nManager.get("theme_auto"), I18nManager.get("theme_light"), I18nManager.get("theme_dark")};
        UikitFullListActivity.show(this, I18nManager.get("theme_mode"), items, 6010);
    }

    private String currentLangLabel() {
        String lang = prefs().getString("app_lang", "system");
        if ("key".equals(lang)) return "debug_keys";
        // 语言表由 I18nManager 统一维护（v1.7.7 起扩展到 50+ 种，不再在这里写死）
        for (int i = 0; i < I18nManager.langCount(); i++) {
            if (I18nManager.codeAt(i).equals(lang)) return I18nManager.labelAt(i);
        }
        return lang;
    }

    private void addSection(String title) {
        boolean isDark = ThemeUtils.isDarkMode(this);
        TextView tv = new TextView(this);
        tv.setText(title); tv.setTextSize(12);
        tv.setGravity(org.watchsend.uikit.RtlSupport.startGravity());
        tv.setTextColor(isDark ? 0xFFAAAAAA : 0xFF666666);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setPadding(dp(12), dp(10), dp(12), dp(4));
        container.addView(tv);
    }

        private void addSwitch(String label, boolean value, final SwitchHandler handler) {
        addSwitch(label, null, value, handler);
    }

private void addSwitch(String label, String subLabel, boolean value, final SwitchHandler handler) {
        boolean isDark = ThemeUtils.isDarkMode(this);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(12), dp(16), dp(12));
        row.setBackground(WatchUiUtils.getPillBackground(this));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        row.setLayoutParams(lp);

        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);
        textCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        TextView tvTitle = new TextView(this);
        tvTitle.setText(label); tvTitle.setTextSize(16);
        tvTitle.setTextColor(isDark ? 0xFFE0E0E0 : 0xFF1C1B1F);
        org.watchsend.uikit.TextFit.wrap(tvTitle, 2); // 德/俄长词最多两行，超出省略
        tvTitle.setGravity(org.watchsend.uikit.RtlSupport.startGravity());
        textCol.addView(tvTitle);

        if (subLabel != null) {
            TextView tvSub = new TextView(this);
            tvSub.setText(subLabel); tvSub.setTextSize(12);
            tvSub.setTextColor(isDark ? 0xFFAAAAAA : 0xFF666666);
            tvSub.setPadding(0, dp(2), 0, 0);
            // 说明文字在中日韩只要一两行，德/俄能到 70em 以上（六七行）。限三行、尾部省略，
            // 被截断的长说明改成点正文区打开全文页，短语言的正文区点了也给全文，不额外占高度。
            org.watchsend.uikit.TextFit.wrap(tvSub, 3);
            tvSub.setGravity(org.watchsend.uikit.RtlSupport.startGravity());
            final String fullDesc = subLabel;
            final String fullTitle = label;
            textCol.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    org.watchsend.uikit.UikitFullTextActivity.show(WatchSettingsActivity.this,
                            fullTitle, fullDesc, I18nManager.get("confirm"), 6090); // 6090 为本页「说明全文」专用，无结果处理分支
                }
            });
            textCol.addView(tvSub);
        }
        row.addView(textCol);

        UikitCompatSwitch cb = new UikitCompatSwitch(this);
        cb.setLayoutParams(new LinearLayout.LayoutParams(dp(44), dp(26)));
        cb.setChecked(value);
        cb.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean c) { handler.onChanged(c); }
        });
        row.addView(cb);
        container.addView(row);
    }

    /** 无当前值的入口行（备份、关于、二维码等），右侧只有箭头。 */
    private void addItem(String label, View.OnClickListener click) {
        addItem(label, null, click);
    }

    /**
     * 带当前值的入口行：标题 16sp + 当前值副行 12sp。
     * 以前把值拼进标题（"设备名: 我的表"、"过滤扩展名: exe,bat,..."），
     * 圆表 320px 宽下长值会折行把箭头挤掉，改为与开关行一致的上下两行。
     */
    private void addItem(String label, String value, View.OnClickListener click) {
        boolean isDark = ThemeUtils.isDarkMode(this);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(12), dp(16), dp(12));
        row.setBackground(WatchUiUtils.getPillBackground(this));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        row.setLayoutParams(lp);

        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);
        textCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        TextView tvTitle = new TextView(this);
        tvTitle.setText(label); tvTitle.setTextSize(16);
        tvTitle.setTextColor(isDark ? 0xFFE0E0E0 : 0xFF1C1B1F);
        org.watchsend.uikit.TextFit.wrap(tvTitle, 2); // 德/俄长词最多两行，超出省略
        tvTitle.setGravity(org.watchsend.uikit.RtlSupport.startGravity());
        textCol.addView(tvTitle);

        if (value != null && value.length() > 0) {
            TextView tvValue = new TextView(this);
            tvValue.setText(value); tvValue.setTextSize(12);
            tvValue.setTextColor(isDark ? 0xFFAAAAAA : 0xFF666666);
            tvValue.setPadding(0, dp(2), dp(6), 0);
            org.watchsend.uikit.TextFit.wrap(tvValue, 2);
            tvValue.setGravity(org.watchsend.uikit.RtlSupport.startGravity());
            textCol.addView(tvValue);
        }
        row.addView(textCol);

        TextView arrow = new TextView(this);
        // RTL 语言的阅读方向相反，箭头也跟着指左
        arrow.setText(org.watchsend.uikit.RtlSupport.isRtl() ? "<" : ">"); arrow.setTextSize(18);
        arrow.setTextColor(isDark ? org.watchsend.uikit.UikitColor.getAccentColor(this, true) : 0xFF999999);
        row.addView(arrow);

        row.setOnClickListener(click);
        container.addView(row);
    }

    private String wifiLimitLabel() {
        int mb = wifiLimitMb();
        return mb <= 0 ? I18nManager.get("wifi_only_limit_all") : String.format(I18nManager.get("mb_fmt"), mb);
    }

    private int wifiLimitMb() {
        return prefs().getInt("wifi_only_limit_mb", 10);
    }

    private void pickWifiLimit() {
        // 0 = 全部拒收（只在 Wi-Fi 下接收）
        final String[] items = {
                "1 MB", "5 MB", "10 MB", "50 MB", "100 MB", I18nManager.get("wifi_only_limit_all")
        };
        UikitFullListActivity.show(this, I18nManager.get("wifi_only_limit"), items, 6080);
    }

    private String cleanDaysLabel() {
        return String.format(I18nManager.get("days_fmt"), org.watchsend.util.AutoCleaner.days(this));
    }

    private void pickCleanDays() {
        final String[] items = {"1", "3", "7", "14", "30"};
        UikitFullListActivity.show(this, I18nManager.get("clean_days"), items, 6081);
    }

    private String cleanMaxLabel() {
        int mb = org.watchsend.util.AutoCleaner.maxMb(this);
        return mb <= 0 ? I18nManager.get("clean_unlimited") : String.format(I18nManager.get("mb_fmt"), mb);
    }

    private void pickCleanMax() {
        final String[] items = {"100 MB", "300 MB", "500 MB", "1000 MB", I18nManager.get("clean_unlimited")};
        UikitFullListActivity.show(this, I18nManager.get("clean_max"), items, 6082);
    }

    /** 限速阈值摘要：显示一位小数，1.5 MB/s 这类值读起来直观。 */
    private String rateLimitLabel() {
        float mbps = org.watchsend.util.PowerGuard.clampMbps(
                prefs().getFloat("rate_limit_mbps", org.watchsend.util.PowerGuard.RATE_DEFAULT_MBPS));
        return String.format(java.util.Locale.US, "%.1f MB/s", mbps);
    }

    /** 日志摘要：有文件就显示体积，否则显示内存行数，让用户知道点开有东西可导。 */
    private String logSummary() {
        File lf = org.watchsend.util.LogRing.file(this);
        if (lf != null && lf.exists()) return formatSizeShort(lf.length());
        return I18nManager.get("log_memory_only");
    }

    private String formatSizeShort(long bytes) {
        // 十进制单位（对齐 LocalSend 1.18.0）
        return org.watchsend.util.SizeFmt.sizeShort(bytes);
    }

    /** 导出日志：走系统分享，手表上一般分享给手机/邮件；没有可用目标时提示而不是崩。 */
    private void exportLog() {
        File lf = org.watchsend.util.LogRing.file(this);
        if (lf == null || !lf.exists() || lf.length() == 0) {
            android.widget.Toast.makeText(this, I18nManager.get("log_empty"), android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            android.net.Uri uri = org.watchsend.util.FileProviderEx.uriFor(this, lf);
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_STREAM, uri);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(i, I18nManager.get("export_log")));
        } catch (Throwable t) {
            // 手表没有可分享的 App：退到网页端下载（/web/log/export）
            android.widget.Toast.makeText(this, I18nManager.get("log_export_hint"),
                    android.widget.Toast.LENGTH_LONG).show();
        }
    }

    /**
     * 复制日志到剪贴板（1.18.0，对齐 LocalSend 上游 1.19.0 的日志页复制按钮）。
     *
     * 只放最近 200 行：整份日志可达 256 KB，塞进剪贴板后粘到聊天框会被大部分输入法截断，
     * 甚至让输入法卡住；200 行足够覆盖一次失败传输的完整上下文。
     */
    private void copyLog() {
        try {
            String all = org.watchsend.util.LogRing.dump(this);
            if (all == null || all.length() == 0) {
                android.widget.Toast.makeText(this, I18nManager.get("log_empty"),
                        android.widget.Toast.LENGTH_SHORT).show();
                return;
            }
            String[] lines = all.split("\n");
            int from = lines.length > 200 ? lines.length - 200 : 0;
            StringBuilder sb = new StringBuilder();
            for (int i = from; i < lines.length; i++) sb.append(lines[i]).append('\n');
            android.content.ClipboardManager cm =
                    (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm == null) throw new IllegalStateException("no clipboard");
            cm.setPrimaryClip(android.content.ClipData.newPlainText("WatchSend log", sb.toString()));
            android.widget.Toast.makeText(this, I18nManager.get("log_copied"),
                    android.widget.Toast.LENGTH_SHORT).show();
        } catch (Throwable t) {
            // 部分 ROM 会限制后台应用写剪贴板，失败时给出明确提示而不是静默
            android.widget.Toast.makeText(this, I18nManager.get("log_export_hint"),
                    android.widget.Toast.LENGTH_LONG).show();
        }
    }

    /** 当前网卡过滤：没选时显示"自动"，选了就直接显示网卡名（wlan0 / rmnet_data0 这种技术名反而是用户要的）。 */
    private String ifaceLabel() {
        String f = org.watchsend.OldSendService.getPrefStringGlobal("iface_filter", "");
        return f.length() > 0 ? f : I18nManager.get("net_iface_auto");
    }

    private void pickIface() {
        java.util.List<String> names = org.watchsend.OldSendService.listInterfaceNames();
        String[] items = new String[names.size() + 1];
        items[0] = I18nManager.get("net_iface_auto");
        for (int i = 0; i < names.size(); i++) items[i + 1] = names.get(i);
        UikitFullListActivity.show(this, I18nManager.get("net_iface"), items, 6090);
    }

    private String pctLabel(int pct) {        return String.format(I18nManager.get("pct_fmt"), pct);
    }

    private void pickBatteryPct() {
        final String[] items = {"10%", "15%", "20%", "30%", "50%"};
        UikitFullListActivity.show(this, I18nManager.get("battery_pause_th"), items, 6083);
    }

    /** 自检入口右侧的状态摘要：服务在跑就显示地址，没跑就明说。 */
    private String diagSummary() {
        if (!OldSendService.isServiceRunning) return I18nManager.get("diag_off");
        return OldSendService.getLocalIp() + ":" + prefs().getInt("port", 53317);
    }

    private void pickShape() {
        final String[] items = {I18nManager.get("shape_auto"), I18nManager.get("shape_round"), I18nManager.get("shape_square")};
        UikitFullListActivity.show(this, I18nManager.get("screen_shape"), items, 6011);
    }

    private void pickUiSize() {
        final float currentScale = prefs().getFloat("ui_scale", 1.0f);
        UikitFullSliderActivity.show(this, I18nManager.get("ui_size"), currentScale, 6020);
    }

    private void pickLang() {
        // 语言表来自 I18nManager（当前 50+ 种），末尾多一项开发者用的 debug_keys
        int n = I18nManager.langCount();
        String[] items = new String[n + 1];
        for (int i = 0; i < n; i++) items[i] = I18nManager.labelAt(i);
        items[n] = "debug_keys";
        UikitFullListActivity.show(this, I18nManager.get("language"), items, 6012);
    }

    private void editPin() {
        UikitFullInputActivity.show(this, I18nManager.get("modify_pin"), prefs().getString("pin_code", org.watchsend.OldSendService.DEFAULT_PIN), null, 6016);
    }

    private void editPort() {
        UikitFullInputActivity.show(this, I18nManager.get("port"), String.valueOf(prefs().getInt("port", 53317)), null, 6017);
    }

    private void editFilter() {
        UikitFullInputActivity.show(this, I18nManager.get("filter_ext_title"), OldSendService.getPrefStringGlobal("filter_ext", "exe,bat,cmd,vbs,sh"), null, 6018);
    }

    private void editName() {        UikitFullInputActivity.show(this, I18nManager.get("set_name"), OldSendService.getAlias(this), null, 6019);
    }

    private void manageAcl() {
        String[] items = {I18nManager.get("view_whitelist"), I18nManager.get("view_blacklist"), I18nManager.get("clear_all")};
        UikitFullListActivity.show(this, I18nManager.get("manage_acl"), items, 6013);
    }

    /** 快速保存三态选择（对应官方 QuickSaveMode）。当前生效项打勾，避免选完看不出结果。 */
    private void pickQuickSave() {
        String cur = QuickSave.getMode();
        java.util.ArrayList<org.watchsend.uikit.UikitListItemModel> items = new java.util.ArrayList<org.watchsend.uikit.UikitListItemModel>();
        items.add(new org.watchsend.uikit.UikitListItemModel(
                QuickSave.label(QuickSave.OFF), QuickSave.OFF.equals(cur) ? "✓" : null));
        items.add(new org.watchsend.uikit.UikitListItemModel(
                QuickSave.label(QuickSave.ON), QuickSave.ON.equals(cur) ? "✓" : null));
        items.add(new org.watchsend.uikit.UikitListItemModel(
                QuickSave.label(QuickSave.PAIRED), QuickSave.PAIRED.equals(cur) ? "✓" : null));
        UikitFullListActivity.show(this, I18nManager.get("quick_save"), items, 6030);
    }

    /** 收藏设备列表，选中即移除（收藏同时是 paired 模式的白名单）。 */
    private void manageFavorites() {
        org.json.JSONArray arr = FavoritesStore.list();
        if (arr.length() == 0) {
            Toast.makeText(this, I18nManager.get("favorites_empty"), Toast.LENGTH_SHORT).show();
            return;
        }
        String[] items = new String[arr.length()];
        for (int i = 0; i < arr.length(); i++) {
            org.json.JSONObject o = arr.optJSONObject(i);
            String alias = o == null ? "" : o.optString("alias", "");
            String ip = o == null ? "" : o.optString("ip", "");
            items[i] = alias.length() > 0 ? alias + " (" + ip + ")" : ip;
        }
        UikitFullListActivity.show(this, I18nManager.get("favorites"), items, 6031);
    }

    private void showSpecificList(final String key) {
        String s = OldSendService.getPrefStringGlobal(key, "");
        if (s.trim().isEmpty()) { Toast.makeText(this, I18nManager.get("list_empty"), Toast.LENGTH_SHORT).show(); return; }
        pendingAclKey = key;
        String[] arr = s.split(",");
        UikitFullListActivity.show(this, key.equals("whitelist") ? I18nManager.get("whitelist_title") : I18nManager.get("blacklist_title"), arr, 6014);
    }

    private void backupDialog() {
        String[] items = {I18nManager.get("backup_export"), I18nManager.get("backup_import")};
        UikitFullListActivity.show(this, I18nManager.get("backup_title"), items, 6015);
    }

    private void aboutDialog() {
        String msg = "WatchSend · Watch Edition\nv" + org.watchsend.BuildConfig.VERSION_NAME + "\n\n" + I18nManager.get("author") + ": styisme\nAI " + I18nManager.get("contributors") + "\nMIT License\n\n" + I18nManager.get("about_desc");
        UikitFullTextActivity.show(this, I18nManager.get("about"), msg, I18nManager.get("confirm"), 6021);
    }

    private int dp(int val) { return (int)(val * getResources().getDisplayMetrics().density); }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null) return;

        // 6080-6083 1.14.0 的数值选择项（仅 Wi-Fi 阈值 / 清理天数 / 清理上限 / 电量阈值）
        if (requestCode >= 6080 && requestCode <= 6083) {
            int pos = data.getIntExtra(UikitFullListActivity.EXTRA_RESULT_INDEX, -1);
            if (pos < 0) return;
            if (requestCode == 6080) {
                int[] mb = {1, 5, 10, 50, 100, 0};
                if (pos < mb.length) prefs().edit().putInt("wifi_only_limit_mb", mb[pos]).commit();
            } else if (requestCode == 6081) {
                int[] d = {1, 3, 7, 14, 30};
                if (pos < d.length) org.watchsend.util.AutoCleaner.setDays(this, d[pos]);
            } else if (requestCode == 6082) {
                int[] mb = {100, 300, 500, 1000, 0};
                if (pos < mb.length) org.watchsend.util.AutoCleaner.setMaxMb(this, mb[pos]);
            } else {
                int[] p = {10, 15, 20, 30, 50};
                if (pos < p.length) prefs().edit().putInt("battery_pause_pct", p[pos]).commit();
            }
            recreate();
            return;
        }

        // 6090 网卡过滤：0 = 自动，其余对应 OldSendService.listInterfaceNames() 的顺序
        if (requestCode == 6090) {
            int pos = data.getIntExtra(UikitFullListActivity.EXTRA_RESULT_INDEX, -1);
            if (pos >= 0) {
                String name = pos == 0 ? "" : org.watchsend.OldSendService.listInterfaceNames().get(pos - 1);
                prefs().edit().putString("iface_filter", name).commit();
                // 换网卡会改监听/广播用的地址，必须重建服务才真的生效
                org.watchsend.OldSendService.restartServer(this);
                recreate();
            }
            return;
        }

        // 6030 快速保存三态
        if (requestCode == 6030) {
            int pos = data.getIntExtra(UikitFullListActivity.EXTRA_RESULT_INDEX, -1);
            String mode = pos == 0 ? QuickSave.OFF
                    : pos == 1 ? QuickSave.ON
                    : pos == 2 ? QuickSave.PAIRED : null;
            if (mode != null && !QuickSave.setMode(mode)) {
                // 真的写不进去时明确提示，别再静默回滚
                Toast.makeText(this, I18nManager.get("failed_prefix") + I18nManager.get("quick_save"),
                        Toast.LENGTH_SHORT).show();
            }
            recreate();
            return;
        }
        // 6040 接收位置三选
        if (requestCode == 6040) {
            int pos = data.getIntExtra(UikitFullListActivity.EXTRA_RESULT_INDEX, -1);
            if (pos >= 0 && pendingRecvLoc != null && pos < pendingRecvLoc.length) {
                prefs().edit().putString("recv_location", pendingRecvLoc[pos]).commit();
                recreate();
            }
            return;
        }
        // 6031 收藏设备（选中即移除，便于在手表上管理）
        if (requestCode == 6031) {
            int pos = data.getIntExtra(UikitFullListActivity.EXTRA_RESULT_INDEX, -1);
            org.json.JSONArray arr = FavoritesStore.list();
            if (pos >= 0 && pos < arr.length()) {
                org.json.JSONObject o = arr.optJSONObject(pos);
                if (o != null) FavoritesStore.remove(o.optString("fingerprint", ""));
                Toast.makeText(this, I18nManager.get("favorite_removed"), Toast.LENGTH_SHORT).show();
            }
            recreate();
            return;
        }
        // 6032 记住的 WiFi（"✓/+ 当前网络" 切换，" - 已记住" 删除）
        if (requestCode == 6032) {
            int pos = data.getIntExtra(UikitFullListActivity.EXTRA_RESULT_INDEX, -1);
            if (pos >= 0 && pendingWifiEntries != null && pos < pendingWifiEntries.length) {
                String entry = pendingWifiEntries[pos];
                String ssid = entry.length() > 2 ? entry.substring(2) : entry;
                java.util.Set<String> list = OldSendService.autoWifiSsids(this);
                java.util.Set<String> next = new java.util.HashSet<String>(list);
                if (next.contains(ssid)) next.remove(ssid); else next.add(ssid);
                OldSendService.setAutoWifiSsids(this, next);
                Toast.makeText(this, next.contains(ssid) ? I18nManager.get("added_to_list") : I18nManager.get("removed"), Toast.LENGTH_SHORT).show();
            }
            recreate();
            return;
        }
        // 6033 / 6034 静默起止时间
        if (requestCode == 6033 || requestCode == 6034) {
            int pos = data.getIntExtra(UikitFullListActivity.EXTRA_RESULT_INDEX, -1);
            if (pos >= 0) {
                if (requestCode == 6033) org.watchsend.util.QuietHours.setStartHour(this, pos);
                else org.watchsend.util.QuietHours.setEndHour(this, pos);
            }
            recreate();
            return;
        }
        // 6010 主题
        if (requestCode == 6010) {
            int pos = data.getIntExtra(UikitFullListActivity.EXTRA_RESULT_INDEX, -1);
            if (pos >= 0) {
                String[] modes = {"auto", "light", "dark"};
                prefs().edit().putString("theme_mode", modes[pos]).commit();
                org.watchsend.util.AppearanceEpoch.bump(this);
                recreate();
            }
            return;
        }
        // 6011 表盘形状
        if (requestCode == 6011) {
            int pos = data.getIntExtra(UikitFullListActivity.EXTRA_RESULT_INDEX, -1);
            if (pos >= 0) {
                prefs().edit().putInt("screen_shape", pos).commit();
                org.watchsend.util.AppearanceEpoch.bump(this);
                recreate();
            }
            return;
        }
        // 6012 语言：以前是 finish + 重新拉起 MainActivity，栈里会叠出第二个主界面，
        // 而栈内其它页面仍是旧语言。改为本页 recreate，其余页面靠外观纪元自检重建（1.21.1）
        if (requestCode == 6012) {
            int pos = data.getIntExtra(UikitFullListActivity.EXTRA_RESULT_INDEX, -1);
            if (pos >= 0) {
                // pos 末位是开发者用的 "key"（直接显示词条 key），其余从 I18nManager 取
                String chosen = (pos >= I18nManager.langCount()) ? "key" : I18nManager.codeAt(pos);
                prefs().edit().putString("app_lang", chosen).commit();
                org.watchsend.util.AppearanceEpoch.bump(this);
                Toast.makeText(this, I18nManager.get("lang_switched"), Toast.LENGTH_SHORT).show();
                recreate();
            }
            return;
        }
        // 6013 ACL 菜单
        if (requestCode == 6013) {
            int pos = data.getIntExtra(UikitFullListActivity.EXTRA_RESULT_INDEX, -1);
            if (pos == 2) { prefs().edit().remove("whitelist").remove("blacklist").commit(); recreate(); }
            else if (pos == 0 || pos == 1) showSpecificList(pos == 0 ? "whitelist" : "blacklist");
            return;
        }
        // 6014 白/黑名单条目移除
        if (requestCode == 6014) {
            int pos = data.getIntExtra(UikitFullListActivity.EXTRA_RESULT_INDEX, -1);
            String cur = OldSendService.getPrefStringGlobal(pendingAclKey, "");
            String[] arr = cur.split(",");
            if (pos >= 0 && pos < arr.length) {
                cur = cur.replace(arr[pos] + ",", "").replace(arr[pos], "");
                prefs().edit().putString(pendingAclKey, cur).commit();
                showSpecificList(pendingAclKey);
            }
            return;
        }
        // 6015 备份导出 / 导入
        if (requestCode == 6015) {
            int pos = data.getIntExtra(UikitFullListActivity.EXTRA_RESULT_INDEX, -1);
            android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (pos == 0) {
                try {
                    org.json.JSONObject o = new org.json.JSONObject();
                    for (java.util.Map.Entry<String, ?> e : prefs().getAll().entrySet()) o.put(e.getKey(), e.getValue());
                    cm.setPrimaryClip(android.content.ClipData.newPlainText("WatchSendBackup", o.toString()));
                    Toast.makeText(this, I18nManager.get("export_ok"), Toast.LENGTH_SHORT).show();
                } catch (Exception ignored) {}
            } else if (pos == 1) {
                try {
                    android.content.ClipData clip = cm.getPrimaryClip();
                    if (clip == null || clip.getItemCount() == 0) return;
                    String text = clip.getItemAt(0).coerceToText(this).toString();
                    org.json.JSONObject o = new org.json.JSONObject(text);
                    android.content.SharedPreferences.Editor ed = prefs().edit();
                    java.util.Iterator<String> keys = o.keys();
                    while (keys.hasNext()) {
                        String k = keys.next(); Object v = o.get(k);
                        if (v instanceof Boolean) ed.putBoolean(k, (Boolean) v);
                        else if (v instanceof Integer) ed.putInt(k, (Integer) v);
                        else if (v instanceof String) ed.putString(k, (String) v);
                    }
                    ed.commit();
                    Toast.makeText(this, I18nManager.get("import_ok"), Toast.LENGTH_SHORT).show();
                    recreate();
                } catch (Exception ignored) {}
            }
            return;
        }
        // 6016 PIN
        if (requestCode == 6016) {
            String text = data.getStringExtra(UikitFullInputActivity.EXTRA_RESULT_TEXT);
            if (text != null && text.length() > 0) { prefs().edit().putString("pin_code", text).commit(); recreate(); }
            return;
        }
        // 6017 端口
        if (requestCode == 6017) {
            String text = data.getStringExtra(UikitFullInputActivity.EXTRA_RESULT_TEXT);
            try {
                int p = Integer.parseInt(text.trim());
                if (p < 1 || p > 65535) throw new IllegalArgumentException("port out of range");
                prefs().edit().putInt("port", p).commit();
                // 端口改了要立刻换监听，否则对外仍监听旧端口，二维码/地址却是新端口（对不上）
                org.watchsend.OldSendService.restartServer(this);
                recreate();
            } catch (Exception ignored) {}
            return;
        }
        // 6018 文件后缀过滤
        if (requestCode == 6018) {
            String text = data.getStringExtra(UikitFullInputActivity.EXTRA_RESULT_TEXT);
            if (text != null) { prefs().edit().putString("filter_ext", text.replace(" ","").toLowerCase()).commit(); recreate(); }
            return;
        }
        // 6019 设备名称
        if (requestCode == 6019) {
            String text = data.getStringExtra(UikitFullInputActivity.EXTRA_RESULT_TEXT);
            if (text != null && text.length() > 0) {
                OldSendService.setAlias(this, text);
                // 服务启动时把 alias 传给 INFO/发现用的 handler，只存偏好对面看到的还是旧名字，
                // 必须重建监听才对外生效（1.21.1）
                org.watchsend.OldSendService.restartServer(this);
                recreate();
            }
            return;
        }
        // 6095 限速阈值滑块（1.15.0），单位 MB/s，直接存浮点
        if (requestCode == 6095) {
            Float mbps = (Float) data.getSerializableExtra(UikitFullSliderActivity.EXTRA_RESULT_SCALE);
            if (mbps != null) {
                prefs().edit().putFloat("rate_limit_mbps",
                        org.watchsend.util.PowerGuard.clampMbps(mbps)).commit();
                recreate();
            }
            return;
        }

        // 6020 字号滑块
        if (requestCode == 6020) {
            Float scale = (Float) data.getSerializableExtra(UikitFullSliderActivity.EXTRA_RESULT_SCALE);
            if (scale != null) {
                prefs().edit().putFloat("ui_scale", scale).commit();
                // 字号靠 attachBaseContext 里包一层缩放，只有重建界面才会重新计算（1.21.1）
                org.watchsend.util.AppearanceEpoch.bump(this);
                recreate();
            }
            return;
        }
        // 6021 关于页：纯展示，无需后续处理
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

    @Override
    protected void onResume() {
        super.onResume();
        // 外观类设置（主题/语言/缩放/形状/下巴/低性能）如果没有在本页立刻重建，
        // 回到本页时也要检查一次，避免停留在旧样式
        if (org.watchsend.util.AppearanceEpoch.changed(this, appearanceEpoch)) {
            appearanceEpoch = org.watchsend.util.AppearanceEpoch.current(this);
            recreate();
        }
    }
}
