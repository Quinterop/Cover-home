package dev.coverhome;

import android.app.Notification;
import android.app.PendingIntent;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.Icon;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.PlaybackState;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.service.notification.StatusBarNotification;

import java.util.ArrayList;
import java.util.List;

/** Main-thread holder of what the cover shows; fed by CoverService, read by HomeView. */
final class NowPlaying {
    interface Listener {
        void onNowPlaying();
    }

    private static final NowPlaying INSTANCE = new NowPlaying();
    private static final long PAUSE_GRACE_MS = 30_000;
    private static final int FLAG_PROMOTED_ONGOING = 0x00040000;

    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<Listener> listeners = new ArrayList<>();
    private final List<MediaController> controllers = new ArrayList<>();
    private StatusBarNotification[] notifications = {};
    private MediaController current;
    private Context context;
    private Bitmap art;
    private String artKey = "";
    private long pausedAt = -PAUSE_GRACE_MS;
    private boolean wasPlaying;

    private StatusBarNotification pill;
    private Bitmap pillIcon;
    private String pillIconKey = "";

    private final Runnable notifyAll = new Runnable() {
        @Override
        public void run() {
            for (Listener l : new ArrayList<>(listeners)) l.onNowPlaying();
        }
    };

    private final MediaController.Callback callback = new MediaController.Callback() {
        @Override
        public void onPlaybackStateChanged(PlaybackState s) {
            update();
        }

        @Override
        public void onMetadataChanged(MediaMetadata m) {
            update();
        }
    };

    static NowPlaying get() {
        return INSTANCE;
    }

    void listen(Listener l) {
        listeners.add(l);
    }

    void unlisten(Listener l) {
        listeners.remove(l);
    }

    void setControllers(Context c, List<MediaController> list) {
        context = c.getApplicationContext();
        for (MediaController old : controllers) old.unregisterCallback(callback);
        controllers.clear();
        if (list != null) controllers.addAll(list);
        for (MediaController m : controllers) m.registerCallback(callback, main);
        update();
    }

    void setNotifications(Context c, StatusBarNotification[] list) {
        context = c.getApplicationContext();
        notifications = list == null ? new StatusBarNotification[0] : list;
        pickPill();
        update();
    }

    private static boolean playing(MediaController m) {
        PlaybackState s = m == null ? null : m.getPlaybackState();
        return s != null && (s.getState() == PlaybackState.STATE_PLAYING
                || s.getState() == PlaybackState.STATE_BUFFERING);
    }

    private void update() {
        MediaController pick = null;
        for (MediaController m : controllers) {
            if (playing(m)) {
                pick = m;
                break;
            }
        }
        if (pick == null && current != null) {
            for (MediaController m : controllers) {
                if (m.getSessionToken().equals(current.getSessionToken())) pick = m;
            }
        }
        if (pick == null) {
            for (MediaController m : controllers) {
                if (m.getMetadata() != null) {
                    pick = m;
                    break;
                }
            }
        }
        current = pick;
        boolean on = playing(current);
        if (wasPlaying && !on) {
            pausedAt = SystemClock.elapsedRealtime();
            main.postDelayed(notifyAll, PAUSE_GRACE_MS + 100);
        }
        wasPlaying = on;
        loadArt();
        notifyAll.run();
    }

    private void loadArt() {
        MediaMetadata m = current == null ? null : current.getMetadata();
        if (m == null) {
            art = null;
            artKey = "";
            return;
        }
        Bitmap b = first(m, MediaMetadata.METADATA_KEY_ALBUM_ART, MediaMetadata.METADATA_KEY_ART,
                MediaMetadata.METADATA_KEY_DISPLAY_ICON);
        final String key = current.getPackageName() + m.getString(MediaMetadata.METADATA_KEY_TITLE)
                + m.getString(MediaMetadata.METADATA_KEY_ALBUM);
        if (b != null) {
            art = b;
            artKey = key;
            return;
        }
        Bitmap large = notificationArt(current.getPackageName());
        if (large != null) art = large;
        else if (!key.equals(artKey)) art = null;
        if (key.equals(artKey)) return;
        artKey = key;
        final String uri = uri(m);
        if (uri == null || !(uri.startsWith("content:") || uri.startsWith("file:"))) return;
        new Thread(new Runnable() {
            @Override
            public void run() {
                final Bitmap loaded = Images.load(context, Uri.parse(uri));
                main.post(new Runnable() {
                    @Override
                    public void run() {
                        if (loaded != null && key.equals(artKey)) {
                            art = loaded;
                            notifyAll.run();
                        }
                    }
                });
            }
        }).start();
    }

    private static Bitmap first(MediaMetadata m, String... keys) {
        for (String k : keys) {
            Bitmap b = m.getBitmap(k);
            if (b != null) return b;
        }
        return null;
    }

    private static String uri(MediaMetadata m) {
        for (String k : new String[]{MediaMetadata.METADATA_KEY_ALBUM_ART_URI, MediaMetadata.METADATA_KEY_ART_URI,
                MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI}) {
            if (m.getString(k) != null) return m.getString(k);
        }
        return null;
    }

    private Bitmap notificationArt(String pkg) {
        for (StatusBarNotification n : notifications) {
            if (!n.getPackageName().equals(pkg)
                    || !n.getNotification().extras.containsKey(Notification.EXTRA_MEDIA_SESSION)) continue;
            Icon i = n.getNotification().getLargeIcon();
            Drawable d = i == null ? null : i.loadDrawable(context);
            if (d instanceof android.graphics.drawable.BitmapDrawable) {
                return ((android.graphics.drawable.BitmapDrawable) d).getBitmap();
            }
        }
        return null;
    }

    private static int rank(StatusBarNotification s) {
        Notification n = s.getNotification();
        Bundle x = n.extras;
        if (!s.isOngoing() || x.containsKey(Notification.EXTRA_MEDIA_SESSION)
                || (n.flags & Notification.FLAG_GROUP_SUMMARY) != 0
                || x.getCharSequence(Notification.EXTRA_TITLE) == null) return 0;
        if (Notification.CATEGORY_CALL.equals(n.category)) return 5;
        if ("navigation".equals(n.category)) return 4;
        if (x.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER)) return 3;
        if ((n.flags & FLAG_PROMOTED_ONGOING) != 0) return 2;
        return x.getInt(Notification.EXTRA_PROGRESS_MAX) > 0 ? 1 : 0;
    }

    private void pickPill() {
        StatusBarNotification best = null;
        for (StatusBarNotification s : notifications) {
            if (rank(s) > (best == null ? 0 : rank(best))) best = s;
        }
        pill = best;
        String key = best == null ? "" : best.getKey();
        if (!key.equals(pillIconKey)) {
            pillIconKey = key;
            Icon i = best == null ? null : best.getNotification().getSmallIcon();
            pillIcon = i == null ? null : Images.icon(i.loadDrawable(context));
        }
    }

    boolean ticking() {
        return pill != null && pill.getNotification().extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER);
    }

    void fill(Scene s) {
        MediaMetadata m = current == null ? null : current.getMetadata();
        PlaybackState st = current == null ? null : current.getPlaybackState();
        s.playing = playing(current);
        s.music = m != null
                && (s.playing || SystemClock.elapsedRealtime() - pausedAt < PAUSE_GRACE_MS);
        s.art = art;
        s.title = m == null ? "" : text(m, MediaMetadata.METADATA_KEY_TITLE, MediaMetadata.METADATA_KEY_DISPLAY_TITLE);
        s.artist = m == null ? "" : text(m, MediaMetadata.METADATA_KEY_ARTIST,
                MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE);
        s.duration = m == null ? 0 : m.getLong(MediaMetadata.METADATA_KEY_DURATION);
        s.position = st == null ? 0 : st.getPosition();
        if (st != null && st.getState() == PlaybackState.STATE_PLAYING && st.getLastPositionUpdateTime() > 0) {
            s.position += (long) ((SystemClock.elapsedRealtime() - st.getLastPositionUpdateTime())
                    * st.getPlaybackSpeed());
        }

        s.pillPlay = false;
        s.pillTitle = null;
        s.pillText = "";
        s.pillIcon = null;
        s.pillProgress = -1;
        if (pill != null) fillPill(s);
        else if (!s.music && m != null && !s.title.isEmpty()) {
            s.pillPlay = true;
            s.pillTitle = s.title;
            s.pillText = s.artist;
        }
    }

    private void fillPill(Scene s) {
        Notification n = pill.getNotification();
        Bundle x = n.extras;
        s.pillTitle = String.valueOf(x.getCharSequence(Notification.EXTRA_TITLE));
        CharSequence body = x.getCharSequence(Notification.EXTRA_TEXT);
        s.pillText = body == null ? "" : body.toString();
        s.pillIcon = pillIcon;
        int max = x.getInt(Notification.EXTRA_PROGRESS_MAX);
        if (max > 0 && !x.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE)) {
            s.pillProgress = (float) x.getInt(Notification.EXTRA_PROGRESS) / max;
        }
        if (ticking()) {
            long d = System.currentTimeMillis() - n.when;
            String t = Renderer.time(x.getBoolean("android.chronometerCountDown") ? -d : d);
            s.pillText = s.pillText.isEmpty() ? t : t + "  " + s.pillText;
        }
    }

    private static String text(MediaMetadata m, String a, String b) {
        CharSequence s = m.getText(a) != null ? m.getText(a) : m.getText(b);
        return s == null ? "" : s.toString();
    }

    void toggle() {
        if (current == null) return;
        if (playing(current)) current.getTransportControls().pause();
        else current.getTransportControls().play();
    }

    void next() {
        if (current != null) current.getTransportControls().skipToNext();
    }

    void previous() {
        if (current != null) current.getTransportControls().skipToPrevious();
    }

    boolean canSeek() {
        PlaybackState s = current == null ? null : current.getPlaybackState();
        return s != null && (s.getActions() & PlaybackState.ACTION_SEEK_TO) != 0;
    }

    void seek(long ms) {
        if (current != null) current.getTransportControls().seekTo(ms);
    }

    boolean openPill(Context c) {
        PendingIntent i = pill == null ? null : pill.getNotification().contentIntent;
        if (i == null) return false;
        try {
            i.send(c, 0, null, null, null, null, Compat.launchOn(CoverService.COVER));
            return true;
        } catch (PendingIntent.CanceledException | RuntimeException e) {
            EventLog.add("pill: " + e);
            return false;
        }
    }
}
