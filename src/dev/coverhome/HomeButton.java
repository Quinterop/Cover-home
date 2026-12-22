package dev.coverhome;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.content.Intent;
import android.view.accessibility.AccessibilityEvent;

/** Optional: presses Home for the user. It receives no events and cannot read the screen. */
public class HomeButton extends AccessibilityService {
    private static HomeButton instance;

    static boolean available() {
        return instance != null;
    }

    static void goHome(Context c) {
        if (instance != null) {
            EventLog.add("home button: " + instance.performGlobalAction(GLOBAL_ACTION_HOME));
            return;
        }
        try {
            c.startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), Compat.launchOn(CoverService.COVER));
            EventLog.add("home requested");
        } catch (RuntimeException e) {
            EventLog.add("home refused: " + e);
        }
    }

    @Override
    protected void onServiceConnected() {
        instance = this;
    }

    @Override
    public boolean onUnbind(Intent i) {
        instance = null;
        return super.onUnbind(i);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {}

    @Override
    public void onInterrupt() {}
}
