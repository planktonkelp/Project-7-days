import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Top-down floor plan of the house + yards: rooms, doorways, furniture, task spots, tool spots and stairs.
 * Everything is stored in 32 px tiles; two floors share the same coordinate plane
 * (floor 0 = ground floor, floor 1 = upstairs, floor 2 = the roof).
 */
final class Floorplan {
    static final int T = 32, OX = 8, OY = 2, GW = 66, GH = 44;
    static int ROAD_MID = -1;                                      // tile column of the road's centre line
    static final int VOID = 0, FLOOR = 1, WALL = 2, OPEN = 3;

    // floor colours per style: {light tile, dark tile}, wall face, wall cap
    static final int[][] FL = {
            {0xD9A86C, 0xCF9C60},   // 0 living: warm wood
            {0xEEE6D2, 0xE2D9C2},   // 1 kitchen: cream tile
            {0xCFA06A, 0xC4945C},   // 2 dining: wood
            {0xC9C2B8, 0xBDB5AA},   // 3 entrance: stone
            {0x9EA3A8, 0x959AA0},   // 4 garage: concrete
            {0x6FB05A, 0x67A653},   // 5 yard: grass
            {0xC8946A, 0xBC8860},   // 6 hallway: wood
            {0xA98258, 0x9D764E},   // 7 attic: dark planks
            {0xB9A6D0, 0xAF9BC8},   // 8 bedroom: lilac carpet
            {0xBFE3EA, 0xB0D6DE},   // 9 bathroom: aqua tile
            {0xB58A5E, 0xA97E54},   // 10 study: dark wood
            {0x9A4434, 0x8E3C2E},   // 11 roof: red clay shingles
            {0x4A4E56, 0x474B53}};  // 12 road: asphalt
    static final int[] FACE = {0xF3DFB9, 0xBFE0F0, 0xF6E3A8, 0xE9D5C0, 0xCDD2D8, 0x4E8A3E, 0xF0CFA4, 0xD8BE92, 0xE7C3D6, 0xA9DCCB, 0xCDB9E0, 0x6A2A20, 0x3A3E46};
    static final int WALLCAP = 0x3B2F45, HEDGE = 0x3E7A34;

    static final class Room {
        final String name; final int floor, x, y, w, h, style; final boolean outdoor; float alpha;
        Room(String n, int f, int x, int y, int w, int h, int style, boolean outdoor) {
            name = n; floor = f; this.x = x + OX; this.y = y + OY; this.w = w; this.h = h; this.style = style; this.outdoor = outdoor;
        }
        double px() { return x * T; } double py() { return y * T; }
        double pw() { return w * T; } double ph() { return h * T; }
        boolean has(double wx, double wy) { return wx >= x * T && wx < (x + w) * T && wy >= y * T && wy < (y + h) * T; }
        boolean ring(int tx, int ty) { return tx >= x - 1 && tx <= x + w && ty >= y - 1 && ty <= y + h; }
    }
    static final class Link {
        Room a, b; boolean door, open; int floor, x, y, w, h;      // opening rectangle, in tiles
        int autoClose;                                             // steps until an opened door swings shut again
        boolean horiz() { return w > h; }
        double cx() { return (x + w / 2.0) * T; } double cy() { return (y + h / 2.0) * T; }
    }
    static final class Prop {
        String type; double x, y, w, h; int col; boolean solid; Room room;      // pixels
    }
    static final class Spec { String task; Room room; double x, y, w, h; }       // pixels
    static final class Spot { String name; Room room; double x, y; }             // pixels
    static final class Stair { Room room; double x, y, w, h, ax, ay; Room dest; }

    final List<Room> rooms = new ArrayList<>();
    final List<Link> links = new ArrayList<>();
    final List<Prop> props = new ArrayList<>();
    final List<Spec> specs = new ArrayList<>();
    final List<Spot> spots = new ArrayList<>();
    final List<Stair> stairs = new ArrayList<>();
    final int[][][] kind = new int[3][GW][GH];
    final Link[][][] linkAt = new Link[3][GW][GH];

    private static final Set<String> FLAT = new HashSet<>(Arrays.asList("rug", "stairs", "path", "mat", "soil", "stain", "dogbed", "dropzone", "outdoorzone", "roofladder", "hatch", "tirezone", "tirepile", "parkspot", "leak", "charger", "bedrug", "wallwindow", "wallart", "wallclock", "slippers",
            "painting", "photos", "wallshelf", "utensils", "plates", "pegboard", "roundwindow", "cobweb", "map", "diploma", "mirror", "hooks", "winwall", "floorlamp", "basket", "boxes"));

    /**
     * Task objects Robi cannot walk through, like furniture. Tasks not listed here are flat (puddles, drains,
     * litter, things on the walls) or already sit on a piece of furniture.
     * SOLID_ALWAYS = whenever it is drawn, SOLID_PENDING = only before the task is done (it goes away),
     * SOLID_DONE = only after the task is done (it is built then).
     */
    static final int SOLID_ALWAYS = 0, SOLID_PENDING = 1, SOLID_DONE = 2;
    static final java.util.Map<String, Integer> SOLID_TASKS = new java.util.HashMap<>();
    static {
        SOLID_TASKS.put("Secure outdoor items with rope", SOLID_ALWAYS);        // crate
        SOLID_TASKS.put("Tie down trash bin lids", SOLID_ALWAYS);               // trash bin
        SOLID_TASKS.put("Take down the laundry", SOLID_ALWAYS);                 // laundry poles
        SOLID_TASKS.put("Bring the dog inside", SOLID_ALWAYS);                  // doghouse
        SOLID_TASKS.put("Turn off the LPG tank valve", SOLID_ALWAYS);           // LPG tank
        SOLID_TASKS.put("Repair the loose fence", SOLID_ALWAYS);                // fence
        SOLID_TASKS.put("Move hazardous materials higher", SOLID_ALWAYS);       // paint cans / shelf
        SOLID_TASKS.put("Seal clothes and blankets in plastic", SOLID_ALWAYS);  // clothes pile
        SOLID_TASKS.put("Find a flashlight", SOLID_ALWAYS);                     // the little table with the flashlight
        SOLID_TASKS.put("Find the batteries", SOLID_ALWAYS);                    // (same table, later power outages)
        SOLID_TASKS.put("Put survival kit near the exit", SOLID_DONE);          // the bag by the door
    }

    Room get(String n) { for (Room r : rooms) if (r.name.equals(n)) return r; return null; }

    private Room room(String n, int f, int x, int y, int w, int h, int style, boolean out) { Room r = new Room(n, f, x, y, w, h, style, out); rooms.add(r); return r; }
    private Link link(Room a, Room b, boolean door, int x, int y, int w, int h) {
        Link l = new Link(); l.a = a; l.b = b; l.door = door; l.open = !door; l.floor = a.floor; l.x = x + OX; l.y = y + OY; l.w = w; l.h = h; links.add(l); return l;
    }
    /** furniture in room-relative tiles */
    private void p(Room r, String type, double x, double y, double w, double h, int col) {
        Prop q = new Prop(); q.type = type; q.room = r; q.x = (r.x + x) * T; q.y = (r.y + y) * T; q.w = w * T; q.h = h * T; q.col = col; q.solid = !FLAT.contains(type); props.add(q);
    }
    private void p(Room r, String type, double x, double y, double w, double h) { p(r, type, x, y, w, h, 0); }
    private void s(Room r, String task, double x, double y, double w, double h) {
        Spec q = new Spec(); q.task = task; q.room = r; q.x = (r.x + x) * T; q.y = (r.y + y) * T; q.w = w * T; q.h = h * T; specs.add(q);
    }
    private void i(Room r, String name, double x, double y) {
        Spot q = new Spot(); q.name = name; q.room = r; q.x = (r.x + x) * T; q.y = (r.y + y) * T; spots.add(q);
    }
    private void stair(Room r, double x, double y, double w, double h, Room dest, double ax, double ay) {
        Stair q = new Stair(); q.room = r; q.x = (r.x + x) * T; q.y = (r.y + y) * T; q.w = w * T; q.h = h * T; q.dest = dest; q.ax = (dest.x + ax) * T; q.ay = (dest.y + ay) * T; stairs.add(q);
    }

    Floorplan() {
        // ---------------- ground floor ----------------
        Room liv = room("Living Room", 0, 11, 5, 12, 10, 0, false), kit = room("Kitchen", 0, 24, 5, 10, 10, 1, false);
        Room din = room("Dining Room", 0, 24, 16, 10, 6, 2, false), ent = room("Entrance", 0, 11, 16, 12, 7, 3, false);
        Room gar = room("Garage", 0, 0, 5, 10, 10, 4, false);
        Room fy = room("Front Yard", 0, 3, 24, 34, 14, 5, true), by = room("Backyard", 0, 35, 2, 18, 21, 5, true);
        Room dw = room("Driveway", 0, 0, 16, 10, 7, 4, true);                       // in front of the garage door
        Room road = room("Road", 0, -6, 12, 5, 16, 12, true);                       // the street the driveway opens onto
        ROAD_MID = road.x + 2;
        // ---------------- upstairs ----------------
        Room hal = room("Hallway", 1, 11, 9, 12, 6, 6, false), att = room("Attic", 1, 11, 2, 12, 6, 7, false);
        Room stu = room("Study", 1, 11, 16, 12, 6, 10, false), bed = room("Bedroom", 1, 24, 9, 10, 6, 8, false);
        Room bat = room("Bathroom", 1, 3, 9, 7, 6, 9, false);
        // ---------------- the roof (reached by the ladder in the Attic) ----------------
        Room roof = room("Roof", 2, 10, 1, 14, 8, 11, true);

        link(liv, kit, false, 23, 8, 1, 4); link(kit, din, false, 27, 15, 4, 1); link(liv, ent, false, 14, 15, 6, 1);
        link(liv, gar, true, 10, 9, 1, 2); link(kit, by, true, 34, 9, 1, 2); link(ent, fy, true, 16, 23, 2, 1);
        link(gar, dw, true, 3, 15, 6, 1); link(dw, road, false, -1, 16, 1, 7);           // garage door; the driveway opens onto the road
        link(hal, att, true, 16, 8, 2, 1); link(hal, stu, true, 16, 15, 2, 1); link(hal, bed, true, 23, 11, 1, 2); link(hal, bat, true, 10, 11, 1, 2);

        // tile grid
        for (Room r : rooms) {
            for (int tx = r.x - 1; tx <= r.x + r.w; tx++) for (int ty = r.y - 1; ty <= r.y + r.h; ty++)
                if (kind[r.floor][tx][ty] == VOID) kind[r.floor][tx][ty] = WALL;
            for (int tx = r.x; tx < r.x + r.w; tx++) for (int ty = r.y; ty < r.y + r.h; ty++) kind[r.floor][tx][ty] = FLOOR;
        }
        for (Link l : links) for (int tx = l.x; tx < l.x + l.w; tx++) for (int ty = l.y; ty < l.y + l.h; ty++) {
            if (l.door) { kind[l.floor][tx][ty] = OPEN; linkAt[l.floor][tx][ty] = l; } else kind[l.floor][tx][ty] = FLOOR;
        }

        // ================= Living Room =================
        p(liv, "rug", 3, 3.2, 6, 5, 0xB8505A); p(liv, "stairs", 1, 0, 3, 2.2);
        p(liv, "cabinet", 5, 0, 2.6, 1.2); p(liv, "tv", 8.2, 0, 3, 1.3); p(liv, "sofa", 3.4, 5.6, 5, 1.8);
        p(liv, "coffee", 4.4, 3.8, 3, 1.4); p(liv, "armchair", 9.5, 6.2, 2, 2); p(liv, "plant", 0.2, 9, 1, 1); p(liv, "shelf", 0.2, 6.4, 1, 2.2);
        s(liv, "Turn on the radio for advisories", 5.3, 0, 1.6, 1.2);
        s(liv, "Move valuables and furniture upstairs", 8.8, 1.6, 2.6, 1.8);
        // ================= Kitchen =================
        p(kit, "sink", 0, 0, 1.5, 1.2); p(kit, "counter", 1.5, 0, 3, 1.2); p(kit, "counter", 4.5, 0, 2, 1.2);
        p(kit, "stove", 6.5, 0, 1.6, 1.2); p(kit, "fridge", 8.2, 0, 1.6, 1.6); p(kit, "island", 3.5, 3.2, 3, 1.6); p(kit, "plant", 0.2, 9, 1, 1);
        p(kit, "bin", 9, 8.2, 0.9, 1); i(kit, "garbage bag", 8.2, 9.0);
        s(kit, "Fill water jugs with clean water", 0, 0, 1.5, 1.2); s(kit, "Prepare survival kit (food, water, first aid)", 1.5, 0, 3, 1.2);
        s(kit, "Disconnect electrical appliances", 4.5, 0, 2, 1.2);
        // ================= Dining Room =================
        p(din, "rug", 1.5, 1.2, 7, 3.6, 0xC9A06A); p(din, "dtable", 2.5, 2, 5, 2); p(din, "pantry", 0.4, 0, 3.4, 1.4);
        p(din, "cabinet", 7.5, 0, 2.2, 1.2); p(din, "plant", 9, 4.8, 1, 1); i(din, "batteries", 8.6, 1.9);
        s(din, "Stock canned food and biscuits", 0.4, 0, 3.4, 1.4);
        // ================= Entrance =================
        p(ent, "rug", 4, 2.4, 4, 3, 0x7A5A8A); p(ent, "shoes", 0.5, 0.2, 2, 1); p(ent, "coat", 10.6, 0.2, 1, 1.2); p(ent, "plant", 11, 3.4, 1, 1);
        s(ent, "Find a flashlight", 0.6, 1.0, 1.8, 1.3);                            // power outage: the flashlight with no batteries
        s(ent, "Elevate the electric panel", 9.5, -1, 1.8, 1.6); s(ent, "Put survival kit near the exit", 1.6, 5.0, 1.6, 1.4);
        s(ent, "Reinforce the doors", 4.6, 5.6, 2.8, 2.4);
        // ================= Garage =================
        p(gar, "shelf", 0.4, 0, 4.4, 1.3); p(gar, "bench", 5.2, 0, 4.4, 1.5); p(gar, "parkspot", 3.3, 2.9, 3.0, 4.2); p(gar, "car", 3.5, 3.1, 2.6, 3.8);   // where the car is parked (once it's driven in)
        p(dw, "drivecar", 4.7, 1.4, 2.6, 3.8);                                       // the car, left outside on the driveway
        s(dw, "Park the car in the garage", 4.4, 1.0, 3.2, 4.6);
        i(gar, "hammer", 1.1, 1.9); i(gar, "nails", 2.5, 1.9); i(gar, "loppers", 3.9, 1.9);
        i(gar, "toolkit", 6.0, 2.2); i(gar, "rope", 7.4, 2.2); i(gar, "check valves", 8.8, 2.2);
        i(gar, "sandbags", 1.0, 8.7); i(gar, "chainsaw", 2.1, 4.3); i(gar, "plywood", 7.3, 7.4);                     // left of the washing machine, away from the door
        s(gar, "Move hazardous materials higher", 0.3, 6.5, 2.3, 1.5);
        s(gar, "Fix the circuit breaker", 6.2, -1, 1.6, 1.4);                       // breaker box on the wall (power outage day)
        // ================= Front Yard =================
        p(fy, "path", 13, 0, 2, 14, 0xCFC6B4); p(fy, "bush", 9.6, 0, 1.8, 1); p(fy, "bush", 17.6, 0, 1.8, 1); p(fy, "bush", 31, 0, 2, 1);
        p(fy, "tree", 3, 0.8, 4.2, 4.2); p(fy, "tree", 26.6, 0.8, 5.6, 5.2, 1); p(fy, "mailbox", 16.4, 3.6, 0.8, 1.1);
        i(fy, "gloves", 11, 2.8);
        s(fy, "Build a sandbag barrier", 12.3, 0.1, 3.4, 1.1);              // right outside the front door
        s(fy, "Prune tree branches", 2.4, 0, 5.4, 5.2); s(fy, "Remove large tree", 26, 0, 6.6, 6.2);
        s(fy, "Bring outdoor items indoors", 8.2, 5.0, 3.2, 2.6); s(fy, "Secure outdoor items with rope", 17.5, 7.5, 2.4, 2);
        s(fy, "Tie down trash bin lids", 22, 7.2, 2.2, 2.2); s(fy, "Clear gutters and drains", 5.6, 8.8, 3, 1.4);
        s(fy, "Pick up neighborhood debris", 9.5, 10.6, 14, 2.6); s(fy, "Take down the laundry", 29, 8.2, 4.4, 3.4);
        // ================= Backyard =================
        p(by, "garden", 3.5, 3.2, 5, 2.3); p(by, "bush", 0.2, 17, 2, 1); p(by, "bush", 15, 17.5, 2, 1);
        p(by, "palm", 11.6, 10, 4.4, 4.4); i(by, "shovel", 7, 11.5); i(by, "water jugs", 3.5, 10);
        s(by, "Bring the dog inside", 12.5, 2, 3.5, 3); s(by, "Turn off the LPG tank valve", 0.4, 2.4, 1.8, 2.2);
        s(by, "Dig a drainage ditch", 3, 15.2, 10, 2.2);
        s(by, "Repair the loose fence", 3.5, 18.4, 9, 1.8);
        // ================= Hallway =================
        p(hal, "stairs", 1, 0, 3, 2.0); p(hal, "rug", 4, 2, 7.5, 2, 0x4F6FA8); p(hal, "plant", 11, 5, 1, 1); p(hal, "plant", 0.2, 5, 1, 1);
        p(hal, "cabinet", 8, 4.6, 2.6, 1.2);
        s(hal, "Reinforce windows with plywood", 9.4, -1, 2.4, 1.5); s(hal, "Identify evacuation routes", 7.3, -1, 1.8, 1.4);
        // ================= Bedroom =================
        p(bed, "bedrug", 1.5, 2.6, 5, 3); p(bed, "bed", 6.2, 0.4, 3.2, 3.6); p(bed, "dresser", 0.3, 0, 2.4, 1.4); p(bed, "cabinet", 3.2, 0, 2.4, 1.2);
        p(bed, "wallwindow", 0.6, -0.95, 1.8, 0.8); p(bed, "wallart", 6.5, -0.92, 2.6, 0.75); p(bed, "wallclock", 4.0, -0.9, 0.7, 0.7);   // on the wall
        p(bed, "slippers", 7.2, 4.2, 0.9, 0.5);
        i(bed, "bag", 1.5, 5.0);
        s(bed, "Store documents in waterproof container", 3.2, 0, 2.4, 1.2);
        // ================= Bathroom =================
        p(bat, "toilet", 0.3, 0.3, 1.4, 1.7); p(bat, "sink", 2.4, 0, 2.2, 1.2); p(bat, "tub", 4.4, 4.0, 2.5, 2.0); p(bat, "mat", 0.6, 3.8, 2, 1.4, 0x6AA6D0);
        s(bat, "Restock the first aid kit", 5.0, -1, 1.8, 1.5);
        s(bat, "Install check valves on drains", 1.4, 3.6, 2.2, 1.6);
        // ================= Study =================
        p(stu, "rug", 3.5, 2.5, 5, 2.8, 0x5A8A7A); p(stu, "desk", 0.8, 0.4, 4.4, 1.7); p(stu, "shelf", 11, 0.8, 1, 3); p(stu, "table", 8.8, 3.4, 1.8, 1.2);
        p(stu, "armchair", 1, 3.8, 2, 1.8); i(stu, "first aid kit", 9.7, 3.9);
        p(stu, "charger", 5.2, 4.2, 1.7, 1.5);                                       // Robi's charging station (sleep here at the end of a day)
        s(stu, "Charge phones and power banks", 1.6, 0.4, 2.6, 1.4); s(stu, "Write emergency contacts on the notice board", 7.2, -1, 3.4, 1.7);
        // ================= Attic =================
        p(att, "crate", 0.3, 4.4, 1.4, 1.3); p(att, "trunk", 10, 4.4, 1.7, 1.2); p(att, "lamp", 11, 0.2, 0.8, 0.8);
        p(att, "leak", 1.8, 0.6, 3.4, 2.6);                                         // rain dripping through the hole in the roof
        s(att, "Seal clothes and blankets in plastic", 7.6, 0.5, 2.8, 1.8);
        p(att, "roofladder", 5.6, 0, 1.4, 1.9);                                     // ladder up to the roof
        // ================= Roof =================
        p(roof, "hatch", 6.3, 0.3, 1.6, 1.3);                                       // the hatch the ladder comes up through
        p(roof, "tirezone", 1.0, 3.6, 12, 3.0);                                     // 3 marked places for the old tires
        s(roof, "Weigh down the roof with old tires", 1.0, 3.6, 12, 3.0);
        s(roof, "Patch ceiling damage", 9.6, 0.5, 3.2, 2.4);                       // the hole in the roof (it leaks into the Attic)

        // ================= themed furnishings (homey, but nobody has prepared for the typhoon) =================
        p(liv, "fan", 11, 2.0, 0.9, 0.9);
        p(liv, "dogbed", 9.8, 8.5, 1.8, 1.2);                                       // where Robi puts the dog down
        p(kit, "cart", 0.3, 7.6, 1.5, 1.2); p(kit, "shelf", 9, 2, 1, 1.9);
        p(din, "sideboard", 7.5, 0, 2.2, 1.2);
        p(ent, "outdoorzone", 8.4, 1.6, 2.6, 1.6);                                   // where the outdoor items go
        p(ent, "shoes", 0.2, 5.4, 1.4, 1.2); p(ent, "umbrella", 11, 4.9, 0.9, 0.9); p(ent, "plant", 11, 5.9, 1, 1);
        p(gar, "washer", 8.8, 6.8, 1.2, 1.2);
        p(gar, "toolbox", 0.1, 4.6, 1.2, 1.3);                                       // red toolbox against the left wall (store tools here)
        p(fy, "bike", 19.5, 1.6, 2, 1); p(fy, "plant", 11.8, 1.2, 1, 1); p(fy, "plant", 15.3, 1.2, 1, 1); p(fy, "bush", 22.5, 0, 2, 1);
        p(by, "grill", 16.2, 5.6, 1.3, 1.3); p(by, "bush", 6, 0.2, 2, 1);
        p(by, "tirepile", 9.0, 7.0, 2.2, 1.8);                                     // old tires: carry them up to the roof
        p(hal, "shoes", 1.6, 4.7, 2, 1);
        p(att, "dropzone", 1.9, 4.3, 3.2, 1.6);                                     // where the valuables go (safe up in the attic)
        p(bed, "nightstand", 6.0, 4.2, 0.9, 0.9); p(bed, "wardrobe", 8.4, 4.3, 1.4, 1.6); p(bed, "hamper", 0.3, 5, 0.9, 0.9);
        p(bat, "bin", 0.3, 2.4, 0.8, 0.9); p(bat, "towels", 5.4, 0.2, 1.4, 0.8); p(bat, "hamper", 0.2, 5.1, 0.9, 0.8);
        p(stu, "chair", 2.5, 2.0, 0.9, 0.9); p(stu, "plant", 11, 5, 1, 1);
        p(att, "crate", 0.2, 0.3, 1.1, 1.1); p(att, "crate", 11, 2.2, 0.9, 0.9);

        // ================= wall decorations + little extras (so every room looks lived in) =================
        p(liv, "photos", 5.1, -0.95, 2.4, 0.8); p(liv, "painting", 8.5, -0.92, 2.4, 0.75); p(liv, "floorlamp", 0.2, 2.3, 0.8, 1.4); p(liv, "basket", 2.3, 6.3, 0.8, 0.8);
        p(kit, "winwall", 0, -0.98, 1.6, 0.9, 0xF4C040); p(kit, "wallshelf", 1.8, -0.9, 2.4, 0.75); p(kit, "utensils", 4.5, -0.95, 1.9, 0.85); p(kit, "wallclock", 6.9, -0.9, 0.65, 0.65);
        p(din, "painting", 0.5, -0.92, 2.6, 0.75, 0xF8B8A0); p(din, "plates", 7.4, -0.9, 2.3, 0.7);
        p(ent, "photos", 0.3, -0.95, 1.8, 0.8); p(ent, "hooks", 2.15, -0.95, 0.8, 0.85);
        p(gar, "pegboard", 0.5, -0.95, 4.2, 0.85); p(gar, "winwall", 8.0, -0.98, 1.6, 0.9, 0x9AA4AE);
        p(hal, "photos", 1.2, -0.95, 2.4, 0.8);
        p(att, "roundwindow", 8.6, -0.98, 0.9, 0.9); p(att, "cobweb", 0, 0, 1.1, 1.1); p(att, "cobweb", 10.9, 0, 1.1, 1.1, 1); p(att, "boxes", 8.0, 4.3, 1.4, 1.5);
        p(stu, "map", 0.9, -0.92, 1.9, 0.78); p(stu, "winwall", 2.9, -0.98, 1.9, 0.9, 0x7AB87A); p(stu, "diploma", 10.9, -0.9, 0.8, 0.7);
        p(bat, "winwall", 0.4, -0.98, 1.4, 0.85, 0xF4F8FA); p(bat, "mirror", 3.0, -0.98, 1.0, 0.9);

        // ---------------- stairs (walk into them to change floor) ----------------
        stair(liv, 1, 0, 3, 1.7, hal, 2.5, 3.2);
        stair(hal, 1, 0, 3, 1.7, liv, 2.5, 3.4);
        stair(att, 5.7, 0, 1.2, 0.9, roof, 7.1, 2.4);                               // climb the ladder
        stair(roof, 6.4, 0.3, 1.4, 0.8, att, 6.3, 2.5);                             // back down through the hatch
    }

    /** Is this tile walkable right now? */
    /** Is this rectangle (pixels) an empty piece of floor - inside one room, away from furniture, task objects,
     *  tools, stairs and doorways, with free floor all around it (so it never blocks the way)? */
    boolean freeRect(Room r, double x, double y, double w, double h, Object ignore) { return freeRect(r, x, y, w, h, ignore, 0.6); }
    boolean freeRect(Room r, double x, double y, double w, double h, Object ignore, double marginTiles) {
        double m = T * marginTiles;                                     // free floor all around (Robi can walk past)
        int x0 = (int) Math.floor((x - m) / T), x1 = (int) Math.floor((x + w + m - 1) / T), y0 = (int) Math.floor((y - m) / T), y1 = (int) Math.floor((y + h + m - 1) / T);
        if (x0 < r.x || y0 < r.y || x1 >= r.x + r.w || y1 >= r.y + r.h) return false;
        for (int tx = x0; tx <= x1; tx++) for (int ty = y0; ty <= y1; ty++) if (kind[r.floor][tx][ty] != FLOOR || linkAt[r.floor][tx][ty] != null) return false;
        for (Prop p : props) if (p.room.floor == r.floor && (p.solid || !(p.type.equals("rug") || p.type.equals("mat") || p.type.equals("stain"))) && overlap(p.x, p.y, p.w, p.h, x - m * 0.6, y - m * 0.6, w + m * 1.2, h + m * 1.2)) return false;
        for (Spec s : specs) if (s != ignore && s.room.floor == r.floor && overlap(s.x, s.y, s.w, s.h, x - m * 0.6, y - m * 0.6, w + m * 1.2, h + m * 1.2)) return false;
        for (Stair s : stairs) if (s.room.floor == r.floor && overlap(s.x, s.y, s.w, s.h, x - m, y - m, w + 2 * m, h + 2 * m)) return false;
        for (Spot s : spots) if (s != ignore && s.room.floor == r.floor && s.x > x - m && s.x < x + w + m && s.y > y - m && s.y < y + h + m) return false;
        for (Link l : links) if (l.floor == r.floor && overlap(l.x * T, l.y * T, l.w * T, l.h * T, x - 2.5 * m, y - 2.5 * m, w + 5 * m, h + 5 * m)) return false;
        return true;
    }
    private static boolean overlap(double ax, double ay, double aw, double ah, double bx, double by, double bw, double bh) {
        return ax < bx + bw && bx < ax + aw && ay < by + bh && by < ay + ah;
    }

    boolean walk(int f, int tx, int ty) {
        if (tx < 0 || ty < 0 || tx >= GW || ty >= GH) return false;
        int k = kind[f][tx][ty];
        if (k == FLOOR) return true;
        if (k == OPEN) return linkAt[f][tx][ty].open;
        return false;
    }
}