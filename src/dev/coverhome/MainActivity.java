package dev.coverhome;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private static final int PICK_WALLPAPER = 1;
    private Button overlayAccess, notificationAccess, homeAccess;
    private TextView log;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        final SharedPreferences prefs = Settings.prefs(this);
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(pad, pad, pad, pad);

        overlayAccess = button(col, "", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName())));
            }
        });
        notificationAccess = button(col, "", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));
            }
        });
        button(col, "Choose wallpaper", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
                        .addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), PICK_WALLPAPER);
            }
        });
        button(col, "Edit clock and battery", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, ClockEditorActivity.class));
            }
        });

        Switch on = new Switch(this);
        on.setText("Show on the cover after unlocking");
        on.setPadding(0, pad, 0, pad / 2);
        bind(on, prefs, Settings.ENABLED, false);
        col.addView(on);
        CheckBox overlay = new CheckBox(this);
        overlay.setText("Use overlay method (try if the default flashes)");
        bind(overlay, prefs, Settings.OVERLAY, false);
        col.addView(overlay);
        CheckBox home = new CheckBox(this);
        home.setText("Swiping goes to the cover's home page, not the last app");
        bind(home, prefs, Settings.SWIPE_HOME, true);
        col.addView(home);
        CheckBox swap = new CheckBox(this);
        swap.setText("Swap the two outer player buttons");
        bind(swap, prefs, Settings.SWAP_SIDES, false);
        col.addView(swap);
        homeAccess = button(col, "", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS));
            }
        });

        button(col, "Copy log", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Cover Home", log.getText()));
            }
        });
        log = new TextView(this);
        log.setTextIsSelectable(true);
        log.setTextSize(12);
        col.addView(log);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(col);
        setContentView(scroll);
    }

    private Button button(LinearLayout col, String label, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setOnClickListener(l);
        col.addView(b);
        return b;
    }

    private static void bind(CompoundButton b, final SharedPreferences p, final String key,
            boolean fallback) {
        b.setChecked(p.getBoolean(key, fallback));
        b.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton v, boolean on) {
                p.edit().putBoolean(key, on).apply();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        boolean top = android.provider.Settings.canDrawOverlays(this);
        String listeners = android.provider.Settings.Secure.getString(getContentResolver(),
                "enabled_notification_listeners");
        boolean notes = listeners != null
                && listeners.contains(new ComponentName(this, CoverService.class).flattenToString());
        overlayAccess.setText(top ? "1. Appear on top: allowed" : "1. Allow Appear on top");
        notificationAccess.setText(notes ? "2. Notification access: allowed" : "2. Allow notification access");
        homeAccess.setText(HomeButton.available() ? "Home button helper: on"
                : "Home button helper (only if swiping doesn't go home)");
        log.setText(Build.MODEL + ", " + Build.DISPLAY + "\n" + EventLog.dump());
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        if (request != PICK_WALLPAPER || result != RESULT_OK || data == null) return;
        SharedPreferences p = Settings.prefs(this);
        if (Images.saveWallpaper(this, data.getData())) {
            p.edit().putInt(Settings.WALLPAPER_VERSION, p.getInt(Settings.WALLPAPER_VERSION, 0) + 1).apply();
            Toast.makeText(this, "Wallpaper saved", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Couldn't read that image", Toast.LENGTH_LONG).show();
        }
    }
}
