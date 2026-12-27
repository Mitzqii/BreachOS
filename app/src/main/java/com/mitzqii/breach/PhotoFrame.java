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
import android.os.SystemClock;

import java.util.Locale;

/**
 * Porta-retrato do launcher: foto (com enquadramento/zoom) + camada colorida semitransparente
 * + efeito animado, dentro de uma moldura chanfrada no tema.
 */
final class PhotoFrame extends Widgets.Base {
    static final int FX_GLITCH = 0, FX_CRT = 1, FX_GB = 2, FX_CLEAN = 3,
            FX_VHS = 4, FX_HOLO = 5, FX_THERMAL = 6, FX_MATRIX = 7, FX_SCANNER = 8;
    static final String[] FX_NAMES = {"GLITCH", "CRT", "GAME BOY", "LIMPO",
            "VHS", "HOLOGRAMA", "TÉRMICA", "MATRIX", "SCANNER"};
    static final int MOTION_NONE = 0, MOTION_KENBURNS = 1, MOTION_BREATHE = 2;
    static final String[] MOTION_NAMES = {"PARADA", "KEN BURNS", "RESPIRAR"};

    final int slot;
    private final String label;
    private Bitmap photo, proc;
    private int fx = FX_CRT;
    private int layerColor = Fx.PRI;
    private float opacity = 0.35f;
    private float zoom = 1f, panX = 0.5f, panY = 0.5f;
    private int motion = MOTION_NONE;
    private float burstUntil;

    private final Paint bmp = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint pixel = new Paint();          // sem filtro = pixel art nítido
    private final Paint redP = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint cyanP = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint holoP = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint tint = new Paint();
    private final Paint scan = new Paint();
    private final Paint vign = new Paint();
    private final Paint solid = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint frameP, frameThick, tabTxt, small, smallR, big, glyph, lineP;
    private final Path clip = new Path(), path = new Path();
    private final Rect src = new Rect();
    private final RectF dst = new RectF(), tmp = new RectF();
    private float l, t, r, b;
    private int holoColorFor = 0;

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
        lineP = Widgets.stroke(Math.max(1, d), Fx.PRI);
        tabTxt = Widgets.paint(Fx.MONO_B, 8.5f * sp, Fx.ON_PRI);
        small = Widgets.paint(Fx.MONO_B, 8 * sp, Fx.PRI);
        smallR = Widgets.paint(Fx.MONO_B, 8 * sp, Fx.SEC);
        smallR.setTextAlign(Paint.Align.RIGHT);
        big = Widgets.paint(Fx.MONO_B, 13 * sp, Fx.PRI);
        big.setTextAlign(Paint.Align.CENTER);
        glyph = Widgets.paint(Fx.MONO_B, 10 * sp, Fx.PRI);
        glyph.setTextAlign(Paint.Align.CENTER);
        setClickable(true);
        setHapticFeedbackEnabled(true);
        setContentDescription(label);
    }

    boolean hasPhoto() { return photo != null; }

    Bitmap getPhoto() { return photo; }

    float getZoom() { return zoom; }
    float getPanX() { return panX; }
    float getPanY() { return panY; }

    void setPhoto(Bitmap p) {
        photo = p;
        rebuildProc();
        invalidate();
    }

    void setStyle(int fx, int color, float opacity) {
        boolean need = fx != this.fx || (color | 0xFF000000) != layerColor;
        this.fx = fx;
        this.layerColor = color | 0xFF000000;
        this.opacity = opacity;
        if (need) rebuildProc();
        invalidate();
    }

    void setCrop(float zoom, float px, float py) {
        this.zoom = Math.max(1f, Math.min(6f, zoom));
        this.panX = px;
        this.panY = py;
        rebuildProc();
        invalidate();
    }

    void setMotion(int m) {
        motion = m;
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
        rebuildProc();
    }

    /**
     * Recorte da foto que aparece num quadro dw x dh: "center crop" com zoom e ponto central (px, py)
     * em fração da foto. Devolve o centro já corrigido pra o recorte não sair da foto.
     */
    static float[] crop(int bw, int bh, float dw, float dh, float zoom, float px, float py, Rect out) {
        float scale = Math.max(dw / bw, dh / bh) * Math.max(1f, zoom);
        float sw = Math.min(bw, dw / scale), sh = Math.min(bh, dh / scale);
        float cx = Math.max(sw / 2f, Math.min(bw - sw / 2f, px * bw));
        float cy = Math.max(sh / 2f, Math.min(bh - sh / 2f, py * bh));
        out.set(Math.round(cx - sw / 2f), Math.round(cy - sh / 2f), Math.round(cx + sw / 2f), Math.round(cy + sh / 2f));
        return new float[]{cx / bw, cy / bh};
    }

    private boolean computeCrop(float time) {
        if (photo == null || r <= l || b <= t) return false;
        float z = zoom, px = panX, py = panY;
        if (motion == MOTION_KENBURNS) {
            float k = 0.5f + 0.5f * (float) Math.sin(time * 0.12f);
            z *= 1f + 0.12f * k;
            px += 0.04f * (float) Math.sin(time * 0.07f);
            py += 0.03f * (float) Math.cos(time * 0.09f);
        } else if (motion == MOTION_BREATHE) {
            z *= 1.02f + 0.02f * (float) Math.sin(time * 0.9f);
        }
        crop(photo.getWidth(), photo.getHeight(), r - l, b - t, z, px, py, src);
        dst.set(l, t, r, b);
        return true;
    }

    /** Efeitos pré-processados (calculados uma vez): GAME BOY e TÉRMICA. */
    private void rebuildProc() {
        proc = null;
        if ((fx != FX_GB && fx != FX_THERMAL) || photo == null || r <= l || b <= t) return;
        crop(photo.getWidth(), photo.getHeight(), r - l, b - t, zoom, panX, panY, src);
        int gw = fx == FX_GB ? 120 : 200;
        int gh = Math.max(1, Math.round(gw * (b - t) / (r - l)));
        Bitmap cut = Bitmap.createBitmap(photo, src.left, src.top, Math.max(1, src.width()), Math.max(1, src.height()));
        Bitmap smallB = Bitmap.createScaledBitmap(cut, gw, gh, true);
        int[] px = new int[gw * gh];
        smallB.getPixels(px, 0, gw, 0, 0, gw, gh);
        if (fx == FX_GB) {
            int c = layerColor;
            int[] pal = {Fx.mix(0xFF000000, c, 0.18f), Fx.mix(0xFF000000, c, 0.50f),
                    Fx.mix(0xFF000000, c, 0.85f), Fx.mix(c, 0xFFFFFFFF, 0.45f)};
            int[] bayer = {0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5};
            for (int y = 0; y < gh; y++) {
                for (int x = 0; x < gw; x++) {
                    float lum = luma(px[y * gw + x]);
                    float v = lum * 3f + (bayer[(y & 3) * 4 + (x & 3)] / 16f - 0.47f) * 0.9f;
                    px[y * gw + x] = pal[Math.max(0, Math.min(3, Math.round(v)))];
                }
            }
        } else {
            // câmera térmica: escuro = azul frio, claro = amarelo quente
            int[] stops = {0xFF000428, 0xFF2C0F6E, 0xFF7B1F8C, 0xFFD3365F, 0xFFFB8B3C, 0xFFFFF4A3};
            for (int i = 0; i < px.length; i++) {
                float v = luma(px[i]) * (stops.length - 1);
                int k = Math.min(stops.length - 2, (int) v);
                px[i] = Fx.mix(stops[k], stops[k + 1], v - k);
            }
        }
        proc = Bitmap.createBitmap(px, gw, gh, Bitmap.Config.ARGB_8888);
    }

    private static float luma(int p) {
        return (0.299f * Color.red(p) + 0.587f * Color.green(p) + 0.114f * Color.blue(p)) / 255f;
    }

    @Override protected void onDraw(Canvas c) {
        final float w = getWidth(), h = getHeight(), time = Anim.t();
        final int fi = (int) (time * 15);
        boolean bursting = time < burstUntil;

        c.save();
        c.clipPath(clip);
        solid.setColor(Fx.BG);
        c.drawRect(l, t, r, b, solid);

        if (computeCrop(time)) {
            int a = Math.round(opacity * 255);
            boolean glitchy = bursting || (fx == FX_GLITCH && ((time % 3.1f) < 0.3f || Widgets.hash(fi) % 30 == 0));

            switch (fx) {
                case FX_GB: drawGb(c, a); break;
                case FX_THERMAL: drawThermal(c, a, time); break;
                case FX_HOLO: drawHolo(c, a, time, fi); break;
                case FX_VHS: drawVhs(c, a, time, fi); break;
                default: drawBase(c, a, glitchy, fi); break;
            }

            if (glitchy) drawSlices(c, fi);

            if (fx == FX_CRT) {
                c.drawRect(l, t, r, b, scan);
                rollingBand(c, time, 14);
                solid.setColor(Fx.alpha(0xFF000000, Widgets.hash(fi) % 16));
                c.drawRect(l, t, r, b, solid);
                c.drawRect(0, 0, w, h, vign);
            } else if (fx == FX_GLITCH) {
                solid.setColor(Fx.alpha(0xFF000000, 0x22));
                for (float y = t; y < b; y += 4 * d) c.drawRect(l, y, r, y + d, solid);
            } else if (fx == FX_MATRIX) {
                drawMatrix(c, time);
            } else if (fx == FX_SCANNER) {
                drawScanner(c, time);
            }
        } else {
            drawNoSignal(c, fi, time);
        }
        c.restore();

        drawFrame(c, w, h, time);
    }

    // ───────────── efeitos

    private void drawBase(Canvas c, int a, boolean glitchy, int fi) {
        float jitter = glitchy ? ((Widgets.hash(fi * 3) % 7) - 3) * d : 0;
        tmp.set(dst);
        tmp.offset(jitter, 0);
        c.drawBitmap(photo, src, tmp, bmp);
        if (fx == FX_CRT || glitchy) fringe(c, glitchy ? 4f : 1.5f, glitchy ? 150 : 90);
        if (fx == FX_MATRIX || fx == FX_SCANNER) {
            solid.setColor(Fx.alpha(0xFF000000, 0x66));
            c.drawRect(l, t, r, b, solid);
        }
        tint.setColor(layerColor);
        tint.setAlpha(a);
        c.drawRect(l, t, r, b, tint);
    }

    private void fringe(Canvas c, float offDp, int alpha) {
        float off = offDp * d;
        redP.setAlpha(alpha);
        cyanP.setAlpha(alpha);
        tmp.set(dst);
        tmp.offset(off, 0);
        c.drawBitmap(photo, src, tmp, redP);
        tmp.offset(-2 * off, 0);
        c.drawBitmap(photo, src, tmp, cyanP);
    }

    private void rollingBand(Canvas c, float time, int maxA) {
        float span = b - t;
        float by = t + ((time * 0.22f) % 1.3f - 0.15f) * span;
        for (int i = 0; i < 6; i++) {
            solid.setColor(Fx.alpha(0xFFFFFFFF, Math.max(0, maxA - i * 2)));
            c.drawRect(l, by + i * 3 * d, r, by + (i + 1) * 3 * d, solid);
        }
    }

    private void drawGb(Canvas c, int a) {
        c.drawBitmap(photo, src, dst, bmp);
        if (proc == null) return;
        pixel.setAlpha(Math.max(40, a));
        c.drawBitmap(proc, null, dst, pixel);
        solid.setColor(Fx.alpha(Fx.mix(0xFF000000, layerColor, 0.18f), 0x30));
        float cell = (r - l) / proc.getWidth();
        if (cell >= 2.5f) {
            for (float x = l; x < r; x += cell) c.drawRect(x, t, x + 1, b, solid);
            for (float y = t; y < b; y += cell) c.drawRect(l, y, r, y + 1, solid);
        }
    }

    private void drawThermal(Canvas c, int a, float time) {
        c.drawBitmap(photo, src, dst, bmp);
        if (proc != null) {
            pixel.setAlpha(Math.max(60, a));
            pixel.setFilterBitmap(true);
            c.drawBitmap(proc, null, dst, pixel);
            pixel.setFilterBitmap(false);
        }
        // leitura de temperatura que "procura" um ponto quente
        float cx = l + (r - l) * (0.5f + 0.3f * (float) Math.sin(time * 0.5f));
        float cy = t + (b - t) * (0.5f + 0.25f * (float) Math.cos(time * 0.37f));
        lineP.setColor(0xFFFFFFFF);
        c.drawLine(cx - 8 * d, cy, cx + 8 * d, cy, lineP);
        c.drawLine(cx, cy - 8 * d, cx, cy + 8 * d, lineP);
        small.setColor(0xFFFFFFFF);
        c.drawText(String.format(Locale.US, "%.1f°C", 34.2f + 2.4f * (float) Math.sin(time * 1.3f)), cx + 6 * d, cy - 6 * d, small);
        small.setColor(Fx.PRI);
        // escala de cor no canto
        float sx = r - 8 * d, sy0 = t + 22 * d, sy1 = b - 22 * d;
        int[] stops = {0xFFFFF4A3, 0xFFFB8B3C, 0xFFD3365F, 0xFF7B1F8C, 0xFF2C0F6E, 0xFF000428};
        float seg = (sy1 - sy0) / stops.length;
        for (int i = 0; i < stops.length; i++) {
            solid.setColor(stops[i]);
            c.drawRect(sx, sy0 + i * seg, sx + 4 * d, sy0 + (i + 1) * seg, solid);
        }
    }

    private void drawHolo(Canvas c, int a, float time, int fi) {
        // foto em monocromático da cor da camada, tremulando e "pulando" de leve
        if (holoColorFor != layerColor) {
            holoColorFor = layerColor;
            ColorMatrix m = new ColorMatrix();
            m.setSaturation(0);
            ColorMatrix tm = new ColorMatrix();
            tm.setScale(Color.red(layerColor) / 255f * 1.4f, Color.green(layerColor) / 255f * 1.4f,
                    Color.blue(layerColor) / 255f * 1.4f, 1f);
            m.postConcat(tm);
            holoP.setColorFilter(new ColorMatrixColorFilter(m));
        }
        holoP.setAlpha(200 + Widgets.hash(fi) % 56);
        float jy = (Widgets.hash(fi * 7) % 23 == 0) ? 3 * d : 0;
        tmp.set(dst);
        tmp.offset(0, jy);
        c.drawBitmap(photo, src, tmp, holoP);
        tint.setColor(layerColor);
        tint.setAlpha(a / 3);
        c.drawRect(l, t, r, b, tint);
        float off = (time * 18 * d) % (4 * d);
        solid.setColor(Fx.alpha(layerColor, 0x30));
        for (float y = t - 4 * d + off; y < b; y += 4 * d) c.drawRect(l, y, r, y + 1.2f * d, solid);
        float sy = t + ((time * 0.35f) % 1.2f) * (b - t);
        solid.setColor(Fx.alpha(0xFFFFFFFF, 0x30));
        c.drawRect(l, sy, r, sy + 2 * d, solid);
        solid.setColor(Fx.alpha(layerColor, 0x18));
        c.drawRect(l, sy - 10 * d, r, sy, solid);
    }

    private void drawVhs(Canvas c, int a, float time, int fi) {
        c.drawBitmap(photo, src, dst, bmp);
        fringe(c, 2.5f, 110);
        tint.setColor(layerColor);
        tint.setAlpha(a);
        c.drawRect(l, t, r, b, tint);
        // faixa de "tracking" ruim subindo devagar
        float band = b - ((time * 0.08f) % 1.2f) * (b - t + 40 * d);
        for (int i = 0; i < 5; i++) {
            float y = band + i * 4 * d;
            if (y < t || y > b) continue;
            float dx = (float) Math.sin(time * 12 + i) * 6 * d;
            c.save();
            c.clipRect(l, y, r, y + 4 * d);
            tmp.set(dst);
            tmp.offset(dx, 0);
            c.drawBitmap(photo, src, tmp, bmp);
            c.restore();
        }
        for (int k = 0; k < 6; k++) {
            int hv = Widgets.hash(fi * 41 + k);
            float y = t + (hv % 1000) / 1000f * (b - t);
            float x0 = l + ((hv >> 10) % 1000) / 1000f * (r - l);
            solid.setColor(Fx.alpha(0xFFFFFFFF, 60 + hv % 120));
            c.drawRect(x0, y, Math.min(r, x0 + (10 + hv % 60) * d), y + 1, solid);
        }
        c.drawRect(l, t, r, b, scan);
        small.setColor(0xFFFFFFFF);
        c.drawText("▶ PLAY  SP", l + 8 * d, b - 6 * d, small);
        small.setColor(Fx.PRI);
    }

    private void drawMatrix(Canvas c, float time) {
        String chars = "01アイウエオカキクケコｦｱｳｴｵ0123456789ABCDEF";
        float colW = 11 * d, rowH = 12 * d;
        int cols = (int) ((r - l) / colW) + 1;
        for (int ci = 0; ci < cols; ci++) {
            int hv = Widgets.hash(ci * 977 + slot * 13);
            float speed = 3f + (hv % 50) / 10f;
            float head = ((time * speed + (hv % 100)) % ((b - t) / rowH + 12)) * rowH + t;
            float x = l + ci * colW + colW / 2f;
            for (int k = 0; k < 9; k++) {
                float y = head - k * rowH;
                if (y < t || y > b + rowH) continue;
                int g = Widgets.hash(ci * 131 + (int) (y / rowH) * 17 + (k == 0 ? (int) (time * 4) : 0));
                glyph.setColor(k == 0 ? 0xFFFFFFFF : layerColor);
                glyph.setAlpha(k == 0 ? 255 : Math.max(30, 220 - k * 24));
                c.drawText(String.valueOf(chars.charAt(g % chars.length())), x, y, glyph);
            }
        }
    }

    private void drawScanner(Canvas c, float time) {
        solid.setColor(Fx.alpha(layerColor, 0x40));
        for (float y = t + 6 * d; y < b; y += 12 * d)
            for (float x = l + 6 * d; x < r; x += 12 * d) c.drawRect(x, y, x + 1.5f * d, y + 1.5f * d, solid);
        float sy = t + (0.5f + 0.5f * (float) Math.sin(time * 1.1f)) * (b - t);
        solid.setColor(Fx.alpha(layerColor, 0x22));
        c.drawRect(l, sy - 14 * d, r, sy, solid);
        solid.setColor(layerColor);
        c.drawRect(l, sy, r, sy + 1.5f * d, solid);
        int step = (int) (time / 2.2f);
        int hv = Widgets.hash(step * 31 + slot);
        float tx = l + (0.25f + (hv % 50) / 100f) * (r - l);
        float ty = t + (0.25f + ((hv >> 8) % 50) / 100f) * (b - t);
        float s = 18 * d * (1f + 0.15f * (float) Math.sin(time * 6));
        lineP.setColor(Fx.ALERT);
        lineP.setStrokeWidth(2 * d);
        float k = 6 * d;
        c.drawLine(tx - s, ty - s, tx - s + k, ty - s, lineP); c.drawLine(tx - s, ty - s, tx - s, ty - s + k, lineP);
        c.drawLine(tx + s, ty - s, tx + s - k, ty - s, lineP); c.drawLine(tx + s, ty - s, tx + s, ty - s + k, lineP);
        c.drawLine(tx - s, ty + s, tx - s + k, ty + s, lineP); c.drawLine(tx - s, ty + s, tx - s, ty + s - k, lineP);
        c.drawLine(tx + s, ty + s, tx + s - k, ty + s, lineP); c.drawLine(tx + s, ty + s, tx + s, ty + s - k, lineP);
        lineP.setStrokeWidth(Math.max(1, d));
        float lock = Math.min(1f, (time % 2.2f) / 1.4f);
        small.setColor(Fx.ALERT);
        c.drawText(lock >= 1f ? "TARGET LOCKED" : String.format(Locale.US, "LOCK %d%%", Math.round(lock * 100)),
                tx - s, ty + s + 11 * d, small);
        small.setColor(Fx.PRI);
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

        float tw = tabTxt.measureText(label) + 14 * d;
        float th = 14 * d;
        Widgets.chamfer(path, l, t, l + tw, t + th, 5 * d);
        solid.setColor(Fx.PRI);
        c.drawPath(path, solid);
        c.drawText(label, l + 6 * d, t + th - 4 * d, tabTxt);

        if (photo != null) c.drawText("[" + FX_NAMES[fx] + "]", r - 14 * d, t + 11 * d, smallR);

        long ms = SystemClock.uptimeMillis() / 40;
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
