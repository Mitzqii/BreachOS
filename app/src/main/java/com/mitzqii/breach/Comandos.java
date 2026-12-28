package com.mitzqii.breach;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/** O cérebro do terminal ROOT: comandos, cred de rua e contrato do dia. Só texto, sem Android: gasta zero parado. */
final class Comandos {
    /** O que o terminal pede pro launcher. */
    interface Casa {
        String runner(); int apps(); int bateria(); float hora(); int dia(); int semana(); String aparelho();
        int num(String k); void num(String k, int v);
        /** Abre um app pelo nome; devolve o nome aberto ou null. */ String abrir(String nome);
        /** Aplica um tema pronto pelo nome ("" = sorteia); devolve o nome ou null. */ String tema(String nome);
        void efeito(String qual); // matrix, sandevistan, breach
    }
    static final String LIMPA = "\u0000limpa", SAI = "\u0000sai";
    private final Casa c; private final Random r; private final SextaFalas falas;
    Comandos(Casa c, Random r) { this.c = c; this.r = r; falas = new SextaFalas(r); }

    // ---------- cred de rua
    static final String[] TITULO = {"TURISTA", "NOVATO DO BECO", "CORRE-CORRE", "MERCENÁRIO JÚNIOR", "NETRUNNER DE LAN HOUSE", "FAZ-TUDO DIGITAL", "SOLO", "CROMADO", "FANTASMA DA REDE", "TERROR DAS CORPS", "LENDA DO BAIRRO", "LENDA DE NIGHT CITY"};
    /** XP total pra chegar no nível n (o primeiro é 0). */
    static int xpDo(int n) { return n * (n + 1) * 25; }
    static int nivel(int xp) { int n = 0; while (n < TITULO.length - 1 && xp >= xpDo(n + 1)) n++; return n; }
    /** Soma XP; devolve o título novo se subiu de nível, senão null. Abrir app rende no máximo 40 por dia. */
    static String ganha(Casa c, int q, boolean app) {
        if (app) { if (c.num("cred_dia") != c.dia()) { c.num("cred_dia", c.dia()); c.num("cred_hoje", 0); } int h = c.num("cred_hoje"); if (h >= 40) return null; c.num("cred_hoje", h + q); }
        int a = c.num("cred"), b = a + q; c.num("cred", b); return nivel(b) > nivel(a) ? TITULO[nivel(b)] : null;
    }
    private String cred() {
        int xp = c.num("cred"), n = nivel(xp); boolean topo = n == TITULO.length - 1; int de = xpDo(n), ate = topo ? xp : xpDo(n + 1), k = topo ? 16 : (xp - de) * 16 / (ate - de);
        return "CRED DE RUA: nível " + (n + 1) + " // " + TITULO[n] + "\n[" + "█".repeat(k) + "░".repeat(16 - k) + "] " + xp + (topo ? " XP. Não tem mais pra onde subir." : "/" + ate + " XP");
    }

    // ---------- contrato do dia
    static final String[] CONTRATO = {
        "Beber um copo d'água. De verdade, não o emoji.", "Alongar essas costas de camarão por 1 minuto.", "Apagar 10 prints que você nunca mais vai olhar.", "Mandar mensagem pra alguém que você gosta.",
        "Olhar pela janela por 2 minutos sem celular.", "Ouvir uma música inteira sem pular.", "Guardar UMA coisa que tá fora do lugar.", "Comer uma fruta. Suco de caixinha não é fruta.",
        "Desinstalar um app que você não abre faz um mês.", "Elogiar alguém hoje. Vale o espelho.", "Anotar uma ideia boba antes que ela fuja.", "Dormir meia hora mais cedo. Risos. Mas tenta.",
        "Tirar uma foto de algo bonito que não seja comida.", "Limpar a tela do celular. Tá nojenta, choom.", "Responder aquela mensagem. Você sabe qual.", "Levantar e dar uma volta pela casa. Missão stealth.",
        "Lavar o copo que tá na sua mesa.", "Fazer algo com as mãos que não seja rolar feed.", "Rir de um vídeo idiota. Ordem médica do ripperdoc.", "Terminar uma coisa que tá 90% pronta.",
        "Trocar uma senha velha. O comando 'senha' ajuda.", "Tomar um café ou chá sem olhar pra tela.", "Dizer não pra alguma coisa hoje.", "Usar a roupa que você guarda pra 'ocasião especial'.",
        "Fechar as abas do navegador. Todas. Coragem.", "Fazer 10 agachamentos. Ninguém tá vendo.", "Escutar um artista que você nunca ouviu.", "Chamar alguém pra um drink. Ou um suco."};
    static String contrato(int dia) { return CONTRATO[Math.floorMod(dia * 11 + 5, CONTRATO.length)]; }
    private String feito() {
        if (c.num("ct_dia") == c.dia()) return "Já pagaram por esse, espertinha. Amanhã tem outro.";
        int s = c.num("ct_dia") == c.dia() - 1 ? c.num("ct_seq") + 1 : 1; c.num("ct_dia", c.dia()); c.num("ct_seq", s); c.num("ct_tot", c.num("ct_tot") + 1);
        String t = ganha(c, 25 + Math.min(5, s - 1) * 5, false);
        return "CONTRATO PAGO. +" + (25 + Math.min(5, s - 1) * 5) + " XP" + (s > 1 ? "\nSequência: " + s + " dias" : "") + (t == null ? "" : "\n*** SUBIU DE NÍVEL: " + t + " ***");
    }

    // ---------- textos
    static final String[] SORTE = {
        "Hoje o Wi-Fi vai te amar. Aproveita.", "Um boleto pensa em você neste momento.", "Você vai achar dinheiro num bolso. Pouco.", "Alguém vai visualizar e responder. Milagre.", "Evite decisões importantes com fome.",
        "O bug não é seu. É da vida. Mas é seu.", "Um café vai resolver 40% disso.", "Reinicie. Funciona pra máquina e pra gente.", "Sua próxima ideia vai ser ótima ou às 3 da manhã. Ou os dois.", "Desconfie de quem não gosta de pudim.",
        "Você já sobreviveu a 100% dos seus piores dias.", "Cuidado com links, corps e reuniões às 17h50.", "Hoje pede moletom, mesmo no calor.", "A resposta tá na segunda página do Google. Boa sorte.", "Seu eu do futuro mandou parar de rolar o feed.",
        "O universo aprovou sua playlist.", "Não compre. Tá, compra. Mas parcela pouco.", "Um gato vai te julgar em breve.", "Backup hoje, choro nunca.", "Você tá mais perto do que parece. Do quê? Aí são outros 20 eddies.",
        "Perfeito é inimigo do 'manda bala'.", "Alguém copiou seu estilo. Considere elogio.", "Hoje não é dia de cortar a própria franja.", "Guarde esse print. Vai dar processo ou meme.", "O Arasaka tá de olho. Acena."};
    static final String[] BOLA = {"Sim. Agora some antes que eu mude de ideia.", "Não. E você já sabia.", "Os dados dizem talvez, com cara de não.", "Pergunta de novo depois de comer.", "Claro que sim. Olha pra você.", "Meu advogado pediu pra não responder.", "80% sim, 20% catástrofe.", "Só se for sexta.", "O oráculo tá em horário de almoço.", "Faz. O máximo que acontece é história boa.", "Nem com cromo novo.", "Sinais apontam pra 'vai dormir'."};
    private static final String[] HACK = {"bypass ICE", "clonando crachá", "subornando o firewall", "injetando daemon 'pudim'", "lendo os e-mails chatos", "desligando a câmera do corredor", "trocando a senha pra 1234", "culpando o estagiário"};

    static final String AJUDA = "ajuda      esta lista\nabrir X    abre um app pelo nome\ncontrato   missãozinha do dia\nfeito      recebe pelo contrato\nnivel      sua cred de rua\nsexta      ela ainda mora aqui\nsorte      biscoito da sorte\nbola X?    pergunta pro oráculo\nmoeda      cara ou coroa\ndado 20    rola um dado\nconta 2+2  calculadora\nsenha 16   gera uma senha forte\ntema X     troca o tema (sem X = sorteia)\nhack X     faz cena\nneofetch   ficha técnica\nmatrix, sandevistan, breach\nlimpa, sair\n\nE tem uns que não estão na lista.";

    static String semAcento(String s) { return java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT).trim(); }
    private String um(String[] a) { return a[r.nextInt(a.length)]; }

    String roda(String linha) {
        String l = linha.trim(); if (l.isEmpty()) return ""; int e = l.indexOf(' '); String k = semAcento(e < 0 ? l : l.substring(0, e)), x = e < 0 ? "" : l.substring(e + 1).trim();
        switch (k) {
            case "ajuda": case "help": case "?": case "man": return AJUDA;
            case "limpa": case "clear": case "cls": return LIMPA;
            case "sair": case "exit": case "quit": return SAI;
            case "abrir": case "abre": case "open": case "run": { if (x.isEmpty()) return "abrir o quê? Ex.: abrir camera"; String n = c.abrir(x); return n == null ? "'" + x + "' não encontrado. Tentou escrever de olho aberto?" : "abrindo " + n + "..."; }
            case "contrato": case "missao": return "CONTRATO DO DIA:\n" + contrato(c.dia()) + (c.num("ct_dia") == c.dia() ? "\n[PAGO]" : "\nCumpriu? Digite: feito") + (c.num("ct_tot") > 0 ? "\nTotal de contratos: " + c.num("ct_tot") : "");
            case "feito": return feito();
            case "nivel": case "cred": case "xp": return cred();
            case "sexta": return "sexta: " + sexta(null);
            case "sorte": case "fortune": return um(SORTE);
            case "bola": case "oraculo": return x.isEmpty() ? "Faz a pergunta junto. Ex.: bola vai chover?" : um(BOLA);
            case "moeda": return r.nextInt(200) == 0 ? "Caiu em pé. Joga na loteria." : r.nextBoolean() ? "CARA" : "COROA";
            case "dado": case "d": { int n = 6; try { if (!x.isEmpty()) n = Integer.parseInt(x.replaceAll("[^0-9]", "")); } catch (NumberFormatException f) { n = 6; } n = Math.max(2, Math.min(1_000_000, n)); int v = 1 + r.nextInt(n); return "d" + n + ": " + v + (n >= 20 && v == n ? "  CRÍTICO!" : n >= 20 && v == 1 ? "  que fase..." : ""); }
            case "conta": case "calc": { try { double v = new Conta(x.replace(',', '.').replace('x', '*').replace('X', '*').replace('÷', '/')).tudo(); if (Double.isNaN(v) || Double.isInfinite(v)) return "Você quebrou a matemática. Parabéns."; return v == Math.rint(v) && Math.abs(v) < 1e15 ? String.valueOf((long) v) : String.format(new Locale("pt", "BR"), "%.6f", v).replaceAll("0+$", "").replaceAll(",$", ""); } catch (RuntimeException f) { return "Não entendi a conta. Ex.: conta (12+8)/4"; } }
            case "senha": { int n = 16; try { if (!x.isEmpty()) n = Integer.parseInt(x); } catch (NumberFormatException f) { n = 16; } n = Math.max(8, Math.min(64, n)); String a = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#$%&*-_+?"; java.security.SecureRandom sr = new java.security.SecureRandom(); StringBuilder b = new StringBuilder(); for (int i = 0; i < n; i++) b.append(a.charAt(sr.nextInt(a.length()))); return b + "\n(segure o texto pra copiar; não fica salva em lugar nenhum)"; }
            case "tema": case "theme": { String n = c.tema(semAcento(x)); return n == null ? "Tema não achado. Os prontos: " + String.join(", ", Fx.PRESET_NAMES).toLowerCase(Locale.ROOT) : "vestindo " + n + "..."; }
            case "hack": case "hackear": { StringBuilder b = new StringBuilder("ALVO: " + (x.isEmpty() ? "geladeira do vizinho" : x) + "\n"); List<String> h = new ArrayList<>(Arrays.asList(HACK)); java.util.Collections.shuffle(h, r); for (int i = 0; i < 4; i++) b.append("[").append((i + 1) * 25).append("%] ").append(h.get(i)).append("\n"); return b + "ACESSO CONCEDIDO. (é tudo cena, fica tranquila)"; }
            case "neofetch": case "ficha": return "   /\\      " + c.runner() + "@breach\n  /  \\     OS: BREACH//OS 1.8\n / /\\ \\    HW: " + c.aparelho() + "\n/_/  \\_\\   APPS: " + c.apps() + "\n 7K        HP: " + c.bateria() + "%\n           CRED: " + TITULO[nivel(c.num("cred"))];
            case "matrix": c.efeito("matrix"); return SAI;
            case "sandevistan": case "sandy": c.efeito("sandevistan"); return SAI;
            case "breach": c.efeito("breach"); return SAI;
            case "hora": case "date": { int h = (int) c.hora(), m = (int) ((c.hora() - h) * 60); return String.format(Locale.ROOT, "%02d:%02d", h, m) + (h < 5 ? ". Vai dormir." : ""); }
            // fora da lista
            case "sudo": return semAcento(x).contains("cafe") ? "Tá, com sudo eu faço.  c[_]" : c.runner() + " não está no arquivo sudoers. Esse incidente será relatado pra Sexta.";
            case "cafe": return "Permissão negada. Já tentou com sudo?";
            case "rm": return "Nem brincando.";
            case "cafune": return "sexta: " + falas.pega("cafune", true).toLowerCase(new Locale("pt", "BR"));
            case "drink": return "sexta: " + falas.pega("i_4", true).toLowerCase(new Locale("pt", "BR")) + "\n(era pra ser drink, mas ela pegou o pudim)";
            case "ls": return "gavetas/  boletos/  sonhos/  segredo_da_sexta.txt";
            case "cat": return x.contains("segredo") ? "\"eu gostava mais de você do que da coxinha. não espalha.\"\n   - S." : "miau.";
            case "whoami": return c.runner() + ". Mas isso é uma pergunta bem profunda pra um launcher.";
            case "ping": return "pong. 7ms. Tô vivo.";
            case "oi": case "ola": return "Oi, " + c.runner() + ". Digita ajuda, que eu mostro o parquinho.";
            case "42": return "E a pergunta, você sabe?";
            case "obrigada": case "obrigado": case "valeu": return "Disponha. Volte sempre. Traga pudim.";
            case "arasaka": return "NÃO FALA ESSE NOME AQUI.";
            case "motherlode": return "Jogo errado, mas eu admiro a tentativa.";
            default: return "comando não encontrado: " + k + "\nDigita ajuda. Ou grita, dá na mesma.";
        }
    }

    /** Uma fala da Sexta que combine com a hora e o dia. */
    String sexta(String forca) {
        float h = c.hora(); String[] dias = {"d_domingo", "d_segunda", "d_terca", "d_quarta", "d_quinta", "d_sexta", "d_sabado"}; String[] op = {"toa", "toa", "feliz", h < 5 ? "h_madruga" : h < 8 ? "h_cedo" : h < 11 ? "h_manha" : h < 14 ? "h_almoco" : h < 18 ? "h_tarde" : h < 22 ? "h_noite" : "h_tardao", dias[c.semana() - 1], c.bateria() <= 15 ? "bat_baixa" : "toa"};
        String s; do s = falas.pega(forca == null ? op[r.nextInt(op.length)] : forca, true); while (s.contains("%U") || s.contains("%N") || s.contains("TRIÂNGULOS") || s.contains("PARADA COM"));
        return s.replace("%B", "" + c.bateria()).replace("%H", "" + (int) h).replace("%D", "DRINK").toLowerCase(new Locale("pt", "BR"));
    }

    /** Calculadora de + - * / ^ % e parênteses. */
    static final class Conta {
        private final String s; private int p; Conta(String s) { this.s = s.replace(" ", ""); }
        double tudo() { if (s.isEmpty()) throw new IllegalArgumentException(); double v = soma(); if (p < s.length()) throw new IllegalArgumentException(); return v; }
        private boolean tem(char c) { if (p < s.length() && s.charAt(p) == c) { p++; return true; } return false; }
        private double soma() { double v = vezes(); while (true) { if (tem('+')) v += vezes(); else if (tem('-')) v -= vezes(); else return v; } }
        private double vezes() { double v = pot(); while (true) { if (tem('*')) v *= pot(); else if (tem('/')) v /= pot(); else return v; } }
        private double pot() { double v = um(); if (tem('^')) v = Math.pow(v, pot()); return v; }
        private double um() { if (p > 200) throw new IllegalArgumentException(); if (tem('-')) return -um(); double v; if (tem('(')) { v = soma(); if (!tem(')')) throw new IllegalArgumentException(); } else { int i = p; while (p < s.length() && (Character.isDigit(s.charAt(p)) || s.charAt(p) == '.')) p++; v = Double.parseDouble(s.substring(i, p)); } while (tem('%')) v /= 100; return v; }
    }
}
