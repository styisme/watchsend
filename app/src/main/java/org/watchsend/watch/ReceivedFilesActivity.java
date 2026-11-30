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
    // 1.15.0：筛选 / 排序 / 按名查找
    private static final int RC_FILTER = 6092;
    private static final int RC_SORT = 6093;
    private static final int RC_SEARCH = 6094;
    private static final String[] FILTER_KEYS = {"all", "image", "doc", "apk", "zip", "other"};
    private static final String[] SORT_KEYS = {"time", "size", "name"};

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
    /** 当前筛选/排序（存在偏好里，下次进来还是这套，不用每次重选）。 */
    private String filter = "all";
    private String sort = "time";
    private String query = "";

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
        // 1.15.0：筛选/排序从偏好恢复
        android.content.SharedPreferences sp = getSharedPreferences("oldsend", MODE_PRIVATE);
        filter = sp.getString("recv_filter", "all");
        sort = sp.getString("recv_sort", "time");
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
        List<File> all = DownloadShare.listFiles();
        List<File> files = applyFilterAndSort(all);
        long total = 0;
        for (File f : files) total += f.length();

        // 1.15.0：汇总行左边是数量/占用，右边一个查找入口（圆屏上按钮不能太多）
        LinearLayout summaryRow = new LinearLayout(this);
        summaryRow.setOrientation(LinearLayout.HORIZONTAL);
        summaryRow.setGravity(Gravity.CENTER_VERTICAL);
        summaryRow.setPadding(dp(12), dp(8), dp(8), dp(2));

        tvSummary = new TextView(this);
        String summary = I18nManager.get("received_files") + " · " + files.size() + " · " + formatSize(total);
        if (query != null && query.length() > 0) summary = "🔍 " + query + " · " + files.size();
        tvSummary.setText(summary);
        tvSummary.setTextSize(13);
        tvSummary.setTextColor(isDark ? 0xFFAAAAAA : 0xFF666666);
        tvSummary.setGravity(org.watchsend.uikit.RtlSupport.startGravity());
        tvSummary.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        summaryRow.addView(tvSummary);

        TextView btnSearch = new TextView(this);
        btnSearch.setText(query != null && query.length() > 0 ? "✕" : "⌕");
        btnSearch.setTextSize(18);
        btnSearch.setPadding(dp(10), 0, dp(10), 0);
        btnSearch.setTextColor(isDark ? 0xFFCCCCCC : 0xFF444444);
        btnSearch.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                // 已有搜索词时点这个是"清除"；否则打开输入框
                if (query != null && query.length() > 0) {
                    query = "";
                    render();
                    return;
                }
                org.watchsend.uikit.UikitFullInputActivity.show(ReceivedFilesActivity.this,
                        I18nManager.get("search"), "", I18nManager.get("search_hint"), RC_SEARCH);
            }
        });
        summaryRow.addView(btnSearch);
        container.addView(summaryRow);

        // 筛选 + 排序两个半宽 pill，一行放得下（320px 圆屏上各约 140px）
        LinearLayout tools = new LinearLayout(this);
        tools.setOrientation(LinearLayout.HORIZONTAL);
        tools.setPadding(dp(6), dp(2), dp(6), dp(6));

        TextView btnFilter = toolButton(filterLabel(), isDark);
        btnFilter.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String[] labels = new String[FILTER_KEYS.length];
                for (int i = 0; i < FILTER_KEYS.length; i++) labels[i] = filterLabelOf(FILTER_KEYS[i]);
                org.watchsend.uikit.UikitFullListActivity.show(ReceivedFilesActivity.this,
                        I18nManager.get("filter"), labels, RC_FILTER);
            }
        });
        tools.addView(btnFilter, toolParams(4));

        TextView btnSort = toolButton(sortLabel(), isDark);
        btnSort.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String[] labels = new String[SORT_KEYS.length];
                for (int i = 0; i < SORT_KEYS.length; i++) labels[i] = sortLabelOf(SORT_KEYS[i]);
                org.watchsend.uikit.UikitFullListActivity.show(ReceivedFilesActivity.this,
                        I18nManager.get("sort"), labels, RC_SORT);
            }
        });
        tools.addView(btnSort, toolParams(4));
        container.addView(tools);

        if (files.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(files.size() == 0 && (all.size() > 0)
                    ? I18nManager.get("received_empty_filtered")
                    : I18nManager.get("received_empty"));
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
        // 1.15.0：图片走内置全屏预览（开关 img_preview 默认开）。
        // 定制 ROM 上常常没有能看图的 Activity，交出去就是一句"打开失败"
        if (isImage(f.getName())
                && getSharedPreferences("oldsend", MODE_PRIVATE).getBoolean("img_preview", true)) {
            ImagePreviewActivity.show(this, f);
            return;
        }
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
        // 1.15.0 筛选/排序/查找：只是过滤视图，不动文件
        if (requestCode == RC_FILTER) {
            int pos = data.getIntExtra(org.watchsend.uikit.UikitFullListActivity.EXTRA_RESULT_INDEX, -1);
            if (pos >= 0 && pos < FILTER_KEYS.length) {
                filter = FILTER_KEYS[pos];
                getSharedPreferences("oldsend", MODE_PRIVATE).edit().putString("recv_filter", filter).commit();
            }
            render();
            return;
        }
        if (requestCode == RC_SORT) {
            int pos = data.getIntExtra(org.watchsend.uikit.UikitFullListActivity.EXTRA_RESULT_INDEX, -1);
            if (pos >= 0 && pos < SORT_KEYS.length) {
                sort = SORT_KEYS[pos];
                getSharedPreferences("oldsend", MODE_PRIVATE).edit().putString("recv_sort", sort).commit();
            }
            render();
            return;
        }
        if (requestCode == RC_SEARCH) {
            query = data.getStringExtra(org.watchsend.uikit.UikitFullInputActivity.EXTRA_RESULT_TEXT);
            if (query == null) query = "";
            render();
            return;
        }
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

    /** 过滤 + 排序：先按类型和关键词筛，再按选择的维度排。 */
    private List<File> applyFilterAndSort(List<File> in) {
        List<File> out = new java.util.ArrayList<File>();
        for (File f : in) {
            if (!matchFilter(f)) continue;
            if (query != null && query.length() > 0
                    && !f.getName().toLowerCase().contains(query.toLowerCase())) continue;
            out.add(f);
        }
        final String sortKey = sort;
        java.util.Collections.sort(out, new java.util.Comparator<File>() {
            public int compare(File a, File b) {
                if ("size".equals(sortKey)) {
                    long d = b.length() - a.length();
                    return d > 0 ? 1 : (d < 0 ? -1 : 0);
                }
                if ("name".equals(sortKey)) {
                    return a.getName().compareToIgnoreCase(b.getName());
                }
                long d = b.lastModified() - a.lastModified();
                return d > 0 ? 1 : (d < 0 ? -1 : 0);
            }
        });
        return out;
    }

    private boolean matchFilter(File f) {
        String n = f.getName().toLowerCase();
        if ("image".equals(filter)) return isImage(n);
        if ("doc".equals(filter)) {
            return n.endsWith(".txt") || n.endsWith(".md") || n.endsWith(".pdf")
                    || n.endsWith(".doc") || n.endsWith(".docx") || n.endsWith(".xls")
                    || n.endsWith(".xlsx") || n.endsWith(".ppt") || n.endsWith(".pptx")
                    || n.endsWith(".csv") || n.endsWith(".epub") || n.endsWith(".json")
                    || n.endsWith(".xml");
        }
        if ("apk".equals(filter)) {
            return n.endsWith(".apk") || n.endsWith(".apks") || n.endsWith(".xapk");
        }
        if ("zip".equals(filter)) {
            return n.endsWith(".zip") || n.endsWith(".rar") || n.endsWith(".7z")
                    || n.endsWith(".tar") || n.endsWith(".gz") || n.endsWith(".zst");
        }
        if ("other".equals(filter)) {
            return !isImage(n) && !n.endsWith(".apk") && !n.endsWith(".apks") && !n.endsWith(".xapk")
                    && !n.endsWith(".zip") && !n.endsWith(".rar") && !n.endsWith(".7z")
                    && !n.endsWith(".tar") && !n.endsWith(".gz") && !n.endsWith(".zst")
                    && !n.endsWith(".txt") && !n.endsWith(".md") && !n.endsWith(".pdf")
                    && !n.endsWith(".doc") && !n.endsWith(".docx") && !n.endsWith(".xls")
                    && !n.endsWith(".xlsx") && !n.endsWith(".ppt") && !n.endsWith(".pptx")
                    && !n.endsWith(".csv") && !n.endsWith(".epub") && !n.endsWith(".json")
                    && !n.endsWith(".xml");
        }
        return true;
    }

    private String filterLabel() { return filterLabelOf(filter); }

    private String filterLabelOf(String key) {
        if ("image".equals(key)) return I18nManager.get("filter_image");
        if ("doc".equals(key)) return I18nManager.get("filter_doc");
        if ("apk".equals(key)) return I18nManager.get("filter_apk");
        if ("zip".equals(key)) return I18nManager.get("filter_zip");
        if ("other".equals(key)) return I18nManager.get("filter_other");
        return I18nManager.get("filter_all");
    }

    private String sortLabel() { return sortLabelOf(sort); }

    private String sortLabelOf(String key) {
        if ("size".equals(key)) return I18nManager.get("sort_size");
        if ("name".equals(key)) return I18nManager.get("sort_name");
        return I18nManager.get("sort_time");
    }

    private TextView toolButton(String text, boolean isDark) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(12);
        tv.setSingleLine(true);
        tv.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(8), dp(7), dp(8), dp(7));
        tv.setTextColor(isDark ? 0xFFDDDDDD : 0xFF333333);
        tv.setBackground(WatchUiUtils.getPillBackground(this));
        return tv;
    }

    private LinearLayout.LayoutParams toolParams(int margin) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        lp.leftMargin = dp(margin);
        lp.rightMargin = dp(margin);
        return lp;
    }

    private String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        if (bytes < 1024L * 1024 * 1024) return String.format("%.1f MB", bytes / (1024.0 * 1024));
        return String.format("%.1f GB", bytes / (1024.0 * 1024 * 1024));
    }

    private int dp(int val) { return (int) (val * getResources().getDisplayMetrics().density); }
}
