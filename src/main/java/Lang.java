import javafx.beans.binding.Bindings;
import javafx.beans.binding.StringBinding;

import java.util.HashMap;
import java.util.Map;

/**
 * English / Tagalog text.
 *   Lang.tr("play")    -> "PLAY" or "MAGLARO" (current language)
 *   Lang.bind("play")  -> updates by itself when the language changes,
 *                         e.g. label.textProperty().bind(Lang.bind("play"));
 *
 * Add your own game's text with Lang.add("key", "English", "Tagalog").
 * In-game text is listed in GameText.java, using the English sentence itself as the key.
 */
public final class Lang {

    private static final Map<String, String[]> TEXT = new HashMap<>();

    static {
        add("play", "PLAY", "MAGLARO");
        add("settings", "SETTINGS", "MGA SETTING");
        add("brightness", "Brightness", "Liwanag");
        add("mute", "Mute All Sound", "I-mute Lahat ng Tunog");
        add("sfx", "Sound Effects (SFX)", "Mga Tunog (SFX)");
        add("bgm", "Music (BGM)", "Musika (BGM)");
        add("language", "Language", "Wika");
        add("english", "English", "English");
        add("tagalog", "Tagalog", "Tagalog");
        add("controls", "Controls", "Mga Kontrol");
        add("reset", "Reset to Default", "Ibalik sa Default");
        add("reset_done", "Settings reset to default", "Naibalik na sa default");
        add("back", "Back", "Bumalik");
        add("on", "ON", "ON");
        add("off", "OFF", "OFF");
        // controls screen
        add("ctl_move", "Move", "Gumalaw");
        add("ctl_act", "Open/close door, pick up tool", "Buksan/isara ang pinto, kunin ang gamit");
        add("ctl_select", "Select a task", "Pumili ng task");
        add("ctl_task", "Do the selected task", "Gawin ang napiling task");
        add("ctl_scroll", "Scroll", "Mag-scroll");
        add("ctl_settings", "Settings (in game)", "Mga Setting (habang naglalaro)");

        GameText.load();   // all in-game text (GameText.java)
    }

    private Lang() { }

    public static void add(String key, String english, String tagalog) {
        TEXT.put(key, new String[]{english, tagalog});
    }

    public static String tr(String key) {
        String[] v = TEXT.get(key);
        if (v == null) return key;
        return GameSettings.get().getLanguage() == GameSettings.Language.TAGALOG ? v[1] : v[0];
    }

    /** true when the player picked Tagalog. */
    public static boolean isTagalog() {
        return GameSettings.get().getLanguage() == GameSettings.Language.TAGALOG;
    }

    /** Translates an English template, then fills in the values: Lang.f("Picked up: %s", item). */
    public static String f(String englishTemplate, Object... args) {
        return String.format(tr(englishTemplate), args);
    }

    /** Translates every string in an array (used for dialog buttons). */
    public static String[] all(String[] english) {
        String[] out = new String[english.length];
        for (int i = 0; i < english.length; i++) out[i] = tr(english[i]);
        return out;
    }

    public static StringBinding bind(String key) {
        return Bindings.createStringBinding(() -> tr(key), GameSettings.get().languageProperty());
    }
}