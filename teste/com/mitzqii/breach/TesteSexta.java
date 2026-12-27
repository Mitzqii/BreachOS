package com.mitzqii.breach;
import java.awt.image.BufferedImage; import java.io.*; import java.nio.file.*; import java.util.*; import javax.imageio.ImageIO;
/** Roda a Sexta no PC: regras, teste de macaco e fotos. Uso: TesteSexta pasta_assets [saida.png] */
public class TesteSexta {
    static long A = 1_800_000_000_000L; static int w1;
    static int[] le(String f) throws Exception { BufferedImage b = ImageIO.read(new File(f)); w1 = b.getWidth(); return b.getRGB(0, 0, b.getWidth(), b.getHeight(), null, 0, b.getWidth()); }
    static void ok(boolean b, String s) { if (!b) throw new AssertionError(s); System.out.println("ok  " + s); }
    static void roda(SextaCena c, float s, float h) { for (float k = 0; k < s; k += .0625f) { A += 62; c.quadro(.0625f, A, h); } }
    static SextaCena nova(Modelo m, boolean jan) { SextaVida v = new SextaVida(A); SextaCena c = new SextaCena(m, v, jan ? 452 : 600, jan); roda(c, .2f, 14); return c; }
    static BufferedImage foto(SextaCena c) { BufferedImage b = new BufferedImage(SextaCena.LARG, c.alt, 1); b.setRGB(0, 0, SextaCena.LARG, c.alt, c.t.px, 0, SextaCena.LARG); return b; }
    public static void main(String[] z) throws Exception {
        int[][] tx = new int[9][], ca = new int[8][]; int[] tw = new int[9]; int cw = 0; for (int i = 0; i < 9; i++) { tx[i] = le(z[0] + "/p" + i + ".png"); tw[i] = w1; } for (int i = 0; i < 8; i++) { ca[i] = le(z[0] + "/e" + i + ".png"); cw = w1; }
        Modelo m = new Modelo(Files.readString(Path.of(z[0] + "/sexta.txt")), tx, tw, ca, cw);
        List<BufferedImage> f = new ArrayList<>();
        SextaCena c = nova(m, true); c.vida.v[0] = 40; c.comer(); ok(c.vida.v[0] == 70, "rango enche"); roda(c, 1.0f, 14); f.add(foto(c));
        c = nova(m, true); for (int i = 0; i < 2; i++) { c.beber(); roda(c, 6, 21); } c.beber(); roda(c, 1.2f, 21); f.add(foto(c)); roda(c, 5, 21); c.beber(); ok(c.vida.drinks < 3.1f, "quarto drink negado");
        c = nova(m, true); ok(c.toque(135, 78 + 150 * .42f) == SextaCena.CAFUNE, "cabeca = cafune"); roda(c, .8f, 18.3f); f.add(foto(c));
        ok(c.toque(135, 330) == SextaCena.MAO_BOBA, "corpo = mao boba"); roda(c, .8f, 18.3f); f.add(foto(c));
        ok(c.toque(135 + 76, 78 + 770 * .42f) == SextaCena.TOCA_AQUI, "mao = toca aqui"); ok(c.toque(5, 200) == SextaCena.NADA, "ceu = nada");
        c = nova(m, true); c.vida.carregando = true; roda(c, 3, 2); ok(c.dorme(), "carregador = cama"); f.add(foto(c)); c.toque(100, 400); ok(!c.dorme(), "cutucou, acordou"); c.vida.v[1] = 100; roda(c, 130, 15); ok(!c.dorme(), "cheia de dia nao dorme");
        c = nova(m, false); c.diz("SÓ VEIO VER A HORA?", 9); roda(c, 1, 21); f.add(foto(c));
        c = nova(m, false); c.vida.bateria = 9; c.vida.v[1] = 10; roda(c, .3f, 22); c.diz("BATERIA 9%. CORAGEM.", 9); c.vida.lixo = 3; roda(c, 1, 22); f.add(foto(c));
        c = nova(m, false); c.vida.carregando = true; roda(c, 4, 1); f.add(foto(c));
        SextaVida v = new SextaVida(A); v.passar(A + 10 * 60 * 60000L, 20); System.out.printf("10h sozinha: %.0f %.0f %.0f %.0f%n", v.v[0], v.v[1], v.v[2], v.v[3]); ok(v.v[v.pior()] > 5, "10h fora nao vira tragedia");
        SextaVida q = SextaVida.carregar(v.salvar(), A); ok(q.salvar().equals(v.salvar()), "salva igual"); ok(SextaVida.carregar("1|NaN|x", A).v[0] == 75, "save podre nao quebra");
        Random r = new Random(1); for (boolean j : new boolean[]{true, false}) for (int h : new int[]{200, 451, 700}) { SextaVida vv = new SextaVida(A); SextaCena k = new SextaCena(m, vv, h, j); for (int i = 0; i < 1500; i++) { A += 62; if (r.nextInt(60) == 0) vv.carregando = r.nextBoolean(); if (r.nextInt(60) == 0) A += r.nextInt(9000000); vv.bateria = r.nextInt(101); if (r.nextInt(9) == 0) k.incX = r.nextFloat() * 2 - 1; switch (r.nextInt(14)) { case 0: k.comer(); break; case 1: k.beber(); break; case 2: k.limpar(); break; case 3: k.sacudiu(); break; case 4: k.acendeuTela(); break; case 5: k.desbloqueou(); break; case 6: k.toque(r.nextInt(270), r.nextInt(h)); } k.quadro(.0625f, A, (i / 60f) % 24); } } ok(true, "9 mil quadros de macaco");
        c = nova(m, false); long t0 = System.nanoTime(); for (int i = 0; i < 300; i++) c.quadro(.06f, A += 60, 21); System.out.printf("%.1f ms/quadro tela cheia%n", (System.nanoTime() - t0) / 3e8);
        if (z.length > 1) { BufferedImage b = new BufferedImage(8 * 280, 600, 1); for (int i = 0; i < f.size(); i++) b.getGraphics().drawImage(f.get(i), i * 280, 0, null); ImageIO.write(b, "png", new File(z[1])); }
    }
}
