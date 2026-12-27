package ro.razandtim.motekey;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.Drawable;

/** Draws an app's icon so that it looks right once the screen cuts it to a circle. */
final class Icons {
    private static final int SIZE = 288; // twice the size it has on a 1080p screen, for 4K

    private Icons() {}

    static Bitmap round(Drawable icon) {
        Bitmap plain = draw(icon, SIZE, Color.TRANSPARENT);
        if (fillsCircle(plain)) return plain;
        plain.recycle();
        return draw(icon, SIZE * 7 / 10, Color.WHITE); // a loose shape: whole, on a white disc
    }

    private static Bitmap draw(Drawable icon, int size, int background) {
        Bitmap b = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888);
        b.eraseColor(background);
        int w = icon.getIntrinsicWidth(), h = icon.getIntrinsicHeight();
        if (w <= 0 || h <= 0) w = h = 1;
        int iw = size * w / Math.max(w, h), ih = size * h / Math.max(w, h);
        int x = (SIZE - iw) / 2, y = (SIZE - ih) / 2;
        icon.setBounds(x, y, x + iw, y + ih);
        icon.draw(new Canvas(b));
        return b;
    }

    /** Square, rounded and round icons have colour all along the circle's edge. */
    private static boolean fillsCircle(Bitmap b) {
        int solid = 0, points = 48;
        for (int i = 0; i < points; i++) {
            double a = 2 * Math.PI * i / points;
            int x = (int) (SIZE / 2 + SIZE * .46 * Math.cos(a)), y = (int) (SIZE / 2 + SIZE * .46 * Math.sin(a));
            if (Color.alpha(b.getPixel(x, y)) > 200) solid++;
        }
        return solid >= points * .95;
    }
}
