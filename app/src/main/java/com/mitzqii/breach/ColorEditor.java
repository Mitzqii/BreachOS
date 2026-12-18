package com.mitzqii.breach;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Menu de cores: abas das 4 cores, rodinha de matiz/saturação, barra de brilho, hex e temas prontos. */
final class ColorEditor {

    interface OnApply { void apply(int[] colors); }

    private final Activity act;
    private final Sfx sfx;
    private final float d;
    private final int[] work;
    private final float[] hsv = new float[3];
    private int sel = 0;
    private boolean syncingHex;

    private final TextView[] tabs = new TextView[4];
    private WheelView wheel;
    private ValueBar bar;
    private EditText hex;
    private PreviewView preview;

    static void show(Activity a, Sfx sfx, int[] current, OnApply cb) {
        new ColorEditor(a, sfx, current).open(cb);
    }

    interface OnPick { void pick(int color); }

    // modo "uma cor só" (usado pela camada das fotos)
    private boolean single;
    private OnPick live;
    private int[] swatches;
    private String title = "SYS.COLOR";

    /** Rodinha pra escolher UMA cor, com prévia ao vivo e atalhos de cor. */
    static void pickOne(Activity a, Sfx sfx, int initial, String title, int[] swatches,
                        OnPick live, OnPick done, Runnable cancel) {
        ColorEditor e = new ColorEditor(a, sfx, new int[]{initial});
        e.single = true;
        e.live = live;
        e.swatches = swatches;
        e.title = title;
        e.open(cols -> done.pick(cols[0]), cancel);
    }

    private ColorEditor(Activity a, Sfx sfx, int[] current) {
        this.act = a;
        this.sfx = sfx;
        this.d = a.getResources().getDisplayMetrics().density;
        this.work = current.clone();
    }

    private int dp(float v) { return Math.round(v * d); }

    private TextView text(float sp, int color, boolean bold) {
        TextView t = new TextView(act);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setTypeface(bold ? Fx.MONO_B : Fx.MONO);
        t.setIncludeFontPadding(false);
        return t;
    }

    private void open(final OnApply cb) {
        open(cb, null);
    }

    private void open(final OnApply cb, final Runnable cancel) {
        LinearLayout v = new LinearLayout(act);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setPadding(dp(20), dp(8), dp(20), dp(8));

        if (!single) buildTop(v);
        buildPicker(v);
        if (single) buildSwatches(v);
        else buildPresets(v);

        ScrollView sv = new ScrollView(act);
        sv.addView(v);

        select(0);

        AlertDialog.Builder bd = new AlertDialog.Builder(act, R.style.Theme_Breach_Dialog)
                .setTitle(title)
                .setView(sv)
                .setPositiveButton("Aplicar", (dlg, w) -> cb.apply(work.clone()))
                .setNegativeButton("Cancelar", (dlg, w) -> {
                    sfx.play(Sfx.CLOSE);
                    if (cancel != null) cancel.run();
                });
        if (!single) bd.setNeutralButton("Padrão", (dlg, w) -> cb.apply(Fx.DEFAULTS.clone()));
        else bd.setOnCancelListener(dlg -> { if (cancel != null) cancel.run(); });
        bd.show();
    }

    private void buildTop(LinearLayout v) {
        // ── preview ao vivo
        preview = new PreviewView(act);
        v.addView(preview, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(64)));

        // ── abas das cores
        LinearLayout tabRow = new LinearLayout(act);
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            TextView t = text(10, Color.WHITE, true);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, dp(10), 0, dp(10));
            t.setText(Fx.COLOR_NAMES[i]);
            t.setOnClickListener(x -> {
                sfx.play(Sfx.TAP);
                select(idx);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(i == 0 ? 0 : dp(4), dp(12), 0, dp(8));
            tabRow.addView(t, lp);
            tabs[i] = t;
        }
        v.addView(tabRow);
    }

    private void buildPicker(LinearLayout v) {
        // ── rodinha
        wheel = new WheelView(act);
        wheel.listener = (h, s) -> {
            hsv[0] = h;
            hsv[1] = s;
            commit(true);
        };
        LinearLayout.LayoutParams wl = new LinearLayout.LayoutParams(dp(240), dp(240));
        wl.gravity = Gravity.CENTER_HORIZONTAL;
        v.addView(wheel, wl);

        // ── brilho
        TextView vl = text(10, Fx.TEXT_DIM, true);
        vl.setText("BRILHO");
        vl.setPadding(0, dp(10), 0, dp(6));
        v.addView(vl);
        bar = new ValueBar(act);
        bar.listener = val -> {
            hsv[2] = val;
            commit(true);
        };
        v.addView(bar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(30)));

        // ── hex
        LinearLayout hr = new LinearLayout(act);
        hr.setGravity(Gravity.CENTER_VERTICAL);
        hr.setPadding(dp(10), 0, dp(10), 0);
        hr.setBackground(new ChamferDrawable(Fx.PANEL, Fx.PRI_DIM, Math.max(1, dp(1)), dp(8)));
        TextView hash = text(16, Fx.PRI, true);
        hash.setText("HEX  #");
        hr.addView(hash);
        hex = new EditText(act);
        hex.setBackground(null);
        hex.setTypeface(Fx.MONO_B);
        hex.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        hex.setTextColor(Fx.PRI);
        hex.setSingleLine(true);
        hex.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        hex.setFilters(new InputFilter[]{new InputFilter.LengthFilter(6), new InputFilter.AllCaps()});
        hex.setPadding(dp(4), dp(10), 0, dp(10));
        hex.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                if (!syncingHex && c > 0) sfx.play(Sfx.KEY);
            }
            @Override public void afterTextChanged(Editable s) {
                if (syncingHex || s.length() != 6) return;
                try {
                    int c = 0xFF000000 | Integer.parseInt(s.toString(), 16);
                    Color.colorToHSV(c, hsv);
                    work[sel] = c;
                    commit(false);
                } catch (NumberFormatException ignored) {}
            }
        });
        hr.addView(hex, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        hl.topMargin = dp(12);
        v.addView(hr, hl);
    }

    private void buildSwatches(LinearLayout v) {
        TextView pl = text(10, Fx.TEXT_DIM, true);
        pl.setText("ATALHOS");
        pl.setPadding(0, dp(14), 0, dp(6));
        v.addView(pl);
        LinearLayout row = new LinearLayout(act);
        for (int i = 0; i < swatches.length; i++) {
            final int c = swatches[i];
            View sw = new View(act);
            sw.setBackground(new ChamferDrawable(c, 0x55FFFFFF, Math.max(1, dp(1)), dp(5)));
            sw.setOnClickListener(x -> {
                sfx.play(Sfx.TAP);
                work[0] = c | 0xFF000000;
                select(0);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(30), 1f);
            lp.rightMargin = i == swatches.length - 1 ? 0 : dp(5);
            row.addView(sw, lp);
        }
        v.addView(row);
    }

    private void buildPresets(LinearLayout v) {
        // ── temas prontos
        TextView pl = text(10, Fx.TEXT_DIM, true);
        pl.setText("TEMAS PRONTOS");
        pl.setPadding(0, dp(14), 0, dp(6));
        v.addView(pl);
        HorizontalScrollView hs = new HorizontalScrollView(act);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = new LinearLayout(act);
        for (int i = 0; i < Fx.PRESETS.length; i++) {
            final int[] p = Fx.PRESETS[i];
            TextView chip = text(11, p[0], true);
            chip.setText(Fx.PRESET_NAMES[i]);
            chip.setPadding(dp(12), dp(9), dp(12), dp(9));
            chip.setBackground(new ChamferDrawable(p[3], p[1], Math.max(1, dp(1)), dp(7)));
            chip.setOnClickListener(x -> {
                sfx.play(Sfx.GRANT);
                System.arraycopy(p, 0, work, 0, 4);
                select(sel);
            });
            LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            cl.rightMargin = dp(6);
            chips.addView(chip, cl);
        }
        hs.addView(chips);
        v.addView(hs);
    }

    private void select(int idx) {
        sel = idx;
        Color.colorToHSV(work[sel], hsv);
        commit(false);
        syncHex();
    }

    /** Atualiza tudo a partir do hsv atual. fromPicker=true quando veio da rodinha/barra. */
    private void commit(boolean fromPicker) {
        if (fromPicker) {
            work[sel] = Color.HSVToColor(hsv);
            syncHex();
        }
        wheel.set(hsv[0], hsv[1], hsv[2], work[sel]);
        bar.set(hsv, work[sel]);
        if (preview != null) preview.invalidate();
        if (single) {
            if (live != null) live.pick(work[0]);
            return;
        }
        for (int i = 0; i < 4; i++) {
            boolean on = i == sel;
            tabs[i].setBackground(new ChamferDrawable(work[i], on ? Color.WHITE : 0x44FFFFFF,
                    on ? dp(2) : Math.max(1, dp(1)), dp(7)));
            tabs[i].setTextColor(Fx.luma(work[i]) > 0.55f ? 0xFF0A0A0A : Color.WHITE);
        }
    }

    private void syncHex() {
        syncingHex = true;
        hex.setText(Fx.hex(work[sel]));
        hex.setSelection(hex.getText().length());
        syncingHex = false;
    }

    // ───────────────────────── views

    /** Mini HUD com as 4 cores, pra ver o resultado antes de aplicar. */
    private final class PreviewView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        PreviewView(Context c) {
            super(c);
            p.setTypeface(Fx.MONO_B);
        }

        @Override protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            p.setStyle(Paint.Style.FILL);
            p.setColor(work[3]);
            c.drawRect(0, 0, w, h, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1, dp(1)));
            p.setColor(Fx.alpha(work[0], 0x55));
            c.drawRect(1, 1, w - 1, h - 1, p);
            p.setStyle(Paint.Style.FILL);

            p.setTextSize(30 * d);
            p.setColor(work[0]);
            float base = h / 2f + 11 * d;
            c.drawText("22:19", dp(12), base, p);
            float x = dp(12) + p.measureText("22:19") + dp(4);
            p.setTextSize(13 * d);
            p.setColor(work[1]);
            c.drawText(":47  E9 1C", x, base, p);
            p.setColor(work[2]);
            p.setTextAlign(Paint.Align.RIGHT);
            c.drawText("PWR 12%", w - dp(12), dp(20), p);
            p.setTextAlign(Paint.Align.LEFT);
            for (int i = 0; i < 10; i++) {
                p.setColor(i < 2 ? work[2] : Fx.alpha(work[0], 0x22));
                float sx = w - dp(12) - (10 - i) * 7 * d;
                c.drawRect(sx, dp(28), sx + 5 * d, dp(36), p);
            }
        }
    }

    interface HueSat { void on(float h, float s); }
    interface Val { void on(float v); }

    /** Disco de matiz (ângulo) x saturação (distância do centro). */
    private final class WheelView extends View {
        HueSat listener;
        private float hue, sat, val = 1f;
        private int color;
        private float cx, cy, r;
        private final Paint disc = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint white = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dark = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint thumb = new Paint(Paint.ANTI_ALIAS_FLAG);

        WheelView(Context c) {
            super(c);
            ring.setStyle(Paint.Style.STROKE);
            ring.setStrokeWidth(Math.max(1, dp(1)));
            ring.setColor(Fx.PRI_DIM);
            thumb.setStrokeWidth(dp(2));
        }

        void set(float h, float s, float v, int c) {
            hue = h; sat = s; val = v; color = c;
            invalidate();
        }

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
            cx = w / 2f;
            cy = h / 2f;
            r = Math.min(w, h) / 2f - dp(14);
            disc.setShader(new SweepGradient(cx, cy, new int[]{
                    0xFFFF0000, 0xFFFFFF00, 0xFF00FF00, 0xFF00FFFF,
                    0xFF0000FF, 0xFFFF00FF, 0xFFFF0000}, null));
            white.setShader(new RadialGradient(cx, cy, r, 0xFFFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        }

        @Override protected void onDraw(Canvas c) {
            c.drawCircle(cx, cy, r, disc);
            c.drawCircle(cx, cy, r, white);
            dark.setColor(Color.argb(Math.round((1f - val) * 255), 0, 0, 0));
            c.drawCircle(cx, cy, r, dark);

            // moldura de "mira" estilo HUD
            c.drawCircle(cx, cy, r + dp(6), ring);
            float t = dp(8);
            c.drawLine(cx, cy - r - dp(12), cx, cy - r - dp(12) + t, ring);
            c.drawLine(cx, cy + r + dp(12), cx, cy + r + dp(12) - t, ring);
            c.drawLine(cx - r - dp(12), cy, cx - r - dp(12) + t, cy, ring);
            c.drawLine(cx + r + dp(12), cy, cx + r + dp(12) - t, cy, ring);

            double a = Math.toRadians(hue);
            float tx = cx + (float) Math.cos(a) * sat * r;
            float ty = cy + (float) Math.sin(a) * sat * r;
            thumb.setStyle(Paint.Style.FILL);
            thumb.setColor(color);
            c.drawCircle(tx, ty, dp(10), thumb);
            thumb.setStyle(Paint.Style.STROKE);
            thumb.setColor(Color.WHITE);
            c.drawCircle(tx, ty, dp(10), thumb);
            thumb.setColor(Color.BLACK);
            c.drawCircle(tx, ty, dp(12), thumb);
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            int act = e.getActionMasked();
            if (act == MotionEvent.ACTION_DOWN) {
                getParent().requestDisallowInterceptTouchEvent(true);
                sfx.play(Sfx.TAP);
            }
            if (act == MotionEvent.ACTION_DOWN || act == MotionEvent.ACTION_MOVE) {
                float dx = e.getX() - cx, dy = e.getY() - cy;
                float s = Math.min(1f, (float) Math.hypot(dx, dy) / r);
                float h = (float) Math.toDegrees(Math.atan2(dy, dx));
                if (h < 0) h += 360f;
                if (listener != null) listener.on(h, s);
                return true;
            }
            if (act == MotionEvent.ACTION_UP) sfx.play(Sfx.KEY);
            return true;
        }
    }

    /** Barra de brilho: do preto até a cor cheia. */
    private final class ValueBar extends View {
        Val listener;
        private float val = 1f;
        private int color;
        private final float[] full = new float[3];
        private final Paint grad = new Paint();
        private final Paint thumb = new Paint(Paint.ANTI_ALIAS_FLAG);

        ValueBar(Context c) {
            super(c);
            thumb.setStyle(Paint.Style.STROKE);
            thumb.setStrokeWidth(dp(2));
        }

        void set(float[] hsv, int c) {
            val = hsv[2];
            color = c;
            full[0] = hsv[0];
            full[1] = hsv[1];
            full[2] = 1f;
            if (getWidth() > 0) {
                grad.setShader(new LinearGradient(0, 0, getWidth(), 0,
                        Color.BLACK, Color.HSVToColor(full), Shader.TileMode.CLAMP));
            }
            invalidate();
        }

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
            grad.setShader(new LinearGradient(0, 0, w, 0,
                    Color.BLACK, Color.HSVToColor(full), Shader.TileMode.CLAMP));
        }

        @Override protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            c.drawRect(0, dp(6), w, h - dp(6), grad);
            float x = Math.max(dp(3), Math.min(w - dp(3), val * w));
            thumb.setColor(Color.WHITE);
            c.drawRect(x - dp(3), dp(1), x + dp(3), h - dp(1), thumb);
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            int act = e.getActionMasked();
            if (act == MotionEvent.ACTION_DOWN) getParent().requestDisallowInterceptTouchEvent(true);
            if (act == MotionEvent.ACTION_DOWN || act == MotionEvent.ACTION_MOVE) {
                float v = Math.max(0f, Math.min(1f, e.getX() / getWidth()));
                if (listener != null) listener.on(v);
            }
            if (act == MotionEvent.ACTION_UP) sfx.play(Sfx.KEY);
            return true;
        }
    }
}
