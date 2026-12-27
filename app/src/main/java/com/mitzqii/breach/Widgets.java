package com.mitzqii.breach;

import android.app.ActivityManager;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;

import java.util.Locale;

/** Todos os elementos animados da tela inicial. Cada um é um View desenhado na mão. */
final class Widgets {
    private Widgets() {}

    static int hash(int x) {
        x ^= x << 13;
        x ^= x >>> 17;
        x ^= x << 5;
        return x & 0x7FFFFFFF;
    }

    static String bin8(int v) {
        char[] ch = new char[8];
        for (int i = 0; i < 8; i++) ch[i] = ((v >> (7 - i)) & 1) == 1 ? '1' : '0';
        return new String(ch);
    }

    static Paint paint(Typeface tf, float px, int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        p.setTypeface(tf);
        p.setTextSize(px);
        p.setColor(color);
        return p;
    }

    static Paint stroke(float w, int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(w);
        p.setColor(color);
        return p;
    }

    static Paint fill(int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        return p;
    }

    /** Caminho chanfrado: corta canto superior direito e inferior esquerdo. */
    static void chamfer(Path p, float l, float t, float r, float b, float cut) {
        p.reset();
        p.moveTo(l, t);
        p.lineTo(r - cut, t);
        p.lineTo(r, t + cut);
        p.lineTo(r, b);
        p.lineTo(l + cut, b);
        p.lineTo(l, b - cut);
        p.close();
    }

    /** Código de barras que vai se embaralhando aos poucos. */
    static void barcode(Canvas c, float l, float t, float r, float b, float unit, Paint p, float time, int seed) {
        float x = l;
        int i = 0;
        while (x < r) {
            int h = hash(seed + i * 7919 + (int) (time * 3f + i * 0.37f) * 131);
            float bw = unit * (1 + h % 3);
            float gap = unit * (1 + (h >> 4) % 2);
            if ((h >> 8) % 7 != 0) c.drawRect(x, t, Math.min(r, x + bw), b, p);
            x += bw + gap;
            i++;
        }
    }

    abstract static class Base extends View {
        final float d, sp;

        Base(Context c) {
            super(c);
            d = c.getResources().getDisplayMetrics().density;
            sp = c.getResources().getDisplayMetrics().scaledDensity;
            Anim.register(this);
        }
    }

    // ─────────────────────────────────────────── faixa de bússola rolando

    static final class CompassStrip extends Base {
        private static final String[] PAT = {
                "N", "·", "·", "▮", "·", "·", "NE", "·", "·", "▮", "·", "·",
                "E", "·", "·", "▮", "·", "·", "SE", "·", "·", "▮", "·", "·",
                "S", "·", "·", "▮", "·", "·", "SW", "·", "·", "▮", "·", "·",
                "W", "·", "·", "▮", "·", "·", "NW", "·", "·", "▮", "·", "·"};
        private final Paint txt, dot, ln;
        private final Path tri = new Path();

        CompassStrip(Context c) {
            super(c);
            txt = paint(Fx.MONO_B, 11 * sp, Fx.PRI);
            txt.setTextAlign(Paint.Align.CENTER);
            dot = fill(Fx.PRI_DIM);
            ln = stroke(Math.max(1, d), Fx.PRI);
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), cy = h / 2f;
            float br = 6 * d;
            // colchetes
            c.drawLine(1, 3 * d, 1, h - 3 * d, ln);
            c.drawLine(1, 3 * d, br, 3 * d, ln);
            c.drawLine(1, h - 3 * d, br, h - 3 * d, ln);
            c.drawLine(w - 1, 3 * d, w - 1, h - 3 * d, ln);
            c.drawLine(w - 1, 3 * d, w - br, 3 * d, ln);
            c.drawLine(w - 1, h - 3 * d, w - br, h - 3 * d, ln);

            c.save();
            c.clipRect(br + 2 * d, 0, w - br - 2 * d, h);
            float step = 11 * d;
            float off = Anim.t() * 9 * d;
            int k0 = (int) Math.floor(off / step) - 1;
            int n = (int) (w / step) + 3;
            float mid = w / 2f;
            for (int k = k0; k < k0 + n; k++) {
                String s = PAT[Math.floorMod(k, PAT.length)];
                float x = k * step - off + step;
                float fade = 1f - Math.min(1f, Math.abs(x - mid) / (mid * 1.05f));
                int alpha = (int) (60 + 195 * fade);
                if (s.equals("·")) {
                    dot.setAlpha(alpha);
                    c.drawCircle(x, cy, 1.3f * d, dot);
                } else if (s.equals("▮")) {
                    dot.setAlpha(alpha);
                    c.drawRect(x - d, cy - 4 * d, x + d, cy + 4 * d, dot);
                } else {
                    txt.setAlpha(alpha);
                    c.drawText(s, x, cy + 4 * d, txt);
                }
            }
            c.restore();
            // marcador central
            tri.reset();
            tri.moveTo(mid - 5 * d, 0);
            tri.lineTo(mid + 5 * d, 0);
            tri.lineTo(mid, 5 * d);
            tri.close();
            dot.setAlpha(255);
            dot.setColor(Fx.PRI);
            c.drawPath(tri, dot);
            dot.setColor(Fx.PRI_DIM);
        }
    }

    // ─────────────────────────────────────────── cabeçalho "cyberdeck"

    static final class DeckHeader extends Base {
        private final Paint tiny, tinyR, mid, line, lineB, solid, faint, bar, onBar, seg;
        private final Path path = new Path();
        private final String model;
        private final boolean compact;

        DeckHeader(Context c, boolean compact) {
            super(c);
            this.compact = compact;
            tiny = paint(Fx.MONO_B, 9 * sp, Fx.PRI);
            tinyR = paint(Fx.MONO_B, 9 * sp, Fx.PRI);
            tinyR.setTextAlign(Paint.Align.RIGHT);
            mid = paint(Fx.MONO_B, 11 * sp, Fx.PRI);
            line = stroke(Math.max(1, d), Fx.PRI_DIM);
            lineB = stroke(Math.max(1, 1.5f * d), Fx.PRI);
            solid = fill(Fx.PRI);
            faint = fill(Fx.PRI_FAINT);
            bar = fill(Fx.PRI);
            onBar = paint(Fx.MONO_B, 10 * sp, Fx.ON_PRI);
            seg = fill(Fx.SEC);
            model = Build.MODEL == null ? "UNKNOWN" : Build.MODEL.toUpperCase(Locale.ROOT);
        }

        @Override protected void onMeasure(int ws, int hs) {
            setMeasuredDimension(MeasureSpec.getSize(ws), Math.round((compact ? 124 : 84) * d));
        }

        /** Versão estreita (meia largura) pra caber do lado da foto. */
        private void drawCompact(Canvas c) {
            float w = getWidth(), t = Anim.t();
            int roll = (int) (t * 2);
            tiny.setColor(Fx.PRI);
            c.drawText("BREACH//OS V1.4", 0, 9 * d, tiny);
            tinyR.setColor(Fx.TEXT_DIM);
            c.drawText(String.format(Locale.US, "%04d·%04d", hash(roll) % 10000, hash(roll + 1) % 10000), w, 9 * d, tinyR);

            // logo + caixa do modelo
            float ly = 15 * d, ls = 24 * d;
            chamfer(path, 0, ly, ls, ly + ls, 5 * d);
            c.drawPath(path, lineB);
            for (int i = 0; i < 3; i++) {
                float bx = 5 * d + i * 5 * d;
                path.reset();
                path.moveTo(bx + 3 * d, ly + 5 * d);
                path.lineTo(bx + 6 * d, ly + 5 * d);
                path.lineTo(bx + 3 * d, ly + ls - 5 * d);
                path.lineTo(bx, ly + ls - 5 * d);
                path.close();
                c.drawPath(path, solid);
            }
            float bx0 = ls + 6 * d;
            c.drawRect(bx0, ly + 2 * d, w - 1, ly + ls - 2 * d, lineB);
            c.save();
            c.clipRect(bx0, ly, w - 2, ly + ls);
            mid.setTextSize(10 * sp);
            c.drawText("KIROSHI // " + model, bx0 + 5 * d, ly + ls - 8 * d, mid);
            c.restore();

            // código de barras
            barcode(c, 0, 45 * d, w, 63 * d, 1.3f * d, solid, t, 77);

            // barra de varredura
            float cyc = (t % 9f) / 9f;
            float prog = cyc < 0.8f ? cyc / 0.8f : 1f;
            prog = 1f - (1f - prog) * (1f - prog);
            float sy0 = 69 * d, sy1 = 85 * d;
            chamfer(path, 0, sy0, w - 1, sy1, 6 * d);
            c.drawPath(path, faint);
            c.save();
            c.clipRect(0, sy0, w * prog, sy1);
            c.drawPath(path, bar);
            c.restore();
            boolean blink = cyc >= 0.8f && ((int) (t * 4)) % 2 == 0;
            String label = cyc >= 0.8f ? (blink ? "" : "COMPLETE") : "SCANNING";
            onBar.setColor(prog > 0.45f ? Fx.ON_PRI : Fx.PRI);
            c.drawText(label, 6 * d, sy1 - 4.5f * d, onBar);
            onBar.setTextAlign(Paint.Align.RIGHT);
            onBar.setColor(prog > 0.95f ? Fx.ON_PRI : Fx.PRI);
            c.drawText(Math.round(prog * 100) + "%", w - 6 * d, sy1 - 4.5f * d, onBar);
            onBar.setTextAlign(Paint.Align.LEFT);

            tiny.setColor(Fx.TEXT_DIM);
            c.drawText("ICE: ACTIVE", 0, 96 * d, tiny);
            c.drawText(Math.round(prog * 1440) + "/1440", w - tiny.measureText(Math.round(prog * 1440) + "/1440"), 96 * d, tiny);

            // sinal: barrinhas pulando tipo equalizador
            tiny.setColor(Fx.SEC);
            c.drawText("SIG", 0, 118 * d, tiny);
            float x = 22 * d, bw = 3 * d, base = 121 * d, maxH = 16 * d;
            int i = 0;
            seg.setColor(Fx.SEC);
            while (x + bw < w) {
                float v = 0.5f + 0.5f * (float) Math.sin(t * 5 + i * 0.7f) * (float) Math.cos(t * 1.7f + i * 0.31f);
                float bh = 2 * d + v * maxH;
                seg.setAlpha(120 + (int) (135 * v));
                c.drawRect(x, base - bh, x + bw, base, seg);
                x += bw + 2 * d;
                i++;
            }
            tiny.setColor(Fx.PRI);
        }

        @Override protected void onDraw(Canvas c) {
            if (compact) {
                drawCompact(c);
                return;
            }
            float w = getWidth(), t = Anim.t();
            float top = 1, boxB = 46 * d;

            // moldura externa
            chamfer(path, 1, top, w - 1, boxB, 12 * d);
            c.drawPath(path, line);

            // logo: 3 barras inclinadas dentro de um quadrado chanfrado
            float lx = 6 * d, ly = 6 * d, ls = 34 * d;
            chamfer(path, lx, ly, lx + ls, ly + ls, 7 * d);
            c.drawPath(path, lineB);
            for (int i = 0; i < 3; i++) {
                float bx = lx + 9 * d + i * 7 * d;
                path.reset();
                path.moveTo(bx + 4 * d, ly + 7 * d);
                path.lineTo(bx + 8 * d, ly + 7 * d);
                path.lineTo(bx + 4 * d, ly + ls - 7 * d);
                path.lineTo(bx, ly + ls - 7 * d);
                path.close();
                c.drawPath(path, solid);
            }

            // linha de cima com números rolando
            int roll = (int) (t * 2);
            String nums = String.format(Locale.US, "%03d : %04d %04d %04d",
                    hash(roll) % 1000, hash(roll + 1) % 10000, hash(roll + 2) % 10000, hash(roll + 3) % 10000);
            c.drawText("BREACH//OS V1.4  " + nums + " // ADMIN ACCESS GRANTED", w - 8 * d, 13 * d, tinyR);

            // caixa do modelo
            float bx0 = lx + ls + 8 * d, bx1 = w * 0.56f, by0 = 19 * d, by1 = 39 * d;
            c.drawRect(bx0, by0, bx1, by1, lineB);
            c.save();
            c.clipRect(bx0, by0, bx1, by1);
            c.drawText("KIROSHI DECK // " + model, bx0 + 6 * d, by1 - 6 * d, mid);
            c.restore();

            // código de barras animado
            barcode(c, bx1 + 8 * d, by0, w - 8 * d, by1, 1.4f * d, solid, t, 77);

            // barra de varredura
            float cyc = (t % 9f) / 9f;
            float prog = cyc < 0.8f ? cyc / 0.8f : 1f;
            prog = 1f - (1f - prog) * (1f - prog);
            float sx0 = w * 0.38f, sy0 = 51 * d, sy1 = 67 * d;
            c.drawLine(0, (sy0 + sy1) / 2f, sx0 - 4 * d, (sy0 + sy1) / 2f, line);
            chamfer(path, sx0, sy0, w - 1, sy1, 6 * d);
            c.drawPath(path, faint);
            c.save();
            c.clipRect(sx0, sy0, sx0 + (w - sx0) * prog, sy1);
            c.drawPath(path, bar);
            c.restore();
            boolean blink = cyc >= 0.8f && ((int) (t * 4)) % 2 == 0;
            String label = cyc >= 0.8f ? (blink ? "" : "SCAN COMPLETE") : "SCANNING";
            onBar.setColor(prog > 0.35f ? Fx.ON_PRI : Fx.PRI);
            c.drawText(label, sx0 + 8 * d, sy1 - 4.5f * d, onBar);
            onBar.setTextAlign(Paint.Align.RIGHT);
            onBar.setColor(prog > 0.95f ? Fx.ON_PRI : Fx.PRI);
            c.drawText(Math.round(prog * 100) + "%", w - 8 * d, sy1 - 4.5f * d, onBar);
            onBar.setTextAlign(Paint.Align.LEFT);

            tinyR.setColor(Fx.TEXT_DIM);
            c.drawText(Math.round(prog * 1440) + " / 1440 FILES", w - 4 * d, 79 * d, tinyR);
            tiny.setColor(Fx.TEXT_DIM);
            c.drawText("ICE: ACTIVE // SUBNET 7", 0, 79 * d, tiny);
            tinyR.setColor(Fx.PRI);
            tiny.setColor(Fx.PRI);
        }
    }

    // ─────────────────────────────────────────── monitor central (anéis, status, binário)

    static final class MonitorView extends Base {
        private final Paint br, ring, ringB, dash, tick, big, small, smallC, bin, status, statusA, solid, faint, alert;
        private final Path path = new Path();
        private final RectF oval = new RectF();
        private int battery = -1;
        private boolean charging;
        private float ram = 0.5f;
        private long ramAt;
        private boolean compact;
        private android.graphics.Bitmap sigil;
        private float spin = 120f;
        private final Paint sigilP = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final RectF sigilR = new RectF();

        /** Emblema que gira no centro dos anéis (null = volta a mostrar a bateria). */
        void setSigil(android.graphics.Bitmap b, float degPerSec) {
            sigil = b;
            spin = degPerSec;
            invalidate();
        }

        private static final String[] MSGS = {
                "ICE PROTOCOL: ACTIVE",
                "SUBNET SCAN: CLEAN",
                "NO INTRUSION DETECTED",
                "DAEMONS: IDLE",
                "NETWATCH: OUT OF RANGE",
                "BLACKWALL: STABLE",
        };

        MonitorView(Context c) {
            super(c);
            br = stroke(Math.max(1, 1.5f * d), Fx.PRI);
            ring = stroke(Math.max(1, d), Fx.PRI_DIM);
            ringB = stroke(3 * d, Fx.PRI);
            dash = stroke(2 * d, Fx.SEC);
            dash.setPathEffect(new DashPathEffect(new float[]{6 * d, 4 * d}, 0));
            tick = stroke(Math.max(1, d), Fx.PRI_DIM);
            big = paint(Fx.MONO_B, 24 * sp, Fx.PRI);
            big.setTextAlign(Paint.Align.CENTER);
            small = paint(Fx.MONO_B, 9 * sp, Fx.TEXT_DIM);
            smallC = paint(Fx.MONO_B, 9 * sp, Fx.TEXT_DIM);
            smallC.setTextAlign(Paint.Align.CENTER);
            bin = paint(Fx.MONO, 9 * sp, Fx.TEXT_DIM);
            status = paint(Fx.MONO_B, 10 * sp, Fx.PRI);
            statusA = paint(Fx.MONO_B, 11 * sp, Fx.ALERT);
            statusA.setTextAlign(Paint.Align.CENTER);
            solid = fill(Fx.PRI);
            faint = fill(Fx.PRI_FAINT);
            alert = fill(Fx.ALERT);
        }

        void setBattery(int level, boolean chg) {
            boolean wasLow = isLow();
            battery = level;
            charging = chg;
            if (compact && wasLow != isLow()) requestLayout();
        }

        private boolean isLow() { return battery >= 0 && battery <= 20 && !charging; }

        /** Compacto: só anéis + status + memória (a chuva de binário dá lugar à foto). */
        void setCompact(boolean c) {
            compact = c;
            requestLayout();
        }

        private float radius(float w, float h) {
            return compact ? Math.min(w * 0.30f, 70 * d) : Math.min(w * 0.30f, h * 0.20f);
        }

        @Override protected void onMeasure(int ws, int hs) {
            if (!compact) {
                super.onMeasure(ws, hs);
                return;
            }
            float w = MeasureSpec.getSize(ws);
            float R = radius(w, 0);
            float cy = 24 * d + R + 4 * d;
            float sy = cy + R + 20 * d + (isLow() ? 26 * d : 0);
            setMeasuredDimension((int) w, Math.round(sy + 14 * d + 14 * d + 10 * d));
        }

        private void updateRam() {
            long now = SystemClock.elapsedRealtime();
            if (now - ramAt < 5000 && ramAt != 0) return;
            ramAt = now;
            ActivityManager am = (ActivityManager) getContext().getSystemService(Context.ACTIVITY_SERVICE);
            if (am == null) return;
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            if (mi.totalMem > 0) ram = 1f - mi.availMem / (float) mi.totalMem;
        }

        @Override protected void onDraw(Canvas c) {
            updateRam();
            float w = getWidth(), h = getHeight(), t = Anim.t();
            float L = 12 * d;

            // cantoneiras
            c.drawLine(0, 0, L, 0, br); c.drawLine(0, 0, 0, L, br);
            c.drawLine(w, 0, w - L, 0, br); c.drawLine(w, 0, w, L, br);
            c.drawLine(0, h, L, h, br); c.drawLine(0, h, 0, h - L, br);
            c.drawLine(w, h, w - L, h, br); c.drawLine(w, h, w, h - L, br);

            c.drawText("SYS.MONITOR", 6 * d, 14 * d, small);

            // coluna de binário no canto superior direito
            int row0 = (int) (t * 5);
            bin.setTextAlign(Paint.Align.RIGHT);
            for (int i = 0; i < 6; i++) {
                int v = hash(row0 + i) & 0xFF;
                String s = bin8(v);
                c.drawText(s, w - 6 * d, 14 * d + i * 11 * d, bin);
            }
            bin.setTextAlign(Paint.Align.LEFT);

            // anéis giratórios com a bateria no meio
            float R = radius(w, h);
            float cx = w * 0.40f, cy = 24 * d + R + 4 * d;
            boolean low = battery >= 0 && battery <= 20 && !charging;
            int accent = low ? Fx.ALERT : Fx.PRI;

            for (int a = 0; a < 360; a += 10) {
                double r = Math.toRadians(a);
                float r0 = R + 5 * d, r1 = R + (a % 30 == 0 ? 11 * d : 8 * d);
                c.drawLine(cx + (float) Math.cos(r) * r0, cy + (float) Math.sin(r) * r0,
                        cx + (float) Math.cos(r) * r1, cy + (float) Math.sin(r) * r1, tick);
            }
            c.save();
            c.rotate(t * 25f, cx, cy);
            c.drawCircle(cx, cy, R, dash);
            c.restore();
            if (sigil != null) {
                // emblema girando, encaixado dentro do anel tracejado
                float sr = R * 0.93f;
                float sc = Math.min(2 * sr / sigil.getWidth(), 2 * sr / sigil.getHeight());
                float hw = sigil.getWidth() * sc / 2f, hh = sigil.getHeight() * sc / 2f;
                sigilR.set(cx - hw, cy - hh, cx + hw, cy + hh);
                c.save();
                c.rotate(t * spin, cx, cy);
                c.drawBitmap(sigil, null, sigilR, sigilP);
                c.restore();
            } else {
            ringB.setColor(accent);
            oval.set(cx - R * 0.78f, cy - R * 0.78f, cx + R * 0.78f, cy + R * 0.78f);
            float base = -t * 60f;
            for (int i = 0; i < 3; i++) c.drawArc(oval, base + i * 120, 70, false, ringB);
            c.drawCircle(cx, cy, R * 0.58f, ring);
            if (battery >= 0) {
                oval.set(cx - R * 0.58f, cy - R * 0.58f, cx + R * 0.58f, cy + R * 0.58f);
                ringB.setStrokeWidth(2 * d);
                c.drawArc(oval, -90, 360f * battery / 100f, false, ringB);
                ringB.setStrokeWidth(3 * d);
            }
            big.setColor(accent);
            big.setTextSize(Math.min(24 * sp, R * 0.62f));
            c.drawText(battery < 0 ? "--" : String.valueOf(battery), cx, cy + big.getTextSize() * 0.32f, big);
            smallC.setColor(charging ? Fx.SEC : Fx.TEXT_DIM);
            c.drawText(charging ? "CHARGING" : "PWR.CELL %", cx, cy + R * 0.42f, smallC);
            }

            // linha de status
            float sy = cy + R + 20 * d;
            if (low) {
                boolean on = ((int) (t * 3)) % 2 == 0;
                if (on) {
                    float tx = w / 2f, ts = 9 * d, ty = sy - 2 * d;
                    path.reset();
                    path.moveTo(tx, ty - ts);
                    path.lineTo(tx + ts, ty + ts * 0.8f);
                    path.lineTo(tx - ts, ty + ts * 0.8f);
                    path.close();
                    br.setColor(Fx.ALERT);
                    c.drawPath(path, br);
                    br.setColor(Fx.PRI);
                    c.drawRect(tx - 1.2f * d, ty - ts * 0.35f, tx + 1.2f * d, ty + ts * 0.3f, alert);
                }
                c.drawText("ATTENTION // LOW POWER", w / 2f, sy + 20 * d, statusA);
                sy += 26 * d;
            } else {
                String msg = MSGS[((int) (t / 3.5f)) % MSGS.length];
                float tw = status.measureText(msg) + 14 * d;
                float bx = Math.max(4 * d, (w - tw) / 2f);
                c.drawRect(bx, sy - 12 * d, Math.min(w - 4 * d, bx + tw), sy + 5 * d, ring);
                c.drawText(msg, bx + 7 * d, sy, status);
            }

            // barra de memória com listras correndo
            float my0 = sy + 14 * d, my1 = my0 + 14 * d, mx0 = 6 * d, mx1 = w - 6 * d;
            c.drawText("MEM.LOAD", mx0, my0 - 3 * d, small);
            small.setTextAlign(Paint.Align.RIGHT);
            c.drawText(Math.round(ram * 100) + "%", mx1, my0 - 3 * d, small);
            small.setTextAlign(Paint.Align.LEFT);
            c.drawRect(mx0, my0, mx1, my1, ring);
            float fillTo = mx0 + 2 * d + (mx1 - mx0 - 4 * d) * ram;
            float step = 4 * d, shift = (t * 20 * d) % step;
            for (float x = mx0 + 2 * d - shift; x < fillTo; x += step) {
                if (x + 2 * d < mx0 + 2 * d) continue;
                c.drawRect(x, my0 + 2 * d, Math.min(fillTo, x + 2 * d), my1 - 2 * d, solid);
            }
            float sweep = mx0 + ((t * 0.6f) % 1f) * (mx1 - mx0);
            c.drawRect(sweep, my0 + 1, sweep + 3 * d, my1 - 1, faint);

            if (compact) return;
            // chuva de binário embaixo
            float by = my1 + 16 * d;
            int line0 = (int) (t * 4);
            c.save();
            c.clipRect(0, my1 + 4 * d, w, h - 4 * d);
            for (int i = 0; by + i * 11 * d < h; i++) {
                StringBuilder sb = new StringBuilder();
                int hv = hash(line0 + i * 3);
                for (int k = 0; k < 4; k++) {
                    int v = hash(hv + k) & 0xFF;
                    sb.append(bin8(v)).append(' ');
                }
                bin.setAlpha(i == 0 ? 230 : Math.max(40, 200 - i * 22));
                c.drawText(sb.toString(), 6 * d, by + i * 11 * d, bin);
            }
            bin.setAlpha(255);
            c.restore();
        }
    }

    // ─────────────────────────────────────────── régua lateral com marcador

    static final class SideRuler extends Base {
        private final Paint ln, mk;
        private final Path p = new Path();

        SideRuler(Context c) {
            super(c);
            ln = stroke(Math.max(1, d), Fx.PRI_DIM);
            mk = fill(Fx.PRI);
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            c.drawLine(w - 1, 0, w - 1, h, ln);
            int i = 0;
            for (float y = 0; y < h; y += 7 * d, i++) {
                c.drawLine(w - (i % 5 == 0 ? w * 0.8f : w * 0.4f), y, w, y, ln);
            }
            float my = h / 2f + (float) Math.sin(Anim.t() * 0.7f) * h * 0.38f;
            p.reset();
            p.moveTo(0, my - 6 * d);
            p.lineTo(w * 0.7f, my);
            p.lineTo(0, my + 6 * d);
            p.close();
            c.drawPath(p, mk);
        }
    }

    // ─────────────────────────────────────────── anéis gigantes decorativos

    static final class RingsView extends Base {
        private final Paint a, b;
        private final RectF o = new RectF();

        RingsView(Context c) {
            super(c);
            a = stroke(2 * d, Fx.PRI_FAINT);
            b = stroke(10 * d, Fx.alpha(Fx.PRI, 0x10));
        }

        @Override protected void onDraw(Canvas c) {
            float cx = getWidth() / 2f, cy = getHeight() / 2f, R = Math.min(cx, cy) - 6 * d, t = Anim.t();
            o.set(cx - R, cy - R, cx + R, cy + R);
            for (int i = 0; i < 4; i++) c.drawArc(o, t * 6 + i * 90, 60, false, a);
            float r2 = R * 0.78f;
            o.set(cx - r2, cy - r2, cx + r2, cy + r2);
            c.drawArc(o, -t * 9, 200, false, b);
            float r3 = R * 0.56f;
            o.set(cx - r3, cy - r3, cx + r3, cy + r3);
            for (int i = 0; i < 6; i++) c.drawArc(o, t * 14 + i * 60, 30, false, a);
            c.drawCircle(cx, cy, R * 0.36f, a);
        }
    }

    // ─────────────────────────────────────────── terminal digitando + código de barras

    static final class TerminalView extends Base {
        private final Paint solid, bg, tiny, prompt, txt, cur;
        private final Path path = new Path();
        private String[] msgs = {"scanning local subnet..."};
        private int idx;
        private long start = SystemClock.uptimeMillis();

        TerminalView(Context c) {
            super(c);
            solid = fill(Fx.PRI);
            bg = fill(Fx.BG);
            tiny = paint(Fx.MONO_B, 8 * sp, Fx.TEXT_DIM);
            prompt = paint(Fx.MONO_B, 11 * sp, Fx.PRI);
            txt = paint(Fx.MONO, 11 * sp, Fx.SEC);
            cur = fill(Fx.SEC);
        }

        void setMessages(String[] m) {
            if (m == null || m.length == 0) return;
            msgs = m;
            idx = idx % m.length;
        }

        @Override protected void onMeasure(int ws, int hs) {
            setMeasuredDimension(MeasureSpec.getSize(ws), Math.round(56 * d));
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), t = Anim.t();
            float bw = w * 0.46f, bh = 26 * d;
            chamfer(path, 0, 0, bw, bh, 7 * d);
            c.drawPath(path, solid);
            c.save();
            c.clipPath(path);
            barcode(c, 6 * d, 4 * d, bw - 10 * d, bh - 4 * d, 1.5f * d, bg, t, 2077);
            c.restore();

            float lx = bw + 10 * d;
            c.drawText("ONLY BREACH//OS CERTIFIED", lx, 8 * d, tiny);
            c.drawText("NETRUNNERS MAY ACCESS,", lx, 17 * d, tiny);
            c.drawText("MANIPULATE OR DISABLE", lx, 26 * d, tiny);

            // digitação: calcula quanto da mensagem já "foi digitado"
            String m = msgs[idx % msgs.length];
            long el = SystemClock.uptimeMillis() - start;
            long typeMs = m.length() * 38L, hold = 2600;
            if (el > typeMs + hold) {
                idx = (idx + 1) % msgs.length;
                start = SystemClock.uptimeMillis();
                el = 0;
                m = msgs[idx];
            }
            int n = (int) Math.min(m.length(), el / 38);
            if (!Anim.enabled) n = m.length();
            String p = "root@breach:~# ";
            float y = bh + 22 * d;
            c.drawText(p, 0, y, prompt);
            float x = prompt.measureText(p);
            c.save();
            c.clipRect(x, 0, w, getHeight());
            String typed = m.substring(0, n);
            c.drawText(typed, x, y, txt);
            float cx = x + txt.measureText(typed) + 2 * d;
            if (((int) (t * 2.5f)) % 2 == 0 || n < m.length()) {
                c.drawRect(cx, y - 10 * d, cx + 6 * d, y + 2 * d, cur);
            }
            c.restore();
        }
    }

    // ─────────────────────────────────────────── botão das gavetas

    static final class DeckButton extends Base {
        String code, label, sub;
        int drawerId = -1;
        private int count = -1;
        private boolean hot;
        final boolean solidStyle;
        private final float phase;
        private final Paint fillP, strokeP, codeP, labelP, subP, countP, triP;
        private final Path path = new Path();

        DeckButton(Context c, String code, String label, String sub, boolean solidStyle) {
            super(c);
            this.code = code;
            this.label = label;
            this.sub = sub;
            this.solidStyle = solidStyle;
            phase = (label.hashCode() & 0xFF) / 40f;
            fillP = fill(Fx.PRI_TINT);
            strokeP = stroke(Math.max(1, d), Fx.PRI_DIM);
            codeP = paint(Fx.MONO_B, 9 * sp, Fx.SEC);
            codeP.setTextAlign(Paint.Align.CENTER);
            labelP = paint(Fx.MONO_B, 14 * sp, Fx.PRI);
            labelP.setLetterSpacing(0.06f);
            subP = paint(Fx.MONO_B, 7.5f * sp, Fx.TEXT_DIM);
            countP = paint(Fx.MONO_B, 9 * sp, Fx.TEXT_DIM);
            countP.setTextAlign(Paint.Align.RIGHT);
            triP = fill(Fx.PRI);
            setClickable(true);
            setHapticFeedbackEnabled(true);
            setContentDescription(label);
        }

        void setCount(int n) { count = n; invalidate(); }

        void setTexts(String code, String label, String sub) {
            this.code = code;
            this.label = label;
            this.sub = sub;
            setContentDescription(label);
            invalidate();
        }
        void setHot(boolean h) { hot = h; invalidate(); }

        @Override protected void drawableStateChanged() {
            super.drawableStateChanged();
            invalidate();
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            boolean on = hot || isPressed();
            float in = 1;
            chamfer(path, in, in, w - in, h - in, 9 * d);
            fillP.setColor(on ? Fx.PRI : (solidStyle ? Fx.PRI_DIM : Fx.PRI_TINT));
            c.drawPath(path, fillP);
            strokeP.setColor(on ? Fx.PRI : Fx.PRI_DIM);
            c.drawPath(path, strokeP);

            int fg = on ? Fx.ON_PRI : Fx.PRI;
            float box = Math.min(24 * d, h - 14 * d);
            float bx = 8 * d, by = (h - box) / 2f;
            strokeP.setColor(on ? Fx.ON_PRI : Fx.SEC_DIM);
            c.drawRect(bx, by, bx + box, by + box, strokeP);
            codeP.setColor(on ? Fx.ON_PRI : Fx.SEC);
            c.drawText(code, bx + box / 2f, by + box / 2f + 3.2f * sp, codeP);

            float tx = bx + box + 8 * d;
            float avail = w - tx - 16 * d;
            labelP.setColor(fg);
            labelP.setTextScaleX(1f);
            float lw = labelP.measureText(label);
            if (lw > avail) labelP.setTextScaleX(Math.max(0.6f, avail / lw));
            boolean showSub = h > 40 * d;
            float ly = showSub ? h / 2f + 2 * d : h / 2f + 5 * sp;
            c.drawText(label, tx, ly, labelP);
            if (showSub) {
                subP.setColor(on ? Fx.alpha(Fx.ON_PRI, 0xAA) : Fx.TEXT_DIM);
                c.save();
                c.clipRect(tx, 0, w - 6 * d, h);
                c.drawText(sub, tx, ly + 11 * d, subP);
                c.restore();
            }

            if (count >= 0) {
                countP.setColor(on ? Fx.ON_PRI : Fx.TEXT_DIM);
                c.drawText(String.format(Locale.US, "%02d", count), w - 8 * d, h - 7 * d, countP);
            }

            // triângulo pulsante no canto
            float pulse = 0.55f + 0.45f * (float) Math.sin(Anim.t() * 3f + phase);
            triP.setColor(on ? Fx.ON_PRI : Fx.PRI);
            triP.setAlpha((int) (255 * (on ? 1f : pulse)));
            path.reset();
            path.moveTo(w - 15 * d, 4 * d);
            path.lineTo(w - 11 * d, 4 * d);
            path.lineTo(w - 4 * d, 11 * d);
            path.lineTo(w - 4 * d, 15 * d);
            path.close();
            c.drawPath(path, triP);
        }
    }

    // ─────────────────────────────────────────── barra de HP (= bateria)

    static final class HpBar extends Base {
        private int value = -1;
        private boolean charging;
        private float ghost = -1;
        private long lastMs;
        private final Paint tab, tabTxt, frame, seg, num, tiny;
        private final Path path = new Path();
        private static final int N = 20;

        HpBar(Context c) {
            super(c);
            tab = fill(Fx.PRI);
            tabTxt = paint(Fx.MONO_B, 11 * sp, Fx.ON_PRI);
            frame = stroke(Math.max(1, d), Fx.PRI_DIM);
            seg = fill(Fx.PRI);
            num = paint(Fx.MONO_B, 12 * sp, Fx.PRI);
            num.setTextAlign(Paint.Align.RIGHT);
            tiny = paint(Fx.MONO_B, 7.5f * sp, Fx.TEXT_DIM);
            tiny.setTextAlign(Paint.Align.RIGHT);
        }

        void setBattery(int v, boolean chg) {
            if (value >= 0 && v < value) ghost = Math.max(ghost, value); // "dano" que vai sumindo
            value = v;
            charging = chg;
            invalidate();
        }

        @Override protected void onMeasure(int ws, int hs) {
            setMeasuredDimension(MeasureSpec.getSize(ws), Math.round(26 * d));
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), t = Anim.t();
            long now = SystemClock.uptimeMillis();
            float dt = lastMs == 0 ? 0 : Math.min(0.2f, (now - lastMs) / 1000f);
            lastMs = now;
            if (ghost > value) ghost = Math.max(value, ghost - dt * 12f);

            boolean low = value >= 0 && value <= 20 && !charging;
            boolean blinkOff = low && ((int) (t * 3)) % 2 == 1;
            int col = charging ? Fx.SEC : (low ? Fx.ALERT : Fx.PRI);

            // aba "HP"
            float tw = 30 * d;
            chamfer(path, 0, 2 * d, tw, h - 2 * d, 6 * d);
            tab.setColor(col);
            c.drawPath(path, tab);
            tabTxt.setColor(Fx.luma(col) > 0.55f ? 0xFF0A0A0A : 0xFFFFFFFF);
            c.drawText("HP", 7 * d, h / 2f + 4 * sp, tabTxt);

            // barra segmentada
            float x0 = tw + 4 * d, x1 = w - 46 * d, y0 = 4 * d, y1 = h - 4 * d;
            chamfer(path, x0, y0, x1, y1, 5 * d);
            c.drawPath(path, frame);
            float gap = 1.5f * d;
            float sw = (x1 - x0 - 6 * d - gap * (N - 1)) / N;
            int filled = value < 0 ? 0 : (value + 4) / 5;
            int ghostN = ghost < 0 ? 0 : (int) Math.ceil(ghost / 5f);
            for (int i = 0; i < N; i++) {
                float sx = x0 + 3 * d + i * (sw + gap);
                if (i < filled) {
                    seg.setColor(col);
                    if (charging) seg.setAlpha((int) (150 + 105 * (0.5f + 0.5f * Math.sin(t * 6 - i * 0.6f))));
                    else if (blinkOff) seg.setAlpha(90);
                } else if (i < ghostN) {
                    seg.setColor(Fx.alpha(Fx.ALERT, 0x99));
                } else {
                    seg.setColor(Fx.PRI_FAINT);
                }
                c.drawRect(sx, y0 + 3 * d, sx + sw, y1 - 3 * d, seg);
            }

            // número
            num.setColor(col);
            c.drawText(value < 0 ? "---" : String.format(Locale.US, "%03d", value), w - 2 * d, h / 2f + 1 * d, num);
            c.drawText(charging ? "+REGEN" : "/100", w - 2 * d, h - 1 * d, tiny);
        }
    }

    // ─────────────────────────────────────────── Sandevistan (camada por cima de tudo)

    static final class SandevistanView extends Base {
        static final long DURATION = 3500;
        private final Paint fillP, txt, small;

        SandevistanView(Context c) {
            super(c);
            setClickable(false);
            setFocusable(false);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            fillP = fill(Fx.SEC);
            txt = paint(Fx.MONO_B, 13 * sp, Fx.SEC);
            txt.setTextAlign(Paint.Align.CENTER);
            txt.setLetterSpacing(0.3f);
            small = paint(Fx.MONO_B, 9 * sp, Fx.PRI);
            small.setTextAlign(Paint.Align.CENTER);
        }

        @Override protected void onDraw(Canvas c) {
            float k = Anim.warpLeft(DURATION);
            if (k <= 0f) return;
            float w = getWidth(), h = getHeight();
            float in = Math.min(1f, (1f - k) * 8f);      // entra rápido
            float a = in * Math.min(1f, k * 3f);          // sai suave no fim
            // tinta geral + bordas fortes
            fillP.setColor(Fx.alpha(Fx.SEC, (int) (28 * a)));
            c.drawRect(0, 0, w, h, fillP);
            float edge = 26 * d;
            for (int i = 0; i < 6; i++) {
                fillP.setColor(Fx.alpha(i % 2 == 0 ? Fx.SEC : Fx.PRI, (int) ((70 - i * 10) * a)));
                float e = edge * (1f - i / 6f);
                c.drawRect(0, 0, e, h, fillP);
                c.drawRect(w - e, 0, w, h, fillP);
            }
            // rastros horizontais (as "imagens-fantasma")
            long now = SystemClock.uptimeMillis();
            for (int i = 0; i < 14; i++) {
                int hv = hash(i * 977 + (int) (now / 220));
                float y = (hv % 1000) / 1000f * h;
                float len = (40 + hv % 160) * d;
                float x = ((hv >> 10) % 1000) / 1000f * w;
                fillP.setColor(Fx.alpha(i % 3 == 0 ? Fx.PRI : Fx.SEC, (int) (90 * a)));
                c.drawRect(x, y, x + len, y + 1.5f * d, fillP);
            }
            txt.setAlpha((int) (255 * a));
            small.setAlpha((int) (255 * a));
            c.drawText("SANDEVISTAN // ACTIVE", w / 2f, 60 * d, txt);
            c.drawText(String.format(Locale.US, "TIME DILATION x%.2f  //  %.1fs", 0.12f, k * DURATION / 1000f),
                    w / 2f, 76 * d, small);
        }
    }
}
