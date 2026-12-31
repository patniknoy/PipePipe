package org.schabi.newpipe.player;

import android.app.Instrumentation;
import android.app.UiAutomation;
import android.content.Context;
import android.graphics.Bitmap;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.view.accessibility.AccessibilityNodeInfo;

import androidx.preference.PreferenceManager;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.schabi.newpipe.R;
import org.schabi.newpipe.extractor.InfoItem;
import org.schabi.newpipe.extractor.MediaFormat;
import org.schabi.newpipe.extractor.stream.Description;
import org.schabi.newpipe.extractor.stream.StreamInfo;
import org.schabi.newpipe.extractor.stream.StreamType;
import org.schabi.newpipe.extractor.stream.VideoStream;
import org.schabi.newpipe.player.helper.PlayerHolder;
import org.schabi.newpipe.util.InfoCache;
import org.schabi.newpipe.util.NavigationHelper;

import java.io.File;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicReference;

/** Opens a video in the normal portrait view and pinches it like a person would. */
@RunWith(AndroidJUnit4.class)
public final class PinchPortraitTest {
    private static final String URL = "https://www.nicovideo.jp/watch/sm9";
    private final Instrumentation inst = InstrumentationRegistry.getInstrumentation();
    private final UiAutomation ui = inst.getUiAutomation();
    private final Context ctx = inst.getTargetContext().getApplicationContext();
    private final File out = ctx.getExternalFilesDir(null);
    private int shots;
    private int left;
    private int top;
    private int width;
    private int height;
    private float mm;

    private void log(final String format, final Object... args) throws Exception {
        final String line = String.format(Locale.US, format, args);
        android.util.Log.i("PINCHTEST", line);
        try (FileWriter w = new FileWriter(new File(out, "results.txt"), true)) {
            w.write(line + "\n");
        }
    }

    private void shot(final String name) throws Exception {
        final Bitmap b = ui.takeScreenshot();
        if (b == null) {
            return;
        }
        final Bitmap s = Bitmap.createScaledBitmap(b, b.getWidth() / 3, b.getHeight() / 3, true);
        try (FileOutputStream o = new FileOutputStream(
                new File(out, String.format(Locale.US, "%02d-%s.png", ++shots, name)))) {
            s.compress(Bitmap.CompressFormat.PNG, 90, o);
        }
    }

    private void dismissDialogs() {
        for (int i = 0; i < 10; i++) {
            final AccessibilityNodeInfo root = ui.getRootInActiveWindow();
            if (root == null) {
                return;
            }
            boolean clicked = false;
            for (final String id : new String[]{"android:id/aerr_wait", "android:id/button1"}) {
                for (final AccessibilityNodeInfo n
                        : root.findAccessibilityNodeInfosByViewId(id)) {
                    clicked |= n.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                }
            }
            if (!clicked) {
                return;
            }
            SystemClock.sleep(800);
        }
    }

    /** Fails instead of measuring nonsense when a popup covers the app. */
    private void requireClear() throws Exception {
        for (int i = 0; i < 20; i++) {
            dismissDialogs();
            final Player p = player();
            final boolean[] focused = new boolean[1];
            inst.runOnMainSync(() -> focused[0] = p.getBinding().getRoot().hasWindowFocus());
            if (focused[0]) {
                return;
            }
            SystemClock.sleep(1500);
        }
        shot("covered");
        throw new IllegalStateException("The app is covered by another window");
    }

    private Player player() {
        final AtomicReference<Player> p = new AtomicReference<>();
        inst.runOnMainSync(() -> p.set(PlayerHolder.getInstance().getPlayer()));
        return p.get();
    }

    private float[] state() {
        final float[] r = new float[4];
        final Player p = player();
        inst.runOnMainSync(() -> {
            r[0] = p.getBinding().surfaceView.getPinchScale();
            r[1] = p.getBinding().surfaceView.getTranslationX();
            r[2] = p.getBinding().surfaceView.getTranslationY();
            r[3] = p.isFullscreen() ? 1 : 0;
        });
        return r;
    }

    private void measure() {
        final Player p = player();
        final int[] xy = new int[2];
        inst.runOnMainSync(() -> {
            p.getBinding().getRoot().getLocationOnScreen(xy);
            width = p.getBinding().getRoot().getWidth();
            height = p.getBinding().getRoot().getHeight();
        });
        left = xy[0];
        top = xy[1];
    }

    private void send(final long down, final int action, final float[][] pts) {
        final int n = pts.length;
        final MotionEvent.PointerProperties[] pp = new MotionEvent.PointerProperties[n];
        final MotionEvent.PointerCoords[] pc = new MotionEvent.PointerCoords[n];
        for (int i = 0; i < n; i++) {
            pp[i] = new MotionEvent.PointerProperties();
            pp[i].id = i;
            pp[i].toolType = MotionEvent.TOOL_TYPE_FINGER;
            pc[i] = new MotionEvent.PointerCoords();
            pc[i].x = pts[i][0];
            pc[i].y = pts[i][1];
            pc[i].pressure = 1;
            pc[i].size = 1;
        }
        final MotionEvent e = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, n, pp,
                pc, 0, 0, 1, 1, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0);
        ui.injectInputEvent(e, true);
        e.recycle();
    }

    /** Points are fractions of the video box: x0,y0,x1,y1 at the start and at the end. */
    private float top() {
        measure();
        return top / mm;
    }

    private void pinch(final String name, final double[] a, final double[] b) throws Exception {
        requireClear();
        final long down = SystemClock.uptimeMillis();
        final int steps = 30;
        final int second = 1 << MotionEvent.ACTION_POINTER_INDEX_SHIFT;
        final float[][] p = new float[2][2];
        float peak = 0;
        for (int s = 0; s <= steps; s++) {
            final double t = (double) s / steps;
            for (int i = 0; i < 4; i++) {
                final double v = a[i] + (b[i] - a[i]) * t;
                p[i / 2][i % 2] = (float) (i % 2 == 0 ? left + v * width : top + v * height);
            }
            if (s == 0) {
                send(down, MotionEvent.ACTION_DOWN, new float[][]{p[0]});
                SystemClock.sleep(30);
                send(down, MotionEvent.ACTION_POINTER_DOWN | second, p);
            } else {
                send(down, MotionEvent.ACTION_MOVE, p);
            }
            SystemClock.sleep(16);
        }
        peak = state()[0];
        send(down, MotionEvent.ACTION_POINTER_UP | second, p);
        send(down, MotionEvent.ACTION_UP, new float[][]{p[0]});
        SystemClock.sleep(500);
        final float[] r = state();
        final double d0 = Math.hypot((a[2] - a[0]) * width, (a[3] - a[1]) * height) / mm;
        final double d1 = Math.hypot((b[2] - b[0]) * width, (b[3] - b[1]) * height) / mm;
        log("%-34s fingers %4.1f -> %4.1f mm (x%.1f)  zoom=%.2f  fullscreen=%s  %s", name, d0, d1, d1 / d0, r[0], r[3] == 1,
                r[0] > 1.05 ? "WORKS" : "NO ZOOM");
        shot(name);
    }

    private void drag(final double x0, final double y0, final double x1, final double y1) {
        final long down = SystemClock.uptimeMillis();
        for (int s = 0; s <= 20; s++) {
            final double t = s / 20.0;
            send(down, s == 0 ? MotionEvent.ACTION_DOWN : MotionEvent.ACTION_MOVE,
                    new float[][]{{(float) (left + (x0 + (x1 - x0) * t) * width),
                            (float) (top + (y0 + (y1 - y0) * t) * height)}});
            SystemClock.sleep(16);
        }
        send(down, MotionEvent.ACTION_UP, new float[][]{{(float) (left + x1 * width),
                (float) (top + y1 * height)}});
        SystemClock.sleep(600);
    }

    private void tap(final double x, final double y) {
        final long down = SystemClock.uptimeMillis();
        final float[][] p = {{(float) (left + x * width), (float) (top + y * height)}};
        send(down, MotionEvent.ACTION_DOWN, p);
        SystemClock.sleep(40);
        send(down, MotionEvent.ACTION_UP, p);
    }

    private void reset() {
        inst.runOnMainSync(() -> PlayerHolder.getInstance().getPlayer()
                .getGestureController().resetPinchZoom());
        SystemClock.sleep(300);
    }

    @Test
    public void pinchInPortrait() throws Exception {
        final DisplayMetrics dm = ctx.getResources().getDisplayMetrics();
        mm = dm.xdpi / 25.4f;
        PreferenceManager.getDefaultSharedPreferences(ctx).edit()
                .putInt("version_code", 999999999).putInt("isFirstRun", 1)
                .putLong("last_show_donation_time", System.currentTimeMillis())
                .putString(ctx.getString(R.string.autoplay_key),
                        ctx.getString(R.string.autoplay_always_key)).commit();

        final StreamInfo info = new StreamInfo(6, URL, URL, StreamType.VIDEO_STREAM, "sm9",
                "Pinch test video", 0);
        final VideoStream video = new VideoStream.Builder().setId("test")
                .setContent(InstrumentationRegistry.getArguments().getString("clip"), true)
                .setMediaFormat(MediaFormat.MPEG_4).setIsVideoOnly(false).setResolution("720p")
                .setCodec("avc1").build();
        info.setVideoStreams(new ArrayList<>(Collections.singletonList(video)));
        info.setVideoOnlyStreams(new ArrayList<>());
        info.setAudioStreams(new ArrayList<>());
        info.setSubtitles(new ArrayList<>());
        info.setRelatedItems(new ArrayList<>());
        info.setDuration(300);
        info.setUploaderName("Tester");
        info.setDescription(new Description("Test", Description.PLAIN_TEXT));
        info.setSupportBulletComments(false);
        InfoCache.getInstance().putInfo(6, URL, info, InfoItem.InfoType.STREAM);
        NavigationHelper.openVideoDetail(ctx, 6, URL, "Pinch test video", null, false);

        final long end = SystemClock.uptimeMillis() + 120_000;
        boolean playing = false;
        while (!playing && SystemClock.uptimeMillis() < end) {
            SystemClock.sleep(1500);
            dismissDialogs();
            final boolean[] now = new boolean[1];
            inst.runOnMainSync(() -> {
                final Player p = PlayerHolder.getInstance().getPlayer();
                now[0] = p != null && p.isPlaying();
            });
            playing = now[0];
        }
        SystemClock.sleep(15000);
        requireClear();
        shot("opened");
        measure();
        log("Phone: %dx%d px, %d dpi. Video box %.0f x %.0f mm. Playing: %s, fullscreen: %s",
                dm.widthPixels, dm.heightPixels, dm.densityDpi, width / mm, height / mm, playing,
                state()[3] == 1);
        final ViewConfiguration vc = ViewConfiguration.get(ctx);
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            log("Android ignores pinches while fingers are closer than %.1f mm",
                    vc.getScaledMinimumScalingSpan() / mm);
        }

        final double x = 0.5;
        pinch("natural-diagonal", new double[]{.42, .65, .56, .35},
                new double[]{.3, .85, .66, .2});
        reset();
        pinch("wide-sideways", new double[]{.35, .5, .65, .5}, new double[]{.05, .5, .95, .5});
        reset();
        pinch("close-sideways", new double[]{.46, .5, .54, .5}, new double[]{.2, .5, .8, .5});
        reset();
        final double q = 5 * mm / width; // 10 mm apart, then 25 mm apart
        pinch("small-sideways", new double[]{x - q, .5, x + q, .5},
                new double[]{x - 2.5 * q, .5, x + 2.5 * q, .5});
        reset();
        pinch("up-down", new double[]{.5, .4, .5, .6}, new double[]{.5, .15, .5, .85});
        reset();
        pinch("diagonal", new double[]{.45, .6, .55, .4}, new double[]{.3, .85, .7, .15});
        reset();
        pinch("one-finger-below-video", new double[]{.5, .7, .55, 1.1},
                new double[]{.4, .2, .7, 1.6});
        reset();
        measure();
        tap(.5, .5);
        SystemClock.sleep(700);
        pinch("controls-showing", new double[]{.35, .4, .65, .4}, new double[]{.05, .4, .95, .4});

        final float[] before = state();
        drag(.5, .5, .75, .75);
        final float[] after = state();
        log("Drag while zoomed: moved %.0f, %.0f px, fullscreen %s", after[1] - before[1],
                after[2] - before[2], after[3] == 1);
        shot("dragged");
        tap(.5, .5);
        SystemClock.sleep(90);
        tap(.5, .5);
        SystemClock.sleep(900);
        log("Double tap: zoom=%.2f", state()[0]);
        shot("double-tapped");
        reset();
        measure();
        drag(.5, .8, .5, .2);
        SystemClock.sleep(2500);
        log("Swipe up (not zoomed): fullscreen=%s", state()[3] == 1);
        shot("swiped-up");
        measure();
        pinch("in-fullscreen", new double[]{.2, .5, .8, .5}, new double[]{.05, .5, .95, .5});
        reset();
        drag(.5, .4, .5, .6);
        SystemClock.sleep(2500);
        measure();
        log("Swipe down in fullscreen: fullscreen=%s", state()[3] == 1);
        final float t0 = top();
        shot("before-minimise");
        drag(.5, .3, .5, 4.2);
        SystemClock.sleep(2500);
        log("Swipe down (not zoomed): player moved from %.0f to %.0f mm", t0, top());
        shot("swiped-down");
    }
}
