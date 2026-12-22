package dev.coverhome;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

import java.util.Locale;

final class Renderer {
    final RectF clock = new RectF(), battery = new RectF(), pill = new RectF(), seek = new RectF(), track = new RectF();
    final RectF prev = new RectF(), play = new RectF(), next = new RectF();

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint image = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint scrim = new Paint();
    private final Rect src = new Rect();
    private final RectF dst = new RectF();
    private final Typeface bold = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    private float w, h, u;
    private int scrimFor;

    void draw(Canvas c, int width, int height, Scene s) {
        w = width;
        h = height;
        u = Math.min(w, h) / 360f;
        for (RectF r : new RectF[]{clock, battery, pill, seek, track, prev, play, next}) r.set(0, 0, 0, 0);
        c.drawColor(0xFF000000);
        Bitmap back = s.music && s.art != null ? s.art : s.wallpaper;
        if (back != null) cover(c, back);
        if (s.music) drawMusic(c, s);
        if (!s.music || s.clock.inMusic) drawClock(c, s);
        if (s.battery >= 0 && (s.music ? s.clock.batteryInMusic : s.clock.battery)) drawBattery(c, s);
        if (s.pillTitle != null) drawPill(c, s);
    }

    private void cover(Canvas c, Bitmap b) {
        float scale = Math.max(w / b.getWidth(), h / b.getHeight());
        int sw = Math.round(w / scale), sh = Math.round(h / scale);
        int l = (b.getWidth() - sw) / 2, t = (b.getHeight() - sh) / 2;
        src.set(l, t, l + sw, t + sh);
        dst.set(0, 0, w, h);
        c.drawBitmap(b, src, dst, image);
    }

    /** Widest horizontal run between y0 and y1 that no camera cutout touches. */
    private float[] band(float y0, float y1, Scene s) {
        float margin = 24 * u, l = margin, r = w - margin;
        for (Rect cut : s.cutouts) {
            if (cut.bottom < y0 || cut.top > y1) continue;
            float left = cut.left - 12 * u, right = cut.right + 12 * u;
            if (left - l > r - right) r = Math.min(r, left);
            else l = Math.max(l, right);
        }
        return new float[]{l, r};
    }

    private void label(float size, int color, Typeface face, Paint.Align align) {
        text.setTextSize(size * u);
        text.setColor(color);
        text.setTypeface(face);
        text.setTextAlign(align);
        text.setStyle(Paint.Style.FILL);
        text.clearShadowLayer();
    }

    private String fit(String s, float max) {
        if (text.measureText(s) <= max) return s;
        int n = s.length();
        while (n > 0 && text.measureText(s.substring(0, n) + "\u2026") > max) n--;
        return s.substring(0, n).trim() + "\u2026";
    }

    private void drawMusic(Canvas c, Scene s) {
        if (scrimFor != (int) h) {
            scrimFor = (int) h;
            scrim.setShader(new LinearGradient(0, h * 0.38f, 0, h, 0x00000000, 0xE6000000, Shader.TileMode.CLAMP));
        }
        c.drawRect(0, h * 0.38f, w, h, scrim);

        float bottom = h - 24 * u;
        float cy = bottom - 34 * u;
        float barY = cy - 62 * u;
        float titleY = barY - 44 * u;

        float[] b = band(titleY - 24 * u, titleY + 26 * u, s);
        label(24, 0xFFFFFFFF, bold, Paint.Align.LEFT);
        c.drawText(fit(s.title, b[1] - b[0]), b[0], titleY, text);
        label(16, 0xCCFFFFFF, Typeface.DEFAULT, Paint.Align.LEFT);
        c.drawText(fit(s.artist, b[1] - b[0]), b[0], titleY + 22 * u, text);

        if (s.duration > 0) {
            b = band(barY - 8 * u, barY + 20 * u, s);
            float p = Math.max(0, Math.min(1, (float) s.position / s.duration));
            float x = b[0] + (b[1] - b[0]) * p;
            track.set(b[0], barY - 2 * u, b[1], barY + 2 * u);
            seek.set(b[0] - 16 * u, barY - 18 * u, b[1] + 16 * u, barY + 18 * u);
            fill.setColor(0x55FFFFFF);
            c.drawRoundRect(track, 2 * u, 2 * u, fill);
            fill.setColor(0xFFFFFFFF);
            dst.set(b[0], barY - 2 * u, x, barY + 2 * u);
            c.drawRoundRect(dst, 2 * u, 2 * u, fill);
            c.drawCircle(x, barY, 6 * u, fill);
            label(12, 0xCCFFFFFF, Typeface.DEFAULT, Paint.Align.LEFT);
            c.drawText(time(s.position), b[0], barY + 20 * u, text);
            text.setTextAlign(Paint.Align.RIGHT);
            c.drawText(time(s.duration), b[1], barY + 20 * u, text);
        }

        b = band(cy - 28 * u, cy + 28 * u, s);
        float cx = (b[0] + b[1]) / 2, gap = Math.min(92 * u, (b[1] - b[0]) / 2 - 24 * u);
        prev.set(cx - gap - 32 * u, cy - 32 * u, cx - gap + 32 * u, cy + 32 * u);
        play.set(cx - 34 * u, cy - 34 * u, cx + 34 * u, cy + 34 * u);
        next.set(cx + gap - 32 * u, cy - 32 * u, cx + gap + 32 * u, cy + 32 * u);
        fill.setColor(0xFFFFFFFF);
        c.drawCircle(cx, cy, 30 * u, fill);
        fill.setColor(0xFF000000);
        playGlyph(c, cx, cy, 11 * u, s.playing);
        fill.setColor(0xFFFFFFFF);
        skip(c, cx - gap, cy, -11 * u);
        skip(c, cx + gap, cy, 11 * u);
    }

    private void playGlyph(Canvas c, float x, float y, float r, boolean playing) {
        if (playing) {
            c.drawRect(x - r * 0.75f, y - r, x - r * 0.2f, y + r, fill);
            c.drawRect(x + r * 0.2f, y - r, x + r * 0.75f, y + r, fill);
        } else {
            triangle(c, x - r * 0.6f, x + r, y, r);
        }
    }

    private void triangle(Canvas c, float from, float to, float y, float r) {
        Path p = new Path();
        p.moveTo(from, y - r);
        p.lineTo(to, y);
        p.lineTo(from, y + r);
        p.close();
        c.drawPath(p, fill);
    }

    private void skip(Canvas c, float x, float y, float r) {
        float a = Math.abs(r);
        triangle(c, x - r, x + r * 0.7f, y, a);
        float bar = x + r * 0.85f;
        c.drawRect(bar - a * 0.15f, y - a, bar + a * 0.15f, y + a, fill);
    }

    private void drawPill(Canvas c, Scene s) {
        float height = 52 * u;
        float top = s.music ? 0.24f * h : h - height - 24 * u;
        float[] b = band(top, top + height, s);
        float width = Math.min(b[1] - b[0], 290 * u), mid = (b[0] + b[1]) / 2;
        pill.set(mid - width / 2, top, mid + width / 2, top + height);
        fill.setColor(0xD9202024);
        c.drawRoundRect(pill, height / 2, height / 2, fill);

        float cy = pill.centerY(), left = pill.left + 28 * u;
        fill.setColor(0xFFFFFFFF);
        if (s.pillPlay) {
            playGlyph(c, left, cy, 9 * u, false);
        } else if (s.pillIcon != null) {
            dst.set(left - 12 * u, cy - 12 * u, left + 12 * u, cy + 12 * u);
            src.set(0, 0, s.pillIcon.getWidth(), s.pillIcon.getHeight());
            c.drawBitmap(s.pillIcon, src, dst, image);
        } else {
            c.drawCircle(left, cy, 5 * u, fill);
        }
        float x = left + 24 * u, max = pill.right - 22 * u - x;
        boolean two = s.pillText != null && !s.pillText.isEmpty();
        label(15, 0xFFFFFFFF, bold, Paint.Align.LEFT);
        c.drawText(fit(s.pillTitle, max), x, two ? cy - 2 * u : cy + 5 * u, text);
        if (two) {
            label(13, 0xCCFFFFFF, Typeface.DEFAULT, Paint.Align.LEFT);
            c.drawText(fit(s.pillText, max), x, cy + 15 * u, text);
        }
        if (s.pillProgress >= 0) {
            dst.set(x, pill.bottom - 6 * u, x + max * Math.min(1, s.pillProgress), pill.bottom - 4 * u);
            fill.setColor(0xFFFFFFFF);
            c.drawRect(dst, fill);
        }
    }

    private void drawBattery(Canvas c, Scene s) {
        ClockStyle k = s.clock;
        ClockStyle.Place at = s.music ? k.batteryMusic : k.batteryIdle;
        int color = k.batteryColor != ClockStyle.AUTO ? k.batteryColor
                : s.charging ? 0xFF3DDC84 : s.battery <= 15 ? 0xFFFF5A4F : 0xFFFFFFFF;
        float height = at.size * u, r = height / 2;
        String number = k.batteryPill ? String.valueOf(s.battery) : s.battery + "%";
        label(at.size * (k.batteryPill ? 0.74f : 1f), color, bold, Paint.Align.LEFT);
        float numberW = text.measureText(number), boltW = s.charging ? height * 0.42f : 0;
        float content = numberW + boltW;
        float width = k.batteryPill ? Math.max(height * 1.75f, content + height * 0.7f) : content;
        float cx = clamp(at.x * w, width / 2 + 8 * u, w - width / 2 - 8 * u);
        float cy = clamp(at.y * h, r + 8 * u, h - r - 8 * u);
        battery.set(cx - width / 2, cy - r, cx + width / 2, cy + r);
        float x = cx - content / 2;
        if (!k.batteryPill) {
            batteryLabel(c, number, x, cy, numberW, height, color, s.charging);
            return;
        }

        float level = battery.left + width * Math.min(100, s.battery) / 100f;
        fill.setColor(0x99000000);
        c.drawRoundRect(battery, r, r, fill);
        fill.setColor(color & 0x00FFFFFF | 0x33000000);
        c.drawRoundRect(battery, r, r, fill);
        c.save();
        c.clipRect(battery.left, battery.top, level, battery.bottom);
        fill.setColor(color);
        c.drawRoundRect(battery, r, r, fill);
        batteryLabel(c, number, x, cy, numberW, height, bright(color) ? 0xFF000000 : 0xFFFFFFFF, s.charging);
        c.restore();
        c.save();
        c.clipRect(level, battery.top, battery.right, battery.bottom);
        batteryLabel(c, number, x, cy, numberW, height, 0xFFFFFFFF, s.charging);
        c.restore();
    }

    private void batteryLabel(Canvas c, String number, float x, float cy, float numberW, float height, int color,
            boolean charging) {
        text.setColor(color);
        c.drawText(number, x, cy + text.getTextSize() * 0.36f, text);
        if (!charging) return;
        float bx = x + numberW + height * 0.24f, a = height * 0.3f;
        Path p = new Path();
        p.moveTo(bx + a * 0.25f, cy - a);
        p.lineTo(bx - a * 0.55f, cy + a * 0.15f);
        p.lineTo(bx - a * 0.02f, cy + a * 0.15f);
        p.lineTo(bx - a * 0.25f, cy + a);
        p.lineTo(bx + a * 0.55f, cy - a * 0.2f);
        p.lineTo(bx + a * 0.02f, cy - a * 0.2f);
        p.close();
        fill.setColor(color);
        c.drawPath(p, fill);
    }

    private static boolean bright(int c) {
        return (c >> 16 & 255) * 0.299f + (c >> 8 & 255) * 0.587f + (c & 255) * 0.114f > 110;
    }

    private void drawClock(Canvas c, Scene s) {
        ClockStyle k = s.clock;
        ClockStyle.Place at = s.music ? k.music : k.idle;
        float size = at.size * u;
        float dateSize = Math.max(13 * u, size * 0.2f);
        int hour = k.h24 ? s.hour : (s.hour + 11) % 12 + 1;
        String hh = k.h24 ? String.format(Locale.ROOT, "%02d", hour) : String.valueOf(hour);
        String mm = String.format(Locale.ROOT, "%02d", s.minute);
        String[] lines = k.layout == ClockStyle.STACKED ? new String[]{hh, mm} : new String[]{hh + ":" + mm};

        text.setTypeface(k.face);
        text.setTextAlign(Paint.Align.CENTER);
        text.setColor(k.color);
        text.setStyle(Paint.Style.FILL);
        if (k.shadow) text.setShadowLayer(6 * u, 0, 2 * u, 0x80000000);
        else text.clearShadowLayer();

        float line = size * 0.92f, bodyW = 0, bodyH;
        text.setTextSize(size);
        if (k.layout == ClockStyle.ANALOG) {
            bodyW = bodyH = size * 1.8f;
        } else {
            for (String l : lines) bodyW = Math.max(bodyW, text.measureText(l));
            bodyH = size * 0.74f + line * (lines.length - 1);
        }
        float dateH = k.date ? dateSize * 1.7f : 0;
        text.setTextSize(dateSize);
        float fullW = k.date ? Math.max(bodyW, text.measureText(s.date)) : bodyW;
        float fullH = bodyH + dateH;
        float cx = clamp(at.x * w, fullW / 2 + 6 * u, w - fullW / 2 - 6 * u);
        float cy = clamp(at.y * h, fullH / 2 + 6 * u, h - fullH / 2 - 6 * u);
        clock.set(cx - fullW / 2, cy - fullH / 2, cx + fullW / 2, cy + fullH / 2);

        if (k.date) c.drawText(s.date, cx, clock.bottom - dateSize * 0.25f, text);
        if (k.layout == ClockStyle.ANALOG) {
            analog(c, s, cx, clock.top + bodyH / 2, bodyH / 2);
            return;
        }
        text.setTextSize(size);
        if (k.outline) {
            text.setStyle(Paint.Style.STROKE);
            text.setStrokeWidth(Math.max(1.5f * u, size * 0.025f));
        }
        for (int i = 0; i < lines.length; i++) {
            c.drawText(lines[i], cx, clock.top + size * 0.74f + line * i, text);
        }
        text.setStyle(Paint.Style.FILL);
    }

    private void analog(Canvas c, Scene s, float x, float y, float r) {
        text.setStyle(Paint.Style.STROKE);
        text.setStrokeCap(Paint.Cap.ROUND);
        for (int i = 0; i < 12; i++) hand(c, x, y, i * 30, r * (i % 3 == 0 ? 0.82f : 0.9f), r * 0.96f, r * 0.035f);
        hand(c, x, y, s.hour % 12 * 30 + s.minute * 0.5f, 0, r * 0.5f, r * 0.085f);
        hand(c, x, y, s.minute * 6, 0, r * 0.76f, r * 0.055f);
        if (s.clock.outline) {
            text.setStrokeWidth(r * 0.03f);
            c.drawCircle(x, y, r * 0.98f, text);
        }
        text.setStyle(Paint.Style.FILL);
    }

    private void hand(Canvas c, float x, float y, float deg, float from, float to, float width) {
        double a = Math.toRadians(deg - 90);
        float dx = (float) Math.cos(a), dy = (float) Math.sin(a);
        text.setStrokeWidth(width);
        c.drawLine(x + dx * from, y + dy * from, x + dx * to, y + dy * to, text);
    }

    static float clamp(float v, float lo, float hi) {
        return lo > hi ? (lo + hi) / 2 : Math.max(lo, Math.min(hi, v));
    }

    static String time(long ms) {
        long s = Math.max(0, ms) / 1000;
        return s >= 3600 ? String.format(Locale.ROOT, "%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60)
                : String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60);
    }
}
