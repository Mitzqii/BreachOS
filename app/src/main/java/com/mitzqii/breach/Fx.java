package com.mitzqii.breach;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Typeface;
import android.widget.TextView;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Random;

/** Paleta (editável), fontes e efeitos compartilhados. */
final class Fx {
    private Fx() {}

    // ── As 4 cores base que o usuário edita na rodinha
    static final String[] COLOR_KEYS = {"c_pri", "c_sec", "c_alert", "c_bg"};
    static final String[] COLOR_NAMES = {"PRIMÁRIA", "SECUNDÁRIA", "ALERTA", "FUNDO"};
    static final int[] DEFAULTS = {0xFFD0ED57, 0xFF5EF6FF, 0xFFFF003C, 0xFF0A0B0F};

    /** Temas prontos: {primária, secundária, alerta, fundo}. */
    static final String[] PRESET_NAMES = {
            "SAMURAI", "ARASAKA", "NETWATCH", "MILITECH", "KIROSHI", "PHOSPHOR", "NIGHT CITY",
            "RECYCLE BIN", "LCD 2013", "OMEGA TERMINAL", "DEAR OS", "DEX.EXE", "PIXEL GLASS",
            "SEXTA-FEIRA", "CHERRY COLA", "MATCHA"};
    static final String[] PRESET_DESC = {
            "neon amarelo-limão e ciano", "vermelho corporativo", "azul de vigilância", "laranja militar",
            "rosa choque", "verde de fósforo", "amarelo e ciano clássicos",
            "papel creme e tinta azul-marinho", "tela de LCD cinza-esverdeada", "terminal verde dos anos 80",
            "Windows 98 em tons pastel", "pokédex verde e amarela", "vidro de pixel ciano e magenta",
            "roxo da laje à noite, em homenagem a ela", "vinho, gelo e refrigerante", "chá verde e papel de arroz"};
    static final int[][] PRESETS = {
            {0xFFD0ED57, 0xFF5EF6FF, 0xFFFF003C, 0xFF0A0B0F},
            {0xFFFF2A3D, 0xFFF2F2F2, 0xFFFFD600, 0xFF0B0607},
            {0xFF3FA9F5, 0xFF00FFC6, 0xFFFF3B3B, 0xFF05090F},
            {0xFFFF8A00, 0xFFFFD27F, 0xFFFF2D2D, 0xFF0D0A06},
            {0xFFFF2BD6, 0xFF5EF6FF, 0xFFFFE600, 0xFF0C0612},
            {0xFF33FF66, 0xFF9DFFB4, 0xFFFF5533, 0xFF030A05},
            {0xFFFCEE0A, 0xFF02D7F2, 0xFFFF003C, 0xFF0A0A0A},
            {0xFF1E2160, 0xFF3D4FA8, 0xFFB3262E, 0xFFE6DCC8},
            {0xFF23271D, 0xFF4E5642, 0xFF7A2E2E, 0xFFA3AB93},
            {0xFF7CF0C0, 0xFF2FA37A, 0xFFF0E27C, 0xFF04110D},
            {0xFF1B2D7A, 0xFFE07C9E, 0xFFD23B5E, 0xFF9DB8E0},
            {0xFF43D39E, 0xFFF4D35E, 0xFFFF6B5B, 0xFF0D2B3A},
            {0xFF57D8FF, 0xFFFF4FB8, 0xFFFFD447, 0xFF11123A},
            {0xFFC7A6FF, 0xFFFF6FB5, 0xFFFFD36B, 0xFF120B22},
            {0xFFFF6B81, 0xFFFFE3E8, 0xFFFFC145, 0xFF1C060B},
            {0xFF2F5D3A, 0xFF5E8C4A, 0xFFB5482E, 0xFFE4E8CF},
    };

    // ── Cores derivadas (recalculadas em apply())
    static int BG, PANEL, PRI, PRI_DIM, PRI_FAINT, PRI_TINT, ON_PRI, SEC, SEC_DIM, ALERT, TEXT_DIM;
    /** Ícones desbotados e tingidos com a cor primária. */
    static ColorMatrixColorFilter NEON;

    static {
        apply(DEFAULTS);
    }

    static int[] read(SharedPreferences p) {
        int[] c = new int[4];
        for (int i = 0; i < 4; i++) c[i] = p.getInt(COLOR_KEYS[i], DEFAULTS[i]);
        return c;
    }

    static void save(SharedPreferences p, int[] c) {
        SharedPreferences.Editor e = p.edit();
        for (int i = 0; i < 4; i++) e.putInt(COLOR_KEYS[i], c[i] | 0xFF000000);
        e.apply();
    }

    static void apply(int[] c) {
        PRI = c[0] | 0xFF000000;
        SEC = c[1] | 0xFF000000;
        ALERT = c[2] | 0xFF000000;
        BG = c[3] | 0xFF000000;
        PRI_DIM = alpha(PRI, 0x55);
        PRI_FAINT = alpha(PRI, 0x22);
        PRI_TINT = alpha(PRI, 0x14);
        SEC_DIM = alpha(SEC, 0x99);
        // fundo claro: os painéis escurecem um pouco em vez de clarear
        PANEL = luma(BG) > 0.5f ? mix(BG, 0xFF000000, 0.07f) : mix(BG, 0xFFFFFFFF, 0.05f);
        TEXT_DIM = mix(BG, PRI, 0.55f);
        ON_PRI = luma(PRI) > 0.55f ? 0xFF0A0A0A : 0xFFFFFFFF;

        ColorMatrix cm = new ColorMatrix();
        cm.setSaturation(0f);
        ColorMatrix tint = new ColorMatrix();
        tint.setScale(Color.red(PRI) / 255f * 1.25f, Color.green(PRI) / 255f * 1.25f,
                Color.blue(PRI) / 255f * 1.25f, 1f);
        cm.postConcat(tint);
        NEON = new ColorMatrixColorFilter(cm);
    }

    static int alpha(int c, int a) { return (c & 0x00FFFFFF) | (a << 24); }

    static int mix(int a, int b, float t) {
        return Color.rgb(
                Math.round(Color.red(a) + (Color.red(b) - Color.red(a)) * t),
                Math.round(Color.green(a) + (Color.green(b) - Color.green(a)) * t),
                Math.round(Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t));
    }

    static float luma(int c) {
        return (0.299f * Color.red(c) + 0.587f * Color.green(c) + 0.114f * Color.blue(c)) / 255f;
    }

    static String hex(int c) {
        return String.format(Locale.US, "%06X", c & 0xFFFFFF);
    }

    static final Typeface MONO = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL);
    static final Typeface MONO_B = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD);

    /** Os códigos clássicos da matriz do Breach Protocol. */
    static final String[] CODES = {"1C", "55", "BD", "E9", "7A", "FF"};

    static final Random RND = new Random();

    /** Cor normal, e contraste-com-a-primária quando pressionado. */
    static ColorStateList pressText(int normal) {
        return new ColorStateList(
                new int[][]{{android.R.attr.state_pressed}, {}},
                new int[]{ON_PRI, normal});
    }

    static String code(String seed) {
        return CODES[(seed.hashCode() & 0x7FFFFFFF) % CODES.length];
    }

    static String randomCode() {
        return CODES[RND.nextInt(CODES.length)];
    }

    /** "Música Ádio" -> "musica adio", pra busca ignorar acento e maiúscula. */
    static String norm(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
    }

    /** Efeito "descriptografando": letras aleatórias que vão virando o texto final. */
    static void scramble(final TextView tv, final String target, long ms) {
        Object old = tv.getTag();
        if (old instanceof ValueAnimator) ((ValueAnimator) old).cancel();
        final String glyphs = "0123456789ABCDEF#%&@$<>/";
        ValueAnimator va = ValueAnimator.ofFloat(0f, 1f);
        va.setDuration(ms);
        va.addUpdateListener(a -> {
            float f = (float) a.getAnimatedValue();
            int n = (int) (f * target.length());
            StringBuilder sb = new StringBuilder(target.length());
            sb.append(target, 0, n);
            for (int i = n; i < target.length(); i++) {
                char ch = target.charAt(i);
                sb.append(ch == ' ' ? ' ' : glyphs.charAt(RND.nextInt(glyphs.length())));
            }
            tv.setText(sb);
        });
        va.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) { tv.setText(target); }
            @Override public void onAnimationCancel(Animator animation) { tv.setText(target); }
        });
        tv.setTag(va);
        va.start();
    }
}
