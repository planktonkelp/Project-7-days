import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.util.Duration;

import java.net.URL;

/**
 * Background music during the game: plays  src/main/resources/music/musicbg.mp4  over and over.
 * The volume follows the Music slider in the settings (and Mute).
 * If the file is missing or can't be played, the game just runs without music.
 */
final class GameMusic {
    private static final String FILE = "/music/musicbg.mp4";
    private static MediaPlayer player;

    private GameMusic() { }

    static void start() {
        stop();
        try {
            URL url = GameMusic.class.getResource(FILE);
            if (url == null) return;                                     // no music file yet
            player = new MediaPlayer(new Media(url.toExternalForm()));
            player.setCycleCount(MediaPlayer.INDEFINITE);                // loop forever
            player.setOnEndOfMedia(() -> player.seek(Duration.ZERO));
            player.volumeProperty().bind(GameSettings.get().effectiveBgmVolumeBinding());   // Music slider + Mute
            player.setOnError(GameMusic::stop);
            player.play();
        } catch (Throwable e) {
            player = null;                                               // music is a bonus: never stop the game
        }
    }

    static void stop() {
        if (player == null) return;
        try { player.volumeProperty().unbind(); player.stop(); player.dispose(); } catch (Throwable ignored) { }
        player = null;
    }

    static void pause() { if (player != null) player.pause(); }
    static void resume() { if (player != null) player.play(); }
}