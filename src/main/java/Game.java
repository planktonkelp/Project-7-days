import java.util.*;

/** Holds the rules: 7 days, 3 minutes per day, task generation, scoring. */
public class Game {
    public static final int DAYS = 7;
    public static final int DAY_SECONDS = 180;

    private final Player player = new Player();
    private final House house = new House();
    private final Typhoon disaster = new Typhoon();
    private final Random rng = new Random();
    private int day = 0;
    private int secondsLeft = 0;
    private List<Task> tasks = new ArrayList<>();
    private final Set<String> fixed = new HashSet<>();      // hazard tasks finished on any day: they stay fixed
    private final Set<Integer> outageDays = new HashSet<>();     // 3 of the 7 days have a power outage
    {
        List<Integer> d = new ArrayList<>(); for (int i = 2; i <= DAYS; i++) d.add(i);
        Collections.shuffle(d, rng);
        outageDays.addAll(d.subList(0, 3));
    }

    static final String KIT = "Prepare survival kit (food, water, first aid)", EXIT = "Put survival kit near the exit";
    static final String FLASHLIGHT = "Find a flashlight", CIRCUIT = "Fix the circuit breaker";
    static final String BATTERIES = "Find the batteries";                // later outages: the flashlight is already in the Garage
    /** The name of today's "light" task: find the flashlight (first outage) or just the batteries (later). */
    String lightTask() { return flashlightInGarage ? BATTERIES : FLASHLIGHT; }
    static boolean isLightTask(String n) { return FLASHLIGHT.equals(n) || BATTERIES.equals(n); }

    /** Is the power out right now? (outage day, and the breaker is not fixed yet) */
    public boolean isPowerOut() {
        for (Task t : tasks) if (t.getName().equals(CIRCUIT)) return !t.isDone();
        return false;
    }
    public boolean isOutageDay() { return outageDays.contains(day); }
    /** After the first power outage the flashlight stays in the Garage: later outages only need new batteries. */
    public boolean flashlightInGarage = false;
    /** After the survival kit is packed, "put it near the exit" becomes a task right away. */
    /** Survival kit progress: 0 = start in the Kitchen, 1 = kitchen part packed, go to the closet in the Bedroom. */
    int kitStage = 0;
    /** Tools that were used up (bag left at the exit, jugs left on the counter, batteries put in the flashlight): they don't come back. */
    final java.util.Set<String> usedUp = new java.util.HashSet<>();
    final List<Integer> kitPacked = new ArrayList<>();               // what is already in the bag (item numbers)

    public void unlockKitExit() {
        if (fixed.contains(EXIT)) return;
        for (Task t : tasks) if (t.getName().equals(EXIT)) return;
        tasks.add(h(EXIT, Hazard.TYPHOON, "Entrance", 1, 4, 40));
    }

    /** A finished hazard task stays done for the rest of the game (its fixed look stays in the house). */
    public void markFixed(String task) { fixed.add(task); }
    public boolean isFixed(String task) { return fixed.contains(task); }

    public Player getPlayer() { return player; }
    public House getHouse() { return house; }
    public Typhoon getDisaster() { return disaster; }
    public int getDay() { return day; }
    public int getSecondsLeft() { return secondsLeft; }
    public List<Task> getTasks() { return tasks; }
    public boolean isLastDay() { return day >= DAYS; }

    static final int TASKS_PER_DAY = 7;

    // ===================== SCORING + ROBI'S HEALTH =====================
    // RED = must do (or else you'll be in danger), ORANGE = helps you survive, everything else = normal.
    static final java.util.Set<String> RED = new java.util.HashSet<>(Arrays.asList(
            "Patch ceiling damage", "Reinforce the doors", "Reinforce windows with plywood",
            "Prepare survival kit (food, water, first aid)", "Restock the first aid kit", "Fill water jugs with clean water",
            "Bring the dog inside", "Turn off the LPG tank valve", "Elevate the electric panel", "Build a sandbag barrier",
            "Fix the circuit breaker"));
    static final java.util.Set<String> ORANGE = new java.util.HashSet<>(Arrays.asList(
            "Clear gutters and drains", "Turn on the radio for advisories", "Store documents in waterproof container",
            "Charge phones and power banks", "Stock canned food and biscuits", "Park the car in the garage",
            "Move hazardous materials higher", "Disconnect electrical appliances", "Identify evacuation routes",
            "Remove large tree", "Weigh down the roof with old tires", "Find a flashlight", "Find the batteries"));
    static final int NORMAL = 1, IMPORTANT = 2, MUST = 3;
    /** 3 = red (must do), 2 = orange (important), 1 = normal. */
    static int tier(String task) { return RED.contains(task) ? MUST : ORANGE.contains(task) ? IMPORTANT : NORMAL; }
    /** Points for finishing a task, by tier (index = tier). */
    static final int[] DONE_POINTS = {0, 5, 10, 20};
    /** Points lost for each task still not done when the day ends. */
    static final int[] MISS_POINTS = {0, 5, 20, 60};
    /** Robi's health lost for each task still not done when the day ends.
     *  Robi has 100 health, so 4 missed red tasks (4 x 25) = game over. Orange ones hurt less (5 each),
     *  normal ones only cost points. An unfinished task stays on the list, so leaving it again the next day hurts again. */
    static final int[] MISS_HEALTH = {0, 0, 5, 25};

    // what happened on the day that just ended (for the "Day N finished!" card) + totals for the end of the game
    int dayStartPoints = 0, lastEarned = 0, lastLostPoints = 0, lastLostHealth = 0;
    final int[] lastMissedBy = new int[4], missedTotal = new int[4];

    public void startNextDay() {
        day++;
        dayStartPoints = player.getSurvivalPoints();
        secondsLeft = DAY_SECONDS;
        List<Task> next = new ArrayList<>();
        if (tasks != null) for (Task t : tasks) if (!t.isDone()) next.add(t);       // unfinished tasks stay on the mission list
        java.util.Set<String> have = new java.util.HashSet<>();
        for (Task t : next) have.add(t.getName());
        if (isOutageDay()) {                                  // power outage: it gets dark, find batteries + the flashlight, fix the breaker
            usedUp.remove("batteries");                       // new batteries are lying around somewhere
            player.discardTool("flashlight");                 // the old batteries died: the flashlight has to be fixed again
            fixed.remove(FLASHLIGHT); fixed.remove(BATTERIES); fixed.remove(CIRCUIT);
            if (!have.contains(FLASHLIGHT) && !have.contains(BATTERIES))
                next.add(0, h(lightTask(), Hazard.TYPHOON, flashlightInGarage ? "Garage" : "Entrance", 1, 3, 40, "batteries"));
            if (!have.contains(CIRCUIT)) next.add(1, h(CIRCUIT, Hazard.TYPHOON, "Garage", 2, 5, 60, "flashlight"));
        }
        List<Task> pool = createPool(day);
        pool.removeIf(t -> t instanceof HazardTask && fixed.contains(t.getName()));   // already fixed on an earlier day
        pool.removeIf(t -> have.contains(t.getName()));                              // already on the list
        if (!fixed.contains(KIT)) pool.removeIf(t -> t.getName().equals(EXIT));      // the kit must be packed first
        List<Task> easy = new ArrayList<>(pool), hard = new ArrayList<>();
        easy.removeIf(t -> t.getDifficulty() > 2 + day / 2);   // harder tasks appear later...
        for (Task t : pool) if (!easy.contains(t)) hard.add(t);
        Collections.shuffle(easy, rng); Collections.shuffle(hard, rng);
        easy.addAll(hard);                                     // ...unless there are not enough easy ones left
        for (Task t : easy) { if (next.size() >= TASKS_PER_DAY) break; next.add(t); }
        tasks = next;
    }

    /** @return true when time ran out. */
    public boolean tick() { return --secondsLeft <= 0; }

    /** Applies end-of-day penalties and returns a summary. */
    /** Critical tasks left undone on the day that just ended (for the "Day N finished!" card). */
    public int lastMissed = 0;
    /** Every task that appeared during the game (in order) -> was it done? (for the tablet at the end) */
    final java.util.LinkedHashMap<String, Boolean> history = new java.util.LinkedHashMap<>();
    public void endDay() {
        for (Task t : tasks) history.merge(t.getName(), t.isDone(), (a, b) -> a || b);
        lastEarned = player.getSurvivalPoints() - dayStartPoints;
        java.util.Arrays.fill(lastMissedBy, 0);
        lastLostPoints = 0; lastLostHealth = 0;
        for (Task t : tasks) {
            if (t.isDone()) continue;
            int k = tier(t.getName());
            lastMissedBy[k]++; missedTotal[k]++;
            lastLostPoints += MISS_POINTS[k]; lastLostHealth += MISS_HEALTH[k];
            if (k >= IMPORTANT) player.addRiskIgnored();
        }
        player.addPoints(-lastLostPoints);
        player.loseHealth(lastLostHealth);
        lastMissed = lastMissedBy[MUST];
    }

    private HazardTask h(String n, Hazard hz, String loc, int d, int i, int time, String... tools) {
        return new HazardTask(n, hz, loc, d, i, Math.max(20, time - day * 4), tools);
    }

    private List<Task> createPool(int day) {
        List<Task> p = new ArrayList<>();
        String[] carp = {"hammer", "nails", "plywood"};
        // ---- TYPHOON ----
        p.add(h("Bring outdoor items indoors", Hazard.TYPHOON, "Front Yard", 1, 3, 60));
        p.add(h("Patch ceiling damage", Hazard.TYPHOON, "Roof", 3, 4, 90, carp));
        p.add(h("Reinforce the doors", Hazard.TYPHOON, "Entrance", 3, 5, 90, carp));
        p.add(h("Reinforce windows with plywood", Hazard.TYPHOON, "Hallway", 3, 5, 90, carp));
        p.add(h("Clear gutters and drains", Hazard.TYPHOON, "Front Yard", 2, 3, 60, "garbage bag"));
        p.add(h("Turn on the radio for advisories", Hazard.TYPHOON, "Living Room", 1, 3, 30));
        p.add(h("Prepare survival kit (food, water, first aid)", Hazard.TYPHOON, "Kitchen", 2, 5, 80, "bag"));
        p.add(h("Put survival kit near the exit", Hazard.TYPHOON, "Entrance", 1, 4, 40));   // only after the kit is packed
        p.add(h("Store documents in waterproof container", Hazard.TYPHOON, "Bedroom", 2, 4, 60));
        p.add(h("Seal clothes and blankets in plastic", Hazard.TYPHOON, "Attic", 1, 2, 50));
        p.add(h("Charge phones and power banks", Hazard.TYPHOON, "Study", 1, 4, 40));
        p.add(h("Write emergency contacts on the notice board", Hazard.TYPHOON, "Study", 1, 3, 40));
        p.add(h("Restock the first aid kit", Hazard.TYPHOON, "Bathroom", 2, 4, 60, "first aid kit"));
        p.add(h("Stock canned food and biscuits", Hazard.TYPHOON, "Dining Room", 1, 4, 50));
        p.add(h("Park the car in the garage", Hazard.TYPHOON, "Driveway", 1, 3, 50));
        p.add(h("Fill water jugs with clean water", Hazard.TYPHOON, "Kitchen", 2, 4, 60, "water jugs"));
        p.add(h("Bring the dog inside", Hazard.TYPHOON, "Backyard", 1, 3, 40));
        p.add(h("Turn off the LPG tank valve", Hazard.TYPHOON, "Backyard", 1, 4, 40));
        // ---- FLASH FLOOD ----
        p.add(h("Elevate the electric panel", Hazard.FLASH_FLOOD, "Entrance", 4, 4, 90, "toolkit"));
        p.add(h("Build a sandbag barrier", Hazard.FLASH_FLOOD, "Front Yard", 4, 4, 100, "sandbags"));
        p.add(h("Install check valves on drains", Hazard.FLASH_FLOOD, "Bathroom", 4, 3, 100, "check valves", "toolkit"));
        p.add(h("Move valuables and furniture upstairs", Hazard.FLASH_FLOOD, "Living Room", 3, 3, 80));
        p.add(h("Move hazardous materials higher", Hazard.FLASH_FLOOD, "Garage", 2, 3, 60));
        p.add(h("Disconnect electrical appliances", Hazard.FLASH_FLOOD, "Kitchen", 1, 4, 40));
        p.add(h("Identify evacuation routes", Hazard.FLASH_FLOOD, "Hallway", 2, 3, 50));
        p.add(h("Dig a drainage ditch", Hazard.FLASH_FLOOD, "Backyard", 3, 3, 100, "shovel", "gloves"));
        // ---- STRONG WINDS ----
        p.add(h("Prune tree branches", Hazard.STRONG_WINDS, "Front Yard", 3, 2, 70, "loppers"));
        p.add(h("Remove large tree", Hazard.STRONG_WINDS, "Front Yard", 5, 3, 120, "chainsaw"));
        p.add(h("Weigh down the roof with old tires", Hazard.STRONG_WINDS, "Roof", 4, 4, 100));
        p.add(h("Secure outdoor items with rope", Hazard.STRONG_WINDS, "Front Yard", 2, 3, 60, "rope"));
        p.add(h("Tie down trash bin lids", Hazard.STRONG_WINDS, "Front Yard", 1, 2, 40, "rope"));
        p.add(h("Pick up neighborhood debris", Hazard.STRONG_WINDS, "Front Yard", 2, 2, 60, "garbage bag", "gloves"));
        p.add(h("Take down the laundry", Hazard.STRONG_WINDS, "Front Yard", 1, 2, 40));
        p.add(h("Repair the loose fence", Hazard.STRONG_WINDS, "Backyard", 3, 3, 90, carp));
        return p;
    }
}