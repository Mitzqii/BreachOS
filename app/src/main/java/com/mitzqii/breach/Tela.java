package com.mitzqii.breach;

/** Framebuffer de pixelzão, com letrinha própria. */
final class Tela {
    final int w, h; final int[] px;
    Tela(int w, int h) { this.w = w; this.h = h; px = new int[w * h]; }

    void p(int x, int y, int c) { if (x >= 0 && y >= 0 && x < w && y < h) px[y * w + x] = c | 0xFF000000; }
    /** Mistura: a de 0 a 255. */
    void mix(int x, int y, int c, int a) {
        if (x >= 0 && y >= 0 && x < w && y < h) { int i = y * w + x; px[i] = mistura(px[i], c, a / 255f); }
    }
    void ret(int x, int y, int rw, int rh, int c) {
        int x0 = Math.max(0, x), x1 = Math.min(w, x + rw), y1 = Math.min(h, y + rh);
        for (int j = Math.max(0, y); j < y1; j++) for (int i = x0; i < x1; i++) px[j * w + i] = c | 0xFF000000;
    }
    void disco(int cx, int cy, float r, int c) {
        int n = (int) Math.ceil(r);
        for (int j = -n; j <= n; j++) for (int i = -n; i <= n; i++) if (i * i + j * j <= r * r) p(cx + i, cy + j, c);
    }
    void linha(int x0, int y0, int x1, int y1, int c) {
        int n = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        for (int k = 0; k <= n; k++) p(Math.round(x0 + (x1 - x0) * (n == 0 ? 0 : k / (float) n)), Math.round(y0 + (y1 - y0) * (n == 0 ? 0 : k / (float) n)), c);
    }
    /** Texto ampliado: cada pixel da letra vira um quadrado de e x e. */
    void textoGrande(int x, int y, String s, int cor, int e) {
        Tela q = new Tela(largura(s) + 2, 14); q.texto(0, 5, s, 0xFFFFFF);
        for (int j = 0; j < q.h; j++) for (int i = 0; i < q.w; i++) if (q.px[j * q.w + i] != 0) ret(x + i * e, y + (j - 5) * e, e, e, cor);
    }
    /** Desenho em texto: cada letra vira uma cor da paleta; ponto é transparente. */
    void sprite(int x, int y, String[] s, String chaves, int... cores) {
        for (int j = 0; j < s.length; j++) for (int i = 0; i < s[j].length(); i++) {
            int k = chaves.indexOf(s[j].charAt(i));
            if (k >= 0) p(x + i, y + j, cores[k]);
        }
    }
    static int mistura(int a, int b, float t) {
        t = t < 0 ? 0 : t > 1 ? 1 : t;
        int r = (int) (((a >> 16) & 255) + (((b >> 16) & 255) - ((a >> 16) & 255)) * t);
        int g = (int) (((a >> 8) & 255) + (((b >> 8) & 255) - ((a >> 8) & 255)) * t);
        int l = (int) ((a & 255) + ((b & 255) - (a & 255)) * t);
        return 0xFF000000 | r << 16 | g << 8 | l;
    }

    private static final String LETRAS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789.,!?-:+%/'";
    private static final String[] F = {
        "010101111101101","110101110101110","011100100100011","110101101101110","111100110100111","111100110100100",
        "011100101101011","101101111101101","111010010010111","001001001101010","101101110101101","100100100100111",
        "1000111011101011000110001","10011101101110011001","010101101101010","110101110100100","010101101110011","110101110101101",
        "011100010001110","111010010010010","101101101101111","101101101101010","1000110001101011101110001","101101010101101",
        "101101010010010","111001010100111","111101101101111","010110010010111","110001010100111","110001010001110",
        "101101111001001","111100110001110","011100111101111","111001010010010","111101111101111","111101111001110",
        "00001","00011","11101","110001010000010","000000111000000","01010","000010111010000","101001010100101","001001010100100","11000"};
    private static final String ACENTO = "ÁÂÃÀÉÊÍÓÔÕÚÇ", BASE = "AAAAEEIOOOUC", TIPO = "/^~\\/^//^~/,";

    private static int idx(char c) {
        int a = ACENTO.indexOf(c); if (a >= 0) c = BASE.charAt(a);
        return LETRAS.indexOf(c);
    }
    static int largura(String s) {
        int n = 0;
        for (char c : s.toCharArray()) { int k = idx(c); n += k < 0 ? 3 : F[k].length() / 5 + 1; }
        return Math.max(0, n - 1);
    }
    void texto(int x, int y, String s, int cor) {
        for (char c : s.toCharArray()) {
            int k = idx(c); if (k < 0) { x += 3; continue; }
            int lw = F[k].length() / 5;
            for (int j = 0; j < 5; j++) for (int i = 0; i < lw; i++) if (F[k].charAt(j * lw + i) == '1') p(x + i, y + j, cor);
            int a = ACENTO.indexOf(c);
            if (a >= 0) switch (TIPO.charAt(a)) {
                case '/': p(x + 1, y - 2, cor); p(x + 2, y - 3, cor); break;
                case '\\': p(x + 1, y - 2, cor); p(x, y - 3, cor); break;
                case '^': p(x, y - 2, cor); p(x + 1, y - 3, cor); p(x + 2, y - 2, cor); break;
                case '~': p(x, y - 2, cor); p(x + 1, y - 3, cor); p(x + 2, y - 2, cor); p(x + 3, y - 3, cor); break;
                default: p(x + 1, y + 5, cor); p(x, y + 6, cor);
            }
            x += lw + 1;
        }
    }
}
