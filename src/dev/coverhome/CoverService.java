package dev.coverhome;

import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.os.Handler;
import android.os.Looper;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.util.DisplayMetrics;
import android.view.Display;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;

import java.util.List;

/** Hosted as a notification listener, so the system keeps it running without a foreground notification. */
public class CoverService extends NotificationListenerService
        implements HomeView.Host, SharedPreferences.OnSharedPreferenceChangeListener {
    static final int COVER = 1;
    static final int HOME_DELAY_MS = 350;
    private static final String BUILTIN = "com.samsung.android.hardware.display.category.BUILTIN";

    private final Handler main = new Handler(Looper.getMainLooper());
    private MediaSessionManager sessions;
    private DisplayManager displays;
    private boolean connected;
    private View overlay;
    private WindowManager overlayManager;

    private final MediaSessionManager.OnActiveSessionsChangedListener sessionListener =
            new MediaSessionManager.OnActiveSessionsChangedListener() {
                @Override
                public void onActiveSessionsChanged(List<MediaController> list) {
                    NowPlaying.get().setControllers(CoverService.this, list);
                }
            };

    private final BroadcastReceiver screen = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            boolean off = Intent.ACTION_SCREEN_OFF.equals(i.getAction());
            EventLog.add(off ? "screen off" : "unlocked, home already open: "
                    + (overlay != null || CoverActivity.resumed));
            if (off || !useOverlay()) show();
        }
    };

    private final DisplayManager.DisplayListener displayListener = new DisplayManager.DisplayListener() {
        @Override
        public void onDisplayAdded(int id) {
            if (id != COVER) return;
            EventLog.add("cover added");
            if (useOverlay()) show();
        }

        @Override
        public void onDisplayRemoved(int id) {
            if (id != COVER) return;
            EventLog.add("cover removed");
            hideOverlay();
        }

        @Override
        public void onDisplayChanged(int id) {}
    };

    static Display display(Context c, int id) {
        DisplayManager dm = (DisplayManager) c.getSystemService(DISPLAY_SERVICE);
        for (Display d : dm.getDisplays()) if (d.getDisplayId() == id) return d;
        for (Display d : dm.getDisplays(BUILTIN)) if (d.getDisplayId() == id) return d;
        return null;
    }

    @Override
    public void onListenerConnected() {
        if (connected) return;
        connected = true;
        EventLog.add("service connected");
        sessions = (MediaSessionManager) getSystemService(MEDIA_SESSION_SERVICE);
        displays = (DisplayManager) getSystemService(DISPLAY_SERVICE);
        ComponentName me = new ComponentName(this, CoverService.class);
        sessions.addOnActiveSessionsChangedListener(sessionListener, me, main);
        NowPlaying.get().setControllers(this, sessions.getActiveSessions(me));
        refreshNotifications();
        IntentFilter f = new IntentFilter(Intent.ACTION_SCREEN_OFF);
        f.addAction(Intent.ACTION_USER_PRESENT);
        registerReceiver(screen, f);
        displays.registerDisplayListener(displayListener, main);
        Settings.prefs(this).registerOnSharedPreferenceChangeListener(this);
        if (useOverlay()) show();
    }

    @Override
    public void onDestroy() {
        if (connected) {
            sessions.removeOnActiveSessionsChangedListener(sessionListener);
            unregisterReceiver(screen);
            displays.unregisterDisplayListener(displayListener);
            Settings.prefs(this).unregisterOnSharedPreferenceChangeListener(this);
        }
        connected = false;
        hideOverlay();
        super.onDestroy();
    }

    @Override
    public void onNotificationPosted(StatusBarNotification n) {
        refreshNotifications();
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification n) {
        refreshNotifications();
    }

    private void refreshNotifications() {
        try {
            NowPlaying.get().setNotifications(this, getActiveNotifications());
        } catch (RuntimeException e) {
            EventLog.add("notifications: " + e);
        }
    }

    private boolean enabled() {
        return Settings.prefs(this).getBoolean(Settings.ENABLED, false);
    }

    private boolean useOverlay() {
        return Settings.prefs(this).getBoolean(Settings.OVERLAY, false);
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences p, String key) {
        if (!Settings.ENABLED.equals(key) && !Settings.OVERLAY.equals(key)) return;
        hideOverlay();
        if (CoverActivity.instance != null) CoverActivity.instance.finish();
        if (useOverlay()) show();
    }

    private void show() {
        if (!enabled() || !android.provider.Settings.canDrawOverlays(this)) return;
        Display cover = display(this, COVER), inner = display(this, Display.DEFAULT_DISPLAY);
        if (cover == null) return;
        DisplayMetrics m = new DisplayMetrics();
        cover.getRealMetrics(m);
        SharedPreferences p = Settings.prefs(this);
        if (p.getInt(Settings.COVER_W, 0) != m.widthPixels || p.getInt(Settings.COVER_H, 0) != m.heightPixels) {
            p.edit().putInt(Settings.COVER_W, m.widthPixels).putInt(Settings.COVER_H, m.heightPixels).apply();
        }
        if (useOverlay()) {
            showOverlay(cover, m);
            return;
        }
        if (CoverActivity.resumed || inner != null && inner.getState() == Display.STATE_ON) return;
        try {
            startActivity(new Intent(this, CoverActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_NO_ANIMATION), Compat.launchOn(COVER));
            EventLog.add("screen requested");
        } catch (RuntimeException e) {
            EventLog.add("screen refused: " + e);
        }
    }

    private void showOverlay(Display cover, DisplayMetrics m) {
        if (overlay != null) return;
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(m.widthPixels, m.heightPixels,
                Compat.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                        | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                PixelFormat.OPAQUE);
        p.gravity = Gravity.TOP | Gravity.LEFT;
        Compat.fullscreen(p);
        Context c = createDisplayContext(cover);
        View v = new HomeView(c, this);
        try {
            overlayManager = (WindowManager) c.getSystemService(WINDOW_SERVICE);
            overlayManager.addView(v, p);
            overlay = v;
            EventLog.add("overlay attached");
        } catch (RuntimeException e) {
            EventLog.add("overlay refused: " + e);
        }
    }

    private void hideOverlay() {
        if (overlay == null) return;
        try {
            overlayManager.removeViewImmediate(overlay);
        } catch (RuntimeException e) {
            EventLog.add("overlay removal: " + e);
        }
        overlay = null;
    }

    @Override
    public void dismiss() {
        if (!Settings.prefs(this).getBoolean(Settings.SWIPE_HOME, true)) {
            hideOverlay();
            return;
        }
        HomeButton.goHome(this);
        final View swiped = overlay;
        main.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (overlay == swiped) hideOverlay();
            }
        }, HOME_DELAY_MS);
    }

    @Override
    public void close() {
        hideOverlay();
    }
}
