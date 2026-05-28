package client;

import javax.sound.sampled.*;

/** Effets sonores générés en interne (sans fichier externe). */
public class SoundManager {

    /** Bip court (compte à rebours). freq=600 Hz */
    public static void beep() { tone(700, 120, 0.4); }

    /** Son "GO" plus aigu et long. */
    public static void go()   { tone(1100, 350, 0.6); }

    /** Son de victoire (arpège). */
    public static void win() {
        new Thread(() -> {
            tone(800, 150, 0.5);
            tone(1000, 150, 0.5);
            tone(1300, 300, 0.6);
        }, "snd-win").start();
    }

    /** Son de défaite. */
    public static void lose() {
        new Thread(() -> {
            tone(500, 200, 0.4);
            tone(350, 400, 0.4);
        }, "snd-lose").start();
    }

    private static void tone(double freqHz, int durationMs, double volume) {
        try {
            float sampleRate = 44100f;
            int samples = (int) (durationMs * sampleRate / 1000.0);
            byte[] buf = new byte[samples * 2];
            for (int i = 0; i < samples; i++) {
                double angle = 2.0 * Math.PI * i * freqHz / sampleRate;
                // Enveloppe simple pour éviter les clics
                double env = 1.0;
                int attack = (int) (sampleRate * 0.005);
                int release = (int) (sampleRate * 0.02);
                if (i < attack) env = i / (double) attack;
                else if (i > samples - release) env = (samples - i) / (double) release;
                short v = (short) (Math.sin(angle) * 32767 * volume * env);
                buf[i * 2] = (byte) (v & 0xff);
                buf[i * 2 + 1] = (byte) ((v >> 8) & 0xff);
            }
            AudioFormat fmt = new AudioFormat(sampleRate, 16, 1, true, false);
            SourceDataLine line = AudioSystem.getSourceDataLine(fmt);
            line.open(fmt);
            line.start();
            line.write(buf, 0, buf.length);
            line.drain();
            line.close();
        } catch (LineUnavailableException ignored) {}
    }
}
