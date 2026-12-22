package dev.coverhome;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Bitmap;
import android.graphics.RectF;
import android.os.BatteryManager;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;

class HomeView extends View implements NowPlaying.Listener, SharedPreferences.OnSharedPreferenceChangeListener {
    interface Host {
        void close();
    }

    protected final Scene scene = new Scene();
    protected final Renderer renderer = new Renderer();
    private final Host host;
    private final NowPlaying now = NowPlaying.get();
    private final Calendar calendar = Calendar.getInstance();
    private final SimpleDateFormat date = new SimpleDateFormat("EEE d MMM", Locale.getDefault());
    private int wallpaperVersion = -1;
    private long batteryRead = -60_000;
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
        Settings.prefs(getContext()).registerOnSharedPreferenceChangeListener(this);
        if (getDisplay() != null) scene.cutouts = new ArrayList<>(Compat.cutouts(getDisplay()));
        reload();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        now.unlisten(this);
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
        long t = SystemClock.elapsedRealtime();
        if (t - batteryRead > 30_000) {
            batteryRead = t;
            scene.battery = ((BatteryManager) getContext().getSystemService(Context.BATTERY_SERVICE))
                    .getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
        }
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
                seeking = now.canSeek() && renderer.seek.contains(x, y);
                if (seeking) seekAt(x);
                break;
            case MotionEvent.ACTION_MOVE:
                if (seeking) seekAt(x);
                break;
            case MotionEvent.ACTION_CANCEL:
                seeking = false;
                invalidate();
                break;
            case MotionEvent.ACTION_UP:
                if (seeking) {
                    now.seek(seekTo);
                    seeking = false;
                } else if (Math.hypot(x - downX, y - downY) > 48 * unit()) {
                    host.close();
                } else {
                    tap(x, y);
                }
                break;
            default:
        }
        return true;
    }

    private void tap(float x, float y) {
        if (renderer.prev.contains(x, y)) now.previous();
        else if (renderer.play.contains(x, y)) now.toggle();
        else if (renderer.next.contains(x, y)) now.next();
        else if (renderer.pill.contains(x, y)) {
            if (scene.pillPlay) now.toggle();
            else if (now.openPill(getContext())) host.close();
        }
    }
}
