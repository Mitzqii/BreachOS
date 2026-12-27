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
    /** Setinhas do pega-lanche: -1 esquerda, 0 parada, 1 direita. */ int dir; float tempo, resta = 30; int pontos, pegos; float metros; boolean fim, cego; int evento; // evento: 1 pegou, 2 boleto, 3 pulo, 4 acabou
    private float x = LARG / 2f, vx, prox = .4f, tonta, giro;
    /** Escala dela e altura do chão no pega-lanche (embaixo ficam as setinhas). */
    private static final float ESC = .15f; static final float CHAO = .80f;
    // laje
    private final ArrayList<float[]> lajes = new ArrayList<>(); // x0,x1,y,semente
    private float vel = 125, py, vy, px = PX, coiote, pedido; private int pulos; boolean chao = true, parede; private static final int PX = 78;
    /** Meia largura do pé e quanto de quina ela ainda consegue subir. */
    private static final int PE = 8, QUINA = 26;

    SextaGame(Modelo m, int tipo, int alt, float hora) {
        this.m = m; this.tipo = tipo; this.alt = alt; t = new Tela(LARG, alt); fundo = new SextaCenario((alt + 1) / 2); fundo.hora = hora; fundo.chaoRel = CHAO; fundo.soCidade = tipo == LAJE;
        if (tipo == LAJE) { py = alt * .70f; lajes.add(new float[]{-20, 420, py, 3}); while (lajes.get(lajes.size() - 1)[1] < 700) nova(); }
        desenha(.03f);
    }
    int premios() { return Math.min(MAX_PREMIOS, tipo == PEGA ? pontos / 4 : pegos / 4 + (int) (metros / 250)); }

    /** Pulo. Se ela ainda estiver chegando no chão, o toque fica guardado por um instante. */
    void toque() { if (fim || tipo != LAJE || parede) return; pedido = .13f; tentaPular(); }
    private void tentaPular() {
        if (pedido <= 0) return;
        if (chao || coiote > 0) { vy = -385; pulos = 1; } else if (pulos < 2) { vy = -340; pulos = 2; corpo.cambalhota(); } else return;
        pedido = coiote = 0; chao = false; evento = 3;
    }

    void quadro(float dt) {
        if (!fim) { tempo += dt; if (tipo == PEGA) pega(dt); else laje(dt); }
        desenha(dt);
    }

    private float pisoPega() { return alt * CHAO + 22; }
    private void pega(float dt) {
        resta -= dt; if (resta <= 0) { resta = 0; fim = true; evento = 4; return; }
        tonta -= dt; float max = tonta > 0 ? 110 : 300, alvo = dir * max, passo = (dir == 0 ? 1500 : 1150) * dt; vx += Math.max(-passo, Math.min(passo, alvo - vx)); x += vx * dt; if (x < 22) { x = 22; vx = 0; } if (x > LARG - 22) { x = LARG - 22; vx = 0; }
        giro += (Math.max(-1, Math.min(1, vx / 200)) * 46 - giro) * Math.min(1, dt * 12);
        prox -= dt; float dif = 1 - resta / 30;
        if (prox <= 0) { prox = .72f - .34f * dif; int k = r.nextInt(100) < 14 + 14 * dif ? BOLETO : r.nextInt(SextaVida.NI); coisas.add(new float[]{22 + r.nextInt(LARG - 44), -20, k, 135 + 130 * dif + r.nextInt(40)}); }
        float by = pisoPega() - (1430 - 470) * ESC, bx = x + 214 * ESC * (float) Math.sin(Math.toRadians(giro)); // boca da cesta
        for (int i = coisas.size() - 1; i >= 0; i--) {
            float[] c = coisas.get(i); float antes = c[1]; c[1] += c[3] * dt;
            if (antes < by + 10 && c[1] >= by - 4 && Math.abs(c[0] - bx) < (c[2] == BOLETO ? 26 : 39)) { coisas.remove(i); boolean ruim = c[2] == BOLETO; if (ruim) { pontos = Math.max(0, pontos - 3); tonta = 1.1f; evento = 2; } else { pontos++; evento = 1; } pop.add(new float[]{bx, by - 18, .7f, ruim ? 1 : 0}); }
            else if (c[1] > pisoPega() + 4) coisas.remove(i);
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
        if (parede) px -= dx; // bateu na lateral: o prédio leva ela junto enquanto cai
        float antes = py; boolean tinha = chao; vy += 980 * dt; py += vy * dt; chao = false; coiote -= dt; pedido -= dt;
        if (!parede) for (float[] l : lajes) {
            if (px + PE < l[0] - 3 || px - PE > l[1] + 3) continue; // fora desse telhado
            float fundo = py - l[2]; if (fundo < 0) continue;
            boolean porCima = vy >= 0 && antes <= l[2] + 2, entrou = px + PE - dx - 2 < l[0] - 3; // entrou = estava no vão até o quadro passado
            if (porCima || entrou && fundo <= QUINA && vy > -200) { py = l[2]; vy = 0; chao = true; pulos = 0; coiote = .1f; }
            else if (entrou) { parede = true; tonta = 9; vy = Math.max(vy, 40); px = l[0] - 3 - PE - 6; evento = 2; }
        }
        if (tinha && !chao && pulos == 0) coiote = .1f; if (!chao && pulos == 0 && coiote <= 0) pulos = 1; if (chao) tentaPular(); else if (pedido > 0 && !parede) tentaPular();
        for (int i = coisas.size() - 1; i >= 0; i--) {
            float[] c = coisas.get(i); c[0] -= dx; boolean ruim = c[2] == BOLETO;
            if (!parede && Math.abs(c[0] - px) < (ruim ? 17 : 25) && c[1] > py - (ruim ? 14 : 165) && c[1] < py + 12) { coisas.remove(i); if (ruim) { tonta = 1; vel = Math.max(115, vel - 55); pegos = Math.max(0, pegos - 2); evento = 2; } else { pegos++; evento = 1; } pop.add(new float[]{c[0], c[1], .7f, ruim ? 1 : 0}); }
            else if (c[0] < -20) coisas.remove(i);
        }
        if (py > alt + 190) { fim = true; evento = 4; }
    }

    private void desenha(float dt) {
        if (cego) return; // testes
        fundo.tempo = tempo; if (tipo == LAJE) fundo.pagina = -metros * .035f % 60; else fundo.pX = (x / LARG - .5f) * .8f; fundo.desenhar();
        int[] a = fundo.t.px, b = t.px; for (int y = 0; y < alt; y++) { int l = (y >> 1) * SextaCenario.LARG, o = y * LARG; for (int i = 0; i < SextaCenario.LARG; i++) { int c = a[l + i]; b[o++] = c; b[o++] = c; } }
        if (tipo == LAJE) for (float[] l : lajes) predio(l);
        Modelo.Pose p; float cx, base, esc, giro;
        if (tipo == PEGA) {
            int ac = fim ? pontos >= 4 ? Sexta.FESTA : Sexta.BRAVA : Sexta.PEGA; if (corpo.acao != ac) corpo.faz(ac); corpo.ritmo = vx / 300; if (fim) this.giro *= .85f; p = corpo.passo(dt, 0, 0); if (tonta > 0 && !fim) { p.rosto = Sexta.ASSUSTADA; p.rz[Modelo.CABECA] += 9 * (float) Math.sin(tempo * 22); } cx = x; base = pisoPega(); esc = ESC; giro = this.giro;
        } else {
            corpo.vy = vy; corpo.caindo = parede; corpo.ritmo = .8f + vel / 420; corpo.faz(parede ? Sexta.SUSTO : chao || coiote > 0 && vy >= 0 && pulos == 0 ? Sexta.CORRE : Sexta.PULA); p = corpo.passo(dt, 0, 0); if (tonta > 0) p.rosto = Sexta.ASSUSTADA; cx = px; base = py; esc = .12f; giro = 72;
        }
        m.desenha(t.px, LARG, alt, p, cx, base, esc, giro, 0);
        for (float[] c : coisas) if (c[0] > -20 && c[0] < LARG + 20) icone(t, (int) c[2], Math.round(c[0]), Math.round(c[1] + (tipo == LAJE && c[2] != BOLETO ? (float) Math.sin(tempo * 4 + c[1]) * 3 : 0)), tipo == PEGA || c[2] == BOLETO ? 3 : 2);
        for (int i = pop.size() - 1; i >= 0; i--) { float[] q = pop.get(i); q[2] -= dt; q[1] -= 40 * dt; if (q[2] <= 0) { pop.remove(i); continue; } String s = q[3] == 1 ? tipo == PEGA ? "-3" : "BOLETO!" : "+1"; int X = Math.round(q[0]) - Tela.largura(s) * 3 / 2, Y = Math.round(q[1]); t.textoGrande(X + 1, Y + 2, s, 0x140E26, 3); t.textoGrande(X, Y, s, q[3] == 1 ? 0xFF5A6E : 0xFFF36B, 3); }
    }
    private void predio(float[] l) {
        int x0 = Math.round(l[0]), x1 = Math.round(l[1]), y = Math.round(l[2]), s = (int) l[3]; if (x1 < 0 || x0 > LARG) return;
        t.ret(x0, y, x1 - x0, alt - y, 0x241A44); t.ret(x0 - 3, y, x1 - x0 + 6, 6, 0x8A7BB0); t.ret(x0 - 3, y, x1 - x0 + 6, 2, 0xC7BBE6);
        for (int j = y + 16; j < alt; j += 20) for (int i = x0 + 10; i < x1 - 12; i += 18) { int h = ((i - x0) * 31 + (j - y) * 17 + s) % 11; t.ret(i, j, 8, 10, h < 4 ? s % 3 == 0 ? 0xE85FB8 : s % 3 == 1 ? 0xE8C060 : 0x55CFE8 : 0x1A1236); }
        int bx = x0 + 34 + s % 40; if (bx + 26 < x1) { t.ret(bx, y + 9, 26, 5, 0x3A2C66); t.ret(bx + 4, y + 10, 18, 1, 0x6A58A0); }
    }
}
