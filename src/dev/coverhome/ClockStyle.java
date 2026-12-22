package dev.coverhome;

import android.graphics.Typeface;

final class ClockStyle {
    static final int ONE_LINE = 0, STACKED = 1, ANALOG = 2;
    static final String[] LAYOUTS = {"One line", "Stacked", "Analog"};
    static final String CUSTOM = "custom";
    static final String[] FONTS = {"sans-serif", "sans-serif-thin", "sans-serif-light", "sans-serif-medium",
            "sans-serif-black", "sans-serif-condensed", "serif", "monospace", "serif-monospace",
            "casual", "cursive", "sans-serif-smallcaps"};
    static final String[] FONT_NAMES = {"Regular", "Thin", "Light", "Medium", "Black", "Condensed", "Serif",
            "Mono", "Typewriter", "Casual", "Cursive", "Small caps"};

    static final class Place {
        float x, y, size;

        Place(float x, float y, float size) {
            this.x = x;
            this.y = y;
            this.size = size;
        }
    }

    final Place idle = new Place(0.5f, 0.38f, 96);
    final Place music = new Place(0.5f, 0.13f, 40);
    static final int AUTO = 0;
    final Place batteryIdle = new Place(0.5f, 0.07f, 24);
    final Place batteryMusic = new Place(0.9f, 0.07f, 20);
    int batteryColor = AUTO;
    boolean battery = true, batteryInMusic, batteryPill = true;
    int layout = ONE_LINE;
    int color = 0xFFFFFFFF;
    String font = FONTS[0];
    boolean date = true, outline, shadow = true, h24 = true, inMusic = true;
    Typeface face = Typeface.DEFAULT;
}
