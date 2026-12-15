package com.mitzqii.breach;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

/** Retângulo com dois cantos cortados na diagonal — o formato clássico de UI do Night City. */
final class ChamferDrawable extends Drawable {
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final float cut;

    ChamferDrawable(int fillColor, int strokeColor, float strokeWidth, float cut) {
        this.cut = cut;
        fill.setStyle(Paint.Style.FILL);
        fill.setColor(fillColor);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setColor(strokeColor);
        stroke.setStrokeWidth(strokeWidth);
    }

    @Override protected void onBoundsChange(Rect b) {
        float s = stroke.getStrokeWidth() / 2f;
        path.reset();
        path.moveTo(b.left + s, b.top + s);
        path.lineTo(b.right - cut, b.top + s);
        path.lineTo(b.right - s, b.top + cut);
        path.lineTo(b.right - s, b.bottom - s);
        path.lineTo(b.left + cut, b.bottom - s);
        path.lineTo(b.left + s, b.bottom - cut);
        path.close();
    }

    @Override public void draw(Canvas c) {
        if (fill.getAlpha() > 0) c.drawPath(path, fill);
        if (stroke.getAlpha() > 0 && stroke.getStrokeWidth() > 0) c.drawPath(path, stroke);
    }

    @Override public void setAlpha(int alpha) { fill.setAlpha(alpha); stroke.setAlpha(alpha); invalidateSelf(); }
    @Override public void setColorFilter(ColorFilter cf) { fill.setColorFilter(cf); stroke.setColorFilter(cf); invalidateSelf(); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
