package com.mitzqii.breach;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;

import java.util.Random;

/** Chuva de código por 6 segundos (ou até tocar). Depois se remove sozinha, então não sobra nada gastando. */
final class ChuvaView extends View {
    private static final String LETRAS = "アイウエオカキクケコサシスセソタチツテトナニヌネノハヒフヘホ0123456789MITZ7K武士";
    private static final long DURA = 6000;
    private final long ini = SystemClock.uptimeMillis(); private final Paint p; private final float cel; private final Random r = new Random(); private float[] vel, fase; private int[] sem;
    ChuvaView(Context c) { super(c); float d = getResources().getDisplayMetrics().density; cel = 15 * d; p = Widgets.paint(Fx.MONO_B, 13 * d, Fx.PRI); setClickable(true); setOnClickListener(x -> fora()); }
    private void fora() { post(() -> { if (getParent() instanceof ViewGroup) ((ViewGroup) getParent()).removeView(this); }); }
    @Override protected void onDraw(Canvas c) {
        long el = SystemClock.uptimeMillis() - ini; if (el > DURA) { fora(); return; } int cols = (int) (getWidth() / cel) + 1, lin = (int) (getHeight() / cel) + 1;
        if (vel == null || vel.length != cols) { vel = new float[cols]; fase = new float[cols]; sem = new int[cols]; for (int i = 0; i < cols; i++) { vel[i] = 11 + r.nextFloat() * 20; fase[i] = r.nextFloat() * lin; sem[i] = r.nextInt(999); } }
        float k = Math.min(1, Math.min(el / 300f, (DURA - el) / 700f)); c.drawColor(((int) (225 * k)) << 24);
        for (int i = 0; i < cols; i++) { int cab = (int) (el / 1000f * vel[i] + fase[i]) % (lin + 18); for (int j = 0; j < 16; j++) { int y = cab - j; if (y < 0 || y > lin) continue; int q = Math.abs(sem[i] * 31 + y * 17 + (j == 0 ? (int) (el / 60) : y % 5 == 0 ? (int) (el / 400) : 0)) % LETRAS.length(); p.setColor(j == 0 ? 0xFFFFFFFF : Fx.PRI); p.setAlpha((int) (255 * k * (1 - j / 16f))); c.drawText(LETRAS, q, q + 1, i * cel, y * cel, p); } }
        postInvalidateDelayed(40);
    }
}
