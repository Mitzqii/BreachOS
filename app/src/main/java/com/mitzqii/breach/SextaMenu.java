package com.mitzqii.breach;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** Todas as janelas de diálogo da Sexta: geladeira, jogos, roupa, bilhete, álbum e ficha. */
final class SextaMenu {
    interface Casa { SextaView janela(); void breach(); void bloqueio(); void esconder(); }
    private static final String[] LOOKS = {"Automático (ela decide)", "Uniforme", "Moletom 7K", "Pijama de luazinha", "Look de sexta"};
    private static final String[] DRINKS = {"Caipirinha", "Gin tônica", "Cerveja", "Vinho", "Cuba libre", "Batida de coco", "Mojito", "Soju"};
    private final Activity a; private final Sfx sfx; private final Casa casa;
    SextaMenu(Activity a, Sfx sfx, Casa casa) { this.a = a; this.sfx = sfx; this.casa = casa; }

    /** Lê algo da vida dela na thread certa e volta pra tela com o resultado. */
    private <T> void le(java.util.function.Function<SextaVida, T> f, Consumer<T> usa) { SextaPalco.fio().post(() -> { T x = f.apply(SextaPalco.vida(a)); a.runOnUiThread(() -> { if (!a.isFinishing() && !a.isDestroyed()) usa.accept(x); }); }); }
    private AlertDialog.Builder caixa(String t) { return new AlertDialog.Builder(a, R.style.Theme_Breach_Dialog).setTitle(t); }
    private void aviso(String s) { Toast.makeText(a, s, Toast.LENGTH_LONG).show(); }

    void menu() {
        sfx.play(Sfx.MENU);
        String[] i = {"Geladeira", "Minigames", "Guarda-roupa", "Ficha da Sexta", "Álbum de fracassos", "Drink favorito", "Seu aniversário", "Colocar na tela de bloqueio", "Testar a fuga", "Fluidez", "Esconder a janelinha"};
        caixa("SEXTA.LIVE").setItems(i, (d, w) -> { switch (w) {
            case 0: geladeira(); break; case 1: jogos(); break; case 2: roupa(); break; case 3: ficha(); break; case 4: album(); break; case 5: drink(); break; case 6: aniversario(); break; case 7: casa.bloqueio(); break; case 8: testaFuga(); break; case 9: fluidez(); break; default: casa.esconder(); } }).show();
    }
    /** Botões da janelinha. */
    void botao(int b) {
        le(v -> new int[]{v.fora() ? 1 : 0, v.lixo}, e -> {
            boolean fora = e[0] == 1;
            if (b == 1) jogos(); else if (fora) { if (b == 0) bilhete(); else paga(); }
            else if (b == 0) geladeira(); else if (e[1] > 0) { sfx.play(Sfx.GRANT); if (casa.janela() != null) casa.janela().faz(SextaCena::limpar); } else roupa();
        });
    }

    void geladeira() {
        sfx.play(Sfx.MENU);
        le(v -> { List<Object[]> l = new ArrayList<>(); if (v.fora()) return null; for (int i = 0; i < SextaVida.NI; i++) if (i == SextaVida.AGUA || v.tem[i] > 0) { int[] e = SextaVida.EFEITO[i]; String s = ""; String[] n = {"rango", "sono", "carinho"}; for (int k = 0; k < 3; k++) if (e[k] > 4) s += (s.isEmpty() ? "" : "  ") + n[k] + " +" + e[k]; l.add(new Object[]{i, SextaVida.EMOJI[i] + "  " + v.nome(i) + (i == SextaVida.AGUA ? "" : "  x" + v.tem[i]) + (s.isEmpty() ? "" : "\n" + s)}); } return l; }, l -> {
            if (l == null) { aviso("Ela fugiu. Vai servir pra quem?"); return; }
            String[] n = new String[l.size()]; for (int i = 0; i < n.length; i++) n[i] = (String) l.get(i)[1];
            AlertDialog.Builder b = caixa("GELADEIRA").setItems(n, (d, w) -> { sfx.play(Sfx.TAP); int item = (Integer) l.get(w)[0]; if (casa.janela() != null) casa.janela().faz(c -> c.servir(item)); }).setPositiveButton("Jogar pra ganhar mais", (d, w) -> jogos()).setNegativeButton("Fechar", null);
            b.show();
        });
    }
    void jogos() {
        sfx.play(Sfx.MENU);
        le(v -> new String[]{"🍔  Pega-lanche\nrecorde: " + v.recPega + " pontos", "🏃  Fuga na laje\nrecorde: " + v.recLaje + "m", "🧠  Breach Protocol\ncompleto rende 3 itens"}, n -> caixa("MINIGAMES").setItems(n, (d, w) -> { if (w == 2) casa.breach(); else a.startActivity(new Intent(a, SextaJogo.class).putExtra(SextaJogo.TIPO, w)); }).setNegativeButton("Fechar", null).show());
    }
    /** O Breach Protocol terminou: paga em comida. */
    void premioBreach(int ok, int total) {
        int n = total > 0 && ok >= total ? 3 : ok > 0 ? 1 : 0; if (n == 0) return;
        SextaPalco.muda(a, v -> { int[] g = v.premio(n); StringBuilder s = new StringBuilder("Geladeira:"); for (int i = 0; i < g.length; i++) if (g[i] > 0) s.append("  ").append(SextaVida.EMOJI[i]).append(" ").append(v.nome(i)).append(" x").append(g[i]); a.runOnUiThread(() -> aviso(s.toString())); });
    }
    void roupa() {
        sfx.play(Sfx.MENU);
        le(v -> v.fora() ? -9 : v.roupa, r -> { if (r == -9) { aviso("Ela levou as roupas na mala."); return; } caixa("GUARDA-ROUPA").setSingleChoiceItems(LOOKS, r + 1, (d, w) -> { sfx.play(Sfx.GRANT); SextaPalco.muda(a, v -> v.roupa = w - 1); d.dismiss(); }).setNegativeButton("Fechar", null).show(); });
    }
    void bilhete() {
        sfx.play(Sfx.BREACH);
        le(v -> v.fora() ? new String[]{v.bilhete(), "Você tem " + v.tem[v.pedido] + " de " + v.pedidoN + ": " + SextaVida.EMOJI[v.pedido] + " " + v.nome(v.pedido), v.tem[v.pedido] >= v.pedidoN ? "1" : ""} : null, t -> {
            if (t == null) return; AlertDialog.Builder b = caixa("FUI.").setMessage(t[0] + "\n\n" + t[1]).setNegativeButton("Fechar", null);
            if (t[2].isEmpty()) b.setPositiveButton("Jogar", (d, w) -> jogos()); else b.setPositiveButton("Pagar o resgate", (d, w) -> paga()); b.show();
        });
    }
    private void paga() {
        SextaPalco.muda(a, v -> { boolean f = v.fora(), ok = v.pagar(System.currentTimeMillis()); String falta = Math.max(0, v.pedidoN - v.tem[v.pedido]) + "x " + SextaVida.EMOJI[v.pedido] + " " + v.nome(v.pedido); a.runOnUiThread(() -> { if (!f) return; if (ok) { sfx.play(Sfx.GRANT); if (casa.janela() != null) casa.janela().faz(SextaCena::voltou); } else { sfx.play(Sfx.DENY); aviso("Falta " + falta + ". Os minigames rendem o que ela pediu."); } }); });
    }
    private void album() {
        sfx.play(Sfx.MENU);
        le(v -> { SimpleDateFormat f = new SimpleDateFormat("dd/MM/yyyy", new Locale("pt", "BR")); StringBuilder b = new StringBuilder(); int n = v.fugas - v.album.size(); for (int i = v.album.size() - 1; i >= 0; i--) { String s = v.album.get(i); int k = s.indexOf(' '); String quando = ""; try { quando = f.format(new Date(Long.parseLong(s.substring(0, k)))); } catch (NumberFormatException ignored) { } b.append("FUGA #").append(n + i + 1).append("  ·  ").append(quando).append("\n").append(s.substring(k + 1)).append("\n\n"); } return b.toString().trim(); }, s -> caixa("ÁLBUM DE FRACASSOS").setMessage(s.isEmpty() ? "Vazio. Por enquanto você é uma pessoa decente." : s).setPositiveButton("Fechar", null).show());
    }
    private void drink() { le(v -> v.drink, at -> { int k = java.util.Arrays.asList(DRINKS).indexOf(at); caixa("DRINK DE VOCÊS").setSingleChoiceItems(DRINKS, k, (d, w) -> { sfx.play(Sfx.GRANT); SextaPalco.muda(a, v -> v.drink = DRINKS[w]); d.dismiss(); }).setNegativeButton("Fechar", null).show(); }); }
    private void aniversario() { le(v -> new int[]{v.nivDia, v.nivMes}, n -> new DatePickerDialog(a, R.style.Theme_Breach_Dialog, (p, y, m, d) -> { SextaPalco.muda(a, v -> { v.nivDia = d; v.nivMes = m + 1; }); aviso("Anotado. Ela vai cobrar bolo."); }, 2000, n[1] > 0 ? n[1] - 1 : 0, n[0] > 0 ? n[0] : 1).show()); }
    private void fluidez() { caixa("FLUIDEZ").setSingleChoiceItems(new String[]{"Lisinha (até 30 quadros por segundo)", "Econômica (15, gasta menos bateria)"}, SextaPalco.economico ? 1 : 0, (d, w) -> { sfx.play(Sfx.GRANT); SextaPalco.economico = w == 1; a.getSharedPreferences("sexta", 0).edit().putBoolean("economico", w == 1).apply(); d.dismiss(); }).setNegativeButton("Fechar", null).show(); }
    private void testaFuga() { caixa("TESTAR A FUGA").setMessage("Ela foge agora, de mentirinha mas com raiva de verdade. Conta como fuga no álbum e ela cobra o resgate pra voltar.").setPositiveButton("Ser horrível", (d, w) -> SextaPalco.muda(a, v -> v.fugir(System.currentTimeMillis()))).setNegativeButton("Coitada", null).show(); }
    private void ficha() {
        sfx.play(Sfx.MENU);
        le(v -> { StringBuilder b = new StringBuilder(); if (v.fora()) b.append("STATUS: FORAGIDA\n\n"); else if (v.fazendoMala()) b.append("STATUS: ARRUMANDO A MALA\n\n"); for (int i = 0; i < 4; i++) b.append(SextaVida.NOMES[i]).append(": ").append(Math.round(v.v[i])).append("%\n"); b.append("\nDividindo teto há: ").append(v.dias(System.currentTimeMillis())).append(" dia(s)\nFugas: ").append(v.fugas); if (v.abriu > 0) b.append("\nVezes que você desbloqueou: ").append(v.abriu); b.append("\nDrink: ").append(v.drink); if (v.nivDia > 0) b.append("\nSeu aniversário: ").append(v.nivDia).append("/").append(v.nivMes); return b.append("\n\nCabeça = cafuné. Mão = toca aqui. Resto = bronca.\nO carregador é a cama dela.").toString(); }, s -> caixa("FICHA // SEXTA, 28").setMessage(s).setPositiveButton("Fechar", null).show());
    }
}
