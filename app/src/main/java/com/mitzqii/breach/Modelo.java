package com.mitzqii.breach;

import java.util.Arrays;
import java.util.StringTokenizer;

/** Malha da Sexta: esqueleto e desenho 3D por software, sem Android (dá pra testar no PC). */
final class Modelo {
    static final int OSSOS = 18, RAIZ = 0, TRONCO = 1, CABECA = 2, BE = 3, AE = 4, BD = 5, AD = 6, CE = 7, PE = 8, CD = 9, PD = 10, SAIA = 11, PANO = 12, RABO = 13, CAMA = 15, CELULAR = 17;
    /** Adereços: osso 20+k é o item k da geladeira na mão direita; 28 cesta; 29 e 30, pratinho do pudim e tigela do ramen na esquerda. */
    static final int ITEM = 20, CESTA = 28, PRATO = 29, TIGELA = 30, COR_LIQUIDO = -1 - 0x010203;
    static final int[] PAI = {-1, 0, 1, 1, 3, 1, 5, 0, 7, 0, 9, 0, 11, 2, 6, -1, 6, 6};
    static final float[][] PIV = {{0, 740, 0}, {0, 520, 40}, {0, 262, 15}, {98, 328, -10}, {126, 512, -30}, {-98, 328, -10}, {-126, 512, -30}, {62, 640, 15}, {86, 972, 8}, {-62, 640, 15}, {-86, 972, 8}, {0, 570, 20}, {0, 590, 20}, {94, 222, -62}, {-180, 800, -50}, {0, 1430, 0}, {-180, 800, -50}, {-180, 800, -50}};
    static final int ROSTO = 4;

    /** Pose: rotações em graus por osso, deslocamento da raiz e adereços. */
    static final class Pose {
        final float[] rx = new float[OSSOS], ry = new float[OSSOS], rz = new float[OSSOS];
        float dx, dy, dz; int rosto; boolean cama, celular, cesta; int item = -1; /** Quanto sobrou do item (1 = inteiro). */ float tam = 1; int liquido = 0x9BE07A;
        void zera() { Arrays.fill(rx, 0); Arrays.fill(ry, 0); Arrays.fill(rz, 0); dx = dy = dz = 0; rosto = 0; cama = celular = cesta = false; item = -1; tam = 1; }
        void r(int o, float x, float y, float z) { rx[o] = x; ry[o] = y; rz[o] = z; }
        void mistura(Pose a, Pose b, float t) {
            for (int i = 0; i < OSSOS; i++) { rx[i] = a.rx[i] + (b.rx[i] - a.rx[i]) * t; ry[i] = a.ry[i] + (b.ry[i] - a.ry[i]) * t; rz[i] = a.rz[i] + (b.rz[i] - a.rz[i]) * t; }
            dx = a.dx + (b.dx - a.dx) * t; dy = a.dy + (b.dy - a.dy) * t; dz = a.dz + (b.dz - a.dz) * t; rosto = b.rosto; cama = t > 0.5f ? b.cama : a.cama; Pose q = t > 0.5f ? b : a; item = q.item; tam = q.tam; cesta = q.cesta; celular = t > 0.5f ? b.celular : a.celular;
        }
    }

    private final int n; private final int[] osso, pag; private final float[] brilho, v;
    final int[][] tex, rostos; final int[] texW; final int rostoW;
    private final float[][] m = new float[OSSOS][12]; private float[] zb = new float[0];

    Modelo(String malha, int[][] tex, int[] texW, int[][] rostos, int rostoW) {
        StringTokenizer s = new StringTokenizer(malha); n = Integer.parseInt(s.nextToken());
        osso = new int[n]; pag = new int[n]; brilho = new float[n]; v = new float[n * 15];
        for (int i = 0; i < n; i++) { osso[i] = Integer.parseInt(s.nextToken()); pag[i] = Integer.parseInt(s.nextToken()); brilho[i] = Float.parseFloat(s.nextToken()); for (int k = 0; k < 15; k++) v[i * 15 + k] = Float.parseFloat(s.nextToken()); }
        this.tex = tex; this.texW = texW; this.rostos = rostos; this.rostoW = rostoW;
    }

    /** Outra Modelo com os mesmos dados, pra usar em outra thread. */
    Modelo copia() { return new Modelo(this); }
    private Modelo(Modelo o) { n = o.n; osso = o.osso; pag = o.pag; brilho = o.brilho; v = o.v; tex = o.tex; texW = o.texW; rostos = o.rostos; rostoW = o.rostoW; }

    private static void local(float[] r, float x, float y, float z, float[] p) {
        double a = Math.toRadians(x), b = Math.toRadians(y), c = Math.toRadians(z);
        float ca = (float) Math.cos(a), sa = (float) Math.sin(a), cb = (float) Math.cos(b), sb = (float) Math.sin(b), cc = (float) Math.cos(c), sc = (float) Math.sin(c);
        r[0] = cb * cc; r[1] = -cb * sc * ca + sb * sa; r[2] = cb * sc * sa + sb * ca;
        r[4] = sc; r[5] = cc * ca; r[6] = -cc * sa;
        r[8] = -sb * cc; r[9] = sb * sc * ca + cb * sa; r[10] = -sb * sc * sa + cb * ca;
        for (int i = 0; i < 3; i++) r[i * 4 + 3] = p[i] - (r[i * 4] * p[0] + r[i * 4 + 1] * p[1] + r[i * 4 + 2] * p[2]);
    }
    private static float[] vezes(float[] a, float[] b) {
        float[] r = new float[12];
        for (int i = 0; i < 3; i++) for (int j = 0; j < 4; j++) r[i * 4 + j] = a[i * 4] * b[j] + a[i * 4 + 1] * b[4 + j] + a[i * 4 + 2] * b[8 + j] + (j == 3 ? a[i * 4 + 3] : 0);
        return r;
    }

    /** Desenha em px (w x h). cx = centro na tela, py = linha do chão, esc = pixels por unidade; ela tem ~1420 unidades. */
    void desenha(int[] px, int w, int h, Pose p, float cx, float py, float esc, float yaw, float pitch) {
        float[] l = new float[12];
        for (int o = 0; o < OSSOS; o++) {
            local(l, p.rx[o], p.ry[o], p.rz[o], PIV[o]);
            if (o == RAIZ) { l[3] += p.dx; l[7] += p.dy; l[11] += p.dz; }
            m[o] = PAI[o] < 0 ? l.clone() : vezes(m[PAI[o]], l);
        }
        if (zb.length < w * h) zb = new float[w * h];
        Arrays.fill(zb, 0, w * h, -1e9f);
        float seE = (float) Math.sin(Math.toRadians(p.rx[CE])), seD = (float) Math.sin(Math.toRadians(p.rx[CD])); boolean coxa = Math.abs(seE) + Math.abs(seD) > .02f;
        double A = Math.toRadians(yaw), B = Math.toRadians(pitch); float ca = (float) Math.cos(A), sa = (float) Math.sin(A), cp = (float) Math.cos(B), sp = (float) Math.sin(B);
        for (int t = 0; t < n; t++) {
            int o = osso[t]; if (o == CAMA && !p.cama || o == CELULAR && !p.celular) continue;
            boolean come = false; if (o >= ITEM) { if (o == CESTA) { if (!p.cesta) continue; o = TRONCO; } else if (o >= PRATO) { if (p.item != (o == PRATO ? 4 : 3)) continue; o = AE; } else { if (p.item != o - ITEM) continue; o = AD; come = p.tam < 1; } }
            boolean mole = (o == SAIA || o == PANO) && coxa;
            float[] b = m[o]; int q = t * 15;
            float x0 = 0, y0 = 0, z0 = 0, x1 = 0, y1 = 0, z1 = 0, x2 = 0, y2 = 0, z2 = 0;
            for (int k = 0; k < 3; k++) {
                float x = v[q + k * 5], y = v[q + k * 5 + 1], z = v[q + k * 5 + 2];
                if (come) { x = -180 + (x + 180) * p.tam; y = 818 + (y - 818) * p.tam; z = -52 + (z + 52) * p.tam; }
                if (mole && y > 590) { float lado = Math.max(0, Math.min(1, .5f + x / 110)), a = seD * (1 - lado) + seE * lado, kk = Math.min(1.25f, (y - 590) / 170), emp = z > 12 ? Math.max(0, a) : Math.min(0, a); z += emp * kk * 112; y -= Math.abs(emp) * kk * 46; }
                float X = b[0] * x + b[1] * y + b[2] * z + b[3], Y = b[4] * x + b[5] * y + b[6] * z + b[7] - 1430, Z = b[8] * x + b[9] * y + b[10] * z + b[11];
                float xa = ca * X + sa * Z, za = -sa * X + ca * Z, ya = cp * Y + sp * za; za = -sp * Y + cp * za;
                float f = 3000f / (3000f - za) * esc, sx = cx + xa * f, sy = py + ya * f;
                if (k == 0) { x0 = sx; y0 = sy; z0 = za; } else if (k == 1) { x1 = sx; y1 = sy; z1 = za; } else { x2 = sx; y2 = sy; z2 = za; }
            }
            int ix0 = Math.max(0, (int) Math.min(x0, Math.min(x1, x2))), ix1 = Math.min(w - 1, (int) Math.max(x0, Math.max(x1, x2)) + 1), iy0 = Math.max(0, (int) Math.min(y0, Math.min(y1, y2))), iy1 = Math.min(h - 1, (int) Math.max(y0, Math.max(y1, y2)) + 1);
            if (ix0 > ix1 || iy0 > iy1) continue;
            float den = (y1 - y2) * (x0 - x2) + (x2 - x1) * (y0 - y2); if (Math.abs(den) < 1e-4f) continue;
            float ax = x1 - x0, ay = y1 - y0, az = (z1 - z0) * esc, bx = x2 - x0, by = y2 - y0, bz = (z2 - z0) * esc, nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx, nl = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (nz < 0) { nx = -nx; ny = -ny; nz = -nz; }
            int luz = (int) (256 * (0.80f + 0.24f * Math.max(0, (-nx * .45f - ny * .45f + nz * .78f) / nl)) * brilho[t]);
            int pg = pag[t], cor = pg == COR_LIQUIDO ? 0xFF000000 | p.liquido : pg < 0 ? 0xFF000000 | (-1 - pg) : 0; int[] tx = pg < 0 ? null : pg == ROSTO ? rostos[p.rosto] : tex[pg]; int tw = pg < 0 ? 0 : pg == ROSTO ? rostoW : texW[pg], tm = tx == null ? 0 : tx.length;
            float i0 = 1 / den, u0 = v[q + 3], v0 = v[q + 4], u1 = v[q + 8], v1 = v[q + 9], u2 = v[q + 13], v2 = v[q + 14];
            float d0 = (y1 - y2) * i0, d1 = (y2 - y0) * i0;
            for (int y = iy0; y <= iy1; y++) {
                float fy = y + .5f, fx = ix0 + .5f, a0 = ((y1 - y2) * (fx - x2) + (x2 - x1) * (fy - y2)) * i0, a1 = ((y2 - y0) * (fx - x2) + (x0 - x2) * (fy - y2)) * i0;
                for (int x = ix0, i = y * w + ix0; x <= ix1; x++, i++, a0 += d0, a1 += d1) {
                    float a2 = 1 - a0 - a1; if (a0 < 0 || a1 < 0 || a2 < 0) continue;
                    float z = a0 * z0 + a1 * z1 + a2 * z2; if (z <= zb[i]) continue;
                    int c = cor;
                    if (tx != null) { int u = (int) (a0 * u0 + a1 * u1 + a2 * u2), vv = (int) (a0 * v0 + a1 * v1 + a2 * v2); if (u < 0) u = 0; else if (u >= tw) u = tw - 1; int ti = vv * tw + u; if (ti < 0) ti = u; else if (ti >= tm) ti = tm - tw + u; c = tx[ti]; if (c >= 0) continue; }
                    zb[i] = z; int r = (c >> 16 & 255) * luz >> 8, g = (c >> 8 & 255) * luz >> 8, bl = (c & 255) * luz >> 8;
                    px[i] = 0xFF000000 | (r > 255 ? 255 : r) << 16 | (g > 255 ? 255 : g) << 8 | (bl > 255 ? 255 : bl);
                }
            }
        }
    }
}
