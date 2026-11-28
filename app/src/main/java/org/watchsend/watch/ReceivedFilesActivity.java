package org.watchsend.watch;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.watchsend.R;
import org.watchsend.transfer.DownloadShare;
import org.watchsend.util.I18nManager;
import org.watchsend.util.ThemeUtils;
import org.watchsend.watch.WatchUiUtils;

import java.io.File;
import java.util.List;

/**
 * 已接收文件管理器（1.13.0）。
 *
 * 之前接收的文件只能在手表相册/文件应用里翻，按日期分目录之后更难找，
 * 这里把 DownloadShare 能列到的文件（含按日期子目录）统一列出：
 * 点一下打开，长按删除，底部一键清空。不引入第三方文件库，全部代码构建。
 */
public class ReceivedFilesActivity extends Activity {

    private static final int RC_DELETE = 6050;
    private static final int RC_CLEAR = 6051;

    /** 缩略图解码线程与缓存（1.14.0）：最多 2 线程、缓存 64 张，避免手表上滚动列表时反复解码大图。 */
    private static final java.util.concurrent.ExecutorService THUMBS =
            java.util.concurrent.Executors.newFixedThreadPool(2);
    private static final java.util.LinkedHashMap<String, Bitmap> CACHE =
            new java.util.LinkedHashMap<String, Bitmap>(64, 0.75f, true) {
                protected boolean removeEldestEntry(java.util.Map.Entry<String, Bitmap> eldest) {
                    return size() > 64;
                }
            };

    private LinearLayout container;
    private File pendingDelete;
    private boolean clearingAll;
    private TextView tvSummary;

    public static void show(Activity a) {
        a.startActivity(new Intent(a, ReceivedFilesActivity.class));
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
        List<File> files = DownloadShare.listFiles();
        long total = 0;
        for (File f : files) total += f.length();

        tvSummary = new TextView(this);
        tvSummary.setText(I18nManager.get("received_files") + " · " + files.size() + " · " + formatSize(total));
        tvSummary.setTextSize(13);
        tvSummary.setTextColor(isDark ? 0xFFAAAAAA : 0xFF666666);
        tvSummary.setGravity(org.watchsend.uikit.RtlSupport.startGravity());
        tvSummary.setPadding(dp(12), dp(10), dp(12), dp(6));
        container.addView(tvSummary);

        if (files.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(I18nManager.get("received_empty"));
            empty.setTextSize(14);
            empty.setTextColor(isDark ? 0xFF888888 : 0xFF999999);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(16), dp(28), dp(16), dp(28));
            container.addView(empty);
            return;
        }

        for (final File f : files) {
            container.addView(buildRow(f, isDark));
        }

        // 清空全部：只在有文件时出现，避免空列表下多一个无效按钮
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
                WatchHardwareUtils.vibrate(ReceivedFilesActivity.this, WatchHardwareUtils.HAPTIC_LIGHT);
                clearingAll = true;
                org.watchsend.uikit.UikitFullConfirmActivity.show(ReceivedFilesActivity.this,
                        I18nManager.get("clear_all"),
                        I18nManager.get("clear_all_confirm"), RC_CLEAR);
            }
        });
        container.addView(clear);
    }

    private View buildRow(final File f, boolean isDark) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), dp(10), dp(14), dp(10));
        row.setBackground(WatchUiUtils.getPillBackground(this));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        row.setLayoutParams(lp);

        // 缩略图（1.14.0，开关 thumb_enable 默认开）：只有图片才占位，其他类型保持原来的两行布局
        if (isThumbEnabled() && isImage(f.getName())) {
            ImageView thumb = new ImageView(this);
            thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(dp(52), dp(52));
            tlp.rightMargin = dp(10);
            thumb.setLayoutParams(tlp);
            row.addView(thumb);
            bindThumb(thumb, f);
        }

        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);
        textCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        TextView name = new TextView(this);
        name.setText(f.getName());
        name.setTextSize(15);
        name.setTypeface(null, Typeface.BOLD);
        name.setTextColor(isDark ? 0xFFE0E0E0 : 0xFF1C1B1F);
        org.watchsend.uikit.TextFit.wrap(name, 2);
        name.setGravity(org.watchsend.uikit.RtlSupport.startGravity());
        textCol.addView(name);

        TextView meta = new TextView(this);
        meta.setText(formatSize(f.length()) + " · " + org.watchsend.util.DateFmt.shortDateTime(f.lastModified()));
        meta.setTextSize(12);
        meta.setTextColor(isDark ? 0xFFAAAAAA : 0xFF666666);
        meta.setPadding(0, dp(2), 0, 0);
        meta.setGravity(org.watchsend.uikit.RtlSupport.startGravity());
        textCol.addView(meta);

        row.addView(textCol);

        row.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { open(f); }
        });
        row.setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View v) {
                WatchHardwareUtils.vibrate(ReceivedFilesActivity.this, WatchHardwareUtils.HAPTIC_LIGHT);
                clearingAll = false;
                pendingDelete = f;
                org.watchsend.uikit.UikitFullConfirmActivity.show(ReceivedFilesActivity.this,
                        I18nManager.get("delete"),
                        f.getName() + "\n" + I18nManager.get("delete_confirm"), RC_DELETE);
                return true;
            }
        });
        return row;
    }

    private boolean isThumbEnabled() {
        return getSharedPreferences("oldsend", MODE_PRIVATE).getBoolean("thumb_enable", true);
    }

    private boolean isImage(String fileName) {
        String n = fileName.toLowerCase();
        return n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".png")
                || n.endsWith(".webp") || n.endsWith(".bmp") || n.endsWith(".gif");
    }

    /** 异步解码 + 内存缓存：目标 96px，原图多大都不会把堆撑爆。 */
    private void bindThumb(final ImageView iv, final File f) {
        final String key = f.getAbsolutePath() + ":" + f.lastModified();
        synchronized (CACHE) {
            Bitmap b = CACHE.get(key);
            if (b != null) { iv.setImageBitmap(b); return; }
        }
        THUMBS.execute(new Runnable() {
            public void run() {
                final Bitmap bmp = decodeThumb(f, 96);
                if (bmp == null) return;
                synchronized (CACHE) { CACHE.put(key, bmp); }
                runOnUiThread(new Runnable() {
                    public void run() { iv.setImageBitmap(bmp); }
                });
            }
        });
    }

    private Bitmap decodeThumb(File f, int target) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(f.getAbsolutePath(), bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;
            int sample = 1;
            while (Math.max(bounds.outWidth, bounds.outHeight) / sample > target * 2) sample *= 2;
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            return BitmapFactory.decodeFile(f.getAbsolutePath(), opts);
        } catch (Throwable t) {
            return null;
        }
    }

    /** 用系统查看器打开；没有能处理的应用时给一句人话，而不是静默失败。 */
    private void open(File f) {
        try {
            Uri uri = org.watchsend.util.FileProviderEx.uriFor(this, f);
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(uri, org.watchsend.transfer.Uploader.guessMime(f.getName()));
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(i);
        } catch (Throwable t) {
            Toast.makeText(this, I18nManager.get("open_file") + " ✕", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK) return;
        if (requestCode == RC_DELETE && pendingDelete != null) {
            if (!pendingDelete.delete()) {
                Toast.makeText(this, I18nManager.get("failed_prefix") + I18nManager.get("delete"),
                        Toast.LENGTH_SHORT).show();
            }
            pendingDelete = null;
            render();
        } else if (requestCode == RC_CLEAR && clearingAll) {
            int failed = 0;
            for (File f : DownloadShare.listFiles()) {
                if (!f.delete()) failed++;
            }
            clearingAll = false;
            if (failed > 0) Toast.makeText(this, I18nManager.get("failed_prefix") + failed, Toast.LENGTH_SHORT).show();
            render();
        }
    }

    private String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        if (bytes < 1024L * 1024 * 1024) return String.format("%.1f MB", bytes / (1024.0 * 1024));
        return String.format("%.1f GB", bytes / (1024.0 * 1024 * 1024));
    }

    private int dp(int val) { return (int) (val * getResources().getDisplayMetrics().density); }
}
