package com.mitzqii.breach;

import android.app.ActivityManager;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.SystemClock;
import android.text.format.DateFormat;
import android.view.MotionEvent;
import android.view.View;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * O painel de cima: relógio gigante com glitch, data, bateria segmentada, RAM e uptime.
 * Tudo desenhado num único Canvas e redesenhado 1x por segundo (só enquanto a tela está visível).
 */
final class HudView extends View {
    /** v1.2: a bateria virou a barra de HP, então a linha de cima (SYS.CLOCK + PWR) some. */
    static final boolean COMPACT = true;
    /** v1.5: versão da coluna da direita, ao lado da janelinha da Sexta (sem emblema nem hex). */
    private final boolean narrow;
    private final float d;
    private final Paint small, smallR, clock, ghost, secs, dateP, dim, dimR, line, seg, bgP;
    private final float yTop, yLine, yClock, yDate, yStats, totalH, capH;

    private String time = "--:--", sec = "--", date = "", stats = "";
    private final String[] hexCol = new String[4];
    private android.graphics.Bitmap sigil;
    private final Paint sigilP = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint scanP = new Paint();
    private final android.graphics.RectF sigilR = new android.graphics.RectF();
    private int battery = -1;
    private boolean charging;
    private int glitch;
    private boolean running;
    private long lastRam;
    private String ram = "";

    private final Locale ptBR = new Locale("pt", "BR");
    private final SimpleDateFormat dayF = new SimpleDateFormat("EEE", ptBR);
    private final SimpleDateFormat dateF = new SimpleDateFormat("dd.MM.yyyy", ptBR);

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            update();
            if (running) postDelayed(this, 1000 - (System.currentTimeMillis() % 1000) + 10);
        }
    };

    HudView(Context c, boolean narrow) {
        super(c);
        this.narrow = narrow;
        d = c.getResources().getDisplayMetrics().density;
        float sp = c.getResources().getDisplayMetrics().scaledDensity;

        small = paint(Fx.MONO_B, 11 * sp, Fx.PRI);
        small.setLetterSpacing(0.12f);
        smallR = paint(Fx.MONO_B, 11 * sp, Fx.PRI);
        smallR.setTextAlign(Paint.Align.RIGHT);
        clock = paint(Fx.MONO_B, 58 * sp, Fx.PRI);
        clock.setLetterSpacing(-0.04f);
        ghost = paint(Fx.MONO_B, 58 * sp, Fx.SEC);
        ghost.setLetterSpacing(-0.04f);
        secs = paint(Fx.MONO_B, (narrow ? 13 : 18) * sp, Fx.SEC);
        dateP = paint(Fx.MONO_B, 14 * sp, Fx.PRI);
        dateP.setLetterSpacing(0.08f);
        dim = paint(Fx.MONO, 11 * sp, Fx.SEC_DIM);
        dimR = paint(Fx.MONO, 10 * sp, Fx.TEXT_DIM);
        dimR.setTextAlign(Paint.Align.RIGHT);
        line = new Paint();
        line.setColor(Fx.PRI_DIM);
        line.setStrokeWidth(Math.max(1f, d));
        seg = new Paint();
        bgP = new Paint();
        bgP.setColor(Fx.BG);

        Rect r = new Rect();
        clock.getTextBounds("0", 0, 1, r);
        capH = r.height();

        yTop = 14 * d;
        yLine = COMPACT ? 4 * d : yTop + 9 * d;
        yClock = yLine + 20 * d + capH;
        yDate = yClock + 22 * d;
        yStats = yDate + 17 * d;
        totalH = yStats + (narrow ? 17 : 0) * d + 6 * d;

        int period = Math.max(3, Math.round(3 * d));
        android.graphics.Bitmap sb = android.graphics.Bitmap.createBitmap(1, period, android.graphics.Bitmap.Config.ARGB_8888);
        sb.setPixel(0, 0, 0x99000000);
        sb.setPixel(0, 1, 0x40000000);
        scanP.setShader(new android.graphics.BitmapShader(sb,
                android.graphics.Shader.TileMode.REPEAT, android.graphics.Shader.TileMode.REPEAT));
        // linhas só onde o emblema tem pixel (o fundo transparente continua limpo)
        scanP.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SRC_ATOP));

        setClickable(true);
        setHapticFeedbackEnabled(true);
        update();
    }

    private static Paint paint(android.graphics.Typeface tf, float size, int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        p.setTypeface(tf);
        p.setTextSize(size);
        p.setColor(color);
        return p;
    }

    void setRunning(boolean r) {
        running = r;
        removeCallbacks(tick);
        if (r) post(tick);
    }

    void setBattery(int level, boolean isCharging) {
        battery = level;
        charging = isCharging;
        invalidate();
    }

    /** Emblema estático com scanline entre o relógio e a coluna de hex (null = sem emblema). */
    void setSigil(android.graphics.Bitmap b) {
        sigil = b;
        invalidate();
    }

    void glitch() {
        glitch = 6;
        invalidate();
    }

    private void update() {
        Date now = new Date();
        boolean h24 = DateFormat.is24HourFormat(getContext());
        time = DateFormat.format(h24 ? "HH:mm" : "hh:mm", now).toString();
        sec = DateFormat.format("ss", now).toString();
        String day = dayF.format(now).replace(".", "").toUpperCase(ptBR);
        date = day + " // " + dateF.format(now);

        long el = SystemClock.elapsedRealtime();
        if (el - lastRam > 10_000 || ram.isEmpty()) {
            lastRam = el;
            ActivityManager am = (ActivityManager) getContext().getSystemService(Context.ACTIVITY_SERVICE);
            if (am != null) {
                ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
                am.getMemoryInfo(mi);
                float gb = 1024f * 1024f * 1024f;
                ram = String.format(Locale.US, "RAM %.1f/%.1fG", (mi.totalMem - mi.availMem) / gb, mi.totalMem / gb);
            }
        }
        long upMin = el / 60_000;
        stats = ram + "  ·  UP " + (upMin / 60) + "h" + String.format(Locale.US, "%02d", upMin % 60) + "  ·  NET OK";

        for (int i = 0; i < hexCol.length; i++) {
            hexCol[i] = String.format(Locale.US, "0x%04X", Fx.RND.nextInt(0x10000));
        }
        if (Fx.RND.nextInt(14) == 0) glitch = 4;
        invalidate();
    }

    private void drawSigil(Canvas c, int w, float cw) {
        float left = Math.max(cw + Math.max(secs.measureText(":00"), dim.measureText("SYS.TIME")) + 12 * d, w * 0.52f);
        float right = w - dimR.measureText("0x0000") - 8 * d;
        float top = yLine + 8 * d, bottom = yStats + 2 * d;
        if (right - left < 24 * d) return;
        float sc = Math.min((right - left) / sigil.getWidth(), (bottom - top) / sigil.getHeight());
        float sw = sigil.getWidth() * sc, sh = sigil.getHeight() * sc;
        float x = left + (right - left - sw) / 2f, y = top + (bottom - top - sh) / 2f;
        sigilR.set(x, y, x + sw, y + sh);
        int layer = c.saveLayer(sigilR, null);
        c.drawBitmap(sigil, null, sigilR, sigilP);
        c.drawRect(sigilR, scanP);
        c.restoreToCount(layer);
    }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        setMeasuredDimension(MeasureSpec.getSize(wSpec), (int) Math.ceil(totalH));
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) glitch();
        return super.onTouchEvent(e);
    }

    @Override protected void onDraw(Canvas c) {
        final int w = getWidth();

        // ── linha de cima: nome + bateria segmentada
        if (!COMPACT) drawTopRow(c, w);

        // ── régua com "dente"
        drawRest(c, w);
    }

    private void drawTopRow(Canvas c, int w) {
        c.drawText("SYS.CLOCK", 0, yTop, small);
        String bt = battery < 0 ? "PWR --" : (charging ? "CHG " : "PWR ") + battery + "%";
        c.drawText(bt, w, yTop, smallR);
        int segColor = charging ? Fx.SEC : (battery >= 0 && battery <= 20 ? Fx.ALERT : Fx.PRI);
        int filled = battery < 0 ? 0 : (battery + 9) / 10;
        float x = w - smallR.measureText(bt) - 8 * d - 10 * 7 * d;
        for (int i = 0; i < 10; i++) {
            seg.setColor(i < filled ? segColor : Fx.PRI_FAINT);
            c.drawRect(x, yTop - 9 * d, x + 5 * d, yTop, seg);
            x += 7 * d;
        }
    }

    /** Relógio encolhido até caber na coluna; status quebrado em duas linhas (a de baixo deixa lugar pro CFG). */
    private void drawNarrow(Canvas c, int w) {
        float cw = clock.measureText(time), room = w - secs.measureText(":00") - 4 * d, k = Math.min(1f, room / cw);
        c.save();
        c.scale(k, k, 0, yClock);
        if (glitch > 0) {
            ghost.setColor(Fx.SEC);
            ghost.setAlpha(170);
            c.drawText(time, -3 * d, yClock, ghost);
            ghost.setColor(Fx.ALERT);
            ghost.setAlpha(170);
            c.drawText(time, 3 * d, yClock, ghost);
        }
        c.drawText(time, 0, yClock, clock);
        c.restore();
        c.drawText(":" + sec, cw * k + 2 * d, yClock, secs);
        float dw = dateP.measureText(date), dk = Math.min(1f, w / dw);
        c.save();
        c.scale(dk, dk, 0, yDate);
        c.drawText(date, 0, yDate, dateP);
        c.restore();
        int cut = stats.indexOf("  ·  ");
        c.drawText(cut < 0 ? stats : stats.substring(0, cut), 0, yStats, dim);
        if (cut >= 0) c.drawText(stats.substring(cut + 5).replace("  ·  NET OK", ""), 0, yStats + 16 * d, dim);
        if (glitch > 0) {
            glitch--;
            postInvalidateDelayed(55);
        }
    }

    private void drawRest(Canvas c, int w) {
        c.drawLine(0, yLine, w, yLine, line);
        seg.setColor(Fx.PRI);
        c.drawRect(0, yLine - 1.5f * d, 28 * d, yLine + 1.5f * d, seg);
        c.drawRect(w - 6 * d, yLine, w, yLine + 6 * d, seg);

        if (narrow) {
            drawNarrow(c, w);
            return;
        }

        // ── coluna de hex decorativa à direita
        float hy = yLine + 18 * d;
        for (String h : hexCol) {
            c.drawText(h, w, hy, dimR);
            hy += 14 * d;
        }

        // ── relógio (com aberração cromática + fatia deslocada quando dá glitch)
        if (glitch > 0) {
            ghost.setColor(Fx.SEC);
            ghost.setAlpha(170);
            c.drawText(time, -3 * d, yClock, ghost);
            ghost.setColor(Fx.ALERT);
            ghost.setAlpha(170);
            c.drawText(time, 3 * d, yClock, ghost);
        }
        c.drawText(time, 0, yClock, clock);
        if (glitch > 0) {
            float y1 = yClock - capH + Fx.RND.nextFloat() * capH;
            float hh = 3 * d + Fx.RND.nextFloat() * 10 * d;
            float dx = (Fx.RND.nextFloat() - 0.5f) * 30 * d;
            c.save();
            c.clipRect(0, y1, w, y1 + hh);
            c.drawRect(0, y1, w, y1 + hh, bgP);
            c.drawText(time, dx, yClock, clock);
            c.restore();
        }
        float cw = clock.measureText(time);
        c.drawText(":" + sec, cw + 4 * d, yClock, secs);
        c.drawText("SYS.TIME", cw + 6 * d, yClock - capH + 9 * d, dim);

        if (sigil != null) drawSigil(c, w, cw);

        // ── data e status
        c.drawText(date, 0, yDate, dateP);
        c.drawText(stats, 0, yStats, dim);

        if (glitch > 0) {
            glitch--;
            postInvalidateDelayed(55);
        }
    }
}
