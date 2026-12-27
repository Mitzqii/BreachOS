package com.mitzqii.breach;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.LauncherActivityInfo;
import android.content.pm.LauncherApps;
import android.content.res.ColorStateList;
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
import android.text.format.DateFormat;
import android.util.TypedValue;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.animation.AlphaAnimation;
import android.view.animation.AnimationSet;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LayoutAnimationController;
import android.view.animation.TranslateAnimation;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.AbsListView;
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
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends Activity {

    private static final int MAX_FAVS = 12;
    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    private static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;
    private static final int REQ_SOUND = 700;
    private static final int REQ_PHOTO = 800;
    private static final int REQ_SIGIL = 900;
    private static final String[] SPIN_NAMES = {"LENTO", "MÉDIO", "RÁPIDO"};
    private static final float[] SPIN_DEG = {45f, 120f, 320f};

    // Configurações (botão CFG ou segurar o relógio)
    private static final String[] PREF_KEYS = {"anim", "neon", "breach", "kbd", "scan", "sfx", "sexta"};
    private static final boolean[] PREF_DEFAULTS = {true, true, true, false, true, true, true};
    private static final String[] PREF_LABELS = {
            "Animações da tela inicial",
            "Ícones neon (tingidos)",
            "Animação de breach ao abrir app",
            "Abrir teclado na lista completa",
            "Scanlines + vinheta",
            "Efeitos sonoros",
            "Janelinha da Sexta",
    };

    // ── Gavetas
    static final int G_QUICK = Drawers.QUICK, G_COMMS = Drawers.COMMS, G_MEDIA = Drawers.MEDIA,
            G_NETRUN = Drawers.NETRUN, G_ARCADE = Drawers.ARCADE, G_NAV = Drawers.NAV;
    private static final int VISIBLE_DRAWERS = 6;
    /** v1.5.1: alturas (dp) da janelinha da Sexta e da foto 01 em cima das gavetas. */
    private static final int SEXTA_H = 276, PHOTO1_H = 156;
    /** Valor salvo em "grp:app" quando o app foi tirado de todas as gavetas. */
    private static final int NO_DRAWER = -2;
    private Drawers drawers;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private SharedPreferences prefs;
    private LauncherApps launcherApps;
    private Sfx sfx;

    private final List<AppEntry> allApps = new ArrayList<>();
    private final Map<String, AppEntry> byKey = new HashMap<>();

    private FrameLayout root;
    private HudView hud;
    /** Janelinha da Sexta (null = layout antigo, com bússola e cabeçalho). */
    private SextaView sexta;
    private Widgets.MonitorView monitor;
    private Widgets.TerminalView terminal;
    private final PhotoFrame[] photos = new PhotoFrame[2];
    private Widgets.HpBar hp;
    private PhotoEditor photoEditor;
    private LinearLayout split, column;
    private final List<Widgets.DeckButton> deck = new ArrayList<>();
    private LinearLayout deckList;
    private android.widget.ScrollView deckScroll;
    private int deckBtnH;
    private boolean gestureBlocked;

    // gaveta (painel que abre ao lado dos botões)
    private FrameLayout gScrim;
    private LinearLayout gPanel;
    private TextView gTitle, gSub, gFoot, gEmpty;
    private View gSweep;
    private ListView gList;
    private AppAdapter gAdapter;
    private int openGroup = -1;

    // lista completa
    private LinearLayout drawer;
    private TextView drawerTitle, drawerCount;
    private EditText search;
    private ListView list;
    private AppAdapter adapter;

    private FrameLayout breachOverlay;
    private TextView breachText;
    private ScanlineView scanlines;
    private GestureDetector gestures;
    private Widgets.SandevistanView sandev;
    private long lastClockTap;
    private final Runnable clockSingle = this::openAlarms;
    private AudioEditor audioEditor;

    private boolean drawerOpen, breaching, launchedSomething, batteryRegistered, resumed;
    private int iconPx;

    // ───────────────────────── ciclo de vida

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("breach", MODE_PRIVATE);
        launcherApps = (LauncherApps) getSystemService(Context.LAUNCHER_APPS_SERVICE);
        iconPx = dp(26);
        Fx.apply(Fx.read(prefs));
        sfx = new Sfx(this, prefs);
        drawers = new Drawers(prefs);

        Window w = getWindow();
        w.setBackgroundDrawable(new ColorDrawable(Fx.BG));
        w.setStatusBarColor(Fx.BG);
        w.setNavigationBarColor(Fx.BG);
        if (Fx.luma(Fx.BG) > 0.6f) { // fundo claro (corajoso) = ícones escuros na barra de status
            w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                    | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        }

        root = new FrameLayout(this);
        root.setBackgroundColor(Fx.BG);

        Widgets.RingsView rings = new Widgets.RingsView(this);
        FrameLayout.LayoutParams rl = new FrameLayout.LayoutParams(dp(340), dp(340), Gravity.BOTTOM | Gravity.END);
        rl.setMargins(0, 0, -dp(110), -dp(70));
        root.addView(rings, rl);

        root.addView(buildHome(), new FrameLayout.LayoutParams(MATCH, MATCH));

        Widgets.SideRuler ruler = new Widgets.SideRuler(this);
        FrameLayout.LayoutParams sr = new FrameLayout.LayoutParams(dp(11), MATCH, Gravity.START);
        sr.setMargins(dp(3), dp(150), 0, dp(90));
        root.addView(ruler, sr);

        gScrim = buildGaveta();
        gScrim.setVisibility(View.GONE);
        root.addView(gScrim, new FrameLayout.LayoutParams(MATCH, MATCH));

        drawer = buildDrawer();
        drawer.setVisibility(View.GONE);
        root.addView(drawer, new FrameLayout.LayoutParams(MATCH, MATCH));
        breachOverlay = buildOverlay();
        root.addView(breachOverlay, new FrameLayout.LayoutParams(MATCH, MATCH));
        sandev = new Widgets.SandevistanView(this);
        root.addView(sandev, new FrameLayout.LayoutParams(MATCH, MATCH));
        scanlines = new ScanlineView(this);
        root.addView(scanlines, new FrameLayout.LayoutParams(MATCH, MATCH));
        setContentView(root);

        gestures = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
                if (e1 == null || breaching) return false;
                float dy = e2.getY() - e1.getY();
                float dx = e2.getX() - e1.getX();
                if (Math.abs(dy) < Math.abs(dx) || Math.abs(dy) < dp(60)) return false;
                if (!drawerOpen && openGroup < 0) {
                    if (dy < 0) openDrawer();
                    else expandNotifications();
                    return true;
                }
                if (drawerOpen && dy > 0 && vy > 1500 && listAtTop(list)) {
                    closeDrawer(true);
                    return true;
                }
                return false;
            }
        });

        launcherApps.registerCallback(pkgCallback, ui);
        applyPrefs();
        loadApps();
        loadPhotos();
        loadSigils();
    }

    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        hideBreach();
        hud.setRunning(true);
        hud.glitch();
        if (!drawerOpen) Anim.start();
        if (sexta != null) sexta.ligar(true);
        if (lastLoadAt != 0 && android.os.SystemClock.elapsedRealtime() - lastLoadAt > 45_000) loadApps();
        if (!batteryRegistered) {
            Intent sticky = registerReceiver(batteryReceiver, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            batteryRegistered = true;
            if (sticky != null) batteryReceiver.onReceive(this, sticky);
        }
        terminal.setMessages(terminalMessages());
    }

    @Override protected void onPause() {
        super.onPause();
        resumed = false;
        hud.setRunning(false);
        if (sexta != null) sexta.ligar(false);
        Anim.stop();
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
            closeGaveta(false);
        }
        hideBreach();
    }

    @Override protected void onDestroy() {
        launcherApps.unregisterCallback(pkgCallback);
        if (sexta != null) sexta.fechar();
        Anim.stop();
        sfx.release();
        super.onDestroy();
    }

    /** Apertou Home com o launcher já aberto: fecha tudo. */
    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (drawerOpen) closeDrawer(true);
        if (openGroup >= 0) closeGaveta(true);
    }

    @SuppressWarnings("deprecation")
    @SuppressLint("MissingSuperCall")
    @Override public void onBackPressed() {
        if (drawerOpen) closeDrawer(true);
        else if (openGroup >= 0) closeGaveta(true);
        // Launcher não "fecha" com o voltar. Não tem pra onde voltar, choom.
    }

    @Override public boolean dispatchTouchEvent(MotionEvent ev) {
        if (ev.getActionMasked() == MotionEvent.ACTION_DOWN) {
            // deslizar dentro da coluna de gavetas rola a coluna, não abre a lista
            Rect r = new Rect();
            gestureBlocked = deckScroll != null && deckScroll.getGlobalVisibleRect(r)
                    && r.contains((int) ev.getRawX(), (int) ev.getRawY());
        }
        if (gestures != null && !gestureBlocked) gestures.onTouchEvent(ev);
        return super.dispatchTouchEvent(ev);
    }

    // ───────────────────────── tela inicial

    private View buildHome() {
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setPadding(dp(20), dp(6), dp(14), dp(10));

        LinearLayout sextaRight = null;
        if (prefs.getBoolean("sexta", true)) sextaRight = buildSextaRight();
        else addClassicTop(v);

        // monitor + coluna de gavetas
        split = new LinearLayout(this);
        LinearLayout monCol = new LinearLayout(this);
        monCol.setOrientation(LinearLayout.VERTICAL);
        monitor = new Widgets.MonitorView(this);
        monitor.setCompact(true);
        monCol.addView(monitor, new LinearLayout.LayoutParams(MATCH, WRAP));
        photos[1] = makePhoto(1, "CAM.FEED // 02");
        LinearLayout.LayoutParams p2 = new LinearLayout.LayoutParams(MATCH, 0, 1f);
        p2.topMargin = dp(6);
        monCol.addView(photos[1], p2);
        LinearLayout.LayoutParams ml = new LinearLayout.LayoutParams(0, MATCH, 1f);
        ml.rightMargin = dp(8);
        split.addView(monCol, ml);

        column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        deckScroll = new android.widget.ScrollView(this);
        deckScroll.setVerticalScrollBarEnabled(false);
        deckScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        deckScroll.setVerticalFadingEdgeEnabled(true);
        deckScroll.setFadingEdgeLength(dp(18));
        deckList = new LinearLayout(this);
        deckList.setOrientation(LinearLayout.VERTICAL);
        deckScroll.addView(deckList, new FrameLayout.LayoutParams(MATCH, WRAP));
        // 6 gavetas + ACCESS ALL cabem na coluna; as outras (e o "+") aparecem rolando.
        // A altura sai da coluna inteira (que não muda), então não fica recalculando em loop.
        column.addOnLayoutChangeListener((vv, l, t, r, b, ol, ot, or, ob) -> {
            int hh = b - t;
            int bh = (hh - VISIBLE_DRAWERS * dp(5)) / (VISIBLE_DRAWERS + 1);
            if (bh > 0 && bh != deckBtnH) {
                deckBtnH = bh;
                ui.post(() -> {
                    applyDeckHeights();
                    View allBtn = column.getChildAt(1);
                    if (allBtn != null) {
                        ViewGroup.LayoutParams lp = allBtn.getLayoutParams();
                        lp.height = deckBtnH;
                        allBtn.setLayoutParams(lp);
                    }
                });
            }
        });
        column.addView(deckScroll, new LinearLayout.LayoutParams(MATCH, 0, 1f));
        buildDeck();
        Widgets.DeckButton all = new Widgets.DeckButton(this, "**", "ACCESS ALL", "FULL NETWORK INDEX", true);
        all.setOnClickListener(x -> {
            x.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            openDrawer();
        });
        all.setOnLongClickListener(x -> {
            showThemes();
            return true;
        });
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(MATCH, dp(54));
        al.topMargin = dp(5);
        column.addView(all, al);
        if (sextaRight != null) {
            // colunas independentes: a foto 01 pode crescer sem mexer na janelinha
            LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(MATCH, dp(SEXTA_H));
            sl.bottomMargin = dp(6);
            monCol.addView(sexta, 0, sl);
            LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(MATCH, 0, 1f);
            dl.topMargin = dp(6);
            sextaRight.addView(column, dl);
            split.addView(sextaRight, new LinearLayout.LayoutParams(dp(152), MATCH));
        } else {
            split.addView(column, new LinearLayout.LayoutParams(dp(152), MATCH));
        }

        LinearLayout.LayoutParams spl = new LinearLayout.LayoutParams(MATCH, 0, 1f);
        spl.topMargin = sextaRight != null ? 0 : dp(6);
        v.addView(split, spl);

        terminal = new Widgets.TerminalView(this);
        terminal.setOnClickListener(x -> {
            sfx.play(Sfx.TAP);
            openDrawer();
        });
        terminal.setOnLongClickListener(x -> {
            startBreach();
            return true;
        });
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(MATCH, WRAP);
        tl.topMargin = dp(10);
        v.addView(terminal, tl);
        return v;
    }

    /** v1.5: [janelinha da Sexta]  |  [foto 01 + HP + relógio + CFG] */
    private LinearLayout buildSextaRight() {
        sexta = new SextaView(this, ok -> sfx.play(ok ? Sfx.TAP : Sfx.DENY));
        sexta.setOnLongClickListener(x -> {
            showSexta();
            return true;
        });
        LinearLayout right = new LinearLayout(this);
        right.setOrientation(LinearLayout.VERTICAL);
        photos[0] = makePhoto(0, "IMG.FEED // 01");
        right.addView(photos[0], new LinearLayout.LayoutParams(MATCH, dp(PHOTO1_H)));
        hp = new Widgets.HpBar(this);
        LinearLayout.LayoutParams hpl = new LinearLayout.LayoutParams(MATCH, WRAP);
        hpl.topMargin = dp(5);
        right.addView(hp, hpl);
        FrameLayout clockBox = new FrameLayout(this);
        makeHud(true);
        clockBox.addView(hud, new FrameLayout.LayoutParams(MATCH, WRAP));
        FrameLayout.LayoutParams cl = new FrameLayout.LayoutParams(WRAP, dp(30), Gravity.BOTTOM | Gravity.END);
        clockBox.addView(makeCfg(), cl);
        LinearLayout.LayoutParams cb = new LinearLayout.LayoutParams(MATCH, WRAP);
        cb.topMargin = dp(8);
        right.addView(clockBox, cb);
        return right;
    }

    private TextView makeCfg() {
        TextView cfg = text(11, Fx.pressText(Fx.ON_PRI), true);
        cfg.setText("CFG");
        cfg.setGravity(Gravity.CENTER);
        cfg.setPadding(dp(8), dp(6), dp(8), dp(6));
        cfg.setBackground(pressBg(new ChamferDrawable(Fx.SEC, Fx.SEC, 0, dp(6)),
                new ChamferDrawable(Fx.PRI, Fx.PRI, 0, dp(6))));
        cfg.setOnClickListener(x -> showMenu());
        return cfg;
    }

    private void makeHud(boolean narrow) {
        hud = new HudView(this, narrow);
        hud.setOnClickListener(x -> {
            long now = android.os.SystemClock.uptimeMillis();
            if (now - lastClockTap < 320) {           // toque duplo = Sandevistan
                ui.removeCallbacks(clockSingle);
                lastClockTap = 0;
                sandevistan();
            } else {
                lastClockTap = now;
                sfx.play(Sfx.TAP);
                ui.postDelayed(clockSingle, 320);    // toque simples = alarmes
            }
        });
        hud.setOnLongClickListener(x -> {
            showMenu();
            return true;
        });
    }

    /** Layout de antes da Sexta: foto + bússola + cabeçalho, com o relógio embaixo. */
    private void addClassicTop(LinearLayout v) {
        // bloco de cima: [foto 01 + HP]  |  [bússola + cabeçalho]
        LinearLayout topBlock = new LinearLayout(this);
        LinearLayout leftCol = new LinearLayout(this);
        leftCol.setOrientation(LinearLayout.VERTICAL);
        photos[0] = makePhoto(0, "IMG.FEED // 01");
        leftCol.addView(photos[0], new LinearLayout.LayoutParams(MATCH, 0, 1f));
        hp = new Widgets.HpBar(this);
        LinearLayout.LayoutParams hpl = new LinearLayout.LayoutParams(MATCH, WRAP);
        hpl.topMargin = dp(5);
        leftCol.addView(hp, hpl);
        LinearLayout.LayoutParams lcl = new LinearLayout.LayoutParams(0, MATCH, 0.46f);
        lcl.rightMargin = dp(10);
        topBlock.addView(leftCol, lcl);

        LinearLayout rightCol = new LinearLayout(this);
        rightCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView kanji = text(14, Fx.PRI, true);
        kanji.setText("武士");
        top.addView(kanji);
        Widgets.CompassStrip compass = new Widgets.CompassStrip(this);
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(0, dp(26), 1f);
        cl.setMargins(dp(6), 0, dp(6), 0);
        top.addView(compass, cl);
        top.addView(makeCfg());
        rightCol.addView(top, new LinearLayout.LayoutParams(MATCH, WRAP));
        Widgets.DeckHeader header = new Widgets.DeckHeader(this, true);
        LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(MATCH, WRAP);
        hl.topMargin = dp(8);
        rightCol.addView(header, hl);
        topBlock.addView(rightCol, new LinearLayout.LayoutParams(0, WRAP, 0.54f));
        v.addView(topBlock, new LinearLayout.LayoutParams(MATCH, WRAP));

        makeHud(false);
        LinearLayout.LayoutParams hu = new LinearLayout.LayoutParams(MATCH, WRAP);
        hu.topMargin = dp(8);
        v.addView(hud, hu);
    }

    // ───────────────────────── Sexta

    private void showSexta() {
        sfx.play(Sfx.MENU);
        String[] items = {"Colocar na tela de bloqueio", "Ficha da Sexta", "Esconder / mostrar a janelinha"};
        new AlertDialog.Builder(this, R.style.Theme_Breach_Dialog)
                .setTitle("SEXTA.LIVE")
                .setItems(items, (dlg, which) -> {
                    if (which == 0) setSextaWallpaper();
                    else if (which == 1) showSextaCard();
                    else {
                        prefs.edit().putBoolean("sexta", !prefs.getBoolean("sexta", true)).apply();
                        ui.postDelayed(this::recreate, 180);
                    }
                })
                .show();
    }

    private void setSextaWallpaper() {
        try {
            startActivity(new Intent(android.app.WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).putExtra(
                    android.app.WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                    new android.content.ComponentName(this, SextaWallpaper.class)));
        } catch (Exception e) {
            try {
                startActivity(new Intent(android.app.WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER));
            } catch (Exception f) {
                Toast.makeText(this, "O celular não abriu a tela de papel de parede animado", Toast.LENGTH_LONG).show();
            }
        }
    }

    private void showSextaCard() {
        SextaPalco.fio().post(() -> {
            SextaVida s = SextaPalco.vida(this);
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < 4; i++) b.append(SextaVida.NOMES[i]).append(": ").append(Math.round(s.v[i])).append("%\n");
            b.append("\nDividindo teto há: ").append(s.dias(System.currentTimeMillis())).append(" dia(s)")
                    .append(s.abriu > 0 ? "\nVezes que você desbloqueou: " + s.abriu : "")
                    .append("\n\nCabeça = cafuné. Mão = toca aqui. Resto = mão boba.\nO carregador é a cama dela.");
            ui.post(() -> {
                if (isFinishing()) return;
                new AlertDialog.Builder(this, R.style.Theme_Breach_Dialog).setTitle("FICHA // SEXTA, 28").setMessage(b).setPositiveButton("Fechar", null).show();
            });
        });
    }

    private String[] terminalMessages() {
        List<String> m = new ArrayList<>();
        m.add("scanning local subnet...");
        m.add("ICE bypass: OK");
        m.add(allApps.size() + " nodes indexed");
        AlarmManager am = (AlarmManager) getSystemService(ALARM_SERVICE);
        if (am != null && am.getNextAlarmClock() != null) {
            Date next = new Date(am.getNextAlarmClock().getTriggerTime());
            boolean h24 = DateFormat.is24HourFormat(this);
            m.add("next alarm: " + DateFormat.format(h24 ? "EEE HH:mm" : "EEE hh:mm a", next));
        }
        m.add("daemon 'ping' uploaded");
        if (sexta != null) m.add("tip: segure a Sexta > tela de bloqueio");
        m.add("tip: segure o relógio > SYS.MENU");
        m.add("tip: segure um app > mover de gaveta");
        m.add("tip: segure ACCESS ALL > SYS.THEME");
        String name = runnerName();
        m.add("welcome back, " + name + ".");
        int wins = prefs.getInt("breach_wins", 0);
        if (wins > 0) m.add("breaches completos: " + wins);
        m.add("tip: toque duplo no relógio > ???");
        m.add("tip: segure o terminal > breach protocol");
        m.add("tip: role as gavetas > + nova gaveta");
        m.add("wake up, " + name + ".");
        return m.toArray(new String[0]);
    }

    private void refreshDeck() {
        for (Widgets.DeckButton b : deck) b.setCount(appsFor(b.drawerId).size());
    }

    /** (Re)monta os botões das gavetas na ordem salva + o botão "+" no fim. */
    private void buildDeck() {
        deckList.removeAllViews();
        deck.clear();
        for (Drawers.D dr : drawers.list) {
            final int id = dr.id;
            Widgets.DeckButton btn = new Widgets.DeckButton(this, dr.code, dr.name, dr.sub, id == G_QUICK);
            btn.drawerId = id;
            btn.setOnClickListener(x -> {
                x.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                if (openGroup == id) closeGaveta(true);
                else openGaveta(id);
            });
            btn.setOnLongClickListener(x -> {
                showDrawerMenu(id);
                return true;
            });
            btn.setHot(openGroup == id);
            deckList.addView(btn, new LinearLayout.LayoutParams(MATCH, deckBtnH > 0 ? deckBtnH : dp(54)));
            deck.add(btn);
        }
        Widgets.DeckButton plus = new Widgets.DeckButton(this, "+", "NOVA GAVETA", "ADD NODE GROUP", false);
        plus.setOnClickListener(x -> {
            x.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            editDrawer(null);
        });
        plus.setOnLongClickListener(x -> {
            restoreDefaultsMenu();
            return true;
        });
        plus.setAlpha(0.7f);
        deckList.addView(plus, new LinearLayout.LayoutParams(MATCH, deckBtnH > 0 ? deckBtnH : dp(54)));
        applyDeckHeights();
        if (!allApps.isEmpty()) refreshDeck();
    }

    private void applyDeckHeights() {
        if (deckList == null) return;
        int n = deckList.getChildCount();
        for (int i = 0; i < n; i++) {
            View c = deckList.getChildAt(i);
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) c.getLayoutParams();
            lp.height = deckBtnH > 0 ? deckBtnH : dp(54);
            lp.bottomMargin = i == n - 1 ? 0 : dp(5);
            c.setLayoutParams(lp);
        }
    }

    private void showDrawerMenu(final int id) {
        final Drawers.D dr = drawers.byId(id);
        if (dr == null) return;
        sfx.play(Sfx.MENU);
        int idx = drawers.indexOf(id);
        final boolean canUp = idx > 0, canDown = idx < drawers.list.size() - 1;
        String[] items = {
                "Renomear",
                canUp ? "Mover para cima ▲" : "Mover para cima ▲  (já é a primeira)",
                canDown ? "Mover para baixo ▼" : "Mover para baixo ▼  (já é a última)",
                "Apagar",
        };
        new AlertDialog.Builder(this, R.style.Theme_Breach_Dialog)
                .setTitle(dr.code + " // " + dr.name)
                .setItems(items, (dlg, which) -> {
                    if (which == 0) editDrawer(dr);
                    else if (which == 1 && canUp) { drawers.move(id, -1); sfx.play(Sfx.TAP); buildDeck(); }
                    else if (which == 2 && canDown) { drawers.move(id, 1); sfx.play(Sfx.TAP); buildDeck(); }
                    else if (which == 3) confirmDeleteDrawer(dr);
                    else sfx.play(Sfx.DENY);
                })
                .show();
    }

    private void restoreDefaultsMenu() {
        final List<Drawers.D> miss = drawers.missingDefaults();
        if (miss.isEmpty()) {
            sfx.play(Sfx.DENY);
            Toast.makeText(this, "Todas as gavetas de fábrica já estão aqui", Toast.LENGTH_SHORT).show();
            return;
        }
        sfx.play(Sfx.MENU);
        String[] items = new String[miss.size()];
        for (int i = 0; i < miss.size(); i++) items[i] = miss.get(i).code + "  " + miss.get(i).name;
        new AlertDialog.Builder(this, R.style.Theme_Breach_Dialog)
                .setTitle("RESTAURAR GAVETA DE FÁBRICA")
                .setItems(items, (d2, w) -> {
                    drawers.restore(miss.get(w));
                    sfx.play(Sfx.GRANT);
                    buildDeck();
                    refreshAfterChange();
                })
                .show();
    }

    private void confirmDeleteDrawer(final Drawers.D dr) {
        sfx.play(Sfx.DENY);
        new AlertDialog.Builder(this, R.style.Theme_Breach_Dialog)
                .setTitle("APAGAR " + dr.name + "?")
                .setMessage(dr.id == G_QUICK
                        ? "Os apps fixados não são desinstalados. Se quiser a gaveta de volta: segure o '+ NOVA GAVETA'."
                        : "Os apps não são desinstalados: eles só saem desta gaveta e continuam no ACCESS ALL.")
                .setPositiveButton("Apagar", (d2, w) -> {
                    if (openGroup == dr.id) closeGaveta(false);
                    SharedPreferences.Editor e = prefs.edit();
                    for (Map.Entry<String, ?> en : prefs.getAll().entrySet()) {
                        if (en.getKey().startsWith("grp:") && en.getValue() instanceof Integer
                                && (Integer) en.getValue() == dr.id) e.remove(en.getKey());
                    }
                    e.apply();
                    drawers.remove(dr.id);
                    sfx.play(Sfx.CLOSE);
                    buildDeck();
                    refreshAfterChange();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    /** Criar (dr == null) ou renomear uma gaveta. */
    private void editDrawer(final Drawers.D dr) {
        sfx.play(Sfx.MENU);
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setPadding(dp(22), dp(8), dp(22), 0);
        final EditText name = field(v, "NOME", dr == null ? "" : dr.name, "EX: ESTUDOS", 18);
        final EditText code = field(v, "CÓDIGO (2 letras)", dr == null ? "" : dr.code, "auto", 2);
        final EditText sub = field(v, "SUBTÍTULO", dr == null ? "" : dr.sub, "EX: KNOWLEDGE DATABASE", 32);
        new AlertDialog.Builder(this, R.style.Theme_Breach_Dialog)
                .setTitle(dr == null ? "NOVA GAVETA" : "RENOMEAR // " + dr.name)
                .setView(v)
                .setPositiveButton(dr == null ? "Criar" : "Salvar", (d2, w) -> {
                    String n = Drawers.clean(name.getText().toString()).toUpperCase(Locale.getDefault());
                    if (n.isEmpty()) n = dr == null ? "GAVETA " + (drawers.list.size()) : dr.name;
                    String c = Drawers.clean(code.getText().toString()).toUpperCase(Locale.ROOT);
                    if (c.isEmpty()) c = Drawers.autoCode(n);
                    String s2 = Drawers.clean(sub.getText().toString()).toUpperCase(Locale.getDefault());
                    if (s2.isEmpty()) s2 = "CUSTOM NODE GROUP";
                    Drawers.D target = dr;
                    if (target == null) target = drawers.add(c, n, s2);
                    else {
                        target.name = n;
                        target.code = c;
                        target.sub = s2;
                        drawers.save();
                    }
                    sfx.play(Sfx.GRANT);
                    buildDeck();
                    refreshAfterChange();
                    if (dr == null) {
                        final int newId = target.id;
                        deckScroll.post(() -> deckScroll.fullScroll(View.FOCUS_DOWN));
                        Toast.makeText(this, "Gaveta criada. Segure um app > 'Mover para gaveta' pra encher ela.",
                                Toast.LENGTH_LONG).show();
                        if (openGroup >= 0) openGaveta(newId);
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private EditText field(LinearLayout parent, String label, String value, String hint, int max) {
        TextView l = text(10, Fx.TEXT_DIM, true);
        l.setText(label);
        l.setPadding(0, dp(10), 0, dp(4));
        parent.addView(l);
        EditText e = new EditText(this);
        e.setTypeface(Fx.MONO_B);
        e.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        e.setTextColor(Fx.PRI);
        e.setHintTextColor(Fx.TEXT_DIM);
        e.setHint(hint);
        e.setText(value);
        e.setSingleLine(true);
        e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(max)});
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        e.setBackground(new ChamferDrawable(Fx.PANEL, Fx.PRI_DIM, Math.max(1, dp(1)), dp(6)));
        e.setPadding(dp(10), dp(10), dp(10), dp(10));
        parent.addView(e, new LinearLayout.LayoutParams(MATCH, WRAP));
        return e;
    }

    // ───────────────────────── gavetas

    private FrameLayout buildGaveta() {
        FrameLayout scrim = new FrameLayout(this);
        scrim.setClickable(true);
        scrim.setOnClickListener(x -> closeGaveta(true));

        gPanel = new LinearLayout(this);
        gPanel.setOrientation(LinearLayout.VERTICAL);
        gPanel.setClickable(true);
        gPanel.setPadding(dp(12), dp(12), dp(12), dp(10));
        gPanel.setBackground(new ChamferDrawable(Fx.alpha(Fx.PANEL, 0xF4), Fx.PRI, Math.max(1, dp(1.5f)), dp(14)));

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        gTitle = text(15, Fx.PRI, true);
        gTitle.setLetterSpacing(0.12f);
        head.addView(gTitle);
        View ln = new View(this);
        ln.setBackgroundColor(Fx.PRI_DIM);
        LinearLayout.LayoutParams lnp = new LinearLayout.LayoutParams(0, Math.max(1, dp(1)), 1f);
        lnp.setMargins(dp(8), 0, 0, 0);
        head.addView(ln, lnp);
        gPanel.addView(head);
        gSub = text(9, Fx.TEXT_DIM, true);
        gSub.setPadding(0, dp(4), 0, dp(8));
        gPanel.addView(gSub);

        FrameLayout listBox = new FrameLayout(this);
        gList = new ListView(this);
        gAdapter = new AppAdapter(true);
        gList.setAdapter(gAdapter);
        gList.setDivider(new ColorDrawable(0));
        gList.setDividerHeight(dp(5));
        gList.setSelector(new ColorDrawable(0));
        gList.setVerticalScrollBarEnabled(false);
        gList.setOverScrollMode(View.OVER_SCROLL_NEVER);
        gList.setOnItemClickListener((p, v, pos, id) -> launch(gAdapter.getItem(pos), v));
        gList.setOnItemLongClickListener((p, v, pos, id) -> {
            showAppMenu(gAdapter.getItem(pos), openGroup);
            return true;
        });
        AnimationSet set = new AnimationSet(true);
        AlphaAnimation fade = new AlphaAnimation(0f, 1f);
        TranslateAnimation slide = new TranslateAnimation(TranslateAnimation.RELATIVE_TO_SELF, 0.35f,
                TranslateAnimation.RELATIVE_TO_SELF, 0f, TranslateAnimation.RELATIVE_TO_SELF, 0f,
                TranslateAnimation.RELATIVE_TO_SELF, 0f);
        set.addAnimation(fade);
        set.addAnimation(slide);
        set.setDuration(170);
        set.setInterpolator(new DecelerateInterpolator());
        LayoutAnimationController lac = new LayoutAnimationController(set, 0.22f);
        gList.setLayoutAnimation(lac);
        listBox.addView(gList, new FrameLayout.LayoutParams(MATCH, MATCH));

        gEmpty = text(11, Fx.TEXT_DIM, false);
        gEmpty.setLineSpacing(0, 1.3f);
        gEmpty.setPadding(dp(2), dp(6), dp(2), 0);
        listBox.addView(gEmpty, new FrameLayout.LayoutParams(MATCH, WRAP));
        gPanel.addView(listBox, new LinearLayout.LayoutParams(MATCH, 0, 1f));

        gFoot = text(8, Fx.TEXT_DIM, true);
        gFoot.setPadding(0, dp(8), 0, 0);
        gPanel.addView(gFoot);

        scrim.addView(gPanel, new FrameLayout.LayoutParams(MATCH, MATCH));

        gSweep = new View(this);
        gSweep.setBackgroundColor(Fx.alpha(Fx.PRI, 0x99));
        scrim.addView(gSweep, new FrameLayout.LayoutParams(MATCH, Math.max(1, dp(2))));
        return scrim;
    }

    private void openGaveta(int g) {
        if (drawerOpen) return;
        final Drawers.D dr = drawers.byId(g);
        if (dr == null) return;
        boolean switching = openGroup >= 0;
        openGroup = g;
        for (Widgets.DeckButton b : deck) b.setHot(b.drawerId == g);
        sfx.play(switching ? Sfx.TAP : Sfx.OPEN);

        // posiciona o painel à esquerda da coluna de botões, na altura do monitor
        int[] rootLoc = new int[2], splitLoc = new int[2], colLoc = new int[2];
        root.getLocationInWindow(rootLoc);
        split.getLocationInWindow(splitLoc);
        int splitBottom = splitLoc[1] + split.getHeight();
        if (sexta != null) monitor.getLocationInWindow(splitLoc); // não cobre a janelinha
        column.getLocationInWindow(colLoc);
        int left = dp(18);
        int top = splitLoc[1] - rootLoc[1] - dp(4);
        int right = colLoc[0] - rootLoc[0] - dp(6);
        int height = splitBottom - splitLoc[1] + dp(8);

        FrameLayout.LayoutParams sl = (FrameLayout.LayoutParams) gScrim.getLayoutParams();
        sl.width = right;
        gScrim.setLayoutParams(sl);
        FrameLayout.LayoutParams pl = (FrameLayout.LayoutParams) gPanel.getLayoutParams();
        pl.width = right - left;
        pl.height = height;
        pl.leftMargin = left;
        pl.topMargin = top;
        gPanel.setLayoutParams(pl);
        FrameLayout.LayoutParams wl = (FrameLayout.LayoutParams) gSweep.getLayoutParams();
        wl.width = right - left;
        wl.leftMargin = left;
        wl.topMargin = top;
        gSweep.setLayoutParams(wl);

        List<AppEntry> apps = appsFor(g);
        gAdapter.setSource(apps);
        gEmpty.setVisibility(apps.isEmpty() ? View.VISIBLE : View.GONE);
        gEmpty.setText(g == G_QUICK
                ? "> nenhum quickhack instalado.\n> segure um app e escolha 'Fixar nos QUICKHACKS'."
                : "> gaveta vazia.\n> segure um app em qualquer lista e use 'Mover para gaveta'.");
        gSub.setText(dr.sub + "  //  " + String.format(Locale.US, "%02d NODES", apps.size()));
        gFoot.setText("SCANNING " + dr.name + " // V." + (201 + (g % 50) * 7) + "." + (391 - (g % 30) * 3) + ".162");
        Fx.scramble(gTitle, dr.name, 320);

        gScrim.setVisibility(View.VISIBLE);
        gScrim.animate().cancel();
        gScrim.setAlpha(1f);
        gPanel.animate().cancel();
        gPanel.setPivotX(pl.width);
        gPanel.setPivotY(height / 2f);
        if (!switching) {
            gPanel.setScaleX(0.25f);
            gPanel.setAlpha(0f);
        } else {
            gPanel.setScaleX(0.96f);
        }
        gPanel.animate().scaleX(1f).alpha(1f).setDuration(switching ? 110 : 200)
                .setInterpolator(new DecelerateInterpolator(1.6f)).start();
        gList.setSelection(0);
        gList.scheduleLayoutAnimation();

        gSweep.animate().cancel();
        gSweep.setAlpha(1f);
        gSweep.setTranslationY(0);
        gSweep.animate().translationY(height).setDuration(520).setStartDelay(60)
                .withEndAction(() -> gSweep.setAlpha(0f)).start();
    }

    private void closeGaveta(boolean animate) {
        if (openGroup < 0) return;
        openGroup = -1;
        for (Widgets.DeckButton b : deck) b.setHot(false);
        gPanel.animate().cancel();
        gSweep.animate().cancel();
        gSweep.setAlpha(0f);
        if (animate) {
            sfx.play(Sfx.CLOSE);
            gPanel.animate().scaleX(0.2f).alpha(0f).setDuration(140)
                    .withEndAction(() -> { if (openGroup < 0) gScrim.setVisibility(View.GONE); }).start();
        } else {
            gScrim.setVisibility(View.GONE);
        }
    }

    private List<AppEntry> appsFor(int g) {
        List<AppEntry> out = new ArrayList<>();
        if (g == G_QUICK) {
            for (String k : favKeys()) {
                AppEntry a = byKey.get(k);
                if (a != null) out.add(a);
            }
            return out;
        }
        for (AppEntry a : allApps) if (groupOf(a) == g) out.add(a);
        return out;
    }

    /** Gaveta do app: a escolhida na mão (se ainda existir), senão a automática (se existir), senão nenhuma. */
    private int groupOf(AppEntry a) {
        int o = prefs.getInt("grp:" + a.key, -1);
        if (o == NO_DRAWER) return -1;
        if (o > 0 && drawers.has(o)) return o;
        return drawers.has(a.autoGroup) ? a.autoGroup : -1;
    }

    private String groupCode(AppEntry a) {
        Drawers.D d = drawers.byId(groupOf(a));
        return d == null ? "--" : d.code;
    }

    private String groupName(int id) {
        Drawers.D d = drawers.byId(id);
        return d == null ? "SEM GAVETA" : d.name;
    }

    /** Chuta a gaveta pelo nome do pacote e, se não der, pela categoria que o app declara. */
    private static int guessGroup(String pkg, String label, ApplicationInfo ai) {
        String s = (pkg + " " + label).toLowerCase(Locale.ROOT);
        String[] comms = {"whatsapp", "telegram", "signal", "messag", "mms", "sms", "dialer", "phone", "contacts",
                "mail", "outlook", "discord", "instagram", "facebook", "twitter", "snapchat", "linkedin",
                "reddit", "slack", "teams", "zoom", "skype", "threads", "chat", "orca", "bluesky", "mastodon"};
        String[] media = {"camera", "gallery", "photo", "youtube", "spotify", "music", "deezer", "netflix",
                "primevideo", "disney", "hbo", "twitch", "video", "player", "tiktok", "soundcloud", "podcast",
                "globoplay", "crunchyroll", "recorder", "radio", "vlc", "kick", "pinterest", "musically"};
        String[] nav = {"maps", "waze", "uber", "taxi", "99app", "weather", "clima", "news", "noticia",
                "earth", "moovit", "transit", "ifood", "rappi", "airbnb", "booking"};
        String[] arcade = {"game", "games", "steam", "epic", "roblox", "minecraft", "xbox", "playstation",
                "supercell", "nintendo", "riot", "miHoYo".toLowerCase(Locale.ROOT), "garena"};
        for (String k : comms) if (s.contains(k)) return G_COMMS;
        for (String k : media) if (s.contains(k)) return G_MEDIA;
        for (String k : arcade) if (s.contains(k)) return G_ARCADE;
        for (String k : nav) if (s.contains(k)) return G_NAV;
        if (ai != null) {
            switch (ai.category) {
                case ApplicationInfo.CATEGORY_SOCIAL: return G_COMMS;
                case ApplicationInfo.CATEGORY_AUDIO:
                case ApplicationInfo.CATEGORY_VIDEO:
                case ApplicationInfo.CATEGORY_IMAGE: return G_MEDIA;
                case ApplicationInfo.CATEGORY_GAME: return G_ARCADE;
                case ApplicationInfo.CATEGORY_MAPS:
                case ApplicationInfo.CATEGORY_NEWS: return G_NAV;
                default: break;
            }
        }
        return G_NETRUN;
    }

    // ───────────────────────── lista completa ("access point")

    private LinearLayout buildDrawer() {
        LinearLayout d = new LinearLayout(this);
        d.setOrientation(LinearLayout.VERTICAL);
        d.setBackgroundColor(Fx.BG);
        d.setPadding(dp(18), dp(14), dp(18), 0);
        d.setClickable(true);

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
        adapter = new AppAdapter(false);
        adapter.countView = drawerCount;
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
            showAppMenu(adapter.getItem(pos), -1);
            return true;
        });
        list.setOnScrollListener(new AbsListView.OnScrollListener() {
            @Override public void onScrollStateChanged(AbsListView v, int state) {
                if (state == SCROLL_STATE_TOUCH_SCROLL) hideKeyboard();
            }
            @Override public void onScroll(AbsListView v, int f, int vis, int total) {}
        });
        d.addView(list, new LinearLayout.LayoutParams(MATCH, 0, 1f));
        return d;
    }

    private void openDrawer() {
        if (drawerOpen) return;
        closeGaveta(false);
        drawerOpen = true;
        Anim.stop(); // a tela de baixo fica coberta: para de animar
        sfx.play(Sfx.OPEN);
        hud.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        search.setText("");
        adapter.setSource(allApps);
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
        if (resumed) Anim.start();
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

    private static boolean listAtTop(ListView l) {
        if (l.getChildCount() == 0) return true;
        return l.getFirstVisiblePosition() == 0 && l.getChildAt(0).getTop() >= l.getPaddingTop();
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(search.getWindowToken(), 0);
    }

    final class AppAdapter extends BaseAdapter {
        final boolean boxed;
        TextView countView;
        private List<AppEntry> source = new ArrayList<>();
        private final List<AppEntry> shown = new ArrayList<>();
        private String query = "";

        AppAdapter(boolean boxed) { this.boxed = boxed; }

        void setSource(List<AppEntry> s) {
            source = s;
            filter(query);
        }

        void filter(String q) {
            query = q;
            String n = Fx.norm(q.trim());
            shown.clear();
            if (n.isEmpty()) {
                shown.addAll(source);
            } else {
                List<AppEntry> rest = new ArrayList<>();
                for (AppEntry a : source) {
                    if (a.norm.startsWith(n)) shown.add(a);       // começa com: primeiro
                    else if (a.norm.contains(n)) rest.add(a);     // contém: depois
                }
                shown.addAll(rest);
            }
            if (countView != null) countView.setText(String.format(Locale.US, "%03d NODES", shown.size()));
            notifyDataSetChanged();
        }

        @Override public int getCount() { return shown.size(); }
        @Override public AppEntry getItem(int i) { return shown.get(i); }
        @Override public long getItemId(int i) { return i; }

        @Override public View getView(int pos, View convert, ViewGroup parent) {
            Row r;
            if (convert == null) {
                r = makeRow(boxed);
                r.root.setTag(r);
            } else {
                r = (Row) convert.getTag();
            }
            AppEntry a = shown.get(pos);
            bindRow(r, a);
            if (boxed) {
                r.meta.setText("▶");
            } else {
                boolean fav = favKeys().contains(a.key);
                r.meta.setText(fav ? "◆ QH" : groupCode(a));
            }
            return r.root;
        }
    }

    // ───────────────────────── linhas de app

    static final class Row {
        LinearLayout root;
        TextView hex, label, meta;
        ImageView icon;
    }

    private Row makeRow(boolean boxed) {
        Row r = new Row();
        r.root = new LinearLayout(this);
        r.root.setGravity(Gravity.CENTER_VERTICAL);
        if (boxed) {
            r.root.setPadding(dp(8), dp(9), dp(10), dp(9));
            r.root.setBackground(pressBg(
                    new ChamferDrawable(Fx.PRI, Fx.PRI, Math.max(1, dp(1)), dp(8)),
                    new ChamferDrawable(Fx.PRI_TINT, Fx.PRI_DIM, Math.max(1, dp(1)), dp(8))));
        } else {
            r.root.setPadding(dp(6), dp(10), dp(8), dp(10));
            r.root.setBackground(pressBg(new ChamferDrawable(Fx.PRI, 0, 0, dp(8)), new ColorDrawable(0)));
        }

        r.hex = text(11, Fx.pressText(Fx.SEC), true);
        r.hex.setDuplicateParentStateEnabled(true);
        r.root.addView(r.hex, new LinearLayout.LayoutParams(dp(26), WRAP));

        r.icon = new ImageView(this);
        r.icon.setDuplicateParentStateEnabled(true);
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(iconPx, iconPx);
        ip.rightMargin = dp(10);
        r.root.addView(r.icon, ip);

        r.label = text(boxed ? 13 : 15, Fx.pressText(Fx.PRI), true);
        r.label.setDuplicateParentStateEnabled(true);
        r.label.setSingleLine(true);
        r.label.setEllipsize(TextUtils.TruncateAt.END);
        r.label.setLetterSpacing(0.04f);
        r.root.addView(r.label, new LinearLayout.LayoutParams(0, WRAP, 1f));

        r.meta = text(10, Fx.pressText(Fx.TEXT_DIM), true);
        r.meta.setDuplicateParentStateEnabled(true);
        r.meta.setPadding(dp(6), 0, 0, 0);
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

    private void showMenu() {
        sfx.play(Sfx.MENU);
        String[] items = {
                "Temas // SYS.THEME",
                "Cores // SYS.COLOR",
                "Fotos // IMG.FEED",
                "Emblemas // SIGIL",
                "Sons // SYS.AUDIO",
                "Efeitos e animações",
                "Breach Protocol // minijogo",
                "Nome do netrunner",
                "Sexta // SEXTA.LIVE",
                "Trocar launcher padrão",
        };
        new AlertDialog.Builder(this, R.style.Theme_Breach_Dialog)
                .setTitle("SYS.MENU // BREACH//OS v1.5")
                .setItems(items, (dlg, which) -> {
                    if (which == 0) showThemes();
                    else if (which == 1) showColors();
                    else if (which == 2) showPhotos();
                    else if (which == 3) showSigils();
                    else if (which == 4) showAudio();
                    else if (which == 5) showSettings();
                    else if (which == 6) startBreach();
                    else if (which == 7) showNameDialog();
                    else if (which == 8) showSexta();
                    else {
                        try {
                            startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
                        } catch (Exception ignored) {}
                    }
                })
                .show();
    }

    /** ctx = gaveta de onde o app foi segurado (-1 = lista completa). */
    private void showAppMenu(final AppEntry a, final int ctx) {
        if (a == null) return;
        sfx.play(Sfx.MENU);
        final boolean fav = favKeys().contains(a.key);
        final boolean hasQuick = drawers.has(G_QUICK);
        final List<String> items = new ArrayList<>();
        final List<Integer> acts = new ArrayList<>();
        if (ctx >= 0) {
            items.add("✕ Remover desta gaveta (" + groupName(ctx) + ")");
            acts.add(9);
        }
        if (hasQuick && ctx != G_QUICK) {
            items.add(fav ? "Remover dos " + groupName(G_QUICK) : "Fixar nos " + groupName(G_QUICK));
            acts.add(0);
        }
        items.add("Mover para gaveta…  (agora: " + groupName(groupOf(a)) + ")");
        acts.add(1);
        items.add("Info do app");
        acts.add(2);
        items.add("Desinstalar");
        acts.add(3);
        new AlertDialog.Builder(this, R.style.Theme_Breach_Dialog)
                .setTitle(a.labelUpper)
                .setItems(items.toArray(new String[0]), (dlg, w) -> {
                    int which = acts.get(w);
                    if (which == 9) removeFromDrawer(a, ctx);
                    else if (which == 0) toggleFav(a);
                    else if (which == 1) showMoveMenu(a);
                    else if (which == 2) {
                        try {
                            launcherApps.startAppDetailsActivity(a.component, a.user, null, null);
                        } catch (Exception ignored) {}
                    } else {
                        try {
                            startActivity(new Intent(Intent.ACTION_DELETE,
                                    Uri.parse("package:" + a.component.getPackageName())));
                        } catch (Exception e) {
                            Toast.makeText(this, "Não deu pra desinstalar daqui", Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .show();
    }

    private void removeFromDrawer(AppEntry a, int ctx) {
        if (ctx == G_QUICK) {
            if (favKeys().contains(a.key)) toggleFav(a);
            return;
        }
        prefs.edit().putInt("grp:" + a.key, NO_DRAWER).apply();
        sfx.play(Sfx.CLOSE);
        Toast.makeText(this, a.label + " saiu da gaveta (continua no ACCESS ALL)", Toast.LENGTH_SHORT).show();
        refreshAfterChange();
    }

    private void showMoveMenu(final AppEntry a) {
        final List<Drawers.D> targets = new ArrayList<>();
        for (Drawers.D d : drawers.list) if (d.id != G_QUICK) targets.add(d);
        final String[] opts = new String[targets.size() + 2];
        for (int i = 0; i < targets.size(); i++) opts[i] = targets.get(i).code + "  " + targets.get(i).name;
        opts[targets.size()] = "AUTOMÁTICO  (" + groupName(drawers.has(a.autoGroup) ? a.autoGroup : -1) + ")";
        opts[targets.size() + 1] = "NENHUMA  (só no ACCESS ALL)";
        int cur = prefs.getInt("grp:" + a.key, -1);
        int checked = cur == NO_DRAWER ? targets.size() + 1 : targets.size();
        for (int i = 0; i < targets.size(); i++) if (targets.get(i).id == cur) checked = i;
        new AlertDialog.Builder(this, R.style.Theme_Breach_Dialog)
                .setTitle("MOVER " + a.labelUpper)
                .setSingleChoiceItems(opts, checked, (dlg, which) -> {
                    if (which == targets.size()) prefs.edit().remove("grp:" + a.key).apply();
                    else if (which == targets.size() + 1) prefs.edit().putInt("grp:" + a.key, NO_DRAWER).apply();
                    else prefs.edit().putInt("grp:" + a.key, targets.get(which).id).apply();
                    sfx.play(Sfx.GRANT);
                    dlg.dismiss();
                    refreshAfterChange();
                })
                .show();
    }

    private void refreshAfterChange() {
        refreshDeck();
        adapter.notifyDataSetChanged();
        if (openGroup >= 0) {
            List<AppEntry> apps = appsFor(openGroup);
            gAdapter.setSource(apps);
            gEmpty.setVisibility(apps.isEmpty() ? View.VISIBLE : View.GONE);
            Drawers.D dr = drawers.byId(openGroup);
            if (dr != null) gSub.setText(dr.sub + "  //  " + String.format(Locale.US, "%02d NODES", apps.size()));
        }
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
                    sfx.play(Sfx.GRANT);
                    if (prefs.getBoolean("sexta", true) != (sexta != null)) ui.postDelayed(this::recreate, 180);
                    applyPrefs();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void showColors() {
        sfx.play(Sfx.MENU);
        ColorEditor.show(this, sfx, Fx.read(prefs), colors -> {
            sfx.play(Sfx.GRANT);
            Fx.save(prefs, colors);
            // Reconstrói a tela inteira com a paleta nova.
            ui.postDelayed(this::recreate, 180);
        });
    }

    private void showAudio() {
        audioEditor = new AudioEditor(this, sfx, slot -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("audio/*");
            i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"audio/mpeg", "audio/mp3", "audio/*"});
            try {
                startActivityForResult(i, REQ_SOUND + slot);
            } catch (Exception e) {
                Toast.makeText(this, "Nenhum seletor de arquivos encontrado", Toast.LENGTH_SHORT).show();
            }
        });
        audioEditor.show();
    }

    @SuppressWarnings("deprecation")
    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req >= REQ_SIGIL && req < REQ_SIGIL + 2) {
            if (res == RESULT_OK && data != null && data.getData() != null) importSigil(req - REQ_SIGIL, data.getData());
            return;
        }
        if (req >= REQ_PHOTO && req < REQ_PHOTO + photos.length) {
            if (res == RESULT_OK && data != null && data.getData() != null) importPhoto(req - REQ_PHOTO, data.getData());
            return;
        }
        if (req < REQ_SOUND || req >= REQ_SOUND + Sfx.COUNT) return;
        if (res != RESULT_OK || data == null || data.getData() == null) return;
        final int slot = req - REQ_SOUND;
        Toast.makeText(this, "Carregando som…", Toast.LENGTH_SHORT).show();
        sfx.setCustom(slot, data.getData(), (ok, msg) -> {
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
            if (audioEditor != null) audioEditor.refresh();
            if (ok) sfx.test(slot);
        });
    }

    private void applyPrefs() {
        sfx.enabled = prefs.getBoolean("sfx", true);
        Anim.enabled = prefs.getBoolean("anim", true);
        if (resumed && !drawerOpen) {
            Anim.stop();
            Anim.start();
        }
        scanlines.setVisibility(prefs.getBoolean("scan", true) ? View.VISIBLE : View.GONE);
        adapter.notifyDataSetChanged();
        gAdapter.notifyDataSetChanged();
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


    // ───────────────────────── porta-retratos (IMG.FEED)

    private PhotoFrame makePhoto(final int slot, String label) {
        PhotoFrame f = new PhotoFrame(this, slot, label);
        f.setOnClickListener(x -> {
            x.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            if (!f.hasPhoto()) {
                sfx.play(Sfx.MENU);
                pickPhoto(slot);
            } else {
                sfx.play(Sfx.BREACH);
                f.burst();
            }
        });
        f.setOnLongClickListener(x -> {
            showPhotos();
            return true;
        });
        return f;
    }

    private int photoFx(int s) { return prefs.getInt("ph_fx_" + s, s == 0 ? PhotoFrame.FX_CRT : PhotoFrame.FX_GLITCH); }

    private int photoColor(int s) {
        String k = "ph_col_" + s;
        return prefs.contains(k) ? prefs.getInt(k, Fx.PRI) : (s == 0 ? Fx.PRI : Fx.SEC); // sem escolha = cor do tema
    }

    private float photoOpacity(int s) { return prefs.getFloat("ph_op_" + s, 0.30f); }

    private java.io.File photoFile(int s) { return new java.io.File(getFilesDir(), "photo_" + s + ".jpg"); }

    private void pickPhoto(int slot) {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("image/*");
        try {
            startActivityForResult(i, REQ_PHOTO + slot);
        } catch (Exception e) {
            Toast.makeText(this, "Nenhum seletor de imagens encontrado", Toast.LENGTH_SHORT).show();
        }
    }

    private void showPhotos() {
        sfx.play(Sfx.MENU);
        photoEditor = new PhotoEditor(this, sfx, new PhotoEditor.Host() {
            @Override public void pickPhoto(int slot) { MainActivity.this.pickPhoto(slot); }
            @Override public void removePhoto(int slot) {
                //noinspection ResultOfMethodCallIgnored
                photoFile(slot).delete();
                photos[slot].setPhoto(null);
            }
            @Override public boolean hasPhoto(int slot) { return photos[slot].hasPhoto(); }
            @Override public int fx(int slot) { return photoFx(slot); }
            @Override public int color(int slot) { return photoColor(slot); }
            @Override public float opacity(int slot) { return photoOpacity(slot); }
            @Override public void setStyle(int slot, int fx, int color, float op, boolean save) {
                photos[slot].setStyle(fx, color, op);
                if (save) {
                    prefs.edit().putInt("ph_fx_" + slot, fx).putInt("ph_col_" + slot, color | 0xFF000000)
                            .putFloat("ph_op_" + slot, op).apply();
                }
            }
            @Override public int motion(int slot) { return prefs.getInt("ph_mo_" + slot, PhotoFrame.MOTION_NONE); }
            @Override public void setMotion(int slot, int m) {
                prefs.edit().putInt("ph_mo_" + slot, m).apply();
                photos[slot].setMotion(m);
            }
            @Override public void crop(int slot) { showCrop(slot); }
        });
        photoEditor.show();
    }

    private void showCrop(final int slot) {
        if (!photos[slot].hasPhoto()) {
            Toast.makeText(this, "Escolha uma foto primeiro", Toast.LENGTH_SHORT).show();
            return;
        }
        new CropEditor(this, sfx, photos[slot], new CropEditor.Host() {
            @Override public Bitmap transform(int s, boolean flip) {
                Bitmap cur = photos[s].getPhoto();
                if (cur == null) return null;
                android.graphics.Matrix m = new android.graphics.Matrix();
                if (flip) m.postScale(-1, 1);
                else m.postRotate(90);
                Bitmap nb = Bitmap.createBitmap(cur, 0, 0, cur.getWidth(), cur.getHeight(), m, true);
                photos[s].setPhoto(nb);
                final Bitmap save = nb;
                new Thread(() -> {
                    try (java.io.FileOutputStream fo = new java.io.FileOutputStream(photoFile(s))) {
                        save.compress(Bitmap.CompressFormat.JPEG, 92, fo);
                    } catch (Exception ignored) {}
                }, "breach-photo-save").start();
                return nb;
            }
            @Override public void apply(int s, float z, float px, float py, boolean fin) {
                photos[s].setCrop(z, px, py);
                if (fin) prefs.edit().putFloat("ph_z_" + s, z).putFloat("ph_px_" + s, px)
                        .putFloat("ph_py_" + s, py).apply();
            }
        }).show();
    }

    private void loadPhotos() {
        for (int s = 0; s < photos.length; s++) {
            photos[s].setStyle(photoFx(s), photoColor(s), photoOpacity(s));
            photos[s].setMotion(prefs.getInt("ph_mo_" + s, PhotoFrame.MOTION_NONE));
            photos[s].setCrop(prefs.getFloat("ph_z_" + s, 1f), prefs.getFloat("ph_px_" + s, 0.5f),
                    prefs.getFloat("ph_py_" + s, 0.5f));
        }
        new Thread(() -> {
            for (int s = 0; s < photos.length; s++) {
                java.io.File f = photoFile(s);
                if (!f.exists()) continue;
                final Bitmap bmp = android.graphics.BitmapFactory.decodeFile(f.getPath());
                final int slot = s;
                if (bmp != null) ui.post(() -> photos[slot].setPhoto(bmp));
            }
        }, "breach-photos").start();
    }

    /** Lê a foto escolhida, reduz pra no máx. 1000px, corrige a rotação e guarda uma cópia. */
    private void importPhoto(final int slot, final Uri uri) {
        Toast.makeText(this, "Carregando imagem…", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            Bitmap out = null;
            try {
                android.graphics.BitmapFactory.Options o = new android.graphics.BitmapFactory.Options();
                o.inJustDecodeBounds = true;
                try (java.io.InputStream in = getContentResolver().openInputStream(uri)) {
                    android.graphics.BitmapFactory.decodeStream(in, null, o);
                }
                int max = 1000, sample = 1;
                while (Math.max(o.outWidth, o.outHeight) / (sample * 2) >= max) sample *= 2;
                android.graphics.BitmapFactory.Options o2 = new android.graphics.BitmapFactory.Options();
                o2.inSampleSize = sample;
                Bitmap raw;
                try (java.io.InputStream in = getContentResolver().openInputStream(uri)) {
                    raw = android.graphics.BitmapFactory.decodeStream(in, null, o2);
                }
                if (raw == null) throw new Exception("formato");
                int rot = 0;
                try (java.io.InputStream in = getContentResolver().openInputStream(uri)) {
                    if (in != null) {
                        android.media.ExifInterface ex = new android.media.ExifInterface(in);
                        int or = ex.getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1);
                        rot = or == 6 ? 90 : or == 3 ? 180 : or == 8 ? 270 : 0;
                    }
                } catch (Exception ignored) {}
                float sc = Math.min(1f, max / (float) Math.max(raw.getWidth(), raw.getHeight()));
                android.graphics.Matrix m = new android.graphics.Matrix();
                m.postScale(sc, sc);
                m.postRotate(rot);
                out = Bitmap.createBitmap(raw, 0, 0, raw.getWidth(), raw.getHeight(), m, true);
                try (java.io.FileOutputStream fo = new java.io.FileOutputStream(photoFile(slot))) {
                    out.compress(Bitmap.CompressFormat.JPEG, 92, fo);
                }
            } catch (Exception e) {
                out = null;
            }
            final Bitmap fin = out;
            ui.post(() -> {
                if (fin == null) {
                    sfx.play(Sfx.DENY);
                    Toast.makeText(this, "Não deu pra abrir essa imagem", Toast.LENGTH_SHORT).show();
                    return;
                }
                prefs.edit().remove("ph_z_" + slot).remove("ph_px_" + slot).remove("ph_py_" + slot).apply();
                photos[slot].setCrop(1f, 0.5f, 0.5f);
                photos[slot].setPhoto(fin);
                photos[slot].burst();
                sfx.play(Sfx.GRANT);
                if (photoEditor != null) photoEditor.refresh();
            });
        }, "breach-photo-import").start();
    }


    // ───────────────────────── emblemas (SIGIL): 01 parado ao lado do relógio, 02 girando no monitor

    private java.io.File sigilFile(int s) { return new java.io.File(getFilesDir(), "sigil_" + s + ".png"); }

    private int sigilSpin() { return prefs.getInt("sigil_spin", 1); }

    private void loadSigils() {
        new Thread(() -> {
            final Bitmap[] b = new Bitmap[2];
            for (int s = 0; s < 2; s++) {
                java.io.File f = sigilFile(s);
                if (f.exists()) b[s] = android.graphics.BitmapFactory.decodeFile(f.getPath());
            }
            ui.post(() -> {
                hud.setSigil(b[0]);
                monitor.setSigil(b[1], SPIN_DEG[sigilSpin()]);
            });
        }, "breach-sigils").start();
    }

    private void pickSigil(int slot) {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("image/*");
        try {
            startActivityForResult(i, REQ_SIGIL + slot);
        } catch (Exception e) {
            Toast.makeText(this, "Nenhum seletor de imagens encontrado", Toast.LENGTH_SHORT).show();
        }
    }

    /** Lê a imagem, reduz pra no máx. 512px e guarda em PNG (mantém o fundo transparente). */
    private void importSigil(final int slot, final Uri uri) {
        new Thread(() -> {
            Bitmap out = null;
            try {
                android.graphics.BitmapFactory.Options o = new android.graphics.BitmapFactory.Options();
                o.inJustDecodeBounds = true;
                try (java.io.InputStream in = getContentResolver().openInputStream(uri)) {
                    android.graphics.BitmapFactory.decodeStream(in, null, o);
                }
                int max = 512, sample = 1;
                while (Math.max(o.outWidth, o.outHeight) / (sample * 2) >= max) sample *= 2;
                android.graphics.BitmapFactory.Options o2 = new android.graphics.BitmapFactory.Options();
                o2.inSampleSize = sample;
                Bitmap raw;
                try (java.io.InputStream in = getContentResolver().openInputStream(uri)) {
                    raw = android.graphics.BitmapFactory.decodeStream(in, null, o2);
                }
                if (raw == null) throw new Exception("formato");
                float sc = Math.min(1f, max / (float) Math.max(raw.getWidth(), raw.getHeight()));
                out = sc < 1f ? Bitmap.createScaledBitmap(raw, Math.round(raw.getWidth() * sc),
                        Math.round(raw.getHeight() * sc), true) : raw;
                try (java.io.FileOutputStream fo = new java.io.FileOutputStream(sigilFile(slot))) {
                    out.compress(Bitmap.CompressFormat.PNG, 100, fo);
                }
            } catch (Exception e) {
                out = null;
            }
            final Bitmap fin = out;
            ui.post(() -> {
                if (fin == null) {
                    sfx.play(Sfx.DENY);
                    Toast.makeText(this, "Não deu pra abrir essa imagem", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (slot == 0) hud.setSigil(fin);
                else monitor.setSigil(fin, SPIN_DEG[sigilSpin()]);
                hud.glitch();
                sfx.play(Sfx.GRANT);
            });
        }, "breach-sigil-import").start();
    }

    private void showSigils() {
        sfx.play(Sfx.MENU);
        String[] items = {
                "01 // RELÓGIO (parado + scanline): escolher imagem…",
                "01 // RELÓGIO: remover",
                "02 // MONITOR (girando): escolher imagem…",
                "02 // MONITOR: remover (volta a bateria)",
                "02 // velocidade do giro: " + SPIN_NAMES[sigilSpin()],
        };
        new AlertDialog.Builder(this, R.style.Theme_Breach_Dialog)
                .setTitle("SIGIL // EMBLEMAS")
                .setItems(items, (dlg, which) -> {
                    switch (which) {
                        case 0: pickSigil(0); break;
                        case 2: pickSigil(1); break;
                        case 1:
                        case 3: {
                            int slot = which == 1 ? 0 : 1;
                            //noinspection ResultOfMethodCallIgnored
                            sigilFile(slot).delete();
                            if (slot == 0) hud.setSigil(null);
                            else monitor.setSigil(null, 0);
                            sfx.play(Sfx.DENY);
                            break;
                        }
                        default:
                            new AlertDialog.Builder(this, R.style.Theme_Breach_Dialog)
                                    .setTitle("VELOCIDADE DO GIRO")
                                    .setSingleChoiceItems(SPIN_NAMES, sigilSpin(), (d2, w2) -> {
                                        prefs.edit().putInt("sigil_spin", w2).apply();
                                        sfx.play(Sfx.TAP);
                                        d2.dismiss();
                                        loadSigils();
                                    })
                                    .show();
                    }
                })
                .show();
    }


    // ───────────────────────── temas (SYS.THEME)

    private List<String> customThemes() {
        String raw = prefs.getString("themes_custom", "");
        List<String> out = new ArrayList<>();
        if (!raw.isEmpty()) out.addAll(Arrays.asList(raw.split("\n")));
        return out;
    }

    private void saveCustomThemes(List<String> l) {
        prefs.edit().putString("themes_custom", TextUtils.join("\n", l)).apply();
    }

    private void applyTheme(int[] colors) {
        sfx.play(Sfx.GRANT);
        Fx.save(prefs, colors);
        ui.postDelayed(this::recreate, 180);
    }

    private View themeCard(String name, String desc, final int[] c) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(10), dp(10), dp(10), dp(10));
        row.setBackground(pressBg(new ChamferDrawable(Fx.PRI_DIM, Fx.PRI, Math.max(1, dp(1)), dp(8)),
                new ChamferDrawable(c[3], Fx.alpha(c[0], 0x88), Math.max(1, dp(1)), dp(8))));
        LinearLayout sw = new LinearLayout(this);
        for (int i = 0; i < 3; i++) {
            View v = new View(this);
            v.setBackground(new ChamferDrawable(c[i], 0x33FFFFFF, Math.max(1, dp(1)), dp(3)));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(14), dp(26));
            lp.rightMargin = dp(3);
            sw.addView(v, lp);
        }
        row.addView(sw);
        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.setPadding(dp(10), 0, 0, 0);
        TextView t1 = text(13, c[0], true);
        t1.setText(name);
        tx.addView(t1);
        if (desc != null) {
            TextView t2 = text(9, c[1], false);
            t2.setText(desc);
            t2.setPadding(0, dp(3), 0, 0);
            tx.addView(t2);
        }
        row.addView(tx, new LinearLayout.LayoutParams(0, WRAP, 1f));
        TextView go = text(11, c[2], true);
        go.setText("▶");
        row.addView(go);
        return row;
    }

    private void showThemes() {
        sfx.play(Sfx.MENU);
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setPadding(dp(18), dp(6), dp(18), dp(8));
        final AlertDialog[] dlg = new AlertDialog[1];

        TextView info = text(10, Fx.TEXT_DIM, false);
        info.setText("> toque num tema pra aplicar. segure um tema seu pra apagar.\n> 'editar cores' abre a rodinha pra ajustar o tema atual.");
        info.setLineSpacing(0, 1.3f);
        info.setPadding(0, 0, 0, dp(8));
        v.addView(info);

        List<String> custom = customThemes();
        if (!custom.isEmpty()) {
            TextView h = text(10, Fx.PRI, true);
            h.setText("// SEUS TEMAS");
            h.setPadding(0, dp(6), 0, dp(6));
            v.addView(h);
            for (final String line : custom) {
                String[] f = line.split("\t");
                if (f.length < 5) continue;
                final int[] c = new int[4];
                try {
                    for (int i = 0; i < 4; i++) c[i] = (int) Long.parseLong(f[i + 1], 16);
                } catch (NumberFormatException e) { continue; }
                View card = themeCard(f[0], "tema salvo", c);
                card.setOnClickListener(x -> { if (dlg[0] != null) dlg[0].dismiss(); applyTheme(c); });
                card.setOnLongClickListener(x -> {
                    List<String> l = customThemes();
                    l.remove(line);
                    saveCustomThemes(l);
                    sfx.play(Sfx.DENY);
                    Toast.makeText(this, "Tema apagado", Toast.LENGTH_SHORT).show();
                    if (dlg[0] != null) dlg[0].dismiss();
                    showThemes();
                    return true;
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MATCH, WRAP);
                lp.bottomMargin = dp(6);
                v.addView(card, lp);
            }
        }
        TextView h2 = text(10, Fx.PRI, true);
        h2.setText("// TEMAS PRONTOS");
        h2.setPadding(0, dp(8), 0, dp(6));
        v.addView(h2);
        for (int i = 0; i < Fx.PRESETS.length; i++) {
            final int[] c = Fx.PRESETS[i];
            View card = themeCard(Fx.PRESET_NAMES[i], Fx.PRESET_DESC[i], c);
            card.setOnClickListener(x -> { if (dlg[0] != null) dlg[0].dismiss(); applyTheme(c); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MATCH, WRAP);
            lp.bottomMargin = dp(6);
            v.addView(card, lp);
        }
        android.widget.ScrollView sv = new android.widget.ScrollView(this);
        sv.addView(v);
        dlg[0] = new AlertDialog.Builder(this, R.style.Theme_Breach_Dialog)
                .setTitle("SYS.THEME")
                .setView(sv)
                .setPositiveButton("Editar cores", (d2, w) -> showColors())
                .setNeutralButton("Salvar atual", (d2, w) -> saveThemeDialog())
                .setNegativeButton("Fechar", null)
                .show();
    }

    private void saveThemeDialog() {
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setPadding(dp(22), dp(8), dp(22), 0);
        final EditText name = field(v, "NOME DO TEMA", "", "EX: MEU NEON", 20);
        new AlertDialog.Builder(this, R.style.Theme_Breach_Dialog)
                .setTitle("SALVAR TEMA ATUAL")
                .setView(v)
                .setPositiveButton("Salvar", (d2, w) -> {
                    String n = Drawers.clean(name.getText().toString()).toUpperCase(Locale.getDefault());
                    if (n.isEmpty()) n = "TEMA " + (customThemes().size() + 1);
                    int[] c = Fx.read(prefs);
                    List<String> l = customThemes();
                    l.add(0, n + "\t" + Fx.hex(c[0]) + "\t" + Fx.hex(c[1]) + "\t" + Fx.hex(c[2]) + "\t" + Fx.hex(c[3]));
                    saveCustomThemes(l);
                    sfx.play(Sfx.GRANT);
                    Toast.makeText(this, "Tema salvo em SYS.THEME", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }


    // ───────────────────────── surpresas

    private String runnerName() {
        String n = prefs.getString("runner", "");
        return n.isEmpty() ? "samurai" : n.toLowerCase(Locale.getDefault());
    }

    private void showNameDialog() {
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setPadding(dp(22), dp(8), dp(22), 0);
        final EditText name = field(v, "COMO O TERMINAL TE CHAMA", prefs.getString("runner", ""), "samurai", 16);
        name.setInputType(InputType.TYPE_CLASS_TEXT);
        new AlertDialog.Builder(this, R.style.Theme_Breach_Dialog)
                .setTitle("NOME DO NETRUNNER")
                .setView(v)
                .setPositiveButton("Salvar", (d2, w) -> {
                    prefs.edit().putString("runner", Drawers.clean(name.getText().toString())).apply();
                    terminal.setMessages(terminalMessages());
                    sfx.play(Sfx.GRANT);
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    /** Toque duplo no relógio: o tempo desacelera por 3,5 s. */
    private void sandevistan() {
        if (Anim.warping()) return;
        sfx.play(Sfx.SANDEV);
        hud.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        hud.glitch();
        Anim.warp(0.12f, Widgets.SandevistanView.DURATION);
        sandev.invalidate();
        for (PhotoFrame f : photos) f.burst();
        ui.postDelayed(() -> {
            hud.glitch();
            sfx.play(Sfx.CLOSE);
        }, Widgets.SandevistanView.DURATION);
    }

    private void startBreach() {
        sfx.play(Sfx.BREACH);
        new BreachGame(this, sfx, prefs, (ok, total) -> {
            terminal.setMessages(terminalMessages());
            if (ok == total) {
                hud.glitch();
                for (PhotoFrame f : photos) f.burst();
            }
        }).show();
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
        refreshAfterChange();
    }

    // ───────────────────────── carregar apps

    static final class AppEntry {
        String label, labelUpper, norm, key, code;
        ComponentName component;
        UserHandle user;
        int autoGroup;
        Bitmap icon;
    }

    // Depois de reiniciar, o sistema às vezes entrega só os apps de fábrica por alguns segundos.
    // Por isso: recarrega ao voltar pra tela inicial e tenta de novo se a lista vier "magra".
    private long lastLoadAt;
    private int loadRetries;
    private int loadGen;

    private void loadApps() {
        final String self = getPackageName();
        final int gen = ++loadGen;
        new Thread(() -> {
            List<AppEntry> out = new ArrayList<>();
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
                    e.key = cn.flattenToShortString() + "#" + u.hashCode();
                    e.code = Fx.code(e.key);
                    e.autoGroup = guessGroup(cn.getPackageName(), e.label, info.getApplicationInfo());
                    e.icon = rasterize(info.getBadgedIcon(0));
                    out.add(e);
                }
            }
            Collator col = Collator.getInstance();
            col.setStrength(Collator.PRIMARY);
            out.sort((x, y) -> col.compare(x.label, y.label));
            ui.post(() -> {
                if (gen != loadGen) return; // chegou uma leitura mais nova, ignora esta
                lastLoadAt = android.os.SystemClock.elapsedRealtime();
                int known = prefs.getInt("app_count", 0);
                boolean thin = out.size() < Math.max(20, known * 0.7f);
                if (thin && loadRetries < 8) {
                    loadRetries++;
                    ui.removeCallbacks(reload);
                    ui.postDelayed(reload, 3000L * loadRetries);
                } else {
                    loadRetries = 0;
                    if (out.size() > known || !thin) prefs.edit().putInt("app_count", out.size()).apply();
                }
                allApps.clear();
                allApps.addAll(out);
                byKey.clear();
                for (AppEntry e : out) byKey.put(e.key, e);
                adapter.setSource(allApps);
                refreshAfterChange();
                terminal.setMessages(terminalMessages());
            });
        }, "breach-loader").start();
    }

    /** Converte o ícone num bitmapzinho: gasta bem menos RAM que guardar o original. */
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
            if (level >= 0 && scale > 0) {
                int pct = level * 100 / scale;
                hud.setBattery(pct, chg);
                hp.setBattery(pct, chg);
                monitor.setBattery(pct, chg);
                monitor.invalidate();
            }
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

    private TextView text(float sp, ColorStateList colors, boolean bold) {
        TextView t = text(sp, Fx.PRI, bold);
        t.setTextColor(colors);
        return t;
    }

    private static StateListDrawable pressBg(Drawable pressed, Drawable normal) {
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_pressed}, pressed);
        s.addState(new int[]{}, normal);
        s.setExitFadeDuration(120);
        return s;
    }
}
