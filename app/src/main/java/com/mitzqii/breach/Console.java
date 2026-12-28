package com.mitzqii.breach;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.drawable.ColorDrawable;
import android.text.InputType;
import android.text.SpannableStringBuilder;
import android.text.style.ForegroundColorSpan;
import android.util.TypedValue;
import android.view.KeyEvent;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Janela do terminal ROOT. Nada anima aqui: só trabalha quando você digita. */
final class Console {
    private static final String[] ATALHO = {"ajuda", "contrato", "feito", "sexta", "sorte", "nivel", "moeda", "matrix", "neofetch", "tema"};
    private final Activity a; private final Sfx sfx; private final Comandos cmd; private final String prompt; private final Dialog d; private final TextView saida; private final ScrollView rola; private final SpannableStringBuilder texto = new SpannableStringBuilder();

    Console(Activity a, Sfx sfx, Comandos cmd, String runner) {
        this.a = a; this.sfx = sfx; this.cmd = cmd; prompt = runner + "@breach:~# "; d = new Dialog(a, R.style.Theme_Breach_Dialog); d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout v = new LinearLayout(a); v.setOrientation(LinearLayout.VERTICAL); v.setPadding(dp(14), dp(12), dp(14), dp(12)); v.setBackground(new ChamferDrawable(Fx.BG, Fx.PRI, Math.max(1, dp(1.5f)), dp(12)));
        TextView t = tv(11, Fx.PRI); t.setText("ROOT.SHELL // TTY7K"); t.setTypeface(Fx.MONO_B); v.addView(t);
        rola = new ScrollView(a); saida = tv(13, Fx.SEC); saida.setLineSpacing(0, 1.15f); saida.setTextIsSelectable(true); saida.setPadding(0, dp(8), 0, dp(8)); rola.addView(saida); v.addView(rola, new LinearLayout.LayoutParams(-1, 0, 1f));
        HorizontalScrollView hs = new HorizontalScrollView(a); hs.setHorizontalScrollBarEnabled(false); LinearLayout at = new LinearLayout(a);
        for (String s : ATALHO) { TextView b = tv(12, Fx.PRI); b.setTypeface(Fx.MONO_B); b.setText(s); b.setGravity(android.view.Gravity.CENTER); b.setMinHeight(dp(40)); b.setPadding(dp(12), 0, dp(12), 0); b.setBackground(new ChamferDrawable(Fx.PANEL, Fx.PRI_DIM, Math.max(1, dp(1)), dp(5))); b.setOnClickListener(x -> manda(s)); LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-2, dp(40)); l.rightMargin = dp(6); at.addView(b, l); }
        hs.addView(at); v.addView(hs);
        EditText e = new EditText(a); e.setTypeface(Fx.MONO); e.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15); e.setTextColor(Fx.PRI); e.setHintTextColor(Fx.TEXT_DIM); e.setHint("digite um comando"); e.setSingleLine(true); e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS); e.setImeOptions(EditorInfo.IME_ACTION_SEND | EditorInfo.IME_FLAG_NO_EXTRACT_UI); e.setBackground(new ChamferDrawable(Fx.PANEL, Fx.PRI_DIM, Math.max(1, dp(1)), dp(6))); e.setPadding(dp(10), dp(10), dp(10), dp(10));
        e.setOnEditorActionListener((x, id, ev) -> { if (ev != null && ev.getAction() != KeyEvent.ACTION_DOWN) return true; String s = e.getText().toString(); e.setText(""); if (!s.trim().isEmpty()) manda(s); return true; });
        LinearLayout.LayoutParams el = new LinearLayout.LayoutParams(-1, -2); el.topMargin = dp(8); v.addView(e, el);
        d.setContentView(v, new ViewGroup.LayoutParams(-1, -1)); Window w = d.getWindow();
        if (w != null) { w.setBackgroundDrawable(new ColorDrawable(0)); android.util.DisplayMetrics m = a.getResources().getDisplayMetrics(); w.setLayout(Math.round(m.widthPixels * .94f), Math.round(m.heightPixels * .62f)); w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE | WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN); }
    }
    void abre() { poe("BREACH//OS 1.8 // modo root\n", Fx.TEXT_DIM); poe("sexta: " + cmd.sexta("oi") + "\n\n", 0xFFFF5FA8); poe("digite ajuda, ou use os botões.\n", Fx.SEC); d.show(); }
    private void manda(String s) {
        sfx.play(Sfx.KEY); String o = cmd.roda(s);
        if (o.equals(Comandos.LIMPA)) { texto.clear(); saida.setText(""); return; } if (o.equals(Comandos.SAI)) { d.dismiss(); return; }
        poe("\n" + prompt, Fx.PRI); poe(s.trim() + "\n", Fx.SEC); poe(o + "\n", o.startsWith("sexta:") ? 0xFFFF5FA8 : Fx.SEC);
    }
    private void poe(String s, int cor) {
        int i = texto.length(); texto.append(s); texto.setSpan(new ForegroundColorSpan(cor), i, texto.length(), 0); if (texto.length() > 12000) texto.delete(0, texto.length() - 8000); saida.setText(texto); rola.post(() -> rola.scrollTo(0, saida.getHeight()));
    }
    private TextView tv(float sp, int cor) { TextView t = new TextView(a); t.setTypeface(Fx.MONO); t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp); t.setTextColor(cor); return t; }
    private int dp(float v) { return Math.round(v * a.getResources().getDisplayMetrics().density); }
}
