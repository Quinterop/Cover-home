package dev.coverhome;

import android.graphics.Bitmap;
import android.graphics.Rect;

import java.util.ArrayList;
import java.util.List;

final class Scene {
    ClockStyle clock = new ClockStyle();
    List<Rect> cutouts = new ArrayList<>();
    Bitmap wallpaper, art, pillIcon;
    boolean music, playing, pillPlay, charging;
    String title = "", artist = "", pillTitle, pillText = "", date = "";
    float pillProgress = -1;
    long position, duration;
    int hour, minute, second, battery = -1;
}
