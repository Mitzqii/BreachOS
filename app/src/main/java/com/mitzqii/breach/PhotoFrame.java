package com.mitzqii.breach;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;

import java.util.Locale;

/**
 * Porta-retrato do launcher: foto + camada colorida semitransparente + efeito animado
 * (GLITCH, CRT, GAME BOY ou LIMPO), dentro de uma moldura chanfrada no tema.
 */
final class PhotoFrame extends Widgets.Base {
    static final int FX_GLITCH = 0, FX_CRT = 1, FX_GB = 2, FX_CLEAN = 3;
    static final String[] FX_NAMES = {"GLITCH", "CRT", "GAME BOY", "LIMPO"};

    final int slot;
    private final String label;
    private Bitmap photo, gb;
    private int fx = FX_CRT;
    private int layerColor = Fx.PRI;
    private float opacity = 0.35f;
    private float burstUntil;

    private final Paint bmp = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint pixel = new Paint();          // sem filtro = pixel art nítido
    private final Paint redP = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint cyanP = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint tint = new Paint();
    private final Paint scan = new Paint();
    private final Paint vign = new Paint();
    private final Paint solid = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint frameP, frameThick, tabTxt, small, smallR, big;
    private final Path clip = new Path(), path = new Path();
    private final Rect src = new Rect();
    private final RectF dst = new RectF(), tmp = new RectF();
    private float l, t, r, b;

    PhotoFrame(Context c, int slot, String label) {
        super(c);
        this.slot = slot;
        this.label = label;
        ColorMatrix red = new ColorMatrix(new float[]{
                1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 0});
        ColorMatrix cyan = new ColorMatrix(new float[]{
                0, 0, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 1, 0});
        redP.setColorFilter(new ColorMatrixColorFilter(red));
        cyanP.setColorFilter(new ColorMatrixColorFilter(cyan));
        redP.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SCREEN));
        cyanP.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SCREEN));

        int period = Math.max(3, Math.round(3 * d));
        Bitmap sb = Bitmap.createBitmap(1, period, Bitmap.Config.ARGB_8888);
        sb.setPixel(0, 0, 0x66000000);
        sb.setPixel(0, 1, 0x33000000);
        scan.setShader(new BitmapShader(sb, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT));

        frameP = Widgets.stroke(Math.max(1, 1.5f * d), Fx.PRI);
        frameThick = Widgets.stroke(3 * d, Fx.PRI);
        tabTxt = Widgets.paint(Fx.MONO_B, 8.5f * sp, Fx.ON_PRI);
        small = Widgets.paint(Fx.MONO_B, 8 * sp, Fx.PRI);
        smallR = Widgets.paint(Fx.MONO_B, 8 * sp, Fx.SEC);
        smallR.setTextAlign(Paint.Align.RIGHT);
        big = Widgets.paint(Fx.MONO_B, 13 * sp, Fx.PRI);
        big.setTextAlign(Paint.Align.CENTER);
        setClickable(true);
        setHapticFeedbackEnabled(true);
        setContentDescription(label);
    }

    boolean hasPhoto() { return photo != null; }

    void setPhoto(Bitmap p) {
        photo = p;
        rebuildGb();
        invalidate();
    }

    void setStyle(int fx, int color, float opacity) {
        this.fx = fx;
        this.layerColor = color | 0xFF000000;
        this.opacity = opacity;
        rebuildGb();
        invalidate();
    }

    /** Um "tranco" de glitch (ao tocar). */
    void burst() {
        burstUntil = Anim.t() + 0.45f;
        invalidate();
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        l = 3 * d;
        t = 3 * d;
        r = w - 3 * d;
        b = h - 3 * d;
        Widgets.chamfer(clip, l, t, r, b, 12 * d);
        float rad = Math.max(w, h) * 0.72f;
        vign.setShader(new RadialGradient(w / 2f, h / 2f, rad,
                new int[]{0x00000000, 0x00000000, 0xAA000000}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        rebuildGb();
    }

    /** Recorte "center crop": pega o miolo da foto na proporção do quadro. */
    private boolean computeCrop() {
        if (photo == null || r <= l || b <= t) return false;
        float dw = r - l, dh = b - t;
        float scale = Math.max(dw / photo.getWidth(), dh / photo.getHeight());
        int sw = Math.round(dw / scale), sh = Math.round(dh / scale);
        int sx = (photo.getWidth() - sw) / 2, sy = (photo.getHeight() - sh) / 2;
        src.set(sx, sy, sx + sw, sy + sh);
        dst.set(l, t, r, b);
        return true;
    }

    /** Versão Game Boy: baixa resolução + 4 tons da cor da camada + pontilhado (dithering). */
    private void rebuildGb() {
        gb = null;
        if (fx != FX_GB || !computeCrop()) return;
        int gw = 120;
        int gh = Math.max(1, Math.round(gw * (b - t) / (r - l)));
        Bitmap cut = Bitmap.createBitmap(photo, src.left, src.top, src.width(), src.height());
        Bitmap small = Bitmap.createScaledBitmap(cut, gw, gh, true);
        int[] px = new int[gw * gh];
        small.getPixels(px, 0, gw, 0, 0, gw, gh);
        int c = layerColor;
        int[] pal = {
                Fx.mix(0xFF000000, c, 0.18f),
                Fx.mix(0xFF000000, c, 0.50f),
                Fx.mix(0xFF000000, c, 0.85f),
                Fx.mix(c, 0xFFFFFFFF, 0.45f)};
        int[] bayer = {0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5};
        for (int y = 0; y < gh; y++) {
            for (int x = 0; x < gw; x++) {
                int p = px[y * gw + x];
                float lum = (0.299f * Color.red(p) + 0.587f * Color.green(p) + 0.114f * Color.blue(p)) / 255f;
                float v = lum * 3f + (bayer[(y & 3) * 4 + (x & 3)] / 16f - 0.47f) * 0.9f;
                int lvl = Math.max(0, Math.min(3, Math.round(v)));
                px[y * gw + x] = pal[lvl];
            }
        }
        gb = Bitmap.createBitmap(px, gw, gh, Bitmap.Config.ARGB_8888);
    }

    @Override protected void onDraw(Canvas c) {
        final float w = getWidth(), h = getHeight(), time = Anim.t();
        final int fi = (int) (time * 15);
        boolean bursting = time < burstUntil;

        c.save();
        c.clipPath(clip);
        solid.setColor(Fx.BG);
        c.drawRect(l, t, r, b, solid);

        if (computeCrop()) {
            int a = Math.round(opacity * 255);
            boolean glitchy = bursting || (fx == FX_GLITCH && ((time % 3.1f) < 0.3f || Widgets.hash(fi) % 30 == 0));

            if (fx == FX_GB && gb != null) {
                c.drawBitmap(photo, src, dst, bmp);
                pixel.setAlpha(Math.max(40, a));
                c.drawBitmap(gb, null, dst, pixel);
                // grade de LCD
                solid.setColor(Fx.alpha(Fx.mix(0xFF000000, layerColor, 0.18f), 0x30));
                float cell = (r - l) / gb.getWidth();
                if (cell >= 2.5f) {
                    for (float x = l; x < r; x += cell) c.drawRect(x, t, x + 1, b, solid);
                    for (float y = t; y < b; y += cell) c.drawRect(l, y, r, y + 1, solid);
                }
            } else {
                float jitter = glitchy ? ((Widgets.hash(fi * 3) % 7) - 3) * d : 0;
                tmp.set(dst);
                tmp.offset(jitter, 0);
                c.drawBitmap(photo, src, tmp, bmp);
                if (fx == FX_CRT || glitchy) {
                    float off = (glitchy ? 4f : 1.5f) * d;
                    redP.setAlpha(glitchy ? 150 : 90);
                    cyanP.setAlpha(glitchy ? 150 : 90);
                    tmp.set(dst);
                    tmp.offset(off, 0);
                    c.drawBitmap(photo, src, tmp, redP);
                    tmp.offset(-2 * off, 0);
                    c.drawBitmap(photo, src, tmp, cyanP);
                }
                tint.setColor(layerColor);
                tint.setAlpha(a);
                c.drawRect(l, t, r, b, tint);
            }

            if (glitchy) drawSlices(c, fi);

            if (fx == FX_CRT) {
                c.drawRect(l, t, r, b, scan);
                // faixa clara rolando de cima pra baixo
                float span = b - t;
                float by = t + ((time * 0.22f) % 1.3f - 0.15f) * span;
                for (int i = 0; i < 6; i++) {
                    solid.setColor(Fx.alpha(0xFFFFFFFF, 14 - i * 2));
                    c.drawRect(l, by + i * 3 * d, r, by + (i + 1) * 3 * d, solid);
                }
                solid.setColor(Fx.alpha(0xFF000000, Widgets.hash(fi) % 16));
                c.drawRect(l, t, r, b, solid);
                c.drawRect(0, 0, w, h, vign);
            } else if (fx == FX_GLITCH) {
                solid.setColor(Fx.alpha(0xFF000000, 0x22));
                for (float y = t; y < b; y += 4 * d) c.drawRect(l, y, r, y + d, solid);
            }
        } else {
            drawNoSignal(c, fi, time);
        }
        c.restore();

        drawFrame(c, w, h, time);
    }

    private void drawSlices(Canvas c, int fi) {
        int n = 3 + Widgets.hash(fi * 5) % 4;
        for (int k = 0; k < n; k++) {
            int hv = Widgets.hash(fi * 31 + k * 7);
            float y = t + (hv % 1000) / 1000f * (b - t);
            float hh = 2 * d + (hv >> 10) % 14 * d;
            float dx = (((hv >> 4) % 2000) / 1000f - 1f) * 20 * d;
            c.save();
            c.clipRect(l, y, r, y + hh);
            tmp.set(dst);
            tmp.offset(dx, 0);
            c.drawBitmap(photo, src, tmp, bmp);
            tint.setColor(k % 2 == 0 ? Fx.SEC : layerColor);
            tint.setAlpha(110);
            c.drawRect(l, y, r, y + hh, tint);
            c.restore();
        }
        int blocks = 2 + Widgets.hash(fi * 13) % 3;
        for (int k = 0; k < blocks; k++) {
            int hv = Widgets.hash(fi * 97 + k * 11);
            float bx = l + (hv % 1000) / 1000f * (r - l);
            float by = t + ((hv >> 10) % 1000) / 1000f * (b - t);
            solid.setColor(Fx.alpha(k % 2 == 0 ? Fx.PRI : Fx.ALERT, 170));
            c.drawRect(bx, by, bx + (6 + hv % 30) * d, by + (2 + (hv >> 5) % 5) * d, solid);
        }
    }

    /** Sem foto: estática de TV + convite pra tocar. */
    private void drawNoSignal(Canvas c, int fi, float time) {
        float cw = 6 * d;
        int i = 0;
        for (float y = t; y < b; y += cw) {
            for (float x = l; x < r; x += cw, i++) {
                int hv = Widgets.hash(fi * 7919 + i);
                int g = hv % 90;
                solid.setColor(Color.argb(255, g / 3, g / 3, g / 3));
                c.drawRect(x, y, x + cw, y + cw, solid);
            }
        }
        float cx = (l + r) / 2f, cy = (t + b) / 2f;
        if (((int) (time * 2)) % 2 == 0) c.drawText("NO SIGNAL", cx, cy, big);
        small.setTextAlign(Paint.Align.CENTER);
        small.setColor(Fx.SEC);
        c.drawText("toque pra carregar", cx, cy + 14 * d, small);
        small.setTextAlign(Paint.Align.LEFT);
        small.setColor(Fx.PRI);
    }

    private void drawFrame(Canvas c, float w, float h, float time) {
        c.drawPath(clip, frameP);
        // cantoneiras grossas
        float k = 18 * d;
        path.reset();
        path.moveTo(l - d, t + k);
        path.lineTo(l - d, t - d);
        path.lineTo(l + k, t - d);
        c.drawPath(path, frameThick);
        path.reset();
        path.moveTo(r + d, b - k);
        path.lineTo(r + d, b + d);
        path.lineTo(r - k, b + d);
        c.drawPath(path, frameThick);

        // aba com o nome
        float tw = tabTxt.measureText(label) + 14 * d;
        float th = 14 * d;
        Widgets.chamfer(path, l, t, l + tw, t + th, 5 * d);
        solid.setColor(Fx.PRI);
        c.drawPath(path, solid);
        c.drawText(label, l + 6 * d, t + th - 4 * d, tabTxt);

        // tag do efeito
        if (photo != null) {
            c.drawText("[" + FX_NAMES[fx] + "]", r - 14 * d, t + 11 * d, smallR);
        }

        // REC piscando + timecode
        long ms = android.os.SystemClock.uptimeMillis() / 40;
        String tc = String.format(Locale.US, "%02d:%02d:%02d", (ms / 1500) % 60, (ms / 25) % 60, ms % 25);
        float bw = small.measureText("REC " + tc) + 18 * d;
        float bx = r - bw - 4 * d, by = b - 15 * d;
        solid.setColor(Fx.alpha(Fx.BG, 0xB0));
        c.drawRect(bx, by, r - 4 * d, b - 3 * d, solid);
        if (((int) (time * 1.6f)) % 2 == 0) {
            solid.setColor(Fx.ALERT);
            c.drawCircle(bx + 6 * d, by + 6 * d, 2.6f * d, solid);
        }
        c.drawText("REC " + tc, bx + 12 * d, b - 6 * d, small);
    }
}
