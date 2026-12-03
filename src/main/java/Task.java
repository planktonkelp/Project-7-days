/** ABSTRACTION: common task data; subclasses define how a task is performed. */
public abstract class Task {
    protected final String name;
    protected final Hazard hazard;
    protected final int difficulty;   // 1-5
    protected final int importance;   // 1-5
    protected final int timeLimit;    // seconds for full points
    protected boolean done = false;
    protected int lastPoints = 0;
    private long startedAt = 0;

    protected Task(String name, Hazard hazard, int difficulty, int importance, int timeLimit) {
        this.name = name; this.hazard = hazard;
        this.difficulty = difficulty; this.importance = importance; this.timeLimit = timeLimit;
    }

    public void markStarted() { if (startedAt == 0) startedAt = System.currentTimeMillis(); }
    public int secondsTaken() { return startedAt == 0 ? 0 : (int) ((System.currentTimeMillis() - startedAt) / 1000); }
    /** Red (must do) tasks give 20 points, orange (important) 10, the rest 5 - see Game.tier(). */
    public int basePoints() { return Game.DONE_POINTS[Game.tier(name)]; }
    public int pointsEarned() { return basePoints(); }

    public boolean isDone() { return done; }
    public int getImportance() { return importance; }
    public int getDifficulty() { return difficulty; }
    public int getLastPoints() { return lastPoints; }
    public String getName() { return name; }
    public Hazard getHazard() { return hazard; }

    /** Room where the task must be done, or null if anywhere. */
    public abstract String getLocation();
    public abstract String details();

    @Override public String toString() {
        return (done ? "[DONE] " : "[    ] ") + name + "  (" + basePoints() + " pts)";
    }
}

/** A normal preparation task that needs the right room and tools. */
class HazardTask extends Task {
    private String location;
    private final String[] tools;

    HazardTask(String name, Hazard hazard, String location, int diff, int imp, int time, String... tools) {
        super(name, hazard, diff, imp, time);
        this.location = location; this.tools = tools;
    }

    @Override public String getLocation() { return location; }
    /** The task moved to another room (the flashlight is somewhere new every power outage). */
    void setLocation(String room) { location = room; }

    /** Can the player do this task right now? @return null if yes, otherwise the reason why not. */
    public String check(Player p) {
        if (!p.getCurrentRoom().equals(location)) return Lang.f("Go to the %s first.", Lang.tr(location));
        StringBuilder missing = new StringBuilder();
        for (String t : tools) if (!p.hasTool(t)) missing.append(missing.length() > 0 ? ", " : "").append(Lang.tr(t));
        if (missing.length() > 0) return Lang.f("You still need: %s", missing);
        return null;
    }

    /** Marks the task done and gives the points (call after check() passed, or after its mini game was won). */
    public void complete(Player p) {
        if (done) return;
        lastPoints = pointsEarned();
        p.addPoints(lastPoints);
        p.fixRisk(hazard);
        done = true;
    }

    /** check() + complete() in one go. @return null on success, otherwise the reason it failed. */
    public String attempt(Player p) {
        String err = check(p);
        if (err == null) complete(p);
        return err;
    }

    @Override public String details() {
        return "Type: " + hazard.getLabel() + "\nWhere: " + location
                + "\nTools: " + (tools.length == 0 ? "none" : String.join(", ", tools))
                + "\nDifficulty " + difficulty + "/5   Importance " + importance + "/5"
                + "\nFull points if done within " + timeLimit + "s";
    }
}

/** A "what NOT to do" question. Wrong answers hurt the robot's health. */
class ChallengeTask extends Task {
    private final String question;
    private final String[] options;
    private final int correct;

    ChallengeTask(String name, String question, String[] options, int correct, int time) {
        super(name, Hazard.TYPHOON, 2, 5, time);
        this.question = question; this.options = options; this.correct = correct;
    }

    public String getQuestion() { return question; }
    public String[] getOptions() { return options; }
    @Override public String getLocation() { return null; }

    public boolean answer(Player p, int choice) {
        done = true;
        if (choice == correct) {
            lastPoints = pointsEarned();
            p.addPoints(lastPoints);
            p.fixRisk(hazard);
            return true;
        }
        lastPoints = 0;
        p.loseHealth(15);
        p.addRiskIgnored();
        return false;
    }

    @Override public String details() {
        return "CHALLENGE: choose the SAFE action.\nCan be done in any room.\nWrong answer = -15 health.\nImportance " + importance + "/5";
    }
    @Override public String toString() { return (done ? "[DONE] " : "[    ] ") + "! " + name + "  (" + basePoints() + " pts)"; }
}