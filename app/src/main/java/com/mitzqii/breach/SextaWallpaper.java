package com.mitzqii.breach;

import android.app.WallpaperColors;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.service.wallpaper.WallpaperService;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.ViewConfiguration;

/** A Sexta em tela cheia, como papel de parede animado (bloqueio e tela inicial). */
public final class SextaWallpaper extends WallpaperService {
    @Override public Engine onCreateEngine() { return new Motor(); }

    private final class Motor extends Engine {
        private SextaPalco palco; private Bitmap bmp; private final Rect dst = new Rect(); private final Paint p = new Paint();
        private final Object trinco = new Object(); private boolean viva; private float dx, dy;

        @Override public void onCreate(SurfaceHolder h) { super.onCreate(h); setTouchEventsEnabled(true); p.setFilterBitmap(false); palco = new SextaPalco(SextaWallpaper.this, false, !isPreview(), this::pinta); }
        @Override public void onSurfaceChanged(SurfaceHolder h, int f, int w, int a) { super.onSurfaceChanged(h, f, w, a); synchronized (trinco) { viva = true; dst.set(0, 0, w, a); } palco.tamanho(w, a); }
        @Override public void onVisibilityChanged(boolean v) { palco.ligar(v); }
        @Override public void onSurfaceDestroyed(SurfaceHolder h) { synchronized (trinco) { viva = false; } palco.ligar(false); super.onSurfaceDestroyed(h); }
        @Override public void onDestroy() { palco.fechar(); super.onDestroy(); }
        @Override public void onTouchEvent(MotionEvent e) {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) { dx = e.getX(); dy = e.getY(); }
            else if (e.getActionMasked() == MotionEvent.ACTION_UP) { int s = ViewConfiguration.get(SextaWallpaper.this).getScaledTouchSlop(); if (Math.abs(e.getX() - dx) < s && Math.abs(e.getY() - dy) < s && e.getEventTime() - e.getDownTime() < 350) palco.toque(e.getX(), e.getY()); }
        }
        @Override public WallpaperColors onComputeColors() { return new WallpaperColors(Color.valueOf(0xFF140D33), Color.valueOf(0xFF7A2C86), Color.valueOf(0xFFFF4FB8)); }

        private void pinta(SextaCena c) {
            synchronized (trinco) {
                if (!viva) return;
                if (bmp == null || bmp.getHeight() != c.alt) bmp = Bitmap.createBitmap(SextaCena.LARG, c.alt, Bitmap.Config.ARGB_8888);
                bmp.setPixels(c.t.px, 0, SextaCena.LARG, 0, 0, SextaCena.LARG, c.alt);
                SurfaceHolder h = getSurfaceHolder(); Canvas k = null;
                try { k = h.lockHardwareCanvas(); if (k != null) k.drawBitmap(bmp, null, dst, p); }
                catch (IllegalStateException | IllegalArgumentException ignored) { }
                finally { if (k != null) try { h.unlockCanvasAndPost(k); } catch (IllegalStateException | IllegalArgumentException ignored) { } }
            }
        }
    }
}
