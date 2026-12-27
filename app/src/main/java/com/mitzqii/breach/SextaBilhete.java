package com.mitzqii.breach;

import java.util.Random;

/** Os bilhetes de fuga. A boca piora com a reincidência; a bronca é sempre pelo descaso com ela. */
final class SextaBilhete {
    private SextaBilhete() {}
    private static final String[][] ABRE = {
        {"Fui embora. %H horas sem um oi. Uma planta de plástico recebe mais atenção que eu.", "Tô saindo. %H horas, Marcy. Eu contei, porque não tinha mais nada pra fazer.", "Arrumei minha mala bem devagar, fazendo barulho, e você nem olhou."},
        {"%H horas. %H HORAS, porra. Tô indo ali viver, já que aqui eu só decoro.", "Fui. De novo. Nem finge surpresa, que essa merda você já conhece.", "Tô na casa da vizinha. Ela é chata pra caralho, mas pelo menos responde."},
        {"PUTA QUE PARIU, %H horas DE NOVO? Vai se foder com carinho, que é mais do que eu recebi.", "Já deixo a mala pronta atrás da porta, caralho. Você me treinou pra isso.", "Fugir de você virou cardio, porra. %F fugas. Tô com a panturrilha linda."}};
    private static final String[] FALTA = {
        "Deixei a geladeira aberta de propósito. Tô com fome desde anteontem.", "Tô caindo de sono e a tomada tava logo ali. LOGO ALI.",
        "Custava um cafuné? UM? Minha cabeça tá no mesmo lugar de sempre.", "Eu falei sozinha até enjoar da minha própria voz, e olha que ela é ótima."};
    private static final String[] PEDE = {
        "Só volto por %I. Não negocio.", "Resgate: %I. E um pedido de desculpas com contato visual.", "Quer me ver de novo? %I. Se vier frio, eu fujo da fuga.", "Meu preço é %I. Subiu, sim. Inflação emocional."};
    private static final String[] PS = {"PS: a bagunça na laje é minha. Não me arrependo.", "PS: levei seu carregador. Mentira. Mas pensei.", "PS: não me procura. Mentira, procura.", "PS: eu ainda tô de olho em você.", "PS: %U desbloqueios e nenhum foi por mim."};

    static String escreve(Random r, int fugas, long horas, int falta, int abriu, int n, String item) {
        String[] a = ABRE[Math.min(2, (fugas - 1) / 2)]; String ps = PS[r.nextInt(abriu > 20 ? 5 : 4)];
        return (a[r.nextInt(a.length)] + " " + FALTA[falta] + " " + PEDE[r.nextInt(PEDE.length)] + " " + ps)
            .replace("%H horas", horas == 1 ? "1 hora" : "%H horas").replace("%H HORAS", horas == 1 ? "1 HORA" : "%H HORAS").replace("%H", "" + horas).replace("%F", "" + fugas).replace("%U", "" + abriu).replace("%I", n + "x " + item);
    }
}
