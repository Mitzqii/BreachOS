package com.mitzqii.breach;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.View;

/**
 * Camada por cima de tudo: linhas de varredura + vinheta escura nas bordas.
 * Desenhada uma vez, não anima, não recebe toque. Custo ~zero.
 */
final class ScanlineView extends View {
    private final Paint lines = new Paint();
    private final Paint vignette = new Paint();

    ScanlineView(Context c) {
        super(c);
        setClickable(false);
        setFocusable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);

        int period = Math.max(3, Math.round(3 * c.getResources().getDisplayMetrics().density));
        Bitmap b = Bitmap.createBitmap(1, period, Bitmap.Config.ARGB_8888);
        b.setPixel(0, 0, 0x14FFFFFF);
        b.setPixel(0, 1, 0x22000000);
        lines.setShader(new BitmapShader(b, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT));
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        float r = Math.max(w, h) * 0.75f;
        vignette.setShader(new RadialGradient(w / 2f, h / 2f, r,
                new int[]{0x00000000, 0x00000000, 0x77000000},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
    }

    @Override protected void onDraw(Canvas c) {
        c.drawRect(0, 0, getWidth(), getHeight(), lines);
        c.drawRect(0, 0, getWidth(), getHeight(), vignette);
    }
}
