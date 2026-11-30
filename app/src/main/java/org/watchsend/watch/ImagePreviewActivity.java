package org.watchsend.watch;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import org.watchsend.util.I18nManager;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * 图片全屏预览（1.15.0，开关 img_preview 默认开）。
 *
 * 手表上收到图片后，点开是交给系统查看器 —— 多数定制 ROM 根本没装能看图的 Activity，
 * 或者是那种带一堆按钮、圆屏上被切掉一角的播放器。这里做一个只干一件事的查看器：
 * 黑底、单图、左右滑动或音量键翻页、点一下退出。
 *
 * 解码按屏幕尺寸算 inSampleSize，320px 的表上不会因为一张 4000px 的图 OOM。
 */
public class ImagePreviewActivity extends Activity {

    public static final String EXTRA_PATH = "img_path";

    private final List<File> images = new ArrayList<File>();
    private int index = 0;
    private ImageView imageView;
    /** 当前显示的位图：切图/退出时要手动 recycle，Activity 不管 Bitmap 的生命周期。 */
    private Bitmap current;
    private TextView tvTitle;
    private TextView tvFoot;
    private float downX, downY;
    private int slopPx;

    public static void show(Activity a, File f) {
        if (a == null || f == null) return;
        Intent i = new Intent(a, ImagePreviewActivity.class);
        i.putExtra(EXTRA_PATH, f.getAbsolutePath());
        a.startActivity(i);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setBackgroundDrawable(new ColorDrawable(Color.BLACK));
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        slopPx = dp(28);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);

        imageView = new ImageView(this);
        imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT);
        root.addView(imageView, ilp);

        tvTitle = new TextView(this);
        tvTitle.setTextSize(12);
        tvTitle.setTextColor(0xFFEEEEEE);
        tvTitle.setPadding(dp(8), dp(6), dp(8), 0);
        tvTitle.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        tlp.gravity = Gravity.TOP;
        root.addView(tvTitle, tlp);

        tvFoot = new TextView(this);
        tvFoot.setTextSize(11);
        tvFoot.setTextColor(0xFFAAAAAA);
        tvFoot.setPadding(dp(8), 0, dp(8), dp(6));
        tvFoot.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        flp.gravity = Gravity.BOTTOM;
        root.addView(tvFoot, flp);

        setContentView(root);

        // 点一下退出：手表上手指本来就容易误触，不做"单击切换缩放"那种需要记规则的事
        root.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        });

        collect(getIntent().getStringExtra(EXTRA_PATH));
        showCurrent();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // 退出时释放最后一张
        if (current != null && !current.isRecycled()) {
            imageView.setImageBitmap(null);
            current.recycle();
            current = null;
        }
    }

    private void collect(String path) {
        images.clear();
        if (path == null) return;
        File target = new File(path);
        File dir = target.getParentFile();
        if (dir != null && dir.isDirectory()) {
            File[] fs = dir.listFiles();
            if (fs != null) {
                for (File f : fs) {
                    if (f != null && f.isFile() && isImage(f.getName())) images.add(f);
                }
            }
        }
        if (images.isEmpty()) images.add(target);
        Collections.sort(images, new Comparator<File>() {
            public int compare(File a, File b) { return a.getName().compareToIgnoreCase(b.getName()); }
        });
        for (int i = 0; i < images.size(); i++) {
            if (images.get(i).getAbsolutePath().equals(path)) { index = i; break; }
        }
    }

    private void showCurrent() {
        if (images.isEmpty()) { finish(); return; }
        if (index < 0) index = 0;
        if (index >= images.size()) index = images.size() - 1;
        File f = images.get(index);
        Bitmap bmp = decode(f);
        // 换图前先放开旧图：320px 屏解一张通常 1~3MB，不回收的话连翻十几张就被系统杀掉
        Bitmap old = current;
        if (old != null && old != bmp && !old.isRecycled()) {
            imageView.setImageBitmap(null);
            old.recycle();
        }
        current = bmp;
        if (bmp != null) imageView.setImageBitmap(bmp);
        tvTitle.setText(f.getName());
        tvFoot.setText((index + 1) + " / " + images.size()
                + "  ·  " + formatSize(f.length()));
    }

    private Bitmap decode(File f) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(f.getAbsolutePath(), bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;
            int target = Math.max(getResources().getDisplayMetrics().widthPixels,
                    getResources().getDisplayMetrics().heightPixels);
            int sample = 1;
            while (Math.max(bounds.outWidth, bounds.outHeight) / sample > target) sample *= 2;
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            return BitmapFactory.decodeFile(f.getAbsolutePath(), opts);
        } catch (Throwable t) {
            return null;
        }
    }

    private void prev() {
        if (index <= 0) return;
        index--;
        showCurrent();
    }

    private void next() {
        if (index >= images.size() - 1) return;
        index++;
        showCurrent();
    }

    /** 音量键翻页：圆屏上滑动区域小，按键比手势稳。 */
    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) { prev(); return true; }
        if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) { next(); return true; }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_DOWN) {
            downX = e.getX();
            downY = e.getY();
        } else if (e.getAction() == MotionEvent.ACTION_UP) {
            float dx = e.getX() - downX;
            float dy = e.getY() - downY;
            // 只认水平方向且超过阈值的滑动，斜着划不动就不翻页
            if (Math.abs(dx) > slopPx && Math.abs(dx) > Math.abs(dy)) {
                if (dx < 0) next(); else prev();
                return true;
            }
        }
        return super.onTouchEvent(e);
    }

    private boolean isImage(String name) {
        String n = name.toLowerCase();
        return n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".png")
                || n.endsWith(".webp") || n.endsWith(".bmp") || n.endsWith(".gif");
    }

    private String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format(java.util.Locale.US, "%.1f KB", bytes / 1024.0f);
        return String.format(java.util.Locale.US, "%.1f MB", bytes / 1048576.0f);
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }
}
