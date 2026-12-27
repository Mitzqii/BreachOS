package com.mitzqii.breach;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

/** A janelinha da Sexta na tela inicial: moldura do BREACH, necessidades, fala e botões. */
final class SextaView extends View {
    interface Som { void toca(); void botao(int b); }
    
    private final float d, sp; private final SextaPalco palco; private final Som som;
    private final Path clip = new Path(), path = new Path(); private final RectF dst = new RectF(); private final RectF[] bt = {new RectF(), new RectF(), new RectF()};
    private final Paint pixel = new Paint(), solid = new Paint(Paint.ANTI_ALIAS_FLAG), frame, thick, tab, txt, small, chip;
    private final Object trinco = new Object(); private Bitmap frente, verso; private String fala; private final float[] v = new float[4]; private int lixo; private boolean dorme, fora, paga, temQuadro;
    private float dx, dy; private int apertado = -1;

    SextaView(Context c, Som s) {
        super(c); som = s; d = c.getResources().getDisplayMetrics().density; sp = c.getResources().getDisplayMetrics().scaledDensity;
        frame = Widgets.stroke(Math.max(1, 1.5f * d), Fx.PRI); thick = Widgets.stroke(3 * d, Fx.PRI);
        tab = Widgets.paint(Fx.MONO_B, 8.5f * sp, Fx.ON_PRI); txt = Widgets.paint(Fx.MONO_B, 10.5f * sp, 0xFFFFFFFF); small = Widgets.paint(Fx.MONO_B, 7.5f * sp, 0xFFFFFFFF); chip = Widgets.paint(Fx.MONO_B, 9 * sp, Fx.PRI); chip.setTextAlign(Paint.Align.CENTER);
        setClickable(true); setHapticFeedbackEnabled(true); setContentDescription("Sexta");
        palco = new SextaPalco(c, true, false, this::recebe);
    }
    /** Roda algo na cena, na thread da Sexta. */
    void faz(java.util.function.Consumer<SextaCena> f) { palco.faz(f); }
    void ligar(boolean on) { palco.ligar(on); }
    void fechar() { palco.fechar(); }

    /** Thread da Sexta: copia o quadro pro verso e troca. */
    private void recebe(SextaCena c) {
        if (verso == null || verso.getHeight() != c.alt) verso = Bitmap.createBitmap(SextaCena.LARG, c.alt, Bitmap.Config.ARGB_8888);
        verso.setPixels(c.t.px, 0, SextaCena.LARG, 0, 0, SextaCena.LARG, c.alt);
        synchronized (trinco) { Bitmap x = frente; frente = verso; verso = x; fala = c.fala; System.arraycopy(c.vida.v, 0, v, 0, 4); lixo = c.vida.lixo; dorme = c.dorme(); fora = c.vida.fora(); paga = fora && c.vida.tem[c.vida.pedido] >= c.vida.pedidoN; temQuadro = true; }
        postInvalidate();
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        dst.set(3 * d, 3 * d, w - 3 * d, h - 3 * d); Widgets.chamfer(clip, dst.left, dst.top, dst.right, dst.bottom, 12 * d);
        float x0 = dst.left + 8 * d, x1 = dst.right - 6 * d, g = 4 * d, bw = (x1 - x0 - 2 * g) / 3;
        for (int i = 0; i < 3; i++) bt[i].set(x0 + i * (bw + g), dst.bottom - 38 * d, x0 + i * (bw + g) + bw, dst.bottom - 6 * d);
        palco.tamanho(Math.round(dst.width()), Math.round(dst.height()));
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        float x = e.getX(), y = e.getY();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: dx = x; dy = y; apertado = botao(x, y); invalidate(); break;
            case MotionEvent.ACTION_CANCEL: apertado = -1; invalidate(); break;
            case MotionEvent.ACTION_UP:
                int b = apertado, s = ViewConfiguration.get(getContext()).getScaledTouchSlop(); apertado = -1; invalidate();
                if (Math.abs(x - dx) > s || Math.abs(y - dy) > s || e.getEventTime() - e.getDownTime() >= ViewConfiguration.getLongPressTimeout()) break;
                performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                if (b < 0) { if (fora) som.botao(0); else { som.toca(); palco.toque(x - dst.left, y - dst.top); } }
                else som.botao(b);
        }
        return super.onTouchEvent(e);
    }
    private int botao(float x, float y) { for (int i = 0; i < 3; i++) if (x >= bt[i].left - 2 * d && x <= bt[i].right + 2 * d && y >= bt[i].top - 4 * d) return i; return -1; }

    @Override protected void onDraw(Canvas c) {
        float l = dst.left, t = dst.top, r = dst.right, b = dst.bottom; String f; float[] n = new float[4]; int lx; boolean dm, fg, pg;
        c.save(); c.clipPath(clip);
        synchronized (trinco) {
            if (temQuadro && frente != null) c.drawBitmap(frente, null, dst, pixel); else { solid.setColor(Fx.PANEL); c.drawRect(dst, solid); c.drawText("CONECTANDO...", l + 14 * d, dst.centerY(), chipEsq()); }
            f = fala; System.arraycopy(v, 0, n, 0, 4); lx = lixo; dm = dorme; fg = fora; pg = paga;
        }
        // necessidades
        float y0 = t + 20 * d; long ms = System.currentTimeMillis();
        for (int i = 0; i < 4 && !fg; i++) {
            float col = l + 8 * d + (i % 2) * (dst.width() - 12 * d) / 2, y = y0 + (i / 2) * 15 * d, w = (dst.width() - 28 * d) / 2; boolean mal = n[i] < 25;
            small.setColor(mal ? 0xFFFF6B7E : 0xFFFFFFFF); small.setShadowLayer(2 * d, 0, 0, 0xFF000000); c.drawText(SextaVida.NOMES[i], col, y + 6 * d, small);
            solid.setColor(0x99000000); c.drawRect(col, y + 8 * d, col + w, y + 11 * d, solid);
            solid.setColor(mal ? (ms / 350 % 2 == 0 ? Fx.ALERT : 0xFFFFFFFF) : Fx.PRI); c.drawRect(col, y + 8 * d, col + w * n[i] / 100f, y + 11 * d, solid);
        }
        // fala
        if (f != null) fala(c, f, bt[0].top - 6 * d);
        // botões
        for (int i = 0; i < 3; i++) {
            boolean on = !fg || i < 2 || pg, pr = apertado == i; Widgets.chamfer(path, bt[i].left, bt[i].top, bt[i].right, bt[i].bottom, 6 * d);
            solid.setColor(pr ? Fx.PRI : Fx.alpha(Fx.BG, 0xD8)); c.drawPath(path, solid); int col = on ? i == 2 && (fg || lx > 0) ? Fx.SEC : Fx.PRI : Fx.PRI_DIM;
            float sw = frame.getStrokeWidth(); frame.setColor(col); frame.setStrokeWidth(d); c.drawPath(path, frame); frame.setStrokeWidth(sw); frame.setColor(Fx.PRI);
            chip.setColor(pr ? Fx.ON_PRI : col); String s = i == 1 ? "JOGAR" : i == 0 ? fg ? "BILHETE" : "RANGO" : fg ? "PAGAR" : lx > 0 ? "FAXINA" : "ROUPA"; float mx = bt[i].width() - 4 * d; chip.setTextSize(9 * sp); float tw = chip.measureText(s); if (tw > mx) chip.setTextSize(9 * sp * mx / tw);
            c.drawText(s, bt[i].centerX(), bt[i].centerY() + 3.2f * sp, chip);
        }
        c.restore();
        // moldura, igual às fotos
        c.drawPath(clip, frame); float k = 18 * d;
        path.reset(); path.moveTo(l - d, t + k); path.lineTo(l - d, t - d); path.lineTo(l + k, t - d); c.drawPath(path, thick);
        path.reset(); path.moveTo(r + d, b - k); path.lineTo(r + d, b + d); path.lineTo(r - k, b + d); c.drawPath(path, thick);
        String nome = fg ? "SEXTA // OFF" : dm ? "SEXTA // ZZZ" : "SEXTA // LIVE"; float tw = tab.measureText(nome) + 14 * d; Widgets.chamfer(path, l, t, l + tw, t + 14 * d, 5 * d); solid.setColor(Fx.PRI); c.drawPath(path, solid); c.drawText(nome, l + 6 * d, t + 10 * d, tab);
    }
    private Paint chipEsq() { small.setColor(Fx.PRI); return small; }
    private void fala(Canvas c, String f, float base) {
        float mx = dst.width() - 28 * d; java.util.ArrayList<String> ls = new java.util.ArrayList<>(); String a = "";
        for (String w : f.split(" ")) { String s = a.isEmpty() ? w : a + " " + w; if (txt.measureText(s) > mx && !a.isEmpty()) { ls.add(a); a = w; } else a = s; }
        ls.add(a); float lh = 13.5f * sp, h = ls.size() * lh + 9 * d, w = 0; for (String s : ls) w = Math.max(w, txt.measureText(s)); w += 14 * d; float x = dst.centerX() - w / 2, y = base - h;
        Widgets.chamfer(path, x, y, x + w, base, 6 * d); solid.setColor(Fx.alpha(0xFF000000, 0xDC)); c.drawPath(path, solid); float sw = frame.getStrokeWidth(); frame.setStrokeWidth(d); frame.setColor(0xFFFF4FB8); c.drawPath(path, frame); frame.setStrokeWidth(sw); frame.setColor(Fx.PRI);
        for (int i = 0; i < ls.size(); i++) c.drawText(ls.get(i), x + 7 * d, y + 4 * d + (i + .78f) * lh, txt);
    }
}
