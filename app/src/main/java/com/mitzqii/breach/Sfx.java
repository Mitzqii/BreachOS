package com.mitzqii.breach;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.SoundPool;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Random;

/**
 * Efeitos sonoros sintetizados na hora (nenhum arquivo de áudio no APK).
 * Na primeira execução gera uns WAVs minúsculos no cache e carrega no SoundPool,
 * que é o jeito de tocar som curto com menor atraso no Android.
 */
final class Sfx {
    static final int TAP = 0, KEY = 1, OPEN = 2, CLOSE = 3, BREACH = 4, GRANT = 5, DENY = 6, MENU = 7;
    private static final int COUNT = 8;
    private static final int SR = 22050;
    private static final int VERSION = 1; // mude se alterar a síntese, pra regerar o cache

    private final SoundPool pool;
    private final int[] ids = new int[COUNT];
    private final AudioManager audio;
    private final Random rnd = new Random();
    boolean enabled = true;
    float volume = 0.7f;

    Sfx(Context c) {
        audio = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        AudioAttributes aa = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        pool = new SoundPool.Builder().setMaxStreams(4).setAudioAttributes(aa).build();
        final File dir = new File(c.getCacheDir(), "sfx_v" + VERSION);
        new Thread(() -> {
            //noinspection ResultOfMethodCallIgnored
            dir.mkdirs();
            for (int i = 0; i < COUNT; i++) {
                File f = new File(dir, i + ".wav");
                try {
                    if (!f.exists()) writeWav(f, synth(i));
                    ids[i] = pool.load(f.getPath(), 1);
                } catch (Exception ignored) {}
            }
        }, "breach-sfx").start();
    }

    void play(int s) {
        if (!enabled || volume <= 0f) return;
        // Celular no silencioso/vibrar = launcher calado. Educação de netrunner.
        if (audio != null && audio.getRingerMode() != AudioManager.RINGER_MODE_NORMAL) return;
        int id = ids[s];
        if (id == 0) return;
        float rate = s == KEY || s == TAP ? 0.94f + rnd.nextFloat() * 0.12f : 1f;
        pool.play(id, volume, volume, 1, 0, rate);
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
