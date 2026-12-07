package org.watchsend;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.watchsend.util.I18nManager;
import org.watchsend.util.ThemeUtils;
import org.watchsend.watch.WatchUiUtils;
import org.watchsend.uikit.UikitCompatSwitch;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import android.util.Base64;

public class CrossNetActivity extends Activity {

    @Override
    protected void attachBaseContext(android.content.Context newBase) {
        super.attachBaseContext(org.watchsend.watch.WatchUiUtils.wrapScale(newBase));
    }


    private static final String NTFY_URL = "https://ntfy.sh/wsx2_";
    
    private LinearLayout container;
    private TextView tvStatus, tvPinDisplay, tvFileInfo, tvIpv6Info, tvStunInfo;
    private EditText etPin, etDirectIp;
    private UikitCompatSwitch cbUseDirect;
    private Button btnGen, btnRecv, btnStunProbe, btnUpnpPunch;
    
    private Handler handler = new Handler();
    private boolean isTransferring = false;
    private List<Uri> pendingUris = new ArrayList<Uri>();
    private boolean pendingAppend = false;
    private String currentPin = null;
    
    private boolean isDark;
    private int colorMain, colorSec, colorAccent, bgSec;

    /** 本页创建时的外观版本号（见 AppearanceEpoch），仅在空闲时自我重建，避免打断正在跑的传输。 */
    private int appearanceEpoch;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        
        super.onCreate(savedInstanceState);
        I18nManager.init(this);
        appearanceEpoch = org.watchsend.util.AppearanceEpoch.current(this);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.activity_cross_net);
        org.watchsend.uikit.RtlSupport.apply(this);
        ThemeUtils.applyTheme(this);
        WatchUiUtils.applyEntryAnimation(this);

        isDark = ThemeUtils.isDarkMode(this);
        colorMain = isDark ? 0xFFE0E0E0 : 0xFF1C1B1F;
        colorSec = isDark ? 0xFFAAAAAA : 0xFF666666;
        colorAccent = org.watchsend.util.ThemeUtils.getAccentColor(this);
        bgSec = isDark ? R.drawable.watch_btn_secondary_dark : R.drawable.watch_btn_secondary;

        View rootCn = findViewById(R.id.root_cross_net);
        rootCn.setBackgroundColor(isDark ? 0xFF000000 : 0xFFF4F6F8);
        WatchUiUtils.applyRoundPadding(this, rootCn);

        container = (LinearLayout) findViewById(R.id.cross_net_container);
        ScrollView scrollView = (ScrollView) findViewById(R.id.cross_net_scroll);
        WatchUiUtils.setupWheelScroll(scrollView, container);

        buildUI();
    }

    private void buildUI() {
        container.removeAllViews();

        // 1. 居中大标题 (模仿设置页)
        TextView tvTitle = new TextView(this);
        tvTitle.setText(I18nManager.get("cross_net"));
        tvTitle.setTextSize(24);
        tvTitle.setTypeface(null, Typeface.BOLD);
        tvTitle.setTextColor(colorMain);
        tvTitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        titleLp.bottomMargin = dp(16);
        tvTitle.setLayoutParams(titleLp);
        container.addView(tvTitle);

        // 2. 副标题 (无需同一Wi-Fi)
        TextView tvDesc = new TextView(this);
        tvDesc.setText(I18nManager.get("cross_net_desc"));
        tvDesc.setTextSize(12);
        tvDesc.setTextColor(colorSec);
        tvDesc.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams descLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        descLp.bottomMargin = dp(20);
        tvDesc.setLayoutParams(descLp);
        container.addView(tvDesc);

        // ====== 构建列表项 ======

        // 高级项折叠：IPv6 / STUN / 直连以前占满首屏，普通用户只想知道"文件怎么过去"。
        // 现在默认收起，主流程留在上面，需要折腾 NAT 的人才展开。
        advancedBox = new LinearLayout(this);
        advancedBox.setOrientation(LinearLayout.VERTICAL);
        advancedBox.setVisibility(View.GONE);
        cardHost = advancedBox;

        // 卡片1：本机 IPv6
        tvIpv6Info = new TextView(this);
        tvIpv6Info.setText("IPv6: 正在获取...");
        tvIpv6Info.setTextColor(colorAccent);
        tvIpv6Info.setTextSize(12);
        addCardItem(I18nManager.get("local_ipv6"), tvIpv6Info, null);

        // 卡片2：STUN 探测
        tvStunInfo = new TextView(this);
        tvStunInfo.setText(I18nManager.get("not_probed"));
        tvStunInfo.setTextColor(colorSec);
        tvStunInfo.setTextSize(12);
        btnStunProbe = createSmallButton(I18nManager.get("stun_probe"));
        btnStunProbe.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                tvStunInfo.setText(I18nManager.get("probing"));
                new Thread(new Runnable() {
                    public void run() {
                        final String result = org.watchsend.util.StunClient.getPublicAddress();
                        handler.post(new Runnable() {
                            public void run() {
                                if (result.contains("失败") || result.contains("未知")) {
                                    tvStunInfo.setText(I18nManager.get("stun_fail"));
                                    tvStunInfo.setTextColor(0xFFD32F2F);
                                } else {
                                    tvStunInfo.setText(result);
                                    tvStunInfo.setTextColor(colorAccent);
                                    etDirectIp.setText(result);
                                }
                            }
                        });
                    }
                }).start();
            }
        });
        addCardItem(I18nManager.get("nat_addr"), tvStunInfo, btnStunProbe);

        // 卡片3：极速直连
        cbUseDirect = new UikitCompatSwitch(this);
        cbUseDirect.setLayoutParams(new LinearLayout.LayoutParams(dp(44), dp(26)));
        cbUseDirect.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                layoutDirectIp.setVisibility(isChecked ? View.VISIBLE : View.GONE);
                btnGen.setText(isChecked ? I18nManager.get("direct_send") : I18nManager.get("gen_pin_send"));
            }
        });
        addCardItem(I18nManager.get("direct_mode"), null, cbUseDirect);

        // 卡片4：直连 IP 输入框 (动态显示)
        layoutDirectIp = new LinearLayout(this);
        layoutDirectIp.setOrientation(LinearLayout.VERTICAL);
        layoutDirectIp.setBackground(WatchUiUtils.getPillBackground(this));
        layoutDirectIp.setPadding(dp(16), dp(8), dp(16), dp(8));
        LinearLayout.LayoutParams ipLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ipLp.bottomMargin = dp(8);
        layoutDirectIp.setLayoutParams(ipLp);
        layoutDirectIp.setVisibility(View.GONE);

        etDirectIp = new EditText(this);
        etDirectIp.setHint(I18nManager.get("input_direct_ip"));
        etDirectIp.setTextColor(colorMain);
        etDirectIp.setHintTextColor(colorSec);
        etDirectIp.setTextSize(13);
        etDirectIp.setBackground(null);
        etDirectIp.setPadding(0, dp(8), 0, dp(8));
        layoutDirectIp.addView(etDirectIp);
        advancedBox.addView(layoutDirectIp);

        // 高级区结束，回到主容器：下面都是主流程
        cardHost = container;

        // 卡片5：已选文件管理
        layoutSelectedFiles = new LinearLayout(this);
        layoutSelectedFiles.setOrientation(LinearLayout.HORIZONTAL);
        layoutSelectedFiles.setGravity(Gravity.CENTER_VERTICAL);
        layoutSelectedFiles.setBackground(WatchUiUtils.getPillBackground(this));
        layoutSelectedFiles.setPadding(dp(16), dp(12), dp(16), dp(12));
        LinearLayout.LayoutParams fileLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        fileLp.bottomMargin = dp(8);
        layoutSelectedFiles.setLayoutParams(fileLp);
        layoutSelectedFiles.setVisibility(View.GONE);

        tvFileInfo = new TextView(this);
        tvFileInfo.setTextSize(13);
        tvFileInfo.setTextColor(colorMain);
        tvFileInfo.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        layoutSelectedFiles.addView(tvFileInfo);

        TextView btnEdit = createTextButton(I18nManager.get("edit"));
        btnEdit.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                MainActivity.pendingUris = pendingUris;
                startActivity(new Intent(CrossNetActivity.this, SelectListActivity.class));
            }
        });
        layoutSelectedFiles.addView(btnEdit);
        container.addView(layoutSelectedFiles);

        // 卡片6：操作按钮 (生成密码)
        btnGen = new Button(this);
        btnGen.setText(I18nManager.get("select_file_gen_pin"));
        // 主操作按钮跟随动态主色（关闭动态取色时取到的就是默认绿）
        btnGen.setTextColor(org.watchsend.uikit.UikitColor.getOnPrimaryColor(this));
        btnGen.setTextSize(14);
        android.graphics.drawable.GradientDrawable genBg = new android.graphics.drawable.GradientDrawable();
        genBg.setCornerRadius(dp(26));
        genBg.setColor(org.watchsend.uikit.UikitColor.getPrimaryColor(this));
        btnGen.setBackground(genBg);
        btnGen.setMinHeight(0);
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(52));
        btnLp.bottomMargin = dp(8);
        btnGen.setLayoutParams(btnLp);
        btnGen.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (isTransferring) return;
                if (pendingUris.isEmpty()) {
                    pendingAppend = false;
                    pickFile();
                } else {
                    if (cbUseDirect.isChecked()) {
                        String ipStr = etDirectIp.getText().toString().trim();
                        if (ipStr.isEmpty()) {
                            Toast.makeText(CrossNetActivity.this, I18nManager.get("toast_input_ip"), Toast.LENGTH_SHORT).show();
                        } else {
                            startDirectSend(ipStr);
                        }
                    } else {
                        generatePinAndSend();
                    }
                }
            }
        });
        container.addView(btnGen);

        // 显示生成的 PIN
        tvPinDisplay = new TextView(this);
        tvPinDisplay.setTextSize(20);
        tvPinDisplay.setTypeface(null, Typeface.BOLD);
        tvPinDisplay.setTextColor(colorAccent);
        tvPinDisplay.setGravity(Gravity.CENTER);
        tvPinDisplay.setVisibility(View.GONE);
        LinearLayout.LayoutParams pinDispLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        pinDispLp.bottomMargin = dp(16);
        tvPinDisplay.setLayoutParams(pinDispLp);
        container.addView(tvPinDisplay);

        // 卡片7：接收密码区
        LinearLayout recvCard = new LinearLayout(this);
        recvCard.setOrientation(LinearLayout.HORIZONTAL);
        recvCard.setGravity(Gravity.CENTER_VERTICAL);
        recvCard.setBackground(WatchUiUtils.getPillBackground(this));
        recvCard.setPadding(dp(16), dp(8), dp(16), dp(8));
        LinearLayout.LayoutParams recvLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        recvLp.bottomMargin = dp(8);
        recvCard.setLayoutParams(recvLp);

        etPin = new EditText(this);
        etPin.setHint(I18nManager.get("input_pin_hint"));
        etPin.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        etPin.setTextColor(colorMain);
        etPin.setHintTextColor(colorSec);
        etPin.setTextSize(15);
        etPin.setBackground(null);
        etPin.setSingleLine(true);
        etPin.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        recvCard.addView(etPin);

        btnRecv = createSmallButton(I18nManager.get("receive"));
        btnRecv.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (isTransferring) return;
                String pin = etPin.getText().toString().trim();
                if (pin.length() != 6) {
                    Toast.makeText(CrossNetActivity.this, I18nManager.get("toast_input_pin"), Toast.LENGTH_SHORT).show();
                } else {
                    startReceive(pin);
                }
            }
        });
        recvCard.addView(btnRecv);
        container.addView(recvCard);

        // 状态提示
        tvStatus = new TextView(this);
        tvStatus.setTextSize(12);
        tvStatus.setTextColor(colorAccent);
        tvStatus.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams statusLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        statusLp.topMargin = dp(16);
        statusLp.bottomMargin = dp(16);
        tvStatus.setLayoutParams(statusLp);
        container.addView(tvStatus);

        // 取消：跨网链路可能挂很久（对方没发、网络抖动），必须能就地中断，不用退出页面
        btnCancel = new TextView(this);
        btnCancel.setText(I18nManager.get("cancel_transfer"));
        btnCancel.setTextSize(11);
        btnCancel.setTextColor(colorAccent);
        btnCancel.setGravity(Gravity.CENTER);
        btnCancel.setPadding(dp(8), dp(6), dp(8), dp(6));
        btnCancel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                cancelFlag = true;
                tvStatus.setText(I18nManager.get("cancelled"));
            }
        });
        container.addView(btnCancel);

        // 高级区（IPv6 / STUN / 直连）整块放在页面末尾，默认收起：
        // 首屏只剩"选文件 → 出码"和"输码 → 接收"，这就是跨网需要的全部操作。
        TextView btnAdv = createTextButton("⚙ " + I18nManager.get("advanced"));
        btnAdv.setGravity(Gravity.CENTER);
        btnAdv.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                boolean show = advancedBox.getVisibility() != View.VISIBLE;
                advancedBox.setVisibility(show ? View.VISIBLE : View.GONE);
                ((TextView) v).setText((show ? "▾ " : "⚙ ") + I18nManager.get("advanced"));
            }
        });
        container.addView(btnAdv);
        container.addView(advancedBox);
        
        // 1.22.7：端口跟设置里的实际监听端口走，不写死 53317
        String ipv6 = OldSendService.getIpv6();
        int p = getSharedPreferences("oldsend", MODE_PRIVATE).getInt("port", Protocol.DEFAULT_PORT);
        if (ipv6 != null) tvIpv6Info.setText("[" + ipv6 + "]:" + p);
        else tvIpv6Info.setText(I18nManager.get("ipv6_not_found"));
    }

    // ====== 辅助 UI 方法 ======
    
    private TextView btnCancel;
    private LinearLayout advancedBox;
    /** addCardItem 的落点：默认主容器，构建高级区时临时指向 advancedBox。 */
    private LinearLayout cardHost;
    private LinearLayout layoutDirectIp;
    private LinearLayout layoutSelectedFiles;

    private void addCardItem(String title, View subtitleView, View rightView) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(WatchUiUtils.getPillBackground(this));
        row.setPadding(dp(16), dp(12), dp(16), dp(12));
        
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        row.setLayoutParams(lp);

        LinearLayout textContainer = new LinearLayout(this);
        textContainer.setOrientation(LinearLayout.VERTICAL);
        textContainer.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTextSize(15);
        org.watchsend.uikit.TextFit.wrap(tvTitle, 2);
        tvTitle.setGravity(org.watchsend.uikit.RtlSupport.startGravity());
        tvTitle.setTextColor(colorMain);
        textContainer.addView(tvTitle);

        if (subtitleView != null) {
            LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            subLp.topMargin = dp(2);
            if (subtitleView instanceof TextView) org.watchsend.uikit.TextFit.wrap((TextView) subtitleView, 2);
            subtitleView.setLayoutParams(subLp);
            textContainer.addView(subtitleView);
        }

        row.addView(textContainer);

        if (rightView != null) {
            row.addView(rightView);
        }
        (cardHost != null ? cardHost : container).addView(row);
    }

    private Button createSmallButton(String text) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setTextSize(11);
        org.watchsend.uikit.TextFit.fitSingleLine(btn, 11, 8);
        btn.setTextColor(colorAccent);
        btn.setBackgroundResource(bgSec);
        btn.setMinHeight(0);
        btn.setMinWidth(0);
        btn.setPadding(dp(12), 0, dp(12), 0);
        btn.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(32)));
        return btn;
    }
    
    private TextView createTextButton(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(12);
        org.watchsend.uikit.TextFit.fitSingleLine(tv, 12, 9);
        tv.setTextColor(colorSec);
        tv.setPadding(dp(8), dp(8), dp(8), dp(8));
        return tv;
    }
    
    private int dp(int val) { return (int)(val * getResources().getDisplayMetrics().density); }

    // ================== 以下为业务逻辑（原样保留） ==================

    @Override
    protected void onResume() {
        super.onResume();
        if (MainActivity.pendingUris != null && MainActivity.pendingUris != pendingUris) {
            pendingUris = new ArrayList<Uri>(MainActivity.pendingUris);
        }
        // 外观在别处被改过（例如从设置回来）就重建一次；
        // 传输途中不重建，否则界面状态会和后台任务对不上
        if (!isTransferring && org.watchsend.util.AppearanceEpoch.changed(this, appearanceEpoch)) {
            appearanceEpoch = org.watchsend.util.AppearanceEpoch.current(this);
            recreate();
            return;
        }
        updateUI();
    }

    private void pickFile() {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("*/*");
        i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        startActivityForResult(Intent.createChooser(i, "选择文件"), 2001);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 2001 && resultCode == RESULT_OK && data != null) {
            if (!pendingAppend) pendingUris.clear();
            if (data.getClipData() != null) {
                int count = data.getClipData().getItemCount();
                for (int i = 0; i < count; i++) pendingUris.add(data.getClipData().getItemAt(i).getUri());
            } else if (data.getData() != null) {
                pendingUris.add(data.getData());
            }
            updateUI();
        }
    }

    private void updateUI() {
        if (pendingUris == null || pendingUris.isEmpty()) {
            layoutSelectedFiles.setVisibility(View.GONE);
            if (btnGen != null) btnGen.setText(I18nManager.get("select_file_gen_pin"));
        } else {
            layoutSelectedFiles.setVisibility(View.VISIBLE);
            long totalSize = 0;
            for (Uri u : pendingUris) {
                try {
                    Cursor cursor = getContentResolver().query(u, null, null, null, null);
                    if (cursor != null && cursor.moveToFirst()) {
                        int sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE);
                        if (sizeIndex != -1) totalSize += cursor.getLong(sizeIndex);
                        cursor.close();
                    }
                } catch (Exception ignored) {}
            }
            // 十进制单位（对齐 LocalSend 1.18.0），和系统文件管理器显示一致
            String sizeStr = org.watchsend.util.SizeFmt.size(totalSize);
            if (tvFileInfo != null) tvFileInfo.setText(I18nManager.get("selected_prefix") + pendingUris.size() + I18nManager.get("files_suffix") + sizeStr);
            if (btnGen != null) btnGen.setText(I18nManager.get("gen_pin_send"));
        }
    }

    private void generatePinAndSend() {
        int pin = 100000 + new Random().nextInt(900000);
        currentPin = String.valueOf(pin);
        tvPinDisplay.setText(I18nManager.get("pin_prefix") + currentPin);
        tvPinDisplay.setVisibility(View.VISIBLE);
        startSendSmart(currentPin);
    }

    // ===== 跨网传输层（1.20.0 重写）=====
    // 旧实现把 zip 按 3000 字节 base64 发到 ntfy：1 MB 文件要 340 多次请求，每片还 sleep 100ms，
    // 实测既慢又容易撞免费额度。现在改成整体 AES-GCM 加密 → 按 2 MB 切片上传，
    // 请求数少两个数量级，公共 topic 里也只剩密文。
    private static final int PART_SIZE = 2 * 1024 * 1024;
    /** 跨网走公共通道，明文超过这个体积就提示改走局域网/热点，避免手表内存被撑爆。 */
    private static final int MAX_PLAIN = 8 * 1024 * 1024;
    private volatile boolean cancelFlag = false;

    /**
     * 跨网发送总入口（1.21.0）：同一个 6 位码，先试直连，直连不通再走中转。
     * 顺序很重要——直连是满带宽，中转受公共通道限速（实测 30–70 KB/s）；
     * 但直连依赖 NAT 开洞成功，所以必须有一条一定通的退路，否则用户会以为功能坏了。
     */
    private void startSendSmart(final String pin) {
        isTransferring = true;
        cancelFlag = false;
        tvStatus.setText(I18nManager.get("direct_trying"));

        new Thread(new Runnable() {
            public void run() {
                try {
                    // 1) 先公布自己的地址（发送方是主动连出去的一方，本身不需要开洞）
                    org.watchsend.util.DirectLink.Setup self =
                            org.watchsend.util.DirectLink.prepareOutbound(53317);
                    org.watchsend.util.DirectLink.publish(pin, "s", self.cands);

                    // 2) 等对方公布它的地址，最多 20 秒（对方还要开洞，短了会误判）
                    java.util.List<org.watchsend.util.DirectLink.Cand> peer =
                            org.watchsend.util.DirectLink.fetch(pin, "r", 15, new org.watchsend.util.DirectLink.CancelFlag() {
                                public boolean isCancelled() { return cancelFlag; }
                            });
                    if (peer.isEmpty()) {
                        post(I18nManager.get("direct_fallback"));
                        relaySend(pin);
                        return;
                    }

                    // 3) 逐个探活，第一个连得上的就是它
                    org.watchsend.util.DirectLink.Cand best =
                            org.watchsend.util.DirectLink.probeFirstReachable(peer, new org.watchsend.util.DirectLink.CancelFlag() {
                                public boolean isCancelled() { return cancelFlag; }
                            });
                    if (best == null) {
                        post(I18nManager.get("direct_unreachable"));
                        relaySend(pin);
                        return;
                    }

                    // 4) 直连上传：走 LocalSend 的 prepare-upload + upload，对端就是正常的接收流程
                    post(I18nManager.get("direct_linked"));
                    java.util.List<File> files = collectPendingFiles();
                    org.watchsend.model.Device target = new org.watchsend.model.Device();
                    target.alias = I18nManager.get("direct_peer");
                    target.ip = org.watchsend.util.DirectLink.stripBrackets(best.host);
                    target.port = best.port;
                    target.https = false;

                    org.watchsend.transfer.Uploader.uploadFiles(target, files, new org.watchsend.transfer.Uploader.ProgressCallback() {
                        public void onProgress(final String stage, final long sent, final long total) {
                            handler.post(new Runnable() {
                                public void run() {
                                    if (total > 0) {
                                        tvStatus.setText(I18nManager.get("direct_speed_prefix")
                                                + (sent * 100 / total) + "%");
                                    }
                                }
                            });
                        }
                        public void onDone(final boolean ok, final String msg) {
                            if (ok) {
                                handler.post(new Runnable() {
                                    public void run() {
                                        isTransferring = false;
                                        tvStatus.setText(I18nManager.get("send_done"));
                                    }
                                });
                            } else {
                                // 连上了却传失败（比如对端开了 PIN、中途断网）：退回中转，别让用户重来
                                post(I18nManager.get("direct_failed_fallback"));
                                relaySend(pin);
                            }
                        }
                    });
                } catch (Throwable t) {
                    post(I18nManager.get("direct_fallback"));
                    relaySend(pin);
                }
            }
        }).start();
    }

    /** 把已选的 Uri 落到缓存目录，直连上传要求真实文件路径。 */
    private java.util.List<File> collectPendingFiles() throws Exception {
        java.util.List<File> files = new java.util.ArrayList<File>();
        for (Uri uri : pendingUris) {
            File out = new File(getCacheDir(), queryDisplayName(uri));
            InputStream is = getContentResolver().openInputStream(uri);
            FileOutputStream fos = new FileOutputStream(out);
            byte[] buf = new byte[8192];
            int n;
            while ((n = is.read(buf)) > 0) fos.write(buf, 0, n);
            is.close();
            fos.close();
            files.add(out);
        }
        return files;
    }

    /** 把开洞失败的技术原因翻译成用户能照做的一句话（直连失败最怕只说"失败"）。 */
    private String natReason(String message) {
        String m = message == null ? "" : message.toLowerCase();
        if (m.contains("cgnat")) return I18nManager.get("nat_cgnat");
        if (m.contains("no_upnp_router") || m.contains("no_response")) return I18nManager.get("nat_no_router");
        if (m.contains("conflict")) return I18nManager.get("nat_conflict");
        return I18nManager.get("nat_none");
    }

    /** 中转发送（原来的分片上传），直连失败时兜底。 */
    private void relaySend(final String pin) {
        isTransferring = true;
        cancelFlag = false;
        tvStatus.setText(I18nManager.get("packing"));

        new Thread(new Runnable() {
            public void run() {
                File tempZip = null;
                try {
                    tempZip = new File(getCacheDir(), "crossnet_" + pin + ".zip");
                    FileOutputStream fos = new FileOutputStream(tempZip);
                    ZipOutputStream zos = new ZipOutputStream(fos);
                    byte[] buf = new byte[8192];
                    for (Uri uri : pendingUris) {
                        InputStream is = getContentResolver().openInputStream(uri);
                        String name = queryDisplayName(uri);
                        zos.putNextEntry(new ZipEntry(name));
                        int n;
                        while ((n = is.read(buf)) > 0) zos.write(buf, 0, n);
                        is.close();
                        zos.closeEntry();
                    }
                    zos.close();
                    fos.close();

                    byte[] raw = readAllBytes(tempZip);
                    if (raw.length > MAX_PLAIN) throw new IOException(I18nManager.get("cross_too_big"));

                    post(I18nManager.get("encrypting"));
                    byte[] enc = org.watchsend.util.AesUtil.encrypt(raw, pin);
                    int parts = (enc.length + PART_SIZE - 1) / PART_SIZE;
                    long sentTotal = 0;
                    for (int i = 0; i < parts; i++) {
                        if (cancelFlag) throw new InterruptedException("cancelled");
                        int from = i * PART_SIZE;
                        int len = Math.min(PART_SIZE, enc.length - from);
                        byte[] part = new byte[len];
                        System.arraycopy(enc, from, part, 0, len);
                        uploadPartWithRetry(pin, i, parts, part);
                        sentTotal += len;
                        post(I18nManager.get("sending_prefix") + (sentTotal * 100 / enc.length) + "% · " + (i + 1) + "/" + parts);
                    }
                    tempZip.delete();
                    post(I18nManager.get("send_done"));
                    isTransferring = false;
                } catch (Throwable e) {
                    if (tempZip != null) tempZip.delete();
                    post(cancelFlag ? I18nManager.get("cancelled") : I18nManager.get("failed_prefix") + e.getClass().getSimpleName());
                    isTransferring = false;
                }
            }
        }).start();
    }

    /** 单片上传，失败退避重试 3 次：免费通道偶发 429/超时很常见，一次失败就整单作废太脆。 */
    private void uploadPartWithRetry(String pin, int idx, int parts, byte[] data) throws Exception {
        Throwable last = null;
        for (int attempt = 0; attempt < 3; attempt++) {
            if (cancelFlag) throw new InterruptedException("cancelled");
            try {
                java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(NTFY_URL + pin).openConnection();
                c.setConnectTimeout(20000);
                c.setReadTimeout(90000);
                c.setRequestMethod("POST");
                c.setDoOutput(true);
                c.setRequestProperty("Filename", "p" + idx + "_" + parts);
                OutputStream os = c.getOutputStream();
                os.write(data);
                os.flush();
                os.close();
                int code = c.getResponseCode();
                if (code >= 300) throw new IOException("http " + code);
                return;
            } catch (Throwable e) {
                last = e;
                Thread.sleep(1500 * (attempt + 1));
            }
        }
        throw (last instanceof Exception) ? (Exception) last : new IOException(String.valueOf(last));
    }

    private static byte[] readAllBytes(File f) throws Exception {
        java.io.FileInputStream in = new java.io.FileInputStream(f);
        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
        in.close();
        return bo.toByteArray();
    }

    private void post(final String s) {
        handler.post(new Runnable() { public void run() { tvStatus.setText(s); } });
    }

    private void startDirectSend(String ipStr) {
        String cleanIp = ipStr.trim();
        int port = 53317;
        
        if (cleanIp.contains(OldSendService.getLocalIp())) {
            tvStatus.setText(I18nManager.get("direct_self"));
            return;
        }

        cleanIp = cleanIp.replace("[", "").replace("]", "");
        int lastColon = cleanIp.lastIndexOf(':');
        if (lastColon != -1) {
            String possiblePort = cleanIp.substring(lastColon + 1);
            if (possiblePort.matches("\\d{1,5}")) {
                try {
                    port = Integer.parseInt(possiblePort);
                    cleanIp = cleanIp.substring(0, lastColon);
                } catch (Exception ignored) {}
            }
        }
        
        final String ip = cleanIp;
        final int finalPort = port;
        
        final org.watchsend.model.Device target = new org.watchsend.model.Device();
        target.alias = "公网设备";
        target.ip = ip;
        target.port = finalPort;
        target.https = false;

        isTransferring = true;
        tvStatus.setText(I18nManager.get("preparing_direct"));

        new Thread(new Runnable() {
            public void run() {
                final List<File> files = new ArrayList<File>();
                try {
                    for (Uri uri : pendingUris) {
                        File out = new File(getCacheDir(), queryDisplayName(uri));
                        InputStream is = getContentResolver().openInputStream(uri);
                        FileOutputStream fos = new FileOutputStream(out);
                        byte[] buf = new byte[8192];
                        int n;
                        while ((n = is.read(buf)) > 0) fos.write(buf, 0, n);
                        is.close(); fos.close();
                        files.add(out);
                    }
                } catch (Exception e) {
                    handler.post(new Runnable() { public void run() {
                        Toast.makeText(CrossNetActivity.this, I18nManager.get("read_failed"), Toast.LENGTH_SHORT).show();
                        isTransferring = false;
                        tvStatus.setText(I18nManager.get("prepare_failed"));
                    }});
                    return;
                }

                handler.post(new Runnable() { public void run() {
                    tvStatus.setText(I18nManager.get("direct_sending"));
                }});

                org.watchsend.transfer.Uploader.uploadFiles(target, files, new org.watchsend.transfer.Uploader.ProgressCallback() {
                    public void onProgress(final String stage, final long sent, final long total) {
                        handler.post(new Runnable() { public void run() {
                            if (total > 0) {
                                int pct = (int)(sent * 100 / total);
                                tvStatus.setText(I18nManager.get("sending_percent") + pct + "%");
                            }
                        }});
                    }
                    public void onDone(final boolean ok, final String msg) {
                        handler.post(new Runnable() { public void run() {
                            isTransferring = false;
                            tvStatus.setText(ok ? I18nManager.get("direct_send_done") : I18nManager.get("direct_failed") + msg);
                        }});
                    }
                });
            }
        }).start();
    }

    /**
     * 接收（1.20.0 重写）：先轮询收集片元信息，再按片号下载拼接，最后解密解压。
     * 片号写在 ntfy 的 Filename 头里（p<序号>_<总数>），不需要额外的控制消息。
     */
    private void startReceive(final String pin) {
        isTransferring = true;
        cancelFlag = false;
        tvStatus.setText(I18nManager.get("connecting"));

        new Thread(new Runnable() {
            public void run() {
                try {
                    // 先开洞并公布地址（1.21.0）：这一步决定对方能不能直连进来。
                    // 开洞失败不算错误——对方仍可走中转，只是慢；所以只提示，不中断。
                    org.watchsend.util.DirectLink.Setup self =
                            org.watchsend.util.DirectLink.prepareInbound(CrossNetActivity.this, 53317, 3600);
                    org.watchsend.util.DirectLink.publish(pin, "r", self.cands);
                    post(self.inboundReady ? I18nManager.get("direct_published")
                            : I18nManager.get("direct_no_hole") + " · " + natReason(self.message));

                    String pollUrl = NTFY_URL + pin + "/json?poll=1&since=all";
                    java.util.HashMap<Integer, String> urls = new java.util.HashMap<Integer, String>();
                    int parts = 0;
                    // 最多等 5 分钟（150 轮 × 2 秒）：再久就是对方根本没发
                    for (int round = 0; round < 150 && !cancelFlag && (parts == 0 || urls.size() < parts); round++) {
                        java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(pollUrl).openConnection();
                        c.setConnectTimeout(15000);
                        c.setReadTimeout(20000);
                        InputStream is = c.getInputStream();
                        java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(is, "UTF-8"));
                        String line;
                        while ((line = reader.readLine()) != null) {
                            if (line.trim().length() == 0) continue;
                            try {
                                org.json.JSONObject o = new org.json.JSONObject(line);
                                org.json.JSONObject att = o.optJSONObject("attachment");
                                if (att == null) continue;
                                String fn = att.optString("name", "");
                                if (!fn.startsWith("p")) continue;
                                int us = fn.indexOf('_');
                                if (us <= 0) continue;
                                int idx = Integer.parseInt(fn.substring(1, us));
                                int total = Integer.parseInt(fn.substring(us + 1));
                                if (parts == 0) parts = total;
                                urls.put(idx, att.optString("url", ""));
                            } catch (Exception ignored) {
                            }
                        }
                        reader.close();
                        is.close();
                        if (parts > 0 && urls.size() < parts) {
                            post(I18nManager.get("receiving_prefix") + urls.size() + "/" + parts);
                        }
                        if (parts == 0 || urls.size() < parts) Thread.sleep(2000);
                    }
                    if (parts == 0) throw new IOException("no part found");
                    if (urls.size() < parts) throw new IOException("missing parts " + urls.size() + "/" + parts);

                    java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
                    for (int i = 0; i < parts; i++) {
                        if (cancelFlag) throw new InterruptedException("cancelled");
                        String u = urls.get(i);
                        if (u == null || u.length() == 0) throw new IOException("part " + i + " empty");
                        byte[] d = downloadBytes(u);
                        bo.write(d, 0, d.length);
                        post(I18nManager.get("receiving_prefix") + (i + 1) + "/" + parts);
                    }
                    byte[] enc = bo.toByteArray();

                    post(I18nManager.get("decrypting"));
                    byte[] raw = org.watchsend.util.AesUtil.decrypt(enc, pin);

                    File tempZip = new File(getCacheDir(), "recv_crossnet_" + pin + ".zip");
                    FileOutputStream fos = new FileOutputStream(tempZip);
                    fos.write(raw);
                    fos.close();

                    post(I18nManager.get("recv_unzipping"));
                    File downloadDir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS);
                    ZipInputStream zis = new ZipInputStream(new FileInputStream(tempZip));
                    ZipEntry entry;
                    while ((entry = zis.getNextEntry()) != null) {
                        File outFile = new File(downloadDir, entry.getName());
                        FileOutputStream out = new FileOutputStream(outFile);
                        byte[] b = new byte[8192];
                        int len;
                        while ((len = zis.read(b)) > 0) out.write(b, 0, len);
                        out.close();
                    }
                    zis.close();
                    tempZip.delete();

                    post(I18nManager.get("recv_done"));
                    isTransferring = false;
                } catch (Throwable e) {
                    post(cancelFlag ? I18nManager.get("cancelled")
                            : I18nManager.get("recv_failed") + e.getClass().getSimpleName());
                    isTransferring = false;
                }
            }
        }).start();
    }

    private byte[] downloadBytes(String url) throws Exception {
        java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
        c.setConnectTimeout(20000);
        c.setReadTimeout(120000);
        InputStream in = c.getInputStream();
        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
        in.close();
        return bo.toByteArray();
    }

    private String queryDisplayName(Uri uri) {
        if ("file".equals(uri.getScheme())) return new File(uri.getPath()).getName();
        String name = null; Cursor c = null;
        try { c = getContentResolver().query(uri, new String[] { "_display_name" }, null, null, null); if (c != null && c.moveToFirst()) name = c.getString(0); } catch (Exception ignored) {} finally { if (c != null) try { c.close(); } catch (Exception ignored) {} }
        if (name == null) name = uri.getLastPathSegment();
        return name == null ? "file" : name;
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
