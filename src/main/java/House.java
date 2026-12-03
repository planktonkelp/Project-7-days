import java.util.*;

/** The house: 2 floors x 5 rooms (plus a front yard and a backyard outside). */
public class House {
    public static class Room {
        public final String name; public final int row, col; public final List<String> items = new ArrayList<>();
        Room(String name, int row, int col, String... items) {
            this.name = name; this.row = row; this.col = col; this.items.addAll(Arrays.asList(items));
        }
    }

    private final List<Room> rooms = new ArrayList<>();
    private final List<Room> yards = new ArrayList<>();

    public House() {
        // upper floor
        rooms.add(new Room("Attic", 0, 0));
        rooms.add(new Room("Hallway", 0, 1));
        rooms.add(new Room("Bedroom", 0, 2));
        rooms.add(new Room("Bathroom", 0, 3));
        rooms.add(new Room("Study", 0, 4));
        // ground floor
        rooms.add(new Room("Entrance", 1, 0));
        rooms.add(new Room("Living Room", 1, 1));
        rooms.add(new Room("Kitchen", 1, 2));
        rooms.add(new Room("Dining Room", 1, 3));
        rooms.add(new Room("Garage", 1, 4));
        // outside
        yards.add(new Room("Front Yard", 1, -1));
        yards.add(new Room("Backyard", 1, 99));
    }

    /** Indoor rooms only (upper floor first, then ground floor). */
    public List<Room> getRooms() { return rooms; }
    public Room get(String name) {
        for (Room r : rooms) if (r.name.equals(name)) return r;
        for (Room r : yards) if (r.name.equals(name)) return r;
        return null;
    }
}
