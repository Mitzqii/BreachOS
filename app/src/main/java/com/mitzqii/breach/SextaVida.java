package com.mitzqii.breach;

import java.util.ArrayList;
import java.util.Random;

/** O que a Sexta sente, o que tem na geladeira e o drama da fuga. Conta o tempo mesmo com tudo fechado. Sem Android. */
final class SextaVida {
    static final long MIN = 60_000L;
    static final int RANGO = 0, SONO = 1, CARINHO = 2, ATENCAO = 3;
    static final String[] NOMES = {"RANGO", "SONO", "CARINHO", "ATENÇÃO"};

    static final int COXINHA = 0, PASTEL = 1, PIZZA = 2, RAMEN = 3, PUDIM = 4, CAFE = 5, DRINK = 6, AGUA = 7, NI = 8;
    static final String[] ITEM = {"Coxinha", "Pastel", "Pizza", "Ramen", "Pudim", "Café", "Drink", "Água"};
    static final String[] EMOJI = {"🍗", "🥟", "🍕", "🍜", "🍮", "☕", "🍹", "💧"};
    /** rango, sono, carinho de cada item. */
    static final int[][] EFEITO = {{30, 0, 3}, {25, 0, 3}, {40, -2, 5}, {35, 4, 4}, {12, 0, 12}, {3, 14, 3}, {2, -3, 14}, {0, 3, 1}};

    /** Minutos acordados (8h à meia-noite) sem ninguém mexer com ela: 32 h dá uns 2 dias. */
    static final int T_MALA = 24 * 60, T_FUGA = 32 * 60;

    final float[] v = {75, 80, 70, 80};
    final int[] tem = {3, 2, 1, 1, 1, 2, 2, 0};
    long desde, visto, interagiu, acordadaAte, fugiu; float digestao, drinks; int lixo, abriu, abandono, fugas, pedido, pedidoN, roupa = -1, nivDia, nivMes, diaPresente, recPega, recLaje;
    String drink = "Caipirinha"; final ArrayList<String> album = new ArrayList<>(); // "millis bilhete"
    int bateria = 80; boolean carregando; // vem do celular
    private final Random r = new Random();

    SextaVida(long agora) { desde = visto = interagiu = agora; }

    boolean fora() { return fugiu != 0; }
    /** O carregador é a cama dela. Cutucar acorda por 2 minutos. */
    boolean dormindo(long agora, float hora) {
        if (fora() || agora < acordadaAte) return false;
        return carregando && (v[SONO] < 99 || hora < 8 || hora >= 23) || v[SONO] <= 2;
    }

    void passar(long agora, float horaAgora) {
        if (agora < visto) { visto = agora; if (interagiu > agora) interagiu = agora; return; }
        if (agora - visto > 7L * 1440 * MIN) visto = agora - 7L * 1440 * MIN;
        while (agora - visto >= MIN) {
            visto += MIN; if (fora()) continue;
            float h = horaAgora - (agora - visto) / 3_600_000f; h = ((h % 24) + 24) % 24;
            boolean d = dormindo(visto, h);
            soma(RANGO, d ? -.04f : -.10f); soma(SONO, carregando ? .55f : d ? .25f : -.085f);
            soma(CARINHO, d ? -.02f : -.07f - lixo * .02f); soma(ATENCAO, d ? 0 : -.09f);
            drinks = Math.max(0, drinks - 1 / 60f);
            if (digestao > 0 && --digestao <= 0) { digestao = 0; lixo = Math.min(3, lixo + 1); }
            if (!d && h >= 8 && ++abandono >= T_FUGA) fugir(visto);
        }
    }
    void soma(int k, float d) { v[k] = Math.max(0, Math.min(100, v[k] + d)); }
    void interage(long agora) { mexeu(agora); soma(ATENCAO, 9); acordadaAte = Math.max(acordadaAte, agora + 2 * MIN); }
    void mexeu(long agora) { interagiu = agora; abandono = 0; }
    boolean fazendoMala() { return !fora() && abandono >= T_MALA; }
    int pior() { int k = 0; for (int i = 1; i < 4; i++) if (v[i] < v[k]) k = i; return k; }
    int dias(long agora) { return (int) ((agora - desde) / (1440 * MIN)) + 1; }
    String nome(int i) { return i == DRINK ? drink : ITEM[i]; }

    // ---------- geladeira
    void ganha(int i, int n) { if (i != AGUA) tem[i] = Math.min(99, tem[i] + n); }
    /** Sorteia prêmios. Com ela foragida, metade vem do que o bilhete pede. */
    int[] premio(int n) {
        int[] g = new int[NI]; int[] peso = {5, 5, 3, 3, 3, 3, 2}; int tot = 24;
        for (int k = 0; k < n; k++) {
            int i = 0; if (fora() && k % 2 == 0) i = pedido; else { int s = r.nextInt(tot); while (s >= peso[i]) s -= peso[i++]; }
            g[i]++; ganha(i, 1);
        }
        return g;
    }

    // ---------- fuga
    void fugir(long quando) {
        if (fora()) return;
        fugas++; fugiu = quando; pedido = r.nextInt(AGUA); pedidoN = Math.min(5, fugas); lixo = Math.max(lixo, 2); drinks = 0; digestao = 0;
        long horas = Math.max(1, (quando - interagiu) / (60 * MIN)); album.add(quando + " " + SextaBilhete.escreve(r, fugas, horas, pior(), abriu, pedidoN, nome(pedido).toLowerCase(new java.util.Locale("pt", "BR"))));
        while (album.size() > 40) album.remove(0);
    }
    String bilhete() { if (album.isEmpty()) return "Fui."; String s = album.get(album.size() - 1); return s.substring(s.indexOf(' ') + 1); }
    boolean pagar(long agora) {
        if (!fora() || tem[pedido] < pedidoN) return false;
        tem[pedido] -= pedidoN; fugiu = 0; mexeu(agora); acordadaAte = agora + 5 * MIN; for (int i = 0; i < 4; i++) v[i] = Math.max(v[i], 50); return true;
    }

    // ---------- save (a versão 1, da v1.5, continua abrindo)
    private static String limpo(String s) { return s.replace("|", "/").replace("\u0001", " ").replace("\n", " "); }
    String salvar() {
        StringBuilder b = new StringBuilder("2|" + v[0] + "|" + v[1] + "|" + v[2] + "|" + v[3] + "|" + desde + "|" + visto + "|" + interagiu + "|" + digestao + "|" + drinks + "|" + lixo + "|" + abriu);
        for (int i = 0; i < NI; i++) b.append(i == 0 ? "|" : ",").append(tem[i]);
        b.append("|").append(fugiu).append("|").append(abandono).append("|").append(fugas).append("|").append(pedido).append("|").append(pedidoN).append("|").append(roupa).append("|").append(nivDia).append("|").append(nivMes).append("|").append(diaPresente).append("|").append(recPega).append("|").append(recLaje).append("|").append(limpo(drink)).append("|");
        for (int i = 0; i < album.size(); i++) b.append(i == 0 ? "" : "\u0001").append(limpo(album.get(i)));
        return b.toString();
    }
    private static int lim(String s, int a, int b) { return Math.max(a, Math.min(b, Integer.parseInt(s))); }
    static SextaVida carregar(String s, long agora) {
        SextaVida a = new SextaVida(agora); if (s == null) return a;
        try {
            String[] p = s.split("\\|", -1); for (int i = 0; i < 4; i++) { float x = Float.parseFloat(p[i + 1]); if (Float.isNaN(x)) return new SextaVida(agora); a.v[i] = Math.max(0, Math.min(100, x)); }
            a.desde = Long.parseLong(p[5]); a.visto = Long.parseLong(p[6]); a.interagiu = Long.parseLong(p[7]); a.digestao = Float.parseFloat(p[8]); a.drinks = Float.parseFloat(p[9]); a.lixo = lim(p[10], 0, 3); a.abriu = Integer.parseInt(p[11]);
            if (!p[0].equals("2")) return a;
            String[] q = p[12].split(","); for (int i = 0; i < NI; i++) a.tem[i] = lim(q[i], 0, 99);
            a.fugiu = Long.parseLong(p[13]); a.abandono = lim(p[14], 0, T_FUGA); a.fugas = Integer.parseInt(p[15]); a.pedido = lim(p[16], 0, DRINK); a.pedidoN = lim(p[17], 0, 5); a.roupa = lim(p[18], -1, 3); a.nivDia = lim(p[19], 0, 31); a.nivMes = lim(p[20], 0, 12); a.diaPresente = Integer.parseInt(p[21]); a.recPega = Integer.parseInt(p[22]); a.recLaje = Integer.parseInt(p[23]); if (!p[24].isEmpty()) a.drink = p[24];
            if (!p[25].isEmpty()) for (String x : p[25].split("\u0001")) if (x.indexOf(' ') > 0) a.album.add(x);
            return a;
        } catch (RuntimeException e) { return new SextaVida(agora); }
    }
}
