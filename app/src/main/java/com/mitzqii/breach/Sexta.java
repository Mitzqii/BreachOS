package com.mitzqii.breach;

import static com.mitzqii.breach.Modelo.*;

import java.util.Random;

/** O jeito da Sexta: poses e caras em função do tempo, variações sorteadas, manias quando está à toa e mola no cabelo. */
final class Sexta {
    static final int PARADA = 0, TCHAU = 1, BRAVA = 2, FESTA = 3, BEBE = 4, DORME = 5, SUSTO = 6, COME = 7, CANSADA = 8, TOCA = 9, DANCA = 10, CORRE = 11, PULA = 12, PEGA = 13, CAFUNE = 14;
    static final int NORMAL = 0, FECHADO = 1, FELIZ = 2, PUTA = 3, ASSUSTADA = 4, FALA = 5, SONO = 6, CORADA = 7, SEMI = 8, BOCEJO = 9, PISCA = 10, SORRI = 11, PUTA_FALA = 12, OLHA_E = 13, OLHA_D = 14, CARAS = 15;
    /** Quantas variações cada ação tem. */
    static final int[] VARIA = {1, 3, 4, 3, 1, 1, 1, 1, 2, 1, 5, 1, 1, 1, 1};
    // manias
    static final int M_NADA = 0, M_OLHA = 1, M_CABELO = 2, M_ESPREGUICA = 3, M_CINTURA = 4, M_CELULAR = 5, M_BOCEJA = 6, M_BALANCA = 7, M_PESCOCO = 8, M_CHUTA = 9, M_CRUZA = 10, M_PISCA = 11, M_ANDA = 12, M_CANTA = 13, MANIAS = 14;
    private static final float[] DURA = {0, 4.6f, 3.6f, 4.2f, 6.5f, 9, 3.4f, 5.6f, 4.4f, 2.6f, 7, 2.4f, 7, 5.2f};

    private final Pose de = new Pose(), alvo = new Pose(); final Pose pose = new Pose();
    private final Random r;
    int acao = PARADA, var, mania; private float t, mix = 1, tm, proxMania = 5, lado = 1, vidaT;
    /** Humor pra escolher manias: 0 normal, 1 com sono, 2 carente ou entediada, 3 contente. */
    int humor; boolean falando;
    /** O que está na mão ao comer ou beber, a cor do drink, e o embalo da corrida. */
    boolean caindo; int item = 0, liquido = 0x9BE07A; float ritmo = 1, vy; int pulos; private float fase, giroT = 9, pouso;
    // mola do rabo de cavalo e do casaco
    private float hz, hx, vhz, vhx, pz, px_, vpz, vpx, antZ, antX, antDx, antDy, vdy; private boolean solto = true;
    private float pisca = 2, abre; private final float[] ax_ = new float[OSSOS], az_ = new float[OSSOS];

    Sexta() { this(new Random()); }
    Sexta(Random r) { this.r = r; }

    void faz(int a) { if (a != acao) faz(a, r.nextInt(VARIA[a])); }
    void faz(int a, int v) {
        guarda(); acao = a; var = v; t = 0; mania = M_NADA; proxMania = 3 + r.nextFloat() * 4; lado = r.nextBoolean() ? 1 : -1; if (a == DORME || de.cama) { mix = 1; solto = true; }
    }
    void faze(int m) { guarda(); mania = m; tm = 0; lado = r.nextBoolean() ? 1 : -1; }
    private void guarda() { de.mistura(pose, pose, 0); de.item = pose.item; de.tam = pose.tam; de.cesta = pose.cesta; de.celular = pose.celular; de.cama = pose.cama; mix = 0; de.ry[RAIZ] = ((de.ry[RAIZ] + 180) % 360 + 360) % 360 - 180; }

    static float sen(float t, float periodo) { return (float) Math.sin(t * 2 * Math.PI / periodo); }
    static float suave(float x) { x = x < 0 ? 0 : x > 1 ? 1 : x; return x * x * (3 - 2 * x); }
    /** Entra passando um pouquinho do ponto e assenta. */
    static float mola(float x) { if (x <= 0) return 0; if (x >= 1) return 1; float y = x - 1, c = 1.4f; return 1 + (c + 1) * y * y * y + c * y * y; }
    /** Envelope: sobe em a segundos, desce nos últimos b de d. */
    static float env(float t, float d, float a, float b) { return mola(t / a) * suave((d - t) / b); }
    private static void soma(Pose p, int o, float x, float y, float z) { p.rx[o] += x; p.ry[o] += y; p.rz[o] += z; }
    /** Leva o osso até o ângulo dado, na proporção k. */
    private static void vai(Pose p, int o, float x, float y, float z, float k) { p.rx[o] += (x - p.rx[o]) * k; p.ry[o] += (y - p.ry[o]) * k; p.rz[o] += (z - p.rz[o]) * k; }

    /** olhaX/olhaY de -1 a 1: para onde ela vira a cabeça (inclinação do celular). */
    Pose passo(float dt, float olhaX, float olhaY) {
        t += dt; tm += dt; vidaT += dt; mix = Math.min(1, mix + dt * 3.2f); Pose p = alvo; p.zera();
        float resp = sen(vidaT, 3.6f), bal = sen(vidaT, 6.4f), mic = sen(vidaT, 2.3f) * .5f + sen(vidaT, 1.37f) * .3f;
        p.r(TRONCO, 1.3f * resp, 1.2f * bal, 1.5f * bal); p.r(CABECA, -1.2f * resp + olhaY * 10 + mic * .7f, olhaX * 24 + 1.5f * sen(vidaT, 4.7f), -9 - 2 * bal + mic);
        p.r(BE, 3 + 2 * resp, 0, -4 - 1.4f * resp); p.r(AE, 12 + 3 * sen(vidaT - .3f, 3.6f), 0, 4); p.r(BD, 3 + 2 * resp, 0, 4 + 1.4f * resp); p.r(AD, 12 + 3 * sen(vidaT - .45f, 3.6f), 0, -4);
        p.r(CE, 0, 0, -2 - bal * .9f); p.r(CD, 0, 0, 3 - bal * .9f); p.r(RAIZ, 0, 0, bal * .9f); p.dx = bal * 5;
        p.rosto = NORMAL;
        switch (acao) {
            case PARADA: manias(p, dt, olhaX); break;
            case CAFUNE: { float s = sen(t, .86f); soma(p, CABECA, 7, 0, 8 * s - 2); soma(p, TRONCO, 0, 0, 3 * s); vai(p, BE, 14, 0, -10, 1); vai(p, AE, 70, 0, 38, 1); vai(p, BD, 14, 0, 10, 1); vai(p, AD, 70, 0, -38, 1); p.rosto = t % 2.6f < 1.9f ? SORRI : FELIZ; break; }
            case TCHAU: tchau(p); break;
            case BRAVA: brava(p, olhaX, olhaY); break;
            case FESTA: festa(p); break;
            case BEBE: {
                float c = t % 5f, k = suave(c * 1.3f - .4f) * suave((3.5f - c) * 1.3f), g = k > .9f ? .5f + .5f * sen(t, .5f) : 0;
                p.item = item; pose.liquido = liquido; p.r(BD, 10 - 8 * k, 0, 6 - 2 * k); p.r(AD, 72 + 70 * k + 3 * g, 0, -6 + 36 * k);
                p.r(CABECA, 9 * k + 2 * g + olhaY * 6, olhaX * 14 * (1 - k), -9 + 9 * k); p.r(TRONCO, 3 * k, 0, 1.4f * bal); vai(p, BE, -8, 0, -30, .8f); vai(p, AE, 20, 0, 88, .8f);
                p.rosto = k > .6f ? SONO : c > 4.3f ? CORADA : c > 3.4f ? SORRI : NORMAL; break; }
            case COME: {
                float c = t % 1.6f, k = suave(c * 2.6f - .15f) * suave((1.25f - c) * 2.6f), m = sen(t, .3f); int mordida = (int) ((t + .85f) / 1.6f);
                p.item = item; p.tam = item <= 2 ? Math.max(.3f, 1 - mordida * .27f) : 1; boolean duas = item == 3 || item == 4;
                p.r(BD, 10 - 8 * k, 0, 6 - 2 * k); p.r(AD, 72 + (item <= 2 ? 66 : 70) * k, 0, -6 + 36 * k); if (duas) { vai(p, BE, 16 + 4 * k, 0, 7, 1); vai(p, AE, 72 + 6 * k, 0, 9, 1); }
                p.r(CABECA, -6 * k + (k < .4f ? 1.8f * m : 0), 0, -9 + 9 * k); soma(p, TRONCO, -2 * k, 0, 1.5f * sen(t, 1.2f)); p.rosto = k > .8f ? FALA : k > .3f ? SONO : m > 0 ? FALA : SORRI; break; }
            case CANSADA:
                p.r(TRONCO, -7, 0, 2 * bal); p.r(BE, 9, 0, -2); p.r(BD, 9, 0, 2); p.r(AE, 6, 0, 0); p.r(AD, 6, 0, 0);
                if (var == 0) { p.r(CABECA, -13 + 3 * resp, olhaX * 14, -7 + 3 * bal); p.rosto = t % 5f > 3.6f ? FECHADO : t % 5f > 2.9f ? SEMI : NORMAL; if (t % 11f > 8.2f) boceja(p, t % 11f - 8.2f, 2.8f); }
                else { float c = t % 6f, q = c < 4.4f ? (float) Math.pow(c / 4.4f, 2) : 1 - mola((c - 4.4f) / .35f); p.r(CABECA, -9 - 25 * q, olhaX * 10 * (1 - q), -7 - 9 * q); soma(p, TRONCO, -5 * q, 0, -3 * q); p.rosto = c > 4.4f && c < 5.1f ? ASSUSTADA : c > 2 ? FECHADO : c > 1 ? SEMI : NORMAL; }
                break;
            case TOCA: { float k = mola(t * 4.5f) * suave((1.5f - t) * 3.5f), bate = t > .32f && t < .6f ? sen(t - .32f, .56f) : 0; p.r(BD, 10 + 14 * bate, 0, 6 + 110 * k); p.r(AD, 12, 0, -4 + 50 * k); p.dy = -26 * k * Math.abs(sen(t, 1.2f)); soma(p, TRONCO, 0, 10 * k, 4 * k); p.rosto = t < .9f ? FELIZ : SORRI; break; }
            case DANCA: danca(p); break;
            case CORRE: { fase += dt * ritmo * 2 * (float) Math.PI / .56f; pouso = Math.max(0, pouso - dt * 5); p.dx = 0; p.r(RAIZ, 0, 0, 0); passada(p, fase, 1, true); if (pouso > 0) { p.dy += 34 * pouso; soma(p, TRONCO, -9 * pouso, 0, 0); } p.rosto = NORMAL; giroT = 9; break; }
            case PULA: {
                giroT += dt; pouso = 1; float cai = suave((vy + 120) / 420), g = suave(giroT / .42f); p.dx = p.dy = 0; p.r(RAIZ, 0, 0, 0); if (giroT < .42f) p.rx[RAIZ] = -360 * g; float enc = giroT < .42f ? (float) Math.sin(Math.min(1, giroT / .42f) * Math.PI) : 0;
                p.r(CE, 58 - 24 * cai + 24 * enc, 0, 0); p.r(PE, -74 + 56 * cai - 34 * enc, 0, 0); p.r(CD, -30 + 34 * cai + 78 * enc, 0, 0); p.r(PD, -34 + 10 * cai - 62 * enc, 0, 0);
                p.r(TRONCO, -12 + 8 * cai - 14 * enc, 0, 0); p.r(CABECA, 8 - 14 * cai, 0, 0); p.r(BE, 62 - 30 * cai, 0, -14 - 52 * cai); p.r(AE, 62 - 34 * cai, 0, 0); p.r(BD, -38 + 60 * cai, 0, 14 + 52 * cai); p.r(AD, 62 - 34 * cai, 0, 0); p.rosto = enc > .2f ? FELIZ : cai > .8f ? ASSUSTADA : FALA; break; }
            case PEGA: { p.dx = 0; p.cesta = true; float a = Math.min(1, Math.abs(ritmo)); if (a > .05f) { fase += dt * (.5f + a) * 2 * (float) Math.PI / .5f; passada(p, fase, a, true); } else fase = 0; p.r(BD, 28, 0, 9); p.r(AD, 44, 0, -34); p.r(BE, 28, 0, -9); p.r(AE, 44, 0, 34); p.rx[TRONCO] = -4 * a; p.ry[TRONCO] = 0; p.r(CABECA, 13, 0, -3); p.rosto = FALA; break; }
            case DORME: {
                float c = t % 23f, mexe = c > 17 && c < 19.5f ? (float) Math.sin((c - 17) / 2.5f * Math.PI) : 0;
                p.cama = true; p.r(RAIZ, 0, 0, -90); p.dx = -10 + 5 * mexe * sen(t, .8f); p.dy = 470 + 6 * sen(t, 4.2f); p.dz = 0; p.r(TRONCO, 0, 0, 0); p.r(CABECA, 4 - 9 * mexe, 12 * mexe, 7 + 1.6f * sen(t - .4f, 4.2f) + 7 * mexe);
                p.r(BE, 8, 0, 6); p.r(AE, 0, 0, 0); p.r(BD, 8, 0, -6); p.r(AD, 0, 0, 0); p.r(CE, 0, 0, 5); p.r(CD, 0, 0, -5); p.r(RABO, 0, 0, 50); p.rosto = SONO; break; }
            case SUSTO: { float k = (float) Math.exp(-t * 2.2f); p.dy = -90 * (float) Math.max(0, Math.sin(Math.min(1, t * 3) * Math.PI)); float b = mola(t * 6); p.r(BD, 20 * b, 0, 40 * b); p.r(AD, 70 * b, 0, 20); p.r(BE, 20 * b, 0, -40 * b); p.r(AE, 70 * b, 0, -20); p.r(CABECA, 5, olhaX * 20, 3 * sen(t, .12f) * k); p.rosto = ASSUSTADA; if (t > 1.6f && !p.cesta && !caindo) faz(BRAVA); break; }
            default:
        }
        if (!p.cama) { cara(p, dt); }
        for (int i = 0; i < OSSOS; i++) { ax_[i] = pose.rx[i]; az_[i] = pose.rz[i]; }
        pose.mistura(de, p, suave(mix)); if (!pose.cama && !solto) { float m = Math.max(.02f, dt) * (acao == CORRE || acao == PULA ? 1100 : 620); for (int i = BE; i <= AD; i++) { pose.rx[i] = ax_[i] + lim(pose.rx[i] - ax_[i], m); pose.rz[i] = az_[i] + lim(pose.rz[i] - az_[i], m); } }
         if (mix >= .45f || acao == SUSTO) pose.rosto = p.rosto; else pose.rosto = de.rosto;
        molas(dt); return pose;
    }

    /** Piscada em três tempos (meia pálpebra, fechado, meia) e boca mexendo enquanto fala. */
    private void cara(Pose p, float dt) {
        pisca -= dt; if (pisca < -.2f) pisca = r.nextInt(6) == 0 ? .16f : 1.8f + r.nextFloat() * 3.6f;
        boolean aberto = p.rosto == NORMAL || p.rosto == CORADA || p.rosto == OLHA_E || p.rosto == OLHA_D;
        if (falando) { abre += dt; boolean b = Math.sin(abre * 21) + .6 * Math.sin(abre * 13.7) > .1; if (b) { if (aberto) p.rosto = FALA; else if (p.rosto == PUTA) p.rosto = PUTA_FALA; else if (p.rosto == SORRI) p.rosto = FELIZ; } }
        if (pisca < 0 && (aberto || p.rosto == PUTA)) p.rosto = pisca > -.05f || pisca < -.14f ? SEMI : FECHADO;
    }

    /** Cabelo e casaco atrasam, passam do ponto e assentam, conforme o corpo se mexe. */
    private void molas(float dt) {
        float z = pose.rz[CABECA] + pose.rz[TRONCO] + pose.rz[RAIZ], x = pose.rx[CABECA] + pose.rx[TRONCO], bz = pose.rz[RAIZ], az = pose.rz[RABO], ax = pose.rx[RABO];
        if (solto || pose.cama) { hz = az; hx = ax; pz = px_ = vhz = vhx = vpz = vpx = vdy = 0; solto = pose.cama; antZ = z; antX = x; antDx = pose.dx; antDy = pose.dy; return; }
        if (acao == PULA) { x = antX; }
        float dz = lim(z - antZ, 25), dxr = lim(x - antX, 25), mov = lim(pose.dx - antDx, 40), sobe = lim(pose.dy - antDy, 60); antZ = z; antX = x; antDx = pose.dx; antDy = pose.dy;
        float acel = sobe - vdy; vdy = sobe;
        hz -= dz * .85f - mov * .5f; hx -= dxr * .7f; vhz += acel * 5.5f; pz -= dz * .35f - mov * .35f; vpx -= Math.abs(acel) * 3.5f;
        int n = Math.max(1, (int) Math.ceil(dt / .012f)); float h = Math.min(dt, .1f) / n;
        for (int i = 0; i < n; i++) { vhz += (-85 * (hz - az) - 6.5f * vhz) * h; hz += vhz * h; vhx += (-95 * (hx - ax) - 7.5f * vhx) * h; hx += vhx * h; vpz += (-70 * pz - 7 * vpz) * h; pz += vpz * h; vpx += (-90 * px_ - 8 * vpx) * h; px_ += vpx * h; }
        hz = lim(hz, 70); hx = lim(hx, 40); pz = lim(pz, 22); px_ = lim(px_, 20);
        pose.rz[RABO] = hz; pose.rx[RABO] = hx; pose.rz[PANO] += pz; pose.rx[PANO] += px_ - 2 * Math.abs(pose.rx[TRONCO]) * .1f;
    }
    /** Um giro no ar, pro segundo pulo. */
    void cambalhota() { giroT = 0; }
    /** Ciclo de corrida (ou caminhada). A altura do corpo sai do comprimento das pernas, então o pé de apoio fica no chão. */
    private static void passada(Pose p, float f, float a, boolean corre) {
        float s = (float) Math.sin(f), amp = (corre ? 35 : 21) * a, meio = (corre ? 9 : 3) * a, dobra = (corre ? 82 : 38) * a, b = (corre ? 9 : 4) * a; float[] alt = new float[2];
        for (int k = 0; k < 2; k++) { double g = f + k * Math.PI; float cx = meio + amp * (float) Math.sin(g), fl = b + dobra * (float) Math.pow(Math.max(0, Math.cos(g + .45)), 1.4); p.r(k == 0 ? CE : CD, cx, 0, 0); p.r(k == 0 ? PE : PD, -fl, 0, 0); alt[k] = 332 * (float) Math.cos(Math.toRadians(cx)) + 458 * (float) Math.cos(Math.toRadians(cx - fl)); }
        p.dy = 790 - Math.max(alt[0], alt[1]) - (corre ? 30 : 5) * a * s * s;
        p.r(TRONCO, corre ? -13 * a : -2, -11 * a * s, 2 * a * s); p.ry[RAIZ] += 7 * a * s; p.r(CABECA, corre ? 9 * a : 0, 5 * a * s, -3);
        float br = corre ? 46 : 20; p.r(BE, 6 - br * a * s, 0, -9); p.r(BD, 6 + br * a * s, 0, 9); p.r(AE, corre ? 88 - 14 * s : 16, 0, corre ? 14 : 3); p.r(AD, corre ? 88 + 14 * s : 16, 0, corre ? -14 : -3);
    }
    private static float lim(float v, float m) { return v < -m ? -m : v > m ? m : v; }

    // ---------- manias de quem está à toa
    private void manias(Pose p, float dt, float olhaX) {
        if (mania == M_NADA) { proxMania -= dt; if (proxMania <= 0) faze(sorteia()); return; }
        float d = DURA[mania]; if (tm >= d) { guarda(); mania = M_NADA; proxMania = 3.5f + r.nextFloat() * 7; return; }
        float k = env(tm, d, .55f, .6f), L = lado;
        switch (mania) {
            case M_OLHA: { float s = tm < d * .5f ? 1 : -1, q = suave(tm < d * .5f ? tm * 2 : (tm - d * .5f) * 1.8f), g = tm < d * .5f ? q * L : (1 - 2 * q) * L; g *= suave((d - tm) * 2); soma(p, CABECA, 0, 32 * g, 3 * g); soma(p, TRONCO, 0, 9 * g, 0); p.rosto = Math.abs(g) > .5f ? g > 0 ? OLHA_D : OLHA_E : NORMAL; break; }
            case M_CABELO: vai(p, BD, 24, 0, 78, k); vai(p, AD, 22 + 6 * sen(tm, .7f), 0, 108 + 9 * sen(tm, .7f), k); soma(p, CABECA, 0, 10 * k, -9 * k); soma(p, TRONCO, 0, 0, 3 * k); if (tm > 1 && tm < 2.8f) p.rosto = SORRI; break;
            case M_ESPREGUICA: vai(p, BD, 6, 0, 158, k); vai(p, AD, 10, 0, 22, k); vai(p, BE, 6, 0, -158, k); vai(p, AE, 10, 0, -22, k); soma(p, TRONCO, 8 * k, 0, 7 * L * k * sen(tm, 4.2f)); soma(p, CABECA, 10 * k, 0, 8 * k); p.dy -= 9 * k; p.rosto = tm > .5f && tm < d - .9f ? tm > 1 && tm < 2.4f ? BOCEJO : FECHADO : NORMAL; break;
            case M_CINTURA: if (L > 0) { vai(p, BD, -14, 0, 44, k); vai(p, AD, 28, 0, -96, k); } else { vai(p, BE, -14, 0, -44, k); vai(p, AE, 28, 0, 96, k); } soma(p, RAIZ, 0, 0, 3 * L * k); soma(p, TRONCO, 0, 0, -6 * L * k); soma(p, CE, 0, 0, -3 * L * k); soma(p, CD, 0, 0, -3 * L * k); soma(p, CABECA, 0, 0, 5 * L * k); break;
            case M_CELULAR: { p.celular = tm > .3f && tm < d - .4f; vai(p, BD, 14, 0, 4, k); vai(p, AD, 84 + 2 * sen(tm, 2.1f), 0, 26, k); vai(p, BE, 8, 0, -12, k * .6f); vai(p, CABECA, -13 + 2 * sen(tm, 3), -9, 3, k); float c = tm % 4.2f; p.rosto = c > 2.8f && tm < d - .6f ? SORRI : SEMI; break; }
            case M_BOCEJA: boceja(p, tm, d); break;
            case M_BALANCA: { float s = sen(tm, 1.4f); vai(p, BE, -20, 0, 6, k); vai(p, AE, 6, 0, 20, k); vai(p, BD, -20, 0, -6, k); vai(p, AD, 6, 0, -20, k); soma(p, RAIZ, 2.6f * s * k, 0, 0); p.dy -= 7 * Math.abs(s) * k; soma(p, CABECA, 0, 0, 7 * k * sen(tm, 2.8f)); p.rosto = SORRI; break; }
            case M_PESCOCO: { double a = (tm - .4f) / (d - .8f) * 4 * Math.PI; soma(p, CABECA, 12 * k * (float) Math.cos(a), 0, 17 * L * k * (float) Math.sin(a) + 7 * k); soma(p, BE, 0, 0, -3 * k); soma(p, BD, 0, 0, 3 * k); p.rosto = k > .6f ? FECHADO : SEMI; break; }
            case M_CHUTA: { float a = tm < 1 ? -suave(tm / .9f) * .55f : tm < 1.35f ? -.55f + 1.55f * suave((tm - 1) / .3f) : suave((d - tm) / 1.1f); p.r(CD, 26 * a, 0, 3); p.r(PD, a < 0 ? 38 * a : -3, 0, 0); soma(p, TRONCO, 4 * a, 6 * a, 0); soma(p, BE, 14 * a, 0, -6 * Math.abs(a)); soma(p, BD, -14 * a, 0, 6 * Math.abs(a)); soma(p, CABECA, -8 * k, 0, 0); break; }
            case M_CRUZA: cruza(p, k); soma(p, CABECA, 0, 14 * L * k * suave((tm - 2.5f) * 1.5f) * suave((5.6f - tm) * 1.5f), 4 * k); p.rosto = tm > 3 && tm < 5.2f ? L > 0 ? OLHA_D : OLHA_E : NORMAL; break;
            case M_PISCA: vai(p, BD, 22, 0, 26, k); vai(p, AD, 20, 0, 134, k); soma(p, CABECA, 0, 0, -8 * k); soma(p, TRONCO, 0, 0, 4 * k); p.rosto = tm > .45f && tm < 1.7f ? PISCA : SORRI; break;
            case M_ANDA: {
                float q = tm / d, onde, giro; if (q < .32f) { onde = suave(q / .32f); giro = 1; } else if (q < .52f) { onde = 1; giro = 0; } else { onde = 1 - suave((q - .52f) / .36f); giro = q < .88f ? -1 : 0; }
                float w = suave(q < .32f ? Math.min(q, .32f - q) * 14 : q < .52f ? 0 : Math.min(q - .52f, .88f - q) * 14), dx = p.dx; if (w > .01f) passada(p, tm * 2 * (float) Math.PI / .95f, w, false); p.dx = dx + 105 * L * onde; soma(p, RAIZ, 0, 62 * giro * L * w, 0); if (giro == 0 && onde == 1) { soma(p, CABECA, 0, -16 * L, 0); p.rosto = L > 0 ? OLHA_E : OLHA_D; } break; }
            case M_CANTA: { float s = sen(tm, 1.04f); soma(p, CABECA, 2 * s, 7 * s * k, 11 * s * k + 6 * k); soma(p, TRONCO, 0, 0, -4 * s * k); soma(p, RAIZ, 0, 0, 1.6f * s * k); soma(p, BE, 6 * s * k, 0, -6 * k); soma(p, BD, -6 * s * k, 0, 6 * k); p.rosto = tm % 1.56f < .9f ? SORRI : FELIZ; break; }
            default:
        }
    }
    private int sorteia() {
        int[] peso; switch (humor) {
            case 1: peso = new int[]{0, 3, 2, 5, 2, 2, 9, 1, 5, 0, 1, 0, 1, 0}; break;
            case 2: peso = new int[]{0, 6, 3, 1, 4, 6, 2, 2, 1, 7, 8, 0, 6, 0}; break;
            case 3: peso = new int[]{0, 4, 5, 3, 5, 5, 0, 8, 1, 2, 1, 6, 6, 7}; break;
            default: peso = new int[]{0, 6, 5, 3, 5, 6, 1, 4, 2, 3, 3, 3, 6, 3}; }
        int s = 0; for (int x : peso) s += x; int q = r.nextInt(s), i = 0; while (q >= peso[i]) q -= peso[i++]; return i;
    }
    private static void boceja(Pose p, float c, float d) { float k = env(c, d, .8f, .7f); vai(p, BE, 4, 0, -5, k); vai(p, AE, 138, 0, -27, k); soma(p, CABECA, 12 * k, 0, 7 * k); soma(p, TRONCO, 5 * k, 0, 0); p.rosto = c > .6f && c < d - .8f ? BOCEJO : SEMI; }
    private static void cruza(Pose p, float k) { vai(p, BD, 22, 0, 9, k); vai(p, AD, 22, 0, -84, k); vai(p, BE, 30, 0, -9, k); vai(p, AE, 26, 0, 92, k); soma(p, TRONCO, 3 * k, 0, 0); }

    // ---------- ações com variação
    private void tchau(Pose p) {
        float k = mola(t * 2.6f), s = sen(t, .62f);
        if (var == 0) { vai(p, BD, 16, 0, 38, k); vai(p, AD, 10, 0, 122 + 17 * s, k); soma(p, TRONCO, 0, 0, 2 * s); p.rz[CABECA] = -13 + 2 * s; p.rosto = t % 2.4f < 1.5f ? FELIZ : SORRI; }
        else if (var == 1) { vai(p, BD, 14, 0, 112 + 12 * s, k); vai(p, AD, 10, 0, 46 + 14 * s, k); vai(p, BE, 14, 0, -112 + 12 * s, k); vai(p, AE, 10, 0, -46 + 14 * s, k); p.dy = -16 * Math.abs(s); soma(p, TRONCO, 0, 0, 5 * s); p.rosto = FELIZ; }
        else { float b = t > .5f && t < 1.1f ? sen(t - .5f, 1.2f) : 0; vai(p, BD, 24, 0, 66, k); vai(p, AD, 16, 0, 116 - 44 * b, k); soma(p, CABECA, 0, 0, -6); vai(p, BE, -14, 0, -44, k); vai(p, AE, 28, 0, 96, k); p.rosto = t > .5f && t < 1.8f ? PISCA : SORRI; }
    }
    private void brava(Pose p, float olhaX, float olhaY) {
        float bate = Math.max(0, sen(t, .5f)), k = mola(t * 3.4f); p.r(CABECA, -3 + olhaY * 10, olhaX * 24 + 5 * sen(t, 1.7f), 5); soma(p, TRONCO, 2, 0, 0); p.rosto = PUTA;
        if (var == 0) { vai(p, BD, -16, 0, 44, k); vai(p, AD, 30, 0, -96, k); vai(p, BE, -16, 0, -44, k); vai(p, AE, 30, 0, 96, k); p.r(CD, -7 * bate, 0, 7); p.r(PD, 9 * bate, 0, 0); }
        else if (var == 1) { cruza(p, k); p.r(CD, -7 * bate, 0, 7); p.r(PD, 9 * bate, 0, 0); float v = suave((t - 1.3f) * 3) * suave((3.2f - t) * 3); soma(p, CABECA, 6 * v, 26 * v, 0); }
        else if (var == 2) { float s = sen(t, .42f) * suave((2.6f - t) * 2); vai(p, BD, 52, 0, 12, k); vai(p, AD, 34 + 9 * s, 0, 14, k); vai(p, BE, -16, 0, -44, k); vai(p, AE, 30, 0, 96, k); soma(p, TRONCO, -5 * k, 9 * k, 0); soma(p, CABECA, -3 + 2 * s, 0, 0); }
        else { float s = sen(t, .5f), q = suave((2.2f - t) * 2); vai(p, BD, 26, 0, 40 + 16 * Math.abs(s) * q, k); vai(p, AD, 58, 0, 34, k); vai(p, BE, 26, 0, -40 - 16 * Math.abs(s) * q, k); vai(p, AE, 58, 0, -34, k); p.dy = -8 * Math.abs(s) * q; soma(p, CABECA, 0, 9 * s * q, 0); }
    }
    private void festa(Pose p) {
        if (var == 1) { float g = suave((t - .2f) / .9f), s = sen(t, .5f); p.r(RAIZ, 0, 360 * g, 0); p.dy = -34 * (float) Math.sin(Math.min(1, t / 1.1f) * Math.PI) - 12 * Math.abs(s) * suave((t - 1.1f) * 3); p.r(BD, 10, 0, 92 + 44 * g + 8 * s); p.r(AD, 14, 0, 18); p.r(BE, 10, 0, -92 - 44 * g + 8 * s); p.r(AE, 14, 0, -18); p.rosto = FELIZ; return; }
        if (var == 2) { float s = sen(t, .46f), m = Math.max(0, s); p.r(BD, 16 + 10 * m, 0, 96 + 52 * m); p.r(AD, 24, 0, 74 - 62 * m); vai(p, BE, -14, 0, -44, 1); vai(p, AE, 28, 0, 96, 1); p.dy = -20 * m; soma(p, TRONCO, 0, 8 * m, -5 * m); soma(p, CABECA, 4 * m, 0, 6); p.rosto = m > .4f ? FELIZ : SORRI; return; }
        float pulo = Math.abs(sen(t, .9f)), br = 14 * sen(t, .45f), ag = 1 - suave(pulo * 2.2f); p.dy = -72 * pulo + 9 * ag;
        p.r(BD, 12, 0, 150 + br); p.r(AD, 14, 0, 14 + br); p.r(BE, 12, 0, -150 - br); p.r(AE, 14, 0, -14 - br); p.r(CE, 0, 0, -4 - 3 * pulo); p.r(CD, 0, 0, 4 + 3 * pulo); p.r(PE, -14 * pulo, 0, 0); p.r(PD, -14 * pulo, 0, 0); p.r(TRONCO, -4 * ag, 0, 0); p.r(CABECA, 6, 0, 9 * sen(t, 1.8f)); p.rosto = FELIZ;
    }
    private void danca(Pose p) {
        float b = .98f, s = sen(t, b), q = sen(t, b / 2), m = Math.abs(sen(t, b)); int passo = (int) (t / (b * 8) + var) % 5; float in = Math.min(suave((t % (b * 8)) * 2.4f), suave((b * 8 - t % (b * 8)) * 2.4f));
        p.r(RAIZ, 0, 6 * s, 3.5f * s); p.r(TRONCO, 0, -9 * s, -8 * s); p.r(CABECA, 5 * q, -6 * s, 10 * s - 4); p.dy = 11 * m; p.r(CE, 0, 0, -5 - 3.5f * s); p.r(CD, 0, 0, 5 - 3.5f * s);
        p.r(BD, 12, 0, 26 + 12 * s); p.r(AD, 96 + 16 * q, 0, -22); p.r(BE, 12, 0, -26 + 12 * s); p.r(AE, 96 - 16 * q, 0, 22); p.rosto = t % 3.9f < 2.2f ? FELIZ : SORRI;
        switch (passo) {
            case 1: vai(p, BD, 12, 0, 128 + 16 * s, in); vai(p, AD, 12, 0, 34 - 20 * s, in); vai(p, BE, 12, 0, -128 + 16 * s, in); vai(p, AE, 12, 0, -34 - 20 * s, in); break;
            case 2: { float l = sen(t, b * 2); p.dx = 62 * l * in; vai(p, BD, 20, 0, 60 + 40 * Math.max(0, l), in); vai(p, AD, 30, 0, 60, in); vai(p, BE, 20, 0, -60 - 40 * Math.max(0, -l), in); vai(p, AE, 30, 0, -60, in); soma(p, TRONCO, 0, 0, 7 * l * in); p.rx[CE] = 9 * s * in; p.rx[CD] = -9 * s * in; break; }
            case 3: { float g = suave((t % (b * 4)) / (b * 1.6f)); p.ry[RAIZ] += 360 * g; vai(p, BD, 10, 0, 78, in); vai(p, AD, 20, 0, 12, in); vai(p, BE, 10, 0, -78, in); vai(p, AE, 20, 0, -12, in); break; }
            case 4: { float h = sen(t, b / 2); vai(p, BD, 22, 0, 12, in); vai(p, AD, 30 + 14 * sen(t, b / 4), 0, -62, in); vai(p, BE, 24, 0, -62, in); vai(p, AE, 44, 0, -8 + 8 * q, in); soma(p, CABECA, -11 * in * (h + .4f), 0, 0); soma(p, TRONCO, -5 * h * in, 0, 6 * in); p.rosto = h > 0 ? FECHADO : FELIZ; break; }
            default:
        }
    }
}
