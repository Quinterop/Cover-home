package dev.coverhome;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Bitmap;
import android.graphics.RectF;
import android.os.BatteryManager;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;

class HomeView extends View implements NowPlaying.Listener, SharedPreferences.OnSharedPreferenceChangeListener {
    interface Host {
        /** Swiped away. */
        void dismiss();

        /** Something else was opened on the cover and must stay in front. */
        void close();
    }

    protected final Scene scene = new Scene();
    protected final Renderer renderer = new Renderer();
    private final Host host;
    private final NowPlaying now = NowPlaying.get();
    private final Calendar calendar = Calendar.getInstance();
    private final SimpleDateFormat date = new SimpleDateFormat("EEE d MMM", Locale.getDefault());
    private int wallpaperVersion = -1;
    private final BroadcastReceiver batteryReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            int level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int max = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            scene.battery = level < 0 || max <= 0 ? -1 : Math.round(level * 100f / max);
            scene.charging = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
            invalidate();
        }
    };
    private float downX, downY;
    private boolean seeking;
    private long seekTo;

    HomeView(Context c, Host host) {
        super(c);
        this.host = host;
        reload();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        now.listen(this);
        getContext().getApplicationContext().registerReceiver(batteryReceiver,
                new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        Settings.prefs(getContext()).registerOnSharedPreferenceChangeListener(this);
        if (getDisplay() != null) scene.cutouts = new ArrayList<>(Compat.cutouts(getDisplay()));
        reload();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        now.unlisten(this);
        getContext().getApplicationContext().unregisterReceiver(batteryReceiver);
        Settings.prefs(getContext()).unregisterOnSharedPreferenceChangeListener(this);
    }

    @Override
    protected void onWindowVisibilityChanged(int v) {
        super.onWindowVisibilityChanged(v);
        invalidate();
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences p, String key) {
        reload();
    }

    @Override
    public void onNowPlaying() {
        invalidate();
    }

    protected void reload() {
        SharedPreferences p = Settings.prefs(getContext());
        scene.clock = Settings.clock(getContext());
        int v = p.getInt(Settings.WALLPAPER_VERSION, 0);
        if (v != wallpaperVersion) {
            wallpaperVersion = v;
            Bitmap b = BitmapFactory.decodeFile(Settings.wallpaper(getContext()).getPath());
            scene.wallpaper = b;
        }
        invalidate();
    }

    protected void fill() {
        now.fill(scene);
        if (seeking) scene.position = seekTo;
    }

    @Override
    protected void onDraw(Canvas c) {
        calendar.setTimeInMillis(System.currentTimeMillis());
        scene.hour = calendar.get(Calendar.HOUR_OF_DAY);
        scene.minute = calendar.get(Calendar.MINUTE);
        scene.second = calendar.get(Calendar.SECOND);
        scene.date = date.format(calendar.getTime());
        fill();
        renderer.draw(c, getWidth(), getHeight(), scene);

        if (scene.music && (scene.playing || seeking)) postInvalidateDelayed(33);
        else if (now.ticking()) postInvalidateDelayed(500);
        else postInvalidateDelayed(60_050 - System.currentTimeMillis() % 60_000);
    }

    private float unit() {
        return Math.min(getWidth(), getHeight()) / 360f;
    }

    private void seekAt(float x) {
        RectF r = renderer.track;
        seekTo = (long) (scene.duration * Renderer.clamp((x - r.left) / (r.right - r.left), 0, 1));
        invalidate();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float x = e.getX(), y = e.getY();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = x;
                downY = y;
                scene.pressX = x;
                scene.pressY = y;
                invalidate();
                seeking = now.canSeek() && renderer.seek.contains(x, y);
                if (seeking) seekAt(x);
                break;
            case MotionEvent.ACTION_MOVE:
                if (seeking) seekAt(x);
                break;
            case MotionEvent.ACTION_CANCEL:
                seeking = false;
                release();
                break;
            case MotionEvent.ACTION_UP:
                release();
                if (seeking) {
                    now.seek(seekTo);
                    seeking = false;
                } else if (Math.hypot(x - downX, y - downY) > 48 * unit()) {
                    host.dismiss();
                } else {
                    tap(x, y);
                }
                break;
            default:
        }
        return true;
    }

    private void release() {
        scene.pressX = -1;
        scene.pressY = -1;
        invalidate();
    }

    private void tap(float x, float y) {
        for (RectF r : new RectF[]{renderer.prev, renderer.play, renderer.next, renderer.left, renderer.right,
                renderer.song, renderer.pill}) {
            if (r.contains(x, y)) performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        }
        if (renderer.prev.contains(x, y)) now.previous();
        else if (renderer.play.contains(x, y)) now.toggle();
        else if (renderer.next.contains(x, y)) now.next();
        else if (renderer.left.contains(x, y)) now.side(0);
        else if (renderer.right.contains(x, y)) now.side(1);
        else if (renderer.song.contains(x, y)) {
            if (now.openPlayer(getContext())) host.close();
        } else if (renderer.pill.contains(x, y)) {
            if (scene.pillPlay) now.toggle();
            else if (now.openPill(getContext())) host.close();
        }
    }
}
