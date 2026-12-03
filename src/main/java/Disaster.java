import java.util.List;

/** INHERITANCE + POLYMORPHISM: each subclass overrides checkSurvival(). */
public abstract class Disaster {
    protected final String name;
    protected final int dangerLevel;

    protected Disaster(String name, int dangerLevel) {
        this.name = name;
        this.dangerLevel = dangerLevel;
    }
    public String getName() { return name; }
    public int getDangerLevel() { return dangerLevel; }
    public abstract boolean checkSurvival(Player p);
}

class FlashFlood extends Disaster {
    FlashFlood() { super("Flash Flood", 0); }
    @Override public boolean checkSurvival(Player p) { return p.getCompleted(Hazard.FLASH_FLOOD) >= 3; }
}

class StrongWinds extends Disaster {
    StrongWinds() { super("Strong Winds", 0); }
    @Override public boolean checkSurvival(Player p) { return p.getCompleted(Hazard.STRONG_WINDS) >= 2; }
}

/** Main disaster. Flash floods and strong winds come with it. */
class Typhoon extends Disaster {
    private final List<Disaster> secondary = java.util.Arrays.asList(new FlashFlood(), new StrongWinds());

    Typhoon() { super("Typhoon", 1200); }   // <- change this number to balance difficulty

    @Override public boolean checkSurvival(Player p) {
        if (p.getHealth() <= 0 || p.getSurvivalPoints() < dangerLevel) return false;
        for (Disaster d : secondary) if (!d.checkSurvival(p)) return false;
        return true;
    }

    public String report(Player p) {
        return Lang.f("Survival Points: %d / %d\nHealth: %d\nRisks ignored: %d\nFlood tasks done: %d (need 3)\nWind tasks done: %d (need 2)\n",
                p.getSurvivalPoints(), dangerLevel, p.getHealth(), p.getRisksIgnored(),
                p.getCompleted(Hazard.FLASH_FLOOD), p.getCompleted(Hazard.STRONG_WINDS));
    }
}