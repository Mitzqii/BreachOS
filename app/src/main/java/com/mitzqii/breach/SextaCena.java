package com.mitzqii.breach;

import static com.mitzqii.breach.SextaVida.*;

import java.util.ArrayList;
import java.util.Random;

/** Junta laje, corpo e humor num quadro de pixels. A mesma cena serve à janelinha e ao bloqueio. Sem Android. */
final class SextaCena {
    static final int LARG = SextaCenario.LARG * 2;
    static final int NADA = 0, CAFUNE = 1, TOCA_AQUI = 2, MAO_BOBA = 3;
    final int alt; final Tela t; final SextaCenario fundo; private final Modelo modelo; final SextaVida vida; private final Sexta corpo = new Sexta();
    /** Janelinha: de perto e com boca suja. Bloqueio: corpo inteiro e comportada. */
    final boolean janela; boolean bloqueado; float incX, incY;
    String fala; private float falaT, proxFala = 4, acaoT, tempo, pX, pY, zT, comando;
    private int cafunes; private float cafuneT; private boolean dormia, carregava; private boolean primeira = true;
    private long agora; private float hora = 12; private final Random r = new Random();
    private final ArrayList<float[]> part = new ArrayList<>(); // x,y,vx,vy,vida,tipo

    SextaCena(Modelo m, SextaVida v, int alt, boolean janela) {
        modelo = m; vida = v; this.alt = alt; this.janela = janela; t = new Tela(LARG, alt); fundo = new SextaCenario((alt + 1) / 2); fundo.chaoRel = janela ? .90f : .87f;
    }

    boolean dorme() { return vida.dormindo(agora, hora); }
    private float esc() { return janela ? .42f : LARG * .262f / 270; }
    private float pe() { return janela ? 78 + 1420 * esc() : alt * .933f; }

    // ---------- acontecimentos
    void acendeuTela() {
        if (dorme()) { diz(um("ZZZ... SAI...", "5 MINUTINHOS...", "APAGA ISSO..."), 3); return; }
        long sumiu = agora - vida.interagiu;
        if (sumiu > 8 * 60 * MIN) { faz(Sexta.BRAVA, 4); diz(um("OLHA QUEM LEMBROU", (sumiu / (60 * MIN)) + " HORAS. EU CONTEI.", "AH, VOCÊ."), 3.5f); }
        else if (r.nextInt(4) == 0) faz(Sexta.SUSTO, 1.5f); else { faz(Sexta.TCHAU, 2.4f); if (r.nextInt(2) == 0) diz(um("OI, SUMIDA", "TE VI, HEIN", "SÓ VEIO VER A HORA?"), 2.5f); }
    }
    void desbloqueou() { vida.abriu++; if (!dorme()) faz(Sexta.FESTA, 1.4f); }
    void sacudiu() { if (falaT > 0 && corpo.acao == Sexta.SUSTO) return; vida.acordadaAte = Math.max(vida.acordadaAte, agora + MIN); faz(Sexta.SUSTO, 1.5f); diz(boca("TERREMOTO, PORRA!", "TERREMOTO!"), 2.5f); }

    /** Toque em pixels da cena. */
    int toque(float x, float y) {
        if (dorme()) { acorda(); return MAO_BOBA; }
        float e = esc(), cx = LARG / 2f, cy = pe() + (150 - 1430) * e, dx = x - cx, dy = y - cy;
        if (dx * dx + dy * dy < 135 * e * 135 * e) { cafune(); return CAFUNE; }
        float my = pe() + (770 - 1430) * e; if (Math.abs(y - my) < 75 * e && Math.abs(Math.abs(dx) - 180 * e) < 65 * e) { vida.interage(agora); vida.soma(CARINHO, 4); faz(Sexta.TOCA, 1.5f); solta(1, 8, cx - 200 * e, cy); diz(um("TOCA AÍ!", "FECHOU.", "ISSO!"), 2); return TOCA_AQUI; }
        if (Math.abs(dx) < 150 * e && y > cy && y < pe()) { vida.interagiu = agora; faz(Sexta.BRAVA, 3); diz(boca(um("TIRA A MÃO, CARALHO", "CUTUCA A MÃE", "MEU OLHO É AQUI EM CIMA"), "EI. MÃOS."), 2.5f); return MAO_BOBA; }
        return NADA;
    }
    private void acorda() { vida.acordadaAte = agora + 2 * MIN; vida.interagiu = agora; vida.soma(CARINHO, -2); faz(Sexta.BRAVA, 4); diz(boca(um("EU TAVA DORMINDO, CACETE", "QUE HORAS SÃO, PORRA?"), "EU TAVA DORMINDO"), 3.5f); }
    private void cafune() {
        cafunes++; cafuneT = 5; vida.interage(agora);
        if (cafunes > 7) { faz(Sexta.BRAVA, 3); diz(boca(um("CHEGA, MEU CABELO!", "VAI FICAR CARECA ESSA MERDA"), "CHEGA!"), 2.5f); return; }
        vida.soma(CARINHO, 7); faz(Sexta.PARADA, 1.6f); comando = 1.6f; solta(0, 4, LARG / 2f, pe() - 1360 * esc()); if (cafunes % 3 == 1) diz(um("HMM. CONTINUA.", "TÁ, EU DEIXO", "NÃO CONTA PRA NINGUÉM"), 2.2f);
    }
    void comer() {
        if (dorme()) { acorda(); return; }
        vida.interage(agora); if (corpo.acao == Sexta.COME) return;
        if (vida.v[RANGO] > 93) { faz(Sexta.BRAVA, 2.5f); diz(boca("TÔ CHEIA, QUER ME ENTUPIR?", "TÔ CHEIA"), 2.5f); return; }
        vida.soma(RANGO, 30); vida.soma(CARINHO, 2); if (vida.digestao <= 0) vida.digestao = 90; faz(Sexta.COME, 4.8f); diz(um("NHAM.", "FINALMENTE", "NOTA 8. FALTOU BACON."), 3);
    }
    void beber() {
        if (dorme()) { acorda(); return; }
        vida.interage(agora); if (corpo.acao == Sexta.BEBE) return;
        if (vida.drinks > 2.5f) { faz(Sexta.CANSADA, 4); diz(um("CHEGA. ME VÊ UMA ÁGUA.", "TÔ VENDO DUAS DE VOCÊ", "ÁGUA. AGORA."), 3.5f); return; }
        vida.drinks++; vida.soma(CARINHO, 10); vida.soma(SONO, -3); faz(Sexta.BEBE, 5); diz(um("SAÚDE!", "AGORA SIM", "SEXTA É ESTADO DE ESPÍRITO"), 3);
    }
    void limpar() { if (vida.lixo == 0) return; vida.interage(agora); vida.lixo = 0; vida.soma(CARINHO, 5); faz(Sexta.FESTA, 1.8f); diz(um("NEM ERA MEU", "OLHA, TEM CHÃO", "VOCÊ LIMPA, EU SUPERVISIONO"), 3); }

    private void faz(int a, float seg) { if (a == corpo.acao && a != Sexta.PARADA) { acaoT = seg; return; } corpo.faz(a); acaoT = seg; }
    private String um(String... a) { return a[r.nextInt(a.length)]; }
    private String boca(String suja, String limpa) { return janela ? suja : limpa; }
    void diz(String s, float d) { fala = s; falaT = d; proxFala = d + 10 + r.nextFloat() * 16; }
    private void solta(int tipo, int n, float x, float y) { for (int i = 0; i < n; i++) part.add(new float[]{x + r.nextFloat() * 70 - 35, y + r.nextFloat() * 14, r.nextFloat() * 20 - 10, -22 - r.nextFloat() * 22, 1.3f, tipo}); }

    private String papo() {
        if (vida.bateria <= 15 && !vida.carregando) return um("CADÊ O CARREGADOR?", "BATERIA " + vida.bateria + "%. CORAGEM.", "VOU APAGAR E A CULPA É SUA");
        int k = vida.pior();
        if (vida.v[k] < 30) switch (k) {
            case RANGO: return boca(um("TÔ COM FOME, PORRA", "VOU COMER SEU ÍCONE", "RANGO. AGORA."), um("TÔ COM FOME", "COMERIA UM ÍCONE"));
            case SONO: return um("QUE SONO...", "ME PÕE NO CARREGADOR", "TÔ NO MODO ECONOMIA");
            case CARINHO: return boca(um("CAFUNÉ NÃO DÓI, SABIA?", "NINGUÉM ME AMA NESSA MERDA"), um("CAFUNÉ NÃO DÓI, SABIA?", "UM CARINHO, TALVEZ?"));
            default: return boca(um("OI? EU EXISTO, CACETE", "VOU ARRUMAR MINHA MALA"), um("OI? EU EXISTO", "TÁ ME IGNORANDO?"));
        }
        if (vida.lixo > 1) return um("ESSA BAGUNÇA NÃO É MINHA", "FAXINA, POR FAVOR");
        if (vida.carregando) return um("HMMM, ELETRICIDADE", "CAMA QUENTINHA", "220V DE SABOR");
        if (hora >= 23 || hora < 5) return um("VAI DORMIR, CRIATURA", "AMANHÃ VOCÊ RECLAMA", "OLHA A HORA");
        if (hora > 17) return um("CADÊ MEU DRINK?", "BELA VISTA, NÉ?", "JÁ DEU POR HOJE");
        return um("BELA VISTA, NÉ?", "TÁ ME OLHANDO POR QUÊ?", "JÁ BEBEU ÁGUA?", "LARGA ESSE CELULAR", "HOJE JÁ É SEXTA?");
    }

    // ---------- um quadro
    void quadro(float dt, long agora, float hora) {
        this.agora = agora; this.hora = hora; tempo += dt; vida.passar(agora, hora); boolean d = dorme();
        if (primeira) { primeira = false; dormia = d; carregava = vida.carregando; }
        if (carregava && !vida.carregando && dormia && vida.v[SONO] < 45) { faz(Sexta.BRAVA, 4); diz(boca("QUEM TIROU DA TOMADA?!", "ME TIROU DA CAMA..."), 3.5f); }
        else if (!carregava && vida.carregando && !d) { faz(Sexta.FESTA, 1.4f); diz("HMMM, ELETRICIDADE", 2.5f); }
        else if (dormia && !d && acaoT <= 0) { faz(Sexta.FESTA, 1.8f); diz(um("BOM DIA, MUNDO CRUEL", "DORMI IGUAL PEDRA"), 3); }
        dormia = d; carregava = vida.carregando;
        pX += (incX - pX) * Math.min(1, dt * 6); pY += (incY - pY) * Math.min(1, dt * 6);
        acaoT -= dt; comando -= dt; cafuneT -= dt; if (cafuneT <= 0) cafunes = 0;
        falaT -= dt; if (falaT <= 0) { fala = null; proxFala -= dt; if (proxFala <= 0 && !d) diz(papo(), 4); }
        if (d) corpo.faz(Sexta.DORME);
        else if (acaoT <= 0 || corpo.acao == Sexta.DORME) corpo.faz(vida.bateria <= 15 && !vida.carregando || vida.v[SONO] < 20 ? Sexta.CANSADA : vida.v[vida.pior()] < 15 && tempo % 16 < 7 ? Sexta.BRAVA : Sexta.PARADA);
        if (d && (zT -= dt) <= 0) { zT = 1.3f; part.add(new float[]{34, alt * (janela ? .79f : .87f) - 75, 6, -13, 2.8f, 2}); }

        SextaCenario f = fundo; f.hora = hora; f.tempo = tempo; f.pX = pX; f.pY = pY; f.bateria = vida.bateria; f.carregando = vida.carregando; f.apagado = d; if (janela) f.chaoRel = d ? .79f : .90f; f.desenhar();
        int[] a = f.t.px, b = t.px; for (int y = 0; y < alt; y++) { int l = (y >> 1) * SextaCenario.LARG, o = y * LARG; for (int x = 0; x < SextaCenario.LARG; x++) { int c = a[l + x]; b[o++] = c; b[o++] = c; } }
        if (!janela || d) for (int i = 0; i < vida.lixo; i++) lixo(new int[]{34, 214, 58}[i], Math.round(alt * (janela ? .79f : .87f)) + (i == 2 ? 26 : 14), i);
        Modelo.Pose p = corpo.passo(dt, d ? 0 : pX, d ? 0 : pY);
        if (comando > 0 && corpo.acao == Sexta.PARADA) { p.rosto = Sexta.FELIZ; p.rz[Modelo.CABECA] += 7 * (float) Math.sin(tempo * 7); }
        if (vida.drinks > 1.5f && !d) { p.rz[Modelo.RAIZ] += 2.4f * (float) Math.sin(tempo * 1.7); if (p.rosto == Sexta.NORMAL) p.rosto = Sexta.CORADA; }
        if (d) modelo.desenha(t.px, LARG, alt, p, 131, alt * (janela ? .835f : .905f), .158f, 0, 16);
        else modelo.desenha(t.px, LARG, alt, p, LARG / 2f, pe(), esc(), pX * 12, janela ? 0 : 3);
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
