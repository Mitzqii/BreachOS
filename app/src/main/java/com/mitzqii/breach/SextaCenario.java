package com.mitzqii.breach;

import java.util.Random;

/** A laje onde a Sexta mora: céu pela hora do dia, cidade com paralaxe e poste. Sem Android. */
final class SextaCenario {
    static final int LARG = 135, TINTA = 0x140E26;
    final Tela t; private final int[] ceu; private final int[][] predios = new int[3][24];
    float hora = 12, tempo, pX, pY, pagina, chaoRel = .87f; int bateria = 80; boolean carregando, apagado, soCidade;
    private float ceuHora = -99; private int ceuChao = -1;
    SextaCenario(int altura) { t = new Tela(LARG, altura); ceu = new int[t.px.length]; Random s = new Random(7); for (int[] p : predios) for (int i = 0; i < 24; i++) p[i] = s.nextInt(1000); }
    int chao() { return Math.round(t.h * chaoRel); }
    int luzX() { return LARG - 13; }
    static final float[] HK = {0, 5, 7, 10, 16, 18.2f, 20, 24};
    static final int[] TOPO = {0x0B0820, 0x140D33, 0x3B3478, 0x2F6FA8, 0x3A6BA6, 0x4B2A78, 0x140D33, 0x0B0820};
    static final int[] BASE = {0x3A1D66, 0x5A2A78, 0xFF9A7A, 0x8FD0D8, 0xE8B98A, 0xFF6E6E, 0x7A2C86, 0x3A1D66};
    private int pal(int[] c) { for (int i = 1; i < HK.length; i++) if (hora <= HK[i]) return Tela.mistura(c[i - 1], c[i], (hora - HK[i - 1]) / (HK[i] - HK[i - 1])); return c[0]; }
    int corCeu() { return pal(TOPO); }
    static final int[] BAYER = {0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5};
    float noite() { return hora < 5 || hora > 20 ? 1 : hora < 8 ? (8 - hora) / 3 : hora > 17 ? (hora - 17) / 3 : 0; }

    void desenhar() {
        int g = chao(), topo = pal(TOPO), base = pal(BASE);
        if (Math.abs(hora - ceuHora) > 0.03f || g != ceuChao) {
            ceuHora = hora; ceuChao = g;
            for (int j = 0; j < t.h; j++) for (int i = 0; i < t.w; i++) {
                float v = Math.min(1, j / (float) (g + 1)) * 9; int q = (int) v;
                if ((v - q) * 16 > BAYER[(j & 3) * 4 + (i & 3)]) q++;
                ceu[j * t.w + i] = Tela.mistura(topo, base, q / 9f);
            }
        }
        System.arraycopy(ceu, 0, t.px, 0, ceu.length);
        float n = noite(); float px = pX * 10 + pagina * 8;
        if (n > 0.2f) for (int i = 0; i < 46; i++) {
            int sx = Math.floorMod(i * 53 + 17 + Math.round(px * 0.15f), t.w), sy = (i * 37) % Math.max(1, (int) (g * 0.62f));
            float br = (float) (0.5 + 0.5 * Math.sin(tempo * (1 + i % 3) + i)); t.mix(sx, sy, 0xFFFFFF, (int) (n * (50 + 170 * br)));
        }
        int lx = Math.round(t.w * 0.8f + px * 0.2f), ly = Math.round(g * 0.40f + pY * 3);
        if (n > 0.4f) { t.disco(lx, ly, 9, 0xF4EBD0); t.disco(lx - 3, ly - 2, 2, 0xD9CDB0); t.disco(lx + 4, ly + 3, 1.5f, 0xD9CDB0); }
        else { for (int j = -15; j <= 15; j++) for (int i = -15; i <= 15; i++) if (i * i + j * j < 225 && ((i + j) & 1) == 0) t.mix(lx + i, ly + j, 0xFFF0B0, 70); t.disco(lx, ly, 9, 0xFFF0B0); }
        boolean apagao = bateria <= 15 && !carregando;
        for (int c = 0; c < 3; c++) camada(c, g, px, n, base, apagao);
        if (soCidade) { t.ret(0, g, t.w, t.h - g, Tela.mistura(base, 0x0B0820, .8f)); return; }
        laje(g, n);
        poste(g, n);
    }

    private void camada(int c, int g, float px, float n, int base, boolean apagao) {
        int cor = Tela.mistura(Tela.mistura(0x2B3F6B, 0x1A1140, n), base, 0.5f - c * 0.2f);
        int off = Math.round(px * (0.35f + c * 0.35f)) - 24, by = -24 + off + 0, alt = 30 + (2 - c) * 17;
        for (int k = 0, X = by; X < t.w + 6; k++) {
            int s = predios[c][k % 24], lw = 11 + s % 9 + c * 3, hh = alt + (s / 9) % 24 - c * 4, y0 = g - hh + Math.round(pY * (1 + c));
            t.ret(X, y0, lw, hh + 6, cor);
            t.ret(X, y0, lw, 1, Tela.mistura(cor, 0xFFFFFF, 0.14f));
            if (s % 4 == 0) { t.ret(X + lw / 2, y0 - 7, 1, 7, cor); if ((int) (tempo + k) % 2 == 0 && !apagao) t.p(X + lw / 2, y0 - 8, 0xFF3355); }
            for (int wy = y0 + 3; wy < g - 2; wy += 4) for (int wx = X + 2; wx < X + lw - 2; wx += 3) {
                int hsh = ((wx - X) * 31 + (wy - y0) * 17 + s * 7) % 13;
                boolean on = !apagao && hsh < 1 + n * 5 && !(hsh == 2 && Math.sin(tempo * 0.7 + s) > 0.6);
                int cj = on ? (s % 3 == 0 ? 0xFF5FC8 : s % 3 == 1 ? 0xFFD36B : 0x5FE8FF) : Tela.mistura(cor, 0x000000, 0.22f);
                t.p(wx, wy, on ? Tela.mistura(cor, cj, 0.45f + 0.2f * c + 0.1f * n) : cj); t.p(wx, wy + 1, on ? Tela.mistura(cor, cj, 0.35f + 0.15f * c) : cj);
            }
            if (c == 2 && k == 3) { // letreiro da casa
                boolean on = !apagao && Math.sin(tempo * 9) + Math.sin(tempo * 2.3) > -1.6; int cn = on ? 0xFF4FB8 : 0x55324F;
                t.ret(X + 2, y0 - 12, 13, 11, 0x120B22); for (int i = 0; i < 13; i++) { t.p(X + 2 + i, y0 - 12, cn); t.p(X + 2 + i, y0 - 2, cn); }
                t.texto(X + 5, y0 - 9, "7K", on ? 0x7DF9FF : 0x3A5560);
            }
            X += lw + (c == 2 ? 3 + s % 7 : 0);
        }
    }

    private void laje(int g, float n) {
        int c1 = Tela.mistura(0x6A5E86, 0x35285A, n), c2 = Tela.mistura(0x574C73, 0x2A1F4A, n);
        t.ret(0, g, t.w, t.h - g, c1); t.ret(0, g, t.w, 1, Tela.mistura(c1, 0xFFFFFF, 0.35f));
        for (int j = g + 3, fila = 0; j < t.h; fila++) { int hh = 7 + fila * 2; t.ret(0, j, t.w, 1, c2); for (int i = (fila % 2) * 14; i < t.w; i += 28) t.ret(i, j, 1, hh, c2); j += hh; }
        for (int j = g + 22; j < t.h; j++) { int a = Math.min(150, (j - g - 22) * 3); for (int i = 0; i < t.w; i++) t.mix(i, j, 0x0B0820, a); }
        t.texto(t.w / 2 - Tela.largura("MITZ 7K") / 2, g + 23, "MITZ 7K", Tela.mistura(c1, 0x7DF9FF, 0.45f));
    }

    private void poste(int g, float n) {
        int X = luzX(); boolean on = !apagado;
        t.ret(X, g - 44, 2, 44, 0x1C1433); t.ret(X - 2, g - 2, 6, 2, 0x1C1433); t.ret(X - 8, g - 46, 10, 2, 0x1C1433);
        t.ret(X - 9, g - 44, 6, 3, on ? 0xFFF1A8 : 0x4A4066);
        if (on && n > 0.15f) for (int j = 0; j < 41; j++) { int m = 3 + j / 3; for (int i = -m; i <= m; i++) t.mix(X - 6 + i, g - 41 + j, 0xFFE58A, (int) (n * (46 - j))); }
        t.ret(X - 3, g - 14, 7, 9, 0x2B2050); t.ret(X - 2, g - 13, 5, 7, 0x40336E); t.p(X - 1, g - 10, TINTA); t.p(X + 1, g - 10, TINTA);
    }
}
