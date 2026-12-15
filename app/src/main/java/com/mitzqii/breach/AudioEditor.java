package com.mitzqii.breach;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

/** SYS.AUDIO: volume + trocar cada efeito por um MP3 seu (ou voltar pro sintetizado). */
final class AudioEditor {

    interface Picker { void pick(int slot); }

    private final Activity act;
    private final Sfx sfx;
    private final Picker picker;
    private final float d;
    private final TextView[] status = new TextView[Sfx.COUNT];
    private final TextView[] resets = new TextView[Sfx.COUNT];

    AudioEditor(Activity a, Sfx sfx, Picker picker) {
        this.act = a;
        this.sfx = sfx;
        this.picker = picker;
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

    private TextView chip(String label, boolean solid) {
        TextView t = text(11, Fx.PRI, true);
        t.setTextColor(Fx.pressText(solid ? Fx.ON_PRI : Fx.PRI));
        t.setText(label);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(10), dp(8), dp(10), dp(8));
        android.graphics.drawable.StateListDrawable s = new android.graphics.drawable.StateListDrawable();
        s.addState(new int[]{android.R.attr.state_pressed},
                new ChamferDrawable(Fx.PRI, Fx.PRI, Math.max(1, dp(1)), dp(6)));
        s.addState(new int[]{}, new ChamferDrawable(solid ? Fx.PRI : Fx.PRI_TINT, Fx.PRI_DIM, Math.max(1, dp(1)), dp(6)));
        t.setBackground(s);
        if (solid) t.setTextColor(new ColorStateList(new int[][]{{}}, new int[]{Fx.ON_PRI}));
        return t;
    }

    void show() {
        LinearLayout v = new LinearLayout(act);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setPadding(dp(20), dp(6), dp(20), dp(10));

        TextView vl = text(10, Fx.TEXT_DIM, true);
        vl.setText("VOLUME DOS EFEITOS");
        v.addView(vl);
        SeekBar vol = new SeekBar(act);
        vol.setMax(100);
        vol.setProgress(Math.round(sfx.volume * 100));
        vol.setProgressTintList(ColorStateList.valueOf(Fx.PRI));
        vol.setThumbTintList(ColorStateList.valueOf(Fx.PRI));
        vol.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean user) {
                if (user) sfx.setVolume(p / 100f);
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) { sfx.test(Sfx.TAP); }
        });
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        sl.setMargins(0, dp(6), 0, dp(10));
        v.addView(vol, sl);

        TextView info = text(10, Fx.TEXT_DIM, false);
        info.setText("> MP3 curtinho funciona melhor (até ~3 s, máx 1,5 MB).\n"
                + "> Os efeitos ficam mudos com o celular no silencioso.");
        info.setLineSpacing(0, 1.3f);
        info.setPadding(0, 0, 0, dp(8));
        v.addView(info);

        for (int i = 0; i < Sfx.COUNT; i++) {
            final int slot = i;
            LinearLayout row = new LinearLayout(act);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(dp(10), dp(10), dp(10), dp(10));
            row.setBackground(new ChamferDrawable(Fx.PANEL, Fx.PRI_FAINT, Math.max(1, dp(1)), dp(8)));

            TextView name = text(12, Fx.PRI, true);
            name.setText(String.format(java.util.Locale.US, "%02d  %s", i + 1, Sfx.NAMES[i]));
            row.addView(name);
            status[i] = text(10, Fx.TEXT_DIM, false);
            status[i].setPadding(0, dp(4), 0, dp(8));
            status[i].setSingleLine(true);
            status[i].setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
            row.addView(status[i]);

            LinearLayout btns = new LinearLayout(act);
            TextView play = chip("▶ TESTAR", false);
            play.setOnClickListener(x -> sfx.test(slot));
            TextView mp3 = chip("MP3…", true);
            mp3.setOnClickListener(x -> picker.pick(slot));
            TextView rs = chip("↺ ORIGINAL", false);
            rs.setOnClickListener(x -> {
                sfx.reset(slot);
                refresh();
                rs.postDelayed(() -> sfx.test(slot), 250);
            });
            resets[i] = rs;
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            bl.rightMargin = dp(5);
            btns.addView(play, bl);
            btns.addView(mp3, new LinearLayout.LayoutParams(bl));
            LinearLayout.LayoutParams bl3 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.2f);
            btns.addView(rs, bl3);
            row.addView(btns);

            LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            rl.bottomMargin = dp(6);
            v.addView(row, rl);
        }
        refresh();

        ScrollView sv = new ScrollView(act);
        sv.addView(v);
        new AlertDialog.Builder(act, R.style.Theme_Breach_Dialog)
                .setTitle("SYS.AUDIO")
                .setView(sv)
                .setPositiveButton("Fechar", null)
                .show();
    }

    void refresh() {
        for (int i = 0; i < Sfx.COUNT; i++) {
            if (status[i] == null) continue;
            String n = sfx.customName(i);
            status[i].setText(n == null ? "SINTETIZADO // padrão do BREACH//OS" : "MP3 // " + n);
            status[i].setTextColor(n == null ? Fx.TEXT_DIM : Fx.SEC);
            resets[i].setAlpha(n == null ? 0.4f : 1f);
        }
    }
}
