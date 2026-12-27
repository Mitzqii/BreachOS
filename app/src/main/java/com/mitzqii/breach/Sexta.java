package com.mitzqii.breach;

import static com.mitzqii.breach.Modelo.*;

/** O jeito da Sexta: poses e caras em função do tempo, com transição suave entre ações. */
final class Sexta {
    static final int PARADA = 0, TCHAU = 1, BRAVA = 2, FESTA = 3, BEBE = 4, DORME = 5, SUSTO = 6, COME = 7, CANSADA = 8, TOCA = 9, DANCA = 10, CORRE = 11, PULA = 12, PEGA = 13;
    static final int NORMAL = 0, FECHADO = 1, FELIZ = 2, PUTA = 3, ASSUSTADA = 4, FALA = 5, SONO = 6, CORADA = 7;
    private final Pose de = new Pose(), alvo = new Pose(); final Pose pose = new Pose();
    int acao = PARADA; private float t, mix = 1;

    void faz(int a) { if (a == acao) return; de.mistura(pose, pose, 0); de.copo = pose.copo; de.lanche = pose.lanche; de.cama = pose.cama; acao = a; t = 0; mix = a == DORME || de.cama ? 1 : 0; }
    static float sen(float t, float periodo) { return (float) Math.sin(t * 2 * Math.PI / periodo); }
    static float suave(float x) { x = x < 0 ? 0 : x > 1 ? 1 : x; return x * x * (3 - 2 * x); }

    /** olhaX/olhaY de -1 a 1: para onde ela vira a cabeça (inclinação do celular). */
    Pose passo(float dt, float olhaX, float olhaY) {
        t += dt; mix = Math.min(1, mix + dt * 4); Pose p = alvo; p.zera();
        float resp = sen(t, 3.6f), bal = sen(t, 5.2f);
        p.r(TRONCO, 1.2f * resp, 0, 1.4f * bal); p.r(CABECA, -1.2f * resp + olhaY * 10, olhaX * 24, -9 - 2 * bal);
        p.r(BE, 3 + 2 * resp, 0, -4 - resp); p.r(AE, 12 + 2 * resp, 0, 4); p.r(BD, 3 + 2 * resp, 0, 4 + resp); p.r(AD, 12 + 2 * resp, 0, -4);
        p.r(CE, 0, 0, -2 - bal * .7f); p.r(CD, 0, 0, 3 - bal * .7f); p.r(RAIZ, 0, 0, bal * .7f); p.r(PANO, 2 * sen(t - .4f, 3.6f), 0, 2 * sen(t - .5f, 5.2f)); p.r(RABO, 3 * sen(t - .5f, 3.6f), 0, 6 * sen(t - .6f, 5.2f));
        p.rosto = t % 3.7f > 3.55f ? FECHADO : NORMAL;
        switch (acao) {
            case TCHAU: p.r(BD, 16, 0, 38); p.r(AD, 10, 0, 122 + 17 * sen(t, .62f)); p.rz[CABECA] = -13; p.rosto = t % 2.4f < 1.5f ? FELIZ : FALA; break;
            case BRAVA: {
                float bate = Math.max(0, sen(t, .5f));
                p.r(BD, -16, 0, 44); p.r(AD, 30, 0, -96); p.r(BE, -16, 0, -44); p.r(AE, 30, 0, 96);
                p.r(CABECA, 4 + olhaY * 10, olhaX * 24 + 5 * sen(t, 1.1f), 5); p.r(TRONCO, 4, 0, 0); p.r(CD, -7 * bate, 0, 7); p.r(PD, 9 * bate, 0, 0); p.rosto = PUTA; break; }
            case FESTA: {
                float pulo = Math.abs(sen(t, .9f)); p.dy = -70 * pulo; float br = 14 * sen(t, .45f);
                p.r(BD, 12, 0, 150 + br); p.r(AD, 14, 0, 14 + br); p.r(BE, 12, 0, -150 - br); p.r(AE, 14, 0, -14 - br);
                float ag = (1 - suave(pulo * 2.2f)); p.r(CE, 0, 0, -4); p.r(CD, 0, 0, 4); p.r(TRONCO, 5 * ag, 0, 0); p.r(RABO, 0, 0, -34 * pulo + 10); p.r(PANO, 14 * pulo, 0, 0); p.r(CABECA, -6, 0, 9 * sen(t, 1.8f)); p.rosto = FELIZ; break; }
            case BEBE: {
                float c = t % 5f, k = suave(c * 1.6f - .5f) * suave((3.4f - c) * 1.6f);
                p.copo = true; p.r(BD, 10 - 8 * k, 0, 6 - 2 * k); p.r(AD, 72 + 70 * k, 0, -6 + 36 * k);
                p.r(CABECA, 9 * k + olhaY * 6, olhaX * 14 * (1 - k), -9 + 9 * k); p.r(TRONCO, -3 * k, 0, bal); p.rosto = k > .6f ? SONO : c > 3.2f ? CORADA : NORMAL; if (c > 3.4f && c < 4.4f) p.rosto = FELIZ; break; }
            case COME: {
                float c = t % 2.4f, k = suave(c * 2.2f - .3f) * suave((1.9f - c) * 2.2f);
                p.lanche = true; p.r(BD, 10 - 8 * k, 0, 6 - 2 * k); p.r(AD, 72 + 70 * k, 0, -6 + 36 * k);
                p.r(CABECA, -5 * k, 0, -9 + 9 * k); p.rosto = k > .5f ? SONO : (t * 5) % 2 < 1 ? FALA : FELIZ; break; }
            case CANSADA: p.r(TRONCO, -7, 0, 2 * bal); p.r(CABECA, -13 + 3 * resp, olhaX * 14, -7); p.r(BE, 9, 0, -2); p.r(BD, 9, 0, 2); p.r(AE, 6, 0, 0); p.r(AD, 6, 0, 0); p.rosto = t % 5f > 3.6f ? FECHADO : NORMAL; break;
            case TOCA: { float k = suave(t * 5) * suave((1.5f - t) * 4); p.r(BD, 10, 0, 6 + 110 * k); p.r(AD, 12, 0, -4 + 50 * k); p.dy = -26 * k * Math.abs(sen(t, 1.2f)); p.rosto = FELIZ; break; }
            case DANCA: {
                float s = sen(t, .98f), q = sen(t, .49f); boolean alto = t % 7.8f > 3.9f;
                p.r(RAIZ, 0, 6 * s, 3.5f * s); p.r(TRONCO, 0, -9 * s, -8 * s); p.r(CABECA, 5 * q, -6 * s, 10 * s - 4); p.dy = 10 * Math.abs(s);
                p.r(BD, 12, 0, alto ? 128 + 16 * s : 26 + 12 * s); p.r(AD, alto ? 12 : 96 + 16 * q, 0, alto ? 34 - 20 * s : -22); p.r(BE, 12, 0, alto ? -128 + 16 * s : -26 + 12 * s); p.r(AE, alto ? 12 : 96 - 16 * q, 0, alto ? -34 - 20 * s : 22);
                p.r(CE, 0, 0, -5 - 3.5f * s); p.r(CD, 0, 0, 5 - 3.5f * s); p.r(RABO, 0, 0, -20 * s); p.r(PANO, 5 * q, 0, -7 * s); p.rosto = t % 3.9f < 2.6f ? FELIZ : FECHADO; break; }
            case CORRE: case PULA: {
                float s = acao == PULA ? .9f : sen(t, .52f); p.dy = acao == PULA ? 0 : -16 * Math.abs(sen(t, .52f));
                p.r(TRONCO, -9, -8 * s, 0); p.r(CABECA, 6, 6 * s, -2); p.r(CE, 34 * s, 0, 0); p.r(CD, -34 * s, 0, 0); p.r(PE, -16 - 34 * Math.max(0, -s), 0, 0); p.r(PD, -16 - 34 * Math.max(0, s), 0, 0);
                p.r(BE, -40 * s, 0, -8); p.r(AE, 80, 0, 6); p.r(BD, 40 * s, 0, 8); p.r(AD, 80, 0, -6); p.r(RABO, 0, 0, 14 * sen(t, .26f)); p.r(PANO, -10 - 6 * Math.abs(s), 0, 0); p.rosto = acao == PULA ? FALA : NORMAL; break; }
            case PEGA: p.r(BD, 30, 0, 142 + 5 * sen(t, .4f)); p.r(AD, 20, 0, 16); p.r(BE, 30, 0, -142 + 5 * sen(t, .4f)); p.r(AE, 20, 0, -16); p.r(CABECA, 14, 0, 0); p.rosto = FALA; break;
            case DORME: {
                p.cama = true; p.r(RAIZ, 0, 0, -90); p.dx = -10; p.dy = 470 + 5 * sen(t, 4.2f); p.dz = 0; p.r(TRONCO, 0, 0, 0); p.r(CABECA, 4, 0, 7 + 1.2f * sen(t, 4.2f));
                p.r(BE, 8, 0, 6); p.r(AE, 0, 0, 0); p.r(BD, 8, 0, -6); p.r(AD, 0, 0, 0); p.r(CE, 0, 0, 5); p.r(CD, 0, 0, -5); p.r(PANO, 0, 0, 0); p.r(RABO, 0, 0, 50); p.rosto = SONO; break; }
            case SUSTO: { float k = (float) Math.exp(-t * 2.2f); p.dy = -90 * (float) Math.max(0, Math.sin(Math.min(1, t * 3) * Math.PI)); p.r(BD, 20, 0, 40); p.r(AD, 70, 0, 20); p.r(BE, 20, 0, -40); p.r(AE, 70, 0, -20); p.r(CABECA, -4, olhaX * 20, 3 * sen(t, .12f) * k); p.r(RABO, 0, 0, -20 * k); p.rosto = ASSUSTADA; if (t > 1.6f) faz(BRAVA); break; }
            default:
        }
        pose.mistura(de, p, suave(mix)); return pose;
    }
}
