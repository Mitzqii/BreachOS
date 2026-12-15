package com.mitzqii.breach;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.LauncherActivityInfo;
import android.content.pm.LauncherApps;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.os.UserHandle;
import android.provider.AlarmClock;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends Activity {

    private static final int MAX_FAVS = 8;
    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    private static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    // Configurações (segure o relógio pra abrir)
    private static final String[] PREF_KEYS = {"neon", "breach", "kbd", "scan", "sfx"};
    private static final boolean[] PREF_DEFAULTS = {true, true, false, true, true};
    private static final String[] PREF_LABELS = {
            "Ícones neon (tingidos de amarelo)",
            "Animação de breach ao abrir app",
            "Abrir teclado ao entrar na lista",
            "Scanlines + vinheta",
            "Efeitos sonoros",
    };

    private final Handler ui = new Handler(Looper.getMainLooper());
    private SharedPreferences prefs;
    private LauncherApps launcherApps;

    private final List<AppEntry> allApps = new ArrayList<>();
    private final Map<String, AppEntry> byKey = new HashMap<>();

    private HudView hud;
    private LinearLayout favContainer;
    private TextView favEmpty;
    private final TextView[] bufferCells = new TextView[6];
    private LinearLayout drawer;
    private TextView drawerTitle, drawerCount;
    private EditText search;
    private ListView list;
    private AppAdapter adapter;
    private FrameLayout breachOverlay;
    private TextView breachText;
    private ScanlineView scanlines;
    private GestureDetector gestures;
    private Sfx sfx;

    private boolean drawerOpen, breaching, launchedSomething, batteryRegistered;
    private int iconPx;

    // ───────────────────────── ciclo de vida

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("breach", MODE_PRIVATE);
        launcherApps = (LauncherApps) getSystemService(Context.LAUNCHER_APPS_SERVICE);
        iconPx = dp(28);
        Fx.apply(Fx.read(prefs));
        sfx = new Sfx(this);

        Window w = getWindow();
        w.setBackgroundDrawable(new ColorDrawable(Fx.BG));
        w.setStatusBarColor(Fx.BG);
        w.setNavigationBarColor(Fx.BG);
        if (Fx.luma(Fx.BG) > 0.6f) { // fundo claro (corajoso) = ícones escuros na barra de status
            w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                    | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        }

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Fx.BG);
        root.addView(buildHome(), new FrameLayout.LayoutParams(MATCH, MATCH));
        drawer = buildDrawer();
        drawer.setVisibility(View.GONE);
        root.addView(drawer, new FrameLayout.LayoutParams(MATCH, MATCH));
        breachOverlay = buildOverlay();
        root.addView(breachOverlay, new FrameLayout.LayoutParams(MATCH, MATCH));
        scanlines = new ScanlineView(this);
        root.addView(scanlines, new FrameLayout.LayoutParams(MATCH, MATCH));
        setContentView(root);

        gestures = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
                if (e1 == null || breaching) return false;
                float dy = e2.getY() - e1.getY();
                float dx = e2.getX() - e1.getX();
                if (Math.abs(dy) < Math.abs(dx) || Math.abs(dy) < dp(60)) return false;
                if (!drawerOpen) {
                    if (dy < 0) openDrawer();
                    else expandNotifications();
                    return true;
                }
                if (dy > 0 && vy > 1500 && listAtTop()) {
                    closeDrawer(true);
                    return true;
                }
                return false;
            }
        });

        launcherApps.registerCallback(pkgCallback, ui);
        applyPrefs();
        loadApps();
    }

    @Override protected void onResume() {
        super.onResume();
        hideBreach();
        hud.setRunning(true);
        hud.glitch();
        if (!batteryRegistered) {
            Intent sticky = registerReceiver(batteryReceiver, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            batteryRegistered = true;
            if (sticky != null) batteryReceiver.onReceive(this, sticky);
        }
        for (TextView cell : bufferCells) Fx.scramble(cell, Fx.randomCode(), 450);
    }

    @Override protected void onPause() {
        super.onPause();
        hud.setRunning(false);
        if (batteryRegistered) {
            unregisterReceiver(batteryReceiver);
            batteryRegistered = false;
        }
    }

    @Override protected void onStop() {
        super.onStop();
        if (launchedSomething) {
            launchedSomething = false;
            closeDrawer(false);
        }
        hideBreach();
    }

    @Override protected void onDestroy() {
        launcherApps.unregisterCallback(pkgCallback);
        sfx.release();
        super.onDestroy();
    }

    /** Apertou o botão Home com o launcher já aberto: fecha a lista. */
    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (drawerOpen) closeDrawer(true);
    }

    @SuppressWarnings("deprecation")
    @SuppressLint("MissingSuperCall")
    @Override public void onBackPressed() {
        if (drawerOpen) closeDrawer(true);
        // Launcher não "fecha" com o voltar. Não tem pra onde voltar, choom.
    }

    @Override public boolean dispatchTouchEvent(MotionEvent ev) {
        if (gestures != null) gestures.onTouchEvent(ev);
        return super.dispatchTouchEvent(ev);
    }

    // ───────────────────────── tela inicial

    private View buildHome() {
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setPadding(dp(18), dp(10), dp(18), dp(14));

        hud = new HudView(this);
        hud.setOnClickListener(x -> {
            sfx.play(Sfx.TAP);
            openAlarms();
        });
        hud.setOnLongClickListener(x -> {
            sfx.play(Sfx.MENU);
            showSettings();
            return true;
        });
        v.addView(hud, new LinearLayout.LayoutParams(MATCH, WRAP));

        v.addView(sectionHeader("// QUICKHACKS", "EXEC"));
        favContainer = new LinearLayout(this);
        favContainer.setOrientation(LinearLayout.VERTICAL);
        v.addView(favContainer, new LinearLayout.LayoutParams(MATCH, WRAP));

        favEmpty = text(12, Fx.TEXT_DIM, false);
        favEmpty.setText("> nenhum quickhack instalado.\n> abra a lista e segure um app pra fixar aqui.");
        favEmpty.setPadding(dp(4), dp(8), 0, dp(8));
        favEmpty.setLineSpacing(0, 1.3f);
        v.addView(favEmpty);

        v.addView(new View(this), new LinearLayout.LayoutParams(MATCH, 0, 1f));

        v.addView(sectionHeader("// BUFFER", "6 SLOTS"));
        LinearLayout buf = new LinearLayout(this);
        buf.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < bufferCells.length; i++) {
            TextView cell = text(14, Fx.SEC, true);
            cell.setGravity(Gravity.CENTER);
            cell.setText(Fx.randomCode());
            cell.setBackground(new ChamferDrawable(0, Fx.SEC_DIM, Math.max(1, dp(1)), dp(6)));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(36), 1f);
            lp.setMargins(i == 0 ? 0 : dp(4), 0, 0, 0);
            buf.addView(cell, lp);
            bufferCells[i] = cell;
            cell.setOnClickListener(x -> {
                x.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                sfx.play(Sfx.TAP);
                Fx.scramble((TextView) x, Fx.randomCode(), 250);
            });
        }
        v.addView(buf, new LinearLayout.LayoutParams(MATCH, WRAP));

        TextView jack = text(16, Fx.pressText(Fx.PRI), true);
        jack.setText("[ JACK IN ]");
        jack.setLetterSpacing(0.25f);
        jack.setGravity(Gravity.CENTER);
        jack.setPadding(0, dp(16), 0, dp(16));
        jack.setBackground(pressBg(
                new ChamferDrawable(Fx.PRI, Fx.PRI, dp(1), dp(12)),
                new ChamferDrawable(Fx.PRI_TINT, Fx.PRI, Math.max(1, dp(1.5f)), dp(12))));
        jack.setOnClickListener(x -> openDrawer());
        jack.setOnLongClickListener(x -> {
            showColors();
            return true;
        });
        LinearLayout.LayoutParams jl = new LinearLayout.LayoutParams(MATCH, WRAP);
        jl.topMargin = dp(14);
        v.addView(jack, jl);

        TextView hint = text(10, Fx.TEXT_DIM, false);
        hint.setText("↑ apps · ↓ notificações · segure o relógio: config · segure JACK IN: cores");
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, dp(8), 0, 0);
        v.addView(hint, new LinearLayout.LayoutParams(MATCH, WRAP));
        return v;
    }

    private void fillFavorites() {
        favContainer.removeAllViews();
        int i = 0;
        for (String key : favKeys()) {
            final AppEntry a = byKey.get(key);
            if (a == null) continue;
            Row row = makeRow();
            bindRow(row, a);
            row.meta.setText("▶ EXEC");
            row.root.setOnClickListener(v -> launch(a, v));
            row.root.setOnLongClickListener(v -> {
                showAppMenu(a);
                return true;
            });
            favContainer.addView(row.root, new LinearLayout.LayoutParams(MATCH, WRAP));
            i++;
        }
        favEmpty.setVisibility(i == 0 ? View.VISIBLE : View.GONE);
    }

    // ───────────────────────── lista de apps ("access point")

    private LinearLayout buildDrawer() {
        LinearLayout d = new LinearLayout(this);
        d.setOrientation(LinearLayout.VERTICAL);
        d.setBackgroundColor(Fx.BG);
        d.setPadding(dp(18), dp(14), dp(18), 0);
        d.setClickable(true); // engole toques pra não vazar pra tela de baixo

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        drawerTitle = text(15, Fx.PRI, true);
        drawerTitle.setLetterSpacing(0.15f);
        drawerTitle.setText("ACCESS POINT");
        head.addView(drawerTitle);
        View ln = new View(this);
        ln.setBackgroundColor(Fx.PRI_DIM);
        LinearLayout.LayoutParams lnp = new LinearLayout.LayoutParams(0, Math.max(1, dp(1)), 1f);
        lnp.setMargins(dp(10), 0, dp(10), 0);
        head.addView(ln, lnp);
        drawerCount = text(11, Fx.SEC, false);
        head.addView(drawerCount);
        d.addView(head, new LinearLayout.LayoutParams(MATCH, WRAP));

        LinearLayout sr = new LinearLayout(this);
        sr.setGravity(Gravity.CENTER_VERTICAL);
        sr.setPadding(dp(10), 0, dp(10), 0);
        sr.setBackground(new ChamferDrawable(Fx.PANEL, Fx.PRI_DIM, Math.max(1, dp(1)), dp(10)));
        TextView prompt = text(18, Fx.PRI, true);
        prompt.setText(">");
        sr.addView(prompt);
        search = new EditText(this);
        search.setBackground(null);
        search.setTypeface(Fx.MONO_B);
        search.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        search.setTextColor(Fx.PRI);
        search.setHintTextColor(Fx.TEXT_DIM);
        search.setHint("BUSCAR_NODE");
        search.setSingleLine(true);
        search.setImeOptions(EditorInfo.IME_ACTION_GO);
        search.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        search.setPadding(dp(10), dp(12), 0, dp(12));
        if (Build.VERSION.SDK_INT >= 29) {
            GradientDrawable cursor = new GradientDrawable();
            cursor.setColor(Fx.PRI);
            cursor.setSize(dp(9), dp(18)); // cursor de bloco, estilo terminal
            search.setTextCursorDrawable(cursor);
        }
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                if (c > 0 && drawerOpen) sfx.play(Sfx.KEY);
            }
            @Override public void afterTextChanged(Editable s) { adapter.filter(s.toString()); }
        });
        search.setOnEditorActionListener((tv, actionId, ev) -> {
            if (adapter.getCount() > 0) launch(adapter.getItem(0), null);
            return true;
        });
        sr.addView(search, new LinearLayout.LayoutParams(0, WRAP, 1f));
        LinearLayout.LayoutParams srp = new LinearLayout.LayoutParams(MATCH, WRAP);
        srp.setMargins(0, dp(12), 0, dp(6));
        d.addView(sr, srp);

        list = new ListView(this);
        adapter = new AppAdapter();
        list.setAdapter(adapter);
        list.setDivider(new ColorDrawable(Fx.PRI_FAINT));
        list.setDividerHeight(Math.max(1, dp(1)));
        list.setSelector(new ColorDrawable(0));
        list.setVerticalScrollBarEnabled(false);
        list.setOverScrollMode(View.OVER_SCROLL_NEVER);
        list.setClipToPadding(false);
        list.setPadding(0, 0, 0, dp(24));
        list.setOnItemClickListener((p, v, pos, id) -> launch(adapter.getItem(pos), v));
        list.setOnItemLongClickListener((p, v, pos, id) -> {
            showAppMenu(adapter.getItem(pos));
            return true;
        });
        list.setOnScrollListener(new android.widget.AbsListView.OnScrollListener() {
            @Override public void onScrollStateChanged(android.widget.AbsListView v, int state) {
                if (state == SCROLL_STATE_TOUCH_SCROLL) hideKeyboard();
            }
            @Override public void onScroll(android.widget.AbsListView v, int f, int vis, int total) {}
        });
        d.addView(list, new LinearLayout.LayoutParams(MATCH, 0, 1f));
        return d;
    }

    private void openDrawer() {
        if (drawerOpen) return;
        drawerOpen = true;
        sfx.play(Sfx.OPEN);
        hud.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        search.setText("");
        adapter.filter("");
        list.setSelection(0);
        drawer.animate().cancel();
        drawer.setVisibility(View.VISIBLE);
        drawer.setAlpha(0f);
        drawer.setTranslationY(dp(48));
        drawer.animate().alpha(1f).translationY(0).setDuration(170)
                .setInterpolator(new DecelerateInterpolator()).start();
        Fx.scramble(drawerTitle, "ACCESS POINT", 380);
        if (prefs.getBoolean("kbd", false)) {
            search.requestFocus();
            ui.postDelayed(() -> {
                InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
                if (imm != null && drawerOpen) imm.showSoftInput(search, InputMethodManager.SHOW_IMPLICIT);
            }, 120);
        }
    }

    private void closeDrawer(boolean animate) {
        if (!drawerOpen) return;
        drawerOpen = false;
        hideKeyboard();
        search.clearFocus();
        drawer.animate().cancel();
        if (animate) {
            sfx.play(Sfx.CLOSE);
            drawer.animate().alpha(0f).translationY(dp(48)).setDuration(140)
                    .withEndAction(() -> { if (!drawerOpen) drawer.setVisibility(View.GONE); })
                    .start();
        } else {
            drawer.setVisibility(View.GONE);
        }
        hud.glitch();
    }

    private boolean listAtTop() {
        if (list.getChildCount() == 0) return true;
        return list.getFirstVisiblePosition() == 0 && list.getChildAt(0).getTop() >= list.getPaddingTop();
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(search.getWindowToken(), 0);
    }

    final class AppAdapter extends BaseAdapter {
        private final List<AppEntry> shown = new ArrayList<>();

        void filter(String q) {
            String n = Fx.norm(q.trim());
            shown.clear();
            if (n.isEmpty()) {
                shown.addAll(allApps);
            } else {
                List<AppEntry> rest = new ArrayList<>();
                for (AppEntry a : allApps) {
                    if (a.norm.startsWith(n)) shown.add(a);           // começa com: primeiro
                    else if (a.norm.contains(n)) rest.add(a);         // contém: depois
                }
                shown.addAll(rest);
            }
            drawerCount.setText(String.format(Locale.US, "%03d NODES", shown.size()));
            notifyDataSetChanged();
        }

        @Override public int getCount() { return shown.size(); }
        @Override public AppEntry getItem(int i) { return shown.get(i); }
        @Override public long getItemId(int i) { return i; }

        @Override public View getView(int pos, View convert, ViewGroup parent) {
            Row r;
            if (convert == null) {
                r = makeRow();
                r.root.setTag(r);
            } else {
                r = (Row) convert.getTag();
            }
            AppEntry a = shown.get(pos);
            bindRow(r, a);
            boolean fav = favKeys().contains(a.key);
            r.meta.setText(fav ? "◆ QH" : (a.work ? "WORK" : ""));
            return r.root;
        }
    }

    // ───────────────────────── linhas (usadas na lista e nos quickhacks)

    static final class Row {
        LinearLayout root;
        TextView hex, label, meta;
        ImageView icon;
    }

    private Row makeRow() {
        Row r = new Row();
        r.root = new LinearLayout(this);
        r.root.setGravity(Gravity.CENTER_VERTICAL);
        r.root.setPadding(dp(6), dp(10), dp(8), dp(10));
        r.root.setBackground(pressBg(
                new ChamferDrawable(Fx.PRI, 0, 0, dp(8)),
                new ColorDrawable(0)));

        r.hex = text(11, Fx.pressText(Fx.SEC), true);
        r.hex.setDuplicateParentStateEnabled(true);
        r.root.addView(r.hex, new LinearLayout.LayoutParams(dp(30), WRAP));

        r.icon = new ImageView(this);
        r.icon.setDuplicateParentStateEnabled(true);
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(iconPx, iconPx);
        ip.rightMargin = dp(12);
        r.root.addView(r.icon, ip);

        r.label = text(15, Fx.pressText(Fx.PRI), true);
        r.label.setDuplicateParentStateEnabled(true);
        r.label.setSingleLine(true);
        r.label.setEllipsize(TextUtils.TruncateAt.END);
        r.label.setLetterSpacing(0.04f);
        r.root.addView(r.label, new LinearLayout.LayoutParams(0, WRAP, 1f));

        r.meta = text(10, Fx.pressText(Fx.TEXT_DIM), true);
        r.meta.setDuplicateParentStateEnabled(true);
        r.meta.setPadding(dp(8), 0, 0, 0);
        r.root.addView(r.meta);
        return r;
    }

    private void bindRow(Row r, AppEntry a) {
        r.hex.setText(a.code);
        r.label.setText(a.labelUpper);
        r.icon.setImageBitmap(a.icon);
        if (prefs.getBoolean("neon", true)) r.icon.setColorFilter(Fx.NEON);
        else r.icon.clearColorFilter();
    }

    // ───────────────────────── abrir apps (com o showzinho do breach)

    private FrameLayout buildOverlay() {
        FrameLayout o = new FrameLayout(this);
        o.setBackgroundColor(0xD9000000);
        o.setClickable(true);
        o.setVisibility(View.GONE);
        breachText = text(13, Fx.PRI, true);
        breachText.setLineSpacing(0, 1.35f);
        breachText.setPadding(dp(22), dp(18), dp(22), dp(18));
        breachText.setBackground(new ChamferDrawable(Fx.PANEL, Fx.PRI, Math.max(1, dp(1.5f)), dp(14)));
        o.addView(breachText, new FrameLayout.LayoutParams(WRAP, WRAP, Gravity.CENTER));
        return o;
    }

    private void launch(final AppEntry a, View src) {
        if (a == null || breaching) return;
        if (src != null) src.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
        Rect bounds = null;
        if (src != null) {
            int[] loc = new int[2];
            src.getLocationOnScreen(loc);
            bounds = new Rect(loc[0], loc[1], loc[0] + src.getWidth(), loc[1] + src.getHeight());
        }
        final Rect fb = bounds;
        if (!prefs.getBoolean("breach", true)) {
            sfx.play(Sfx.TAP);
            doLaunch(a, fb);
            return;
        }
        breaching = true;
        hideKeyboard();
        breachOverlay.setVisibility(View.VISIBLE);
        sfx.play(Sfx.BREACH);
        final String target = a.labelUpper.length() > 18 ? a.labelUpper.substring(0, 17) + "…" : a.labelUpper;
        ValueAnimator va = ValueAnimator.ofFloat(0f, 1f);
        va.setDuration(280);
        va.addUpdateListener(an -> {
            float f = (float) an.getAnimatedValue();
            int n = Math.round(f * 12);
            StringBuilder bar = new StringBuilder();
            for (int i = 0; i < 12; i++) bar.append(i < n ? '▓' : '░');
            breachText.setText("BREACH PROTOCOL // " + a.code + "\n"
                    + "TARGET  " + target + "\n"
                    + "[" + bar + "] " + Math.round(f * 100) + "%");
        });
        va.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator an) {
                breachText.setText("BREACH PROTOCOL // " + a.code + "\n"
                        + "TARGET  " + target + "\n"
                        + ">> ACCESS GRANTED");
                sfx.play(Sfx.GRANT);
                doLaunch(a, fb);
            }
        });
        va.start();
    }

    private void doLaunch(AppEntry a, Rect bounds) {
        try {
            launcherApps.startMainActivity(a.component, a.user, bounds, null);
            launchedSomething = true;
        } catch (Exception e) {
            hideBreach();
            sfx.play(Sfx.DENY);
            Toast.makeText(this, "ACESSO NEGADO: app indisponível", Toast.LENGTH_SHORT).show();
            loadApps();
        }
    }

    private void hideBreach() {
        breaching = false;
        if (breachOverlay != null) breachOverlay.setVisibility(View.GONE);
    }

    // ───────────────────────── menus

    private void showAppMenu(final AppEntry a) {
        if (a == null) return;
        sfx.play(Sfx.MENU);
        final boolean fav = favKeys().contains(a.key);
        String[] items = {
                fav ? "Remover dos QUICKHACKS" : "Fixar nos QUICKHACKS",
                "Info do app",
                "Desinstalar",
        };
        new AlertDialog.Builder(this, R.style.Theme_Breach_Dialog)
                .setTitle(a.labelUpper)
                .setItems(items, (dlg, which) -> {
                    if (which == 0) toggleFav(a);
                    else if (which == 1) {
                        try {
                            launcherApps.startAppDetailsActivity(a.component, a.user, null, null);
                        } catch (Exception ignored) {}
                    } else {
                        try {
                            Intent del = new Intent(Intent.ACTION_DELETE,
                                    Uri.parse("package:" + a.component.getPackageName()));
                            startActivity(del);
                        } catch (Exception e) {
                            Toast.makeText(this, "Não deu pra desinstalar daqui", Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .show();
    }

    private void showSettings() {
        final boolean[] cur = new boolean[PREF_KEYS.length];
        for (int i = 0; i < cur.length; i++) cur[i] = prefs.getBoolean(PREF_KEYS[i], PREF_DEFAULTS[i]);
        new AlertDialog.Builder(this, R.style.Theme_Breach_Dialog)
                .setTitle("SYS.CONFIG")
                .setMultiChoiceItems(PREF_LABELS, cur, (dlg, i, checked) -> cur[i] = checked)
                .setPositiveButton("Aplicar", (dlg, w) -> {
                    SharedPreferences.Editor e = prefs.edit();
                    for (int i = 0; i < cur.length; i++) e.putBoolean(PREF_KEYS[i], cur[i]);
                    e.apply();
                    applyPrefs();
                })
                .setNeutralButton("Launcher padrão", (dlg, w) -> {
                    try {
                        startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
                    } catch (Exception ignored) {}
                })
                .setNegativeButton("Cores", (dlg, w) -> showColors())
                .show();
    }

    private void showColors() {
        sfx.play(Sfx.MENU);
        ColorEditor.show(this, sfx, Fx.read(prefs), colors -> {
            sfx.play(Sfx.GRANT);
            Fx.save(prefs, colors);
            // Reconstrói a tela inteira com a paleta nova (rapidinho, é um launcher sem peso).
            ui.postDelayed(this::recreate, 180);
        });
    }

    private void applyPrefs() {
        sfx.enabled = prefs.getBoolean("sfx", true);
        scanlines.setVisibility(prefs.getBoolean("scan", true) ? View.VISIBLE : View.GONE);
        adapter.notifyDataSetChanged();
        fillFavorites();
    }

    private void openAlarms() {
        try {
            startActivity(new Intent(AlarmClock.ACTION_SHOW_ALARMS));
        } catch (Exception ignored) {}
    }

    @SuppressLint("WrongConstant")
    private void expandNotifications() {
        try {
            Object sb = getSystemService("statusbar");
            Class.forName("android.app.StatusBarManager").getMethod("expandNotificationsPanel").invoke(sb);
        } catch (Exception ignored) {}
    }

    // ───────────────────────── favoritos (quickhacks)

    private List<String> favKeys() {
        String raw = prefs.getString("favs", "");
        if (raw.isEmpty()) return new ArrayList<>();
        return new ArrayList<>(Arrays.asList(raw.split("\n")));
    }

    private void toggleFav(AppEntry a) {
        List<String> f = favKeys();
        if (f.contains(a.key)) {
            f.remove(a.key);
        } else {
            if (f.size() >= MAX_FAVS) {
                sfx.play(Sfx.DENY);
                Toast.makeText(this, "BUFFER CHEIO: máximo " + MAX_FAVS + " quickhacks", Toast.LENGTH_SHORT).show();
                return;
            }
            f.add(a.key);
        }
        sfx.play(Sfx.TAP);
        prefs.edit().putString("favs", TextUtils.join("\n", f)).apply();
        fillFavorites();
        adapter.notifyDataSetChanged();
    }

    // ───────────────────────── carregar apps

    static final class AppEntry {
        String label, labelUpper, norm, key, code;
        ComponentName component;
        UserHandle user;
        boolean work;
        Bitmap icon;
    }

    private void loadApps() {
        final String self = getPackageName();
        new Thread(() -> {
            List<AppEntry> out = new ArrayList<>();
            UserHandle me = Process.myUserHandle();
            for (UserHandle u : launcherApps.getProfiles()) {
                for (LauncherActivityInfo info : launcherApps.getActivityList(null, u)) {
                    ComponentName cn = info.getComponentName();
                    if (cn.getPackageName().equals(self)) continue;
                    AppEntry e = new AppEntry();
                    e.label = info.getLabel().toString();
                    e.labelUpper = e.label.toUpperCase(Locale.getDefault());
                    e.norm = Fx.norm(e.label);
                    e.component = cn;
                    e.user = u;
                    e.work = !u.equals(me);
                    e.key = cn.flattenToShortString() + "#" + u.hashCode();
                    e.code = Fx.code(e.key);
                    e.icon = rasterize(info.getBadgedIcon(0));
                    out.add(e);
                }
            }
            Collator col = Collator.getInstance();
            col.setStrength(Collator.PRIMARY);
            out.sort((x, y) -> col.compare(x.label, y.label));
            ui.post(() -> {
                allApps.clear();
                allApps.addAll(out);
                byKey.clear();
                for (AppEntry e : out) byKey.put(e.key, e);
                adapter.filter(search.getText().toString());
                fillFavorites();
            });
        }, "breach-loader").start();
    }

    /** Converte o ícone num bitmapzinho de 28dp: gasta bem menos RAM que guardar o original. */
    private Bitmap rasterize(Drawable d) {
        Bitmap b = Bitmap.createBitmap(iconPx, iconPx, Bitmap.Config.ARGB_8888);
        if (d != null) {
            Canvas c = new Canvas(b);
            d.setBounds(0, 0, iconPx, iconPx);
            d.draw(c);
        }
        return b;
    }

    private final Runnable reload = this::loadApps;

    private final LauncherApps.Callback pkgCallback = new LauncherApps.Callback() {
        private void changed() {
            ui.removeCallbacks(reload);
            ui.postDelayed(reload, 400);
        }
        @Override public void onPackageRemoved(String p, UserHandle u) { changed(); }
        @Override public void onPackageAdded(String p, UserHandle u) { changed(); }
        @Override public void onPackageChanged(String p, UserHandle u) { changed(); }
        @Override public void onPackagesAvailable(String[] p, UserHandle u, boolean r) { changed(); }
        @Override public void onPackagesUnavailable(String[] p, UserHandle u, boolean r) { changed(); }
    };

    private final BroadcastReceiver batteryReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            int level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            int status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
            boolean chg = status == BatteryManager.BATTERY_STATUS_CHARGING
                    || status == BatteryManager.BATTERY_STATUS_FULL;
            if (level >= 0 && scale > 0) hud.setBattery(level * 100 / scale, chg);
        }
    };

    // ───────────────────────── utilidades de UI

    private int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private TextView text(float sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setTypeface(bold ? Fx.MONO_B : Fx.MONO);
        t.setIncludeFontPadding(false);
        return t;
    }

    private TextView text(float sp, android.content.res.ColorStateList colors, boolean bold) {
        TextView t = text(sp, Fx.PRI, bold);
        t.setTextColor(colors);
        return t;
    }

    private View sectionHeader(String title, String right) {
        LinearLayout h = new LinearLayout(this);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.setPadding(0, dp(16), 0, dp(6));
        TextView t = text(11, Fx.PRI, true);
        t.setLetterSpacing(0.12f);
        t.setText(title);
        h.addView(t);
        View ln = new View(this);
        ln.setBackgroundColor(Fx.PRI_DIM);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Math.max(1, dp(1)), 1f);
        lp.setMargins(dp(8), 0, dp(8), 0);
        h.addView(ln, lp);
        TextView r = text(10, Fx.SEC_DIM, false);
        r.setText(right);
        h.addView(r);
        return h;
    }

    private static StateListDrawable pressBg(Drawable pressed, Drawable normal) {
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_pressed}, pressed);
        s.addState(new int[]{}, normal);
        s.setExitFadeDuration(120);
        return s;
    }
}
