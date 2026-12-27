package com.mitzqii.breach;

import java.util.ArrayList;
import java.util.Random;

/** Regras e desenho dos minigames da Sexta, sem Android. A tela (toque, inclinação, textos) fica na SextaJogo. */
final class SextaGame {
    static final int PEGA = 0, LAJE = 1, LARG = SextaCena.LARG, MAX_PREMIOS = 5;
    static final String[] NOME = {"PEGA-LANCHE", "FUGA NA LAJE"};
    static final String[][] ICONE = {
        {"...bb....", "..bcab...", "..baab...", ".bcaaab..", ".baaaab..", "bcaaaaab.", "baaaaaab.", ".bbbbbb..", "........."},
        {"........b", "......bbc", "....bbaab", "..bbaaab.", ".baaaab..", "bcaaab...", ".baab....", "..bb.....", "........."},
        {"bbbbbbbbb", "bccccccb.", ".baadab..", ".badaab..", "..baab...", "..bdab...", "...ab....", "...b.....", "........."},
        {"..e.e....", "...e.e...", "..e.e....", "ccccccccc", "bdaadaadb", "baaaaaaab", ".baaaaab.", "..bbbbb..", "........."},
        {".........", "..bbbbb..", ".bbbbbbb.", ".baaaaab.", ".aaaaaaa.", "caaaaaaac", "aaaaaaaaa", "eeeeeeeee", ".eeeeeee."},
        {"..e..e...", "...e..e..", "..e..e...", "ccccccc..", "caaaaacc.", "caaaaac.c", "caaaaacc.", "ccccccc..", "........."},
        {"......d..", ".....d...", "ccccdcccb", "caaadaacb", ".caaaaac.", "..caaac..", "...cac...", "....c....", "..ccccc.."},
        {"eeeeeeee.", "eddddddee", "e......e.", "e.aaaa.e.", "e......e.", "e.aaa..e.", "e.ddddde.", "eeeeeeee.", "........."}};
    static final int[][] COR = {
        {0xD98A3A, 0x7A421A, 0xF6C274, 0, 0}, {0xE8B45C, 0x9A6426, 0xFFE0A0, 0, 0}, {0xFFD25A, 0xB5642A, 0xE59A4A, 0xD63C3C, 0}, {0xF2E2A8, 0xB23A48, 0xF4F0F8, 0xE86A5A, 0xC8C4DC}, {0xF0B64A, 0x8A4A1A, 0xFFE08A, 0, 0xE8E4F4},
        {0x5A3420, 0, 0xF4F0F8, 0, 0xC8C4DC}, {0x9BE07A, 0x6FBF4A, 0xDDF2F4, 0xFF50AA, 0}, {0x8A86A0, 0, 0, 0xE23A4A, 0xF6F2EC}};
    static final int BOLETO = 7;

    static void icone(Tela t, int k, int x, int y, int e) {
        for (int j = 0; j < 9; j++) for (int i = 0; i < 9; i++) { int c = "abcde".indexOf(ICONE[k][j].charAt(i)); if (c >= 0) t.ret(x + (i - 4) * e, y + (j - 5) * e, e, e, COR[k][c]); else if (k == BOLETO && j > 0 && j < 7 && i > 0 && i < 7) t.ret(x + (i - 4) * e, y + (j - 5) * e, e, e, 0xFFFFFF); }
    }

    final int tipo, alt; final Tela t; private final Modelo m; private final SextaCenario fundo; private final Sexta corpo = new Sexta(); private final Random r = new Random();
    private final ArrayList<float[]> coisas = new ArrayList<>(), pop = new ArrayList<>(); // x,y,tipo,vel  |  x,y,vida,tipo
    float inclina, dedo = -1, tempo, resta = 30; int pontos, pegos; float metros; boolean fim, cego; int evento; // evento: 1 pegou, 2 boleto, 3 pulo, 4 acabou
    private float x = LARG / 2f, vx, prox = .4f, tonta;
    // laje
    private final ArrayList<float[]> lajes = new ArrayList<>(); // x0,x1,y,semente
    private float vel = 125, py, vy; private int pulos; private boolean chao = true; private static final int PX = 78;

    SextaGame(Modelo m, int tipo, int alt, float hora) {
        this.m = m; this.tipo = tipo; this.alt = alt; t = new Tela(LARG, alt); fundo = new SextaCenario((alt + 1) / 2); fundo.hora = hora; fundo.chaoRel = tipo == PEGA ? .93f : .80f; fundo.soCidade = tipo == LAJE;
        if (tipo == LAJE) { py = alt * .70f; lajes.add(new float[]{-20, 420, py, 3}); while (lajes.get(lajes.size() - 1)[1] < 700) nova(); }
        desenha(.03f);
    }
    int premios() { return Math.min(MAX_PREMIOS, tipo == PEGA ? pontos / 4 : pegos / 4 + (int) (metros / 250)); }

    void toque() { if (fim || tipo != LAJE || pulos >= 2) return; vy = pulos == 0 ? -385 : -330; pulos++; chao = false; evento = 3; }

    void quadro(float dt) {
        if (!fim) { tempo += dt; if (tipo == PEGA) pega(dt); else laje(dt); }
        desenha(dt);
    }

    private void pega(float dt) {
        resta -= dt; if (resta <= 0) { resta = 0; fim = true; evento = 4; return; }
        tonta -= dt; float alvo = dedo >= 0 ? dedo : LARG / 2f + Math.max(-1, Math.min(1, inclina * 1.7f)) * (LARG / 2f - 18), max = tonta > 0 ? 70 : 330;
        float d = Math.max(-max * dt, Math.min(max * dt, alvo - x)); x = Math.max(18, Math.min(LARG - 18, x + d)); vx = d / Math.max(.001f, dt);
        prox -= dt; float dif = 1 - resta / 30;
        if (prox <= 0) { prox = .72f - .34f * dif; int k = r.nextInt(100) < 18 + 14 * dif ? BOLETO : r.nextInt(SextaVida.NI); coisas.add(new float[]{22 + r.nextInt(LARG - 44), -20, k, 135 + 130 * dif + r.nextInt(40)}); }
        float topo = alt * .93f - 205;
        for (int i = coisas.size() - 1; i >= 0; i--) {
            float[] c = coisas.get(i); c[1] += c[3] * dt;
            if (c[1] > topo && c[1] < topo + 95 && Math.abs(c[0] - x) < 34) { coisas.remove(i); boolean ruim = c[2] == BOLETO; if (ruim) { pontos = Math.max(0, pontos - 3); tonta = 1.1f; evento = 2; } else { pontos++; evento = 1; } pop.add(new float[]{c[0], c[1], .7f, ruim ? 1 : 0}); }
            else if (c[1] > alt + 20) coisas.remove(i);
        }
    }

    private void nova() {
        float[] u = lajes.get(lajes.size() - 1); float vao = 38 + r.nextInt(30) + (vel - 125) * .62f, w = 150 + r.nextInt(150) + (vel - 125) * .35f, y = Math.max(alt * .56f, Math.min(alt * .82f, u[2] + r.nextInt(111) - 60));
        float x0 = u[1] + vao; lajes.add(new float[]{x0, x0 + w, y, r.nextInt(1000)});
        int n = 1 + r.nextInt(3); for (int i = 0; i < n; i++) coisas.add(new float[]{x0 + w * (i + 1) / (n + 1), y - 62 - r.nextInt(2) * 50, r.nextInt(SextaVida.NI), 0});
        if (w > 200 && metros > 40 && r.nextInt(5) < 3) coisas.add(new float[]{x0 + w * .62f, y - 13, BOLETO, 0});
    }
    private void laje(float dt) {
        vel = Math.min(440, vel + 5.5f * dt); float dx = vel * dt; metros += dx / 16; tonta -= dt;
        for (float[] l : lajes) { l[0] -= dx; l[1] -= dx; } while (lajes.get(0)[1] < -30) lajes.remove(0); while (lajes.get(lajes.size() - 1)[1] < LARG + 520) nova();
        float antes = py; vy += 980 * dt; py += vy * dt; chao = false;
        for (float[] l : lajes) if (PX + 9 > l[0] && PX - 11 < l[1] && antes <= l[2] + 9 && py >= l[2] && vy >= 0) { py = l[2]; vy = 0; chao = true; pulos = 0; }
        if (!chao && pulos == 0 && vy > 60) pulos = 1;
        for (int i = coisas.size() - 1; i >= 0; i--) {
            float[] c = coisas.get(i); c[0] -= dx; boolean ruim = c[2] == BOLETO;
            if (Math.abs(c[0] - PX) < (ruim ? 17 : 25) && c[1] > py - (ruim ? 14 : 165) && c[1] < py + 12) { coisas.remove(i); if (ruim) { tonta = 1; vel = Math.max(115, vel - 55); pegos = Math.max(0, pegos - 2); evento = 2; } else { pegos++; evento = 1; } pop.add(new float[]{c[0], c[1], .7f, ruim ? 1 : 0}); }
            else if (c[0] < -20) coisas.remove(i);
        }
        if (py > alt + 170) { fim = true; evento = 4; }
    }

    private void desenha(float dt) {
        if (cego) return; // testes
        fundo.tempo = tempo; if (tipo == LAJE) fundo.pagina = -metros * .035f % 60; else fundo.pX = (x / LARG - .5f) * .8f; fundo.desenhar();
        int[] a = fundo.t.px, b = t.px; for (int y = 0; y < alt; y++) { int l = (y >> 1) * SextaCenario.LARG, o = y * LARG; for (int i = 0; i < SextaCenario.LARG; i++) { int c = a[l + i]; b[o++] = c; b[o++] = c; } }
        if (tipo == LAJE) for (float[] l : lajes) predio(l);
        Modelo.Pose p; float cx, base, esc, giro;
        if (tipo == PEGA) {
            boolean anda = Math.abs(vx) > 45 && !fim; int ac = fim ? pontos >= 4 ? Sexta.FESTA : Sexta.BRAVA : tonta > 0 ? Sexta.SUSTO : Sexta.PEGA; if (corpo.acao != ac && !(ac == Sexta.SUSTO && corpo.acao == Sexta.BRAVA)) corpo.faz(ac); p = corpo.passo(dt, 0, 0); cx = x; base = alt * .955f; esc = .148f; giro = anda ? Math.max(-38, Math.min(38, vx * .16f)) : 0;
            if (anda && tonta <= 0) { float s = Sexta.sen(tempo, .34f); p.rx[Modelo.CE] = 26 * s; p.rx[Modelo.CD] = -26 * s; p.rx[Modelo.PE] = -14 - 20 * Math.max(0, -s); p.rx[Modelo.PD] = -14 - 20 * Math.max(0, s); p.dy = -14 * Math.abs(s); }
        } else { corpo.faz(chao ? Sexta.CORRE : Sexta.PULA); p = corpo.passo(dt, 0, 0); if (tonta > 0) p.rosto = Sexta.ASSUSTADA; cx = PX; base = py; esc = .115f; giro = 72; }
        m.desenha(t.px, LARG, alt, p, cx, base, esc, giro, 0);
        for (float[] c : coisas) if (c[0] > -20 && c[0] < LARG + 20) icone(t, (int) c[2], Math.round(c[0]), Math.round(c[1] + (tipo == LAJE && c[2] != BOLETO ? (float) Math.sin(tempo * 4 + c[1]) * 3 : 0)), tipo == PEGA || c[2] == BOLETO ? 3 : 2);
        for (int i = pop.size() - 1; i >= 0; i--) { float[] q = pop.get(i); q[2] -= dt; q[1] -= 40 * dt; if (q[2] <= 0) { pop.remove(i); continue; } String s = q[3] == 1 ? tipo == PEGA ? "-3" : "BOLETO!" : "+1"; int X = Math.round(q[0]) - Tela.largura(s) * 3 / 2, Y = Math.round(q[1]); t.textoGrande(X + 1, Y + 2, s, 0x140E26, 3); t.textoGrande(X, Y, s, q[3] == 1 ? 0xFF5A6E : 0xFFF36B, 3); }
    }
    private void predio(float[] l) {
        int x0 = Math.round(l[0]), x1 = Math.round(l[1]), y = Math.round(l[2]), s = (int) l[3]; if (x1 < 0 || x0 > LARG) return;
        t.ret(x0, y, x1 - x0, alt - y, 0x241A44); t.ret(x0 - 3, y, x1 - x0 + 6, 6, 0x8A7BB0); t.ret(x0 - 3, y, x1 - x0 + 6, 2, 0xC7BBE6);
        for (int j = y + 16; j < alt; j += 20) for (int i = x0 + 10; i < x1 - 12; i += 18) { int h = ((i - x0) * 31 + (j - y) * 17 + s) % 11; t.ret(i, j, 8, 10, h < 4 ? s % 3 == 0 ? 0xE85FB8 : s % 3 == 1 ? 0xE8C060 : 0x55CFE8 : 0x1A1236); }
        if (s % 3 == 0) { int ax = x0 + 24; t.ret(ax, y - 34, 2, 34, 0x140E26); t.ret(ax - 7, y - 30, 16, 2, 0x140E26); t.ret(ax - 1, y - 37, 4, 3, (int) (tempo * 2) % 2 == 0 ? 0xFF3355 : 0x5A2030); }
    }
}
