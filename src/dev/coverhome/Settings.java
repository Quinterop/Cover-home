package dev.coverhome;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;

import java.io.File;

final class Settings {
    static final String ENABLED = "enabled", OVERLAY = "overlay", SWIPE_HOME = "swipeHome", SWAP_SIDES = "swapSides";
    static final String COVER_W = "coverW", COVER_H = "coverH", WALLPAPER_VERSION = "wallpaperVersion";

    private Settings() {}

    static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("settings", Context.MODE_PRIVATE);
    }

    static File wallpaper(Context c) {
        return new File(c.getFilesDir(), "wallpaper.jpg");
    }

    static File font(Context c) {
        return new File(c.getFilesDir(), "clockfont");
    }

    static Typeface face(Context c, String name) {
        if (!ClockStyle.CUSTOM.equals(name)) return Typeface.create(name, Typeface.NORMAL);
        try {
            return Typeface.createFromFile(font(c));
        } catch (RuntimeException e) {
            return Typeface.DEFAULT;
        }
    }

    static ClockStyle clock(Context c) {
        SharedPreferences p = prefs(c);
        ClockStyle k = new ClockStyle();
        read(p, "idle", k.idle);
        read(p, "music", k.music);
        read(p, "batteryIdle", k.batteryIdle);
        read(p, "batteryMusic", k.batteryMusic);
        k.batteryColor = p.getInt("batteryColor", k.batteryColor);
        k.battery = p.getBoolean("battery", k.battery);
        k.batteryInMusic = p.getBoolean("batteryInMusic", k.batteryInMusic);
        k.batteryPill = p.getBoolean("batteryPill", k.batteryPill);
        k.layout = p.getInt("layout", k.layout);
        k.color = p.getInt("color", k.color);
        k.font = p.getString("font", k.font);
        k.date = p.getBoolean("date", k.date);
        k.outline = p.getBoolean("outline", k.outline);
        k.shadow = p.getBoolean("shadow", k.shadow);
        k.h24 = p.getBoolean("h24", android.text.format.DateFormat.is24HourFormat(c));
        k.inMusic = p.getBoolean("inMusic", k.inMusic);
        k.face = face(c, k.font);
        return k;
    }

    static void save(Context c, ClockStyle k) {
        SharedPreferences.Editor e = prefs(c).edit();
        write(e, "idle", k.idle);
        write(e, "music", k.music);
        write(e, "batteryIdle", k.batteryIdle);
        write(e, "batteryMusic", k.batteryMusic);
        e.putInt("batteryColor", k.batteryColor).putBoolean("battery", k.battery)
                .putBoolean("batteryInMusic", k.batteryInMusic).putBoolean("batteryPill", k.batteryPill);
        e.putInt("layout", k.layout).putInt("color", k.color).putString("font", k.font)
                .putBoolean("date", k.date).putBoolean("outline", k.outline).putBoolean("shadow", k.shadow)
                .putBoolean("h24", k.h24).putBoolean("inMusic", k.inMusic).apply();
    }

    private static void read(SharedPreferences p, String n, ClockStyle.Place at) {
        at.x = p.getFloat(n + "X", at.x);
        at.y = p.getFloat(n + "Y", at.y);
        at.size = p.getFloat(n + "Size", at.size);
    }

    private static void write(SharedPreferences.Editor e, String n, ClockStyle.Place at) {
        e.putFloat(n + "X", at.x).putFloat(n + "Y", at.y).putFloat(n + "Size", at.size);
    }
}
