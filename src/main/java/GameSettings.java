import javafx.beans.binding.Bindings;
import javafx.beans.binding.DoubleBinding;
import javafx.beans.property.*;
import javafx.scene.Node;
import javafx.scene.effect.ColorAdjust;

import java.util.prefs.Preferences;

/**
 * All player settings in one place. They start at the defaults every time the game opens (changes last until it is closed).
 *
 * Use it anywhere in your game:
 *   GameSettings s = GameSettings.get();
 *   s.getEffectiveSfxVolume()   -> 0.0 to 1.0 (already 0 when muted)
 *   s.getEffectiveBgmVolume()   -> 0.0 to 1.0 (already 0 when muted)
 *   s.applyBrightness(rootNode) -> makes a scene follow the brightness slider
 *   s.getLanguage()             -> ENGLISH or TAGALOG
 */
public final class GameSettings {

    public enum Language { ENGLISH, TAGALOG }

    // Default values (used on first launch and by "Reset to Default")
    public static final double DEFAULT_BRIGHTNESS = 50;   // 0..100, 50 = normal
    public static final double DEFAULT_SFX_VOLUME = 40;   // 0..100
    public static final double DEFAULT_BGM_VOLUME = 25;   // 0..100
    public static final boolean DEFAULT_MUTED = false;
    public static final Language DEFAULT_LANGUAGE = Language.ENGLISH;

    private static final GameSettings INSTANCE = new GameSettings();
    public static GameSettings get() { return INSTANCE; }

    private final Preferences prefs = Preferences.userRoot().node("project7days/settings");

    private final DoubleProperty brightness = new SimpleDoubleProperty();
    private final BooleanProperty muted = new SimpleBooleanProperty();
    private final DoubleProperty sfxVolume = new SimpleDoubleProperty();
    private final DoubleProperty bgmVolume = new SimpleDoubleProperty();
    private final ObjectProperty<Language> language = new SimpleObjectProperty<>();

    private final DoubleBinding effectiveSfx;
    private final DoubleBinding effectiveBgm;

    private GameSettings() {
        // Every time the game opens, the settings start at their defaults (music 25, sound effects 40, ...).
        // Changes saved in Settings last only until the game is closed: nothing is written to the computer.
        resetToDefaults();
        try { prefs.clear(); } catch (Exception ignored) { }              // forget anything an older version saved

        effectiveSfx = Bindings.createDoubleBinding(
                () -> muted.get() ? 0.0 : sfxVolume.get() / 100.0, muted, sfxVolume);
        effectiveBgm = Bindings.createDoubleBinding(
                () -> muted.get() ? 0.0 : bgmVolume.get() / 100.0, muted, bgmVolume);
    }

    /** Puts every setting back to its default value. */
    public void resetToDefaults() {
        brightness.set(DEFAULT_BRIGHTNESS);
        muted.set(DEFAULT_MUTED);
        sfxVolume.set(DEFAULT_SFX_VOLUME);
        bgmVolume.set(DEFAULT_BGM_VOLUME);
        language.set(DEFAULT_LANGUAGE);
    }

    /**
     * Makes a node (usually your scene's root) follow the brightness setting live.
     * Note: this replaces any effect already set on that node.
     */
    public void applyBrightness(Node node) {
        ColorAdjust adjust = new ColorAdjust();
        // slider 0..100 -> brightness -0.5..+0.5
        adjust.brightnessProperty().bind(brightness.subtract(50).divide(100.0));
        node.setEffect(adjust);
    }

    // ---- properties (for binding) ----
    public DoubleProperty brightnessProperty() { return brightness; }
    public BooleanProperty mutedProperty() { return muted; }
    public DoubleProperty sfxVolumeProperty() { return sfxVolume; }
    public DoubleProperty bgmVolumeProperty() { return bgmVolume; }
    public ObjectProperty<Language> languageProperty() { return language; }

    /** 0.0..1.0, already 0 when muted. Bind a MediaPlayer's volume to this for background music. */
    public DoubleBinding effectiveBgmVolumeBinding() { return effectiveBgm; }
    /** 0.0..1.0, already 0 when muted. */
    public DoubleBinding effectiveSfxVolumeBinding() { return effectiveSfx; }

    // ---- plain setters (the in-game Settings window's Save button) ----
    public void setBrightness(double v) { brightness.set(v); }
    public void setMuted(boolean v) { muted.set(v); }
    public void setSfxVolume(double v) { sfxVolume.set(v); }
    public void setBgmVolume(double v) { bgmVolume.set(v); }
    public void setLanguage(Language v) { language.set(v); }

    // ---- plain getters ----
    public double getBrightness() { return brightness.get(); }
    public boolean isMuted() { return muted.get(); }
    public double getSfxVolume() { return sfxVolume.get(); }
    public double getBgmVolume() { return bgmVolume.get(); }
    public Language getLanguage() { return language.get(); }
    public double getEffectiveSfxVolume() { return effectiveSfx.get(); }
    public double getEffectiveBgmVolume() { return effectiveBgm.get(); }
}