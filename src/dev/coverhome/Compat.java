package dev.coverhome;

import android.app.ActivityOptions;
import android.graphics.Rect;
import android.os.Bundle;
import android.view.Display;
import android.view.WindowManager;

import java.util.ArrayList;
import java.util.List;

// Reflection only because the project compiles against the API 23 android.jar.
final class Compat {
    static final int TYPE_APPLICATION_OVERLAY = 2038;

    private Compat() {}

    static void fullscreen(WindowManager.LayoutParams p) {
        try {
            p.getClass().getField("layoutInDisplayCutoutMode").setInt(p, 3);
            p.getClass().getMethod("setFitInsetsTypes", int.class).invoke(p, 0);
        } catch (ReflectiveOperationException e) {
            EventLog.add("fullscreen: " + e);
        }
    }

    static Bundle launchOn(int display) {
        try {
            Object o = ActivityOptions.class.getMethod("makeBasic").invoke(null);
            ActivityOptions.class.getMethod("setLaunchDisplayId", int.class).invoke(o, display);
            try {
                ActivityOptions.class.getMethod("setPendingIntentBackgroundActivityStartMode", int.class)
                        .invoke(o, 1);
            } catch (NoSuchMethodException e) {
                // Added in Android 14; earlier versions do not need it.
            }
            return ((ActivityOptions) o).toBundle();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @SuppressWarnings("unchecked")
    static List<Rect> cutouts(Display d) {
        try {
            Object cut = Display.class.getMethod("getCutout").invoke(d);
            if (cut != null) return (List<Rect>) cut.getClass().getMethod("getBoundingRects").invoke(cut);
        } catch (ReflectiveOperationException e) {
            EventLog.add("cutout: " + e);
        }
        return new ArrayList<>();
    }
}
