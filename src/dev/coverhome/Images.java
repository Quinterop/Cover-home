package dev.coverhome;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

final class Images {
    private static final int MAX = 1600;

    private Images() {}

    static Bitmap load(Context c, Uri uri) {
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            try (InputStream in = c.getContentResolver().openInputStream(uri)) {
                BitmapFactory.decodeStream(in, null, o);
            }
            o.inSampleSize = 1;
            while (Math.min(o.outWidth, o.outHeight) / (o.inSampleSize * 2) >= 1000
                    || Math.max(o.outWidth, o.outHeight) / o.inSampleSize > MAX * 2) o.inSampleSize *= 2;
            o.inJustDecodeBounds = false;
            try (InputStream in = c.getContentResolver().openInputStream(uri)) {
                return BitmapFactory.decodeStream(in, null, o);
            }
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    static boolean saveWallpaper(Context c, Uri uri) {
        Bitmap b = load(c, uri);
        if (b == null) return false;
        try (OutputStream out = new FileOutputStream(Settings.wallpaper(c))) {
            return b.compress(Bitmap.CompressFormat.JPEG, 95, out);
        } catch (IOException e) {
            return false;
        }
    }

    static boolean copy(Context c, Uri uri, File to) {
        try (InputStream in = c.getContentResolver().openInputStream(uri);
             OutputStream out = new FileOutputStream(to)) {
            byte[] buf = new byte[16384];
            for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
            return true;
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    /** Average cover colour, kept dark enough to sit inside the white slider ring. */
    static int tint(Bitmap b) {
        if (b == null) return 0xFF26304A;
        Bitmap soft = b.copy(Bitmap.Config.ARGB_8888, false);
        if (soft == null) return 0xFF26304A;
        Bitmap one = Bitmap.createScaledBitmap(Bitmap.createScaledBitmap(soft, 16, 16, true), 1, 1, true);
        float[] hsv = new float[3];
        Color.colorToHSV(one.getPixel(0, 0), hsv);
        hsv[1] = Math.min(1, hsv[1] * 1.4f);
        hsv[2] = Math.max(0.25f, Math.min(0.5f, hsv[2]));
        return Color.HSVToColor(hsv);
    }

    static Bitmap icon(Drawable d) {
        if (d == null) return null;
        Bitmap b = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888);
        d = d.mutate();
        d.setColorFilter(0xFFFFFFFF, PorterDuff.Mode.SRC_IN);
        d.setBounds(0, 0, 96, 96);
        d.draw(new Canvas(b));
        return b;
    }
}
