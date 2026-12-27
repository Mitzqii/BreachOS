package com.mitzqii.breach;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.SoundPool;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.util.SparseIntArray;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Random;

/**
 * Efeitos sonoros sintetizados na hora (nenhum arquivo de áudio no APK) ou MP3 do usuário.
 * Na primeira execução gera uns WAVs minúsculos no cache e carrega no SoundPool,
 * que é o jeito de tocar som curto com menor atraso no Android.
 */
final class Sfx {
    static final int TAP = 0, KEY = 1, OPEN = 2, CLOSE = 3, BREACH = 4, GRANT = 5, DENY = 6, MENU = 7, SANDEV = 8;
    static final int COUNT = 9;
    static final String[] NAMES = {
            "TOQUE", "TECLA", "ABRIR (lista/gaveta)", "FECHAR", "BREACH", "ACESSO LIBERADO", "ACESSO NEGADO", "MENU",
            "SANDEVISTAN"};
    /** Limite pro arquivo do usuário: o player de efeitos do Android engasga com áudio longo. */
    static final long MAX_BYTES = 1_500_000;
    private static final int SR = 22050;
    private static final int VERSION = 1; // mude se alterar a síntese, pra regerar o cache

    interface Done { void done(boolean ok, String msg); }

    private final Context app;
    private final SharedPreferences prefs;
    private final SoundPool pool;
    private final int[] ids = new int[COUNT];
    private final boolean[] isCustom = new boolean[COUNT];
    private final SparseIntArray idToSlot = new SparseIntArray();
    private final AudioManager audio;
    private final Random rnd = new Random();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final File synthDir, customDir;
    private Done pendingDone;
    private int pendingSlot = -1;
    boolean enabled = true;
    float volume;

    Sfx(Context c, SharedPreferences prefs) {
        app = c.getApplicationContext();
        this.prefs = prefs;
        volume = prefs.getFloat("sfx_vol", 0.7f);
        audio = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        AudioAttributes aa = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        pool = new SoundPool.Builder().setMaxStreams(4).setAudioAttributes(aa).build();
        pool.setOnLoadCompleteListener((sp, sampleId, status) -> {
            final int slot;
            synchronized (idToSlot) { slot = idToSlot.get(sampleId, -1); }
            if (slot < 0) return;
            if (slot == pendingSlot && pendingDone != null) {
                final Done d = pendingDone;
                pendingDone = null;
                pendingSlot = -1;
                if (status == 0) {
                    ui.post(() -> d.done(true, "Som carregado"));
                } else {
                    reset(slot); // formato que o Android não decodifica: volta pro sintetizado
                    ui.post(() -> d.done(false, "O Android não conseguiu tocar esse arquivo. Tente um MP3 curto."));
                }
            }
        });
        synthDir = new File(app.getCacheDir(), "sfx_v" + VERSION);
        customDir = new File(app.getFilesDir(), "sfx_custom");
        new Thread(() -> {
            //noinspection ResultOfMethodCallIgnored
            synthDir.mkdirs();
            for (int i = 0; i < COUNT; i++) loadSlot(i);
        }, "breach-sfx").start();
    }

    private File customFile(int slot) { return new File(customDir, "slot" + slot + ".audio"); }

    /** Carrega o slot: arquivo do usuário se existir, senão o sintetizado. Chamar fora da UI thread. */
    private void loadSlot(int i) {
        try {
            File custom = customFile(i);
            File f;
            isCustom[i] = custom.exists();
            if (isCustom[i]) {
                f = custom;
            } else {
                f = new File(synthDir, i + ".wav");
                if (!f.exists()) writeWav(f, synth(i));
            }
            int old = ids[i];
            int id = pool.load(f.getPath(), 1);
            synchronized (idToSlot) { idToSlot.put(id, i); }
            ids[i] = id;
            if (old != 0) pool.unload(old);
        } catch (Exception ignored) {}
    }

    String customName(int slot) {
        return customFile(slot).exists() ? prefs.getString("sfx_name_" + slot, "arquivo") : null;
    }

    /** Copia o MP3 escolhido pra pasta do app (assim não depende de permissão depois). */
    void setCustom(final int slot, final Uri uri, final Done done) {
        new Thread(() -> {
            String name = "audio";
            long size = -1;
            try (Cursor cur = app.getContentResolver().query(uri,
                    new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE}, null, null, null)) {
                if (cur != null && cur.moveToFirst()) {
                    name = cur.getString(0);
                    if (!cur.isNull(1)) size = cur.getLong(1);
                }
            } catch (Exception ignored) {}
            if (size > MAX_BYTES) {
                ui.post(() -> done.done(false, "Arquivo grande demais (máx ~1,5 MB). Corte o som pra poucos segundos."));
                return;
            }
            //noinspection ResultOfMethodCallIgnored
            customDir.mkdirs();
            File out = customFile(slot);
            long total = 0;
            try (InputStream in = app.getContentResolver().openInputStream(uri);
                 FileOutputStream os = new FileOutputStream(out)) {
                if (in == null) throw new Exception("sem dados");
                byte[] buf = new byte[16384];
                int n;
                while ((n = in.read(buf)) > 0) {
                    total += n;
                    if (total > MAX_BYTES) break;
                    os.write(buf, 0, n);
                }
            } catch (Exception e) {
                //noinspection ResultOfMethodCallIgnored
                out.delete();
                ui.post(() -> done.done(false, "Não deu pra ler o arquivo"));
                return;
            }
            if (total > MAX_BYTES) {
                //noinspection ResultOfMethodCallIgnored
                out.delete();
                ui.post(() -> done.done(false, "Arquivo grande demais (máx ~1,5 MB). Corte o som pra poucos segundos."));
                return;
            }
            prefs.edit().putString("sfx_name_" + slot, name).apply();
            pendingSlot = slot;
            pendingDone = done;
            loadSlot(slot);
        }, "breach-sfx-copy").start();
    }

    void reset(final int slot) {
        //noinspection ResultOfMethodCallIgnored
        customFile(slot).delete();
        prefs.edit().remove("sfx_name_" + slot).apply();
        new Thread(() -> loadSlot(slot), "breach-sfx-reset").start();
    }

    void setVolume(float v) {
        volume = v;
        prefs.edit().putFloat("sfx_vol", v).apply();
    }

    void play(int s) {
        if (!enabled || volume <= 0f) return;
        // Celular no silencioso/vibrar = launcher calado. Educação de netrunner.
        if (audio != null && audio.getRingerMode() != AudioManager.RINGER_MODE_NORMAL) return;
        playNow(s, true);
    }

    /** Toca ignorando silencioso/desligado (botão de teste do SYS.AUDIO). */
    void test(int s) { playNow(s, false); }

    private void playNow(int s, boolean vary) {
        int id = ids[s];
        if (id == 0) return;
        boolean synthSlot = !isCustom[s];
        float rate = vary && synthSlot && (s == KEY || s == TAP) ? 0.94f + rnd.nextFloat() * 0.12f : 1f;
        float v = Math.max(volume, vary ? 0f : 0.5f);
        pool.play(id, v, v, 1, 0, rate);
    }

    void release() { pool.release(); }

    // ───────────────────────── síntese

    private static final int SINE = 0, SQUARE = 1, SAW = 2;

    private static short[] synth(int which) {
        float[] o;
        switch (which) {
            case TAP:
                o = new float[(int) (SR * 0.06f)];
                tone(o, 0f, 0.040f, 2000, 1600, 0.32f, SQUARE, 3f);
                tone(o, 0f, 0.020f, 4000, 4000, 0.12f, SINE, 2f);
                crush(o, 5);
                break;
            case KEY:
                o = new float[(int) (SR * 0.03f)];
                tone(o, 0f, 0.018f, 3200, 2800, 0.22f, SINE, 3f);
                break;
            case OPEN:
                o = new float[(int) (SR * 0.22f)];
                tone(o, 0f, 0.14f, 300, 1500, 0.28f, SQUARE, 1.2f);
                tone(o, 0.12f, 0.07f, 1500, 2400, 0.18f, SINE, 2f);
                crush(o, 5);
                break;
            case CLOSE:
                o = new float[(int) (SR * 0.16f)];
                tone(o, 0f, 0.12f, 1400, 250, 0.28f, SQUARE, 1.5f);
                crush(o, 5);
                break;
            case BREACH: {
                o = new float[(int) (SR * 0.27f)];
                Random r = new Random(2077);
                for (int i = 0; i < 10; i++) {
                    float f = 900 + r.nextFloat() * 1700;
                    tone(o, i * 0.024f, 0.014f, f, f, 0.22f, SQUARE, 1.5f);
                }
                crush(o, 4);
                break;
            }
            case GRANT:
                o = new float[(int) (SR * 0.2f)];
                tone(o, 0f, 0.06f, 1200, 1200, 0.32f, SINE, 1.2f);
                tone(o, 0.065f, 0.10f, 1800, 1800, 0.32f, SINE, 1.5f);
                tone(o, 0.065f, 0.03f, 3600, 3600, 0.08f, SQUARE, 2f);
                break;
            case DENY:
                o = new float[(int) (SR * 0.24f)];
                tone(o, 0f, 0.08f, 170, 150, 0.35f, SAW, 1f);
                tone(o, 0.11f, 0.11f, 170, 130, 0.35f, SAW, 1f);
                crush(o, 4);
                break;
            case SANDEV:
                // "fuuuum": grave descendo + batida de coração
                o = new float[(int) (SR * 1.1f)];
                tone(o, 0f, 0.9f, 900, 70, 0.30f, SAW, 0.8f);
                tone(o, 0f, 0.9f, 1800, 140, 0.10f, SINE, 0.9f);
                tone(o, 0.35f, 0.12f, 60, 45, 0.45f, SINE, 1.5f);
                tone(o, 0.55f, 0.12f, 60, 45, 0.40f, SINE, 1.5f);
                crush(o, 6);
                break;
            default: // MENU
                o = new float[(int) (SR * 0.1f)];
                tone(o, 0f, 0.03f, 900, 900, 0.28f, SQUARE, 1.5f);
                tone(o, 0.035f, 0.045f, 1350, 1350, 0.28f, SQUARE, 1.8f);
                crush(o, 5);
                break;
        }
        short[] s = new short[o.length];
        for (int i = 0; i < o.length; i++) {
            float v = Math.max(-1f, Math.min(1f, o[i]));
            s[i] = (short) (v * 32767);
        }
        return s;
    }

    /** Soma um tom com glissando exponencial f0->f1 e envelope de ataque rápido + queda. */
    private static void tone(float[] o, float start, float dur, float f0, float f1,
                             float amp, int wave, float decay) {
        int s0 = (int) (start * SR);
        int n = (int) (dur * SR);
        int attack = Math.max(1, SR / 500); // 2 ms
        double phase = 0;
        for (int i = 0; i < n && s0 + i < o.length; i++) {
            float x = i / (float) n;
            double f = f0 * Math.pow(f1 / f0, x);
            phase += f / SR;
            double p = phase - Math.floor(phase);
            double w;
            if (wave == SQUARE) w = p < 0.5 ? 0.7 : -0.7;
            else if (wave == SAW) w = 2 * p - 1;
            else w = Math.sin(2 * Math.PI * p);
            float env = (float) Math.pow(1 - x, decay) * Math.min(1f, i / (float) attack);
            o[s0 + i] += (float) (w * amp * env);
        }
    }

    /** Bitcrush: reduz a resolução pra dar aquele chiado digital de terminal velho. */
    private static void crush(float[] o, int bits) {
        float q = (float) (1 << (bits - 1));
        for (int i = 0; i < o.length; i++) o[i] = Math.round(o[i] * q) / q;
    }

    private static void writeWav(File f, short[] pcm) throws Exception {
        int dataLen = pcm.length * 2;
        ByteBuffer b = ByteBuffer.allocate(44 + dataLen).order(ByteOrder.LITTLE_ENDIAN);
        b.put(new byte[]{'R', 'I', 'F', 'F'}).putInt(36 + dataLen)
                .put(new byte[]{'W', 'A', 'V', 'E', 'f', 'm', 't', ' '})
                .putInt(16).putShort((short) 1).putShort((short) 1)
                .putInt(SR).putInt(SR * 2).putShort((short) 2).putShort((short) 16)
                .put(new byte[]{'d', 'a', 't', 'a'}).putInt(dataLen);
        for (short v : pcm) b.putShort(v);
        try (FileOutputStream out = new FileOutputStream(f)) {
            out.write(b.array());
        }
    }
}
