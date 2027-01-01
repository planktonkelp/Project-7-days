import java.io.BufferedInputStream;
import java.io.InputStream;
import java.net.URL;
import java.util.Locale;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.util.Duration;

/**
 * Robi's voice + optional background music. Clips live in src/main/resources/audio.
 * WAV clips use plain Java sound; MP3 music uses JavaFX MediaPlayer (javafx-media).
 *
 * Follows the launch-screen settings:
 *   - Mute            -> silences everything
 *   - Sound Effects   -> volume of Robi's voice
 *   - Music (BGM)     -> volume of music started with Sound.playMusic(...)
 */
final class Sound {
    private Sound() { }
    private static Clip last;
    private static Clip music;
    private static MediaPlayer mediaMusic;

    static {
        // When the BGM slider or Mute changes, update the music volume right away.
        GameSettings.get().effectiveBgmVolumeBinding().addListener((o, a, b) -> {
            if (music != null) setVolume(music, b.doubleValue());
        });
    }

    static void voice(String name) {
        double vol = GameSettings.get().getEffectiveSfxVolume();   // 0 when muted
        if (vol <= 0 || name == null) return;
        try {
            InputStream in = Sound.class.getResourceAsStream("/audio/robi_" + name + ".wav");
            if (in == null) return;
            AudioInputStream ais = AudioSystem.getAudioInputStream(new BufferedInputStream(in));
            if (last != null && last.isRunning()) last.stop();          // Robi only says one thing at a time
            final Clip c = AudioSystem.getClip();
            c.open(ais);
            setVolume(c, vol);
            c.addLineListener(e -> { if (e.getType() == javax.sound.sampled.LineEvent.Type.STOP) c.close(); });
            last = c;
            c.start();
        } catch (Throwable t) { /* no audio device - ignore */ }
    }

    /**
     * Loops background music from src/main/resources/audio/<fileName>, e.g. Sound.playMusic("menu_theme.mp3").
     * Its volume follows the Music (BGM) slider and Mute.
     */
    static void playMusic(String fileName) {
        stopMusic();
        if (fileName == null) return;
        try {
            if (fileName.toLowerCase(Locale.ROOT).endsWith(".mp3")) {
                URL url = Sound.class.getResource("/audio/" + fileName);
                if (url == null) return;
                MediaPlayer mp = new MediaPlayer(new Media(url.toExternalForm()));
                mp.setCycleCount(MediaPlayer.INDEFINITE);
                mp.setOnEndOfMedia(() -> mp.seek(Duration.ZERO));
                mp.volumeProperty().bind(GameSettings.get().effectiveBgmVolumeBinding());
                mp.setOnError(() -> {
                    if (mediaMusic == mp) stopMusic();
                });
                mediaMusic = mp;
                mp.play();
                return;
            }
            InputStream in = Sound.class.getResourceAsStream("/audio/" + fileName);
            if (in == null) return;
            AudioInputStream ais = AudioSystem.getAudioInputStream(new BufferedInputStream(in));
            music = AudioSystem.getClip();
            music.open(ais);
            setVolume(music, GameSettings.get().getEffectiveBgmVolume());
            music.loop(Clip.LOOP_CONTINUOUSLY);
        } catch (Throwable t) { /* no audio device - ignore */ }
    }

    static void stopMusic() {
        if (music != null) { music.stop(); music.close(); music = null; }
        if (mediaMusic != null) {
            try {
                mediaMusic.volumeProperty().unbind();
                mediaMusic.stop();
                mediaMusic.dispose();
            } catch (Throwable ignored) { }
            mediaMusic = null;
        }
    }

    /** Same behaviour as before (mute on/off), but now it also updates the saved setting. */
    static boolean toggleMute() {
        GameSettings s = GameSettings.get();
        s.mutedProperty().set(!s.isMuted());
        if (s.isMuted() && last != null && last.isRunning()) last.stop();
        return s.isMuted();
    }

    /** volume 0.0 .. 1.0 */
    private static void setVolume(Clip c, double volume) {
        try {
            if (c.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl gain = (FloatControl) c.getControl(FloatControl.Type.MASTER_GAIN);
                float dB = volume <= 0.0001 ? gain.getMinimum() : (float) (20.0 * Math.log10(volume));
                gain.setValue(Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), dB)));
            }
        } catch (Throwable ignored) { }
    }
}