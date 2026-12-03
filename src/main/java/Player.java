import java.util.*;
public class Player {
    private int health = 100; private int survivalPoints = 0; private int risksIgnored = 0; private String currentRoom = "Living Room";
    private final Set<String> tools = new LinkedHashSet<>(); private final Map<Hazard, Integer> completed = new EnumMap<>(Hazard.class);
    public int getHealth() { return health; } public int getSurvivalPoints() { return survivalPoints; } public int getRisksIgnored() { return risksIgnored; }
    public String getCurrentRoom() { return currentRoom; } public int getCompleted(Hazard h) { return completed.getOrDefault(h, 0); }
    public void addPoints(int p) { survivalPoints += p; } public void fixRisk(Hazard h) { completed.merge(h, 1, Integer::sum); }
    public void loseHealth(int n) { health = Math.max(0, health - n); }
    /** Charging station: Robi gets health back (never above 100). */
    public void heal(int n) { health = Math.min(100, health + n); } public void addRiskIgnored() { risksIgnored++; }
    public void moveTo(String room) { currentRoom = room; } public void addTool(String t) { tools.add(t); } public boolean hasTool(String t) { return tools.contains(t); } public void removeTool(String t) { tools.remove(t); }
    // ---- inventory limit + the toolbox in the Garage ----
    public static final int MAX_TOOLS = 3;                            // Robi can only hold 3 tools at once
    private final Set<String> toolbox = new LinkedHashSet<>();        // tools Robi left in the toolbox
    public List<String> getTools() { return new ArrayList<>(tools); }
    public List<String> getToolbox() { return new ArrayList<>(toolbox); }
    public boolean inventoryFull() { return tools.size() >= MAX_TOOLS; }
    public boolean inToolbox(String t) { return toolbox.contains(t); }
    /** Gone from Robi's hands and from the toolbox. */
    public void discardTool(String t) { tools.remove(t); toolbox.remove(t); }
    /** Inventory -> toolbox. */
    public void storeTool(String t) { if (tools.remove(t)) toolbox.add(t); }
    /** Toolbox -> inventory (only if there is room). */
    public boolean takeTool(String t) { if (!toolbox.contains(t) || inventoryFull()) return false; toolbox.remove(t); tools.add(t); return true; }
}