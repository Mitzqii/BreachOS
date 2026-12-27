package com.mitzqii.breach;

/** O que a Sexta sente: rango, sono, carinho e atenção. Conta o tempo mesmo com tudo fechado. Sem Android. */
final class SextaVida {
    static final long MIN = 60_000L;
    static final int RANGO = 0, SONO = 1, CARINHO = 2, ATENCAO = 3;
    static final String[] NOMES = {"RANGO", "SONO", "CARINHO", "ATENÇÃO"};
    final float[] v = {75, 80, 70, 80};
    long desde, visto, interagiu, acordadaAte; float digestao, drinks; int lixo, abriu;
    // vem do celular
    int bateria = 80; boolean carregando;

    SextaVida(long agora) { desde = visto = interagiu = agora; }

    /** O carregador é a cama dela. Cutucar acorda por 2 minutos. */
    boolean dormindo(long agora, float hora) {
        if (agora < acordadaAte) return false;
        return carregando && (v[SONO] < 99 || hora < 8 || hora >= 23) || v[SONO] <= 2;
    }

    void passar(long agora, float horaAgora) {
        if (agora < visto) { visto = agora; if (interagiu > agora) interagiu = agora; return; }
        if (agora - visto > 7L * 1440 * MIN) visto = agora - 7L * 1440 * MIN;
        while (agora - visto >= MIN) {
            visto += MIN; float h = horaAgora - (agora - visto) / 3_600_000f; h = ((h % 24) + 24) % 24;
            boolean d = dormindo(visto, h);
            soma(RANGO, d ? -.04f : -.10f); soma(SONO, carregando ? .55f : d ? .25f : -.085f);
            soma(CARINHO, d ? -.02f : -.07f - lixo * .02f); soma(ATENCAO, d ? 0 : -.09f);
            drinks = Math.max(0, drinks - 1 / 60f);
            if (digestao > 0 && --digestao <= 0) { digestao = 0; lixo = Math.min(3, lixo + 1); }
        }
    }
    void soma(int k, float d) { v[k] = Math.max(0, Math.min(100, v[k] + d)); }
    void interage(long agora) { interagiu = agora; soma(ATENCAO, 9); if (dormiaAte(agora)) return; }
    private boolean dormiaAte(long agora) { acordadaAte = Math.max(acordadaAte, agora + 2 * MIN); return true; }
    int pior() { int k = 0; for (int i = 1; i < 4; i++) if (v[i] < v[k]) k = i; return k; }
    int dias(long agora) { return (int) ((agora - desde) / (1440 * MIN)) + 1; }

    String salvar() { return "1|" + v[0] + "|" + v[1] + "|" + v[2] + "|" + v[3] + "|" + desde + "|" + visto + "|" + interagiu + "|" + digestao + "|" + drinks + "|" + lixo + "|" + abriu; }
    static SextaVida carregar(String s, long agora) {
        SextaVida a = new SextaVida(agora); if (s == null) return a;
        try {
            String[] p = s.split("\\|"); for (int i = 0; i < 4; i++) { float x = Float.parseFloat(p[i + 1]); if (Float.isNaN(x)) return a; a.v[i] = Math.max(0, Math.min(100, x)); }
            a.desde = Long.parseLong(p[5]); a.visto = Long.parseLong(p[6]); a.interagiu = Long.parseLong(p[7]); a.digestao = Float.parseFloat(p[8]); a.drinks = Float.parseFloat(p[9]); a.lixo = Math.max(0, Math.min(3, Integer.parseInt(p[10]))); a.abriu = Integer.parseInt(p[11]); return a;
        } catch (RuntimeException e) { return new SextaVida(agora); }
    }
}
