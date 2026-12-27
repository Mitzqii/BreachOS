package com.mitzqii.breach;

import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Lista de gavetas (ordem, nome, código e subtítulo), salva nas preferências.
 * IDs 0..5 são as de fábrica (0 = QUICKHACKS, 1..5 = categorias automáticas); criadas pelo usuário começam em 100.
 */
final class Drawers {
    static final int QUICK = 0, COMMS = 1, MEDIA = 2, NETRUN = 3, ARCADE = 4, NAV = 5;

    static final class D {
        int id;
        String code, name, sub;

        D(int id, String code, String name, String sub) {
            this.id = id;
            this.code = code;
            this.name = name;
            this.sub = sub;
        }
    }

    private static final String KEY = "drawers_v1";
    final List<D> list = new ArrayList<>();
    private final SharedPreferences prefs;

    Drawers(SharedPreferences p) {
        prefs = p;
        load();
    }

    private static List<D> defaults() {
        List<D> l = new ArrayList<>();
        l.add(new D(QUICK, "QH", "QUICKHACKS", "QUICK DAEMONS // FIXADOS"));
        l.add(new D(COMMS, "CM", "COMMS", "ENCRYPTED COMMS CHANNEL"));
        l.add(new D(MEDIA, "MD", "MEDIA", "SURVEILLANCE // MEDIA FEED"));
        l.add(new D(NETRUN, "NR", "NETRUN", "NETRUNNER TOOLKIT"));
        l.add(new D(ARCADE, "AR", "ARCADE", "BRAINDANCE ARCADE"));
        l.add(new D(NAV, "NV", "NAV", "GLOBAL POSITIONING"));
        return l;
    }

    private void load() {
        list.clear();
        String raw = prefs.getString(KEY, null);
        if (raw != null) {
            for (String line : raw.split("\n")) {
                String[] f = line.split("\t", -1);
                if (f.length < 4) continue;
                try {
                    list.add(new D(Integer.parseInt(f[0]), f[1], f[2], f[3]));
                } catch (NumberFormatException ignored) {}
            }
        }
        // primeira vez (nada salvo): gavetas de fábrica. Depois disso, respeita o que o usuário deixou.
        if (raw == null) list.addAll(defaults());
    }

    /** Gavetas de fábrica que foram apagadas (pra poder restaurar). */
    List<D> missingDefaults() {
        List<D> out = new ArrayList<>();
        for (D d : defaults()) if (!has(d.id)) out.add(d);
        return out;
    }

    void restore(D d) {
        if (has(d.id)) return;
        list.add(Math.min(d.id, list.size()), d);
        save();
    }

    void save() {
        StringBuilder sb = new StringBuilder();
        for (D d : list) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(d.id).append('\t').append(clean(d.code)).append('\t')
                    .append(clean(d.name)).append('\t').append(clean(d.sub));
        }
        prefs.edit().putString(KEY, sb.toString()).apply();
    }

    static String clean(String s) {
        return s == null ? "" : s.replace('\t', ' ').replace('\n', ' ').trim();
    }

    D byId(int id) {
        for (D d : list) if (d.id == id) return d;
        return null;
    }

    boolean has(int id) { return byId(id) != null; }

    int indexOf(int id) {
        for (int i = 0; i < list.size(); i++) if (list.get(i).id == id) return i;
        return -1;
    }

    D add(String code, String name, String sub) {
        int next = 100;
        for (D d : list) next = Math.max(next, d.id + 1);
        D d = new D(next, code, name, sub);
        list.add(d);
        save();
        return d;
    }

    void remove(int id) {
        int i = indexOf(id);
        if (i >= 0) list.remove(i);
        save();
    }

    void move(int id, int delta) {
        int i = indexOf(id);
        int j = i + delta;
        if (i < 0 || j < 0 || j >= list.size()) return;
        D d = list.remove(i);
        list.add(j, d);
        save();
    }

    /** Código de 2 letras a partir do nome, se o usuário não der um. */
    static String autoCode(String name) {
        String n = clean(name).toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9 ]", "");
        if (n.isEmpty()) return "??";
        String[] w = n.split(" +");
        if (w.length >= 2 && !w[0].isEmpty() && !w[1].isEmpty()) return "" + w[0].charAt(0) + w[1].charAt(0);
        return n.length() >= 2 ? n.substring(0, 2) : n + "_";
    }
}
