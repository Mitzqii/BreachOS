package com.mitzqii.breach;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Um único "coração" de 30 fps pra todos os elementos animados.
 * Só bate enquanto a tela inicial está visível; com o app em segundo plano, custo zero.
 */
final class Anim {
    private Anim() {}

    static boolean enabled = true;
    private static boolean running;
    private static final Handler H = new Handler(Looper.getMainLooper());
    private static final List<WeakReference<View>> VIEWS = new ArrayList<>();

    private static final Runnable TICK = new Runnable() {
        @Override public void run() {
            if (!running) return;
            Iterator<WeakReference<View>> it = VIEWS.iterator();
            while (it.hasNext()) {
                View v = it.next().get();
                if (v == null) it.remove();
                else if (v.isShown()) v.invalidate();
            }
            H.postDelayed(this, ritmo());
        }
    };

    // ── economia: 30 fps só enquanto você mexe; parado, o coração desacelera
    static boolean eco = true;
    /** Bateria baixa ou modo de economia do celular. */
    static boolean pouca;
    private static long toque;

    private static long ritmo() {
        if (warping() || !eco && !pouca) return 33;
        long parado = SystemClock.uptimeMillis() - toque;
        if (pouca) return parado < 1500 ? 50 : 250;
        return parado < 5000 ? 33 : parado < 15000 ? 80 : 250;
    }

    /** Alguém encostou na tela: volta a bater rápido na hora. */
    static void acorda() {
        long antes = toque;
        toque = SystemClock.uptimeMillis();
        if (running && toque - antes > 1400) {
            H.removeCallbacks(TICK);
            H.post(TICK);
        }
    }

    static void register(View v) {
        Iterator<WeakReference<View>> it = VIEWS.iterator();
        while (it.hasNext()) if (it.next().get() == null) it.remove();
        VIEWS.add(new WeakReference<>(v));
    }

    static void start() {
        if (!enabled) {
            stop();
            kick();
            return;
        }
        if (running) return;
        running = true;
        toque = SystemClock.uptimeMillis();
        H.post(TICK);
    }

    static void stop() {
        running = false;
        H.removeCallbacks(TICK);
    }

    /** Redesenha uma vez (usado quando a animação está desligada). */
    static void kick() {
        for (WeakReference<View> r : VIEWS) {
            View v = r.get();
            if (v != null) v.invalidate();
        }
    }

    // relógio "elástico": normalmente anda 1:1, no Sandevistan anda bem devagar
    private static double acc = SystemClock.uptimeMillis();
    private static long last = SystemClock.uptimeMillis();
    private static float scale = 1f;
    private static long warpUntil;

    /** Desacelera todas as animações por um tempo (efeito Sandevistan). */
    static void warp(float s, long ms) {
        t();
        scale = s;
        warpUntil = SystemClock.uptimeMillis() + ms;
    }

    static boolean warping() { return SystemClock.uptimeMillis() < warpUntil; }

    /** 0..1 de quanto falta pro fim do efeito (1 = começando). */
    static float warpLeft(long totalMs) {
        long left = warpUntil - SystemClock.uptimeMillis();
        return left <= 0 ? 0f : Math.min(1f, left / (float) totalMs);
    }

    /** Tempo em segundos pras animações. */
    static float t() {
        long now = SystemClock.uptimeMillis();
        if (now >= warpUntil) scale = 1f;
        acc += (now - last) * scale;
        last = now;
        return (float) ((acc % 10_000_000d) / 1000d);
    }
}
