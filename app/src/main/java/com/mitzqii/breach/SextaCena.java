package com.mitzqii.breach;

import static com.mitzqii.breach.SextaVida.*;

import java.util.ArrayList;
import java.util.Random;

/** Junta laje, corpo e humor num quadro de pixels. A mesma cena serve à janelinha e ao bloqueio. Sem Android. */
final class SextaCena {
    static final int LARG = SextaCenario.LARG * 2;
    static final int NADA = 0, CAFUNE = 1, TOCA_AQUI = 2, MAO_BOBA = 3;
    final int alt; final Tela t; final SextaCenario fundo; private final Armario armario; interface Armario { Modelo pega(int look); } final SextaVida vida; final Sexta corpo = new Sexta();
    /** Janelinha: de perto e com boca suja. Bloqueio: corpo inteiro e comportada. */
    final boolean janela; boolean bloqueado; float incX, incY;
    String fala; private float falaT, falaD, proxFala = 4, acaoT, tempo, pX, pY, zT; private final SextaFalas falas;
    private int cafunes; private float cafuneT; private boolean dormia, carregava; private boolean primeira = true;
    private long agora; private float hora = 12; private final Random r = new Random();
    private final ArrayList<float[]> part = new ArrayList<>(); // x,y,vx,vy,vida,tipo

    SextaCena(Armario m, SextaVida v, int alt, boolean janela) {
        armario = m; vida = v; falas = new SextaFalas(r); this.alt = alt; this.janela = janela; t = new Tela(LARG, alt); fundo = new SextaCenario((alt + 1) / 2); fundo.chaoRel = janela ? .90f : .87f;
    }

    boolean musica; int dia, semana = 1, diaMes = 1, mes = 1; // dia corrido, dia da semana (1 = domingo), data
    private boolean dancava; private int saudou = -1;

    boolean aniversario() { return vida.nivDia == diaMes && vida.nivMes == mes; }
    boolean ehSexta() { return semana == 6; }
    /** 0 uniforme, 1 moletom, 2 pijama, 3 look de sexta. No automático: pijama de noite, look na sexta, moletom no inverno. */
    int look() {
        if (vida.roupa >= 0) return vida.roupa;
        if (dorme() || hora >= 22 || hora < 9) return ehSexta() && hora >= 22 ? 3 : 2;
        return ehSexta() || aniversario() ? 3 : mes >= 6 && mes <= 8 ? 1 : 0;
    }
    /** Uma vez por dia, na janelinha: compras da casa e recado de data. */
    private void bomDia() {
        if (!janela || vida.diaPresente == dia || vida.fora() || dorme()) return;
        boolean primeira = vida.diaPresente == 0; vida.diaPresente = dia;
        if (aniversario()) { vida.ganha(SextaVida.PUDIM, 3); vida.ganha(SextaVida.DRINK, 2); faz(Sexta.FESTA, 6); diz("PARABÉNS, MARCY! TEM PUDIM NA GELADEIRA. EU LEMBREI.", 8); }
        else if (ehSexta()) { vida.ganha(SextaVida.DRINK, 1); vida.premio(1); faz(Sexta.DANCA, 6); diz("É SEXTA, PORRA! MEU DIA! CHEGOU DRINK.", 7); }
        else if (!primeira) { int[] g = vida.premio(1); for (int i = 0; i < g.length; i++) if (g[i] > 0) diz("FUI NA FEIRA. TROUXE " + vida.nome(i).toUpperCase(new java.util.Locale("pt", "BR")) + ".", 5); }
    }
    void voltou() { faz(Sexta.BRAVA, 5); fala("voltou", 6); }

    boolean dorme() { return vida.dormindo(agora, hora); }
    private float esc() { return janela ? .42f : LARG * .262f / 270; }
    private float pe() { return janela ? 78 + 1420 * esc() : alt * .933f; }

    // ---------- acontecimentos
    void acendeuTela() {
        if (vida.fora()) return;
        if (dorme()) { fala("acendeu_dormindo", 3); return; }
        long sumiu = agora - vida.interagiu;
        if (sumiu > 8 * 60 * MIN) { faz(Sexta.BRAVA, 4); fala("oi_sumiu", 4); }
        else if (r.nextInt(4) == 0) faz(Sexta.SUSTO, 1.5f); else { faz(Sexta.TCHAU, 2.4f); if (r.nextInt(3) > 0) fala("oi", 3); }
    }
    void desbloqueou() { vida.abriu++; if (vida.fora()) return; if (!dorme()) { faz(Sexta.FESTA, 1.4f); fala("solta", 1.4f); } }
    void sacudiu() { if (vida.fora()) return; if (falaT > 0 && corpo.acao == Sexta.SUSTO) return; vida.acordadaAte = Math.max(vida.acordadaAte, agora + MIN); faz(Sexta.SUSTO, 1.5f); fala("sacudiu", 3); }

    /** Toque em pixels da cena. */
    int toque(float x, float y) {
        if (vida.fora()) return NADA;
        if (dorme()) { acorda(); return MAO_BOBA; }
        float e = esc(), cx = LARG / 2f + corpo.pose.dx * e, cy = pe() + (150 - 1430) * e, dx = x - cx, dy = y - cy;
        if (dx * dx + dy * dy < 135 * e * 135 * e) { cafune(); return CAFUNE; }
        float my = pe() + (770 - 1430) * e; if (Math.abs(y - my) < 75 * e && Math.abs(Math.abs(dx) - 180 * e) < 65 * e) { vida.interage(agora); vida.soma(CARINHO, 4); faz(Sexta.TOCA, 1.5f); solta(1, 8, cx - 200 * e, cy); fala("toca", 2); return TOCA_AQUI; }
        if (Math.abs(dx) < 150 * e && y > cy && y < pe()) { vida.mexeu(agora); faz(Sexta.BRAVA, 3); fala("bronca", 3); return MAO_BOBA; }
        return NADA;
    }
    private void acorda() { vida.acordadaAte = agora + 2 * MIN; vida.mexeu(agora); vida.soma(CARINHO, -2); faz(Sexta.BRAVA, 4); fala("acordada", 4); }
    private void cafune() {
        cafunes++; cafuneT = 5; vida.interage(agora);
        if (cafunes > 7) { faz(Sexta.BRAVA, 3); fala("cafune_chega", 3); return; }
        vida.soma(CARINHO, 7); faz(Sexta.CAFUNE, 2.2f); solta(0, 4, LARG / 2f + corpo.pose.dx * esc(), pe() - 1360 * esc()); if (cafunes % 3 == 1) fala("cafune", 2.6f);
    }
    /** Serve um item da geladeira. false = não rolou. */
    boolean servir(int i) {
        if (vida.fora() || i != AGUA && vida.tem[i] <= 0) return false;
        if (dorme()) { acorda(); return false; }
        vida.interage(agora); if (corpo.acao == Sexta.COME || corpo.acao == Sexta.BEBE) return false;
        boolean liquido = i == CAFE || i == DRINK || i == AGUA;
        if (!liquido && vida.v[RANGO] > 93) { faz(Sexta.BRAVA, 2.5f); fala("entupida", 3); return false; }
        if (i == DRINK && vida.drinks > 2.5f) { faz(Sexta.CANSADA, 4); fala("chega_drink", 3.5f); return false; }
        if (i != AGUA) vida.tem[i]--;
        int[] e = EFEITO[i]; vida.soma(RANGO, e[0]); vida.soma(SONO, e[1]); vida.soma(CARINHO, e[2]);
        if (i == DRINK) vida.drinks++; if (i == AGUA) vida.drinks = Math.max(0, vida.drinks - 1);
        if (!liquido && vida.digestao <= 0) vida.digestao = 90;
        corpo.item = i; corpo.liquido = corDrink(vida.drink); faz(liquido ? Sexta.BEBE : Sexta.COME, liquido ? 5 : 4.8f);
        fala(liquido || i == PUDIM || r.nextInt(2) == 0 ? "i_" + i : "i_comida", 3.4f);
        return true;
    }
    static int corDrink(String d) { switch (d) { case "Gin tônica": return 0xBFE8F4; case "Cerveja": return 0xF2B632; case "Vinho": return 0x8E1F3F; case "Cuba libre": return 0x6B3A22; case "Batida de coco": return 0xF4EDE0; case "Mojito": return 0x7FD69A; case "Soju": return 0xC8F0D8; default: return 0x9BE07A; } }
    void limpar() { if (vida.lixo == 0 || vida.fora()) return; vida.interage(agora); vida.lixo = 0; vida.soma(CARINHO, 5); faz(Sexta.FESTA, 1.8f); fala("limpou", 3); }

    private void faz(int a, float seg) { if (a == corpo.acao && a != Sexta.PARADA) { acaoT = seg; return; } corpo.faz(a); acaoT = seg; }
    /** Está fazendo algo que pede mais quadros por segundo? */
    boolean agitada() { return !dorme() && (acaoT > 0 || corpo.acao != Sexta.PARADA || corpo.mania != Sexta.M_NADA); }
    void diz(String s, float d) { fala = s; falaT = falaD = d; proxFala = d + 8 + r.nextFloat() * 14; }
    /** Fala algo da situação, com tempo de leitura conforme o tamanho. */
    private void fala(String situacao, float d) {
        java.util.Locale br = new java.util.Locale("pt", "BR"); String q = falas.pega(situacao, janela); if (q.contains("%U") && vida.abriu < 5 || q.contains("%N") && vida.dias(agora) < 2) q = falas.pega(situacao, janela).replace("%U", "MUITOS").replace("%N DIAS", "POUCOS DIAS"); String s = q.replace("%B", "" + vida.bateria).replace("%H", "" + (int) hora).replace("%N", "" + vida.dias(agora)).replace("%U", "" + vida.abriu).replace("%S", "" + (agora - vida.interagiu) / (60 * MIN)).replace("%D", vida.drink.toUpperCase(br));
        diz(s, Math.max(d, 1.4f + s.length() * .062f));
    }
    private void solta(int tipo, int n, float x, float y) { for (int i = 0; i < n; i++) part.add(new float[]{x + r.nextFloat() * 70 - 35, y + r.nextFloat() * 14, r.nextFloat() * 20 - 10, -22 - r.nextFloat() * 22, 1.3f, tipo}); }

    private final ArrayList<String> urna = new ArrayList<>();
    private void vota(String k, int peso) { for (int i = 0; i < peso; i++) urna.add(k); }
    /** Junta tudo o que faz sentido falar agora, com peso, e sorteia. Quanto pior a necessidade, mais ela insiste. */
    private void papo() {
        urna.clear(); if (vida.fazendoMala()) vota("mala", 12); if (vida.bateria <= 15 && !vida.carregando) vota("bat_baixa", 10); else if (vida.bateria <= 30 && !vida.carregando) vota("bat_media", 2);
        String[] n = {"fome", "sono", "carinho", "atencao"}; float menor = 100; for (int k = 0; k < 4; k++) { float x = vida.v[k]; menor = Math.min(menor, x); if (x < 15) vota(n[k] + 3, 9); else if (x < 32) vota(n[k] + 2, 6); else if (x < 52) vota(n[k] + 1, 2); }
        if (vida.lixo > 1) vota("lixo2", 3); else if (vida.lixo == 1) vota("lixo1", 1);
        if (vida.carregando) vota(vida.bateria >= 95 ? "cheia" : "carregando", 4); if (vida.drinks > 1.5f) vota("drinks", 5); if (menor > 70) vota("feliz", 4);
        vota(hora < 5 ? "h_madruga" : hora < 8 ? "h_cedo" : hora < 11 ? "h_manha" : hora < 14 ? "h_almoco" : hora < 18 ? "h_tarde" : hora < 22 ? "h_noite" : "h_tardao", hora < 5 ? 6 : 4);
        if (aniversario()) vota("niver", 8); else if (mes == 12 && (diaMes == 24 || diaMes == 25)) vota("natal", 6); else if (mes == 12 && diaMes > 25) vota("fimdeano", 2); else if (mes == 1 && diaMes < 3) vota("anonovo", 5);
        if (ehSexta()) vota(diaMes == 13 ? "sexta13" : "d_sexta", 5); else vota(new String[]{"d_domingo", "d_segunda", "d_terca", "d_quarta", "d_quinta", "d_sexta", "d_sabado"}[semana - 1], 2);
        int lk = look(); if (lk > 0) vota("look" + lk, 1); vota("toa", menor < 15 ? 1 : 4);
        if (corpo.acao == Sexta.DANCA) { urna.clear(); vota("dancando", 1); }
        String k = urna.get(r.nextInt(urna.size())); fala(k, 3.4f); if (corpo.acao != Sexta.PARADA) return;
        if (k.equals("fome3") || k.equals("atencao3")) faz(Sexta.BRAVA, 3.4f); else if (k.startsWith("sono") || k.equals("h_cedo")) corpo.faze(Sexta.M_BOCEJA); else if (k.startsWith("fome")) corpo.faze(Sexta.M_CINTURA); else if (k.startsWith("carinho")) corpo.faze(Sexta.M_CHUTA);
        else if (k.startsWith("atencao")) corpo.faze(r.nextBoolean() ? Sexta.M_CRUZA : Sexta.M_CELULAR); else if (k.equals("feliz") || k.equals("cheia")) corpo.faze(r.nextBoolean() ? Sexta.M_CANTA : Sexta.M_BALANCA); else if (k.equals("d_sexta") || k.equals("niver") || k.equals("look3")) corpo.faze(Sexta.M_PISCA); else if (k.equals("lixo2")) corpo.faze(Sexta.M_OLHA);
    }

    // ---------- um quadro
    void quadro(float dt, long agora, float hora) {
        this.agora = agora; this.hora = hora; tempo += dt; vida.passar(agora, hora); if (vida.fora()) { vazio(dt); return; }
        boolean d = dorme();
        if (primeira) { primeira = false; dormia = d; carregava = vida.carregando; }
        if (carregava && !vida.carregando && dormia && vida.v[SONO] < 45) { faz(Sexta.BRAVA, 4); fala("tomada_tirou", 3.5f); }
        else if (!carregava && vida.carregando && !d) { faz(Sexta.FESTA, 1.4f); fala("tomada_pos", 3); }
        else if (dormia && !d && acaoT <= 0) { faz(Sexta.FESTA, 1.8f); fala("acordou", 3.4f); }
        dormia = d; carregava = vida.carregando;
        if (tempo > 1.5f && saudou != dia) { saudou = dia; bomDia(); }
        pX += (incX - pX) * Math.min(1, dt * 6); pY += (incY - pY) * Math.min(1, dt * 6);
        acaoT -= dt; cafuneT -= dt; if (cafuneT <= 0) cafunes = 0;
        falaT -= dt; if (falaT <= 0) { fala = null; proxFala -= dt; if (proxFala <= 0) { if (d) { fala("sonha", 3); proxFala += 14; } else papo(); } }
        if (d) corpo.faz(Sexta.DORME);
        else if (acaoT <= 0 || corpo.acao == Sexta.DORME) corpo.faz(musica && vida.v[SONO] >= 20 && !vida.fazendoMala() ? Sexta.DANCA : vida.bateria <= 15 && !vida.carregando || vida.v[SONO] < 20 ? Sexta.CANSADA : vida.v[vida.pior()] < 15 && tempo % 16 < 7 ? Sexta.BRAVA : Sexta.PARADA);
        if (musica && !dancava && corpo.acao == Sexta.DANCA) fala("musica", 3); dancava = musica;
        if (d && (zT -= dt) <= 0) { zT = 1.3f; part.add(new float[]{34, alt * (janela ? .79f : .87f) - 75, 6, -13, 2.8f, 2}); }

        SextaCenario f = fundo; f.hora = hora; f.tempo = tempo; f.pX = pX; f.pY = pY; f.bateria = vida.bateria; f.carregando = vida.carregando; f.apagado = d; if (janela) f.chaoRel = d ? .79f : .90f; f.desenhar();
        int[] a = f.t.px, b = t.px; for (int y = 0; y < alt; y++) { int l = (y >> 1) * SextaCenario.LARG, o = y * LARG; for (int x = 0; x < SextaCenario.LARG; x++) { int c = a[l + x]; b[o++] = c; b[o++] = c; } }
        if (!janela || d) for (int i = 0; i < vida.lixo; i++) lixo(new int[]{34, 214, 58}[i], Math.round(alt * (janela ? .79f : .87f)) + (i == 2 ? 26 : 14), i);
        Modelo modelo = armario.pega(look());
        float mn = vida.v[vida.pior()]; corpo.humor = vida.v[SONO] < 35 ? 1 : vida.v[CARINHO] < 35 || vida.v[ATENCAO] < 35 ? 2 : mn > 70 ? 3 : 0; corpo.falando = fala != null && falaD - falaT < Math.min(falaD - .5f, fala.length() * .058f);
        Modelo.Pose p = corpo.passo(dt, d ? 0 : pX, d ? 0 : pY);
        float zRaiz = p.rz[Modelo.RAIZ]; if (vida.drinks > 1.5f && !d) { p.rz[Modelo.RAIZ] += 2.4f * (float) Math.sin(tempo * 1.7); if (p.rosto == Sexta.NORMAL) p.rosto = Sexta.CORADA; }
        if (d) modelo.desenha(t.px, LARG, alt, p, 131, alt * (janela ? .835f : .905f), .158f, 0, 16);
        else modelo.desenha(t.px, LARG, alt, p, LARG / 2f, pe(), esc(), pX * 12, janela ? 0 : 3);
        p.rz[Modelo.RAIZ] = zRaiz;
        if (vida.fazendoMala() && !d) mala(janela ? 40 : 46, Math.round(alt * (janela ? .83f : .95f)), 2);
        for (int i = part.size() - 1; i >= 0; i--) {
            float[] q = part.get(i); q[0] += q[2] * dt; q[1] += q[3] * dt; q[4] -= dt; if (q[4] <= 0) { part.remove(i); continue; }
            int X = Math.round(q[0]), Y = Math.round(q[1]);
            if (q[5] == 2) t.textoGrande(X, Y, "Z", 0xE6D8FF, q[4] > 1.6f ? 2 : 3);
            else if (q[5] == 1) { t.ret(X - 3, Y, 7, 1, 0xFFF36B); t.ret(X, Y - 3, 1, 7, 0xFFF36B); }
            else { String[] s = {".a.a.", "aabaa", "aaaaa", ".aaa.", "..a.."}; for (int j = 0; j < 5; j++) for (int k = 0; k < 5; k++) if (s[j].charAt(k) != '.') t.ret(X + k * 2 - 5, Y + j * 2, 2, 2, s[j].charAt(k) == 'a' ? 0xFF4F7D : 0xFFC2D2); }
        }
        if (d) for (int i = 0, m = LARG * alt; i < m; i++) { int c = b[i]; b[i] = 0xFF000000 | ((c >> 16 & 255) * 200 >> 8) << 16 | ((c >> 8 & 255) * 200 >> 8) << 8 | Math.min(255, (c & 255) * 235 >> 8); }
        if (!janela && fala != null) legenda();
    }
    /** Ninguém em casa: luz apagada, bagunça e o bilhete na parede. */
    private void vazio(float dt) {
        fala = null; falaT = 0; part.clear(); primeira = true; SextaCenario f = fundo; pX += (incX - pX) * Math.min(1, dt * 6); f.hora = hora; f.tempo = tempo; f.pX = pX; f.pY = pY; f.bateria = vida.bateria; f.carregando = vida.carregando; f.apagado = true; if (janela) f.chaoRel = .79f; f.desenhar();
        int[] a = f.t.px, b = t.px; for (int y = 0; y < alt; y++) { int l = (y >> 1) * SextaCenario.LARG, o = y * LARG; for (int x = 0; x < SextaCenario.LARG; x++) { int c = Tela.mistura(a[l + x], 0x0B0820, .38f); b[o++] = c; b[o++] = c; } }
        for (int i = 0; i < vida.lixo; i++) lixo(new int[]{34, 214, 58}[i], Math.round(alt * (janela ? .79f : .87f)) + (i == 2 ? 26 : 14), i);
        int w = 168, h = 120, x = (LARG - w) / 2, y = Math.round(alt * (janela ? .27f : .42f)); float bal = (float) Math.sin(tempo * 1.4) * 3;
        for (int j = 0; j < h; j++) { int dx = Math.round(bal * j / h); t.ret(x + dx + 4, y + j + 5, w, 1, 0x0A0718); }
        for (int j = 0; j < h; j++) { int dx = Math.round(bal * j / h); t.ret(x + dx, y + j, w, 1, j % 20 == 19 ? 0xD6D0E6 : 0xFFF6DC); t.ret(x + dx + 14, y + j, 1, 1, 0xFF9AA8); }
        t.ret(LARG / 2 - 26, y - 8, 52, 16, 0xE7C65A);
        String[] s = {"FUI.", "VOCÊ SABE", "O QUE FEZ."}; for (int i = 0; i < 3; i++) t.textoGrande(LARG / 2 - Tela.largura(s[i]) * (i == 0 ? 4 : 3) / 2 + 4, y + 22 + (i == 0 ? 0 : 12 + i * 26), s[i], i == 0 ? 0xC4213F : 0x2A1B3E, i == 0 ? 4 : 3);
    }
    private void mala(int x, int y, int e) {
        int w = 34 * e / 2 + 10, h = 24 * e / 2 + 8; t.ret(x - w / 2 - 2, y - h - 2, w + 4, h + 4, 0x140E26); t.ret(x - w / 2, y - h, w, h, 0x8C3B73); t.ret(x - w / 2, y - h / 2, w, 2, 0x5E2650); t.ret(x - 5, y - h - 7, 10, 2, 0x140E26); t.ret(x - 5, y - h - 7, 2, 6, 0x140E26); t.ret(x + 3, y - h - 7, 2, 6, 0x140E26); t.ret(x - 2, y - h / 2 - 1, 4, 5, 0xF3CB5C); t.ret(x + w / 2 - 8, y - h - 3, 9, 5, 0xE7A9C9);
    }
    private void lixo(int x, int y, int k) {
        t.ret(x - 9, y, 20, 2, 0x1B1334);
        if (k == 0) { t.ret(x - 6, y - 9, 13, 9, 0x140E26); t.ret(x - 5, y - 8, 11, 7, 0xE84A6F); t.ret(x - 5, y - 6, 11, 2, 0xFFF0E0); t.ret(x + 7, y - 4, 4, 4, 0xC9C4D8); }
        else if (k == 1) { t.ret(x - 8, y - 7, 17, 7, 0x140E26); t.ret(x - 7, y - 6, 15, 5, 0xD9A25F); t.ret(x - 7, y - 6, 15, 1, 0xF3CB8C); t.ret(x - 2, y - 5, 5, 3, 0xB5483C); }
        else { t.ret(x - 4, y - 11, 9, 11, 0x140E26); t.ret(x - 3, y - 10, 7, 10, 0x5FB56B); t.ret(x - 1, y - 14, 3, 4, 0x5FB56B); }
    }
    private void legenda() {
        ArrayList<String> l = new ArrayList<>(); String a = "";
        for (String w : fala.split(" ")) { String n = a.isEmpty() ? w : a + " " + w; if (Tela.largura(n) > 112 && !a.isEmpty()) { l.add(a); a = w; } else a = n; }
        l.add(a); int lw = 0; for (String s : l) lw = Math.max(lw, Tela.largura(s) * 2); lw += 18; int hh = l.size() * 20 + 8, x = (LARG - lw) / 2, y = Math.round(alt * .72f) - hh / 2;
        t.ret(x - 2, y, lw + 4, hh, 0x140E26); t.ret(x, y - 2, lw, hh + 4, 0x140E26); t.ret(x, y, lw, hh, 0xFFF9F0);
        for (int i = 0; i < l.size(); i++) t.textoGrande(x + (lw - Tela.largura(l.get(i)) * 2) / 2, y + 9 + i * 20, l.get(i), 0x140E26, 2);
    }
}
