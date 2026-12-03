import java.awt.Color;

/** The kind of danger a task protects against. */
public enum Hazard {
    TYPHOON("Typhoon", new Color(70, 110, 190)),
    FLASH_FLOOD("Flash Flood", new Color(40, 150, 170)),
    STRONG_WINDS("Strong Winds", new Color(150, 110, 60));

    private final String label;
    private final Color color;

    Hazard(String label, Color color) { this.label = label; this.color = color; }
    public String getLabel() { return Lang.tr(label); }
    public Color getColor() { return color; }
}