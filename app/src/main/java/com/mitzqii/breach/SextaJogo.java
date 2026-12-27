package com.mitzqii.breach;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;

import java.util.Calendar;

/** Tela cheia dos minigames da Sexta. */
public final class SextaJogo extends Activity {
    static final String TIPO = "tipo";
    private static final String[][] REGRA = {
        {"Segure as setinhas pra correr.", "Encha a cesta, fuja dos BOLETOS.", "A cada 4 pontos, 1 item pra geladeira."},
        {"Toque pra pular. Toque no ar pra pular de novo.", "Pegue rango e pule os BOLETOS.", "4 itens ou 250 metros = 1 pra geladeira."}};
    private int tipo; private Modelo modelo; private boolean fora, erro; private SextaGame g; private Sfx sfx; private Quadro v; private boolean ativo, jogando, pago; private int[] ganhos; private int recorde; private boolean bateu; private long acabou;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); tipo = Math.max(0, Math.min(1, getIntent().getIntExtra(TIPO, 0)));
        SharedPreferences p = getSharedPreferences("breach", MODE_PRIVATE); Fx.apply(Fx.read(p));
        sfx = new Sfx(this, p); sfx.enabled = p.getBoolean("sfx", true);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); v = new Quadro(this); setContentView(v); telaCheia();
        SextaPalco.fio().post(() -> {
            Modelo m = SextaPalco.copia(this, 0); SextaVida a = SextaPalco.vida(this); boolean f = a.fora(); int rec = tipo == 0 ? a.recPega : a.recLaje;
            runOnUiThread(() -> { modelo = m; fora = f; recorde = rec; erro = m == null; novo(); });
        });
    }
    @SuppressWarnings("deprecation") private void telaCheia() { getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE); }
    @Override public void onWindowFocusChanged(boolean f) { super.onWindowFocusChanged(f); if (f) telaCheia(); }
    @Override protected void onResume() { super.onResume(); ativo = true; v.ultimo = 0; v.invalidate(); }
    @Override protected void onPause() { ativo = false; super.onPause(); }
    @Override protected void onDestroy() { sfx.release(); super.onDestroy(); }

    private void novo() {
        if (modelo == null || v.getWidth() == 0) { v.invalidate(); return; }
        Calendar c = Calendar.getInstance(); g = new SextaGame(modelo, tipo, Math.max(360, Math.min(720, Math.round(SextaGame.LARG * v.getHeight() / (float) v.getWidth()))), c.get(Calendar.HOUR_OF_DAY) + c.get(Calendar.MINUTE) / 60f);
        jogando = pago = bateu = false; ganhos = null; v.ultimo = 0; v.invalidate();
    }
    private void paga() {
        pago = true; acabou = SystemClock.uptimeMillis(); final int n = g.premios(), marca = tipo == 0 ? g.pontos : (int) g.metros; bateu = marca > recorde && marca > 0; recorde = Math.max(recorde, marca);
        SextaPalco.muda(this, a -> { if (tipo == 0) a.recPega = Math.max(a.recPega, marca); else a.recLaje = Math.max(a.recLaje, marca); int[] q = a.premio(n); runOnUiThread(() -> { ganhos = q; v.invalidate(); }); });
    }

    private final class Quadro extends View {
        long ultimo; private Bitmap bmp; private final Paint pixel = new Paint(), solid = new Paint(Paint.ANTI_ALIAS_FLAG), linha, grande, medio, menor; private final RectF dst = new RectF(), b1 = new RectF(), b2 = new RectF(); private final Path path = new Path(); private final float d, sp;
        Quadro(Context c) {
            super(c); d = getResources().getDisplayMetrics().density; sp = getResources().getDisplayMetrics().scaledDensity; linha = Widgets.stroke(2 * d, Fx.PRI);
            grande = Widgets.paint(Fx.MONO_B, 26 * sp, Fx.PRI); medio = Widgets.paint(Fx.MONO_B, 14 * sp, 0xFFFFFFFF); menor = Widgets.paint(Fx.MONO_B, 11 * sp, 0xFFD8D2EA); grande.setTextAlign(Paint.Align.CENTER); medio.setTextAlign(Paint.Align.CENTER); menor.setTextAlign(Paint.Align.CENTER);
        }
        @Override protected void onSizeChanged(int w, int h, int a, int b) { dst.set(0, 0, w, h); if (modelo != null && !jogando) novo(); }
        private void cabe(Canvas c, String s, float x, float y, Paint p, float max) { float t = p.getTextSize(), w = p.measureText(s); if (w > max) p.setTextSize(t * max / w); c.drawText(s, x, y, p); p.setTextSize(t); }
        private void seta(Canvas c, int lado) {
            float w = getWidth(), h = getHeight(), alt = Math.min(92 * d, h * .13f), y1 = h - 22 * d, y0 = y1 - alt, x0 = lado < 0 ? 16 * d : w / 2 + 8 * d, x1 = lado < 0 ? w / 2 - 8 * d : w - 16 * d, m = (x0 + x1) / 2, k = alt * .24f; boolean on = jogando && g.dir == lado;
            Widgets.chamfer(path, x0, y0, x1, y1, 12 * d); solid.setColor(on ? Fx.PRI : 0xB80A0714); c.drawPath(path, solid); c.drawPath(path, linha);
            path.reset(); path.moveTo(m + lado * k * 1.2f, (y0 + y1) / 2); path.lineTo(m - lado * k * .8f, (y0 + y1) / 2 - k); path.lineTo(m - lado * k * .8f, (y0 + y1) / 2 + k); path.close(); solid.setColor(on ? Fx.ON_PRI : Fx.PRI); c.drawPath(path, solid);
        }
        private void caixa(Canvas c, float x0, float y0, float x1, float y1) { Widgets.chamfer(path, x0, y0, x1, y1, 12 * d); solid.setColor(0xE60A0714); c.drawPath(path, solid); c.drawPath(path, linha); }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), m = w / 2;
            if (g == null) { c.drawColor(0xFF0A0714); medio.setColor(0xFFFFFFFF); c.drawText(erro ? "A SEXTA NÃO CARREGOU" : "CARREGANDO...", m, h / 2, medio); return; }
            long n = SystemClock.uptimeMillis(); float dt = ultimo == 0 ? .03f : Math.min(.05f, (n - ultimo) / 1000f); ultimo = n;
            if (jogando) {
                g.quadro(dt); int e = g.evento; g.evento = 0; if (e == 1) sfx.play(Sfx.TAP); else if (e == 2) sfx.play(Sfx.DENY); else if (e == 3) sfx.play(Sfx.KEY); else if (e == 4) sfx.play(g.premios() > 0 ? Sfx.GRANT : Sfx.CLOSE);
                if (g.fim && !pago) paga();
            }
            if (bmp == null || bmp.getHeight() != g.alt) bmp = Bitmap.createBitmap(SextaGame.LARG, g.alt, Bitmap.Config.ARGB_8888);
            bmp.setPixels(g.t.px, 0, SextaGame.LARG, 0, 0, SextaGame.LARG, g.alt); c.drawBitmap(bmp, null, dst, pixel);
            float top = 40 * d; medio.setColor(0xFFFFFFFF); medio.setShadowLayer(3 * d, 0, 0, 0xFF000000); grande.setShadowLayer(3 * d, 0, 0, 0xFF000000);
            if (jogando) { c.drawText(tipo == 0 ? g.pontos + "" : (int) g.metros + "m", m, top + 24 * d, grande); c.drawText(tipo == 0 ? String.format(java.util.Locale.US, "%.0fs", Math.ceil(g.resta)) : g.pegos + " itens", m, top + 44 * d, medio); }
            if (tipo == 0 && !(jogando && g.fim)) { seta(c, -1); seta(c, 1); }
            float x0 = 24 * d, x1 = w - 24 * d, L = x1 - x0 - 28 * d;
            if (!jogando) {
                float y = h * .26f; caixa(c, x0, y, x1, y + 206 * d); cabe(c, SextaGame.NOME[tipo], m, y + 42 * d, grande, L); menor.setColor(0xFFD8D2EA);
                for (int i = 0; i < 3; i++) cabe(c, REGRA[tipo][i], m, y + (72 + i * 21) * d, menor, L);
                medio.setColor(Fx.SEC); cabe(c, fora ? "ESTRELANDO: DUBLÊ DA SEXTA" : "RECORDE: " + recorde + (tipo == 0 ? "" : "m"), m, y + 152 * d, medio, L); medio.setColor(0xFFFFFFFF); if (n / 500 % 2 == 0) cabe(c, "TOQUE PRA COMEÇAR", m, y + 186 * d, medio, L);
            } else if (g.fim) {
                float y = h * .22f; caixa(c, x0, y, x1, y + 262 * d); cabe(c, bateu ? "NOVO RECORDE!" : g.premios() > 0 ? "BOA!" : "QUE FASE...", m, y + 42 * d, grande, L); cabe(c, (tipo == 0 ? g.pontos + " pontos" : (int) g.metros + " metros") + "  ·  recorde " + recorde, m, y + 68 * d, medio, L);
                if (ganhos != null) { int k = 0, tot = 0; for (int q : ganhos) if (q > 0) tot++; if (tot == 0) cabe(c, "Nada pra geladeira. Ela te olhou feio.", m, y + 124 * d, menor, L); float pas = Math.min(76 * d, L / Math.max(1, tot)), ix = m - pas * (tot - 1) / 2; for (int i = 0; i < ganhos.length; i++) if (ganhos[i] > 0) { grande.setTextSize(30 * sp); c.drawText(SextaVida.EMOJI[i], ix + k * pas, y + 122 * d, grande); grande.setTextSize(26 * sp); c.drawText("x" + ganhos[i], ix + k * pas, y + 146 * d, medio); k++; } }
                b1.set(x0 + 14 * d, y + 172 * d, x1 - 14 * d, y + 212 * d); b2.set(x0 + 14 * d, y + 216 * d, x1 - 14 * d, y + 252 * d); solid.setColor(Fx.PRI); Widgets.chamfer(path, b1.left, b1.top, b1.right, b1.bottom, 8 * d); c.drawPath(path, solid);
                medio.clearShadowLayer(); medio.setColor(Fx.ON_PRI); c.drawText("DE NOVO", m, b1.centerY() + 5 * sp, medio); medio.setColor(Fx.PRI); c.drawText("VOLTAR", m, b2.centerY() + 5 * sp, medio);
            }
            if (ativo) { if (jogando) postInvalidateDelayed(8); else postInvalidateDelayed(250); }
        }
        @Override public boolean onTouchEvent(MotionEvent e) {
            if (g == null) { if (erro && e.getActionMasked() == MotionEvent.ACTION_UP) finish(); return true; } int a = e.getActionMasked();
            if (!jogando) { if (a == MotionEvent.ACTION_UP) { sfx.play(Sfx.OPEN); jogando = true; ultimo = 0; g.dir = 0; invalidate(); } return true; }
            if (g.fim) { if (a == MotionEvent.ACTION_UP && SystemClock.uptimeMillis() - acabou > 500) { if (b1.contains(e.getX(), e.getY())) novo(); else if (b2.contains(e.getX(), e.getY())) finish(); } return true; }
            if (tipo == 1) { if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_POINTER_DOWN) g.toque(); }
            else { // vale o último dedo que encostou numa setinha
                int d = 0; if (a != MotionEvent.ACTION_UP && a != MotionEvent.ACTION_CANCEL) for (int i = 0; i < e.getPointerCount(); i++) if (!(a == MotionEvent.ACTION_POINTER_UP && i == e.getActionIndex()) && e.getY(i) > getHeight() * .55f) d = e.getX(i) < getWidth() / 2f ? -1 : 1;
                g.dir = d;
            }
            return true;
        }
    }
}
