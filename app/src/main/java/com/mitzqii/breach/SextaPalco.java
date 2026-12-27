package com.mitzqii.breach;

import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.SystemClock;
import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Calendar;

/**
 * Liga a Sexta ao celular: bateria, trava, inclinação e save. Toda a conta e o desenho rodam numa thread só dela,
 * então o launcher não engasga. A Vida é uma só pra janelinha e pro bloqueio.
 */
final class SextaPalco implements SensorEventListener {
    interface Saida { /** Chamado na thread da Sexta, com o quadro pronto. */ void quadro(SextaCena c); }

    private static Handler fio;
    private static SextaVida vida;
    private static Modelo modelo;
    private static boolean falhou;

    static synchronized Handler fio() {
        if (fio == null) { HandlerThread t = new HandlerThread("sexta", android.os.Process.THREAD_PRIORITY_DISPLAY); t.start(); fio = new Handler(t.getLooper()); }
        return fio;
    }
    /** Só na thread da Sexta. */
    static SextaVida vida(Context c) {
        if (vida == null) vida = SextaVida.carregar(c.getApplicationContext().getSharedPreferences("sexta", 0).getString("vida", null), System.currentTimeMillis());
        return vida;
    }
    private static void salvar(Context c) { if (vida != null) c.getSharedPreferences("sexta", 0).edit().putString("vida", vida.salvar()).apply(); }

    private static Modelo modelo(Context c) {
        if (modelo != null || falhou) return modelo;
        try {
            BitmapFactory.Options o = new BitmapFactory.Options(); o.inScaled = false; o.inPreferredConfig = Bitmap.Config.ARGB_8888;
            int[][] tex = new int[9][], cara = new int[8][]; int[] tw = new int[9]; int cw = 0;
            for (int i = 0; i < 9 + 8; i++) {
                Bitmap b; try (InputStream s = c.getAssets().open("sexta/" + (i < 9 ? "p" + i : "e" + (i - 9)) + ".png")) { b = BitmapFactory.decodeStream(s, null, o); }
                int[] px = new int[b.getWidth() * b.getHeight()]; b.getPixels(px, 0, b.getWidth(), 0, 0, b.getWidth(), b.getHeight());
                if (i < 9) { tex[i] = px; tw[i] = b.getWidth(); } else { cara[i - 9] = px; cw = b.getWidth(); }
                b.recycle();
            }
            ByteArrayOutputStream m = new ByteArrayOutputStream(320_000);
            try (InputStream s = c.getAssets().open("sexta/sexta.txt")) { byte[] q = new byte[16384]; int n; while ((n = s.read(q)) > 0) m.write(q, 0, n); }
            modelo = new Modelo(m.toString("UTF-8"), tex, tw, cara, cw);
        } catch (Exception | OutOfMemoryError e) { falhou = true; Log.e("sexta", "nao carregou", e); }
        return modelo;
    }

    private final Context ctx; private final boolean janela; private final Saida saida;
    private final SensorManager sm; private final KeyguardManager km; private final Calendar cal = Calendar.getInstance();
    private SextaCena cena; private boolean ligado, morto; private int larg, alt; private long ultimo, ultimoSave, ultimoTranco; private int trancos; private float ix, iy;
    private final Runnable passo = this::passo;

    private final BroadcastReceiver rec = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            String a = i.getAction(); if (a == null || morto) return;
            if (a.equals(Intent.ACTION_BATTERY_CHANGED)) bateria(i);
            else if (cena != null && a.equals(Intent.ACTION_USER_PRESENT)) { trava(); cena.desbloqueou(); }
            else if (cena != null && a.equals(Intent.ACTION_SCREEN_ON)) { trava(); cena.acendeuTela(); }
        }
    };

    SextaPalco(Context c, boolean janela, boolean ouveTela, Saida s) {
        ctx = c.getApplicationContext(); this.janela = janela; saida = s;
        sm = (SensorManager) ctx.getSystemService(Context.SENSOR_SERVICE); km = (KeyguardManager) ctx.getSystemService(Context.KEYGUARD_SERVICE);
        IntentFilter f = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        if (ouveTela) { f.addAction(Intent.ACTION_USER_PRESENT); f.addAction(Intent.ACTION_SCREEN_ON); }
        Intent i = ctx.registerReceiver(rec, f, null, fio()); if (i != null) fio().post(() -> bateria(i));
    }
    private void bateria(Intent i) {
        SextaVida v = vida(ctx); int n = i.getIntExtra(BatteryManager.EXTRA_LEVEL, 80), m = Math.max(1, i.getIntExtra(BatteryManager.EXTRA_SCALE, 100));
        long t = System.currentTimeMillis(); Calendar q = Calendar.getInstance(); v.passar(t, q.get(Calendar.HOUR_OF_DAY) + q.get(Calendar.MINUTE) / 60f); // fecha a conta antes de mudar a tomada
        v.bateria = n * 100 / m; v.carregando = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
    }
    private void trava() { if (cena != null) cena.bloqueado = !janela && km.isKeyguardLocked(); }

    void tamanho(int w, int h) {
        if (w <= 0 || h <= 0) return;
        fio().post(() -> {
            if (morto) return; larg = w; alt = h; Modelo m = modelo(ctx); if (m == null) return;
            int a = Math.max(200, Math.min(700, Math.round(SextaCena.LARG * h / (float) w)));
            if (cena == null || cena.alt != a) { cena = new SextaCena(m, vida(ctx), a, janela); trava(); }
            if (ligado) { fio.removeCallbacks(passo); passo(); }
        });
    }
    void ligar(boolean v) {
        fio().post(() -> {
            if (v == ligado || morto && v) return; ligado = v; fio.removeCallbacks(passo);
            if (v) { ultimo = 0; trava(); Sensor s = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER); if (s != null) sm.registerListener(this, s, SensorManager.SENSOR_DELAY_UI, fio); passo(); }
            else { sm.unregisterListener(this); salvar(ctx); }
        });
    }
    void fechar() {
        ligar(false); fio().post(() -> morto = true);
        try { ctx.unregisterReceiver(rec); } catch (IllegalArgumentException ignored) { }
    }
    /** Toque em pixels da tela/view. Com a tela travada não vale. */
    void toque(float x, float y) { fio().post(() -> { if (cena == null || larg <= 0) return; trava(); if (cena.bloqueado) return; cena.toque(x * SextaCena.LARG / larg, y * cena.alt / alt); salvar(ctx); }); }
    void faz(java.util.function.Consumer<SextaCena> f) { fio().post(() -> { if (cena != null) { f.accept(cena); salvar(ctx); } }); }

    private void passo() {
        if (!ligado || morto || cena == null) return;
        long m = SystemClock.uptimeMillis(), agora = System.currentTimeMillis(); float dt = ultimo == 0 ? .05f : Math.min(.2f, (m - ultimo) / 1000f); ultimo = m;
        cal.setTimeInMillis(agora); cena.incX = ix; cena.incY = iy;
        cena.quadro(dt, agora, cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60f); saida.quadro(cena);
        if (agora - ultimoSave > 30_000 || agora < ultimoSave) { ultimoSave = agora; salvar(ctx); }
        long gasto = SystemClock.uptimeMillis() - m; fio.postDelayed(passo, Math.max(12, (cena.dorme() ? 140 : 62) - gasto));
    }
    @Override public void onSensorChanged(SensorEvent e) {
        float x = e.values[0], y = e.values[1], z = e.values[2]; ix = Math.max(-1, Math.min(1, -x / 7f)); iy = Math.max(-1, Math.min(1, (y - 6.5f) / 9.8f));
        float f = (float) Math.sqrt(x * x + y * y + z * z); long t = SystemClock.uptimeMillis();
        if (f > 20) { if (t - ultimoTranco > 900) trancos = 0; if (t - ultimoTranco > 90) { ultimoTranco = t; if (++trancos >= 3) { trancos = 0; if (cena != null) cena.sacudiu(); } } }
    }
    @Override public void onAccuracyChanged(Sensor s, int a) { }
}
