import javafx.scene.media.AudioClip;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Robi's voice: cute robot beeps ("beep-boop babble") that follow what he says.
 * Every line gets its own little melody: one beep per syllable, words have small gaps,
 * "?" goes up at the end, "!" is higher and bouncier. Nothing to download: the sound is
 * made by this class (a tiny .wav in the temp folder, cached per line) and played with JavaFX.
 *
 *   RobiVoice.say("Nailed it!", "happy");
 *
 * Moods: "happy" (higher, bouncy), "no" (lower, going down), "ok" / "talk" / anything else (normal).
 * Volume follows the Sound effects slider and Mute in the settings.
 */
final class RobiVoice {
    private static final int RATE = 22050;
    private static final Map<String, File> CACHE = new HashMap<>();
    private static AudioClip playing;

    private RobiVoice() { }

    /** Robi says a line out loud (stops whatever he was still saying). */
    static void say(String text, String mood) {
        try {
            double vol = GameSettings.get().getEffectiveSfxVolume();
            if (vol <= 0.001 || text == null || text.isBlank()) return;
            String key = (mood == null ? "" : mood) + "|" + text;
            File f = CACHE.get(key);
            if (f == null) {
                f = File.createTempFile("robi_voice_", ".wav");
                f.deleteOnExit();
                writeWav(f, babble(text, mood));
                CACHE.put(key, f);
            }
            if (playing != null) playing.stop();
            playing = new AudioClip(f.toURI().toString());
            playing.setVolume(Math.min(1.0, vol * 0.85));
            playing.play();
        } catch (Throwable e) {
            // sound is a bonus: never let it stop the game
        }
    }

    /** Builds the beeps for one line (16-bit mono samples). */
    static short[] babble(String text, String mood) {
        boolean happy = "happy".equals(mood), sad = "no".equals(mood);
        boolean question = text.trim().endsWith("?"), excited = text.contains("!");
        Random rng = new Random(text.hashCode());
        double base = 760 * (happy ? 1.15 : sad ? 0.82 : 1.0) * (excited ? 1.06 : 1.0);   // a high, cute robot voice

        // syllables: one beep per group of vowels in each word (at most 18 beeps, about 2 seconds)
        java.util.List<double[]> beeps = new java.util.ArrayList<>();                       // {pitch, length s, pause after s}
        String[] words = text.replaceAll("[^A-Za-z0-9' ?!.,]", " ").trim().split("\\s+");
        for (int w = 0; w < words.length && beeps.size() < 18; w++) {
            String word = words[w].toLowerCase();
            int syl = 0; boolean inV = false;
            for (char ch : word.toCharArray()) { boolean v = "aeiouy".indexOf(ch) >= 0; if (v && !inV) syl++; inV = v; }
            syl = Math.max(1, Math.min(3, syl));
            for (int s = 0; s < syl && beeps.size() < 18; s++) {
                char ch = word.isEmpty() ? 'a' : word.charAt(Math.min(word.length() - 1, s * 2));
                double step = ((ch * 7 + s * 3) % 7) / 6.0;                               // the letters decide the melody
                double pitch = base * (0.82 + step * 0.42 + rng.nextGaussian() * 0.03);
                if (happy) pitch *= 1 + 0.08 * ((beeps.size() % 2 == 0) ? 1 : -1);        // bouncy
                if (sad) pitch *= 1 - beeps.size() * 0.025;                                // going down
                boolean last = s == syl - 1;
                double len = 0.065 + rng.nextDouble() * 0.03;
                double gap = last ? (word.endsWith(",") || word.endsWith(".") ? 0.12 : 0.055) : 0.018;
                beeps.add(new double[]{pitch, len, gap});
            }
        }
        if (question && !beeps.isEmpty()) { double[] l = beeps.get(beeps.size() - 1); l[0] *= 1.25; l[1] += 0.05; }   // rising question
        if (excited && !beeps.isEmpty()) { double[] l = beeps.get(beeps.size() - 1); l[0] *= 1.12; }

        double total = 0.02;
        for (double[] b : beeps) total += b[1] + b[2];
        short[] out = new short[(int) (total * RATE) + 1];
        int pos = (int) (0.01 * RATE);
        double phase = 0;
        for (int i = 0; i < beeps.size(); i++) {
            double[] b = beeps.get(i);
            double next = i + 1 < beeps.size() ? beeps.get(i + 1)[0] : b[0];
            int n = (int) (b[1] * RATE);
            for (int k = 0; k < n && pos + k < out.length; k++) {
                double t = k / (double) n;
                double f = b[0] + (next - b[0]) * 0.25 * t * t                                 // glides a little toward the next beep
                        + Math.sin(k / (double) RATE * 2 * Math.PI * 28) * 9;                     // tiny robot wobble
                phase += 2 * Math.PI * f / RATE;
                double tri = 2 / Math.PI * Math.asin(Math.sin(phase));                          // soft triangle
                double sq = Math.signum(Math.sin(phase)) * 0.18;                                // a bit of "chip" buzz
                double env = Math.min(1, t / 0.08) * Math.min(1, (1 - t) / 0.25);               // quick fade in/out (no clicks)
                out[pos + k] = (short) Math.max(-32000, Math.min(32000, (tri * 0.62 + sq + Math.sin(phase * 2) * 0.12) * env * 15000));
            }
            pos += n + (int) (b[2] * RATE);
        }
        return out;
    }

    private static void writeWav(File f, short[] pcm) throws IOException {
        int dataLen = pcm.length * 2;
        byte[] b = new byte[44 + dataLen];
        put(b, 0, "RIFF"); le32(b, 4, 36 + dataLen); put(b, 8, "WAVE");
        put(b, 12, "fmt "); le32(b, 16, 16); le16(b, 20, 1); le16(b, 22, 1); le32(b, 24, RATE); le32(b, 28, RATE * 2); le16(b, 32, 2); le16(b, 34, 16);
        put(b, 36, "data"); le32(b, 40, dataLen);
        for (int i = 0; i < pcm.length; i++) le16(b, 44 + i * 2, pcm[i]);
        try (FileOutputStream o = new FileOutputStream(f)) { o.write(b); }
    }
    private static void put(byte[] b, int at, String s) { for (int i = 0; i < 4; i++) b[at + i] = (byte) s.charAt(i); }
    private static void le16(byte[] b, int at, int v) { b[at] = (byte) v; b[at + 1] = (byte) (v >> 8); }
    private static void le32(byte[] b, int at, int v) { for (int i = 0; i < 4; i++) b[at + i] = (byte) (v >> (8 * i)); }

    /** Makes a sample .wav of a line (to listen to without starting the game). */
    static void sample(String text, String mood, File f) throws IOException { writeWav(f, babble(text, mood)); }
}