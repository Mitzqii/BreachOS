package com.mitzqii.breach;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.drawable.ColorDrawable;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Minijogo Breach Protocol: matriz 5x5 de códigos. Começa na linha de cima; cada escolha alterna
 * entre coluna e linha. Monte as sequências dos daemons no buffer antes do tempo acabar.
 */
final class BreachGame {
    private static final int N = 5, BUFFER = 6;
    private static final long TIME_MS = 30_000;

    interface Done { void done(int uploaded, int total); }

    private final Activity act;
    private final Sfx sfx;
    private final SharedPreferences prefs;
    private final Done done;
    private final float d;
    private final Random rnd = new Random();
    private final Handler ui = new Handler(Looper.getMainLooper());

    private final String[][] grid = new String[N][N];
    private final boolean[][] used = new boolean[N][N];
    private final TextView[][] cells = new TextView[N][N];
    private final List<String> buffer = new ArrayList<>();
    private final List<String[]> daemons = new ArrayList<>();
    private final TextView[] bufCells = new TextView[BUFFER];
    private final List<TextView> daemonViews = new ArrayList<>();
    private TextView status;
    private ProgressBar timer;
    private AlertDialog dialog;

    private boolean rowMode = true;   // true = escolhe na linha 'line'; false = na coluna 'line'
    private int line = 0;
    private long startedAt = 0;
    private boolean over;

    BreachGame(Activity a, Sfx sfx, SharedPreferences prefs, Done done) {
        this.act = a;
        this.sfx = sfx;
        this.prefs = prefs;
        this.done = done;
        this.d = a.getResources().getDisplayMetrics().density;
        generate();
    }

    private int dp(float v) { return Math.round(v * d); }

    /** Gera a matriz e daemons que com certeza têm solução (tirados de um caminho válido). */
    private void generate() {
        for (int r = 0; r < N; r++)
            for (int c = 0; c < N; c++) grid[r][c] = Fx.CODES[rnd.nextInt(Fx.CODES.length)];
        List<String> path = new ArrayList<>();
        boolean[][] taken = new boolean[N][N];
        int r = 0, c = rnd.nextInt(N);
        boolean row = true;
        for (int i = 0; i < BUFFER; i++) {
            taken[r][c] = true;
            path.add(grid[r][c]);
            int tries = 0;
            if (row) { // próxima escolha: na coluna c
                int nr;
                do { nr = rnd.nextInt(N); } while ((taken[nr][c]) && ++tries < 20);
                r = nr;
            } else {
                int nc;
                do { nc = rnd.nextInt(N); } while ((taken[r][nc]) && ++tries < 20);
                c = nc;
            }
            row = !row;
        }
        daemons.add(new String[]{path.get(0), path.get(1)});
        daemons.add(new String[]{path.get(2), path.get(3), path.get(4)});
    }

    private TextView text(float sp, int color, boolean bold) {
        TextView t = new TextView(act);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setTypeface(bold ? Fx.MONO_B : Fx.MONO);
        t.setIncludeFontPadding(false);
        return t;
    }

    void show() {
        LinearLayout v = new LinearLayout(act);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setPadding(dp(16), dp(6), dp(16), dp(10));

        status = text(10, Fx.TEXT_DIM, true);
        status.setText("> comece por um código da LINHA de cima. o tempo corre a partir do 1º toque.");
        status.setLineSpacing(0, 1.3f);
        v.addView(status);

        timer = new ProgressBar(act, null, android.R.attr.progressBarStyleHorizontal);
        timer.setMax(1000);
        timer.setProgress(1000);
        timer.setProgressTintList(android.content.res.ColorStateList.valueOf(Fx.PRI));
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(8));
        tl.setMargins(0, dp(8), 0, dp(10));
        v.addView(timer, tl);

        // matriz
        LinearLayout matrix = new LinearLayout(act);
        matrix.setOrientation(LinearLayout.VERTICAL);
        matrix.setPadding(dp(8), dp(8), dp(8), dp(8));
        matrix.setBackground(new ChamferDrawable(Fx.PANEL, Fx.PRI_DIM, Math.max(1, dp(1)), dp(10)));
        for (int r = 0; r < N; r++) {
            LinearLayout row = new LinearLayout(act);
            for (int c = 0; c < N; c++) {
                final int rr = r, cc = c;
                TextView t = text(16, Fx.PRI, true);
                t.setGravity(Gravity.CENTER);
                t.setText(grid[r][c]);
                t.setPadding(0, dp(9), 0, dp(9));
                t.setOnClickListener(x -> pick(rr, cc));
                row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                cells[r][c] = t;
            }
            matrix.addView(row);
        }
        v.addView(matrix);

        // buffer
        TextView bl = text(10, Fx.TEXT_DIM, true);
        bl.setText("BUFFER");
        bl.setPadding(0, dp(12), 0, dp(6));
        v.addView(bl);
        LinearLayout buf = new LinearLayout(act);
        for (int i = 0; i < BUFFER; i++) {
            TextView t = text(13, Fx.SEC, true);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, dp(7), 0, dp(7));
            t.setBackground(new ChamferDrawable(0, Fx.SEC_DIM, Math.max(1, dp(1)), dp(5)));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.rightMargin = i == BUFFER - 1 ? 0 : dp(4);
            buf.addView(t, lp);
            bufCells[i] = t;
        }
        v.addView(buf);

        // daemons
        TextView dl = text(10, Fx.TEXT_DIM, true);
        dl.setText("DAEMONS PRA INSTALAR");
        dl.setPadding(0, dp(12), 0, dp(6));
        v.addView(dl);
        String[] names = {"DATAMINE_V1  // +eddies", "ICEPICK  // derruba o ICE"};
        for (int i = 0; i < daemons.size(); i++) {
            TextView t = text(12, Fx.PRI, true);
            t.setPadding(dp(10), dp(8), dp(10), dp(8));
            t.setBackground(new ChamferDrawable(Fx.PRI_TINT, Fx.PRI_FAINT, Math.max(1, dp(1)), dp(6)));
            t.setTag(names[i]);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(5);
            v.addView(t, lp);
            daemonViews.add(t);
        }

        refresh();
        dialog = new AlertDialog.Builder(act, R.style.Theme_Breach_Dialog)
                .setTitle("BREACH PROTOCOL")
                .setView(v)
                .setNegativeButton("Desconectar", (dl2, w) -> finish(true))
                .setOnCancelListener(dl2 -> finish(true))
                .show();
        if (dialog.getWindow() != null) dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Fx.BG));
        sfx.play(Sfx.OPEN);
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (over || startedAt == 0) return;
            long left = TIME_MS - (SystemClock.uptimeMillis() - startedAt);
            timer.setProgress((int) Math.max(0, left * 1000 / TIME_MS));
            if (left <= 0) {
                status.setText("> TEMPO ESGOTADO. o ICE te pegou.");
                finish(false);
                return;
            }
            if (left < 8000) timer.setProgressTintList(android.content.res.ColorStateList.valueOf(Fx.ALERT));
            ui.postDelayed(this, 100);
        }
    };

    private boolean allowed(int r, int c) {
        if (over || used[r][c] || buffer.size() >= BUFFER) return false;
        return rowMode ? r == line : c == line;
    }

    private void pick(int r, int c) {
        if (!allowed(r, c)) {
            sfx.play(Sfx.DENY);
            return;
        }
        if (startedAt == 0) {
            startedAt = SystemClock.uptimeMillis();
            ui.post(tick);
        }
        sfx.play(Sfx.TAP);
        used[r][c] = true;
        buffer.add(grid[r][c]);
        line = rowMode ? c : r;
        rowMode = !rowMode;
        refresh();
        int ok = uploaded();
        if (ok == daemons.size()) {
            status.setText("> TODOS OS DAEMONS INSTALADOS. acesso total.");
            finish(false);
        } else if (buffer.size() >= BUFFER) {
            status.setText("> BUFFER CHEIO. " + ok + "/" + daemons.size() + " daemons instalados.");
            finish(false);
        }
    }

    private int uploaded() {
        int n = 0;
        for (String[] dm : daemons) if (contains(dm)) n++;
        return n;
    }

    private boolean contains(String[] seq) {
        for (int i = 0; i + seq.length <= buffer.size(); i++) {
            boolean ok = true;
            for (int k = 0; k < seq.length; k++) if (!buffer.get(i + k).equals(seq[k])) { ok = false; break; }
            if (ok) return true;
        }
        return false;
    }

    /** Quanto do começo do daemon já bate com o fim do buffer (pra mostrar o progresso). */
    private int progress(String[] seq) {
        if (contains(seq)) return seq.length;
        for (int k = Math.min(seq.length - 1, buffer.size()); k > 0; k--) {
            boolean ok = true;
            for (int i = 0; i < k; i++) if (!buffer.get(buffer.size() - k + i).equals(seq[i])) { ok = false; break; }
            if (ok) return k;
        }
        return 0;
    }

    private void refresh() {
        for (int r = 0; r < N; r++) {
            for (int c = 0; c < N; c++) {
                TextView t = cells[r][c];
                boolean inLine = !over && (rowMode ? r == line : c == line);
                if (used[r][c]) {
                    t.setText("[  ]");
                    t.setTextColor(Fx.TEXT_DIM);
                    t.setBackground(null);
                } else {
                    t.setText(grid[r][c]);
                    t.setTextColor(inLine ? Fx.ON_PRI : Fx.PRI);
                    t.setBackground(inLine ? new ColorDrawable(Fx.alpha(Fx.PRI, 0xCC)) : null);
                }
            }
        }
        for (int i = 0; i < BUFFER; i++) bufCells[i].setText(i < buffer.size() ? buffer.get(i) : "");
        for (int i = 0; i < daemons.size(); i++) {
            String[] dm = daemons.get(i);
            int p = progress(dm);
            StringBuilder sb = new StringBuilder();
            for (int k = 0; k < dm.length; k++) sb.append(k < p ? "▣" : "").append(dm[k]).append("  ");
            boolean full = p == dm.length;
            daemonViews.get(i).setText((full ? "✓ " : "") + sb + "   " + daemonViews.get(i).getTag());
            daemonViews.get(i).setTextColor(full ? Fx.SEC : Fx.PRI);
        }
    }

    private void finish(boolean quit) {
        if (over) return;
        over = true;
        ui.removeCallbacks(tick);
        refresh();
        int ok = uploaded();
        if (!quit) {
            sfx.play(ok == daemons.size() ? Sfx.GRANT : (ok > 0 ? Sfx.MENU : Sfx.DENY));
            if (ok == daemons.size()) prefs.edit().putInt("breach_wins", prefs.getInt("breach_wins", 0) + 1).apply();
            prefs.edit().putInt("breach_runs", prefs.getInt("breach_runs", 0) + 1).apply();
            status.setText(status.getText() + String.format(Locale.US, "\n> placar: %d breaches completos.",
                    prefs.getInt("breach_wins", 0)));
            status.setTextColor(ok == daemons.size() ? Fx.SEC : Fx.ALERT);
        }
        if (done != null) done.done(ok, daemons.size());
    }
}
