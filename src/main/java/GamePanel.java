import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntConsumer;
import javafx.scene.image.Image;

/**
 * Top-down house view. Two floors joined by stairs, rooms joined by doorways and hallways.
 * You only see the room you are in plus rooms that are open to it; a private room (one door, e.g. the
 * Bathroom) zooms in and shows only itself.
 */
public class GamePanel {
    static final int W = 960, H = 540, T = Floorplan.T;
    static final int PY = 58;                                        // panels open below the health bar
    static final double SPEED = 3.4, PW = 11, PH = 12, SH = 62;      // walk speed, half-width/height of the feet box, sprite height

    static final String[] ITEMS = {"bag", "hammer", "nails", "plywood", "toolkit", "sandbags", "loppers",
            "chainsaw", "old tires", "rope", "check valves", "garbage bag", "gloves", "shovel", "flashlight",
            "batteries", "first aid kit", "water jugs"};
    static final String[] BUMP = {"Ouch!", "Bonk!", "Oops, a wall!", "Can't go through!", "Whoa!", "Ow, my antenna!", "Walls are hard...", "Beep! Obstacle!", "Not this way!", "My sensors missed that one!"};
    static final String[] BUMP_THING = {"Oof, sorry!", "Excuse me!", "Whoops, furniture!", "I'll go around...", "That's in the way!", "Bump! My bad.", "Careful, Robi!"};
    /** Friendly names for furniture Robi bumps into. */
    static final Map<String, String> THING_NAMES = new HashMap<>();
    static {
        String[][] n = {{"sofa", "sofa"}, {"couch", "sofa"}, {"bed", "bed"}, {"table", "table"}, {"diningtable", "table"}, {"desk", "desk"}, {"fridge", "fridge"},
                {"stove", "stove"}, {"tv", "TV"}, {"shelf", "shelf"}, {"bookshelf", "shelf"}, {"wardrobe", "closet"}, {"closet", "closet"}, {"toilet", "toilet"},
                {"bathtub", "bathtub"}, {"tub", "bathtub"}, {"sink", "sink"}, {"washer", "washing machine"}, {"car", "car"}, {"armchair", "armchair"}, {"plant", "plant"},
                {"toolbox", "toolbox"}, {"cabinet", "cabinet"}, {"counter", "counter"}, {"tree", "tree"}, {"doghouse", "doghouse"}, {"garden", "flowers"},
                {"dtable", "table"}, {"island", "counter"}, {"coffee", "coffee table"}, {"nightstand", "nightstand"}, {"sideboard", "cabinet"}, {"bench", "bench"},
                {"bike", "bike"}, {"grill", "grill"}, {"crate", "crate"}, {"hamper", "laundry basket"}, {"cart", "cart"}, {"lamp", "lamp"}, {"coat", "coat rack"},
                {"mailbox", "mailbox"}, {"palm", "palm tree"}, {"bush", "bush"}, {"umbrella", "umbrella"}, {"pantry", "pantry"}, {"drivecar", "car"},
                {"chair", "chair"}, {"bin", "trash bin"}, {"trunk", "trunk"}, {"fan", "fan"}};
        for (String[] a : n) THING_NAMES.put(a[0], a[1]);
    }
    static final String[] DONE_LINES = {"Yay, task done!", "Nailed it!", "One less thing to worry about!", "Easy peasy!", "Beep boop, task complete!",
            "That's how it's done!", "The house is getting safer!", "Woohoo!", "Robi to the rescue!", "Another one down!"};
    static final String[] IDLE_LINES = {"What should I do next?", "Let me check the task list...", "Hmm... thinking...", "Tap tap... still here!", "Battery at 87%. Let's go!", "Is it lunch time? Oh wait, I'm a robot."};
    static final String[] DARK_LINES = {"It's so dark in here...", "Where are those batteries?", "I can't see a thing!", "Spooky...", "I need some light!"};
    static final String[] HURRY_LINES = {"Hurry, the day is almost over!", "Quick, quick!", "Not much time left!", "Gotta go fast!"};
    static final String[] CHAT = {"Hmm, what's next?", "I gotta prepare!", "Typhoon is coming...", "Is the roof secure?", "Safety first!", "Beep boop, stay calm!", "Don't forget the water!",
            "I hope the family is safe.", "Listen to the radio for news!", "Rain, rain, go away...", "Preparing is caring!", "A ready house is a safe house!",
            "Better safe than sorry!", "I love this house.", "The wind is getting stronger...", "Check the windows!", "Keep the flashlight handy!", "Bayanihan spirit!"};
    private String bubble = ""; private int chatT = 420, bumpCool = 0, stillT = 0, roomChatCool = 0;
    private static String pick(String[] a) { return a[(int) (Math.random() * a.length)]; }
    /** Something to say that fits what is going on. */
    private String randomLine() {
        if (game.isPowerOut() && Math.random() < 0.6) return pick(DARK_LINES);
        int left = game.getSecondsLeft();
        if (left > 0 && left < 35 && Math.random() < 0.7) return pick(HURRY_LINES);
        if (stillT > 300 && Math.random() < 0.6) return pick(IDLE_LINES);
        double r = Math.random();
        int todo = 0; for (Task t : game.getTasks()) if (!t.isDone()) todo++;
        if (r < 0.15) return Lang.f("%d days until the typhoon!", Math.max(1, Game.DAYS - game.getDay() + 1));
        if (r < 0.28 && todo > 0) return todo == 1 ? Lang.tr("Just one more task today!") : Lang.f("%d tasks left today!", todo);
        if (r < 0.36 && carrying != null) return Lang.tr("This is heavy...");
        return pick(CHAT);
    }
    /** A line for walking into a room (only sometimes). */
    private static String roomLine(String room) {
        switch (room) {
            case "Kitchen": return "Mmm, the kitchen!";
            case "Living Room": return "The living room. Cozy!";
            case "Garage": return "The garage. So many tools!";
            case "Bathroom": return "Squeaky clean bathroom!";
            case "Bedroom": return "Don't wake anyone up...";
            case "Study": return "My charging station is here!";
            case "Attic": return "It's dusty up here!";
            case "Front Yard": case "Backyard": return "Brr, it's windy outside!";
            case "Roof": return "Whoa, it's high up here!";
            case "Dining Room": return "Time to eat? Just kidding!";
            default: return null;
        }
    }
    static final String[] EMOTES = {"Let's prepare!", "Safety first!", "Stay calm!", "Typhoon incoming!"};
    static final Map<String, String> PROBLEM = new HashMap<>();
    static {
        String[][] p = {
                {"Bring outdoor items indoors", "Loose chair and toys will fly in the wind!"},
                {"Park the car in the garage", "The car is outside - flying branches could smash it!"},
                {"Patch ceiling damage", "The roof has a hole - rain drips into the Attic!"},
                {"Reinforce the doors", "The front door is cracked and loose!"},
                {"Reinforce windows with plywood", "The window glass is cracked!"},
                {"Clear gutters and drains", "Leaves block the drain: water will pool!"},
                {"Turn on the radio for advisories", "The radio is OFF. You'll miss warnings!"},
                {"Prepare survival kit (food, water, first aid)", "Supplies are scattered on the counter!"},
                {"Put survival kit near the exit", "No kit by the exit (see dashed spot)."},
                {"Store documents in waterproof container", "Papers lie around and would get soaked!"},
                {"Prepare flashlights and batteries", "Flashlight is dark, batteries are loose!"},
                {"Seal clothes and blankets in plastic", "A messy clothes pile would get wet!"},
                {"Pack whistle and hygiene supplies", "Supplies are scattered by the sink!"},
                {"Elevate the electric panel", "The panel is mounted low: floods will short it!"},
                {"Build a sandbag barrier", "Water is seeping under the front door!"},
                {"Install check valves on drains", "The drain is backing up with dirty water!"},
                {"Move valuables and furniture upstairs", "Valuables on the floor will be flooded!"},
                {"Move hazardous materials higher", "Paint and chemicals sit on the floor!"},
                {"Disconnect electrical appliances", "Appliances are plugged in and sparking!"},
                {"Identify evacuation routes", "The wall map has no escape route!"},
                {"Prune tree branches", "Long branches reach toward the house!"},
                {"Remove large tree", "The huge tree is leaning on the house!"},
                {"Weigh down the roof with old tires", "Roof shingles are lifting in the wind!"},
                {"Secure outdoor items with rope", "The crate is loose and blowing around!"},
                {"Tie down trash bin lids", "The bin lid is flapping open!"},
                {"Pick up neighborhood debris", "Litter will become flying debris!"},
                {"Take down the laundry", "Wet laundry on the line will blow away!"},
                {"Charge phones and power banks", "Phones are at 5%: no way to call for help!"},
                {"Write emergency contacts on the notice board", "The notice board is blank: no numbers to call!"},
                {"Restock the first aid kit", "The first aid kit is nearly empty!"},
                {"Stock canned food and biscuits", "The pantry is almost bare!"},
                {"Fill water jugs with clean water", "The jugs are empty: the tap may fail!"},
                {"Bring the dog inside", "The dog is soaked and scared in the doghouse!"},
                {"Find a flashlight", "Power outage! It's too dark to see."},
                {"Find the batteries", "Power outage! The flashlight in the Garage needs new batteries."},
                {"Fix the circuit breaker", "The breaker tripped: the house has no power!"},
                {"Turn off the LPG tank valve", "The gas valve is open: a leak could explode!"},
                {"Dig a drainage ditch", "Water pools behind the house with nowhere to go!"},
                {"Repair the loose fence", "Fence boards are loose and will fly off!"}};
        for (String[] r : p) PROBLEM.put(r[0], r[1]);
    }

    // ---------- HUD rectangles ----------
    private final Rectangle menuBtn = new Rectangle(12, 64, 58, 52), taskBtn = new Rectangle(12, 124, 58, 52),
            helpBtn = new Rectangle(12, 184, 58, 52),
            zoomBtn = new Rectangle(12, 244, 58, 52),
            upBtn = new Rectangle(84, 380, 50, 50), leftBtn = new Rectangle(30, 432, 50, 50),
            rightBtn = new Rectangle(138, 432, 50, 50), downBtn = new Rectangle(84, 484, 50, 50),
            actBtn = new Rectangle(722, 420, 104, 98), fistBtn = new Rectangle(842, 420, 104, 98);
    private static final int GX = W / 2 - (5 * 58 - 2) / 2, GY = 440, GS = 56;     // hotbar: one row (hand, act, 3 tools)

    private final GameFrame frame;
    private final Game game;
    private final Floorplan fp = new Floorplan();
    private final Set<Integer> keys = new HashSet<>();
    private final List<String> msgs = new ArrayList<>();
    private final List<double[]> popX = new ArrayList<>();
    private final List<String> popS = new ArrayList<>();

    private double px, py, camX, camY, camZ = 1, zoomMul = 1.0;
    private int floor = 0, facing = 1, tick = 0, sel = 0, toastT = 0, punchT = 0, emoteT = 0, emoteI = 0, mxH = -1, myH = -1, stairCool = 0, fadeT = 0;
    private boolean moving = false, camInit = false;
    private boolean mU, mD, mL, mR, tasksOpen = false, menuOpen = false, helpOpen = false, expanded = false;
    private boolean showHints = true, showMarkers = true, rainOn = true;
    private int blockT = 0;
    private String toast = "", equipped = null;
    private Floorplan.Room cur;
    private final Set<Floorplan.Room> vis = new HashSet<>();

    public GamePanel(GameFrame frame, Game game) {
        this.frame = frame; this.game = game;
        respawn();
    }

    // ================= API used by GameFrame =================
    public void stop() { }
    public void say(String s) { s = Lang.tr(s); toast = s; toastT = 240; msgs.add(s); if (msgs.size() > 30) msgs.remove(0); }
    public void clearKeys() { keys.clear(); mU = mD = mL = mR = false; }
    public void respawn() {
        for (Floorplan.Link l : fp.links) if (l.door) l.open = false;
        carrying = null; moved.clear(); java.util.Arrays.fill(roofFilled, false);   // a new day: carried things are back where they were
        java.util.Arrays.fill(outTaken, false); java.util.Arrays.fill(valTaken, false); outHere = 0; sleepT = 0; sleptToday = false; driving = false;
        floor = 0; cur = fp.get("Living Room"); px = (cur.x + 6) * T; py = (cur.y + 8.6) * T; stairCool = 30; fadeT = 0;
        for (Floorplan.Room r : fp.rooms) r.alpha = 0;
        updateVisibility(); for (Floorplan.Room r : vis) r.alpha = 1;
        camInit = false; game.getPlayer().moveTo(cur.name);
    }
    public void selectTask(int i) {
        if (i < 0 || i >= game.getTasks().size()) return;
        sel = i; game.getTasks().get(i).markStarted();
    }
    public Task getSelected() { return sel < game.getTasks().size() ? game.getTasks().get(sel) : null; }

    // ================= the dog (carried from its house to its bed, no mini game) =================
    // ================= carrying things (dog, valuables, outdoor items, survival kit) =================
    static final String DOG = "Bring the dog inside", VALUABLES = "Move valuables and furniture upstairs",
            OUTDOOR = "Bring outdoor items indoors", KIT = Game.KIT, EXIT = Game.EXIT, ROOF = "Weigh down the roof with old tires";
    static final String[] VALUABLE_ITEMS = {"tv", "trunk", "box"}, OUTDOOR_ITEMS = {"chair", "ball", "bucket"}, ROOF_ITEMS = {"tire", "tire", "tire"};
    /** Tasks done by carrying things, one at a time, from a pick-up spot to a drop spot. */
    static final String[] CARRY_TASKS = {DOG, VALUABLES, OUTDOOR, EXIT, ROOF};
    private final boolean[] roofFilled = new boolean[3];  // which marked places on the roof already have a tire
    /** Where the chair, ball and bucket lie around the Front Yard (tiles, inside the yard). */
    static final double[][] OUTDOOR_POS = {{9.8, 6.4}, {24.6, 5.4}, {2.8, 7.4}};
    private final boolean[] outTaken = new boolean[3];    // picked up from the yard
    /** Where the TV, trunk and box of papers lie (room, tiles inside the room): scattered around the ground floor. */
    static final String[] VAL_ROOMS = {"Living Room", "Garage", "Dining Room"};
    static final double[][] VAL_POS = {{9.6, 2.6}, {7.4, 8.5}, {1.3, 4.7}};
    private final boolean[] valTaken = new boolean[3];
    // ================= the car: Robi drives it from the driveway into the garage =================
    static final String CAR = "Park the car in the garage";
    private boolean driving = false;
    private double carAng = -Math.PI / 2;                 // the way the car points (radians, screen coords)
    public boolean isDriving() { return driving; }
    boolean carParked() { return st(CAR) == 2; }
    boolean carOutside() { return !carParked() && !driving; }
    /** Robi is standing next to the car on the driveway and the task is on today. */
    public boolean nearCar() {
        Floorplan.Prop c = prop("drivecar");
        return st(CAR) == 1 && carOutside() && carrying == null && c.room == cur && rectDist(c.x, c.y, c.w, c.h, px, py - 8) < 40;
    }
    public void startDriving() {
        Floorplan.Prop c = prop("drivecar");
        driving = true; carAng = -Math.PI / 2;
        px = c.x + c.w / 2; py = c.y + c.h / 2 + CAR_DY;
        chat("Vroom vroom!", "talk");
    }
    /** The car stands on the marked parking place in the garage. */
    public boolean inParkSpot() {
        Floorplan.Prop sp = prop("parkspot");
        double cx = px, cy = py - CAR_DY;
        return driving && sp.room.floor == floor && cx > sp.x + 6 && cx < sp.x + sp.w - 6 && cy > sp.y + 10 && cy < sp.y + sp.h - 10;
    }
    /** Park: the car stays here, Robi climbs out next to it. */
    public void park() {
        Floorplan.Prop sp = prop("parkspot");
        driving = false;
        double oy = sp.y + sp.h * 0.7;
        px = sp.x + sp.w + 16; py = oy;
        if (blocked(px, py)) { px = sp.x - 16; }
        chat("Parked safe and sound!", "happy");
    }
    static final double CAR_DY = 34;                      // the car's centre is this far above Robi's "feet" point
    /** Half extents of the car's collision box at angle a. */
    private static double[] carHalf(double a) {
        double c = Math.abs(Math.cos(a)), s = Math.abs(Math.sin(a)), hl = 52, hw = 33;
        return new double[]{c * hl + s * hw, s * hl + c * hw};
    }
    private int outHere = 0;                              // bit mask: which outdoor items are already inside
    private String carrying = null;
    /** Heavy things slow Robi down: 1 = normal speed. */
    static final Map<String, Double> CARRY_SPEED = new HashMap<>();
    static {
        CARRY_SPEED.put("tv", 0.50); CARRY_SPEED.put("trunk", 0.55); CARRY_SPEED.put("tire", 0.62); CARRY_SPEED.put("dog", 0.70);
        CARRY_SPEED.put("chair", 0.75); CARRY_SPEED.put("kitbag", 0.80); CARRY_SPEED.put("bucket", 0.85); CARRY_SPEED.put("box", 0.85); CARRY_SPEED.put("ball", 0.95);
    }
    double carrySpeed() { return carrying == null ? 1.0 : CARRY_SPEED.getOrDefault(carrying, 0.85); }                    // what Robi holds: "dog", "tv", "chair", "kitbag", ... or null
    private final java.util.Map<String, Integer> moved = new java.util.HashMap<>();   // per carry task: pieces already delivered today

    static String[] carryItems(String task) {
        switch (task) {
            case DOG: return new String[]{"dog"};
            case VALUABLES: return VALUABLE_ITEMS;
            case OUTDOOR: return OUTDOOR_ITEMS;
            case ROOF: return ROOF_ITEMS;
            default: return new String[]{"kitbag"};
        }
    }
    private int movedOf(String task) { return moved.getOrDefault(task, 0); }
    public boolean isCarrying() { return carrying != null; }
    public boolean isCarryingDog() { return "dog".equals(carrying); }
    /** The task of the thing Robi is holding. */
    public String carriedTask() {
        if (carrying == null) return null;
        for (String t : CARRY_TASKS) for (String k : carryItems(t)) if (k.equals(carrying)) return t;
        return null;
    }
    private boolean carryingFor(String task) { return task.equals(carriedTask()); }
    /** Pieces of a carry task still waiting at the pick-up spot. */
    public int leftOf(String task) { return carryItems(task).length - movedOf(task) - (carryingFor(task) ? 1 : 0); }
    public int valuablesLeft() { return leftOf(VALUABLES); }
    public void pickUp(String task) {
        carrying = carryItems(task)[movedOf(task)];
        if (task.equals(OUTDOOR)) { int i = nearestOutdoor(); if (i >= 0) { outTaken[i] = true; carrying = OUTDOOR_ITEMS[i]; } }
        if (task.equals(VALUABLES)) { int i = nearestValuable(); if (i >= 0) { valTaken[i] = true; carrying = VALUABLE_ITEMS[i]; } }
        chat(task.equals(DOG) ? "Come on, buddy!" : task.equals(VALUABLES) ? "Heavy... but it'll be safe in the attic!" : task.equals(ROOF) ? "Oof! Up to the roof!" : "Got it!", "talk");
    }
    public void pickUpDog() { pickUp(DOG); }
    public void pickUpValuable() { pickUp(VALUABLES); }
    /** Puts down what Robi holds. @return true when its task is now finished. */
    public boolean dropCarried() {
        String task = carriedTask();
        if (task.equals(ROOF)) { int m = nearestEmptyMark(); if (m >= 0) roofFilled[m] = true; }   // the tire goes on that mark
        if (task.equals(OUTDOOR)) for (int i = 0; i < 3; i++) if (OUTDOOR_ITEMS[i].equals(carrying)) outHere |= 1 << i;
        carrying = null;
        moved.put(task, movedOf(task) + 1);
        return movedOf(task) >= carryItems(task).length;
    }
    /** Survival kit, part 2: is Robi next to the closet (wardrobe) in the Bedroom? */
    boolean nearCloset() {
        Floorplan.Prop w = prop("wardrobe");
        return w != null && floor == w.room.floor && rectDist(w.x, w.y, w.w, w.h, px, py) < 46;
    }
    /** The kitchen part of the kit is packed and the closet part is still to do. */
    boolean kitAtCloset() { return game.kitStage == 1 && st(KIT) == 1; }
    /** Robi takes the packed kit straight away (to carry it to the exit). */
    /** A tool was used up: stop holding it. */
    void unequip(String tool) { if (tool.equals(equipped)) equipped = null; }
    /** Hold this tool now. */
    void equip(String tool) { equipped = tool; }
    void holdKit() { if (st(EXIT) == 1 && leftOf(EXIT) > 0 && carrying == null) pickUp(EXIT); }

    /** The 3 marked places for the tires on the roof (centres, pixels). */
    double[][] roofMarks() {
        Floorplan.Prop z = prop("tirezone");
        return new double[][]{{z.x + z.w * 0.15, z.y + z.h * 0.5}, {z.x + z.w * 0.5, z.y + z.h * 0.42}, {z.x + z.w * 0.85, z.y + z.h * 0.5}};
    }
    private int nearestEmptyMark() {
        double[][] m = roofMarks(); int best = -1; double bd = 1e9;
        for (int i = 0; i < 3; i++) if (!roofFilled[i]) { double d = Math.hypot(m[i][0] - px, m[i][1] - (py - 8)); if (d < bd) { bd = d; best = i; } }
        return best;
    }
    /** Centre (pixels) of a scattered outdoor item. */
    double[] outdoorAt(int i) { Floorplan.Room fy = fp.get("Front Yard"); return new double[]{(fy.x + OUTDOOR_POS[i][0]) * T, (fy.y + OUTDOOR_POS[i][1]) * T}; }
    /** The closest outdoor item still in the yard that Robi can reach, or -1. */
    private int nearestOutdoor() {
        if (cur == null || !cur.name.equals("Front Yard")) return -1;
        int best = -1; double bd = 54;
        for (int i = 0; i < 3; i++) if (!outTaken[i]) { double[] c = outdoorAt(i); double d = Math.hypot(c[0] - px, c[1] - (py - 8)); if (d < bd) { bd = d; best = i; } }
        return best;
    }
    /** Centre (pixels) of a scattered valuable. */
    double[] valuableAt(int i) { Floorplan.Room r = fp.get(VAL_ROOMS[i]); return new double[]{(r.x + VAL_POS[i][0]) * T, (r.y + VAL_POS[i][1]) * T}; }
    /** The closest valuable still lying around that Robi can reach, or -1. */
    private int nearestValuable() {
        if (cur == null) return -1;
        int best = -1; double bd = 54;
        for (int i = 0; i < 3; i++) if (!valTaken[i] && cur.name.equals(VAL_ROOMS[i])) { double[] c = valuableAt(i); double d = Math.hypot(c[0] - px, c[1] - (py - 8)); if (d < bd) { bd = d; best = i; } }
        return best;
    }
    /** Where a carry task's pieces are picked up (the survival kit is picked up where it was packed). */
    private Floorplan.Spec pickupSpec(String task) { return spec(task.equals(EXIT) ? KIT : task); }
    /** Robi stands at the pick-up spot of a carry task. */
    public boolean nearPickup(String task) {
        if (task.equals(ROOF)) { Floorplan.Prop p = prop("tirepile"); return p.room == cur && rectDist(p.x, p.y, p.w, p.h, px, py - 8) < 50; }
        if (task.equals(OUTDOOR)) return nearestOutdoor() >= 0;
        if (task.equals(VALUABLES)) return nearestValuable() >= 0;
        Floorplan.Spec s = pickupSpec(task);
        return s != null && s.room == cur && rectDist(s.x, s.y, s.w, s.h, px, py - 8) < 56;
    }
    public boolean nearDoghouse() { return nearPickup(DOG); }
    public boolean nearValuables() { return nearPickup(VALUABLES); }
    /** Drop spot of a carry task: {x, y, w, h} in pixels, and its room. */
    private double[] dropRect(String task) {
        if (task.equals(EXIT)) { Floorplan.Spec s = spec(EXIT); return new double[]{s.x, s.y, s.w, s.h}; }
        if (task.equals(ROOF)) { int m = nearestEmptyMark(); double[] c = roofMarks()[Math.max(0, m)]; return new double[]{c[0] - 26, c[1] - 26, 52, 52}; }
        Floorplan.Prop p = prop(task.equals(DOG) ? "dogbed" : task.equals(VALUABLES) ? "dropzone" : "outdoorzone");
        return new double[]{p.x, p.y, p.w, p.h};
    }
    private Floorplan.Room dropRoom(String task) {
        if (task.equals(EXIT)) return spec(EXIT).room;
        if (task.equals(ROOF)) return prop("tirezone").room;
        return prop(task.equals(DOG) ? "dogbed" : task.equals(VALUABLES) ? "dropzone" : "outdoorzone").room;
    }
    public boolean nearDropSpot() {
        String task = carriedTask();
        if (task == null || dropRoom(task) != cur) return false;
        double[] r = dropRect(task);
        return rectDist(r[0], r[1], r[2], r[3], px, py - 8) < 44;
    }
    public boolean nearDogBed() { return isCarryingDog() && nearDropSpot(); }
    private Floorplan.Spec spec(String task) { for (Floorplan.Spec s : fp.specs) if (s.task.equals(task)) return s; return null; }
    /** The flashlight's little table (its task is renamed to "Find the batteries" after the first outage). */
    private Floorplan.Spec flashSpec() { Floorplan.Spec s = spec(Game.FLASHLIGHT); return s != null ? s : spec(Game.BATTERIES); }
    private Floorplan.Prop prop(String type) { for (Floorplan.Prop p : fp.props) if (p.type.equals(type)) return p; return null; }

    static String carryHint(String task) {
        switch (task) {
            case DOG: return "Carry the dog to its bed in the Living Room";
            case VALUABLES: return "Carry it up to the marked spot in the Attic";
            case OUTDOOR: return "Carry it to the marked spot in the Entrance";
            case ROOF: return "Carry the tire up to the roof (ladder in the Attic) and put it on a marked place";
            default: return "Carry the kit to the marked spot by the front door";
        }
    }
    static String pickHint(String task) {
        switch (task) {
            case DOG: return "F / DO TASK: pick up the dog";
            case VALUABLES: return "F / DO TASK: pick it up (it goes to the Attic)";
            case OUTDOOR: return "F / DO TASK: carry it inside";
            case ROOF: return "F / DO TASK: pick up a tire";
            default: return "F / DO TASK: pick up the survival kit";
        }
    }

    // ================= power outage: dark house, flashlight =================
    /** Rooms where the flashlight and the batteries can turn up during a power outage. */
    static final String[] OUTAGE_ROOMS = {"Living Room", "Kitchen", "Dining Room", "Entrance", "Garage", "Bedroom", "Bathroom", "Study", "Hallway"};
    /** Power outage: the flashlight and the batteries are put somewhere new (different rooms, random places) so
     *  nobody can learn where they are. @return the room of the flashlight. */
    String scatterOutage(java.util.Random rng) { return scatterOutage(rng, true); }
    String scatterOutage(java.util.Random rng, boolean moveFlashlight) {
        Floorplan.Spec fl = flashSpec();
        Floorplan.Spot bat = null; for (Floorplan.Spot q : fp.spots) if (q.name.equals("batteries")) bat = q;
        List<Floorplan.Room> rooms = new ArrayList<>();
        for (String n : OUTAGE_ROOMS) { Floorplan.Room r = fp.get(n); if (r != null) rooms.add(r); }
        Floorplan.Room flRoom = fl == null ? null : fl.room;
        if (fl != null && moveFlashlight) for (int tries = 0; tries < 600; tries++) {
            Floorplan.Room r = rooms.get(rng.nextInt(rooms.size()));
            if (r == fl.room && tries < 300) continue;                                  // try a different room than last time
            double x = (r.x + 1 + rng.nextDouble() * (r.w - 2 - fl.w / T)) * T, y = (r.y + 1 + rng.nextDouble() * (r.h - 2 - fl.h / T)) * T;
            if (fp.freeRect(r, x, y, fl.w, fl.h, fl)) { fl.room = r; fl.x = x; fl.y = y; flRoom = r; break; }
        }
        if (bat != null) for (int tries = 0; tries < 600; tries++) {
            Floorplan.Room r = rooms.get(rng.nextInt(rooms.size()));
            if ((r == flRoom || r == bat.room) && tries < 300) continue;                // not next to the flashlight
            double x = (r.x + 1 + rng.nextDouble() * (r.w - 2)) * T, y = (r.y + 1 + rng.nextDouble() * (r.h - 2)) * T;
            if (fp.freeRect(r, x - 14, y - 14, 28, 28, bat)) { bat.room = r; bat.x = x; bat.y = y; break; }
        }
        return flRoom == null ? "Entrance" : flRoom.name;
    }
    private double lookX = 1, lookY = 0;               // the way Robi last walked (the flashlight points there)
    public boolean isFlashlightOn() { return "flashlight".equals(equipped); }

    // ================= doing tasks without picking them in the Mission list =================
    /** The closest unfinished task of today whose spot Robi is standing at (in this room), or null. */
    public Task taskNearby() {
        Task best = null; double bs = 1e9;
        for (Floorplan.Spec s : fp.specs) {
            if (s.room != cur || s.task.equals(OUTDOOR) || s.task.equals(VALUABLES)) continue;   // these are picked up where each one lies
            Task t = null;
            for (Task q : game.getTasks()) if (q.getName().equals(s.task)) t = q;
            if (t == null || t.isDone()) continue;
            double d = rectDist(s.x, s.y, s.w, s.h, px, py - 8);
            if (d >= 64) continue;
            double score = d + 0.15 * Math.hypot(s.x + s.w / 2 - px, s.y + s.h / 2 - py);   // ties (spots side by side): the one in front of Robi
            if (score < bs) { bs = score; best = t; }
        }
        return best;
    }
    /** F / DO TASK works on the task Robi stands at; otherwise on the one picked in the Mission list (e.g. quizzes). */
    public Task taskToDo() {
        Task t = taskNearby();
        if (t != null) { int i = game.getTasks().indexOf(t); if (i >= 0) sel = i; t.markStarted(); return t; }
        return null;                                                       // only the task Robi is standing at (not the one picked in the list)
    }

    private Floorplan.Prop dogBed() { for (Floorplan.Prop p : fp.props) if (p.type.equals("dogbed")) return p; return null; }
    private static double rectDist(double x, double y, double w, double h, double qx, double qy) {
        double dx = Math.max(Math.max(x - qx, 0), qx - (x + w)), dy = Math.max(Math.max(y - qy, 0), qy - (y + h));
        return Math.hypot(dx, dy);
    }

    // ================= mini games (opened by GameFrame.doTask) =================
    private MiniGame mini;
    public boolean hasMiniGame() { return mini != null; }
    /** Main hides the system cursor while a mini game draws its own (the hammer). */
    public boolean hideCursor() { return mini != null && mini.customCursor(); }
    public void startMiniGame(MiniGame m) {
        mini = m;
        clearKeys();
        tasksOpen = menuOpen = helpOpen = false;
        expanded = false;
    }
    public void closeMiniGame() { mini = null; clearKeys(); handCursor = false; }
    /** A happy line when a task is finished (no points shown: the score is only revealed at the end of the game). */
    public void celebrate(int pts) {
        if (pts <= 0) return;
        int todo = 0; for (Task t : game.getTasks()) if (!t.isDone()) todo++;
        String line = todo == 0 ? Lang.tr("That was the last one! Time to recharge!")
                : todo <= 2 && Math.random() < 0.5 ? (todo == 1 ? Lang.tr("Just one more task today!") : Lang.f("%d tasks left today!", todo))
                : pick(DONE_LINES);
        chat(line, "happy");
    }

    // ================= input API (called by Main) =================
    public boolean handCursor = false;
    private final Map<Integer, Integer> holds = new HashMap<>();

    public void keyDown(int k) {
        if (modal != null) {
            if (modal.autoT > 0) return;                                      // the card closes by itself
            if (k == KeyEvent.VK_ENTER || k == KeyEvent.VK_SPACE) { if (modal.opts.length == 1 || modal.rows != null) modalChoose(0); }
            else if (k >= KeyEvent.VK_1 && k <= KeyEvent.VK_9 && k - KeyEvent.VK_1 < modal.opts.length) modalChoose(k - KeyEvent.VK_1);
            return;
        }
        if (mini != null) { mini.key(k); return; }                          // Robi stands still during a mini game
        if (setOpen) { if (k == KeyEvent.VK_ENTER) saveSettings(); return; }
        if (mapOpen) { if (k == KeyEvent.VK_ENTER || k == KeyEvent.VK_SPACE || k == KeyEvent.VK_E) mapOpen = false; return; }
        if (boxOpen) {                                                      // toolbox open: E / Enter / Space close it, 1-3 put a tool in
            if (k == KeyEvent.VK_E || k == KeyEvent.VK_ENTER || k == KeyEvent.VK_SPACE) boxOpen = false;
            else if (k >= KeyEvent.VK_1 && k <= KeyEvent.VK_3) storeSlot(k - KeyEvent.VK_1);
            return;
        }
        if (!keys.add(k)) return;
        if (k == KeyEvent.VK_E || k == KeyEvent.VK_SPACE) interact();
        if (k == KeyEvent.VK_F || k == KeyEvent.VK_ENTER) doTaskFx();
        if (k >= KeyEvent.VK_1 && k <= KeyEvent.VK_7) selectTask(k - KeyEvent.VK_1);
    }
    public void keyUp(int k) { keys.remove(k); if (mini != null) mini.keyUp(k); }

    /** A finger or mouse button went down at logical (x, y). id = touch id, or -1 for the mouse. */
    public void press(double x, double y, int id) {
        mxH = (int) x; myH = (int) y;
        if (modal == null && mini != null) { mini.press(x, y); return; }
        boolean a = mL, b = mR, c = mU, d = mD;
        click((int) x, (int) y);
        holds.put(id, (mL && !a ? 1 : 0) | (mR && !b ? 2 : 0) | (mU && !c ? 4 : 0) | (mD && !d ? 8 : 0));
    }
    public void release(int id) {
        if (mini != null) mini.release();
        sDrag = -1;
        if (listDrag) { listDrag = false; if (!dragMoved && pressRow >= 0) selectTask(pressRow); }
        Integer m = holds.remove(id);
        if (id == -1) mL = mR = mU = mD = false;
        else if (m != null) { if ((m & 1) != 0) mL = false; if ((m & 2) != 0) mR = false; if ((m & 4) != 0) mU = false; if ((m & 8) != 0) mD = false; mxH = -1; myH = -1; }
    }
    public void move(double x, double y) {
        mxH = (int) x; myH = (int) y;
        if (mini != null) { mini.move(x, y); return; }
        if (setOpen && sDrag >= 0) { setSlider(ux((int) x)); return; }
        if (listDrag) { if (Math.abs(y - drag0Y) > 6) dragMoved = true; if (dragMoved) listScroll = clampScroll(drag0S - (y - drag0Y)); }
    }

    // ================= in-game dialogs (replace JOptionPane so it works on phones) =================
    private static class Modal {
        final String title, text; final String[] opts; final IntConsumer cb;
        String[] rows; String warn;                                    // set for the day card
        int autoT;                                                     // > 0: no buttons, closes by itself after this many steps
        Modal(String title, String text, String[] opts, IntConsumer cb) { this.title = title; this.text = text; this.opts = opts; this.cb = cb; }
    }
    private Modal modal;
    private List<String> mLines = new ArrayList<>();
    private Rectangle[] mBtns = new Rectangle[0];
    private Rectangle mBox = new Rectangle(0, 0, 0, 0);

    public boolean hasModal() { return modal != null || boxOpen || mapOpen || setOpen; }
    // texts are translated here, so callers can pass English
    public void showMessage(String text, Runnable done) { modal = new Modal(null, Lang.tr(text), new String[]{Lang.tr("OK")}, i -> done.run()); mBtns = new Rectangle[0]; }
    public void showChoice(String title, String q, String[] opts, IntConsumer cb) { modal = new Modal(title == null ? null : Lang.tr(title), Lang.tr(q), Lang.all(opts), cb); mBtns = new Rectangle[0]; }
    public void showConfirm(String text, String yes, String no, IntConsumer cb) { modal = new Modal(null, Lang.tr(text), new String[]{Lang.tr(yes), Lang.tr(no)}, cb); mBtns = new Rectangle[0]; }

    private void modalChoose(int i) { Modal m = modal; modal = null; clearKeys(); m.cb.accept(i); }
    private void modalClick(int mx, int my) {
        for (int i = 0; i < mBtns.length; i++) if (mBtns[i].contains(mx, my)) { modalChoose(i); return; }
    }
    private List<String> wrap(Graphics2D g, String text, int maxW) {
        List<String> out = new ArrayList<>();
        for (String para : text.split("\n", -1)) {
            if (para.isEmpty()) { out.add(""); continue; }
            StringBuilder cur = new StringBuilder();
            for (String word : para.split(" ")) {
                String t = cur.length() == 0 ? word : cur + " " + word;
                if (cur.length() > 0 && g.getFontMetrics().stringWidth(t) > maxW) { out.add(cur.toString()); cur = new StringBuilder(word); }
                else cur = new StringBuilder(t);
            }
            out.add(cur.toString());
        }
        return out;
    }
    private void drawModal(Graphics2D g) {
        g.setColor(new Color(5, 10, 25, 170)); g.fillRect(0, 0, W, H);
        Font ft = new Font("SansSerif", Font.BOLD, 18), fb = new Font("SansSerif", Font.PLAIN, 15), fo = new Font("SansSerif", Font.BOLD, 15);
        int bw = Math.min(640, W - 40);
        g.setFont(fb);
        int textLines = 0;
        mLines = wrap(g, modal.text, bw - 56);
        int lh = mLines.size() > 14 ? 17 : 21;
        textLines = mLines.size();
        boolean row = modal.opts.length <= 2;
        for (String o : modal.opts) if (o.length() > 24) row = false;
        int btnH = 44, gap = 10;
        List<List<String>> optLines = new ArrayList<>();
        g.setFont(fo);
        int btnW = row ? (bw - 56 - gap * (modal.opts.length - 1)) / modal.opts.length : bw - 56;
        int colH = 0;
        for (String o : modal.opts) {
            List<String> l = wrap(g, o, btnW - 24); optLines.add(l);
            colH += Math.max(btnH, 18 * l.size() + 22) + gap;
        }
        int btnArea = row ? btnH : colH - gap;
        int titleH = modal.title != null ? 34 : 0;
        int bh = 28 + titleH + textLines * lh + 20 + btnArea + 24;
        int bx = (W - bw) / 2, by = Math.max(8, (H - bh) / 2);
        mBox = new Rectangle(bx, by, bw, bh);
        g.setColor(new Color(0, 0, 0, 90)); g.fill(new RoundRectangle2D.Double(bx + 4, by + 6, bw, bh, 22, 22));
        g.setPaint(new GradientPaint(0, by, c(0x4A6C9C), 0, by + bh, c(0x22385E)));
        g.fill(new RoundRectangle2D.Double(bx, by, bw, bh, 22, 22));
        g.setColor(c(0xE4F0FA)); g.setStroke(new BasicStroke(2.5f)); g.draw(new RoundRectangle2D.Double(bx, by, bw, bh, 22, 22));
        int y = by + 30;
        if (modal.title != null) { octext(g, modal.title, bx + bw / 2f, y, ft, 0xFFE060); y += titleH; }
        g.setFont(fb); g.setColor(Color.WHITE);
        for (String l : mLines) { g.drawString(l, bx + 28, y); y += lh; }
        y += 6;
        mBtns = new Rectangle[modal.opts.length];
        int x = bx + 28;
        for (int i = 0; i < modal.opts.length; i++) {
            List<String> ol = optLines.get(i);
            int h = row ? btnH : Math.max(btnH, 18 * ol.size() + 22);
            Rectangle r = new Rectangle(x, y, btnW, h);
            mBtns[i] = r;
            boolean hov = mxH >= 0 && r.contains(mxH, myH);
            g.setPaint(new GradientPaint(0, r.y, c(hov ? 0x7CC8FF : 0x5CB4FF), 0, r.y + r.height, c(0x1A62B8)));
            g.fill(new RoundRectangle2D.Double(r.x, r.y, r.width, r.height, 14, 14));
            g.setColor(c(0xE4F0FA)); g.setStroke(new BasicStroke(2f)); g.draw(new RoundRectangle2D.Double(r.x, r.y, r.width, r.height, 14, 14));
            float ty = r.y + r.height / 2f - (ol.size() - 1) * 9f + 5;
            for (String l : ol) { octext(g, l, r.x + r.width / 2f, ty, fo, 0xFFFFFF); ty += 18; }
            if (row) x += btnW + gap; else y += h + gap;
        }
    }

    // ================= world helpers =================
    private int st(String task) {                                                // 0 not today, 1 pending, 2 done
        for (Task t : game.getTasks()) if (t.getName().equals(task)) return t.isDone() ? 2 : 1;
        return game.isFixed(task) ? 2 : 0;                                   // fixed on an earlier day: stays fixed
    }
    /** A tool spot is not shown (and can't be picked up) when Robi has it, used it up, or (batteries) it isn't a power outage. */
    private boolean have(Floorplan.Spot s) {
        if (game.getPlayer().hasTool(s.name) || game.getPlayer().inToolbox(s.name) || game.usedUp.contains(s.name)) return true;
        if (s.name.equals("batteries")) return st(Game.FLASHLIGHT) != 1 && st(Game.BATTERIES) != 1;   // only lying around during the power outage
        return false;
    }
    private double wx(double sx) { return (sx - W / 2.0) / camZ + camX; }
    private double wy(double sy) { return (sy - H / 2.0) / camZ + camY; }
    private boolean treeGone(Floorplan.Prop p) { return p.type.equals("tree") && p.col == 1 && st("Remove large tree") == 2; }

    /** A room with a single door (or none) is private: stepping into it hides everything else and zooms in. */
    private boolean isPrivate(Floorplan.Room r) {
        int n = 0;
        for (Floorplan.Link l : fp.links) if (l.a == r || l.b == r) { if (!l.door) return false; n++; }
        return n <= 1;
    }
    private void updateVisibility() {
        vis.clear();
        if (cur == null) return;
        vis.add(cur);
        if (isPrivate(cur)) return;
        List<Floorplan.Room> q = new ArrayList<>(); q.add(cur);
        for (int i = 0; i < q.size(); i++)                                       // rooms joined by open archways / hallways
            for (Floorplan.Link l : fp.links) {
                if (l.door || (l.a != q.get(i) && l.b != q.get(i))) continue;
                Floorplan.Room o = l.a == q.get(i) ? l.b : l.a;
                if (!q.contains(o)) { q.add(o); vis.add(o); }
            }
        for (Floorplan.Room r : new ArrayList<>(q))                             // and whatever is seen through an OPEN door
            for (Floorplan.Link l : fp.links) {
                if (!l.door || !l.open || (l.a != r && l.b != r)) continue;
                vis.add(l.a == r ? l.b : l.a);
            }
    }

    // ================= input / actions =================
    private void click(int mx, int my) {
        if (modal != null) { if (modal.rows != null) modalClick(ux(mx), uy(my)); else modalClick(mx, my); return; }
        if (tasksOpen) { missionClick(mx, my); return; }
        if (menuOpen) {                                                   // the menu panel swallows taps while it is open
            int ax = ux(mx), ay = uy(my);                                 // (the menu is drawn a bit smaller)
            for (int i = 0; i < MENU_ROWS.length; i++) if (menuRow(i).contains(ax, ay)) { menuAction(i); return; }
            if (menuClose().contains(ax, ay)) { menuOpen = false; return; }      // the X (exit) button
            if (!sc(menuBtn).contains(mx, my) && !new Rectangle(MPX, MPY, MPW, MPH).contains(ax, ay)) { menuOpen = false; return; }
            if (!sc(menuBtn).contains(mx, my)) return;
        }
        if (setOpen) { settingsClick(ux(mx), uy(my)); return; }
        if (boxOpen) { toolboxClick(mx, my); return; }
        if (mapOpen) { mapClick(mx, my); return; }
        if (mapBtn.contains(mx, my)) { toggleMap(); return; }
        if (helpOpen) {                                                   // How to play: the X (or a tap outside) closes it
            if (helpClose().contains(mx, my) || !new Rectangle(HPX, HPY, HPW, HPH).contains(mx, my)) helpOpen = false;
            return;
        }
        if (sc(menuBtn).contains(mx, my)) { menuOpen = !menuOpen; if (menuOpen) { tasksOpen = false; helpOpen = false; } return; }
        if (sc(taskBtn).contains(mx, my)) { tasksOpen = !tasksOpen; if (tasksOpen) { menuOpen = false; helpOpen = false; } return; }
        if (sc(helpBtn).contains(mx, my)) { helpOpen = !helpOpen; if (helpOpen) { menuOpen = false; tasksOpen = false; } return; }
        if (sc(zoomBtn).contains(mx, my)) { zoomMul = zoomMul < 1.1 ? 1.35 : 1.0; return; }
        if (tab().contains(mx, my)) { expanded = !expanded; return; }
        if (SHOW_TOUCH_CONTROLS) {                                       // on-screen buttons (hidden: set SHOW_TOUCH_CONTROLS = true to bring them back)
            if (upBtn.contains(mx, my)) { mU = true; return; }
            if (downBtn.contains(mx, my)) { mD = true; return; }
            if (leftBtn.contains(mx, my)) { mL = true; return; }
            if (rightBtn.contains(mx, my)) { mR = true; return; }
            if (actBtn.contains(mx, my)) { interact(); return; }
            if (fistBtn.contains(mx, my)) { doTaskFx(); return; }
        }
        if (expanded && mx >= GX && mx < GX + 5 * 58 && my >= GY && my < GY + 58) {
            int idx = (mx - GX) / 58;
            List<String> inv = game.getPlayer().getTools();
            if (idx == 0) doTaskFx();
            else if (idx == 1) interact();
            else if (idx - 2 < inv.size()) {
                String t = inv.get(idx - 2);
                equipped = t.equals(equipped) ? null : t;
                say(equipped == null ? Lang.tr("Hands free.") : Lang.f("Holding: %s", Lang.tr(equipped)));
            } else say(Lang.tr("Empty slot. Robi can hold 3 tools - pick one up in the house."));
            return;
        }
        if (!frame.isDayActive()) return;
        double x = wx(mx), y = wy(my);                                  // tap things in the world
        Floorplan.Spot s = spotAt(x, y);
        if (s != null) { pickup(s); return; }
        Floorplan.Link l = doorAt(x, y);
        if (l != null) { if (rectDist(l, px, py - 8) < 70) toggleDoor(l); else say("Walk closer to the door first."); }
    }

    private Floorplan.Spot spotAt(double x, double y) {
        for (Floorplan.Spot s : fp.spots) if (s.room.floor == floor && s.room.alpha > 0.5 && !have(s) && Math.hypot(x - s.x, y - (s.y - 6)) < 26) return s;
        return null;
    }
    private Floorplan.Link doorAt(double x, double y) {
        for (Floorplan.Link l : fp.links)
            if (l.door && l.floor == floor && x >= l.x * T - 4 && x <= (l.x + l.w) * T + 4 && y >= l.y * T - 4 && y <= (l.y + l.h) * T + 4) return l;
        return null;
    }
    private double rectDist(Floorplan.Link l, double x, double y) {
        double dx = Math.max(Math.max(l.x * T - x, 0), x - (l.x + l.w) * T), dy = Math.max(Math.max(l.y * T - y, 0), y - (l.y + l.h) * T);
        return Math.hypot(dx, dy);
    }

    /** What Robi says when he walks into something: furniture gets its own lines. */
    private String bumpLine(double ix, double iy) {
        double qx = px + Math.signum(ix) * 16, qy = py - 6 + Math.signum(iy) * 14;
        for (Floorplan.Prop q : fp.props) {
            if (!q.solid || q.room.floor != floor) continue;
            if (qx > q.x - 6 && qx < q.x + q.w + 6 && qy > q.y - 6 && qy < q.y + q.h + 6) {
                String nm = THING_NAMES.get(q.type);
                if (nm != null && Math.random() < 0.6) return Lang.f("Oops, the %s!", Lang.tr(nm));
                return pick(BUMP_THING);
            }
        }
        return pick(BUMP);
    }
    /** Robi says something: speech bubble + a random babble clip (or the given clip). */
    void chat(String text, String clip) {
        bubble = Lang.tr(text); emoteT = 130;
        RobiVoice.say(bubble, clip);                                   // cute robot beeps that follow the line
    }
    private void pickup(Floorplan.Spot s) {
        if (s.room != cur || Math.hypot(px - s.x, (py - 8) - s.y) > 90) { say(Lang.f("Too far! Walk closer to the %s.", Lang.tr(s.name))); return; }
        if (game.getPlayer().inventoryFull()) { say("Put it in the toolbox!"); chat("My hands are full!", "talk"); return; }
        game.getPlayer().addTool(s.name);
        equipped = s.name;
        say(Lang.f("Picked up: %s", Lang.tr(s.name)));
        bubble = Lang.f("Got the %s!", Lang.tr(s.name)); emoteT = 130;            // speech bubble only: no sound when picking up a tool
        popX.add(new double[]{px, py - SH - 10, 70}); popS.add("+ " + Lang.tr(s.name));
    }
    /** The front door is broken while "Reinforce the doors" is still to do today: it will not open until it is fixed. */
    static final String DOORS = "Reinforce the doors";
    boolean isBroken(Floorplan.Link l) {
        if (!l.door || !((l.a.name.equals("Entrance") && l.b.name.equals("Front Yard")) || (l.b.name.equals("Entrance") && l.a.name.equals("Front Yard")))) return false;
        return st(DOORS) == 1;
    }
    static final int DOOR_OPEN_STEPS = 120;               // an opened door closes by itself after about 2 seconds
    /** Nobody (Robi or the car) is standing in the doorway. */
    private boolean doorwayClear(Floorplan.Link l) {
        double x0 = l.x * T - 3, x1 = (l.x + l.w) * T + 3, y0 = l.y * T - 3, y1 = (l.y + l.h) * T + 3;
        if (l.floor != floor) return true;
        if (driving) { double[] e = carHalf(carAng); double cy = py - CAR_DY; return !(px + e[0] > x0 && px - e[0] < x1 && cy + e[1] > y0 && cy - e[1] < y1); }
        return !(px + PW > x0 && px - PW < x1 && py > y0 && py - PH < y1);
    }
    private static boolean isGarageDoor(Floorplan.Link l) {
        return (l.a.name.equals("Garage") && l.b.name.equals("Driveway")) || (l.a.name.equals("Driveway") && l.b.name.equals("Garage"));
    }
    /** Doors swing shut by themselves a little after they were opened. */
    private void autoCloseDoors() {
        for (Floorplan.Link l : fp.links) {
            if (!l.door || !l.open || l.autoClose <= 0) continue;
            if (isGarageDoor(l) && st(CAR) == 1) continue;                    // the big garage door stays open until the car is parked inside
            if (--l.autoClose == 0) {
                if (doorwayClear(l)) { l.open = false; updateVisibility(); }
                else l.autoClose = 10;                                        // someone is in the way: try again in a moment
            }
        }
    }
    private void toggleDoor(Floorplan.Link l) {
        if (!l.open && isBroken(l)) { say("The door is broken! Fix it first: Reinforce the doors."); chat("It's broken...", "no"); return; }
        if (l.open && isGarageDoor(l) && st(CAR) == 1) { say("Leave the garage door open until the car is parked inside."); return; }
        if (l.open) {
            if (px + PW > l.x * T - 3 && px - PW < (l.x + l.w) * T + 3 && py > l.y * T - 3 && py - PH < (l.y + l.h) * T + 3) { say("Something is in the way!"); return; }
            l.open = false;
        } else { l.open = true; l.autoClose = DOOR_OPEN_STEPS; }
        updateVisibility();
    }
    private Floorplan.Spot nearestItem(double reach) {
        Floorplan.Spot best = null; double bd = reach;
        for (Floorplan.Spot s : fp.spots) {
            if (have(s) || s.room != cur) continue;
            double d = Math.hypot(px - s.x, (py - 8) - s.y);
            if (d < bd) { bd = d; best = s; }
        }
        return best;
    }
    private Floorplan.Link nearestDoor() {
        Floorplan.Link best = null; double bd = 46;
        for (Floorplan.Link l : fp.links) {
            if (!l.door || l.floor != floor) continue;
            double d = rectDist(l, px, py - 8);
            if (d < bd) { bd = d; best = l; }
        }
        return best;
    }

    private void interact() {
        if (!frame.isDayActive()) return;
        punchT = 12;
        Floorplan.Spot i = nearestItem(76);
        if (toolboxFirst(i)) { openToolbox(); return; }
        if (i != null) { pickup(i); return; }
        Floorplan.Link d = nearestDoor();
        if (d != null) { toggleDoor(d); return; }
        say("Nothing to pick up or open here.");
    }
    private void doTaskFx() {
        if (!frame.isDayActive()) return;
        punchT = 12;
        frame.doTask();                    // GameFrame calls celebrate(...) when the task is finished
    }

    // ================= physics =================
    private boolean blocked(double x, double y) { return blocked(x, y, carAng); }
    private boolean blocked(double x, double y, double ang) {
        double l = x - PW, r = x + PW, t = y - PH, b = y;
        if (driving) { double[] e = carHalf(ang); double cy = y - CAR_DY; l = x - e[0]; r = x + e[0]; t = cy - e[1]; b = cy + e[1]; }
        int x0 = (int) Math.floor(l / T), x1 = (int) Math.floor((r - 0.01) / T), y0 = (int) Math.floor(t / T), y1 = (int) Math.floor((b - 0.01) / T);
        for (int a = x0; a <= x1; a++) for (int c = y0; c <= y1; c++) if (!fp.walk(floor, a, c)) return true;
        for (double[] bx : tireBoxes()) if (hits(bx, l, r, t, b)) return true;
        for (Floorplan.Prop p : fp.props) {
            if (p.room.floor != floor) continue;
            if (treeGone(p)) { for (double[] bx : stumpBoxes(p)) if (hits(bx, l, r, t, b)) return true; continue; }
            if (!p.solid) continue;
            if (p.type.equals("car") && !carParked()) continue;                   // the car is outside (or Robi is driving it)
            if (p.type.equals("drivecar") && !carOutside()) continue;
            double inset = p.type.equals("tree") || p.type.equals("palm") ? p.w * 0.36 : 2;
            double pl = p.x + inset, pr = p.x + p.w - inset, pt = p.type.equals("tree") || p.type.equals("palm") ? p.y + p.h * 0.62 : p.y + 2, pb = p.y + p.h - 2;
            if (r > pl && l < pr && b > pt && t < pb) return true;
        }
        for (Floorplan.Spec s : fp.specs) {                                   // task objects (doghouse, LPG tank, fence, ...)
            if (s.room.floor != floor) continue;
            double[] box = solidBox(s);
            if (box == null || !(r > box[0] && l < box[2] && b > box[1] && t < box[3])) continue;
            // if Robi is already standing inside it (e.g. the sandbags just appeared under him), let him walk out
            if (px + PW > box[0] && px - PW < box[2] && py > box[1] && py - PH < box[3]) continue;
            return true;
        }
        return false;
    }

    /** Collision box {left, top, right, bottom} of a task's object right now, or null if Robi can walk over it. */
    private double[] solidBox(Floorplan.Spec s) {
        Integer mode = Floorplan.SOLID_TASKS.get(s.task);
        if (mode == null) return null;
        if ((s.task.equals(VALUABLES) || s.task.equals(OUTDOOR)) && leftOf(s.task) == 0) return null;   // all carried away
        int state = st(s.task);                                               // 0 not today (not drawn), 1 pending, 2 done
        if (state == 0) return null;
        if (mode == Floorplan.SOLID_PENDING && state != 1) return null;
        if (mode == Floorplan.SOLID_DONE && state != 2) return null;
        return new double[]{s.x + 4, s.y + s.h * 0.35, s.x + s.w - 4, s.y + s.h - 2};   // like furniture: the base blocks
    }
    private void step(double dx, double dy) {
        int n = (int) Math.ceil(Math.max(Math.abs(dx), Math.abs(dy)));
        if (n == 0) return;
        double sx = dx / n, sy = dy / n;
        for (int i = 0; i < n; i++) { if (!blocked(px + sx, py + sy)) { px += sx; py += sy; } else break; }
    }

    void update() {
        if (modal != null) { if (modal.autoT > 0 && --modal.autoT == 0) modalChoose(0); return; }
        if (mini != null) { mini.update(); if (mini != null) handCursor = mini.wantsHand(); return; }   // the house is frozen behind it
        if (sleepT > 0) {                                                      // Robi is asleep on the charger: then the next day
            tick++;
            if (--sleepT == 0 && onSleep != null) onSleep.run();
            return;
        }
        if (blockT > 0) blockT--;
        tick++;
        if (toastT > 0) toastT--;
        if (punchT > 0) punchT--;
        if (emoteT > 0) emoteT--;
        if (bumpCool > 0) bumpCool--;
        if (moving) stillT = 0; else stillT++;
        if (roomChatCool > 0) roomChatCool--;
        if (--chatT <= 0) {                                                   // Robi says something every 6 to 12 seconds
            chatT = 360 + (int) (Math.random() * 360);
            if (emoteT == 0 && frame.isDayActive() && sleepT == 0) chat(randomLine(), null);
        }
        if (fadeT > 0) fadeT--;
        if (stairCool > 0) stairCool--;
        for (int i = popX.size() - 1; i >= 0; i--) {
            double[] p = popX.get(i); p[1] -= 0.8; p[2]--;
            if (p[2] <= 0) { popX.remove(i); popS.remove(i); }
        }
        if (mxH >= 0) {
            double x = wx(mxH), y = wy(myH);
            boolean overHud = sc(menuBtn).contains(mxH, myH) || sc(taskBtn).contains(mxH, myH) || sc(helpBtn).contains(mxH, myH) || (SHOW_TOUCH_CONTROLS && (fistBtn.contains(mxH, myH) || actBtn.contains(mxH, myH)));
            handCursor = spotAt(x, y) != null || doorAt(x, y) != null || overHud;
        }
        if (frame.isDayActive()) {
            boolean l = keys.contains(KeyEvent.VK_LEFT) || keys.contains(KeyEvent.VK_A) || mL;
            boolean r = keys.contains(KeyEvent.VK_RIGHT) || keys.contains(KeyEvent.VK_D) || mR;
            boolean u = keys.contains(KeyEvent.VK_UP) || keys.contains(KeyEvent.VK_W) || mU;
            boolean d = keys.contains(KeyEvent.VK_DOWN) || keys.contains(KeyEvent.VK_S) || mD;
            double ix = (r ? 1 : 0) - (l ? 1 : 0), iy = (d ? 1 : 0) - (u ? 1 : 0);
            if (ix != 0 && iy != 0) { ix *= 0.7071; iy *= 0.7071; }
            moving = ix != 0 || iy != 0;
            if (ix != 0) facing = ix < 0 ? -1 : 1;
            if (moving) { double ll = Math.hypot(ix, iy); lookX = ix / ll; lookY = iy / ll; }
            double ox = px, oy = py;
            double sp = driving ? SPEED * 1.5 : SPEED * carrySpeed();
            if (driving && moving) {                                          // the car turns smoothly toward where you steer
                double ta = Math.atan2(iy, ix), da = ta - carAng;
                while (da > Math.PI) da -= 2 * Math.PI;
                while (da < -Math.PI) da += 2 * Math.PI;
                double na = carAng + Math.max(-0.12, Math.min(0.12, da));
                if (!blocked(px, py, na)) carAng = na;
            }
            step(ix * sp, 0); step(0, iy * sp);
            if (moving && Math.hypot(px - ox, py - oy) < sp * Math.hypot(ix, iy) * 0.45) { if (blockT == 0 && bumpCool <= 0) { chat(bumpLine(ix, iy), "no"); bumpCool = 150; } blockT = 22; }   // pushing into a wall / closed door
        } else moving = false;

        autoCloseDoors();
        // which room are we in?
        for (Floorplan.Room r : fp.rooms) if (r.floor == floor && r.has(px, py - 4)) {
            if (cur != r) {
                cur = r; updateVisibility();
                String rl = roomLine(r.name);                                   // sometimes Robi comments on the room
                if (rl != null && roomChatCool == 0 && emoteT == 0 && Math.random() < 0.35 && frame.isDayActive()) { chat(rl, null); roomChatCool = 900; }
            }
            break;
        }
        game.getPlayer().moveTo(cur.name);

        // stairs: walk onto them to change floor
        if (stairCool == 0 && frame.isDayActive())
            for (Floorplan.Stair s : fp.stairs)
                if (s.room.floor == floor && px > s.x && px < s.x + s.w && py > s.y && py < s.y + s.h) {
                    boolean up = s.dest.floor > floor;
                    floor = s.dest.floor; px = s.ax; py = s.ay; cur = s.dest; stairCool = 50; fadeT = 22;
                    for (Floorplan.Room r : fp.rooms) r.alpha = 0;
                    updateVisibility(); for (Floorplan.Room r : vis) r.alpha = 1;
                    break;
                }

        // fade rooms in and out
        for (Floorplan.Room r : fp.rooms) {
            float target = r.floor == floor && vis.contains(r) ? 1f : 0f;
            r.alpha += (target - r.alpha) * 0.16f;
            if (Math.abs(target - r.alpha) < 0.01f) r.alpha = target;
        }
        updateCamera();
    }

    private void updateCamera() {
        double minX = 1e9, minY = 1e9, maxX = -1e9, maxY = -1e9;
        for (Floorplan.Room r : vis) {
            minX = Math.min(minX, (r.x - 1) * T); minY = Math.min(minY, (r.y - 1) * T);
            maxX = Math.max(maxX, (r.x + r.w + 1) * T); maxY = Math.max(maxY, (r.y + r.h + 1) * T);
        }
        double bw = maxX - minX, bh = maxY - minY;
        double fit = Math.min((W - 240) / bw, (H - 120) / bh);
        boolean priv = isPrivate(cur);
        double z = priv ? Math.max(1.0, Math.min(2.0, fit)) : (fit >= 1.0 ? Math.min(1.5, fit) : 1.0);
        z = Math.min(2.4, z * zoomMul);
        double vw = W / z, vh = H / z, tx, ty;
        if (vw >= bw + 100) tx = (minX + maxX) / 2; else tx = Math.max(minX + vw / 2 - 60, Math.min(maxX - vw / 2 + 60, px));
        if (vh >= bh + 60) ty = (minY + maxY) / 2; else ty = Math.max(minY + vh / 2 - 40, Math.min(maxY - vh / 2 + 40, py - 20));
        if (!camInit) { camX = tx; camY = ty; camZ = z; camInit = true; }
        else { camX += (tx - camX) * 0.14; camY += (ty - camY) * 0.14; camZ += (z - camZ) * 0.10; }
    }

    // ----- menu panel -----
    private static final String[] MENU_ROWS = {"Resume", "Settings", "How to play", "Hints", "Damage Markers", "Rain", "Restart Game", "Quit"};
    private static final int MPW = 580, MPH = 420, MPX = (W - MPW) / 2, MPY = (H - MPH) / 2;
    /** The left-hand buttons are drawn at 72% size around their top-left corner; this gives the matching tap area. */
    private static final double K = 0.58;
    private Rectangle sc(Rectangle r) { return new Rectangle((int) Math.round(12 + (r.x - 12) * K), (int) Math.round(64 + (r.y - 64) * K), (int) Math.round(r.width * K), (int) Math.round(r.height * K)); }
    private Rectangle menuRow(int i) {
        int col = i < 3 ? 0 : i < 6 ? 1 : i - 6, row = i < 6 ? i % 3 : 3;
        return new Rectangle(MPX + 52 + col * 250, MPY + 128 + row * 64 + (row == 3 ? 14 : 0), 226, 50);
    }
    private void menuAction(int i) {
        switch (i) {
            case 0: menuOpen = false; break;
            case 1: menuOpen = false; clearKeys(); openSettings(); break;          // the Settings window (with Save)
            case 2: menuOpen = false; helpOpen = true; break;
            case 3: showHints = !showHints; break;
            case 4: showMarkers = !showMarkers; break;
            case 5: rainOn = !rainOn; break;
            case 6: menuOpen = false; showConfirm("Restart the game from Day 1?", "Restart", "Cancel", k -> { if (k == 0) frame.restart(); }); break;
            default: menuOpen = false; showConfirm("Quit to the main menu?", "Quit", "Cancel", k -> { if (k == 0) frame.quit(); });
        }
    }

    private Rectangle tab() { return expanded ? new Rectangle(W / 2 - 38, GY - 52, 76, 26) : new Rectangle(W / 2 - 38, H - 26, 76, 26); }
    // ================= small drawing helpers =================
    private Color c(int rgb) { return new Color(rgb); }
    private Color c(int rgb, int a) { return new Color((a << 24) | (rgb & 0xFFFFFF), true); }
    private int shade(int rgb, double f) {
        int r = (int) Math.min(255, ((rgb >> 16) & 255) * f), g = (int) Math.min(255, ((rgb >> 8) & 255) * f), b = (int) Math.min(255, (rgb & 255) * f);
        return (r << 16) | (g << 8) | b;
    }
    private void rr(Graphics2D g, int rgb, double x, double y, double w, double h, double arc) {
        g.setColor(c(rgb)); g.fill(new RoundRectangle2D.Double(x, y, w, h, arc, arc));
    }
    private void gr(Graphics2D g, double x, double y, double w, double h, int top, int bot, double arc) {
        g.setPaint(new GradientPaint((float) x, (float) y, c(top), (float) x, (float) (y + h), c(bot)));
        g.fill(new RoundRectangle2D.Double(x, y, w, h, arc, arc));
    }
    private void ov(Graphics2D g, int rgb, double x, double y, double w, double h) { g.setColor(c(rgb)); g.fill(new Ellipse2D.Double(x, y, w, h)); }
    private void ova(Graphics2D g, int rgb, int a, double x, double y, double w, double h) { g.setColor(c(rgb, a)); g.fill(new Ellipse2D.Double(x, y, w, h)); }
    private void line(Graphics2D g, int rgb, float w, double x1, double y1, double x2, double y2) {
        g.setColor(c(rgb)); g.setStroke(new BasicStroke(w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(new Line2D.Double(x1, y1, x2, y2)); g.setStroke(new BasicStroke(1f));
    }
    private void otext(Graphics2D g, String s, float x, float y, Font f, int fill) {
        g.setFont(f);
        g.setColor(new Color(15, 25, 45));
        for (int dx = -2; dx <= 2; dx += 2) for (int dy = -2; dy <= 2; dy += 2) if (dx != 0 || dy != 0) g.drawString(s, x + dx * 0.75f, y + dy * 0.75f);
        g.setColor(c(fill)); g.drawString(s, x, y);
    }
    private void octext(Graphics2D g, String s, float cx, float y, Font f, int fill) {
        g.setFont(f); otext(g, s, cx - g.getFontMetrics().stringWidth(s) / 2f, y, f, fill);
    }
    /** Pulsing red box + "!" badge: marks a pending problem (stronger when its task is selected). */
    private void glow(Graphics2D g, double x, double y, double w, double h, String task) {
        if (st(task) != 1 || !showMarkers) return;
        Task s = getSelected();
        boolean selT = s != null && s.getName().equals(task);
        double pulse = 0.5 + 0.5 * Math.sin(tick * 0.12);
        int a = selT ? (int) (130 + 110 * pulse) : (int) (70 + 70 * pulse);
        g.setColor(new Color(255, 70, 50, selT ? (int) (30 + 30 * pulse) : 12));
        g.fill(new RoundRectangle2D.Double(x, y, w, h, 10, 10));
        Stroke old = g.getStroke();
        g.setColor(new Color(255, 80, 60, a));
        g.setStroke(new BasicStroke(selT ? 3f : 2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{8f, 6f}, (float) (tick * 0.5)));
        g.draw(new RoundRectangle2D.Double(x, y, w, h, 10, 10));
        g.setStroke(old);
        double bx = x + w / 2, by = y - 14 - (selT ? Math.abs(Math.sin(tick * 0.15)) * 8 : 0);
        g.setColor(Color.WHITE); g.fill(new Ellipse2D.Double(bx - 10, by - 10, 20, 20));
        g.setColor(new Color(220, 40, 40)); g.fill(new Ellipse2D.Double(bx - 8, by - 8, 16, 16));
        g.setFont(new Font("SansSerif", Font.BOLD, 14)); g.setColor(Color.WHITE); g.drawString("!", (float) bx - 2.5f, (float) by + 5);
    }

    // ================= painting =================
    /** Draws one frame in logical 960x540 coordinates (the caller handles scaling to the screen). */
    public void paint(Graphics2D g) {
        render(g);
        if (mini != null) mini.draw(g);
        if (mapOpen) drawMap(g);
        if (setOpen) drawSmall(g, () -> drawSettings(g));
        if (sleepT > 0) drawSleep(g);
        if (boxOpen) drawToolbox(g);
        if (menuOpen) drawSmall(g, () -> drawMenu(g));                        // menu / How to play sit on top of everything
        if (helpOpen) drawHelp(g);
        if (modal != null) { if (modal.rows != null) drawSmall(g, () -> drawDayCard(g)); else drawModal(g); }
    }

    private void render(Graphics2D g) {
        int day = Math.max(1, game.getDay());
        g.setGlobalAlpha(1);
        g.setColor(c(0x0E0A18)); g.fillRect(0, 0, W, H);
        g.setColor(new Color(255, 255, 255, 10));                           // faint dots in the dark, so the void is not flat
        for (int i = 0; i < 46; i++) g.fillRect((i * 211) % W, (i * 127 + 40) % H, 2, 2);
        AffineTransform old = g.getTransform();
        g.translate(W / 2.0, H / 2.0); g.scale(camZ, camZ); g.translate(-camX, -camY);
        drawTiles(g);
        drawLinks(g);
        drawFlat(g);
        drawObjects(g);
        g.setGlobalAlpha(1);
        if (game.isPowerOut()) drawDark(g);
        for (int i = 0; i < popX.size(); i++) {
            double[] p = popX.get(i);
            otext(g, popS.get(i), (float) p[0] - 14, (float) p[1], new Font("SansSerif", Font.BOLD, 20), 0xFFE060);
        }
        g.setTransform(old);
        g.setColor(new Color(15, 25, 60, Math.min(90, day * 11)));
        g.fillRect(0, 0, W, H);
        if (rainOn && cur != null && cur.outdoor) drawRain(g, day);              // rain only shows while Robi is outside
        if (fadeT > 0) { g.setColor(new Color(8, 6, 16, Math.min(255, fadeT * 12))); g.fillRect(0, 0, W, H); }
        drawHud(g);
        if (tasksOpen) drawMission(g);
    }

    // ---------------- rain: only outside the house ----------------
    private static double rnd(int i, int salt) {                                    // fixed "random" 0..1 for drop i
        long h = (i * 2654435761L + salt * 40503L) ^ 0x5DEECE66DL;
        h ^= (h >>> 13); h *= 0x9E3779B97F4A7C15L; h ^= (h >>> 29);
        return ((h >>> 11) & 0xFFFFF) / (double) 0xFFFFF;
    }
    /** Is this point on the screen over the inside of the house (rooms or walls) on the floor we are looking at? */
    private boolean indoorAt(double sx, double sy, List<double[]> rects) {
        double wx = camX + (sx - W / 2.0) / camZ, wy = camY + (sy - H / 2.0) / camZ;
        for (double[] r : rects) if (wx >= r[0] && wx < r[0] + r[2] && wy >= r[1] && wy < r[1] + r[3]) return true;
        return false;
    }
    /** Rain that looks like rain: two layers of slanted streaks (far = thin and slow, near = long and fast) and little
     *  splashes on the ground. It gets heavier every day, and none of it falls inside the house. */
    private void drawRain(Graphics2D g, int day) {
        List<double[]> rects = darkRects(floor);
        double wind = 0.28 + day * 0.03;                                              // the streaks lean more as the storm grows
        int[][] layers = {{40 + day * 22, 9, 1}, {18 + day * 12, 17, 2}};              // {count, length, layer}
        for (int[] L : layers) {
            boolean near = L[2] == 2;
            float lw = near ? 1.5f : 0.9f;
            for (int i = 0; i < L[0]; i++) {
                int id = i + (near ? 5000 : 0);
                double len = L[1] * (0.7 + rnd(id, 1) * 0.6) * (near ? 1 + day * 0.05 : 1);
                double speed = (near ? 13 : 8) * (0.85 + rnd(id, 2) * 0.3);
                double span = H + len + 40;
                double y = (rnd(id, 3) * span + tick * speed) % span - len - 20;
                double x = ((rnd(id, 4) * (W + 120) - tick * speed * wind) % (W + 120) + (W + 120)) % (W + 120) - 60;
                double x2 = x - len * wind, y2 = y + len;
                if (indoorAt(x, y, rects) || indoorAt(x2, y2, rects)) continue;     // no rain inside the house
                int a = (int) ((near ? 120 : 70) * (0.6 + rnd(id, 5) * 0.4));
                g.setColor(new Color(200, 218, 245, a)); g.setStroke(new BasicStroke(lw, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Line2D.Double(x, y, x2, y2));
                g.setColor(new Color(235, 244, 255, Math.min(255, a + 60)));              // brighter tip
                g.draw(new Line2D.Double(x2 + len * wind * 0.25, y2 - len * 0.25, x2, y2));
            }
        }
        int splashes = 8 + day * 5, period = 26;
        for (int i = 0; i < splashes; i++) {                                            // little splashes on the ground
            int life = (tick + (int) (rnd(i, 6) * period)) % period, cycle = (tick + (int) (rnd(i, 6) * period)) / period;
            double sx = rnd(i * 31 + cycle, 7) * W, sy = rnd(i * 17 + cycle, 8) * H;
            if (indoorAt(sx, sy, rects)) continue;
            double t = life / (double) period, rw = 3 + t * 11, rh = rw * 0.35;
            int a = (int) (150 * (1 - t));
            g.setColor(new Color(215, 230, 255, a)); g.setStroke(new BasicStroke(1.1f));
            g.draw(new Ellipse2D.Double(sx - rw / 2, sy - rh / 2, rw, rh));
            if (t < 0.45) {                                                            // two tiny droplets jumping up
                double up = Math.sin(t / 0.45 * Math.PI) * 5;
                g.fill(new Ellipse2D.Double(sx - 4 - t * 6, sy - up - 1, 2, 2));
                g.fill(new Ellipse2D.Double(sx + 3 + t * 6, sy - up * 0.8 - 1, 2, 2));
            }
        }
        g.setStroke(new BasicStroke(1f));
    }

    /** Power outage: everything is dark except a small glow around Robi, or the flashlight beam where he walks. */
    /** The inside of the house on each floor as non-overlapping rectangles (pixels): only these go dark. */
    private final List<double[]>[] darkRects = new List[3];
    private List<double[]> darkRects(int f) {
        if (darkRects[f] != null) return darkRects[f];
        List<double[]> out = new ArrayList<>();
        int x0 = 99999, y0 = 99999, x1 = -99999, y1 = -99999;
        for (Floorplan.Room r : fp.rooms) if (r.floor == f && !r.outdoor) { x0 = Math.min(x0, r.x - 1); y0 = Math.min(y0, r.y - 1); x1 = Math.max(x1, r.x + r.w + 1); y1 = Math.max(y1, r.y + r.h + 1); }
        if (x0 < x1) {
            List<int[]> open = new ArrayList<>();                          // runs still growing downward: {start, end, topRow}
            for (int ty = y0; ty <= y1; ty++) {
                List<int[]> runs = new ArrayList<>();
                if (ty < y1) {
                    int st = -1;
                    for (int tx = x0; tx <= x1; tx++) {
                        boolean in = tx < x1 && !outdoorTile(f, tx, ty);
                        if (in && st < 0) st = tx;
                        if (!in && st >= 0) { runs.add(new int[]{st, tx}); st = -1; }
                    }
                }
                List<int[]> still = new ArrayList<>();
                for (int[] o : open) {                                      // same run as the row above: make it taller
                    boolean cont = false;
                    for (int[] r : runs) if (r[0] == o[0] && r[1] == o[1]) { cont = true; r[0] = Integer.MIN_VALUE; }
                    if (cont) still.add(o); else out.add(new double[]{o[0] * T, o[2] * T, (o[1] - o[0]) * T, (ty - o[2]) * T});
                }
                for (int[] r : runs) if (r[0] != Integer.MIN_VALUE) still.add(new int[]{r[0], r[1], ty});
                open = still;
            }
        }
        return darkRects[f] = out;
    }
    private boolean outdoorTile(int f, int tx, int ty) {
        for (Floorplan.Room r : fp.rooms) if (r.floor == f && r.outdoor && tx >= r.x && tx < r.x + r.w && ty >= r.y && ty < r.y + r.h) return true;
        return false;
    }
    /** Power outage: every indoor room is dark (the same darkness everywhere, no flicker); the yards, driveway and roof stay lit.
     *  Drawn as one shape per layer: the indoor rectangles minus the light around Robi (no clipping). */
    private void drawDark(Graphics2D g) {
        List<double[]> rects = darkRects(floor);
        if (rects.isEmpty()) return;
        double cx = px, cy = py - SH * 0.45, ang = Math.atan2(lookY, lookX);
        boolean lit = isFlashlightOn();
        int layers = lit ? 5 : 1;                                             // flashlight: soft-edged beam; none: one plain circle
        for (int k = 0; k < layers; k++) {
            double grow = 1 + k * 0.16;
            List<double[]> hole = new ArrayList<>();
            double r = (lit ? 44 : 58) * grow;
            if (lit) {
                double L = 300 * grow, hw = 0.36 + k * 0.05;
                for (int i = 0; i <= 12; i++) { double a = ang - hw + 2 * hw * i / 12; hole.add(new double[]{cx + Math.cos(a) * L, cy + Math.sin(a) * L}); }
                for (int i = 0; i <= 24; i++) { double a = ang + hw + (2 * Math.PI - 2 * hw) * i / 24; hole.add(new double[]{cx + Math.cos(a) * r, cy + Math.sin(a) * r}); }
            } else for (int i = 0; i < 32; i++) { double a = 2 * Math.PI * i / 32; hole.add(new double[]{cx + Math.cos(a) * r, cy + Math.sin(a) * r}); }
            double area = 0;                                                  // the hole winds the other way round
            for (int i = 0; i < hole.size(); i++) { double[] a = hole.get(i), b = hole.get((i + 1) % hole.size()); area += a[0] * b[1] - b[0] * a[1]; }
            if (area > 0) Collections.reverse(hole);
            Path2D p = new Path2D.Double();
            for (double[] q0 : rects) {                                       // each dark rectangle, minus the part of the light that falls on it
                double[] q = onScreen(q0);                                    // only the part that is on the screen (keeps the shape small at any zoom)
                if (q == null) continue;
                p.moveTo(q[0], q[1]); p.lineTo(q[0] + q[2], q[1]); p.lineTo(q[0] + q[2], q[1] + q[3]); p.lineTo(q[0], q[1] + q[3]); p.closePath();
                List<double[]> cut = clipPoly(hole, q[0], q[1], q[0] + q[2], q[1] + q[3]);
                if (cut.size() >= 3) { for (int i = 0; i < cut.size(); i++) { double[] c = cut.get(i); if (i == 0) p.moveTo(c[0], c[1]); else p.lineTo(c[0], c[1]); } p.closePath(); }
            }
            g.setColor(new Color(4, 6, 16, lit ? 108 : 238)); g.fill(p);
        }
        if (lit) {                                                            // warm beam
            g.setGlobalAlpha(0.10);
            g.setColor(c(0xFFF0A0));
            Path2D b = new Path2D.Double(); b.moveTo(cx, cy);
            for (int i = 0; i <= 10; i++) { double a = ang - 0.36 + 0.72 * i / 10; b.lineTo(cx + Math.cos(a) * 300, cy + Math.sin(a) * 300); }
            b.closePath(); g.fill(b);
            g.setGlobalAlpha(1);
        }
    }
    /** The part of a dark rectangle that is on the screen right now (plus a small margin), or null if none of it is.
     *  Drawing the darkness only where the camera looks keeps it the same size at every zoom level, so it is drawn
     *  every frame in every room (a huge shape could be skipped by the graphics card when zoomed in on a small room). */
    private double[] onScreen(double[] q) {
        double hw = W / (2.0 * camZ) + 16, hh = H / (2.0 * camZ) + 16;
        double x0 = Math.max(q[0], camX - hw), y0 = Math.max(q[1], camY - hh);
        double x1 = Math.min(q[0] + q[2], camX + hw), y1 = Math.min(q[1] + q[3], camY + hh);
        if (x1 <= x0 || y1 <= y0) return null;
        return new double[]{x0, y0, x1 - x0, y1 - y0};
    }
    /** Cuts a polygon down to the part inside a rectangle (Sutherland-Hodgman); keeps the polygon's winding. */
    private static List<double[]> clipPoly(List<double[]> in, double x0, double y0, double x1, double y1) {
        List<double[]> pts = in;
        for (int e = 0; e < 4 && !pts.isEmpty(); e++) {
            List<double[]> out = new ArrayList<>();
            for (int i = 0; i < pts.size(); i++) {
                double[] a = pts.get(i), b = pts.get((i + 1) % pts.size());
                boolean ia = inside(a, e, x0, y0, x1, y1), ib = inside(b, e, x0, y0, x1, y1);
                if (ia) out.add(a);
                if (ia != ib) out.add(cross(a, b, e, x0, y0, x1, y1));
            }
            pts = out;
        }
        return pts;
    }
    private static boolean inside(double[] p, int e, double x0, double y0, double x1, double y1) {
        return e == 0 ? p[0] >= x0 : e == 1 ? p[0] <= x1 : e == 2 ? p[1] >= y0 : p[1] <= y1;
    }
    private static double[] cross(double[] a, double[] b, int e, double x0, double y0, double x1, double y1) {
        if (e < 2) { double x = e == 0 ? x0 : x1, t = (x - a[0]) / (b[0] - a[0]); return new double[]{x, a[1] + t * (b[1] - a[1])}; }
        double y = e == 2 ? y0 : y1, t = (y - a[1]) / (b[1] - a[1]); return new double[]{a[0] + t * (b[0] - a[0]), y};
    }

    private float tileAlpha(int tx, int ty) {
        float a = 0;
        for (Floorplan.Room r : fp.rooms) if (r.floor == floor && r.alpha > a && r.ring(tx, ty)) a = r.alpha;
        return a;
    }
    private Floorplan.Room roomAt(int tx, int ty) {
        for (Floorplan.Room r : fp.rooms) if (r.floor == floor && tx >= r.x && tx < r.x + r.w && ty >= r.y && ty < r.y + r.h) return r;
        return null;
    }
    private int hash(int a, int b) { return (a * 73856093 ^ b * 19349663) & 0x7fffffff; }

    private void drawTiles(Graphics2D g) {
        double hw = W / 2.0 / camZ + T, hh = H / 2.0 / camZ + T;
        int x0 = Math.max(0, (int) Math.floor((camX - hw) / T)), x1 = Math.min(Floorplan.GW - 1, (int) Math.ceil((camX + hw) / T));
        int y0 = Math.max(0, (int) Math.floor((camY - hh) / T)), y1 = Math.min(Floorplan.GH - 1, (int) Math.ceil((camY + hh) / T));
        for (int ty = y0; ty <= y1; ty++) for (int tx = x0; tx <= x1; tx++) {
            int k = fp.kind[floor][tx][ty];
            if (k == Floorplan.VOID) continue;
            float a = tileAlpha(tx, ty);
            if (a < 0.01f) continue;
            g.setGlobalAlpha(a);
            double x = tx * T, y = ty * T;
            if (k == Floorplan.FLOOR || k == Floorplan.OPEN) {
                Floorplan.Room r = roomAt(tx, ty);
                if (r == null) {                                               // doorway / archway: take the nicer neighbour
                    Floorplan.Room best = null;
                    for (Floorplan.Room q : fp.rooms) if (q.floor == floor && q.ring(tx, ty) && (best == null || q.alpha > best.alpha)) best = q;
                    r = best;
                }
                if (r != null) floorTile(g, r.style, tx, ty);
            } else {
                boolean outAll = true, roofEdge = false;
                for (Floorplan.Room r : fp.rooms) if (r.floor == floor && r.ring(tx, ty)) { if (!r.outdoor) outAll = false; if (r.style == 11) roofEdge = true; }
                if (roofEdge) {                                                       // edge of the roof: a gutter, with the sky beyond
                    g.setColor(c(0x5A606A)); g.fill(new Rectangle2D.Double(x, y, T, T));
                    g.setColor(c(0x8A929C)); g.fillRect((int) x, (int) y + 4, T, 6);
                    g.setColor(c(0x3A3E46)); g.fillRect((int) x, (int) y + T - 6, T, 6);
                    continue;
                }
                Floorplan.Room s = ty + 1 < Floorplan.GH ? roomAt(tx, ty + 1) : null;
                boolean face = s != null && s.alpha > 0.01f;
                if (face) {
                    int base = outAll ? 0x4E8A3E : (s.outdoor ? 0xB5694A : Floorplan.FACE[s.style]);
                    g.setPaint(new GradientPaint(0, (float) y, c(Art.shade(base, 1.06)), 0, (float) (y + T), c(Art.shade(base, 0.92))));
                    g.fill(new Rectangle2D.Double(x, y, T, T));
                    if (outAll) { g.setColor(c(0x3A7430)); for (int q = 0; q < 4; q++) g.fillRect((int) x + q * 8 + 2, (int) y + 6, 4, 18); }
                    else if (s.outdoor) { g.setColor(c(0x8E4A32)); g.drawLine((int) x, (int) y + 10, (int) x + T, (int) y + 10); g.drawLine((int) x, (int) y + 21, (int) x + T, (int) y + 21); g.drawLine((int) x + 14 + (ty % 2) * 8, (int) y, (int) x + 14 + (ty % 2) * 8, (int) y + 10); }
                    g.setColor(c(Art.shade(base, 0.72))); g.fillRect((int) x, (int) y + T - 7, T, 7);                    // baseboard
                    g.setColor(c(Art.shade(base, 1.18))); g.fillRect((int) x, (int) y, T, 3);                          // top trim
                } else {
                    g.setColor(c(outAll ? 0x2F6A2A : Floorplan.WALLCAP)); g.fill(new Rectangle2D.Double(x, y, T, T));
                    g.setColor(c(outAll ? 0x4A8A3E : 0x57496A)); g.fillRect((int) x, (int) y, T, 5);
                    g.setColor(new Color(0, 0, 0, 50)); g.fillRect((int) x, (int) y + T - 4, T, 4);
                }
            }
        }
        g.setGlobalAlpha(1);
    }

    private void floorTile(Graphics2D g, int style, int tx, int ty) {
        double x = tx * T, y = ty * T;
        int[] col = Floorplan.FL[style];
        g.setColor(c(col[(tx + ty) & 1])); g.fill(new Rectangle2D.Double(x, y, T, T));
        int h = hash(tx, ty);
        switch (style) {
            case 0: case 2: case 6: case 7: case 10:                                          // wood planks
                g.setColor(new Color(90, 55, 20, 60)); g.drawLine((int) x, (int) y + 10, (int) x + T, (int) y + 10); g.drawLine((int) x, (int) y + 21, (int) x + T, (int) y + 21);
                g.drawLine((int) x + 6 + h % 20, (int) y, (int) x + 6 + h % 20, (int) y + 10); break;
            case 1: case 9: case 3:                                                           // tiles
                g.setColor(new Color(60, 70, 80, 50)); g.drawRect((int) x, (int) y, T, T);
                g.setColor(new Color(255, 255, 255, 60)); g.fillRect((int) x + 3, (int) y + 3, 8, 3); break;
            case 4: g.setColor(new Color(60, 60, 70, 40)); g.fillRect((int) x + h % 20, (int) y + (h / 7) % 20, 6, 3); g.drawLine((int) x, (int) y, (int) x + T, (int) y); break;
            case 5: g.setColor(new Color(30, 90, 30, 80)); g.fillRect((int) x + h % 24, (int) y + (h / 5) % 24, 3, 6); g.fillRect((int) x + (h / 3) % 26, (int) y + (h / 11) % 26, 3, 5);
                if (h % 17 == 0) { g.setColor(c(0xF8E060)); g.fillOval((int) x + h % 20 + 4, (int) y + (h / 3) % 20 + 4, 4, 4); } break;
            case 11:                                                                           // roof shingles: rows of rounded tiles
                g.setColor(new Color(60, 20, 10, 90)); g.drawLine((int) x, (int) y + 15, (int) x + T, (int) y + 15); g.drawLine((int) x, (int) y + 31, (int) x + T, (int) y + 31);
                g.drawLine((int) x + (ty % 2) * 16, (int) y, (int) x + (ty % 2) * 16, (int) y + 15); g.drawLine((int) x + 8 + (ty % 2) * 8, (int) y + 16, (int) x + 8 + (ty % 2) * 8, (int) y + 31);
                g.setColor(new Color(255, 200, 170, 40)); g.fillRect((int) x + 2, (int) y + 2, T - 4, 3); break;
            case 12:                                                                           // road: asphalt, dashed yellow centre line, white edge lines
                g.setColor(new Color(255, 255, 255, 18)); g.fillRect((int) x + h % 24, (int) y + (h / 5) % 24, 3, 2);
                if (tx == Floorplan.ROAD_MID && ty % 2 == 0) { g.setColor(c(0xF0C020)); g.fillRect((int) x + 13, (int) y + 4, 6, 22); }
                if (tx == Floorplan.ROAD_MID - 2) { g.setColor(c(0xE8E8E8)); g.fillRect((int) x + 3, (int) y, 3, T); }
                if (tx == Floorplan.ROAD_MID + 2) { g.setColor(c(0xE8E8E8)); g.fillRect((int) x + T - 6, (int) y, 3, T); }
                break;
            default: break;
        }
    }

    private void drawLinks(Graphics2D g) {
        for (Floorplan.Link l : fp.links) {
            if (l.floor != floor) continue;
            float a = Math.max(l.a.alpha, l.b.alpha);
            if (a < 0.01f) continue;
            g.setGlobalAlpha(a);
            double x = l.x * T, y = l.y * T, w = l.w * T, h = l.h * T;
            if (l.door && (l.a.name.equals("Driveway") || l.b.name.equals("Driveway"))) Art.garageDoor(g, x, y, w, h, l.open);
            else if (l.door) {
                Art.door(g, x, y, w, h, l.horiz(), l.open);
                if (isBroken(l)) {                                                // boarded-up broken door: two crossed planks
                    Art.ln(g, 0x5A3A1E, 7f, x - 2, y - 2, x + w + 2, y + h + 2); Art.ln(g, 0x5A3A1E, 7f, x + w + 2, y - 2, x - 2, y + h + 2);
                    Art.ln(g, 0xA87A4A, 4f, x - 2, y - 2, x + w + 2, y + h + 2); Art.ln(g, 0xA87A4A, 4f, x + w + 2, y - 2, x - 2, y + h + 2);
                }
            }
            else {
                g.setColor(new Color(0, 0, 0, 40));
                if (l.horiz()) g.fill(new Rectangle2D.Double(x, y + h / 2 - 3, w, 6)); else g.fill(new Rectangle2D.Double(x + w / 2 - 3, y, 6, h));
            }
        }
        g.setGlobalAlpha(1);
    }

    /** Rugs, stair steps, paths: lying flat on the floor, drawn under everything that stands. */
    private void drawFlat(Graphics2D g) {
        for (Floorplan.Prop p : fp.props) {
            if (p.room.floor != floor || p.solid || p.room.alpha < 0.01f) continue;
            g.setGlobalAlpha(p.room.alpha); Art.prop(g, p, tick, p.type.equals("dogbed") ? st(DOG) : p.type.equals("dropzone") ? zoneState(VALUABLES) : p.type.equals("outdoorzone") ? zoneState(OUTDOOR) : p.type.equals("tirezone") ? roofState() : p.type.equals("tirepile") ? tirePile() : p.type.equals("parkspot") ? (st(CAR) == 1 ? 1 : 0) : p.type.equals("leak") ? (st("Patch ceiling damage") == 1 ? 1 : 0) : p.type.equals("charger") ? (allTasksDone() ? 1 : 0) + (sleepT > 0 ? 2 : 0) : 0);
        }
        if (st(OUTDOOR) == 1) {                                              // chair, ball and bucket blown around the Front Yard
            Floorplan.Room fy = fp.get("Front Yard");
            if (fy.floor == floor && fy.alpha > 0.01f) {
                g.setGlobalAlpha(fy.alpha);
                for (int i = 0; i < 3; i++) if (!outTaken[i]) {
                    double[] c = outdoorAt(i);
                    Art.carryGlow(g, c[0], c[1] + 6, 30, tick);
                    Art.outdoor(g, OUTDOOR_ITEMS[i], c[0], c[1], 1.15);
                }
            }
        }
        if (st(VALUABLES) == 1)                                               // TV, trunk and box scattered around the ground floor
            for (int i = 0; i < 3; i++) if (!valTaken[i]) {
                Floorplan.Room r = fp.get(VAL_ROOMS[i]);
                if (r.floor != floor || r.alpha < 0.01f) continue;
                g.setGlobalAlpha(r.alpha);
                double[] c = valuableAt(i);
                Art.carryGlow(g, c[0], c[1] + 6, 30, tick);
                Art.valuable(g, VALUABLE_ITEMS[i], c[0], c[1], 1.5);
            }
        for (Floorplan.Spec s : fp.specs) {                                  // task objects Robi can walk over: always under him
            if (s.room.floor != floor || s.room.alpha < 0.01f || st(s.task) == 0 || !groundSpec(s)) continue;
            g.setGlobalAlpha(s.room.alpha); drawSpec(g, s);
        }
        g.setGlobalAlpha(1);
    }

    /** A task object; carry tasks only show the pieces that are still waiting to be picked up. */
    private void drawSpec(Graphics2D g, Floorplan.Spec s) {
        int state = s.task.equals(DOG) && isCarryingDog() ? 2 : st(s.task);   // carried away: empty doghouse
        if (s.task.equals(VALUABLES)) { /* the valuables lie scattered around the ground floor (drawn with the ground) */ }
        else if (s.task.equals(OUTDOOR)) { /* the items lie scattered around the yard (drawn with the ground) */ }
        else if (s.task.equals(KIT) && state == 2 && (carryingFor(EXIT) || st(EXIT) == 2)) { /* the packed kit was carried to the exit */ }
        else Art.problem(g, s.task, state, s.x, s.y, s.w, s.h, tick);
    }

    /** Drop spot of a carry task: -1 hidden, else how many pieces are already there. */
    private int zoneState(String task) {
        int s = st(task);
        if (task.equals(OUTDOOR)) return s == 0 ? -1 : s == 2 ? 7 : outHere;
        return s == 0 ? -1 : s == 2 ? carryItems(task).length : movedOf(task);
    }
    /** Tire marks on the roof: -1 hidden, else a bit mask of the marks that have a tire. */
    private int roofState() {
        int s = st(ROOF);
        if (s == 0) return -1;
        if (s == 2) return 7;
        int m = 0; for (int i = 0; i < 3; i++) if (roofFilled[i]) m |= 1 << i;
        return m;
    }
    /** Tires still lying in the backyard. */
    private int tirePile() {
        int s = st(ROOF);
        if (s == 2) return 0;
        return s == 0 ? 3 : leftOf(ROOF) + 100;                             // +100: glow, carry these!
    }
    /** Collision boxes {l, t, r, b} of the tire stack and of tires already on the roof. */
    private List<double[]> tireBoxes() {
        List<double[]> l = new ArrayList<>();
        Floorplan.Prop p = prop("tirepile");
        if (p.room.floor == floor && tirePile() % 100 > 0) { double tx = p.x + p.w / 2, ty = p.y + p.h * 0.72; l.add(new double[]{tx - 24, ty - 14, tx + 24, ty + 16}); }
        int m = roofState();
        if (m > 0 && prop("tirezone").room.floor == floor) { double[][] mk = roofMarks(); for (int i = 0; i < 3; i++) if ((m & (1 << i)) != 0) l.add(new double[]{mk[i][0] - 24, mk[i][1] - 4, mk[i][0] + 24, mk[i][1] + 24}); }
        return l;
    }
    /** Stump and logs left after the large tree is removed (Robi can't walk through them). */
    private List<double[]> stumpBoxes(Floorplan.Prop p) {
        double x = p.x, y = p.y, w = p.w, h = p.h, sx = x + w * 0.38, sy = y + h * 0.5;
        List<double[]> l = new ArrayList<>();
        l.add(new double[]{sx, sy + 4, sx + 40, sy + 26});
        l.add(new double[]{x + w * 0.08, y + h * 0.78, x + w * 0.08 + 66, y + h * 0.78 + 13});
        l.add(new double[]{x + w * 0.6, y + h * 0.84, x + w * 0.6 + 60, y + h * 0.84 + 13});
        return l;
    }
    private boolean hits(double[] b, double l, double r, double t, double bt) {
        if (!(r > b[0] && l < b[2] && bt > b[1] && t < b[3])) return false;
        return !(px + PW > b[0] && px - PW < b[2] && py > b[1] && py - PH < b[3]);   // already standing inside it: let him walk out
    }

    /** A task object Robi can walk over (not solid, not sitting on furniture): drawn flat on the floor. */
    private boolean groundSpec(Floorplan.Spec s) {
        if (s.task.equals("Prune tree branches")) return st(s.task) == 2;          // the cut branches lie on the grass: Robi walks over them
        if (solidBox(s) != null) return false;
        for (Floorplan.Prop p : fp.props)
            if (p.solid && p.room == s.room && !treeGone(p) && p.x < s.x + s.w - 3 && p.x + p.w > s.x + 3 && p.y < s.y + s.h - 3 && p.y + p.h > s.y + 3) return false;   // really on top of furniture (not just touching)
        return true;
    }

    private static final class Dr {
        final double key; final int type; final Object ref; final float alpha;
        Dr(double key, int type, Object ref, float alpha) { this.key = key; this.type = type; this.ref = ref; this.alpha = alpha; }
    }
    private void drawObjects(Graphics2D g) {
        List<Dr> list = new ArrayList<>();
        for (Floorplan.Prop p : fp.props) if (p.room.floor == floor && p.solid && p.room.alpha > 0.01f && !(p.type.equals("car") && !carParked()) && !(p.type.equals("drivecar") && !carOutside())) list.add(new Dr(treeGone(p) ? p.y + p.h * 0.5 + 28 : p.y + p.h, 0, p, p.room.alpha));   // a cut tree: sort by the stump
        for (Floorplan.Spec s : fp.specs) if (s.room.floor == floor && s.room.alpha > 0.01f && st(s.task) != 0 && !groundSpec(s)) list.add(new Dr(s.y + s.h, 1, s, s.room.alpha));
        for (Floorplan.Spot s : fp.spots) if (s.room.floor == floor && s.room.alpha > 0.01f && !have(s)) list.add(new Dr(s.y + 30, 2, s, s.room.alpha));
        list.add(new Dr(py, 3, null, 1f));
        Collections.sort(list, (a, b) -> Double.compare(a.key, b.key));
        for (Dr d : list) {
            g.setGlobalAlpha(d.alpha);
            switch (d.type) {
                case 0: { Floorplan.Prop p = (Floorplan.Prop) d.ref; Art.prop(g, p, tick, p.type.equals("tree") ? st(p.col == 1 ? "Remove large tree" : "Prune tree branches") : 0); break; }
                case 1: drawSpec(g, (Floorplan.Spec) d.ref); break;
                case 2: drawSpot(g, (Floorplan.Spot) d.ref); break;
                default: g.setGlobalAlpha(1); drawPlayer(g);
            }
        }
        g.setGlobalAlpha(1);
        for (Floorplan.Spec s : fp.specs)                                                       // red "!" markers on top of everything
            if (s.room.floor == floor && s.room.alpha > 0.3f && !(s.task.equals(KIT) && kitAtCloset()) && !(isCarryingDog() && s.task.equals(DOG)) && !s.task.equals(VALUABLES) && !s.task.equals(OUTDOOR)) { g.setGlobalAlpha(s.room.alpha); glow(g, s.x, s.y, s.w, s.h, s.task); }
        Floorplan.Prop wr = prop("wardrobe");                                                    // kit part 2: the closet glows
        if (kitAtCloset() && wr != null && wr.room.floor == floor && wr.room.alpha > 0.3f) { g.setGlobalAlpha(wr.room.alpha); glow(g, wr.x - 4, wr.y - 4, wr.w + 8, wr.h + 8, KIT); }
        g.setGlobalAlpha(1);
        String ct = carriedTask();
        double[] dr = ct == null ? null : dropRect(ct);
        Floorplan.Room drm = ct == null ? null : dropRoom(ct);
        if (dr != null && drm.floor == floor && drm.alpha > 0.3f) {                                // where to put it down
            Floorplan.Prop bed = new Floorplan.Prop(); bed.x = dr[0]; bed.y = dr[1]; bed.w = dr[2]; bed.h = dr[3];
            double pulse = 0.5 + 0.5 * Math.sin(tick * 0.15);
            g.setColor(new Color(60, 200, 90, (int) (140 + 100 * pulse)));
            g.setStroke(new BasicStroke(3f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{8f, 6f}, (float) (tick * 0.5)));
            g.draw(new RoundRectangle2D.Double(bed.x - 6, bed.y - 6, bed.w + 12, bed.h + 12, 14, 14));
            g.setStroke(new BasicStroke(1f));
            double ax = bed.x + bed.w / 2, ay = bed.y - 18 - Math.abs(Math.sin(tick * 0.12)) * 8;
            g.setColor(new Color(0x3CC060)); g.fillPolygon(new int[]{(int) ax - 10, (int) ax + 10, (int) ax}, new int[]{(int) ay - 12, (int) ay - 12, (int) ay}, 3);
        }
    }

    private void drawSpot(Graphics2D g, Floorplan.Spot s) {
        double bob = Math.sin(tick * 0.08 + s.x) * 2;
        ova(g, 0x000000, 60, s.x - 14, s.y - 2, 28, 9);
        double pulse = 0.5 + 0.5 * Math.sin(tick * 0.1 + s.x);
        ova(g, 0xFFF3A0, (int) (50 + 60 * pulse), s.x - 20, s.y - 22, 40, 34);
        icon(g, s.name, s.x, s.y - 10 + bob, 30);
    }

    /** Robi's face in a round avatar (HUD life bar, mission pop-up). */
    /** Robi's own face for the health card: his head with the antenna, fitted inside the circle. */
    private void drawAvatar(Graphics2D g, double cx, double cy, double r) {
        Image av = Sprites.FRAMES[(tick / 90) % 2 == 0 ? 0 : 1];
        if (av == null) return;
        double cw = 1.3 * r / Sprites.BODY_W, ch = cw / Sprites.ASPECT;
        Shape oc = g.getClip(); g.clip(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
        g.drawImage(av, (int) Math.round(cx - Sprites.CX * cw), (int) Math.round(cy + 0.15 * r - Sprites.EYES[1] * ch), (int) Math.round(cw), (int) Math.round(ch), null);
        g.setClip(oc);
    }

    private void drawFace(Graphics2D g, double cx, double cy, double r) {
        Image av = Sprites.FRAMES[(tick / 90) % 2 == 0 ? 0 : 1];
        if (av == null) return;
        double cw = 1.25 * 2 * r / Sprites.BODY_W, ch = cw / Sprites.ASPECT;
        Shape oc = g.getClip(); g.clip(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
        g.drawImage(av, (int) Math.round(cx - Sprites.EYES[0] * cw), (int) Math.round(cy + 0.12 * r - Sprites.EYES[1] * ch), (int) Math.round(cw), (int) Math.round(ch), null);
        g.setClip(oc);
    }

    private void drawPlayer(Graphics2D g) {
        if (driving) { Art.carTop(g, px, py - CAR_DY, carAng, true); return; }   // Robi is inside, driving
        AffineTransform old = g.getTransform();
        g.translate(px, py);
        g.scale(facing * 1.0, 1.0);
        g.setColor(new Color(0, 0, 0, 70)); g.fill(new Ellipse2D.Double(-15, -5, 30, 10));
        int fr;                                                         // walking: two frames; standing: eyes look left / right now and then
        if (moving) fr = (tick / 7) % 2 == 0 ? 3 : 2;
        else { int ph = tick % 220; fr = (ph >= 60 && ph < 110) || (ph >= 160 && ph < 190) ? 1 : 0; }
        double ch = SH / Sprites.ROBOT_H, cw = ch * Sprites.ASPECT;     // one shared canvas for every frame
        double ox = -Sprites.CX * cw, oy = -Sprites.FEET * ch + 2;
        Image spr = Sprites.FRAMES[fr];
        if (spr != null) {
            g.drawImage(spr, (int) Math.round(ox), (int) Math.round(oy), (int) Math.round(cw), (int) Math.round(ch), null);
            if (blockT > 0) {                                         // blocked (closed door / wall): the antenna glows red
                double[] an = Sprites.ANT[fr];
                double ax = ox + an[0] * cw, ay = oy + an[1] * ch, ar = Math.max(2.5, an[2] * cw);
                double pulse = 0.65 + 0.35 * Math.sin(tick * 0.6), fade = Math.min(1, blockT / 8.0);
                for (int k = 4; k >= 1; k--) { double rr0 = ar + k * 2.6; ova(g, 0xFF2A2A, (int) (46 * pulse * fade), ax - rr0, ay - rr0, rr0 * 2, rr0 * 2); }
                ov(g, 0xE01818, ax - ar - 0.8, ay - ar - 0.8, (ar + 0.8) * 2, (ar + 0.8) * 2);
                ova(g, 0xFF7070, 235, ax - ar * 0.7, ay - ar * 0.7, ar * 1.4, ar * 1.4);
                ova(g, 0xFFFFFF, 220, ax - ar * 0.45, ay - ar * 0.55, ar * 0.5, ar * 0.5);
            }
        }
        Image hands = Sprites.FRAMES[4];                                // the hands only appear when Robi acts or holds a tool
        if (hands != null && (punchT > 0 || equipped != null)) {
            double dy = (Sprites.ANT[fr][1] - Sprites.ANT[0][1]) * ch;     // follow the walking bounce
            double reach = punchT > 0 ? Math.sin(punchT / 12.0 * Math.PI) * cw * 0.05 : 0;
            g.drawImage(hands, (int) Math.round(ox + reach), (int) Math.round(oy + dy), (int) Math.round(cw), (int) Math.round(ch), null);
            if (equipped != null && carrying == null) icon(g, equipped, ox + (Sprites.HAND[0]) * cw + 8 + reach, oy + dy + Sprites.HAND[1] * ch - 4, 20);
        }
        if (carrying != null) Art.carried(g, carrying, 4, -SH * 0.44 + Math.sin(tick * 0.3) * (moving ? 1.5 : 0));   // the dog / a valuable, held in Robi's arms
        g.setTransform(old);
        Font f = new Font("SansSerif", Font.BOLD, 12);
        g.setFont(f);
        String name = "Robi";
        int tw = g.getFontMetrics().stringWidth(name);
        float nx = (float) px - tw / 2f, ny = (float) (py - SH - 8);           // just the name (no flag), centred over Robi
        otext(g, name, nx, ny, f, 0xFFFFFF);
        if (emoteT > 0) {
            String s = bubble;
            g.setFont(new Font("SansSerif", Font.BOLD, 12));
            int w = g.getFontMetrics().stringWidth(s) + 18;
            rr(g, 0xFFFFFF, px - w / 2.0, py - SH - 42, w, 24, 12);
            g.setColor(c(0x203040)); g.drawString(s, (float) (px - w / 2.0 + 9), (float) (py - SH - 25));
        }
    }

    // ================= HUD =================
    /** Glassy dark-blue panel used by the side widgets and menus. */
    // ================= menu, How to play and the day card (light-blue panels from the design) =================
    private static final int HPW = 680, HPH = 430, HPX = (W - HPW) / 2, HPY = (H - HPH) / 2;
    private Rectangle helpClose() { return new Rectangle(HPX + HPW - 52, HPY + 12, 38, 38); }
    private static final Font BIG = new Font("SansSerif", Font.BOLD, 50);
    // Menu, Settings and the day cards are drawn a bit smaller (scaled around the middle of the screen)
    private static final double POP_K = 0.84;
    private boolean noDim = false;
    private int ux(int x) { return (int) Math.round(W / 2.0 + (x - W / 2.0) / POP_K); }
    private int uy(int y) { return (int) Math.round(H / 2.0 + (y - H / 2.0) / POP_K); }
    private void drawSmall(Graphics2D g, Runnable draw) {
        g.setColor(new Color(5, 10, 25, 120)); g.fillRect(0, 0, W, H);       // dim the whole screen first
        AffineTransform o = g.getTransform(); int hx = mxH, hy = myH;
        g.translate(W / 2.0, H / 2.0); g.scale(POP_K, POP_K); g.translate(-W / 2.0, -H / 2.0);
        if (mxH >= 0) { mxH = ux(mxH); myH = uy(myH); }                        // hover works on the smaller panel
        noDim = true;
        try { draw.run(); } finally { noDim = false; mxH = hx; myH = hy; g.setTransform(o); }
    }
    /** The light-blue panel with a grey border. */
    private void lightPanel(Graphics2D g, double x, double y, double w, double h) {
        if (!noDim) { g.setColor(new Color(5, 10, 25, 120)); g.fillRect(0, 0, W, H); }
        g.setColor(new Color(0, 0, 0, 50)); g.fill(new RoundRectangle2D.Double(x + 3, y + 6, w, h, 22, 22));
        g.setColor(c(0xDDF4FC)); g.fill(new RoundRectangle2D.Double(x, y, w, h, 22, 22));
        g.setColor(c(0xA2AFBA)); g.setStroke(new BasicStroke(4f)); g.draw(new RoundRectangle2D.Double(x, y, w, h, 22, 22)); g.setStroke(new BasicStroke(1f));
    }
    /** Big yellow title with a soft shadow, centred. */
    private void bigTitle(Graphics2D g, String s, double cx, double y, int size) {
        Font f = size == 50 ? BIG : new Font("SansSerif", Font.BOLD, size);
        g.setFont(f); float x = (float) (cx - g.getFontMetrics().stringWidth(s) / 2.0);
        g.setColor(new Color(150, 160, 170, 150)); g.drawString(s, x + 3, (float) y + 3);
        g.setColor(c(0xFFD95A)); g.drawString(s, x, (float) y);
    }
    /** Blue gradient button with white bold text (left aligned when the button has a switch). */
    private void menuButton(Graphics2D g, Rectangle r, String label, int top, int bot, boolean hov, boolean center) {
        g.setColor(new Color(0, 0, 0, 40)); g.fill(new RoundRectangle2D.Double(r.x + 1, r.y + 3, r.width, r.height, 10, 10));
        g.setPaint(new GradientPaint(0, r.y, c(hov ? shade(top, 1.15) : top), 0, r.y + r.height, c(hov ? shade(bot, 1.1) : bot)));
        g.fill(new RoundRectangle2D.Double(r.x, r.y, r.width, r.height, 10, 10));
        g.setColor(c(0x1A2A5A)); g.setStroke(new BasicStroke(1.2f)); g.draw(new RoundRectangle2D.Double(r.x, r.y, r.width, r.height, 10, 10)); g.setStroke(new BasicStroke(1f));
        Font f = new Font("SansSerif", Font.BOLD, r.height >= 44 ? (center ? 19 : 16) : 14); g.setFont(f); g.setColor(Color.WHITE);
        float tx = center ? r.x + r.width / 2f - g.getFontMetrics().stringWidth(label) / 2f : r.x + (r.height >= 44 ? 14f : 12f);
        g.drawString(label, tx, r.y + r.height / 2f + (r.height >= 44 ? 7 : 5));
    }
    private Rectangle menuClose() { return new Rectangle(MPX + MPW - 56, MPY + 14, 40, 40); }
    /** Dark X in the top right corner (turns red under the mouse). */
    private void closeX(Graphics2D g, Rectangle x) {
        boolean hov = mxH >= 0 && x.contains(mxH, myH);
        line(g, hov ? 0xD83838 : 0x1A1E28, 4.5f, x.x + 10, x.y + 10, x.x + x.width - 10, x.y + x.height - 10);
        line(g, hov ? 0xD83838 : 0x1A1E28, 4.5f, x.x + x.width - 10, x.y + 10, x.x + 10, x.y + x.height - 10);
    }
    private void drawMenu(Graphics2D g) {
        lightPanel(g, MPX, MPY, MPW, MPH);
        bigTitle(g, Lang.tr("MENU"), W / 2.0, MPY + 100, 72);
        closeX(g, menuClose());
        boolean[] on = {false, false, false, showHints, showMarkers, rainOn};
        for (int i = 0; i < MENU_ROWS.length; i++) {
            Rectangle r = menuRow(i);
            boolean hov = mxH >= 0 && r.contains(mxH, myH), tog = i >= 3 && i <= 5;
            if (i == 6) menuButton(g, r, Lang.tr(MENU_ROWS[i]), 0xD2D8E0, 0xB8C0CA, hov, true);
            else if (i == 7) menuButton(g, r, Lang.tr(MENU_ROWS[i]), 0xE21C1C, 0xC81212, hov, true);
            else menuButton(g, r, Lang.tr(MENU_ROWS[i]), 0x1E4CE4, 0x8EA6F0, hov, !tog);
            if (tog) {                                                                   // switch
                double sw = 44, sh = 22, sx = r.x + r.width - sw - 10, sy = r.y + (r.height - sh) / 2;
                g.setColor(on[i] ? c(0x12B85A) : c(0xD4D8DE)); g.fill(new RoundRectangle2D.Double(sx, sy, sw, sh, sh, sh));
                g.setColor(c(0x5A6470)); g.setStroke(new BasicStroke(1.4f)); g.draw(new RoundRectangle2D.Double(sx, sy, sw, sh, sh, sh)); g.setStroke(new BasicStroke(1f));
                g.setColor(Color.WHITE); g.fill(new Ellipse2D.Double(on[i] ? sx + sw - sh + 3 : sx + 3, sy + 3, sh - 6, sh - 6));
            }
        }
    }
    // ================= Settings window (same light-blue look as the Menu) =================
    private boolean setOpen = false;
    private final double[] sVal = new double[3];                               // sound effects, music, brightness (0..100)
    private boolean sMute; private int sLang; private int sDrag = -1;
    private static final int SPW = 600, SPH = 476, SPX = (W - SPW) / 2, SPY = (H - SPH) / 2;
    private static final String[] SROWS = {"Sound effects", "Music", "Brightness", "Mute all sound", "Language"};
    public boolean isSettingsOpen() { return setOpen; }
    public void openSettings() {
        GameSettings st = GameSettings.get();
        sVal[0] = st.getSfxVolume(); sVal[1] = st.getBgmVolume(); sVal[2] = st.getBrightness();
        sMute = st.isMuted(); sLang = st.getLanguage() == GameSettings.Language.TAGALOG ? 1 : 0;
        setOpen = true; sDrag = -1; menuOpen = helpOpen = tasksOpen = false; clearKeys();
        muteFade = sMute ? 1 : 0;
    }
    /** Cancel / X / Esc: close without saving. */
    public void closeSettings() { setOpen = false; sDrag = -1; clearKeys(); }
    private void saveSettings() {
        GameSettings st = GameSettings.get();
        st.setSfxVolume(sVal[0]); st.setBgmVolume(sVal[1]); st.setBrightness(sVal[2]);
        st.setMuted(sMute); st.setLanguage(sLang == 1 ? GameSettings.Language.TAGALOG : GameSettings.Language.ENGLISH);
        closeSettings();
        say("Settings saved!");
    }
    private Rectangle setRow(int i) { return new Rectangle(SPX + 40, SPY + 104 + i * 56, SPW - 80, 48); }
    private double trackX0() { return SPX + 40 + 210; }
    private double trackX1() { return SPX + SPW - 40 - 66; }
    private Rectangle setClose() { return new Rectangle(SPX + SPW - 56, SPY + 14, 40, 40); }
    private Rectangle saveBtn() { return new Rectangle(SPX + SPW / 2 + 10, SPY + SPH - 70, 230, 50); }
    private Rectangle cancelBtn() { return new Rectangle(SPX + SPW / 2 - 240, SPY + SPH - 70, 230, 50); }
    private Rectangle muteSwitch() { Rectangle r = setRow(3); return new Rectangle(r.x + r.width - 60, r.y + 13, 44, 22); }
    private Rectangle langChip(int k) { Rectangle r = setRow(4); return new Rectangle(r.x + 210 + k * 124, r.y + 9, 114, 30); }
    private void settingsClick(int mx, int my) {
        if (setClose().contains(mx, my) || cancelBtn().contains(mx, my)) { closeSettings(); return; }
        if (saveBtn().contains(mx, my)) { saveSettings(); return; }
        for (int i = 0; i < 3; i++) { Rectangle r = setRow(i); if (r.contains(mx, my) && mx > trackX0() - 16) { if (sMute && i < 2) return; sDrag = i; setSlider(mx); return; } }   // greyed out while muted
        if (setRow(3).contains(mx, my)) { sMute = !sMute; return; }
        for (int k = 0; k < 2; k++) if (langChip(k).contains(mx, my)) { sLang = k; return; }
        if (!new Rectangle(SPX, SPY, SPW, SPH).contains(mx, my)) closeSettings();
    }
    private double muteFade = 0;                                                   // 0 = normal, 1 = Sound effects + Music greyed out
    private static int mixC(int a, int b, double t) {
        int r = (int) Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t), g = (int) Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t), bl = (int) Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }
    private void setSlider(double mx) {
        if (sDrag < 0) return;
        sVal[sDrag] = Math.round(Math.max(0, Math.min(1, (mx - trackX0()) / (trackX1() - trackX0()))) * 100);
    }
    private void drawSettings(Graphics2D g) {
        lightPanel(g, SPX, SPY, SPW, SPH);
        bigTitle(g, Lang.tr("SETTINGS"), W / 2.0, SPY + 82, 64);
        closeX(g, setClose());
        muteFade += ((sMute ? 1 : 0) - muteFade) * 0.18;                          // smooth fade to grey when Mute is turned on
        if (Math.abs(muteFade - (sMute ? 1 : 0)) < 0.01) muteFade = sMute ? 1 : 0;
        for (int i = 0; i < SROWS.length; i++) {
            Rectangle r = setRow(i);
            double gr = i < 2 ? muteFade : 0;                                         // Sound effects + Music go grey while muted
            menuButton(g, r, Lang.tr(SROWS[i]), mixC(0x1E4CE4, 0x9AA2AE, gr), mixC(0x8EA6F0, 0xC4CAD2, gr), false, false);
            if (i < 3) {                                                              // slider: grey track, green fill, white knob
                double y = r.y + r.height / 2.0, x0 = trackX0(), x1 = trackX1(), k = sVal[i] / 100.0;
                g.setColor(c(0xD4D8DE)); g.fill(new RoundRectangle2D.Double(x0, y - 6, x1 - x0, 12, 12, 12));
                g.setColor(c(mixC(0x12B85A, 0x8A929C, gr))); g.fill(new RoundRectangle2D.Double(x0, y - 6, Math.max(12, (x1 - x0) * k), 12, 12, 12));
                g.setColor(c(0x5A6470)); g.setStroke(new BasicStroke(1.2f)); g.draw(new RoundRectangle2D.Double(x0, y - 6, x1 - x0, 12, 12, 12)); g.setStroke(new BasicStroke(1f));
                double kx = x0 + (x1 - x0) * k;
                g.setColor(c(mixC(0x1A2A5A, 0x6A727E, gr))); g.fill(new Ellipse2D.Double(kx - 11, y - 11, 22, 22));
                g.setColor(c(mixC(0xFFFFFF, 0xD8DCE2, gr))); g.fill(new Ellipse2D.Double(kx - 9, y - 9, 18, 18));
                octext(g, String.valueOf((int) sVal[i]), (float) (x1 + 34), (float) (y + 6), new Font("SansSerif", Font.BOLD, 16), mixC(0xFFFFFF, 0xC8CDD4, gr));
            } else if (i == 3) {                                                      // ON/OFF switch (same as the Menu)
                Rectangle sw = muteSwitch(); double sh = sw.height;
                g.setColor(sMute ? c(0x12B85A) : c(0xD4D8DE)); g.fill(new RoundRectangle2D.Double(sw.x, sw.y, sw.width, sh, sh, sh));
                g.setColor(c(0x5A6470)); g.setStroke(new BasicStroke(1.4f)); g.draw(new RoundRectangle2D.Double(sw.x, sw.y, sw.width, sh, sh, sh)); g.setStroke(new BasicStroke(1f));
                g.setColor(Color.WHITE); g.fill(new Ellipse2D.Double(sMute ? sw.x + sw.width - sh + 3 : sw.x + 3, sw.y + 3, sh - 6, sh - 6));
            } else {                                                                  // English / Tagalog choice
                String[] langs = {"English", "Tagalog"};
                for (int k = 0; k < 2; k++) {
                    Rectangle ch = langChip(k); boolean sel = sLang == k;
                    g.setColor(sel ? c(0x12B85A) : c(0xD4D8DE)); g.fill(new RoundRectangle2D.Double(ch.x, ch.y, ch.width, ch.height, 30, 30));
                    g.setColor(c(0x5A6470)); g.setStroke(new BasicStroke(1.4f)); g.draw(new RoundRectangle2D.Double(ch.x, ch.y, ch.width, ch.height, 30, 30)); g.setStroke(new BasicStroke(1f));
                    g.setFont(new Font("SansSerif", Font.BOLD, 15)); g.setColor(sel ? Color.WHITE : c(0x4A5468));
                    g.drawString(langs[k], (float) (ch.x + ch.width / 2.0 - g.getFontMetrics().stringWidth(langs[k]) / 2.0), ch.y + 21f);
                }
            }
        }
        Rectangle cb = cancelBtn(), sb = saveBtn();
        menuButton(g, cb, Lang.tr("Cancel"), 0xD2D8E0, 0xB8C0CA, mxH >= 0 && cb.contains(mxH, myH), true);
        menuButton(g, sb, Lang.tr("Save"), 0x1E4CE4, 0x8EA6F0, mxH >= 0 && sb.contains(mxH, myH), true);
    }

    private static final String[][] HELP_ROWS = {
            {"*WASD*/arrow keys", "Move"}, {"walk onto stairs", "Change floor levels"}, {"*E* or *SPACE*", "Open/close a door, pick up a tool"},
            {"Tap a Door or a Tool", "Open/close a door, use tool"}, {"*F* or *Enter*", "Do the selected task"}, {"*Esc*", "Access settings"},
            {"Tap hotbar tab, tap a tool", "Hold selected tool"}};
    private void drawHelp(Graphics2D g) {
        lightPanel(g, HPX, HPY, HPW, HPH);
        bigTitle(g, Lang.tr("How to play"), W / 2.0, HPY + 66, 50);
        Rectangle x = helpClose(); boolean hov = mxH >= 0 && x.contains(mxH, myH);
        line(g, hov ? 0xD83838 : 0x1A1E28, 4f, x.x + 10, x.y + 10, x.x + x.width - 10, x.y + x.height - 10);
        line(g, hov ? 0xD83838 : 0x1A1E28, 4f, x.x + x.width - 10, x.y + 10, x.x + 10, x.y + x.height - 10);
        double tx = HPX + 34, tw = HPW - 68, c1 = tw * 0.44, rh = 25, ty = HPY + 88;
        for (int i = 0; i <= HELP_ROWS.length; i++) {
            double y = ty + i * rh;
            g.setColor(c(0xDDF9FC)); g.fill(new Rectangle2D.Double(tx, y, c1, rh));
            g.setColor(Color.WHITE); g.fill(new Rectangle2D.Double(tx + c1, y, tw - c1, rh));
            g.setColor(c(0x8C96A2)); g.draw(new Rectangle2D.Double(tx, y, c1, rh)); g.draw(new Rectangle2D.Double(tx + c1, y, tw - c1, rh));
            String a = i == 0 ? "*" + Lang.tr("Action/Key") + "*" : Lang.tr(HELP_ROWS[i - 1][0]), b = i == 0 ? "*" + Lang.tr("Result") + "*" : Lang.tr(HELP_ROWS[i - 1][1]);
            rich(g, a, tx + c1 / 2, y + 17, 13, 0x1A1E28, true);
            rich(g, b, i == 0 ? tx + c1 + (tw - c1) / 2 : tx + c1 + 8, y + 17, 13, 0x1A1E28, i == 0);
        }
        double by = ty + (HELP_ROWS.length + 1) * rh + 26;
        String[] bul = {"You can only see the open rooms connected to the one you are in", "To perform a task, walk up to it and press F", "Red dashed boxes with {!} show the damage to fix"};
        for (String bl : bul) { ov(g, 0x1A1E28, HPX + 44, by - 8, 7, 7); rich(g, Lang.tr(bl), HPX + 60, by, 16, 0x1A1E28, false); by += 23; }
        rich(g, "*" + Lang.tr("Goal: Prepare the house before the typhoon hits!") + "*", HPX + 34, by + 14, 16, 0x1A1E28, false);
    }
    /** Text where *stars* switch bold on/off and {!} is a red "!". centre = x is the middle. */
    private void rich(Graphics2D g, String s, double x, double y, int size, int col, boolean centre) {
        Font pl = new Font("SansSerif", Font.PLAIN, size), bo = new Font("SansSerif", Font.BOLD, size);
        List<String> parts = new ArrayList<>(); List<Integer> kind = new ArrayList<>();          // 0 plain, 1 bold, 2 red !
        boolean bold = false; StringBuilder cur = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '*') { if (cur.length() > 0) { parts.add(cur.toString()); kind.add(bold ? 1 : 0); cur.setLength(0); } bold = !bold; }
            else if (s.startsWith("{!}", i)) { if (cur.length() > 0) { parts.add(cur.toString()); kind.add(bold ? 1 : 0); cur.setLength(0); } parts.add("!"); kind.add(2); i += 2; }
            else cur.append(ch);
        }
        if (cur.length() > 0) { parts.add(cur.toString()); kind.add(bold ? 1 : 0); }
        double w = 0;
        for (int i = 0; i < parts.size(); i++) { g.setFont(kind.get(i) == 0 ? pl : bo); w += g.getFontMetrics().stringWidth(parts.get(i)); }
        double cx = centre ? x - w / 2 : x;
        for (int i = 0; i < parts.size(); i++) {
            g.setFont(kind.get(i) == 0 ? pl : bo); g.setColor(kind.get(i) == 2 ? c(0xE01818) : c(col));
            g.drawString(parts.get(i), (float) cx, (float) y); cx += g.getFontMetrics().stringWidth(parts.get(i));
        }
    }
    private double richWidth(Graphics2D g, String s, int size) {
        String plain = s.replace("{!}", "!");
        double w = 0; boolean bold = false;
        for (String part : plain.split("\\*", -1)) { g.setFont(new Font("SansSerif", bold ? Font.BOLD : Font.PLAIN, size)); w += g.getFontMetrics().stringWidth(part); bold = !bold; }
        return w;
    }

    // ================= toolbox in the Garage =================
    private boolean boxOpen = false;
    /** The on-screen arrows and ACT / DO TASK buttons are hidden (the keyboard controls still work). */
    static final boolean SHOW_TOUCH_CONTROLS = false;
    private static final int TBW = 580, TBH = 486, TBX = (W - TBW) / 2, TBY = (H - TBH) / 2;
    private Floorplan.Prop toolboxProp() { for (Floorplan.Prop q : fp.props) if (q.type.equals("toolbox")) return q; return null; }
    private double toolboxDist() {
        Floorplan.Prop q = toolboxProp();
        if (q == null || q.room != cur || driving) return 1e9;
        double dx = Math.max(Math.max(q.x - px, 0), px - (q.x + q.w)), dy = Math.max(Math.max(q.y - py, 0), py - (q.y + q.h));
        return Math.hypot(dx, dy);
    }
    /** Robi is next to the toolbox (and closer to it than to a tool lying around). */
    private boolean toolboxFirst(Floorplan.Spot ni) {
        double d = toolboxDist();
        if (d > 36) return false;
        return ni == null || d < Math.hypot(px - ni.x, (py - 8) - ni.y) - 20;
    }
    private void openToolbox() { boxOpen = true; clearKeys(); tasksOpen = false; menuOpen = false; helpOpen = false; chat("Toolbox time!", "talk"); }
    private Rectangle invSlot(int i) { return new Rectangle(W / 2 - 112 + i * 76, TBY + 118, 72, 74); }
    private Rectangle boxSlot(int j) { return new Rectangle(W / 2 - 262 + (j % 7) * 76, TBY + 236 + (j / 7) * 78, 72, 74); }
    /** A tool picture with its name written underneath (two lines if it's long). */
    private void namedTool(Graphics2D g, String t, Rectangle r) {
        icon(g, t, r.x + r.width / 2.0, r.y + 27, 36);
        Font f = new Font("SansSerif", Font.BOLD, 10); g.setFont(f);
        String nm = Lang.tr(t);
        if (!nm.isEmpty()) nm = Character.toUpperCase(nm.charAt(0)) + nm.substring(1);   // "check valves" -> "Check valves"
        List<String> lines = new ArrayList<>();
        if (g.getFontMetrics().stringWidth(nm) <= r.width - 6 || !nm.contains(" ")) lines.add(nm);
        else {                                                         // split into two lines at the best space
            int best = nm.indexOf(' '), bw = 9999;
            for (int i = nm.indexOf(' '); i >= 0; i = nm.indexOf(' ', i + 1)) {
                int w = Math.max(g.getFontMetrics().stringWidth(nm.substring(0, i)), g.getFontMetrics().stringWidth(nm.substring(i + 1)));
                if (w < bw) { bw = w; best = i; }
            }
            lines.add(nm.substring(0, best)); lines.add(nm.substring(best + 1));
        }
        float y = lines.size() == 1 ? r.y + r.height - 10f : r.y + r.height - 18f;
        for (String l : lines) { octext(g, l, r.x + r.width / 2f, y, f, 0xFFFFFF); y += 11; }
    }
    private Rectangle boxClose() { return new Rectangle(TBX + TBW - 50, TBY + 12, 36, 36); }
    private void storeSlot(int i) {
        Player pl = game.getPlayer(); List<String> inv = pl.getTools();
        if (i >= inv.size()) return;
        String t = inv.get(i); pl.storeTool(t);
        if (t.equals(equipped)) equipped = null;
        say(Lang.f("Put the %s in the toolbox.", Lang.tr(t)));
    }
    private void toolboxClick(int mx, int my) {
        if (boxClose().contains(mx, my) || !new Rectangle(TBX, TBY, TBW, TBH).contains(mx, my)) { boxOpen = false; return; }
        for (int i = 0; i < Player.MAX_TOOLS; i++) if (invSlot(i).contains(mx, my)) { storeSlot(i); return; }
        Player pl = game.getPlayer(); List<String> box = pl.getToolbox();
        for (int j = 0; j < box.size(); j++) if (boxSlot(j).contains(mx, my)) {
            String t = box.get(j);
            if (pl.takeTool(t)) { equipped = t; say(Lang.f("Took the %s.", Lang.tr(t))); }
            else say(Lang.tr("Robi's hands are full! Put a tool in the toolbox first."));
            return;
        }
    }
    private void drawToolbox(Graphics2D g) {
        Player pl = game.getPlayer(); List<String> inv = pl.getTools(), box = pl.getToolbox();
        lightPanel(g, TBX, TBY, TBW, TBH);
        bigTitle(g, Lang.tr("Toolbox"), W / 2.0, TBY + 62, 46);
        Rectangle x = boxClose(); boolean hx = mxH >= 0 && x.contains(mxH, myH);
        line(g, hx ? 0xD83838 : 0x1A1E28, 4f, x.x + 9, x.y + 9, x.x + x.width - 9, x.y + x.height - 9);
        line(g, hx ? 0xD83838 : 0x1A1E28, 4f, x.x + x.width - 9, x.y + 9, x.x + 9, x.y + x.height - 9);
        rich(g, "*" + Lang.f("Robi's inventory (%d/%d)", inv.size(), Player.MAX_TOOLS) + "* " + Lang.tr("- tap a tool to put it in the toolbox"), W / 2.0, TBY + 108, 14, 0x1A1E28, true);
        for (int i = 0; i < Player.MAX_TOOLS; i++) {
            Rectangle r = invSlot(i); boolean hov = mxH >= 0 && r.contains(mxH, myH) && i < inv.size();
            toolSlot(g, r, hov ? 0x3A6AE0 : 0x1E4A96);
            if (i < inv.size()) namedTool(g, inv.get(i), r);
            else octext(g, Lang.tr("empty"), r.x + r.width / 2f, r.y + r.height / 2f + 5, new Font("SansSerif", Font.BOLD, 12), 0x9CB8DC);
        }
        rich(g, "*" + Lang.tr("In the toolbox") + "* " + Lang.tr("- tap a tool to take it"), W / 2.0, TBY + 224, 14, 0x1A1E28, true);
        g.setColor(c(0xC23A2E)); g.fill(new RoundRectangle2D.Double(W / 2.0 - 272, TBY + 228, 544, 3 * 78 + 12, 14, 14));
        g.setColor(c(0x8A1E16)); g.setStroke(new BasicStroke(2f)); g.draw(new RoundRectangle2D.Double(W / 2.0 - 272, TBY + 228, 544, 3 * 78 + 12, 14, 14)); g.setStroke(new BasicStroke(1f));
        for (int j = 0; j < 21; j++) {
            Rectangle r = boxSlot(j);
            boolean hov = mxH >= 0 && r.contains(mxH, myH) && j < box.size();
            g.setColor(hov ? c(0xF06A5A) : new Color(90, 14, 10, 120)); g.fill(new RoundRectangle2D.Double(r.x, r.y, r.width, r.height, 10, 10));
            if (j < box.size()) namedTool(g, box.get(j), r);
        }
        if (box.isEmpty()) octext(g, Lang.tr("The toolbox is empty."), W / 2f, TBY + 352f, new Font("SansSerif", Font.BOLD, 14), 0xFFE0DA);
    }
    private void toolSlot(Graphics2D g, Rectangle r, int col) {
        g.setColor(c(col)); g.fill(new RoundRectangle2D.Double(r.x, r.y, r.width, r.height, 12, 12));
        g.setColor(c(0x9CCEF8)); g.setStroke(new BasicStroke(2f)); g.draw(new RoundRectangle2D.Double(r.x, r.y, r.width, r.height, 12, 12)); g.setStroke(new BasicStroke(1f));
    }

    // ================= task list after the day card =================
    public void openTasks() { tasksOpen = true; menuOpen = false; helpOpen = false; listScroll = 0; }

    // ================= map button (top right, under the timer) + the map =================
    private final Rectangle mapBtn = new Rectangle(888, 74, 58, 44);
    private boolean mapOpen = false; private int mapFloor = 0;
    private static final int MAPW = 700, MAPH = 450, MAPX = (W - MAPW) / 2, MAPY = (H - MAPH) / 2;
    private Rectangle mapClose() { return new Rectangle(MAPX + MAPW - 50, MAPY + 12, 36, 36); }
    private Rectangle mapTab(int f) { return new Rectangle(MAPX + 40 + f * 150, MAPY + 76, 140, 32); }
    private static final String[] FLOOR_NAMES = {"Ground floor", "Upstairs", "Roof"};
    public void toggleMap() { mapOpen = !mapOpen; if (mapOpen) { mapFloor = floor; tasksOpen = menuOpen = helpOpen = false; clearKeys(); } }
    private void mapClick(int mx, int my) {
        if (mapClose().contains(mx, my) || !new Rectangle(MAPX, MAPY, MAPW, MAPH).contains(mx, my)) { mapOpen = false; return; }
        for (int f = 0; f < 3; f++) if (mapTab(f).contains(mx, my)) { mapFloor = f; return; }
    }
    /** Rooms that still have a task today. */
    private Set<Floorplan.Room> taskRooms() {
        Set<Floorplan.Room> todo = new HashSet<>();
        for (Task t : game.getTasks()) {
            if (t.isDone()) continue;
            if (t.getName().equals(VALUABLES) && carrying == null) { for (int i = 0; i < 3; i++) if (!valTaken[i]) todo.add(fp.get(VAL_ROOMS[i])); }
            else { Floorplan.Room r = fp.get(t.getLocation()); if (r != null) todo.add(r); }
        }
        todo.remove(null);
        return todo;
    }
    private void drawMapButton(Graphics2D g) {
        boolean hov = mxH >= 0 && mapBtn.contains(mxH, myH);
        blueBtn(g, mapBtn, mapOpen || hov);
        double x = mapBtn.x + 13, y = mapBtn.y + 10;                          // folded map icon
        Path2D m = new Path2D.Double();
        m.moveTo(x, y + 3); m.lineTo(x + 10, y); m.lineTo(x + 21, y + 3); m.lineTo(x + 32, y); m.lineTo(x + 32, y + 22); m.lineTo(x + 21, y + 25); m.lineTo(x + 10, y + 22); m.lineTo(x, y + 25); m.closePath();
        g.setColor(c(0xFFF4D6)); g.fill(m);
        g.setColor(c(0xD8C28A)); g.draw(new Line2D.Double(x + 10, y, x + 10, y + 22)); g.draw(new Line2D.Double(x + 21, y + 3, x + 21, y + 25));
        ov(g, 0xE82828, x + 13, y + 8, 6, 6);
        if (!taskRooms().isEmpty()) {                                          // a pulsing dot while tasks are left
            double p = 0.5 + 0.5 * Math.sin(tick * 0.15);
            ova(g, 0xFF3030, (int) (120 * (1 - p)), mapBtn.x + mapBtn.width - 14 - p * 4, mapBtn.y + 2 - p * 4, 12 + p * 8, 12 + p * 8);
            ov(g, 0xFFFFFF, mapBtn.x + mapBtn.width - 13, mapBtn.y + 3, 10, 10); ov(g, 0xE82828, mapBtn.x + mapBtn.width - 11, mapBtn.y + 5, 6, 6);
        }
    }
    private void drawMap(Graphics2D g) {
        lightPanel(g, MAPX, MAPY, MAPW, MAPH);
        bigTitle(g, Lang.tr("Map"), W / 2.0, MAPY + 58, 44);
        Rectangle x = mapClose(); boolean hx = mxH >= 0 && x.contains(mxH, myH);
        line(g, hx ? 0xD83838 : 0x1A1E28, 4f, x.x + 9, x.y + 9, x.x + x.width - 9, x.y + x.height - 9);
        line(g, hx ? 0xD83838 : 0x1A1E28, 4f, x.x + x.width - 9, x.y + 9, x.x + 9, x.y + x.height - 9);
        Set<Floorplan.Room> todo = taskRooms();
        for (int f = 0; f < 3; f++) {                                          // floor tabs (red dot if that floor has a task)
            Rectangle r = mapTab(f); boolean sel = f == mapFloor;
            menuButton(g, r, Lang.tr(FLOOR_NAMES[f]), sel ? 0x1E4CE4 : 0x9AA8C0, sel ? 0x8EA6F0 : 0xC4CCDA, mxH >= 0 && r.contains(mxH, myH), true);
            boolean has = false; for (Floorplan.Room q : todo) if (q.floor == f) has = true;
            if (has) { ov(g, 0xFFFFFF, r.x + r.width - 12, r.y - 5, 14, 14); ov(g, 0xE82828, r.x + r.width - 10, r.y - 3, 10, 10); }
        }
        List<Floorplan.Room> rs = new ArrayList<>();
        int bx0 = 99999, by0 = 99999, bx1 = -99999, by1 = -99999;
        for (Floorplan.Room r : fp.rooms) if (r.floor == mapFloor) { rs.add(r); bx0 = Math.min(bx0, r.x); by0 = Math.min(by0, r.y); bx1 = Math.max(bx1, r.x + r.w); by1 = Math.max(by1, r.y + r.h); }
        if (rs.isEmpty()) return;
        double aw = MAPW - 80, ah = MAPH - 150;
        double sc = Math.min(aw / (bx1 - bx0), ah / (double) (by1 - by0));
        double ox = MAPX + 40 + (aw - (bx1 - bx0) * sc) / 2, oy = MAPY + 124 + (ah - (by1 - by0) * sc) / 2;
        double pulse = 0.5 + 0.5 * Math.sin(tick * 0.15);
        Font nf = new Font("SansSerif", Font.BOLD, 12);
        for (Floorplan.Room r : rs) {
            double rx = ox + (r.x - bx0) * sc, ry = oy + (r.y - by0) * sc, w = r.w * sc, h = r.h * sc;
            int col = r.name.equals("Road") ? 0x6A6E78 : r.outdoor ? (r.name.equals("Roof") ? 0xC0604A : 0x86C46E) : 0xF6EAD0;
            g.setColor(c(col)); g.fill(new RoundRectangle2D.Double(rx + 1, ry + 1, w - 2, h - 2, 6, 6));
            g.setColor(c(0x4A5468)); g.setStroke(new BasicStroke(1.6f)); g.draw(new RoundRectangle2D.Double(rx + 1, ry + 1, w - 2, h - 2, 6, 6)); g.setStroke(new BasicStroke(1f));
            if (r == cur) { g.setColor(c(0xFFC020)); g.setStroke(new BasicStroke(3f)); g.draw(new RoundRectangle2D.Double(rx + 2, ry + 2, w - 4, h - 4, 6, 6)); g.setStroke(new BasicStroke(1f)); }
            octext(g, Lang.tr(r.name), (float) (rx + w / 2), (float) (ry + h / 2 + (todo.contains(r) ? 18 : 4)), nf, 0xFFFFFF);
            if (todo.contains(r)) {                                            // pulsing red dot = a task in this room
                double cx = rx + w / 2, cy = ry + h / 2 - 6;
                ova(g, 0xFF3030, (int) (110 * (1 - pulse)), cx - 8 - pulse * 9, cy - 8 - pulse * 9, 16 + pulse * 18, 16 + pulse * 18);
                ov(g, 0xFFFFFF, cx - 8, cy - 8, 16, 16); ov(g, 0xE82828, cx - 6, cy - 6, 12, 12);
            }
        }
        if (allTasksDone()) { Floorplan.Room st = fp.get("Study"); if (st != null && st.floor == mapFloor) {   // all done: the charger glows green
            double cx = ox + (st.x + st.w / 2.0 - bx0) * sc, cy = oy + (st.y + st.h / 2.0 - by0) * sc - 6;
            ova(g, 0x50F080, (int) (120 * (1 - pulse)), cx - 8 - pulse * 9, cy - 8 - pulse * 9, 16 + pulse * 18, 16 + pulse * 18);
            ov(g, 0xFFFFFF, cx - 8, cy - 8, 16, 16); ov(g, 0x2EC060, cx - 6, cy - 6, 12, 12);
        } }
        if (mapFloor == floor) {                                               // Robi
            double rx = ox + (px / T - bx0) * sc, ry = oy + ((py - 6) / T - by0) * sc;
            ov(g, 0xFFFFFF, rx - 7, ry - 7, 14, 14); ov(g, 0x2A7AF0, rx - 5, ry - 5, 10, 10);
        }
    }

    // ================= charging station: sleep and go to the next day =================
    private int sleepT = 0; private boolean sleptToday = false; private Runnable onSleep;
    static final int SLEEP_STEPS = 180;                                       // 3 seconds of sleep mode
    public void setOnSleep(Runnable r) { onSleep = r; }
    public boolean isSleeping() { return sleepT > 0; }
    public boolean inMiniGame() { return mini != null; }
    boolean allTasksDone() {
        if (game.getTasks().isEmpty()) return false;
        for (Task t : game.getTasks()) if (!t.isDone()) return false;
        return true;
    }
    private Floorplan.Prop chargerProp() { for (Floorplan.Prop q : fp.props) if (q.type.equals("charger")) return q; return null; }
    /** Robi is standing on the charging station's pad. */
    public boolean onCharger() {
        Floorplan.Prop c = chargerProp();
        if (c == null || cur != c.room || driving || sleptToday || sleepT > 0 || !frame.isDayActive()) return false;
        return px > c.x + 6 && px < c.x + c.w - 6 && py > c.y + 10 && py < c.y + c.h + 8;
    }
    /** F on the charging station: sleep mode (only once every task of the day is done). */
    public void useCharger() {
        if (!onCharger()) return;
        if (!allTasksDone()) { say("Finish today's tasks first, then come back to charge!"); return; }
        Floorplan.Prop c = chargerProp();
        sleptToday = true; sleepT = SLEEP_STEPS;
        px = c.x + c.w / 2; py = c.y + c.h * 0.78; facing = 1; clearKeys();
        tasksOpen = menuOpen = helpOpen = false;
        say("Charging... Robi goes to sleep mode. Good night!");
    }
    private void drawSleep(Graphics2D g) {
        double k = 1 - sleepT / (double) SLEEP_STEPS;                           // 0 -> 1
        g.setColor(new Color(6, 12, 40, (int) Math.min(235, 60 + k * 200))); g.fillRect(0, 0, W, H);
        double cx = W / 2.0, cy = H / 2.0;
        octext(g, Lang.tr("SLEEP MODE"), (float) cx, (float) (cy - 40), new Font("SansSerif", Font.BOLD, 34), 0x9CCEF8);
        for (int i = 0; i < 3; i++) {                                           // floating Zzz
            double t = ((tick * 0.02) + i / 3.0) % 1.0;
            octext(g, "Z", (float) (cx + 60 + i * 18 + t * 20), (float) (cy - 70 - t * 40), new Font("SansSerif", Font.BOLD, 18 + i * 6), 0xFFFFFF);
        }
        double bw = 180, bh = 46, bx = cx - bw / 2, by = cy - 4;               // battery filling up
        rr(g, 0xFFFFFF, bx - 4, by - 4, bw + 8, bh + 8, 10); rr(g, 0xFFFFFF, bx + bw + 4, by + 12, 10, bh - 24, 3);
        rr(g, 0x1A2238, bx, by, bw, bh, 7);
        g.setPaint(new GradientPaint(0, (float) by, c(0x8EF07A), 0, (float) (by + bh), c(0x2EB04A)));
        g.fill(new RoundRectangle2D.Double(bx + 4, by + 4, Math.max(6, (bw - 8) * k), bh - 8, 5, 5));
        octext(g, Lang.f("Charging... %d%%", (int) Math.round(k * 100)), (float) cx, (float) (by + bh + 30), new Font("SansSerif", Font.BOLD, 16), 0xFFFFFF);
    }

    // ================= flashlight: after the first outage it stays in the Garage =================
    /** Puts the flashlight (and its little table) somewhere free in the Garage for good. */
    void parkFlashlight() {
        Floorplan.Spec fl = flashSpec();
        Floorplan.Room gar = fp.get("Garage");
        if (fl == null || gar == null) return;
        fl.task = Game.BATTERIES;                                            // from now on the outage task is "Find the batteries"
        if (fl.room == gar) return;
        for (double ty = gar.y + 0.5; ty < gar.y + gar.h - 1; ty += 0.25)
            for (double tx = gar.x + 0.5; tx < gar.x + gar.w - 1; tx += 0.25) {
                double rx = tx - gar.x;
                if (rx > 2.4 && rx < 7.2) continue;                          // keep the car's way in and out clear
                if (fp.freeRect(gar, tx * T, ty * T, fl.w, fl.h, fl, 0.45)) { fl.room = gar; fl.x = tx * T; fl.y = ty * T; return; }
            }
    }

    // ================= one task at a time =================
    /** The task Robi has started but not finished yet (driving, carrying, half-packed kit...), or null. */
    String activeTask() {
        if (driving) return CAR;
        String c = carriedTask(); if (c != null) return c;
        if (kitAtCloset()) return KIT;
        for (String t : CARRY_TASKS) if (st(t) == 1 && movedOf(t) > 0 && leftOf(t) > 0) return t;
        return null;
    }

    /** The "Day 1 finished!" card: Continue / Quit. */
    public void showDayEnd(String title, String[] rows, IntConsumer cb) {
        modal = new Modal(title, "", new String[]{Lang.tr("Continue"), Lang.tr("Quit")}, cb);
        modal.rows = rows; mBtns = new Rectangle[0];
    }
    /** The "Day 7 finished!" card: no buttons, shown for {@code seconds}, then {@code done} runs (the ending video). */
    public void showDayEndAuto(String title, String[] rows, double seconds, Runnable done) {
        modal = new Modal(title, "", new String[0], i -> done.run());
        modal.rows = rows; modal.autoT = Math.max(1, (int) Math.round(seconds / 0.016)); mBtns = new Rectangle[0];
    }
    /** The "Day 1 of 7" card shown when a day starts. */
    public void showDayCard(String title, String sub, String[] rows, String warn, Runnable done) {
        modal = new Modal(title, sub, new String[]{Lang.tr("Continue")}, i -> done.run());
        modal.rows = rows; modal.warn = warn; mBtns = new Rectangle[0];
    }
    private void drawDayCard(Graphics2D g) {
        Modal m = modal;
        g.setFont(new Font("SansSerif", Font.BOLD, 16));
        List<String> sub = wrap(g, m.text, 560);
        List<String> warn = new ArrayList<>();
        if (m.warn != null) { g.setFont(new Font("SansSerif", Font.BOLD, 15)); warn = wrap(g, m.warn, 560); }
        if (m.text.isEmpty()) sub.clear();
        int bw = 640, bh = (sub.isEmpty() ? 104 : 120) + sub.size() * 22 + m.rows.length * 26 + (warn.isEmpty() ? 0 : warn.size() * 20 + 12) + (m.opts.length == 0 ? 24 : 82);
        int bx = (W - bw) / 2, by = Math.max(6, (H - bh) / 2);
        lightPanel(g, bx, by, bw, bh);
        bigTitle(g, m.title, W / 2.0, by + 70, 56);
        double y = sub.isEmpty() ? by + 118 : by + 104;
        g.setFont(new Font("SansSerif", Font.BOLD, 16)); g.setColor(c(0x101218));
        for (String l : sub) { g.drawString(l, (float) (W / 2.0 - g.getFontMetrics().stringWidth(l) / 2.0), (float) y); y += 22; }
        y += 10;
        for (String r : m.rows) {
            double rw = richWidth(g, r, 17);
            int size = rw > bw - 70 ? 15 : 17;
            rich(g, r, bx + 36, y, size, 0x101218, false); y += 26;
        }
        if (!warn.isEmpty()) {
            y += 6;
            g.setFont(new Font("SansSerif", Font.BOLD, 15)); g.setColor(c(0xC81E1E));
            for (String l : warn) { g.drawString(l, (float) (bx + 36), (float) y); y += 20; }
        }
        if (m.opts.length == 0) return;                                            // last day: no buttons, it closes by itself
        if (m.opts.length == 2) {                                                  // day finished: Continue (blue) + Quit (red)
            Rectangle c0 = new Rectangle(W / 2 - 236, by + bh - 66, 220, 46), c1 = new Rectangle(W / 2 + 16, by + bh - 66, 220, 46);
            mBtns = new Rectangle[]{c0, c1};
            menuButton(g, c0, m.opts[0], 0x1E4CE4, 0x8EA6F0, mxH >= 0 && c0.contains(mxH, myH), true);
            menuButton(g, c1, m.opts[1], 0xE21C1C, 0xC81212, mxH >= 0 && c1.contains(mxH, myH), true);
            return;
        }
        Rectangle r = new Rectangle(W / 2 - 106, by + bh - 66, 212, 46);
        mBtns = new Rectangle[]{r};
        boolean hov = mxH >= 0 && r.contains(mxH, myH);
        g.setColor(new Color(0, 0, 0, 45)); g.fill(new RoundRectangle2D.Double(r.x + 1, r.y + 4, r.width, r.height, 14, 14));
        g.setPaint(new GradientPaint(0, r.y, c(hov ? 0x3A64F0 : 0x1E4CE4), 0, r.y + r.height, c(hov ? 0xA6BAF4 : 0x8EA6F0)));
        g.fill(new RoundRectangle2D.Double(r.x, r.y, r.width, r.height, 14, 14));
        g.setColor(c(0x1A2A5A)); g.setStroke(new BasicStroke(1.4f)); g.draw(new RoundRectangle2D.Double(r.x, r.y, r.width, r.height, 14, 14)); g.setStroke(new BasicStroke(1f));
        g.setFont(new Font("SansSerif", Font.BOLD, 17)); g.setColor(Color.WHITE);
        g.drawString(m.opts[0], (float) (W / 2.0 - g.getFontMetrics().stringWidth(m.opts[0]) / 2.0), r.y + 29f);
    }

    private void card(Graphics2D g, double x, double y, double w, double h) {
        g.setColor(new Color(0, 0, 0, 60)); g.fill(new RoundRectangle2D.Double(x + 2, y + 4, w, h, 18, 18));
        g.setPaint(new GradientPaint(0, (float) y, new Color(46, 96, 168, 225), 0, (float) (y + h), new Color(18, 44, 100, 225)));
        g.fill(new RoundRectangle2D.Double(x, y, w, h, 18, 18));
        g.setColor(new Color(255, 255, 255, 38)); g.fill(new RoundRectangle2D.Double(x + 3, y + 3, w - 6, Math.min(26, h / 3), 14, 14));
        g.setColor(c(0x9CCEF8)); g.setStroke(new BasicStroke(2f)); g.draw(new RoundRectangle2D.Double(x, y, w, h, 18, 18)); g.setStroke(new BasicStroke(1f));
    }
    private void blueBtn(Graphics2D g, Rectangle r, boolean on) {
        g.setColor(new Color(0, 0, 0, 70)); g.fill(new RoundRectangle2D.Double(r.x, r.y + 4, r.width, r.height, 18, 18));          // drop shadow
        g.setColor(Color.WHITE); g.fill(new RoundRectangle2D.Double(r.x - 3, r.y - 3, r.width + 6, r.height + 6, 21, 21));          // white rim
        g.setPaint(new GradientPaint(0, r.y, c(on ? 0x7CCBFF : 0x56B6FF), 0, r.y + r.height, c(on ? 0x2E7CE0 : 0x1F6AD0)));
        g.fill(new RoundRectangle2D.Double(r.x, r.y, r.width, r.height, 17, 17));
        g.setColor(c(0x1450A8)); g.fill(new RoundRectangle2D.Double(r.x + 2, r.y + r.height - 7, r.width - 4, 6, 6, 6));             // bottom lip
        g.setPaint(new GradientPaint(0, r.y + 2, new Color(255, 255, 255, 150), 0, r.y + r.height / 2f, new Color(255, 255, 255, 20)));
        g.fill(new RoundRectangle2D.Double(r.x + 4, r.y + 3, r.width - 8, r.height / 2.0 - 2, 13, 13));                             // gloss
        if (on) { g.setColor(c(0xFFE060)); g.setStroke(new BasicStroke(2.4f)); g.draw(new RoundRectangle2D.Double(r.x - 1, r.y - 1, r.width + 2, r.height + 2, 18, 18)); g.setStroke(new BasicStroke(1f)); }
    }
    private Path2D octagon(Rectangle r, int ch) {
        Path2D p = new Path2D.Double();
        p.moveTo(r.x + ch, r.y); p.lineTo(r.x + r.width - ch, r.y); p.lineTo(r.x + r.width, r.y + ch);
        p.lineTo(r.x + r.width, r.y + r.height - ch); p.lineTo(r.x + r.width - ch, r.y + r.height);
        p.lineTo(r.x + ch, r.y + r.height); p.lineTo(r.x, r.y + r.height - ch); p.lineTo(r.x, r.y + ch); p.closePath();
        return p;
    }
    private void arrowBtn(Graphics2D g, Rectangle r, boolean pressed) {
        Path2D o = octagon(r, 22);
        g.setColor(new Color(70, 110, 160, pressed ? 220 : 150)); g.fill(o);
        g.setColor(c(0xAFC8E2)); g.setStroke(new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(o);
        g.setColor(c(0xE4F0FA)); g.setStroke(new BasicStroke(1.6f)); g.draw(octagon(new Rectangle(r.x + 4, r.y + 4, r.width - 8, r.height - 8), 19));
        g.setStroke(new BasicStroke(1f));
    }
    private void slot(Graphics2D g, int x, int y, boolean selected) {
        rr(g, selected ? 0xE8B830 : 0x78B4F0, x, y, GS, GS, 12);
        rr(g, 0x1E4A96, x + 3, y + 3, GS - 6, GS - 6, 10);
        g.setColor(new Color(255, 255, 255, 25)); g.fill(new RoundRectangle2D.Double(x + 5, y + 5, GS - 10, GS / 2.0 - 5, 8, 8));
    }
    private void fist(Graphics2D g, double cx, double cy, double s, int c1, int c2) {
        AffineTransform o = g.getTransform(); g.translate(cx, cy); g.scale(s, s);
        gr(g, -24, -8, 46, 32, c1, c2, 12);
        for (int i = 0; i < 4; i++) gr(g, -24 + i * 12, -26, 14, 24, c1, c2, 10);
        gr(g, -36, -2, 16, 22, c1, c2, 10);
        g.setColor(new Color(60, 80, 110, 160)); g.setStroke(new BasicStroke(1.4f));
        for (int i = 0; i < 3; i++) g.drawLine(-12 + i * 12, -20, -12 + i * 12, -4);
        g.setTransform(o);
    }
    private void hand(Graphics2D g, double cx, double cy, double s, int rgb, int bg) {
        AffineTransform o = g.getTransform(); g.translate(cx, cy); g.scale(s, s); g.rotate(Math.PI / 4);
        rr(g, rgb, -5, -8, 10, 44, 5); ov(g, rgb, -13, -30, 26, 26); rr(g, bg, -5, -36, 10, 16, 0);
        g.setTransform(o);
    }
    private void icon(Graphics2D g, String n, double cx, double cy, double s) {
        AffineTransform o = g.getTransform(); g.translate(cx, cy); g.scale(s / 48.0, s / 48.0);
        if (Decor.tool(g, n)) { g.setTransform(o); return; }                  // new cartoon pictures (garbage bag, gloves, loppers, ...)
        switch (n) {
            case "hammer": g.rotate(0.55); g.translate(2, -16); g.scale(0.42, 0.42); NailGame.hammer(g); break;
            case "nails": {                                                        // a screw-type nail: navy head, threaded shank
                g.rotate(-0.35);
                g.setColor(c(0x1A1C2C)); g.fillPolygon(new int[]{-5, 5, 1, -1}, new int[]{-6, -6, 26, 26}, 4);
                g.setColor(c(0x4A4E70)); g.fillPolygon(new int[]{-3, 3, 0, 0}, new int[]{-6, -6, 24, 24}, 4);
                for (int i = 0; i < 5; i++) Art.ln(g, 0x1A1C2C, 1.6f, -5 + i * 0.6, -2 + i * 5, 5 - i * 0.6, 1 + i * 5);
                ov(g, 0x1A1C2C, -13, -18, 26, 13); ov(g, 0x3C4064, -11, -17, 22, 10); Art.ova(g, 0x8A90B8, 220, -7, -16, 8, 4);
                Art.ln(g, 0x1A1C2C, 1.6f, -4, -12, 4, -12);
                break;
            }
            case "plywood": {                                                      // a short plank, seen from the end
                Path2D top = new Path2D.Double(); top.moveTo(-22, -8); top.lineTo(14, -8); top.lineTo(22, -14); top.lineTo(-14, -14); top.closePath();
                rr(g, 0x5A2E18, -23.5, -9.5, 39, 23, 3);
                g.setColor(c(0x5A2E18)); g.fill(new Rectangle2D.Double(14, -15.5, 9.5, 22));
                gr(g, -22, -8, 36, 20, 0xE29A5C, 0xC97840, 2);
                g.setColor(c(0x5A2E18)); g.draw(top); g.setColor(c(0xEAA868)); g.fill(top);
                g.setColor(c(0xB86A38)); g.fillPolygon(new int[]{14, 22, 22, 14}, new int[]{-8, -14, 6, 12}, 4);
                Art.ln(g, 0x9A5230, 1.4f, -18, -2, 6, -2); Art.ln(g, 0xF4BC84, 1.4f, -16, 4, 10, 4); Art.ln(g, 0x9A5230, 1.2f, 16, -6, 20, -9);
                break;
            }
            case "toolkit": gr(g, -20, -8, 40, 26, 0xE04040, 0xA82828, 5); rr(g, 0x303038, -9, -16, 18, 7, 3); rr(g, 0xE0C060, -4, 2, 8, 6, 2); break;
            case "sandbags": ov(g, 0xD8C890, -20, -6, 40, 24); g.setColor(c(0xA89860)); g.drawLine(-9, 6, 9, 6); rr(g, 0xC0B070, -7, -14, 14, 9, 4); break;
            case "loppers":                                                         // long-handled pruning shears
                Art.ln(g, 0xE05A48, 5f, -2, 2, -18, 18); Art.ln(g, 0xE05A48, 5f, 2, 2, 18, 18);
                g.setColor(c(0xB8BCC4)); g.fillPolygon(new int[]{-2, -9, -4, 2}, new int[]{2, -18, -19, 0}, 4); g.fillPolygon(new int[]{2, 9, 4, -2}, new int[]{2, -18, -19, 0}, 4);
                ov(g, 0x4A505A, -3, -1, 6, 6); break;
            case "chainsaw": gr(g, -4, -12, 26, 24, 0xF08A2A, 0xC05A10, 6); gr(g, -26, -4, 24, 9, 0xB8BCC4, 0x808690, 3); rr(g, 0x303038, 0, -18, 12, 7, 3); break;
            case "old tires": ov(g, 0x2A2A30, -20, -20, 40, 40); ov(g, 0x8A8A92, -9, -9, 18, 18); break;
            case "rope": g.setStroke(new BasicStroke(5f)); g.setColor(c(0xC8A060)); g.drawOval(-18, -13, 36, 28); g.drawOval(-10, -6, 20, 14); g.setStroke(new BasicStroke(1f)); break;
            case "check valves": rr(g, 0x40A0A0, -22, -7, 44, 16, 5); rr(g, 0x2E7C7C, -7, -16, 14, 32, 5); break;
            case "bag": rr(g, 0x4A0A0A, -17.5, -20.5, 35, 43, 14); gr(g, -15, -18, 30, 38, 0xF05A5A, 0xA82020, 12); rr(g, 0xF4A09A, -10, 2, 20, 12, 5); g.setColor(c(0x6A1010)); g.setStroke(new BasicStroke(3f)); g.drawArc(-8, -27, 16, 16, 0, 180); g.setStroke(new BasicStroke(1f)); break;
            case "garbage bag": ov(g, 0x3A4A66, -18, -8, 36, 28); ov(g, 0x2A3550, -5, -18, 10, 12); break;
            case "gloves": gr(g, -14, -4, 26, 22, 0xE8B030, 0xC08020, 8); for (int i = 0; i < 4; i++) rr(g, 0xE8B030, -14 + i * 7, -20 + (i % 2) * 3, 6, 20, 3); rr(g, 0xE8B030, -22, 2, 10, 13, 4); rr(g, 0x8A5A20, -13, 15, 24, 8, 2); break;
            case "shovel": rr(g, 0x8B5A2B, -3, -26, 6, 36, 2); rr(g, 0x8B5A2B, -10, -28, 20, 5, 2); g.setColor(c(0xA8AEB8)); g.fillPolygon(new int[]{-12, 12, 8, 0, -8}, new int[]{8, 8, 24, 28, 24}, 5); break;
            case "flashlight": rr(g, 0x484850, -22, -6, 30, 12, 5); gr(g, 6, -10, 14, 20, 0xB8BCC4, 0x808690, 3); ov(g, 0xFFE880, 16, -6, 8, 12); rr(g, 0xE04040, -14, -8, 6, 4, 1); break;
            case "batteries": rr(g, 0xE0A020, -17, -14, 13, 30, 3); rr(g, 0x303038, -17, -14, 13, 8, 3); rr(g, 0xE0A020, 2, -14, 13, 30, 3); rr(g, 0x303038, 2, -14, 13, 8, 3); rr(g, 0xB8BCC4, -13, -18, 5, 4, 1); rr(g, 0xB8BCC4, 6, -18, 5, 4, 1); break;
            case "first aid kit": rr(g, 0xB8BCC4, -8, -20, 16, 7, 3); gr(g, -20, -14, 40, 30, 0xFFFFFF, 0xDCE0E8, 5); rr(g, 0xE03030, -3, -9, 6, 20, 1); rr(g, 0xE03030, -10, -2, 20, 6, 1); break;
            case "water jugs": gr(g, -20, -12, 24, 32, 0x80C0F0, 0x4A90D0, 7); rr(g, 0x3A78C8, -14, -20, 12, 8, 2); gr(g, 6, -4, 16, 24, 0x80C0F0, 0x4A90D0, 6); rr(g, 0x3A78C8, 10, -10, 8, 7, 2); break;
            default: break;
        }
        g.setTransform(o);
    }

    /** Little picture that matches what the task is about (plug for appliances, bin for trash, ...). */
    private void taskGlyph(Graphics2D g, String name, double cx, double cy) {
        AffineTransform o = g.getTransform(); g.translate(cx, cy);
        String k = name.toLowerCase();
        if (k.contains("radio")) { rr(g, 0x2A2E38, -16, -8, 32, 22, 5); ov(g, 0xB4BAC4, -12, -3, 12, 12); rr(g, 0x58E070, 3, -3, 10, 5, 2); Art.ln(g, 0x6A7080, 2f, 8, -8, 14, -20); }
        else if (k.contains("flashlight") || k.contains("batteries")) { rr(g, 0x484850, -17, -4, 22, 9, 4); rr(g, 0xB8BCC4, 4, -8, 10, 17, 3); ov(g, 0xFFE070, 12, -6, 9, 12); Art.ln(g, 0xFFC030, 2f, 19, -8, 24, -12); Art.ln(g, 0xFFC030, 2f, 20, 0, 25, 0); Art.ln(g, 0xFFC030, 2f, 19, 8, 24, 12); }
        else if (k.contains("valuables")) { g.setColor(c(0x58C8F0)); g.fillPolygon(new int[]{-15, -8, 8, 15, 0}, new int[]{-5, -14, -14, -5, 16}, 5); g.setColor(c(0xA8E8FF)); g.fillPolygon(new int[]{-8, 8, 0}, new int[]{-14, -14, -5}, 3); g.setColor(c(0x2A8AC0)); g.drawLine(-15, -5, 15, -5); }
        else if (k.contains("food") || k.contains("canned")) { rr(g, 0xD8503A, -11, -11, 22, 26, 5); rr(g, 0xE8E8EE, -11, -11, 22, 6, 3); rr(g, 0xFFE0A0, -11, 0, 22, 8, 0); ov(g, 0xD8503A, -4, 1, 8, 6); }
        else if (k.contains("first aid")) { rr(g, 0xFFFFFF, -15, -10, 30, 24, 5); outline(g, 0xB4BCC6, -15, -10, 30, 24, 5); rr(g, 0xB8BCC4, -6, -15, 12, 6, 3); rr(g, 0xE03030, -3, -6, 6, 16, 1); rr(g, 0xE03030, -8, -1, 16, 6, 1); }
        else if (k.contains("survival kit")) { rr(g, 0xE03A3A, -13, -13, 26, 30, 10); rr(g, 0xF4A09A, -9, 2, 18, 10, 4); Art.ln(g, 0x6A1010, 3f, -5, -14, 5, -14); }
        else if (k.contains("water jugs")) { rr(g, 0x58A8E8, -10, -8, 20, 24, 6); rr(g, 0x3A78C8, -5, -15, 10, 8, 2); ova(g, 0xFFFFFF, 130, -6, -4, 5, 12); }
        else if (k.contains("appliances")) { rr(g, 0x30343C, -10, -4, 20, 16, 4); rr(g, 0x8A909A, -6, -15, 4, 11, 1); rr(g, 0x8A909A, 2, -15, 4, 11, 1); Art.ln(g, 0x30343C, 3f, 0, 12, 0, 17); Art.ln(g, 0x30343C, 3f, 0, 17, 8, 19); }
        else if (k.contains("electric") || k.contains("power outage") || k.contains("circuit")) { g.setColor(c(0xFFD030)); g.fillPolygon(new int[]{5, -9, -1, -6, 9, 1}, new int[]{-16, 2, 2, 16, -4, -4}, 6); g.setColor(c(0xC08A00)); g.setStroke(new BasicStroke(1.4f)); strokePoly(g, new int[]{5, -9, -1, -6, 9, 1}, new int[]{-16, 2, 2, 16, -4, -4}); g.setStroke(new BasicStroke(1f)); }
        else if (k.contains("door") && !k.contains("outdoor")) { rr(g, 0x8E5E34, -11, -16, 22, 32, 3); outline(g, 0x5A3A1E, -11, -16, 22, 32, 3); ov(g, 0xE8C860, 4, 0, 5, 5); rr(g, 0xB8824E, -8, -12, 16, 10, 2); }
        else if (k.contains("sandbag")) { ov(g, 0xD8C890, -16, 2, 20, 12); ov(g, 0xD8C890, 0, 2, 20, 12); ov(g, 0xC8B880, -8, -9, 22, 12); Art.ln(g, 0xA89860, 1.2f, -10, 8, -2, 8); }
        else if (k.contains("window") || k.contains("plywood")) { rr(g, 0xF4F0E4, -15, -15, 30, 30, 3); for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) rr(g, 0xA8D8F4, -12 + i * 13, -12 + j * 13, 11, 11, 2); outline(g, 0x8A7A5A, -15, -15, 30, 30, 3); }
        else if (k.contains("evacuation")) { rr(g, 0xF4F0E4, -15, -13, 30, 26, 2); outline(g, 0x7A6A4A, -15, -13, 30, 26, 2); g.setColor(c(0xE03030)); g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); Path2D r = new Path2D.Double(); r.moveTo(-9, 8); r.lineTo(-9, -4); r.lineTo(8, -4); g.draw(r); g.setStroke(new BasicStroke(1f)); ov(g, 0xE03030, 5, -8, 8, 8); }
        else if (k.contains("documents")) { rr(g, 0xE8F0F8, -13, -14, 20, 26, 2); rr(g, 0xFFFFFF, -6, -10, 20, 26, 2); outline(g, 0x9AA4B4, -6, -10, 20, 26, 2); for (int i = 0; i < 4; i++) Art.ln(g, 0x58A8E8, 1.6f, -2, -4 + i * 6, 10, -4 + i * 6); }
        else if (k.contains("whistle") || k.contains("hygiene")) { ov(g, 0xC0C4CC, -14, -3, 20, 20); rr(g, 0xC0C4CC, 0, -3, 17, 9, 3); ov(g, 0x30343C, -8, 3, 8, 8); g.setColor(c(0x9AA2AC)); g.setStroke(new BasicStroke(2.4f)); g.drawArc(-5, -14, 14, 14, 0, 180); g.setStroke(new BasicStroke(1f)); }
        else if (k.contains("check valves")) { rr(g, 0x40A0A0, -16, -5, 32, 10, 4); rr(g, 0x2E7C7C, -5, -10, 10, 20, 3); Art.ln(g, 0xE04040, 3f, -9, -13, 9, -13); Art.ln(g, 0xE04040, 3f, 0, -13, 0, -9); }
        else if (k.contains("hazardous")) { g.setColor(c(0xFFD030)); g.fillPolygon(new int[]{0, 16, -16}, new int[]{-16, 13, 13}, 3); g.setColor(c(0x5A4A00)); g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); strokePoly(g, new int[]{0, 16, -16}, new int[]{-16, 13, 13}); Art.ln(g, 0x30343C, 3f, 0, -5, 0, 4); g.setStroke(new BasicStroke(1f)); ov(g, 0x30343C, -1.8, 7, 4, 4); }
        else if (k.contains("clothes") || k.contains("blankets") || k.contains("laundry")) { g.setColor(c(0x58A8E8)); g.fillPolygon(new int[]{-16, -7, -4, 4, 7, 16, 11, 7, 7, -7, -7, -11}, new int[]{-6, -14, -10, -10, -14, -6, 1, -1, 15, 15, -1, 1}, 12); ov(g, 0xFFFFFF, -4, -12, 8, 6); }
        else if (k.contains("ceiling")) { g.setColor(c(0x9A6A44)); g.fillPolygon(new int[]{-17, 0, 17}, new int[]{0, -16, 0}, 3); rr(g, 0xB88A5A, -12, 0, 24, 6, 0); ov(g, 0x3C86D2, -4, 8, 8, 10); Art.ln(g, 0x3C86D2, 2f, 0, 6, 0, 9); }
        else if (k.contains("tires")) { ov(g, 0x2A2A30, -16, -16, 32, 32); ov(g, 0x8A8A92, -7, -7, 14, 14); ov(g, 0x4A4A52, -3, -3, 6, 6); }
        else if (k.contains("phones")) { rr(g, 0x20242C, -9, -16, 18, 32, 5); rr(g, 0x58B8F0, -7, -12, 14, 22, 2); g.setColor(c(0xFFD030)); g.fillPolygon(new int[]{2, -4, 0, -2, 4, 1}, new int[]{-9, 0, 0, 8, -2, -2}, 6); }
        else if (k.contains("notice board")) { rr(g, 0xB4824E, -16, -13, 32, 26, 3); rr(g, 0xD8B078, -13, -10, 26, 20, 2); rr(g, 0xFFF8C8, -10, -7, 10, 9, 1); rr(g, 0xC8F0C8, 2, -4, 9, 10, 1); ov(g, 0xE03838, -6, -9, 3, 3); ov(g, 0x3A78C8, 5, -6, 3, 3); }
        else if (k.contains("trash") || k.contains("debris") || k.contains("garbage")) { rr(g, 0x6E7884, -10, -8, 20, 24, 3); rr(g, 0x8A94A0, -13, -13, 26, 6, 3); rr(g, 0x8A94A0, -4, -17, 8, 5, 2); for (int i = -1; i <= 1; i++) Art.ln(g, 0x4A525C, 1.6f, i * 5, -3, i * 5, 12); }
        else if (k.contains("dog")) { ov(g, 0xB8864A, -9, 0, 18, 15); ov(g, 0xB8864A, -15, -10, 8, 10); ov(g, 0xB8864A, -6, -15, 8, 10); ov(g, 0xB8864A, 2, -15, 8, 10); ov(g, 0xB8864A, 8, -10, 8, 10); }
        else if (k.contains("lpg")) { rr(g, 0x9AA4B0, -10, -10, 20, 28, 10); rr(g, 0xE04848, -10, 2, 20, 8, 0); rr(g, 0x8A909A, -3, -16, 6, 7, 2); Art.ln(g, 0x8A909A, 2.4f, 0, -16, 8, -16); }
        else if (k.contains("ditch")) { Art.ln(g, 0x8B5A2B, 4f, 8, -16, -3, 6); g.setColor(c(0xA8AEB8)); g.fillPolygon(new int[]{-14, 2, 0, -8, -14}, new int[]{4, 4, 18, 16, 12}, 5); }
        else if (k.contains("fence")) { for (int i = 0; i < 3; i++) rr(g, 0xD9B078, -15 + i * 11, -12, 9, 26, 2); Art.ln(g, 0x8A6128, 3f, -16, -4, 16, -4); Art.ln(g, 0x8A6128, 3f, -16, 6, 16, 6); }
        else if (k.contains("coconut")) { Art.ln(g, 0x2F8A3E, 4f, 0, -2, -14, -12); Art.ln(g, 0x2F8A3E, 4f, 0, -2, 14, -12); Art.ln(g, 0x2F8A3E, 4f, 0, -2, 0, -16); ov(g, 0x6A4A2E, -12, 0, 14, 14); ov(g, 0x6A4A2E, 0, 3, 14, 14); ov(g, 0xC8A878, -7, 4, 4, 4); }
        else if (k.contains("gutters")) { rr(g, 0x58606A, -16, -3, 32, 10, 3); for (int i = 0; i < 5; i++) Art.ln(g, 0x20262E, 1.6f, -12 + i * 6, -1, -12 + i * 6, 5); ova(g, 0x8A6A2A, 230, -14, -10, 11, 6); ova(g, 0x6A8A2A, 230, 3, -12, 11, 6); ova(g, 0x3C86D2, 200, -6, 10, 12, 6); }
        else if (k.contains("rope")) { g.setColor(c(0xC8A060)); g.setStroke(new BasicStroke(4f)); g.drawOval(-14, -11, 28, 22); g.drawOval(-8, -6, 16, 12); g.setStroke(new BasicStroke(1f)); }
        else if (k.contains("indoors")) { g.setColor(c(0xC85A48)); g.fillPolygon(new int[]{-17, 0, 17}, new int[]{-2, -16, -2}, 3); rr(g, 0xF0D8A8, -12, -2, 24, 16, 0); rr(g, 0x8E5E34, -3, 4, 7, 10, 1); Art.ln(g, 0x3AB45A, 3f, -17, 8, -13, 8); }
        else if (k.contains("tree")) { ov(g, 0x3E9446, -14, -17, 28, 24); ov(g, 0x58B058, -8, -15, 12, 10); rr(g, 0x7A5632, -3, 5, 6, 13, 1); }
        else { rr(g, 0xFFFFFF, -12, -14, 24, 28, 4); Art.ln(g, 0xE03838, 3.4f, 0, -8, 0, 3); ov(g, 0xE03838, -2.5, 7, 5, 5); }
        g.setTransform(o);
    }

    // ================= mission pop-up (task button) =================
    private static final int MX = 190, MY = 36, MW = 580, ROW0 = MY + 92, ROWH = 108, VIEWH = 308;
    private double listScroll = 0, drag0Y, drag0S; private boolean listDrag = false, dragMoved = false;
    private int pressRow = -1;
    public void scroll(double dy) { if (tasksOpen) listScroll = clampScroll(listScroll + dy * 0.6); }
    private double clampScroll(double v) { return Math.max(0, Math.min(Math.max(0, game.getTasks().size() * ROWH - VIEWH), v)); }
    private final Rectangle missionOk = new Rectangle(MX + MW - 150, MY + 408, 112, 38), missionX = new Rectangle(MX + MW - 46, MY, 46, 46);

    private void missionClick(int mx, int my) {
        if (missionX.contains(mx, my) || missionOk.contains(mx, my) || mx < MX || mx > MX + MW || my < MY || my > MY + 460) { tasksOpen = false; return; }
        if (mx >= MX + 16 && mx <= MX + MW - 16 && my >= ROW0 && my < ROW0 + VIEWH) { listDrag = true; dragMoved = false; drag0Y = my; drag0S = listScroll; pressRow = (int) ((my - ROW0 + listScroll) / ROWH); }
    }
    private void strokePoly(Graphics2D g, int[] xs, int[] ys) { Path2D p = new Path2D.Double(); p.moveTo(xs[0], ys[0]); for (int i = 1; i < xs.length; i++) p.lineTo(xs[i], ys[i]); p.closePath(); g.draw(p); }
    private void outline(Graphics2D g, int rgb, double x, double y, double w, double h, double arc) { Art.outline(g, rgb, x, y, w, h, arc); }
    private void drawMission(Graphics2D g) {
        g.setColor(new Color(10, 8, 24, 150)); g.fillRect(0, 0, W, H);
        // cream card with dashed stitching + title
        g.setColor(new Color(0, 0, 0, 70)); g.fill(new RoundRectangle2D.Double(MX + 3, MY + 6, MW, 460, 26, 26));
        rr(g, 0xFBF1D6, MX, MY, MW, 460, 26);
        g.setColor(c(0xD8C28A)); g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{7f, 5f}, 0f));
        g.draw(new RoundRectangle2D.Double(MX + 8, MY + 8, MW - 16, 444, 20, 20)); g.setStroke(new BasicStroke(1f));
        g.setFont(new Font("SansSerif", Font.BOLD, 34)); g.setColor(c(0x5A3A1E)); g.drawString(Lang.tr("Mission"), MX + 44, MY + 62);
        // Robi peeks out from behind the task list: his upper half shows above the first card
        Image peek = Sprites.FRAMES[(tick / 90) % 2 == 0 ? 0 : 1];
        if (peek != null) {
            double ph = 165, pw = ph * Sprites.ASPECT, pcx = MX + MW - 130;
            double top = ROW0 + 2 - 0.68 * ph;                                          // head, visor and the top of his body above the list
            Shape pc = g.getClip(); g.clip(new Rectangle2D.Double(MX, MY - 40, MW, ROW0 + 2 - (MY - 40)));
            g.drawImage(peek, (int) Math.round(pcx - Sprites.CX * pw), (int) Math.round(top), (int) Math.round(pw), (int) Math.round(ph), null);
            g.setClip(pc);
        }
        // one yellow card per task, in a scrollable list
        listScroll = clampScroll(listScroll);
        int total = game.getTasks().size();
        Shape ocl = g.getClip(); g.clip(new Rectangle2D.Double(MX + 6, ROW0, MW - 12, VIEWH));
        for (int i = 0; i < total; i++) {
            Task t = game.getTasks().get(i); double y = ROW0 + i * ROWH - listScroll;
            if (y + ROWH < ROW0 || y > ROW0 + VIEWH) continue;
            boolean selRow = i == sel; double cx0 = MX + 8, cw0 = MW - 40, ch0 = ROWH - 10;
            if (t.isDone()) gr(g, cx0, y, cw0, ch0, selRow ? 0xB4BAC4 : 0xA8AEB8, selRow ? 0x8A929E : 0x8E95A0, 18);   // finished: grey
            else gr(g, cx0, y, cw0, ch0, selRow ? 0xFFD03A : 0xFFC61E, selRow ? 0xFFB000 : 0xFFB814, 18);
            g.setColor(new Color(255, 255, 255, 60)); g.fill(new RoundRectangle2D.Double(cx0 + 6, y + 4, cw0 - 12, 20, 12, 12));
            if (selRow) { g.setColor(c(t.isDone() ? 0x5A626E : 0x9A5A00)); g.setStroke(new BasicStroke(3f)); g.draw(new RoundRectangle2D.Double(cx0, y, cw0, ch0, 18, 18)); g.setStroke(new BasicStroke(1f)); }
            double ix = cx0 + 52, iy = y + 38;                                                 // clipboard icon
            rr(g, t.isDone() ? 0xE4E7EC : 0xFFFFFF, ix - 24, iy - 28, 48, 56, 12); outline(g, t.isDone() ? 0x9AA2AE : 0xE8C060, ix - 24, iy - 28, 48, 56, 12);
            taskGlyph(g, t.getName(), ix, iy);
            if (t.isDone()) { ov(g, 0x3AB45A, ix + 8, iy + 10, 22, 22); g.setColor(Color.WHITE); g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(new Line2D.Double(ix + 13, iy + 21, ix + 17, iy + 25)); g.draw(new Line2D.Double(ix + 17, iy + 25, ix + 25, iy + 15)); g.setStroke(new BasicStroke(1f)); }
            rr(g, t.isDone() ? 0xD4D8DE : 0xFFF4C8, ix - 34, iy + 32, 68, 22, 11);
            g.setFont(new Font("SansSerif", Font.BOLD, 13)); g.setColor(c(t.isDone() ? 0x5A626E : 0x8A5A00));
            String pill = (i + 1) + "/" + total; g.drawString(pill, (float) (ix - g.getFontMetrics().stringWidth(pill) / 2.0), (float) (iy + 48));
            int tx = (int) cx0 + 108, tw = (int) cw0 - 130; double ty = y + 32;
            g.setFont(new Font("SansSerif", Font.BOLD, 19)); g.setColor(c(t.isDone() ? 0x4A525E : 0x6A3A00));
            for (String l : wrap(g, (t instanceof ChallengeTask ? "? " : "") + Lang.tr(t.getName()), tw)) { g.drawString(l, tx, (float) ty); ty += 23; }
            g.setFont(new Font("SansSerif", Font.PLAIN, 13)); g.setColor(c(t.isDone() ? 0x5A626E : 0x7A4A10));
            String pr = PROBLEM.get(t.getName());
            if (pr != null) for (String l : wrap(g, Lang.tr(pr), tw)) { if (ty > y + ch0 - 6) break; g.drawString(l, tx, (float) ty); ty += 16; }
            for (String d : t.details().split("\\n")) {
                if (d.startsWith("Full points") || d.startsWith("Type:") || d.startsWith("Where:") || d.startsWith("Tools:") || d.startsWith("Difficulty") || d.startsWith("Importance")) continue;
                for (String l : wrap(g, Lang.tr(d), tw)) { if (ty > y + ch0 - 6) break; g.drawString(l, tx, (float) ty); ty += 16; }
            }
            if (t.isDone()) octext(g, Lang.tr("DONE"), (float) (cx0 + cw0 - 44), (float) (y + ch0 - 12), new Font("SansSerif", Font.BOLD, 15), 0x3AB45A);
        }
        g.setClip(ocl);
        double maxS = Math.max(0, total * ROWH - VIEWH);
        if (maxS > 0) {                                                               // scroll bar
            double th = Math.max(30, VIEWH * VIEWH / (VIEWH + maxS)), ty0 = ROW0 + (VIEWH - th) * (listScroll / maxS);
            rr(g, 0xE8D8A8, MX + MW - 22, ROW0, 8, VIEWH, 8); rr(g, 0xC89A30, MX + MW - 22, ty0, 8, th, 8);
        }
        // OK + close
        g.setColor(Color.WHITE); g.fill(new RoundRectangle2D.Double(missionOk.x - 3, missionOk.y - 3, missionOk.width + 6, missionOk.height + 6, 20, 20));
        gr(g, missionOk.x, missionOk.y, missionOk.width, missionOk.height, 0x8EE24A, 0x3FA81A, 16);
        octext(g, "OK", missionOk.x + missionOk.width / 2f, missionOk.y + 28f, new Font("SansSerif", Font.BOLD, 24), 0xFFFFFF);
        Path2D tri = new Path2D.Double(); tri.moveTo(MX + MW - 46, MY); tri.lineTo(MX + MW, MY); tri.lineTo(MX + MW, MY + 46); tri.closePath();
        Shape oc2 = g.getClip(); g.clip(new RoundRectangle2D.Double(MX, MY, MW, 460, 26, 26));
        g.setColor(c(0xE23A3A)); g.fill(tri); g.setClip(oc2);
        g.setColor(Color.WHITE); g.setStroke(new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(MX + MW - 24, MY + 10, MX + MW - 12, MY + 22)); g.draw(new Line2D.Double(MX + MW - 12, MY + 10, MX + MW - 24, MY + 22)); g.setStroke(new BasicStroke(1f));
    }

    private void drawHud(Graphics2D g) {
        Player p = game.getPlayer();
        int s = Math.max(0, game.getSecondsLeft());
        Font f12 = new Font("SansSerif", Font.BOLD, 12), f14 = new Font("SansSerif", Font.BOLD, 14), f26 = new Font("SansSerif", Font.BOLD, 26);

        // ---------- left column: menu, tasks, guide, emote, zoom ----------
        AffineTransform leftT = g.getTransform(); g.translate(12, 64); g.scale(K, K); g.translate(-12, -64);
        blueBtn(g, menuBtn, menuOpen);                                       // MENU: hamburger
        g.setColor(Color.WHITE);
        for (int i = 0; i < 3; i++) g.fill(new RoundRectangle2D.Double(menuBtn.x + 15, menuBtn.y + 14 + i * 11, 28, 6, 4, 4));

        blueBtn(g, taskBtn, tasksOpen);                                      // TASKS: clipboard with ticks
        double cbx = taskBtn.x + 15, cby = taskBtn.y + 9;
        g.setColor(Color.WHITE); g.fill(new RoundRectangle2D.Double(cbx, cby + 4, 28, 36, 6, 6));
        g.setColor(c(0x2A78D0)); g.fill(new RoundRectangle2D.Double(cbx + 7, cby, 14, 9, 4, 4));
        g.setColor(c(0x3AB45A)); g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < 3; i++) {
            double yy = cby + 17 + i * 9;
            g.draw(new Line2D.Double(cbx + 5, yy, cbx + 7.5, yy + 2.5)); g.draw(new Line2D.Double(cbx + 7.5, yy + 2.5, cbx + 11.5, yy - 2.5));
            g.setColor(c(0x9AB4D4)); g.fill(new RoundRectangle2D.Double(cbx + 14, yy - 1, 10, 3, 2, 2)); g.setColor(c(0x3AB45A));
        }
        g.setStroke(new BasicStroke(1f));
        int pending = 0; for (Task t : game.getTasks()) if (!t.isDone()) pending++;
        if (pending > 0) {                                                   // red badge with the number of tasks left
            g.setColor(Color.WHITE); g.fill(new Ellipse2D.Double(taskBtn.x + taskBtn.width - 20, taskBtn.y - 7, 24, 24));
            g.setColor(c(0xE03838)); g.fill(new Ellipse2D.Double(taskBtn.x + taskBtn.width - 18, taskBtn.y - 5, 20, 20));
            octext(g, String.valueOf(pending), taskBtn.x + taskBtn.width - 8f, taskBtn.y + 10f, f12, 0xFFFFFF);
        }

        blueBtn(g, helpBtn, helpOpen);                                       // GUIDE: "?" badge
        g.setColor(Color.WHITE); g.fill(new Ellipse2D.Double(helpBtn.x + 12, helpBtn.y + 8, 34, 34));
        g.setColor(c(0x2A78D0)); g.setStroke(new BasicStroke(2f)); g.draw(new Ellipse2D.Double(helpBtn.x + 14.5, helpBtn.y + 10.5, 29, 29)); g.setStroke(new BasicStroke(1f));
        g.setFont(new Font("SansSerif", Font.BOLD, 26)); g.setColor(c(0x1A62B8));
        g.drawString("?", helpBtn.x + 29f - g.getFontMetrics().stringWidth("?") / 2f, helpBtn.y + 35f);

        g.setColor(new Color(40, 60, 90, 120)); g.fill(new RoundRectangle2D.Double(zoomBtn.x, zoomBtn.y, zoomBtn.width, zoomBtn.height, 14, 14));
        g.setColor(c(0xDCE8F4)); g.setStroke(new BasicStroke(3f)); g.drawOval(zoomBtn.x + 12, zoomBtn.y + 8, 26, 26); g.drawLine(zoomBtn.x + 34, zoomBtn.y + 32, zoomBtn.x + 46, zoomBtn.y + 44);
        g.drawLine(zoomBtn.x + 19, zoomBtn.y + 21, zoomBtn.x + 31, zoomBtn.y + 21);                                        // "-" when zoomed in (zoom out)
        if (zoomMul < 1.1) g.drawLine(zoomBtn.x + 25, zoomBtn.y + 15, zoomBtn.x + 25, zoomBtn.y + 27);                   // "+" when zoomed out (zoom in)
        g.setStroke(new BasicStroke(1f));

        g.setTransform(leftT);

        // ---------- top-right: stopwatch + countdown banner ----------
        AffineTransform hudT = g.getTransform(); g.translate(948, 6); g.scale(0.72, 0.72); g.translate(-948, -6);
        double scx = 764, scy = 38, sr = 23;
        double bx = 790, by = 18, bw = 156, bh = 34;
        boolean low = s <= 30;
        double frac = Math.max(0, Math.min(1, s / (double) Game.DAY_SECONDS));
        g.setColor(new Color(0, 0, 0, 55)); g.fill(new RoundRectangle2D.Double(bx + 2, by + 4, bw, bh, 12, 12));
        g.setColor(Color.WHITE); g.fill(new RoundRectangle2D.Double(bx - 3, by - 3, bw + 6, bh + 6, 15, 15));
        g.setPaint(new GradientPaint(0, (float) by, c(low ? 0xFF7A7A : 0x5CC4FF), 0, (float) (by + bh), c(low ? 0xD83A3A : 0x2A9AEA)));
        g.fill(new RoundRectangle2D.Double(bx, by, bw, bh, 12, 12));
        g.setColor(new Color(255, 255, 255, 70)); g.fill(new RoundRectangle2D.Double(bx + 3, by + 2, bw - 6, bh / 2.0 - 2, 9, 9));
        octext(g, String.format("%d:%02d", s / 60, s % 60), (float) (bx + bw / 2 + 12), (float) (by + 26), new Font("SansSerif", Font.BOLD, 23), 0xFFFFFF);
        double tx = bx + 12, ty = by + bh + 9, tw2 = bw - 16;                          // progress bar under the banner
        g.setColor(Color.WHITE); g.fill(new RoundRectangle2D.Double(tx - 2, ty - 2, tw2 + 4, 12, 8, 8));
        g.setColor(c(0x4A5058)); g.fill(new RoundRectangle2D.Double(tx, ty, tw2, 8, 6, 6));
        if (frac > 0.003) { g.setPaint(new GradientPaint(0, (float) ty, c(low ? 0xFFB0B0 : 0xF4F8FF), 0, (float) (ty + 8), c(low ? 0xE04040 : 0xB4BCC8))); g.fill(new RoundRectangle2D.Double(tx, ty, Math.max(7, tw2 * frac), 8, 6, 6)); }
        octext(g, Lang.f("DAY %d/%d", game.getDay(), Game.DAYS), (float) (bx + bw - 30), (float) (ty + 28), new Font("SansSerif", Font.BOLD, 12), 0xFFE060);
        // stopwatch
        g.setColor(Color.WHITE); g.setStroke(new BasicStroke(3.4f)); g.draw(new Ellipse2D.Double(scx - 6, scy - sr - 13, 12, 12));
        g.setColor(c(0x9AA2AC)); g.setStroke(new BasicStroke(1.6f)); g.draw(new Ellipse2D.Double(scx - 6, scy - sr - 13, 12, 12)); g.setStroke(new BasicStroke(1f));
        g.setColor(Color.WHITE); g.fill(new RoundRectangle2D.Double(scx - 6, scy - sr - 5, 12, 8, 3, 3));
        g.setColor(Color.WHITE); g.fill(new Ellipse2D.Double(scx - sr - 5, scy - sr - 5, (sr + 5) * 2, (sr + 5) * 2));
        g.setPaint(new GradientPaint(0, (float) (scy - sr), c(0xE4E8EE), 0, (float) (scy + sr), c(0x9AA2AC))); g.fill(new Ellipse2D.Double(scx - sr, scy - sr, sr * 2, sr * 2));
        boolean night = frac < 0.35;                                             // sun while the day is young, moon near its end
        g.setPaint(new GradientPaint(0, (float) (scy - sr), c(night ? 0x2A3A78 : 0x8ADCFF), 0, (float) (scy + sr), c(night ? 0x0E1840 : 0x4AA8F0)));
        g.fill(new Ellipse2D.Double(scx - sr + 5, scy - sr + 5, (sr - 5) * 2, (sr - 5) * 2));
        if (night) {
            ov(g, 0xFFF4C8, scx - 9, scy - 10, 20, 20); ov(g, 0x16224E, scx - 4, scy - 13, 19, 19);
            g.setColor(c(0xFFF4C8)); g.fillRect((int) scx + 9, (int) scy + 6, 3, 3); g.fillRect((int) scx - 13, (int) scy - 8, 2, 2);
        } else {
            g.setColor(c(0xFFC93C)); g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int i = 0; i < 8; i++) { double an = i * Math.PI / 4 + tick * 0.01; g.draw(new Line2D.Double(scx + Math.cos(an) * 9, scy + Math.sin(an) * 9, scx + Math.cos(an) * 13, scy + Math.sin(an) * 13)); }
            g.setStroke(new BasicStroke(1f)); ov(g, 0xFFE070, scx - 7, scy - 7, 14, 14); ov(g, 0xFFF6B0, scx - 4, scy - 5, 6, 6);
        }
        if (frac > 0.002) {                                                      // time-left ring
            g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.setColor(c(low ? 0xE83838 : 0x3CC060));
            g.draw(new Arc2D.Double(scx - sr + 2.5, scy - sr + 2.5, (sr - 2.5) * 2, (sr - 2.5) * 2, 90, -360 * frac, Arc2D.OPEN)); g.setStroke(new BasicStroke(1f));
        }

        g.setTransform(hudT);
        drawMapButton(g);
        // ---------- player card: avatar, name, health bar ----------
        AffineTransform hudH = g.getTransform(); g.translate(10, 8); g.scale(0.72, 0.72); g.translate(-10, -8);
        int hp = Math.max(0, Math.min(100, p.getHealth()));
        double px0 = 10, py0 = 8, pw0 = 238, ph0 = 60;
        g.setColor(new Color(0, 0, 0, 50)); g.fill(new RoundRectangle2D.Double(px0 + 2, py0 + 4, pw0, ph0, 24, 24));
        g.setColor(Color.WHITE); g.fill(new RoundRectangle2D.Double(px0, py0, pw0, ph0, 24, 24));
        double acx = px0 + 32, acy = py0 + 31, ar0 = 29;
        g.setColor(c(0x8EE4F4)); g.fill(new Ellipse2D.Double(acx - ar0 - 3, acy - ar0 - 3, (ar0 + 3) * 2, (ar0 + 3) * 2));
        g.setColor(c(0xD6F0FA)); g.fill(new Ellipse2D.Double(acx - ar0, acy - ar0, ar0 * 2, ar0 * 2));
        drawAvatar(g, acx, acy, ar0);
        g.setFont(new Font("SansSerif", Font.BOLD, 17)); g.setColor(c(0x6A7280)); g.drawString("Robi", (float) (px0 + 72), (float) (py0 + 24));
        g.setFont(new Font("SansSerif", Font.BOLD, 17)); String hs = String.valueOf(hp);
        double hw0 = g.getFontMetrics().stringWidth(hs);
        g.setColor(c(hp > 30 ? 0xF4A040 : 0xE84848)); g.drawString(hs, (float) (px0 + pw0 - 44 - hw0), (float) (py0 + 24));
        double hb = hp < 30 ? 1 + 0.12 * Math.sin(tick * 0.4) : 1;                    // heart beats faster when health is low
        AffineTransform ho = g.getTransform(); g.translate(px0 + pw0 - 26, py0 + 17); g.scale(hb * 0.62, hb * 0.62);
        Path2D heart = new Path2D.Double(); heart.moveTo(0, 12); heart.curveTo(-22, -4, -12, -20, 0, -8); heart.curveTo(12, -20, 22, -4, 0, 12);
        g.setPaint(new GradientPaint(0, -16, c(0xFF8A9A), 0, 12, c(0xD81E3C))); g.fill(heart);
        g.setColor(c(0x8A1028)); g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(heart);
        g.setTransform(ho); g.setStroke(new BasicStroke(1f));
        double hbx = px0 + 72, hby = py0 + 33, hbw = pw0 - 90, hbh = 14;
        g.setColor(c(0xCFE6F8)); g.fill(new RoundRectangle2D.Double(hbx, hby, hbw, hbh, 8, 8));
        if (hp > 0) {
            int top = hp > 60 ? 0x3CB4FF : hp > 30 ? 0xFFD060 : 0xFF7070, bot = hp > 60 ? 0x1E86E0 : hp > 30 ? 0xE09020 : 0xC82828;
            g.setPaint(new GradientPaint(0, (float) hby, c(top), 0, (float) (hby + hbh), c(bot)));
            g.fill(new RoundRectangle2D.Double(hbx, hby, Math.max(10, hbw * hp / 100.0), hbh, 8, 8));
            g.setColor(new Color(255, 255, 255, 80)); g.fill(new RoundRectangle2D.Double(hbx + 3, hby + 2, Math.max(4, hbw * hp / 100.0 - 6), 4, 4, 4));
        }

        g.setTransform(hudH);

        // D-pad (bottom-left) + act / do-task buttons (bottom-right): hidden now - use the keyboard (arrows/WASD, E, F)
        if (SHOW_TOUCH_CONTROLS) {
            Rectangle[] dp = {upBtn, leftBtn, rightBtn, downBtn};
            boolean[] dn = {mU, mL, mR, mD};
            double dcx = 109, dcy = 457;
            g.setColor(new Color(70, 110, 160, 90)); g.fill(new RoundRectangle2D.Double(dcx - 78, dcy - 78, 156, 156, 60, 60));
            for (int i = 0; i < 4; i++) {
                Rectangle b2 = dp[i]; arrowBtn(g, b2, dn[i]);
                double cx = b2.x + b2.width / 2.0, cy = b2.y + b2.height / 2.0;
                double ux = i == 1 ? -1 : i == 2 ? 1 : 0, uy = i == 0 ? -1 : i == 3 ? 1 : 0;
                Path2D tri = new Path2D.Double();
                tri.moveTo(cx + ux * 15 , cy + uy * 15);
                tri.lineTo(cx - ux * 8 + uy * 13, cy - uy * 8 + ux * 13); tri.lineTo(cx - ux * 8 - uy * 13, cy - uy * 8 - ux * 13); tri.closePath();
                g.setPaint(new GradientPaint(0, (float) cy - 15, c(0xEAF2FA), 0, (float) cy + 15, c(0x9AB4D4))); g.fill(tri);
                g.setColor(c(0x5A7898)); g.setStroke(new BasicStroke(1.6f)); g.draw(tri); g.setStroke(new BasicStroke(1f));
            }
            ov(g, 0x3A5A82, dcx - 9, dcy - 9, 18, 18);
            arrowBtn(g, actBtn, false); arrowBtn(g, fistBtn, punchT > 0);
            hand(g, actBtn.x + actBtn.width / 2.0 - 4, actBtn.y + actBtn.height / 2.0 - 8, 1.0, 0xEAF2FA, 0x9AB4D4);
            octext(g, "ACT", actBtn.x + actBtn.width / 2f, actBtn.y + actBtn.height - 14f, f12, 0xFFFFFF);
            fist(g, fistBtn.x + fistBtn.width / 2.0 + 4, fistBtn.y + fistBtn.height / 2.0 + 2, 1.05, 0xEAF2FA, 0x9AB4D4);
            octext(g, "DO TASK", fistBtn.x + fistBtn.width / 2f, fistBtn.y + fistBtn.height - 14f, f12, 0xFFFFFF);
        }

        Rectangle tb = tab();
        if (expanded) {
            RoundRectangle2D box = new RoundRectangle2D.Double(GX - 10, GY - 10, 5 * 58 + 18, 58 + 18, 18, 18);
            g.setColor(new Color(20, 70, 140, 215)); g.fill(box);
            g.setColor(c(0x9CCEF8)); g.setStroke(new BasicStroke(2f)); g.draw(box);
            List<String> inv = p.getTools();
            for (int i = 0; i < 5; i++) {
                int x = GX + i * 58, y = GY;
                String t = i >= 2 && i - 2 < inv.size() ? inv.get(i - 2) : null;
                slot(g, x, y, i == 0 || (t != null && t.equals(equipped)));
                if (i == 0) fist(g, x + GS / 2.0 + 2, y + GS / 2.0 + 5, 0.72, 0xF4D890, 0xD8A850);
                else if (i == 1) hand(g, x + GS / 2.0 - 2, y + GS / 2.0 - 6, 0.62, 0xDCE4EE, 0x1E4A96);
                else if (t != null) icon(g, t, x + GS / 2.0, y + GS / 2.0, 38);
            }
            g.setColor(c(0x9CCEF8)); g.fillRect(GX + 2 * 58 - 4, GY + 4, 2, GS - 8);           // divider: actions | tools
            octext(g, Lang.f("Tools %d/%d", inv.size(), Player.MAX_TOOLS), GX + 5 * 58 + 48, GY + 34, f14, inv.size() >= Player.MAX_TOOLS ? 0xFFB070 : 0xFFFFFF);
        }
        g.setPaint(new GradientPaint(0, tb.y, c(0x9CD0F0), 0, tb.y + 26, c(0x4A8CC8)));
        g.fill(new RoundRectangle2D.Double(tb.x, tb.y, tb.width, 40, 22, 22));
        g.setColor(c(0xE0F2FF)); g.setStroke(new BasicStroke(2.5f));
        int ay = tb.y + 8;
        if (expanded) { g.drawLine(W / 2 - 12, ay, W / 2, ay + 8); g.drawLine(W / 2 + 12, ay, W / 2, ay + 8); }
        else { g.drawLine(W / 2 - 12, ay + 8, W / 2, ay); g.drawLine(W / 2 + 12, ay + 8, W / 2, ay); }
        g.setStroke(new BasicStroke(1f));

        String hint = "";
        Floorplan.Spot ni = nearestItem(76);
        Floorplan.Link nd = nearestDoor();
        if (nd != null && !nd.open && isBroken(nd)) hint = Lang.tr("Broken door! Fix it first (Reinforce the doors)");
        else if (blockT > 0 && nd != null && !nd.open) hint = Lang.tr("Blocked! Tap the door (or press E) to open it");
        else if (toolboxFirst(ni)) hint = Lang.tr("E / ACT: open the toolbox");
        else if (ni != null) hint = p.inventoryFull() ? Lang.tr("Hands full! Put it in the toolbox!") : Lang.f("E / ACT: pick up %s", Lang.tr(ni.name));
        else if (nd != null) hint = Lang.tr(nd.open ? "E / ACT: close the door" : "E / ACT: open the door");
        String carryT = carriedTask(), pickT = null;
        if (carryT == null) for (String t : CARRY_TASKS) if (st(t) == 1 && leftOf(t) > 0 && nearPickup(t)) pickT = t;
        if (carryT != null) hint = Lang.tr(nearDropSpot() ? (isCarryingDog() ? "F / DO TASK: put the dog down" : "F / DO TASK: put it down here") : carryHint(carryT));
        else if (pickT != null) hint = Lang.tr(pickHint(pickT));
        else if (kitAtCloset() && nearCloset()) hint = Lang.tr("F / DO TASK: pack things from the closet");
        else if (driving) hint = Lang.tr(inParkSpot() ? "F / DO TASK: park the car here" : "Drive into the garage and stop on the P (open the garage door with E)");
        else if (nearCar()) hint = Lang.tr("F / DO TASK: get in and drive the car");
        else { Task near = taskNearby(); if (near != null) hint += (hint.isEmpty() ? "" : "    ") + Lang.f("F / DO TASK: %s", Lang.tr(near.getName())); }
        if (hint.isEmpty() && game.isPowerOut() && !isFlashlightOn())
            hint = Lang.tr(game.getPlayer().hasTool("flashlight") ? "It's dark! Hold the flashlight (tap it in the hotbar)"
                    : game.getPlayer().hasTool("batteries") ? (game.flashlightInGarage ? "Put the batteries in the flashlight in the Garage (press F there)" : "Put the batteries in the flashlight (find it and press F there)")
                    : "It's dark! Find the batteries");
        if (sleepT == 0 && onCharger()) hint = Lang.tr(allTasksDone() ? "F / DO TASK: charge and sleep" : "Finish today's tasks first, then come back to charge!");
        if (hint.isEmpty() && allTasksDone() && sleepT == 0) hint = Lang.tr("All done! Go to your charging station in the Study");
        if (showHints && !hint.isEmpty() && !expanded && sleepT == 0) octext(g, hint, W / 2f, H - 40, f14, 0xFFFFFF);
        if (toastT > 0 && !toast.isEmpty()) {                                  // messages show in the middle of the screen
            Font tf = new Font("SansSerif", Font.BOLD, 17); g.setFont(tf);
            List<String> ls = wrap(g, toast, 520);
            int w = 0; for (String l : ls) w = Math.max(w, g.getFontMetrics().stringWidth(l));
            w += 40; int h = ls.size() * 23 + 20;
            double ty0 = H / 2.0 - h / 2.0 - 30;                                // in the middle of the screen
            int a = Math.min(225, toastT * 5);
            g.setColor(new Color(0, 0, 0, a / 4)); g.fill(new RoundRectangle2D.Double(W / 2.0 - w / 2.0 + 2, ty0 + 4, w, h, 18, 18));
            g.setColor(new Color(10, 30, 70, a)); g.fill(new RoundRectangle2D.Double(W / 2.0 - w / 2.0, ty0, w, h, 18, 18));
            g.setColor(new Color(156, 206, 248, a)); g.setStroke(new BasicStroke(2f)); g.draw(new RoundRectangle2D.Double(W / 2.0 - w / 2.0, ty0, w, h, 18, 18)); g.setStroke(new BasicStroke(1f));
            g.setColor(new Color(255, 255, 255, Math.min(255, toastT * 6)));
            double ly = ty0 + 28;
            for (String l : ls) { g.drawString(l, (float) (W / 2.0 - g.getFontMetrics().stringWidth(l) / 2.0), (float) ly); ly += 23; }
        }
    }
}