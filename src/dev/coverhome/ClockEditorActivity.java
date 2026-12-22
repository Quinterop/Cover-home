package dev.coverhome;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

public class ClockEditorActivity extends Activity {
    private static final int PICK_FONT = 1, MIN_SIZE = 24, MAX_SIZE = 220,
            MIN_BATTERY = 14, MAX_BATTERY = 80;
    private static final int[] COLORS = {0xFFFFFFFF, 0xFF000000, 0xFFFFD27A, 0xFFFF8A65, 0xFFFF6B8B,
            0xFFB39DFF, 0xFF7FB8FF, 0xFF7CE0C3, 0xFFB6E36B};

    private ClockStyle clock;
    private boolean music;
    private Preview preview;
    private SeekBar size, batterySize;
    private float d;

    private final class Preview extends HomeView {
        private float grabX, grabY;
        private boolean onBattery;

        Preview(Context c) {
            super(c, null);
        }

        @Override
        protected void reload() {
            super.reload();
            if (clock != null) scene.clock = clock;
        }

        @Override
        protected void fill() {
            super.fill();
            scene.clock = clock;
            scene.music = music;
            scene.pillTitle = null;
            if (!music) return;
            scene.playing = true;
            if (scene.title.isEmpty()) {
                scene.title = "Song title";
                scene.artist = "Artist";
                scene.duration = 200_000;
                scene.position = 80_000;
            }
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            scene.cutouts.clear();
        }

        private float snap(float v) {
            return Math.abs(v - 0.5f) < 0.02f ? 0.5f : v;
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            RectF bat = renderer.battery;
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                float slop = px(14);
                onBattery = bat.right > bat.left && e.getX() > bat.left - slop && e.getX() < bat.right + slop
                        && e.getY() > bat.top - slop && e.getY() < bat.bottom + slop;
            }
            ClockStyle.Place at = onBattery ? batteryPlace() : clockPlace();
            RectF box = onBattery ? bat : renderer.clock;
            float cx = (box.left + box.right) / 2, cy = box.centerY();
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    getParent().requestDisallowInterceptTouchEvent(true);
                    boolean on = onBattery || box.contains(e.getX(), e.getY());
                    grabX = on ? cx - e.getX() : 0;
                    grabY = on ? cy - e.getY() : 0;
                    break;
                case MotionEvent.ACTION_MOVE:
                    at.x = snap(Renderer.clamp((e.getX() + grabX) / getWidth(), 0, 1));
                    at.y = snap(Renderer.clamp((e.getY() + grabY) / getHeight(), 0, 1));
                    invalidate();
                    break;
                case MotionEvent.ACTION_UP:
                    save();
                    break;
                default:
            }
            return true;
        }
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        d = getResources().getDisplayMetrics().density;
        clock = Settings.clock(this);
        SharedPreferences p = Settings.prefs(this);
        int w = p.getInt(Settings.COVER_W, 1048), h = p.getInt(Settings.COVER_H, 948);
        int pw = Math.min(getResources().getDisplayMetrics().widthPixels - px(32), px(420));

        LinearLayout root = column();
        root.setPadding(px(16), px(16), px(16), 0);
        preview = new Preview(this);
        root.addView(preview, new LinearLayout.LayoutParams(pw, pw * h / w));
        LinearLayout col = column();
        col.setPadding(0, px(8), 0, px(32));
        ScrollView scroll = new ScrollView(this);
        scroll.addView(col);
        root.addView(scroll);
        setContentView(root);

        heading(col, "Drag the clock or battery in the preview. Each screen keeps its own positions and sizes.");
        LinearLayout screens = row(col);
        choice(screens, "Wallpaper screen", null, new Runnable() {
            @Override
            public void run() {
                selectScreen(false);
            }
        });
        choice(screens, "Music screen", null, new Runnable() {
            @Override
            public void run() {
                selectScreen(true);
            }
        });

        heading(col, "Clock size");
        size = new SeekBar(this);
        size.setMax(MAX_SIZE - MIN_SIZE);
        size.setProgress(Math.round(clock.idle.size) - MIN_SIZE);
        size.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int v, boolean user) {
                if (!user) return;
                clockPlace().size = v + MIN_SIZE;
                preview.invalidate();
            }

            @Override
            public void onStartTrackingTouch(SeekBar s) {}

            @Override
            public void onStopTrackingTouch(SeekBar s) {
                save();
            }
        });
        col.addView(size);

        heading(col, "Clock style");
        LinearLayout layouts = row(col);
        for (int i = 0; i < ClockStyle.LAYOUTS.length; i++) {
            final int n = i;
            choice(layouts, ClockStyle.LAYOUTS[i], null, new Runnable() {
                @Override
                public void run() {
                    clock.layout = n;
                    save();
                }
            });
        }

        heading(col, "Clock font");
        LinearLayout fonts = row(col);
        choice(fonts, "Import file\u2026", null, new Runnable() {
            @Override
            public void run() {
                startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
                        .addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), PICK_FONT);
            }
        });
        for (int i = 0; i < ClockStyle.FONTS.length; i++) {
            final String f = ClockStyle.FONTS[i];
            choice(fonts, ClockStyle.FONT_NAMES[i], Settings.face(this, f), new Runnable() {
                @Override
                public void run() {
                    setFont(f);
                }
            });
        }

        heading(col, "Clock color");
        swatches(col, false);

        check(col, "Date", clock.date, new Flag() {
            @Override
            public void set(boolean on) {
                clock.date = on;
            }
        });
        check(col, "24-hour", clock.h24, new Flag() {
            @Override
            public void set(boolean on) {
                clock.h24 = on;
            }
        });
        check(col, "Outline", clock.outline, new Flag() {
            @Override
            public void set(boolean on) {
                clock.outline = on;
            }
        });
        check(col, "Shadow", clock.shadow, new Flag() {
            @Override
            public void set(boolean on) {
                clock.shadow = on;
            }
        });
        check(col, "Show clock on the music screen", clock.inMusic, new Flag() {
            @Override
            public void set(boolean on) {
                clock.inMusic = on;
            }
        });

        heading(col, "Battery size");
        batterySize = new SeekBar(this);
        batterySize.setMax(MAX_BATTERY - MIN_BATTERY);
        batterySize.setProgress(Math.round(clock.batteryIdle.size) - MIN_BATTERY);
        batterySize.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int v, boolean user) {
                if (!user) return;
                batteryPlace().size = v + MIN_BATTERY;
                preview.invalidate();
            }

            @Override
            public void onStartTrackingTouch(SeekBar s) {}

            @Override
            public void onStopTrackingTouch(SeekBar s) {
                save();
            }
        });
        col.addView(batterySize);
        heading(col, "Battery color");
        swatches(col, true);
        check(col, "Battery pill (off: number only)", clock.batteryPill, new Flag() {
            @Override
            public void set(boolean on) {
                clock.batteryPill = on;
            }
        });
        check(col, "Show battery on the wallpaper screen", clock.battery, new Flag() {
            @Override
            public void set(boolean on) {
                clock.battery = on;
            }
        });
        check(col, "Show battery on the music screen", clock.batteryInMusic, new Flag() {
            @Override
            public void set(boolean on) {
                clock.batteryInMusic = on;
            }
        });
    }

    private ClockStyle.Place clockPlace() {
        return music ? clock.music : clock.idle;
    }

    private ClockStyle.Place batteryPlace() {
        return music ? clock.batteryMusic : clock.batteryIdle;
    }

    private void swatches(LinearLayout col, final boolean battery) {
        LinearLayout colors = row(col);
        if (battery) {
            choice(colors, "Auto", null, new Runnable() {
                @Override
                public void run() {
                    clock.batteryColor = ClockStyle.AUTO;
                    save();
                }
            });
        }
        for (final int c : COLORS) {
            View swatch = new View(this);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(c);
            g.setStroke(px(1), 0xFF888888);
            swatch.setBackground(g);
            swatch.setContentDescription("Color " + Integer.toHexString(c & 0xFFFFFF));
            swatch.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (battery) clock.batteryColor = c;
                    else clock.color = c;
                    save();
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(px(48), px(48));
            lp.setMargins(0, px(4), px(12), px(4));
            colors.addView(swatch, lp);
        }
    }

    private interface Flag {
        void set(boolean on);
    }

    private void save() {
        Settings.save(this, clock);
        preview.invalidate();
    }

    private void selectScreen(boolean m) {
        music = m;
        size.setProgress(Math.round(clockPlace().size) - MIN_SIZE);
        batterySize.setProgress(Math.round(batteryPlace().size) - MIN_BATTERY);
        preview.invalidate();
    }

    private void setFont(String f) {
        clock.font = f;
        clock.face = Settings.face(this, f);
        save();
    }

    private int px(float dp) {
        return Math.round(dp * d);
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private LinearLayout row(LinearLayout col) {
        LinearLayout l = new LinearLayout(this);
        HorizontalScrollView s = new HorizontalScrollView(this);
        s.addView(l);
        col.addView(s);
        return l;
    }

    private void heading(LinearLayout col, String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setPadding(0, px(12), 0, px(4));
        col.addView(t);
    }

    private void choice(LinearLayout row, String label, Typeface face, final Runnable action) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        if (face != null) b.setTypeface(face);
        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                action.run();
            }
        });
        row.addView(b);
    }

    private void check(LinearLayout col, String label, boolean on, final Flag flag) {
        CheckBox c = new CheckBox(this);
        c.setText(label);
        c.setChecked(on);
        c.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton v, boolean x) {
                flag.set(x);
                save();
            }
        });
        col.addView(c);
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        if (request != PICK_FONT || result != RESULT_OK || data == null) return;
        java.io.File tmp = new java.io.File(getCacheDir(), "font" + System.nanoTime());
        Typeface face = null;
        if (Images.copy(this, data.getData(), tmp)) {
            try {
                face = Typeface.createFromFile(tmp);
            } catch (RuntimeException e) {
                face = null;
            }
        }
        // An unreadable file yields the default typeface on some versions instead of throwing.
        if (face == null || face.equals(Typeface.DEFAULT) || !tmp.renameTo(Settings.font(this))) {
            tmp.delete();
            Toast.makeText(this, "That isn't a TTF or OTF font", Toast.LENGTH_LONG).show();
            return;
        }
        clock.font = ClockStyle.CUSTOM;
        clock.face = face;
        save();
    }
}
