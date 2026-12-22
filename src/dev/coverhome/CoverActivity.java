package dev.coverhome;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;

public class CoverActivity extends Activity implements HomeView.Host {
    static CoverActivity instance;
    static boolean resumed;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        instance = this;
        if (leftCover()) return;
        Compat.fullscreen(getWindow().getAttributes());
        View v = new HomeView(this, this);
        v.setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        setContentView(v);
    }

    // Unfolding can move this screen to the main display, where it has no business.
    private boolean leftCover() {
        int id = getWindowManager().getDefaultDisplay().getDisplayId();
        if (id == CoverService.COVER) return false;
        EventLog.add("screen on display " + id + ", closing");
        finish();
        return true;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (leftCover()) return;
        resumed = true;
        EventLog.add("screen resumed");
    }

    @Override
    protected void onPause() {
        super.onPause();
        resumed = false;
        EventLog.add("screen paused");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (instance == this) instance = null;
    }

    @Override
    public void onConfigurationChanged(android.content.res.Configuration c) {
        super.onConfigurationChanged(c);
        leftCover();
    }

    @Override
    public void dismiss() {
        if (!Settings.prefs(this).getBoolean(Settings.SWIPE_HOME, true)) {
            close();
            return;
        }
        HomeButton.goHome(this);
        // Finishing straight away would uncover the last app before Home arrives.
        getWindow().getDecorView().postDelayed(new Runnable() {
            @Override
            public void run() {
                close();
            }
        }, CoverService.HOME_DELAY_MS);
    }

    @Override
    public void close() {
        finish();
        overridePendingTransition(0, 0);
    }
}
