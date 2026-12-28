package com.mitzqii.breach;
import java.util.*;
public class TesteTerminal {
    static int dia = 20000, bat = 50; static float hora = 3; static Map<String, Integer> m = new HashMap<>();
    static void ok(boolean b, String s) { if (!b) throw new AssertionError(s); System.out.println("ok  " + s); }
    public static void main(String[] z) {
        Comandos.Casa c = new Comandos.Casa() {
            public String runner() { return "marcy"; } public int apps() { return 90; } public int bateria() { return bat; } public float hora() { return hora; } public int dia() { return dia; } public int semana() { return 1 + dia % 7; } public String aparelho() { return "SM-G780G"; }
            public int num(String k) { return m.getOrDefault(k, 0); } public void num(String k, int v) { m.put(k, v); } public String abrir(String n) { return n.equals("camera") ? "Câmera" : null; } public String tema(String n) { return n.equals("matcha") ? "MATCHA" : null; } public void efeito(String q) { }
        };
        Comandos k = new Comandos(c, new Random(1));
        ok(k.roda("conta 2+2*3").equals("8") && k.roda("conta (12+8)/4").equals("5") && k.roda("conta 10/4").equals("2,5") && k.roda("conta 200x10%").equals("20") && k.roda("conta -2^2").length() > 0, "calculadora"); ok(k.roda("conta 1/0").contains("quebrou") && k.roda("conta 2+").contains("entendi") && k.roda("conta").contains("entendi") && k.roda("conta " + "(".repeat(5000)).contains("entendi"), "conta torta nao quebra");
        ok(k.roda("  AJUDA ").equals(Comandos.AJUDA) && k.roda("nível").contains("TURISTA"), "maiuscula e acento"); ok(k.roda("senha 20").split("\n")[0].length() == 20 && k.roda("senha abc").split("\n")[0].length() == 16, "senha"); ok(k.roda("abrir camera").contains("Câmera") && k.roda("abrir xyz").contains("não encontrado"), "abrir app"); ok(k.roda("tema matcha").contains("MATCHA"), "tema");
        ok(k.roda("feito").contains("+25") && k.roda("feito").contains("Já pagaram"), "contrato paga uma vez por dia"); dia++; ok(k.roda("feito").contains("+30") && k.roda("contrato").contains("PAGO"), "sequencia rende mais"); dia += 3; ok(k.roda("feito").contains("+25"), "quebrou a sequencia");
        int a = m.get("cred"); for (int i = 0; i < 100; i++) Comandos.ganha(c, 1, true); ok(m.get("cred") == a + 40, "abrir app rende ate 40 por dia"); m.put("cred", 1 << 20); ok(k.roda("cred").contains("LENDA DE NIGHT CITY"), "nivel maximo"); m.put("cred", Comandos.xpDo(3) - 1); ok(Comandos.TITULO[3].equals(Comandos.ganha(c, 1, false)), "sobe de nivel");
        Set<String> s = new HashSet<>(); for (int i = 0; i < Comandos.CONTRATO.length; i++) s.add(Comandos.contrato(i)); ok(s.size() == Comandos.CONTRATO.length, s.size() + " contratos sem repetir");
        for (int i = 0; i < 4000; i++) { hora = i % 24; dia = i; bat = i % 101; String t = k.sexta(i % 9 == 0 ? "oi" : null); if (t.contains("%b") || t.contains("%h") || t.contains("%d") || t.contains("#")) throw new AssertionError(t); } ok(true, "sexta fala limpo"); for (String t : ("dado 0,dado 999999999999,dado abc,moeda,bola,bola vai?,hack,hack eu,sorte,neofetch,sudo cafe,sudo rm,ls,cat segredo_da_sexta.txt,matrix,limpa,sair,cafune,drink,hora,asdf,rm -rf /, ").split(",")) if (k.roda(t) == null) throw new AssertionError(t); ok(true, "nenhum comando quebra"); System.out.println(k.roda("neofetch") + "\n" + k.roda("cred"));
    }
}
