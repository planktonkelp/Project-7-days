import javafx.application.Platform;

import java.util.ArrayList;
import java.util.List;

/** Controls the day flow: start/end of day, grabbing tools, doing tasks, final result. */
public class GameFrame {
    private Game game;
    private Player player;
    private GamePanel panel;
    private boolean dayActive = false;
    private double clockAcc = 0;
    /** Health Robi gets back each time he sleeps on the charging station (max 100). */
    static final int CHARGE_HEALTH = 25;
    private Runnable onQuit;           // set by Main: go back to the launch screen
    private Runnable onOpenSettings;   // set by Main: show the settings window
    private java.util.function.Consumer<Boolean> onGameOver;   // set by Main: play the ending video (true = survived)

    public GameFrame() { newGame(); }

    private void newGame() {
        game = new Game();
        Art.flashlightHome = false;
        player = game.getPlayer();
        panel = new GamePanel(this, game);
        panel.setOnSleep(() -> {                                             // Robi slept on his charger (only possible when all of today's tasks are done)
            if (!dayActive) return;
            player.heal(CHARGE_HEALTH);                                      // charging gives back health
            finishDay();                                                     // on to the next day
        });
        dayActive = false;
        clockAcc = 0;
        startDay();
    }

    public void restart() { newGame(); }
    /** Quit = back to the launch screen (closes the app only if no launch screen is connected). */
    public void quit() { if (onQuit != null) onQuit.run(); else Platform.exit(); }
    public void setOnQuit(Runnable r) { onQuit = r; }
    public void setOnOpenSettings(Runnable r) { onOpenSettings = r; }
    public void setOnGameOver(java.util.function.Consumer<Boolean> r) { onGameOver = r; }
    /** For the tablet at the end: every task that appeared, and whether it was done. */
    public java.util.LinkedHashMap<String, Boolean> taskHistory() { return game.history; }
    public void openSettings() { if (onOpenSettings != null) onOpenSettings.run(); }

    public GamePanel getPanel() { return panel; }
    public boolean isDayActive() { return dayActive; }

    /** Called once per game step by Main; runs the 1-second day clock (paused while a dialog is open). */
    private boolean doneShown = false;                                         // "all tasks done" pop-up shown today
    public void update(double dt) {
        if (!dayActive || panel.hasModal() || panel.isSleeping()) return;
        if (!doneShown && !panel.inMiniGame() && panel.allTasksDone()) {
            doneShown = true;
            panel.showMessage(Lang.tr("All of today's tasks are done! Robi can go to his charging station in the Study and press F to rest. (The next day starts when he goes to sleep.)"), () -> panel.chat("Time to recharge!", "talk"));
            return;
        }
        clockAcc += dt;
        while (clockAcc >= 1.0 && dayActive) {
            clockAcc -= 1.0;
            if (game.tick()) { finishDay(); return; }
        }
    }

    private void startDay() {
        game.startNextDay();
        panel.selectTask(0);
        panel.respawn();
        if (game.isOutageDay()) {                                   // the batteries (and, the first time, the flashlight) are somewhere new
            String room = panel.scatterOutage(outageRng, !game.flashlightInGarage);
            Task fl = todayTask(game.lightTask());
            if (fl instanceof HazardTask) ((HazardTask) fl).setLocation(game.flashlightInGarage ? "Garage" : room);
        }
        doneShown = false;
        dayActive = false;
        clockAcc = 0;
        panel.showDayCard(Lang.f("Day %d of %d", game.getDay(), Game.DAYS),
                Lang.f("The typhoon arrives after Day %d. You have %d minutes each day to complete your preparations", Game.DAYS, Game.DAY_SECONDS / 60),
                new String[]{Lang.tr("*Move:* WASD/arrow keys"), Lang.tr("*Stairs:* walk onto them to change floor levels"),
                        Lang.tr("*Doors and tools:* walk close and press E (ACT), or tap them"), Lang.tr("*Tasks:* walk up to a red {!} and press F (DO TASK)"),
                        Lang.tr("*Red dashed boxes with {!} show the damage you must fix*")},
                !game.isOutageDay() ? null : game.flashlightInGarage
                        ? Lang.tr("POWER OUTAGE! The house is dark. Find the batteries (they are somewhere new every time!), put them in the flashlight in the Garage, then fix the circuit breaker. No other task can be done until the power is back.")
                        : Lang.tr("POWER OUTAGE! The house is dark. Find the batteries and the flashlight (they are somewhere new every time!), fix the flashlight, then fix the circuit breaker in the Garage. No other task can be done until the power is back."), () -> {
                    panel.clearKeys();
                    panel.openTasks();                                       // show today's task list right after the day card
                    panel.say(Lang.f("Day %d begins!", game.getDay())); panel.chat(Lang.f("Day %d! Let's prepare!", game.getDay()), "talk");
                    dayActive = true;
                });
    }

    public void grab() {
        if (!dayActive) return;
        House.Room r = game.getHouse().get(player.getCurrentRoom());
        List<String> got = new ArrayList<>();
        for (String item : r.items) if (!player.hasTool(item) && !player.inventoryFull()) { player.addTool(item); got.add(Lang.tr(item)); }
        panel.say(got.isEmpty() ? Lang.tr("Nothing to pick up here.") : Lang.f("Picked up: %s", String.join(", ", got)));
    }

    public void doTask() {
        if (!dayActive) return;
        // ---- driving the car: park it on the marked spot in the garage ----
        if (panel.isDriving()) {
            if (panel.inParkSpot()) { panel.park(); Task c = todayTask(GamePanel.CAR); if (c instanceof HazardTask) completeHazard((HazardTask) c); }
            else panel.say("Drive into the garage and stop on the P. Open the garage door first (E).");
            return;
        }
        if (panel.onCharger() && panel.activeTask() == null) { panel.useCharger(); return; }   // charging station: F = sleep
        String busy = panel.activeTask();                            // Robi must finish the task he started first
        if (busy == null) busy = outageFirst();                      // power outage: flashlight, then breaker, before anything else
        if (panel.nearCar()) {
            if (busy != null && !busy.equals(GamePanel.CAR)) { finishFirst(busy); return; }
            panel.startDriving(); panel.say("Vroom! Drive the car into the garage and park it on the P."); return; }
        // ---- carrying something (dog, valuable, outdoor item, survival kit): put it down at its marked spot ----
        if (panel.isCarrying()) {
            String carried = panel.carriedTask();
            if (panel.nearDropSpot()) {
                boolean finished = panel.dropCarried();
                if (finished) { Task d = todayTask(carried); if (d instanceof HazardTask) completeHazard((HazardTask) d); }
                else panel.say(Lang.f(carried.equals(GamePanel.OUTDOOR) ? "%d more to bring inside!" : carried.equals(GamePanel.ROOF) ? "%d more tires to bring up to the roof!" : "%d more to bring up to the attic!", panel.leftOf(carried)));
            } else panel.say(Lang.f("Your hands are full! %s.", Lang.tr(GamePanel.carryHint(carried))));
            return;
        }
        // ---- picking something up ----
        for (String ct : GamePanel.CARRY_TASKS) {
            Task c = todayTask(ct);
            if (c != null && !c.isDone() && panel.leftOf(ct) > 0 && panel.nearPickup(ct)) {
                if (busy != null && !busy.equals(ct)) { finishFirst(busy); return; }
                panel.pickUp(ct);
                panel.say(Lang.tr(GamePanel.carryHint(ct)) + ".");
                return;
            }
        }
        // ---- survival kit, part 2: the closet in the Bedroom ----
        Task kitT = todayTask(Game.KIT);
        if (panel.kitAtCloset() && panel.nearCloset() && kitT instanceof HazardTask) {
            if (busy != null && !busy.equals(Game.KIT)) { finishFirst(busy); return; }
            startKit((HazardTask) kitT, 1); return;
        }
        // ---- the task Robi is standing at (or the one picked in the Mission list) ----
        Task t = panel.taskToDo();
        if (t == null) {                                             // F away from every task:
            String started = panel.activeTask();                     //   in the middle of a task -> remind Robi to finish it
            if (started != null) finishFirst(started);               //   otherwise -> say nothing
            return;
        }
        if (busy != null && !t.isDone() && !t.getName().equals(busy)) { finishFirst(busy); return; }
        if (!t.isDone()) switch (t.getName()) {                   // tasks that are not done with F at their spot
            case GamePanel.DOG: panel.say("Walk to the doghouse in the Backyard and press F to pick up the dog."); return;
            case GamePanel.VALUABLES: panel.say("The TV, trunk and box are in the Living Room, Garage and Dining Room. Walk to each one and press F."); return;
            case GamePanel.OUTDOOR: panel.say("Walk to the loose things in the Front Yard and press F to carry them inside."); return;
            case GamePanel.ROOF: panel.say("Bring the old tires from the Backyard up here and put them on the marked places."); return;
            case Game.EXIT: panel.say("Pick up the packed survival kit in the Kitchen (press F there)."); return;
            case Game.KIT: if (panel.kitAtCloset()) { panel.say("Now go to the closet in the Bedroom upstairs and press F there."); return; } break;
            default:
        }
        if (t.isDone()) { panel.say("That task is already done."); return; }
        if (t instanceof HazardTask) {
            HazardTask h = (HazardTask) t;
            String err = h.check(player);                         // right room + right tools?
            if (err != null) { panel.say(err); return; }
            if (h.getName().equals(Game.KIT)) { startKit(h, 0); return; }
            MiniGame mg = MiniGame.forTask(h.getName());
            if (mg == null) { completeHazard(h); return; }        // no mini game for this task: done right away
            mg.setOnWin(() -> { panel.closeMiniGame(); completeHazard(h); });
            mg.setOnQuit(() -> { panel.closeMiniGame(); panel.say("Task cancelled. Press F to try again."); });
            panel.startMiniGame(mg);
        } else if (t instanceof ChallengeTask) {
            ChallengeTask c = (ChallengeTask) t;
            panel.showChoice(c.getName(), c.getQuestion(), c.getOptions(), choice -> {
                boolean ok = c.answer(player, choice);
                panel.say(ok ? Lang.f("Correct! Task finished: %s", Lang.tr(c.getName()))
                        : Lang.tr("WRONG! Dangerous choice: -15 health"));
                if (ok) panel.celebrate(c.getLastPoints());
                checkDeath();
            });
        }
    }

    private final java.util.Random outageRng = new java.util.Random();
    /** During a power outage nothing else can be done until the flashlight works and the breaker is fixed. */
    private String outageFirst() {
        for (String n : new String[]{Game.FLASHLIGHT, Game.BATTERIES, Game.CIRCUIT}) { Task t = todayTask(n); if (t != null && !t.isDone()) return n; }
        return null;
    }
    private void finishFirst(String busy) {
        if (busy.equals(Game.BATTERIES) && panel.activeTask() == null) { panel.say(Lang.tr("It's too dark! Find the batteries and put them in the flashlight in the Garage first.")); panel.chat("I can't see anything!", "talk"); return; }
        if (busy.equals(Game.FLASHLIGHT) && panel.activeTask() == null) { panel.say(Lang.tr("It's too dark! Find the batteries and fix the flashlight first.")); panel.chat("I can't see anything!", "talk"); return; }
        if (busy.equals(Game.CIRCUIT) && panel.activeTask() == null) { panel.say(Lang.tr("Fix the circuit breaker in the Garage first to get the power back!")); panel.chat("Power first!", "talk"); return; }
        panel.say(Lang.f("Finish \"%s\" first!", Lang.tr(busy)));
        panel.chat("One task at a time!", "talk");
    }

    /** Survival kit: part 1 in the Kitchen (stage 0), part 2 at the closet in the Bedroom (stage 1). */
    private void startKit(HazardTask h, int stage) {
        KitGame kg = new KitGame(h.getName(), stage, stage == 1 ? game.kitPacked : null);
        kg.setOnKitchenDone(() -> {                                   // pause after the kitchen: walk to the closet
            game.kitPacked.clear(); game.kitPacked.addAll(kg.packedTypes()); game.kitStage = 1;
            panel.closeMiniGame();
            panel.say("Kitchen part packed! Now go to the closet in the Bedroom upstairs and press F there.");
            panel.chat("To the closet!", "talk");
        });
        kg.setOnWin(() -> { panel.closeMiniGame(); game.kitStage = 2; completeHazard(h); });
        kg.setOnQuit(() -> { panel.closeMiniGame(); panel.say("Task cancelled. Press F to try again."); });
        panel.startMiniGame(kg);
    }

    private Task todayTask(String name) { for (Task d : game.getTasks()) if (d.getName().equals(name)) return d; return null; }

    /** Finishes a hazard task (straight away, or after its mini game was won). */
    private void completeHazard(HazardTask h) {
        if (!dayActive || h.isDone()) return;
        h.complete(player);
        game.markFixed(h.getName());
        panel.say(Lang.f("Task finished: %s", Lang.tr(h.getName())));
        if (h.getName().equals(Game.KIT)) { game.unlockKitExit(); panel.holdKit(); panel.say("Survival kit packed! Now carry it to the exit."); }
        if (h.getName().equals(Game.EXIT)) {                          // the bag is by the door now: it leaves Robi's inventory
            useUp("bag");
            panel.say("The survival kit is ready by the exit!");
        }
        if (h.getName().equals("Fill water jugs with clean water")) useUp("water jugs");   // the full jugs stay on the kitchen counter
        if (h.getName().equals(Game.CIRCUIT)) {                       // power is back: the flashlight stays in the Garage from now on
            game.flashlightInGarage = true; Art.flashlightHome = true;
            panel.parkFlashlight();
            player.discardTool("flashlight"); panel.unequip("flashlight");
            panel.say("The power is back! The flashlight stays in the Garage for the next power outage.");
        }
        if (Game.isLightTask(h.getName())) {                         // batteries in: now Robi has a working flashlight
            useUp("batteries");
            player.addTool("flashlight"); panel.equip("flashlight");
            panel.say("The flashlight works! Now fix the circuit breaker in the Garage.");
        }
        panel.celebrate(h.getLastPoints());
        checkDeath();
    }

    /** A tool was used for good: out of the inventory, and it won't show up in the house again. */
    private void useUp(String tool) { player.removeTool(tool); game.usedUp.add(tool); panel.unequip(tool); }

    /** The game no longer ends early: the ending video only starts after Day 7 (health 0 = the "failed" ending). */
    private void checkDeath() { }

    private void finishDay() {
        dayActive = false;
        panel.closeMiniGame();                                    // the day ended in the middle of a mini game
        int day = game.getDay();
        game.endDay();
        int missed = game.lastMissed;                             // red (must-do) tasks left undone; points stay hidden until the game ends
        if (player.getHealth() <= 0 && !game.isLastDay()) {                       // health ran out early: "Game over" for 3 seconds, then the failed video
            panel.showDayEndAuto(Lang.tr("GAME OVER"), new String[]{"*" + Lang.tr("Robi's health reached zero.") + "*"}, 3, this::endGame);
            return;
        }
        String[] rows = new String[]{"*" + Lang.tr("Critical risks left undone:") + "* " + missed + (game.lastLostHealth > 0 ? Lang.f("  (-%d health)", game.lastLostHealth) : ""),
                "*" + Lang.tr("Health:") + "* " + player.getHealth()};
        if (game.isLastDay()) { panel.showDayEndAuto(Lang.f("Day %d finished!", day), rows, 3, this::endGame); return; }   // Day 7: 3 seconds, then the ending video
        panel.showDayEnd(Lang.f("Day %d finished!", day), rows,
                i -> {
                    if (i == 1) { quit(); return; }                          // Quit
                    if (game.isLastDay()) endGame(); else startDay();          // the ending only comes after Day 7
                });
    }

    private void endGame() {
        dayActive = false;
        panel.closeMiniGame();
        boolean survived = player.getHealth() > 0;                 // Robi fails when his health runs out (too many missed red / orange tasks)
        if (onGameOver != null && EndingVideo.available(survived)) { onGameOver.accept(survived); return; }   // successful.mp4 / failed.mp4
        // (no video file found: show the result pop-up like before)
        int[] t = game.missedTotal;
        String msg = Lang.tr(survived ? "THE HOUSE SURVIVED THE TYPHOON!\nYou prepared well."
                : "THE HOUSE WAS NOT READY...\nToo many important tasks were left undone.")
                + "\n\n" + Lang.f("Survival Points: %d\nHealth: %d\nMust-do tasks missed: %d\nImportant tasks missed: %d\nOther tasks missed: %d",
                player.getSurvivalPoints(), player.getHealth(), t[Game.MUST], t[Game.IMPORTANT], t[Game.NORMAL]);
        panel.showConfirm(msg, "Play again", "Quit", i -> {
            if (i == 0) newGame(); else quit();
        });
    }
}