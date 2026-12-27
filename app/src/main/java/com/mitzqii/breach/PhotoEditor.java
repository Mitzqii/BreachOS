package com.mitzqii.breach;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.drawable.StateListDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import java.util.Locale;

/** IMG.FEED: escolher foto, efeito, cor e opacidade da camada de cada porta-retrato. */
final class PhotoEditor {

    interface Host {
        void pickPhoto(int slot);
        void removePhoto(int slot);
        boolean hasPhoto(int slot);
        int fx(int slot);
        int color(int slot);
        float opacity(int slot);
        /** save=false: só prévia ao vivo. */
        void setStyle(int slot, int fx, int color, float opacity, boolean save);
        int motion(int slot);
        void setMotion(int slot, int motion);
        void crop(int slot);
    }

    static final String[] SLOT_NAMES = {"01 // TOPO (com HP)", "02 // MONITOR"};

    private final Activity act;
    private final Sfx sfx;
    private final Host host;
    private final float d;
    private final TextView[][] fxChips = new TextView[2][PhotoFrame.FX_NAMES.length];
    private final TextView[][] moChips = new TextView[2][PhotoFrame.MOTION_NAMES.length];
    private final TextView[] photoStatus = new TextView[2];
    private final TextView[] colorBtn = new TextView[2];
    private final TextView[] opLabel = new TextView[2];

    PhotoEditor(Activity a, Sfx sfx, Host host) {
        this.act = a;
        this.sfx = sfx;
        this.host = host;
        this.d = a.getResources().getDisplayMetrics().density;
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

    private TextView chip(String label) {
        TextView t = text(11, Fx.PRI, true);
        t.setText(label);
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        t.setPadding(dp(6), dp(9), dp(6), dp(9));
        return t;
    }

    private void styleChip(TextView t, boolean on) {
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_pressed},
                new ChamferDrawable(Fx.PRI, Fx.PRI, Math.max(1, dp(1)), dp(6)));
        s.addState(new int[]{}, new ChamferDrawable(on ? Fx.PRI : Fx.PRI_TINT, Fx.PRI_DIM, Math.max(1, dp(1)), dp(6)));
        t.setBackground(s);
        t.setTextColor(on ? new ColorStateList(new int[][]{{}}, new int[]{Fx.ON_PRI}) : Fx.pressText(Fx.PRI));
    }

    void show() {
        LinearLayout v = new LinearLayout(act);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setPadding(dp(20), dp(6), dp(20), dp(10));

        TextView info = text(10, Fx.TEXT_DIM, false);
        info.setText("> as mudanças aparecem ao vivo nos quadros.\n> toque num quadro = glitch. segure = este menu.");
        info.setLineSpacing(0, 1.3f);
        info.setPadding(0, 0, 0, dp(10));
        v.addView(info);

        for (int s = 0; s < 2; s++) {
            final int slot = s;
            LinearLayout box = new LinearLayout(act);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setPadding(dp(12), dp(12), dp(12), dp(12));
            box.setBackground(new ChamferDrawable(Fx.PANEL, Fx.PRI_DIM, Math.max(1, dp(1)), dp(10)));

            TextView title = text(13, Fx.PRI, true);
            title.setText("IMG.FEED " + SLOT_NAMES[s]);
            box.addView(title);
            photoStatus[s] = text(10, Fx.TEXT_DIM, false);
            photoStatus[s].setPadding(0, dp(4), 0, dp(8));
            box.addView(photoStatus[s]);

            LinearLayout pr = new LinearLayout(act);
            TextView pick = chip("TROCAR FOTO…");
            styleChip(pick, true);
            pick.setOnClickListener(x -> {
                sfx.play(Sfx.TAP);
                host.pickPhoto(slot);
            });
            TextView rm = chip("REMOVER");
            styleChip(rm, false);
            rm.setOnClickListener(x -> {
                sfx.play(Sfx.DENY);
                host.removePhoto(slot);
                refresh();
            });
            LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            half.rightMargin = dp(6);
            pr.addView(pick, half);
            pr.addView(rm, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            box.addView(pr);
            TextView crop = chip("✂ ENQUADRAR / ZOOM / GIRAR…");
            styleChip(crop, false);
            crop.setOnClickListener(x -> {
                sfx.play(Sfx.MENU);
                host.crop(slot);
            });
            LinearLayout.LayoutParams cpl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            cpl.topMargin = dp(6);
            box.addView(crop, cpl);

            box.addView(label("EFEITO DA CAMADA"));
            LinearLayout fr = null;
            for (int f = 0; f < PhotoFrame.FX_NAMES.length; f++) {
                if (f % 3 == 0) {
                    fr = new LinearLayout(act);
                    LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT);
                    rlp.bottomMargin = dp(4);
                    box.addView(fr, rlp);
                }
                final int fx = f;
                TextView c = chip(PhotoFrame.FX_NAMES[f]);
                c.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
                c.setOnClickListener(x -> {
                    sfx.play(Sfx.TAP);
                    host.setStyle(slot, fx, host.color(slot), host.opacity(slot), true);
                    refresh();
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                lp.rightMargin = f % 3 == 2 ? 0 : dp(4);
                fr.addView(c, lp);
                fxChips[s][f] = c;
            }

            box.addView(label("MOVIMENTO DA FOTO"));
            LinearLayout mr = new LinearLayout(act);
            for (int m = 0; m < PhotoFrame.MOTION_NAMES.length; m++) {
                final int mo = m;
                TextView c = chip(PhotoFrame.MOTION_NAMES[m]);
                c.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
                c.setOnClickListener(x -> {
                    sfx.play(Sfx.TAP);
                    host.setMotion(slot, mo);
                    refresh();
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                lp.rightMargin = m == PhotoFrame.MOTION_NAMES.length - 1 ? 0 : dp(4);
                mr.addView(c, lp);
                moChips[s][m] = c;
            }
            box.addView(mr);

            opLabel[s] = label("");
            box.addView(opLabel[s]);
            SeekBar op = new SeekBar(act);
            op.setMax(100);
            op.setProgress(Math.round(host.opacity(slot) * 100));
            op.setProgressTintList(ColorStateList.valueOf(Fx.PRI));
            op.setThumbTintList(ColorStateList.valueOf(Fx.PRI));
            op.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(SeekBar sb, int p, boolean user) {
                    if (!user) return;
                    host.setStyle(slot, host.fx(slot), host.color(slot), p / 100f, false);
                    opLabel[slot].setText(String.format(Locale.US, "OPACIDADE DA CAMADA  %d%%", p));
                }
                @Override public void onStartTrackingTouch(SeekBar sb) {}
                @Override public void onStopTrackingTouch(SeekBar sb) {
                    host.setStyle(slot, host.fx(slot), host.color(slot), sb.getProgress() / 100f, true);
                    sfx.play(Sfx.KEY);
                }
            });
            box.addView(op);

            box.addView(label("COR DA CAMADA"));
            colorBtn[s] = chip("");
            colorBtn[s].setOnClickListener(x -> pickColor(slot));
            box.addView(colorBtn[s], new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));

            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            bl.bottomMargin = dp(10);
            v.addView(box, bl);
        }
        refresh();

        ScrollView sv = new ScrollView(act);
        sv.addView(v);
        new AlertDialog.Builder(act, R.style.Theme_Breach_Dialog)
                .setTitle("IMG.FEED")
                .setView(sv)
                .setPositiveButton("Fechar", (dlg, w) -> sfx.play(Sfx.CLOSE))
                .show();
    }

    private TextView label(String s) {
        TextView t = text(10, Fx.TEXT_DIM, true);
        t.setText(s);
        t.setPadding(0, dp(12), 0, dp(6));
        return t;
    }

    private void pickColor(final int slot) {
        sfx.play(Sfx.MENU);
        final int before = host.color(slot);
        int[] sw = {Fx.PRI, Fx.SEC, Fx.ALERT, 0xFF9BBC0F, 0xFFFF2BD6, 0xFF00E5FF, 0xFFFFFFFF, 0xFF000000};
        ColorEditor.pickOne(act, sfx, before, "COR // IMG.FEED " + (slot + 1), sw,
                c -> host.setStyle(slot, host.fx(slot), c, host.opacity(slot), false),
                c -> {
                    sfx.play(Sfx.GRANT);
                    host.setStyle(slot, host.fx(slot), c, host.opacity(slot), true);
                    refresh();
                },
                () -> host.setStyle(slot, host.fx(slot), before, host.opacity(slot), false));
    }

    void refresh() {
        for (int s = 0; s < 2; s++) {
            if (photoStatus[s] == null) continue;
            boolean has = host.hasPhoto(s);
            photoStatus[s].setText(has ? "FOTO CARREGADA // " + PhotoFrame.FX_NAMES[host.fx(s)] : "SEM FOTO // NO SIGNAL");
            photoStatus[s].setTextColor(has ? Fx.SEC : Fx.TEXT_DIM);
            for (int f = 0; f < fxChips[s].length; f++) styleChip(fxChips[s][f], f == host.fx(s));
            for (int m = 0; m < moChips[s].length; m++) styleChip(moChips[s][m], m == host.motion(s));
            opLabel[s].setText(String.format(Locale.US, "OPACIDADE DA CAMADA  %d%%", Math.round(host.opacity(s) * 100)));
            int c = host.color(s);
            colorBtn[s].setText("■  #" + Fx.hex(c) + "   (toque pra mudar)");
            colorBtn[s].setTextColor(Fx.luma(c) > 0.55f ? 0xFF0A0A0A : 0xFFFFFFFF);
            colorBtn[s].setBackground(new ChamferDrawable(c, Fx.PRI, Math.max(1, dp(1)), dp(6)));
        }
    }
}
