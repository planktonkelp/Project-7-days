import java.util.ArrayDeque;
import javafx.scene.image.Image;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Mini games that open when Robi does certain tasks (F / DO TASK).
 * They are drawn on top of the house in the same 960x540 logical pixels as GamePanel,
 * and get the mouse / touch input while they are open.
 *
 * To give another task a mini game: add a "case" in forTask(...) below.
 */
abstract class MiniGame {
    static final int W = GamePanel.W, H = GamePanel.H;
    static final double DT = 0.016;                        // one game step (same as Main.STEP)
    protected static final Random RNG = new Random();

    protected final String task;
    protected int tick = 0;
    protected double mx = W / 2.0, my = H / 2.0;           // pointer position (logical pixels)
    private Runnable onWin, onQuit;
    private int winT = -1;                                 // > 0 while the "Nicely done!" banner shows
    private boolean finished = false;
    private String banner = "";
    private int bannerT = 0, bannerCol = 0xFFFFFF;
    private final Rectangle quitBtn = new Rectangle(W - 62, 12, 48, 48);

    protected MiniGame(String task) { this.task = task; }

    /** Draws something once onto an off-screen canvas and returns it as a picture (or null if that isn't possible). */
    static Image bake(double w, double h, double scale, java.util.function.Consumer<Graphics2D> paint) {
        try {
            javafx.scene.canvas.Canvas c = new javafx.scene.canvas.Canvas(Math.ceil(w * scale), Math.ceil(h * scale));
            javafx.scene.canvas.GraphicsContext gc = c.getGraphicsContext2D();
            gc.scale(scale, scale);
            paint.accept(new Graphics2D(gc));
            javafx.scene.SnapshotParameters sp = new javafx.scene.SnapshotParameters();
            sp.setFill(javafx.scene.paint.Color.rgb(0, 0, 0, 0.0));
            return c.snapshot(sp, null);
        } catch (Throwable e) { return null; }
    }

    /** The mini game for a task, or null if the task has none (it is then done instantly, like before). */
    static MiniGame forTask(String task) {
        switch (task) {
            case "Patch ceiling damage":
            case "Reinforce the doors":
            case "Reinforce windows with plywood":
                return new NailGame(task, RNG.nextBoolean());          // Minigame 1 or 2, for variety
            case "Prepare survival kit (food, water, first aid)":
                return new KitGame(task);
            case "Build a sandbag barrier":
                return new SandbagGame(task);
            case "Stock canned food and biscuits":
                return new ShelfGame(task, true);                          // sort the food by colour-coded shelf
            case "Turn off the LPG tank valve":
                return new ValveGame(task);
            case "Prune tree branches":
                return new PruneGame(task);
            case "Pick up neighborhood debris":
                return new GutterGame(task, true);                         // same as the gutter, in the yard
            case "Fill water jugs with clean water":
                return new JugGame(task);
            case "Find a flashlight": case "Find the batteries": return new BatteryGame(task);
            case "Fix the circuit breaker":
                return new CircuitGame(task);
            case "Identify evacuation routes":
                return new RouteGame(task);
            case "Clear gutters and drains":
                return new GutterGame(task);
            case "Repair the loose fence":
                return new FenceGame(task);
            case "Dig a drainage ditch":
                return new DitchGame(task);
            case "Restock the first aid kit":
                return new MedKitGame(task);
            default:
                return new LoadingGame(task);                              // no mini game: a short loading bar
        }
    }

    void setOnWin(Runnable r) { onWin = r; }
    void setOnQuit(Runnable r) { onQuit = r; }

    /** true = draw our own cursor (the hammer), so the system cursor should be hidden. */
    boolean customCursor() { return false; }
    /** true = show the pointing-hand cursor right now. */
    boolean wantsHand() { return false; }

    // ---------------- called by GamePanel ----------------
    final void update() {
        tick++;
        if (bannerT > 0) bannerT--;
        if (winT >= 0) {
            if (winT > 0) winT--;
            if (winT == 0 && !finished) { finished = true; if (onWin != null) onWin.run(); }
            return;
        }
        step();
    }
    final void press(double x, double y) {
        mx = x; my = y;
        if (chrome() && quitBtn.contains((int) x, (int) y)) { if (winT < 0 && onQuit != null) onQuit.run(); return; }
        if (winT < 0) onPress(x, y);
    }
    final void move(double x, double y) { mx = x; my = y; if (winT < 0) onMove(x, y); }
    final void release() { if (winT < 0) onRelease(); }
    void key(int k) { }
    /** A key was let go (for "hold" mini games). */
    void keyUp(int k) { }

    /** false = no title strip / close button (the loading bar). */
    protected boolean chrome() { return true; }

    final void draw(Graphics2D g) {
        g.setGlobalAlpha(1);
        drawScene(g);
        if (!chrome()) return;
        // title strip
        g.setColor(new Color(10, 20, 45, 205));
        g.fill(new RoundRectangle2D.Double(150, 8, W - 300, 58, 18, 18));
        octext(g, title(), W / 2.0, 32, 20, 0xFFE060);
        ctext(g, hint(), W / 2.0, 54, 14, false, 0xFFFFFF);
        // quit (X)
        boolean hov = quitBtn.contains((int) mx, (int) my);
        g.setColor(Color.WHITE); g.fill(new Ellipse2D.Double(quitBtn.x - 3, quitBtn.y - 3, quitBtn.width + 6, quitBtn.height + 6));
        g.setColor(new Color(hov ? 0xF05050 : 0xD83838)); g.fill(new Ellipse2D.Double(quitBtn.x, quitBtn.y, quitBtn.width, quitBtn.height));
        double qx = quitBtn.x + quitBtn.width / 2.0, qy = quitBtn.y + quitBtn.height / 2.0;
        Art.ln(g, 0xFFFFFF, 4f, qx - 10, qy - 10, qx + 10, qy + 10); Art.ln(g, 0xFFFFFF, 4f, qx + 10, qy - 10, qx - 10, qy + 10);
        // banner (success / try again / warnings)
        if (bannerT > 0 && !banner.isEmpty()) {
            float a = (float) Math.min(1, bannerT / 15.0);
            g.setGlobalAlpha(a);
            g.setFont(new Font("SansSerif", Font.BOLD, 30));
            int w = g.getFontMetrics().stringWidth(banner) + 60;
            g.setColor(new Color(10, 20, 45, 220)); g.fill(new RoundRectangle2D.Double(W / 2.0 - w / 2.0, H / 2.0 - 36, w, 64, 22, 22));
            g.setColor(new Color(bannerCol)); g.setStroke(new BasicStroke(3f)); g.draw(new RoundRectangle2D.Double(W / 2.0 - w / 2.0, H / 2.0 - 36, w, 64, 22, 22)); g.setStroke(new BasicStroke(1f));
            octext(g, banner, W / 2.0, H / 2.0 + 8, 30, bannerCol);
            g.setGlobalAlpha(1);
        }
    }

    // ---------------- for the mini games ----------------
    protected abstract void step();
    protected abstract void drawScene(Graphics2D g);
    protected abstract String title();
    protected abstract String hint();
    protected void onPress(double x, double y) { }
    protected void onMove(double x, double y) { }
    protected void onRelease() { }

    protected boolean won() { return winT >= 0; }
    protected void win() {
        if (winT >= 0) return;
        winT = 75;
        banner(Lang.tr("Nicely done!"), 0x7CE07C, 75);
    }
    /** Finish without the "Nicely done!" banner. */
    protected void winQuick(int frames) { if (winT < 0) winT = Math.max(1, frames); }
    protected void banner(String s, int col, int frames) { banner = s; bannerCol = col; bannerT = frames; }

    // ---------------- shared countdown (used by the newer mini games) ----------------
    protected double tLeft, tMax;
    protected int tReady;
    /** Starts / restarts the countdown, after a short "get ready" pause. */
    protected void timerStart(double seconds, int readyFrames) { tMax = seconds; tLeft = seconds; tReady = readyFrames; }
    /** Call once per step. @return true the moment time runs out. */
    protected boolean timerStep() {
        if (tReady > 0) { tReady--; return false; }
        if (tLeft <= 0) return false;
        tLeft -= DT;
        return tLeft <= 0;
    }
    protected boolean timerReady() { return tReady > 0; }
    /** Same timer bar as the nailing / gutter games. */
    protected void timerDraw(Graphics2D g) {
        double frac = Math.max(0, tLeft / tMax);
        boolean low = tLeft <= 2;
        double bx = W / 2.0 - 150, by = 76, bw = 300, bh = 16;
        g.setColor(Color.WHITE); g.fill(new RoundRectangle2D.Double(bx - 3, by - 3, bw + 6, bh + 6, 12, 12));
        Art.rr(g, 0x4A5058, bx, by, bw, bh, 10);
        if (frac > 0.003) Art.rr(g, low ? 0xE84040 : 0x3CC060, bx, by, Math.max(10, bw * frac), bh, 10);
        octext(g, String.format("%.1f s", Math.max(0, tLeft)), bx + bw + 40, by + 15, 16, low ? 0xFF8080 : 0xFFFFFF);
        if (tReady > 0 && !won()) octext(g, Lang.tr("Get ready..."), W / 2.0, by + 44, 18, 0xFFE060);
    }

    // ---------------- text helpers ----------------
    static void text(Graphics2D g, String s, double x, double y, int size, boolean bold, int rgb) {
        g.setFont(new Font("SansSerif", bold ? Font.BOLD : Font.PLAIN, size));
        g.setColor(new Color(rgb)); g.drawString(s, (float) x, (float) y);
    }
    static void ctext(Graphics2D g, String s, double cx, double y, int size, boolean bold, int rgb) {
        g.setFont(new Font("SansSerif", bold ? Font.BOLD : Font.PLAIN, size));
        text(g, s, cx - g.getFontMetrics().stringWidth(s) / 2.0, y, size, bold, rgb);
    }
    /** Centred bold text with a dark outline. */
    static void octext(Graphics2D g, String s, double cx, double y, int size, int rgb) {
        g.setFont(new Font("SansSerif", Font.BOLD, size));
        float x = (float) (cx - g.getFontMetrics().stringWidth(s) / 2.0);
        g.setColor(new Color(15, 25, 45));
        for (int dx = -2; dx <= 2; dx += 2) for (int dy = -2; dy <= 2; dy += 2) if (dx != 0 || dy != 0) g.drawString(s, x + dx * 0.75f, (float) y + dy * 0.75f);
        g.setColor(new Color(rgb)); g.drawString(s, x, (float) y);
    }
    static int lerp(int a, int b, double t) {
        t = Math.max(0, Math.min(1, t));
        int r = (int) (((a >> 16) & 255) + (((b >> 16) & 255) - ((a >> 16) & 255)) * t);
        int gg = (int) (((a >> 8) & 255) + (((b >> 8) & 255) - ((a >> 8) & 255)) * t);
        int bb = (int) ((a & 255) + ((b & 255) - (a & 255)) * t);
        return (r << 16) | (gg << 8) | bb;
    }
}

/* =====================================================================================
 * NAILING (Patch ceiling damage / Reinforce the doors / Reinforce windows with plywood)
 *   Minigame 1: 7-8 red marks. Click each mark to hammer a nail in.
 *   Minigame 2: 3 numbered marks. Each click lowers the number (red -> green); 0 = nailed.
 *   Both: 7-second timer. If it runs out, the board resets and Robi starts again.
 * ===================================================================================== */
final class NailGame extends MiniGame {
    private static final double TIME = 7.0;                         // seconds
    private static final double BX = 210, BY = 104, BW = 540, BH = 370;   // the plywood board
    private static final double HIT_R = 30;                          // how close a click must be to a mark

    private static final class Mark { double x, y; int need, left, shake; boolean nailed; }
    private static final class Pop { double x, y; int t; String s; int col; }

    private final boolean counted;                                   // false = Minigame 1, true = Minigame 2
    private final List<Mark> marks = new ArrayList<>();
    private final List<Pop> pops = new ArrayList<>();
    private double timeLeft;
    private int swingT = 0, readyT = 0;
    private final long seed = RNG.nextLong();                        // wood grain pattern stays the same while playing

    NailGame(String task, boolean counted) {
        super(task);
        this.counted = counted;
        reset();
        readyT = 45;
    }

    @Override boolean customCursor() { return true; }

    private void reset() {
        marks.clear();
        timeLeft = TIME;
        if (!counted) {
            int n = 7 + RNG.nextInt(2);                              // 7 or 8 nails
            int left = (n + 1) / 2;
            column(BX + 48, left);                                   // nails along both edges of the board
            column(BX + BW - 48, n - left);
        } else {
            List<Integer> hits = new ArrayList<>();
            hits.add(1); hits.add(2 + RNG.nextInt(4)); hits.add(7);  // one quick nail, one medium, one tough one
            Collections.shuffle(hits, RNG);
            double[][] spots = {{BX + 120, BY + 95}, {BX + BW - 115, BY + 165}, {BX + 200, BY + BH - 85}};
            for (int i = 0; i < 3; i++) {
                Mark m = new Mark();
                m.x = spots[i][0] + (RNG.nextDouble() - 0.5) * 40; m.y = spots[i][1] + (RNG.nextDouble() - 0.5) * 30;
                m.need = m.left = hits.get(i);
                marks.add(m);
            }
        }
    }
    private void column(double x, int n) {
        for (int i = 0; i < n; i++) {
            Mark m = new Mark();
            m.x = x + (RNG.nextDouble() - 0.5) * 16;
            m.y = BY + 48 + i * (BH - 96) / Math.max(1, n - 1);
            m.need = m.left = 1;
            marks.add(m);
        }
    }

    @Override protected String title() { return Lang.tr(task); }
    @Override protected String hint() {
        return Lang.tr(counted ? "Click each mark until its number reaches 0." : "Click every red mark to hammer a nail.");
    }

    @Override protected void step() {
        if (swingT > 0) swingT--;
        for (Mark m : marks) if (m.shake > 0) m.shake--;
        for (int i = pops.size() - 1; i >= 0; i--) { Pop p = pops.get(i); p.y -= 0.7; if (--p.t <= 0) pops.remove(i); }
        if (readyT > 0) { readyT--; return; }                        // short pause before the timer starts
        timeLeft -= DT;
        if (timeLeft <= 0) {                                         // too slow: start this board again
            banner(Lang.tr("Too slow! Try again."), 0xFF8A7A, 70);
            reset();
            readyT = 60;
        }
    }

    @Override protected void onPress(double x, double y) {
        if (readyT > 0) return;
        Mark best = null; double bd = HIT_R;
        for (Mark m : marks) {
            if (m.nailed) continue;
            double d = Math.hypot(x - m.x, y - m.y);
            if (d < bd) { bd = d; best = m; }
        }
        if (best == null) {                                          // not on a mark: Robi does not hammer
            if (x > BX && x < BX + BW && y > BY && y < BY + BH) pop(x, y - 10, Lang.tr("Miss!"), 0xFFB0A0);
            return;
        }
        swingT = 10;
        best.left--; best.shake = 8;
        if (best.left <= 0) { best.nailed = true; pop(best.x, best.y - 26, "+1", 0xFFE060); }
        boolean all = true;
        for (Mark m : marks) if (!m.nailed) all = false;
        if (all) win();
    }
    private void pop(double x, double y, String s, int col) { Pop p = new Pop(); p.x = x; p.y = y; p.s = s; p.col = col; p.t = 35; pops.add(p); }

    // ---------------- drawing ----------------
    @Override protected void drawScene(Graphics2D g) {
        backdrop(g);
        // long wooden planks (like the design), with a shadow
        g.setColor(new Color(0, 0, 0, 90)); g.fill(new RoundRectangle2D.Double(BX + 8, BY + 12, BW, BH, 10, 10));
        int n = 5; double ph = (BH - (n - 1) * 3) / n;
        Random grain = new Random(seed);
        for (int i = 0; i < n; i++) plank(g, BX, BY + i * (ph + 3), BW, ph, grain);

        for (Mark m : marks) drawMark(g, m);
        for (Pop p : pops) { g.setGlobalAlpha(Math.min(1, p.t / 12.0)); octext(g, p.s, p.x, p.y, 20, p.col); }
        g.setGlobalAlpha(1);

        drawTimer(g);
        int done = 0; for (Mark m : marks) if (m.nailed) done++;
        octext(g, Lang.f("Nails: %d / %d", done, marks.size()), BX + BW / 2.0, BY + BH + 44, 18, 0xFFFFFF);
        if (readyT > 0 && !won()) octext(g, Lang.tr("Get ready..."), W / 2.0, BY - 12, 18, 0xFFE060);
        drawHammer(g);
    }

    /** What the board covers, seen through Robi's eyes. */
    private void backdrop(Graphics2D g) {
        if (task.startsWith("Patch")) {                              // looking up at the attic ceiling
            g.setColor(new Color(0x2E2433)); g.fillRect(0, 0, W, H);
            for (int i = -2; i < 12; i++) { g.setColor(new Color(i % 2 == 0 ? 0x5A4030 : 0x4E3828)); g.fill(new Rectangle2D.Double(i * 96, 0, 70, H)); }
            Art.ova(g, 0x0A0A14, 255, BX + 60, BY + 40, BW - 120, BH - 80);   // the hole
            for (int i = 0; i < 18; i++) {                                     // rain coming through
                double t = ((tick * 3 + i * 37) % 200) / 200.0;
                Art.ova(g, 0x6EB4F0, 200, BX + 90 + (i * 53) % (BW - 180), BY + 40 + t * (BH - 80), 4, 9);
            }
        } else if (task.startsWith("Reinforce the doors")) {          // the cracked front door
            g.setColor(new Color(0xE9D5C0)); g.fillRect(0, 0, W, H);
            Art.rr(g, 0x5A3A1E, BX - 30, BY - 50, BW + 60, H, 6);
            Art.rr(g, 0x9A6A3C, BX - 14, BY - 34, BW + 28, H, 4);
            g.setColor(new Color(0x20120A)); g.setStroke(new BasicStroke(3f));
            Art.zig(g, BX - 6, BY - 30, 8, H, 9); Art.zig(g, BX + BW + 8, BY - 30, -8, H, 9);
            g.setStroke(new BasicStroke(1f));
        } else {                                                     // the cracked window, storm outside
            g.setColor(new Color(0xF3DFB9)); g.fillRect(0, 0, W, H);
            Art.rr(g, 0xF4F0E4, BX - 40, BY - 40, BW + 80, BH + 80, 8);
            Art.rr(g, 0x40607E, BX - 24, BY - 24, BW + 48, BH + 48, 4);
            g.setColor(new Color(0xFFFFFF)); g.setStroke(new BasicStroke(2f));
            Art.zig(g, BX - 20, BY - 20, 40, BH + 40, 7); Art.zig(g, BX + BW + 20, BY - 20, -40, BH + 40, 7);
            g.setStroke(new BasicStroke(1f));
        }
        g.setColor(new Color(0, 0, 0, 60)); g.fillRect(0, 0, W, H);
    }

    /** One long plank: orange-brown wood with light and dark streaks and a dark outline. */
    static void plank(Graphics2D g, double x, double y, double w, double h, Random grain) {
        Art.rr(g, 0x5A2E18, x - 2, y - 2, w + 4, h + 4, 6);
        g.setPaint(new GradientPaint(0, (float) y, new Color(0xE29A5C), 0, (float) (y + h), new Color(0xC97840)));
        g.fill(new RoundRectangle2D.Double(x, y, w, h, 4, 4));
        for (int k = 0; k < 9; k++) {                                // streaks along the grain
            double sy = y + 6 + grain.nextDouble() * (h - 12), sx = x + 10 + grain.nextDouble() * (w - 140), sl = 50 + grain.nextDouble() * 140;
            boolean dark = k % 3 != 0;
            Art.ln(g, dark ? 0x9A5230 : 0xF4BC84, dark ? 2.2f : 2.6f, sx, sy, sx + sl, sy + (grain.nextDouble() - 0.5) * 3);
            if (dark) Art.ln(g, 0x9A5230, 1.4f, sx + sl * 0.3, sy + 4, sx + sl * 0.3 + 24, sy + 4.5);
        }
        Art.ln(g, 0xF4BC84, 2f, x + 6, y + 4, x + w - 6, y + 4);       // light top edge
        Art.ln(g, 0x9A5230, 2f, x + 6, y + h - 3, x + w - 6, y + h - 3);
    }

    /** Nail head hammered into the wood (navy, round, with a little cross). */
    static void nailHead(Graphics2D g, double x, double y, double r) {
        Art.ova(g, 0x000000, 60, x - r + 2, y - r + 4, r * 2, r * 2);
        Art.ov(g, 0x1A1C2C, x - r - 1.5, y - r - 1.5, r * 2 + 3, r * 2 + 3);
        Art.ov(g, 0x3C4064, x - r, y - r, r * 2, r * 2);
        Art.ova(g, 0x7A80A8, 230, x - r * 0.7, y - r * 0.75, r * 0.9, r * 0.7);
        Art.ln(g, 0x1A1C2C, 1.8f, x - r * 0.4, y - r * 0.35, x + r * 0.4, y + r * 0.35); Art.ln(g, 0x1A1C2C, 1.8f, x + r * 0.4, y - r * 0.35, x - r * 0.4, y + r * 0.35);
    }

    /** The hammer from the design: dark head with a curved claw, orange wooden handle. Head centre at (0,0). */
    static void hammer(Graphics2D g) {
        Path2D hd = new Path2D.Double();                              // head: flat striking face on the right, claw on the left
        hd.moveTo(-6, -12); hd.lineTo(22, -12); hd.lineTo(24, -10); hd.lineTo(24, 10); hd.lineTo(22, 12); hd.lineTo(-4, 12);
        hd.quadTo(-18, 8, -30, 18); hd.quadTo(-26, 2, -14, -6); hd.quadTo(-24, -8, -34, -2); hd.quadTo(-26, -14, -6, -12); hd.closePath();
        Art.rr(g, 0x1A1410, -6, 4, 15, 76, 6);                       // handle outline
        g.setPaint(new GradientPaint(-4, 0, new Color(0xE08A4A), 8, 0, new Color(0xB05E2C)));
        g.fill(new RoundRectangle2D.Double(-4, 6, 11, 72, 5, 5));
        Art.ln(g, 0xF4B07A, 2f, -1, 14, 0, 72);
        g.setColor(new Color(0x14161A)); g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(hd); g.setStroke(new BasicStroke(1f));
        g.setPaint(new GradientPaint(0, -12, new Color(0x6E737E), 0, 12, new Color(0x3A3E46))); g.fill(hd);
        Art.ln(g, 0x9AA0AC, 2f, -2, -8, 20, -8);
    }

    private void drawMark(Graphics2D g, Mark m) {
        double sx = m.shake > 0 ? Math.sin(m.shake * 1.8) * 3 : 0, x = m.x + sx, y = m.y;
        if (m.nailed) { nailHead(g, x, y, 11); return; }             // nail head in the wood
        if (!counted) {                                              // Minigame 1: red circle with X
            Art.ova(g, 0xFFFFFF, 210, x - 17, y - 17, 34, 34);
            g.setColor(new Color(0xD83030)); g.setStroke(new BasicStroke(3f)); g.draw(new Ellipse2D.Double(x - 15, y - 15, 30, 30)); g.setStroke(new BasicStroke(1f));
            Art.ln(g, 0xD83030, 3f, x - 8, y - 8, x + 8, y + 8); Art.ln(g, 0xD83030, 3f, x + 8, y - 8, x - 8, y + 8);
            return;
        }
        // Minigame 2: number = hits left; red (many) -> orange -> green (last hit)
        double t = m.need <= 1 ? 1 : 1 - (m.left - 1) / (double) (m.need - 1);
        int col = t < 0.5 ? lerp(0xE03030, 0xF08A20, t * 2) : lerp(0xF08A20, 0x48C048, (t - 0.5) * 2);
        double pulse = 1 + 0.05 * Math.sin(tick * 0.2);
        double r = 24 * pulse;
        Art.ova(g, 0xFFFFFF, 220, x - r, y - r, r * 2, r * 2);
        g.setColor(new Color(col)); g.setStroke(new BasicStroke(4f)); g.draw(new Ellipse2D.Double(x - r + 2, y - r + 2, r * 2 - 4, r * 2 - 4)); g.setStroke(new BasicStroke(1f));
        octext(g, String.valueOf(m.left), x, y + 9, 24, col);
    }

    private void drawTimer(Graphics2D g) {
        double frac = Math.max(0, timeLeft / TIME);
        boolean low = timeLeft <= 2;
        double bx = W / 2.0 - 150, by = 76, bw = 300, bh = 16;
        g.setColor(Color.WHITE); g.fill(new RoundRectangle2D.Double(bx - 3, by - 3, bw + 6, bh + 6, 12, 12));
        Art.rr(g, 0x4A5058, bx, by, bw, bh, 10);
        if (frac > 0.003) Art.rr(g, low ? 0xE84040 : 0x3CC060, bx, by, Math.max(10, bw * frac), bh, 10);
        octext(g, String.format("%.1f s", Math.max(0, timeLeft)), bx + bw + 40, by + 15, 16, low ? 0xFF8080 : 0xFFFFFF);
    }

    private void drawHammer(Graphics2D g) {
        AffineTransform o = g.getTransform();
        double swing = swingT > 0 ? Math.sin(swingT / 10.0 * Math.PI) : 0;
        g.translate(mx, my);
        g.rotate(-0.45 - 0.9 * swing);
        g.translate(-22, 0);                                          // the striking face sits on the pointer
        hammer(g);
        g.setTransform(o);
    }
}

/* =====================================================================================
 * CLEARING THE GUTTER (Clear gutters and drains) - needs the trash bag
 *   9 pieces of trash block the drain. Drag each one into the trash can.
 *   Trash dropped anywhere else slides back onto the drain.
 *   12-second timer (7 s / 5 pieces for the yard debris). If it runs out, all the trash goes back.
 * ===================================================================================== */
final class GutterGame extends MiniGame {
    private final double TIME;                                        // seconds: 7 for the yard litter, 12 for the clogged drain
    private final int COUNT;                                          // pieces of trash: 5 in the yard, 9 in the drain
    private static final double GX = 320, GY = 180, GW = 320, GH = 150;   // the drain grate
    private final Rectangle bagZone;                                   // drop zone = the trash can
    /** Kinds of trash. Gutter: from the design sheet. Debris: rocks and storm litter around the yard. */
    private static final int[] GUTTER_TYPES = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11};
    private static final int[] DEBRIS_TYPES = {20, 21, 22, 23, 24, 25, 26, 27, 28, 29, 30};

    private static final class Trash { int type; double hx, hy, x, y, tx, ty, rot, scale = 1; boolean inBag, gone; }

    private final List<Trash> trash = new ArrayList<>();
    private Trash drag;
    private double dox, doy, timeLeft, water = 1;
    private int collected = 0, readyT = 45, bagBounce = 0;

    private final boolean debris;                                     // true = litter in the yard (no drain)

    GutterGame(String task) { this(task, false); }
    GutterGame(String task, boolean debris) {
        super(task); this.debris = debris; COUNT = debris ? 5 : 9; TIME = 7.0;
        bagZone = debris ? new Rectangle(330, 180, 300, 360)              // the whole wheelie bin, lid included, plus a margin (easy to hit)
                : new Rectangle(370, 330, 220, 210);
        reset();
    }

    private void reset() {
        trash.clear(); collected = 0; timeLeft = TIME; drag = null;
        double[][] spots = debris ? new double[][]{{150, 200}, {300, 330}, {690, 180}, {820, 330}, {190, 455}}
                : new double[][]{{GX + 40, GY + 40}, {GX + 150, GY + 28}, {GX + 275, GY + 44}, {GX + 90, GY + 108}, {GX + 225, GY + 112},
                {GX - 130, GY + 50}, {GX - 110, GY + 150}, {GX + GW + 120, GY + 40}, {GX + GW + 110, GY + 150}};
        List<Integer> types = new ArrayList<>();
        for (int t : debris ? DEBRIS_TYPES : GUTTER_TYPES) types.add(t);
        Collections.shuffle(types, RNG);
        for (int i = 0; i < COUNT; i++) {
            Trash t = new Trash();
            t.type = types.get(i);
            t.hx = spots[i][0] + (RNG.nextDouble() - 0.5) * 20; t.hy = spots[i][1] + (RNG.nextDouble() - 0.5) * 14;
            t.x = t.tx = t.hx; t.y = t.ty = t.hy;
            t.rot = (RNG.nextDouble() - 0.5) * 1.2;
            trash.add(t);
        }
    }

    @Override protected String title() { return Lang.tr(task); }
    @Override protected String hint() { return Lang.tr("Drag the trash into the trash can."); }
    @Override boolean wantsHand() { return drag != null || trashAt(mx, my) != null; }

    @Override protected void step() {
        if (bagBounce > 0) bagBounce--;
        water += ((1 - collected / (double) COUNT) - water) * 0.05;     // the puddle drains as the grate clears
        for (Trash t : trash) {
            if (t == drag || t.gone) continue;
            t.x += (t.tx - t.x) * (t.inBag ? 0.3 : 0.16);              // slides back to the gutter / drops into the bag
            t.y += (t.ty - t.y) * (t.inBag ? 0.3 : 0.16);
            if (t.inBag) { t.scale *= 0.88; if (t.scale < 0.15) t.gone = true; }
        }
        if (readyT > 0) { readyT--; return; }
        timeLeft -= DT;
        if (timeLeft <= 0) {                                          // too slow: all the trash goes back
            banner(Lang.tr("Too slow! Try again."), 0xFF8A7A, 70);
            reset();
            readyT = 60;
        }
    }

    private Trash trashAt(double x, double y) {
        for (int i = trash.size() - 1; i >= 0; i--) {
            Trash t = trash.get(i);
            if (t.inBag) continue;
            if (Math.abs(x - t.x) < 36 && Math.abs(y - t.y) < 32) return t;
        }
        return null;
    }

    @Override protected void onPress(double x, double y) {
        if (readyT > 0) return;
        Trash t = trashAt(x, y);
        if (t == null) return;
        drag = t; dox = x - t.x; doy = y - t.y;
        trash.remove(t); trash.add(t);                                // draw the dragged piece on top
    }
    @Override protected void onMove(double x, double y) { if (drag != null) { drag.x = x - dox; drag.y = y - doy; } }
    @Override protected void onRelease() {
        if (drag == null) return;
        Trash t = drag;
        drag = null;
        if (bagZone.contains((int) t.x, (int) t.y) || bagZone.contains((int) mx, (int) my)) {
            t.inBag = true; t.tx = bagZone.x + bagZone.width / 2.0; t.ty = debris ? 318 : bagZone.y + 40;   // falls in through the lid
            collected++; bagBounce = 12;
            if (collected >= COUNT) win();
        } else {                                                      // missed the bag: it slides back to the gutter
            t.tx = t.hx; t.ty = t.hy;
        }
    }

    // ---------------- drawing ----------------
    @Override protected void drawScene(Graphics2D g) {
        if (debris) {                                                                  // looking down at the front yard lawn
            g.setColor(new Color(0x6FB05A)); g.fillRect(0, 0, W, H);
            for (int i = 0; i < 160; i++) Art.ln(g, (i % 3 == 0) ? 0x5E9A4C : 0x82C068, 2f, (i * 61) % W, (i * 37) % H, (i * 61) % W + 3, (i * 37) % H - 9);
            Art.rr(g, 0xCFC6B4, 860, 0, 100, H, 0);                                     // garden path
            for (int i = 0; i < 9; i++) Art.outline(g, 0xA89E8A, 866, i * 62 + 4, 88, 54, 5);
            g.setColor(new Color(220, 235, 255, 120)); g.setStroke(new BasicStroke(1.4f));
            for (int i = 0; i < 40; i++) { double rx = (i * 67 + tick * 4) % W, ry = (i * 131 + tick * 11) % H; g.draw(new Line2D.Double(rx, ry, rx - 4, ry + 14)); }
            g.setStroke(new BasicStroke(1f));
            drawBag(g);
            for (Trash t : trash) if (!t.gone && t != drag) drawTrash(g, t);
            if (drag != null) { Art.ova(g, 0x000000, 50, drag.x - 28, drag.y + 26, 56, 12); drawTrash(g, drag); }
            octext(g, collected + "/" + COUNT, 70, 128, 40, 0xE03030);
            drawTimer(g);
            if (readyT > 0 && !won()) octext(g, Lang.tr("Get ready..."), W / 2.0, GY - 18, 18, 0xFFE060);
            return;
        }
        // first-person: looking down at the gutter by the street, in the rain
        g.setColor(new Color(0x5E9A4C)); g.fillRect(0, 0, W, 130);                     // grass
        for (int i = 0; i < 70; i++) Art.ln(g, 0x4A8A3E, 2f, (i * 47) % W, 100 + (i * 13) % 30, (i * 47) % W + 3, 88 + (i * 13) % 30);
        Art.rr(g, 0xC8C4BA, 0, 124, W, 26, 0);                                        // curb
        Art.rr(g, 0xA8A49A, 0, 146, W, 6, 0);
        g.setColor(new Color(0x9C988E)); g.fillRect(0, 152, W, H - 152);              // road / gutter
        for (int i = 0; i < 6; i++) Art.ln(g, 0x86827A, 2f, i * 190 + 40, 152, i * 190 + 10, H);
        // puddle (gets smaller as the drain clears)
        double pw = 300 + 360 * water, ph = 110 + 130 * water;
        Art.ova(g, 0x3C6A92, (int) (90 + 90 * water), GX + GW / 2 - pw / 2, GY + GH / 2 - ph / 2 + 10, pw, ph);
        Art.ova(g, 0xDCF0FF, (int) (90 * water), GX + GW / 2 - pw / 3, GY + GH / 2 - ph / 4, pw / 4, ph / 8);
        // drain grate
        Art.rr(g, 0x3A4048, GX - 8, GY - 8, GW + 16, GH + 16, 12);
        Art.rr(g, 0x6A727C, GX, GY, GW, GH, 8);
        for (int i = 0; i < 9; i++) Art.rr(g, 0x1A1E24, GX + 18 + i * 33, GY + 14, 14, GH - 28, 4);
        Art.ln(g, 0x8A929C, 2f, GX + 4, GY + 4, GX + GW - 4, GY + 4);
        // rain
        g.setColor(new Color(220, 235, 255, 120)); g.setStroke(new BasicStroke(1.4f));
        for (int i = 0; i < 40; i++) { double rx = (i * 67 + tick * 4) % W, ry = (i * 131 + tick * 11) % H; g.draw(new Line2D.Double(rx, ry, rx - 4, ry + 14)); }
        g.setStroke(new BasicStroke(1f));

        drawBag(g);
        for (Trash t : trash) if (!t.gone && t != drag) drawTrash(g, t);
        if (drag != null) { Art.ova(g, 0x000000, 50, drag.x - 28, drag.y + 26, 56, 12); drawTrash(g, drag); }

        // counter (top-left), timer
        octext(g, collected + "/" + COUNT, 70, 128, 40, 0xE03030);
        drawTimer(g);
        if (readyT > 0 && !won()) octext(g, Lang.tr("Get ready..."), W / 2.0, GY - 18, 18, 0xFFE060);
    }

    private void drawBag(Graphics2D g) {
        double b = bagBounce > 0 ? Math.sin(bagBounce * 0.8) * bagBounce * 0.5 : 0;
        boolean target = drag != null && (bagZone.contains((int) drag.x, (int) drag.y) || bagZone.contains((int) mx, (int) my));
        if (debris) wheelieBin(g, bagZone.x + bagZone.width / 2.0, H + 6, b, target);
        else roundBin(g, bagZone.x + bagZone.width / 2.0, bagZone.y + 32 + b, target);
    }

    /** Dark ribbed round trash can (gutter game), open top at (cx, top). */
    private static void roundBin(Graphics2D g, double cx, double top, boolean target) {
        double rw = 108, bot = H + 10;
        Art.ova(g, 0x000000, 70, cx - 120, H - 26, 240, 40);
        Path2D body = new Path2D.Double();
        body.moveTo(cx - rw, top); body.lineTo(cx + rw, top); body.lineTo(cx + rw * 0.9, bot); body.lineTo(cx - rw * 0.9, bot); body.closePath();
        g.setColor(new Color(0x14161E)); g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(body); g.setStroke(new BasicStroke(1f));
        g.setPaint(new GradientPaint((float) (cx - rw), 0, new Color(0x5A6276), (float) (cx + rw), 0, new Color(0x343A4A))); g.fill(body);
        for (int i = -3; i <= 3; i++) {                                                // ribs
            double x0 = cx + i * rw * 0.27;
            Art.ln(g, 0x2A2E3C, 6f, x0, top + 26, x0 * 0.9 + cx * 0.1, bot);
            Art.ln(g, 0x6E7890, 2f, x0 + 5, top + 26, (x0 + 5) * 0.9 + cx * 0.1, bot);
        }
        Art.rr(g, 0x14161E, cx - rw - 8, top - 4, rw * 2 + 16, 30, 14);                   // rim
        Art.rr(g, 0x4A5264, cx - rw - 5, top - 1, rw * 2 + 10, 24, 12);
        Art.ova(g, 0x14161E, 255, cx - rw, top - 22, rw * 2, 44);                         // opening
        Art.ova(g, 0x2A3040, 255, cx - rw + 6, top - 17, rw * 2 - 12, 34);
        Art.ova(g, 0x0A0C12, 255, cx - rw + 18, top - 10, rw * 2 - 36, 22);
        if (target) { g.setColor(new Color(0x7CE07C)); g.setStroke(new BasicStroke(4f)); g.draw(new Ellipse2D.Double(cx - rw - 6, top - 28, rw * 2 + 12, 56)); g.setStroke(new BasicStroke(1f)); }
    }

    /** Green wheelie bin with the lid flipped open (debris game). Bottom centre at (cx, bot). */
    private static void wheelieBin(Graphics2D g, double cx, double bot, double bounce, boolean target) {
        double bw = 190, top = bot - 230 + bounce, ink = 0x1E3A16;
        Art.ova(g, 0x000000, 70, cx - 120, bot - 34, 240, 34);
        // lid flipped open behind the bin
        g.setColor(new Color(0x1E3A16)); g.fillPolygon(new int[]{(int) (cx - bw / 2 - 12), (int) (cx + bw / 2 + 12), (int) (cx + bw / 2 + 24), (int) (cx - bw / 2 - 2)}, new int[]{(int) top - 2, (int) top - 2, (int) top - 110, (int) top - 104}, 4);
        g.setColor(new Color(0x5E9A42)); g.fillPolygon(new int[]{(int) (cx - bw / 2 - 7), (int) (cx + bw / 2 + 8), (int) (cx + bw / 2 + 19), (int) (cx - bw / 2 + 3)}, new int[]{(int) top - 5, (int) top - 5, (int) top - 105, (int) top - 99}, 4);
        g.setColor(new Color(0x4A8034)); g.fillPolygon(new int[]{(int) (cx - bw / 2 + 6), (int) (cx + bw / 2 - 4), (int) (cx + bw / 2 + 6), (int) (cx - bw / 2 + 14)}, new int[]{(int) top - 14, (int) top - 14, (int) top - 92, (int) top - 88}, 4);
        // body: wider at the top
        Path2D body = new Path2D.Double();
        body.moveTo(cx - bw / 2 - 8, top); body.lineTo(cx + bw / 2 + 8, top); body.lineTo(cx + bw / 2 - 6, bot - 10); body.lineTo(cx - bw / 2 + 6, bot - 10); body.closePath();
        g.setColor(new Color(0x1E3A16)); g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(body); g.setStroke(new BasicStroke(1f));
        g.setPaint(new GradientPaint((float) (cx - bw / 2), 0, new Color(0x7CB45A), (float) (cx + bw / 2), 0, new Color(0x4E8A36))); g.fill(body);
        Art.ln(g, 0x9ACC78, 3f, cx - bw / 2 + 4, top + 30, cx - bw / 2 + 14, bot - 20);
        Art.ln(g, 0x3E7228, 3f, cx + bw / 2 - 18, top + 30, cx + bw / 2 - 24, bot - 20);
        Art.rr(g, 0x1E3A16, cx - bw / 2 - 14, top - 6, bw + 28, 22, 6);                      // rim
        Art.rr(g, 0x6AA44A, cx - bw / 2 - 11, top - 3, bw + 22, 16, 5);
        Art.rra(g, 0x0E1A0A, 255, cx - bw / 2 - 4, top - 1, bw + 8, 8, 3);                  // the dark opening
        // white "throw it in the bin" person icon
        double ix = cx - 6, iy = top + 92;
        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Double(ix + 4, iy - 34, 11, 11));
        g.setStroke(new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(ix + 9, iy - 20, ix + 6, iy + 6)); g.draw(new Line2D.Double(ix + 8, iy - 16, ix - 8, iy - 22));
        g.draw(new Line2D.Double(ix + 6, iy + 6, ix + 2, iy + 24)); g.draw(new Line2D.Double(ix + 6, iy + 6, ix + 14, iy + 24));
        g.setStroke(new BasicStroke(1.6f));
        Path2D can = new Path2D.Double(); can.moveTo(ix - 24, iy - 8); can.lineTo(ix - 6, iy - 8); can.lineTo(ix - 9, iy + 16); can.lineTo(ix - 21, iy + 16); can.closePath(); g.draw(can);
        for (int i = 0; i < 3; i++) g.draw(new Line2D.Double(ix - 20 + i * 5, iy - 4, ix - 19 + i * 4.5, iy + 13));
        g.fill(new Ellipse2D.Double(ix - 13, iy - 19, 5, 5));
        g.setStroke(new BasicStroke(1f));
        // wheel, foot pedal
        Art.ov(g, 0x0E0E12, cx + bw / 2 - 26, bot - 46, 36, 40); Art.ov(g, 0x3A3A44, cx + bw / 2 - 18, bot - 36, 18, 20);
        Art.rr(g, 0x1E3A16, cx - 26, bot - 30, 52, 22, 5); Art.rr(g, 0x6AA44A, cx - 23, bot - 27, 46, 15, 4);
        if (target) { g.setColor(new Color(0xFFFFFF)); g.setStroke(new BasicStroke(4f)); g.draw(new RoundRectangle2D.Double(cx - bw / 2 - 18, top - 10, bw + 36, 30, 10, 10)); g.setStroke(new BasicStroke(1f)); }
    }

    /** Trash pictures. 0-8: from the gutter design sheet. 20-23: rocks. 24-28: other storm debris. */
    private void drawTrash(Graphics2D g, Trash t) {
        AffineTransform o = g.getTransform();
        double lift = t == drag ? 1.12 : 1;
        g.translate(t.x, t.y); g.rotate(t.rot); g.scale(t.scale * lift, t.scale * lift);
        trashPic(g, t.type);
        g.setTransform(o);
    }

    static void trashPic(Graphics2D g, int type) {
        switch (type) {
            case 0: { // tangled hair / steel wool clump
                Art.ov(g, 0x101010, -22, -18, 44, 36);
                g.setColor(new Color(0x3A3A3A)); g.setStroke(new BasicStroke(1.4f));
                for (int i = 0; i < 14; i++) { double a = i * 0.9; g.draw(new Ellipse2D.Double(-20 + Math.cos(a) * 9, -14 + Math.sin(a * 1.3) * 7, 18 + (i % 3) * 4, 12 + (i % 4) * 3)); }
                g.setColor(new Color(0xF4F4F4)); g.setStroke(new BasicStroke(1f));
                for (int i = 0; i < 8; i++) g.draw(new Ellipse2D.Double(-16 + (i * 7) % 26, -12 + (i * 5) % 20, 6, 5));
                break;
            }
            case 1: { // crushed green plastic bottle
                g.setColor(new Color(0x1E5A2A));
                g.fillPolygon(new int[]{-8, 8, 12, 6, 14, 10, -10, -14, -6, -12}, new int[]{-26, -26, -16, -6, 6, 24, 24, 6, -6, -16}, 10);
                g.setColor(new Color(0x7CD08A));
                g.fillPolygon(new int[]{-6, 6, 9, 4, 11, 7, -7, -11, -4, -9}, new int[]{-24, -24, -15, -6, 6, 22, 22, 6, -6, -15}, 10);
                Art.ln(g, 0x3A9A4A, 1.6f, -8, -6, 8, -6); Art.ln(g, 0x3A9A4A, 1.6f, -9, 6, 10, 4);
                Art.ova(g, 0xFFFFFF, 160, -4, -20, 4, 30);
                Art.rr(g, 0x1E5A2A, -8, -34, 16, 10, 3); Art.rr(g, 0xE8F4EC, -6, -33, 12, 7, 2);
                break;
            }
            case 2: { // candy wrapper
                g.setColor(new Color(0x8A2050));
                g.fillPolygon(new int[]{-36, -20, -16, 16, 20, 36, 30, 36, 20, 16, -16, -20, -36, -30}, new int[]{-14, -10, -14, -16, -12, -16, -2, 12, 12, 16, 14, 10, 14, 0}, 14);
                g.setColor(new Color(0xF48AB0));
                g.fillPolygon(new int[]{-33, -19, -15, 15, 19, 33, 28, 33, 19, 15, -15, -19, -33, -28}, new int[]{-12, -8, -12, -14, -10, -13, -2, 10, 10, 13, 12, 8, 11, 0}, 14);
                g.setFont(new Font("SansSerif", Font.BOLD, 11)); g.setColor(new Color(0x8A2050)); g.drawString("candy", -15f, 4f);
                break;
            }
            case 3: { // fish bone
                Art.ln(g, 0x2A2A30, 4.5f, -18, 0, 26, 0); Art.ln(g, 0xF4F4F4, 2.6f, -18, 0, 26, 0);
                for (int i = 0; i < 5; i++) { double x0 = -10 + i * 7; Art.ln(g, 0x2A2A30, 3.4f, x0, -9 + i, x0, 9 - i); Art.ln(g, 0xF4F4F4, 1.6f, x0, -9 + i, x0, 9 - i); }
                g.setColor(new Color(0x2A2A30)); g.fillPolygon(new int[]{24, 36, 36}, new int[]{0, -9, 9}, 3);
                g.setColor(new Color(0xD8DCE4)); g.fillPolygon(new int[]{26, 34, 34}, new int[]{0, -6, 6}, 3);
                Art.ov(g, 0x2A2A30, -34, -12, 22, 24); Art.ov(g, 0xC8CCD4, -32, -10, 18, 20);
                Art.ln(g, 0x2A2A30, 1.6f, -27, -5, -23, -1); Art.ln(g, 0x2A2A30, 1.6f, -23, -5, -27, -1);
                break;
            }
            case 4: rock(g, 0, 0.55); break; // small rock
            case 5: { // dirty red rag
                g.setColor(new Color(0x4A1210));
                g.fillPolygon(new int[]{-32, 6, 34, 30, 36, 8, -26, -34}, new int[]{-18, -26, -14, 2, 22, 26, 20, 0}, 8);
                g.setColor(new Color(0xB04A3A));
                g.fillPolygon(new int[]{-29, 6, 31, 27, 32, 8, -24, -31}, new int[]{-16, -23, -12, 2, 19, 23, 17, 0}, 8);
                for (int i = 0; i < 3; i++) Art.ln(g, 0x7A2418, 2f, -18 + i * 14, -14 + i * 2, -10 + i * 14, 18);
                Art.ln(g, 0xD06A58, 1.6f, -22, -8, 20, -12);
                break;
            }
            case 6: { // crumpled paper
                g.setColor(new Color(0x3A3A3A));
                g.fillPolygon(new int[]{-30, -10, -4, 14, 30, 22, 28, 6, -8, -26}, new int[]{-6, -18, -8, -16, -10, 2, 12, 10, 18, 8}, 10);
                g.setColor(new Color(0xF4F4F0));
                g.fillPolygon(new int[]{-27, -10, -5, 13, 27, 20, 25, 6, -7, -23}, new int[]{-5, -15, -6, -13, -8, 2, 10, 8, 15, 7}, 10);
                Art.ln(g, 0xB8B8B4, 1.4f, -10, -15, -6, 8); Art.ln(g, 0xB8B8B4, 1.4f, 6, -10, 12, 8);
                break;
            }
            case 7: { // two leaves
                leaf(g, -10, -4, -0.5, 1); leaf(g, 12, 8, 0.6, 0.8); break;
            }
            case 8: { // twig
                Art.ln(g, 0x3A1A0A, 6f, -30, 18, 26, -16); Art.ln(g, 0xC0602A, 3.4f, -30, 18, 26, -16);
                Art.ln(g, 0x3A1A0A, 4.5f, 0, 0, 10, 18); Art.ln(g, 0xC0602A, 2.4f, 0, 0, 10, 18);
                Art.ln(g, 0x3A1A0A, 4f, 14, -9, 30, -6); Art.ln(g, 0xC0602A, 2f, 14, -9, 30, -6);
                Art.ln(g, 0x3A1A0A, 3.6f, -14, 9, -26, -4); Art.ln(g, 0xC0602A, 1.8f, -14, 9, -26, -4);
                break;
            }
            case 9: { // plastic cup with straw
                g.setColor(new Color(0x22242C)); g.fillPolygon(new int[]{-16, 16, 11, -11}, new int[]{-20, -20, 22, 22}, 4);
                g.setColor(new Color(0xE8F0F8)); g.fillPolygon(new int[]{-14, 14, 9, -9}, new int[]{-18, -18, 20, 20}, 4);
                Art.rr(g, 0xE04A4A, -14, -8, 28, 8, 0); Art.ln(g, 0x22242C, 4f, 4, -18, 12, -34); Art.ln(g, 0x58B8F0, 2.4f, 4, -18, 12, -34);
                break;
            }
            case 10: { // banana peel
                Art.ln(g, 0x3A2A0A, 9f, -4, 4, -26, -14); Art.ln(g, 0xF0D040, 6f, -4, 4, -26, -14);
                Art.ln(g, 0x3A2A0A, 9f, 0, 4, 24, -12); Art.ln(g, 0xF0D040, 6f, 0, 4, 24, -12);
                Art.ln(g, 0x3A2A0A, 9f, -2, 6, 4, 26); Art.ln(g, 0xF0D040, 6f, -2, 6, 4, 26);
                Art.ov(g, 0x3A2A0A, -8, -2, 16, 14); Art.ov(g, 0xE0C030, -6, 0, 12, 10); Art.ov(g, 0x6A4A1A, -3, -6, 6, 6);
                break;
            }
            case 11: { // empty snack bag
                g.setColor(new Color(0x22242C)); g.fillPolygon(new int[]{-28, 26, 30, 24, 28, -26, -30, -24}, new int[]{-20, -22, -12, 0, 20, 22, 10, 0}, 8);
                g.setColor(new Color(0xF08A20)); g.fillPolygon(new int[]{-25, 24, 27, 21, 25, -23, -27, -21}, new int[]{-17, -19, -11, 0, 17, 19, 9, 0}, 8);
                g.setFont(new Font("SansSerif", Font.BOLD, 11)); g.setColor(Color.WHITE); g.drawString("CHIPS", -18f, 4f);
                break;
            }
            case 29: { // broken clay flower pot
                g.setColor(new Color(0x3A1A0A)); g.fillPolygon(new int[]{-24, 2, 8, -4, 4, -18}, new int[]{-14, -18, -2, 2, 18, 16}, 6);
                g.setColor(new Color(0xD06A3A)); g.fillPolygon(new int[]{-21, 1, 5, -5, 2, -16}, new int[]{-12, -15, -2, 2, 15, 13}, 6);
                g.setColor(new Color(0x3A1A0A)); g.fillPolygon(new int[]{10, 30, 26, 12}, new int[]{-6, -2, 16, 12}, 4);
                g.setColor(new Color(0xD06A3A)); g.fillPolygon(new int[]{12, 27, 24, 14}, new int[]{-4, -1, 13, 10}, 4);
                Art.ova(g, 0x5A3A1A, 230, -10, 14, 30, 10);
                break;
            }
            case 30: { // loose wooden plank with nails
                Random grain = new Random(5);
                AffineTransform o = g.getTransform(); g.rotate(-0.3);
                NailGame.plank(g, -40, -10, 80, 20, grain);
                Art.ln(g, 0x6A707A, 2f, -30, -10, -30, -18); Art.ln(g, 0x6A707A, 2f, 28, -10, 28, -17);
                g.setTransform(o);
                break;
            }
            case 20: rock(g, 1, 0.85); break; // rocks (from the rock sheet)
            case 21: rock(g, 2, 0.8); break;
            case 22: rock(g, 3, 0.75); break;
            case 23: rock(g, 4, 0.7); break;
            case 24: { // broken branch with leaves
                Art.ln(g, 0x3A1A0A, 9f, -36, 14, 32, -10); Art.ln(g, 0x8A5A2E, 5.5f, -36, 14, 32, -10);
                Art.ln(g, 0x3A1A0A, 5f, 4, 0, 18, 16); Art.ln(g, 0x8A5A2E, 2.6f, 4, 0, 18, 16);
                Art.ov(g, 0x3A1A0A, -40, 9, 9, 10); Art.ov(g, 0xF0D8A0, -39, 10, 7, 8);
                leaf(g, 30, -14, -0.4, 0.8); leaf(g, 20, 20, 0.9, 0.7);
                break;
            }
            case 25: { // broken roof tile
                g.setColor(new Color(0x4A1A10)); g.fillPolygon(new int[]{-30, 26, 32, 8, 14, -2, -26}, new int[]{-16, -20, 4, 18, 8, 20, 14}, 7);
                g.setColor(new Color(0xC8583A)); g.fillPolygon(new int[]{-27, 24, 29, 8, 13, -2, -24}, new int[]{-14, -17, 3, 15, 6, 17, 12}, 7);
                Art.ln(g, 0xE8806A, 2f, -22, -9, 22, -12); Art.ln(g, 0x8A3420, 1.6f, -18, 2, 18, 0);
                break;
            }
            case 26: { // dented tin can
                Art.rr(g, 0x2A2A30, -16, -21, 32, 42, 5);
                g.setPaint(new GradientPaint(-14, 0, new Color(0xE8ECF0), 14, 0, new Color(0x8A909A)));
                g.fill(new RoundRectangle2D.Double(-14, -19, 28, 38, 4, 4));
                Art.rr(g, 0xE05A48, -14, -8, 28, 16, 0);
                g.setColor(new Color(0x2A2A30)); g.fillPolygon(new int[]{14, 6, 14}, new int[]{-4, 2, 8}, 3);
                Art.ov(g, 0x2A2A30, -15, -24, 30, 9); Art.ov(g, 0xC8CCD4, -13, -23, 26, 6);
                break;
            }
            case 27: { // torn plastic bag
                g.setColor(new Color(0x7A808A));
                g.fillPolygon(new int[]{-28, -18, -12, -4, 4, 12, 18, 30, 24, 30, 6, -10, -30, -24}, new int[]{-6, -26, -12, -22, -22, -12, -26, -6, 8, 22, 18, 24, 18, 6}, 14);
                g.setColor(new Color(0xE8ECF0));
                g.fillPolygon(new int[]{-25, -18, -12, -3, 3, 12, 18, 27, 21, 26, 6, -10, -26, -21}, new int[]{-5, -22, -10, -19, -19, -10, -22, -5, 8, 19, 15, 21, 16, 6}, 14);
                Art.ln(g, 0xB8BCC4, 1.4f, -12, -4, -6, 16); Art.ln(g, 0xB8BCC4, 1.4f, 8, -6, 4, 14);
                break;
            }
            default: { // flattened soda can
                g.setColor(new Color(0x2A2A30)); g.fillPolygon(new int[]{-24, 20, 26, 22, 26, -20, -26, -22}, new int[]{-14, -16, -8, 0, 12, 14, 6, -2}, 8);
                g.setColor(new Color(0x3A86D8)); g.fillPolygon(new int[]{-22, 19, 23, 19, 23, -19, -23, -19}, new int[]{-12, -13, -7, 0, 10, 12, 5, -2}, 8);
                Art.ln(g, 0xD8DCE4, 3f, -18, -2, 18, -3); Art.ln(g, 0x1E5AA0, 1.4f, -8, -10, -4, 10);
            }
        }
    }

    private static void leaf(Graphics2D g, double x, double y, double a, double s) {
        AffineTransform o = g.getTransform(); g.translate(x, y); g.rotate(a); g.scale(s, s);
        Path2D p = new Path2D.Double(); p.moveTo(-18, 0); p.quadTo(-4, -16, 18, 0); p.quadTo(-4, 16, -18, 0); p.closePath();
        g.setColor(new Color(0x1E3A16)); g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(p); g.setStroke(new BasicStroke(1f));
        g.setColor(new Color(0x5EB84A)); g.fill(p);
        Art.ln(g, 0x2E7A2A, 1.6f, -16, 0, 16, 0); Art.ln(g, 0x9AD870, 1.4f, -8, -4, 6, -5);
        g.setTransform(o);
    }

    /** Gray cartoon rocks with flat facets, light highlights and a dark outline (like the rock sheet). */
    static void rock(Graphics2D g, int shape, double s) {
        double[][][] shapes = {
                {{-28, 8}, {-22, -14}, {-4, -22}, {18, -16}, {28, 2}, {20, 18}, {-14, 20}},                 // small round stone
                {{-46, 14}, {-40, -20}, {-14, -34}, {22, -32}, {44, -18}, {48, 10}, {30, 30}, {-26, 30}},     // big flat boulder
                {{-38, 30}, {-32, -4}, {-14, -38}, {8, -40}, {26, -14}, {38, 22}, {24, 34}},                 // tall pointed rock
                {{-34, -10}, {-6, -40}, {28, -24}, {38, 6}, {18, 38}, {-24, 30}},                            // blocky square rock
                {{-40, 22}, {-26, -8}, {-4, -26}, {20, -24}, {40, 4}, {30, 26}, {-6, 32}}};                   // wedge
        double[][] p = shapes[shape];
        int n = p.length;
        int[] xs = new int[n], ys = new int[n], xi = new int[n], yi = new int[n];
        for (int i = 0; i < n; i++) {
            xs[i] = (int) Math.round(p[i][0] * s * 1.08); ys[i] = (int) Math.round(p[i][1] * s * 1.08);
            xi[i] = (int) Math.round(p[i][0] * s); yi[i] = (int) Math.round(p[i][1] * s);
        }
        Art.ova(g, 0x000000, 50, -40 * s, 18 * s, 80 * s, 22 * s);
        g.setColor(new Color(0x1A1A1A)); g.fillPolygon(xs, ys, n);
        g.setColor(new Color(0x9A9A9A)); g.fillPolygon(xi, yi, n);
        // darker shaded side (bottom-right half)
        int[] dx = new int[n / 2 + 2], dy = new int[n / 2 + 2]; int m = 0;
        dx[m] = 0; dy[m++] = 0;
        for (int i = n / 2 - 1; i < n && m < dx.length; i++) { dx[m] = xi[i] * 9 / 10; dy[m++] = yi[i] * 9 / 10; }
        g.setColor(new Color(0x727272)); g.fillPolygon(dx, dy, m);
        // light facet streaks
        Art.ln(g, 0xC8C8C8, (float) (5 * s), -20 * s, -10 * s, 6 * s, -20 * s);
        Art.ln(g, 0xC8C8C8, (float) (3.4 * s), -26 * s, 4 * s, -14 * s, 16 * s);
        Art.ln(g, 0x5A5A5A, (float) (2.4 * s), -2 * s, -14 * s, 4 * s, 18 * s);
        Art.ln(g, 0x5A5A5A, (float) (2 * s), 10 * s, -6 * s, 24 * s, 8 * s);
    }

    private void drawTimer(Graphics2D g) {
        double frac = Math.max(0, timeLeft / TIME);
        boolean low = timeLeft <= 2;
        double bx = W / 2.0 - 150, by = 76, bw = 300, bh = 16;
        g.setColor(Color.WHITE); g.fill(new RoundRectangle2D.Double(bx - 3, by - 3, bw + 6, bh + 6, 12, 12));
        Art.rr(g, 0x4A5058, bx, by, bw, bh, 10);
        if (frac > 0.003) Art.rr(g, low ? 0xE84040 : 0x3CC060, bx, by, Math.max(10, bw * frac), bh, 10);
        octext(g, String.format("%.1f s", Math.max(0, timeLeft)), bx + bw + 40, by + 15, 16, low ? 0xFF8080 : 0xFFFFFF);
    }
}

/* =====================================================================================
 * SANDBAG BARRIER (Build a sandbag barrier) - stacked like falling blocks
 *   Sandbag pieces fall in front of the door. Move them left/right, turn them and drop them.
 *   Fill the dashed GOAL rows completely. A gap that gets covered up = water leaks = start again.
 *   Stacking too high (to the top) = the pile falls over = start again.
 *   Keys: arrows / A D move, W / up turn, S / down move down, SPACE drop. Or use the buttons.
 * ===================================================================================== */
final class SandbagGame extends MiniGame {
    private static final double TIME = 20.0;                        // seconds
    private static final int COLS = 8, ROWS = 8, GOAL = 3;          // field size; the bottom GOAL rows must be full
    private static final double CS = 40;                            // one cell (pixels)
    private static final double GX = W / 2.0 - COLS * CS / 2, GY = 104;   // field top-left
    private static final int FALL = 34;                             // steps between drops (~0.55 s)
    /** Piece shapes as {col,row} cells. Only shapes that can make a flat wall (no S/Z). */
    private static final int[][][] SHAPES = {
            {{0, 0}, {1, 0}},                               // 2 bag
            {{0, 0}, {1, 0}, {2, 0}},                       // 3 bag
            {{0, 0}, {1, 0}, {2, 0}, {3, 0}},               // long 4
            {{0, 0}, {1, 0}, {0, 1}, {1, 1}},               // square
            {{0, 0}, {0, 1}, {1, 1}},                       // small L
            {{0, 0}, {0, 1}, {1, 1}, {2, 1}},               // L
            {{2, 0}, {0, 1}, {1, 1}, {2, 1}},               // J
            {{1, 0}, {0, 1}, {1, 1}, {2, 1}},               // T
    };
    private static final int[] TONES = {0xE6D6A4, 0xDCC88E, 0xEADCB0, 0xD4C080, 0xE0CC98, 0xD8C690, 0xE4D2A0, 0xDAC488};

    private final int[][] cell = new int[COLS][ROWS];               // 0 empty, else tone index + 1
    private int[][] piece;                                           // current piece cells (relative)
    private int pType, pc, pr, nextType, fallT = 0, waveT = 0, shake = 0;
    private final Rectangle bLeft = new Rectangle(GX_I - 190, 300, 70, 70), bRight = new Rectangle(GX_I - 110, 300, 70, 70);
    private final Rectangle bTurn = new Rectangle(GX_I + COLS * 40 + 40, 300, 70, 70), bDrop = new Rectangle(GX_I + COLS * 40 + 120, 300, 70, 70);
    private static final int GX_I = (int) GX;

    SandbagGame(String task) { super(task); reset(); timerStart(TIME, 45); }

    private void reset() {
        for (int[] c : cell) java.util.Arrays.fill(c, 0);
        nextType = RNG.nextInt(SHAPES.length);
        spawn();
    }
    private void spawn() {
        pType = nextType; nextType = RNG.nextInt(SHAPES.length);
        piece = new int[SHAPES[pType].length][];
        for (int i = 0; i < piece.length; i++) piece[i] = SHAPES[pType][i].clone();
        int w = 0; for (int[] c : piece) w = Math.max(w, c[0] + 1);
        pc = (COLS - w) / 2; pr = 0; fallT = 0;
        if (!fits(piece, pc, pr)) fail(Lang.tr("Too high! The pile fell over. Start again."));
    }
    private boolean fits(int[][] p, int c0, int r0) {
        for (int[] c : p) {
            int x = c0 + c[0], y = r0 + c[1];
            if (x < 0 || x >= COLS || y >= ROWS) return false;
            if (y >= 0 && cell[x][y] != 0) return false;
        }
        return true;
    }
    private void move(int dc) { if (fits(piece, pc + dc, pr)) pc += dc; }
    private boolean down() {
        if (fits(piece, pc, pr + 1)) { pr++; return true; }
        land(); return false;
    }
    private void turn() {
        if (pType == 3) return;                                       // the square looks the same
        int[][] r = new int[piece.length][];
        int maxR = 0; for (int[] c : piece) maxR = Math.max(maxR, c[1]);
        for (int i = 0; i < piece.length; i++) r[i] = new int[]{maxR - piece[i][1], piece[i][0]};   // turn 90 degrees clockwise
        for (int kick : new int[]{0, -1, 1, -2, 2}) if (fits(r, pc + kick, pr)) { piece = r; pc += kick; return; }
    }
    private void land() {
        for (int[] c : piece) { int y = pr + c[1]; if (y >= 0) cell[pc + c[0]][y] = pType + 1; }
        shake = 6;
        // a covered gap inside the barrier rows lets the water through
        for (int x = 0; x < COLS; x++) for (int y = ROWS - GOAL; y < ROWS; y++) if (cell[x][y] == 0)
            for (int yy = 0; yy < y; yy++) if (cell[x][yy] != 0) { fail(Lang.tr("There's a gap! Water will leak through. Start again.")); return; }
        boolean full = true;
        for (int x = 0; x < COLS; x++) for (int y = ROWS - GOAL; y < ROWS; y++) if (cell[x][y] == 0) full = false;
        if (full) { piece = null; win(); return; }
        for (int x = 0; x < COLS; x++) if (cell[x][0] != 0) { fail(Lang.tr("Too high! The pile fell over. Start again.")); return; }
        spawn();
    }
    private void fail(String msg) { banner(msg, 0xFF8A7A, 80); reset(); timerStart(TIME, 60); }

    @Override protected String title() { return Lang.tr(task); }
    @Override protected String hint() { return Lang.tr("Stack the sandbags. Fill the dashed rows with no gaps!"); }
    @Override boolean wantsHand() { return in(bLeft, mx, my) || in(bRight, mx, my) || in(bTurn, mx, my) || in(bDrop, mx, my); }
    private static boolean in(Rectangle r, double x, double y) { return r.contains((int) x, (int) y); }

    @Override protected void step() {
        waveT++;
        if (shake > 0) shake--;
        if (piece == null || won()) return;
        if (timerStep()) { banner(Lang.tr("Too slow! Try again."), 0xFF8A7A, 70); reset(); timerStart(TIME, 60); return; }
        if (timerReady()) return;
        if (++fallT >= FALL) { fallT = 0; down(); }
    }

    @Override void key(int k) {
        if (piece == null || timerReady() || won()) return;
        if (k == KeyEvent.VK_LEFT || k == KeyEvent.VK_A) move(-1);
        else if (k == KeyEvent.VK_RIGHT || k == KeyEvent.VK_D) move(1);
        else if (k == KeyEvent.VK_UP || k == KeyEvent.VK_W) turn();
        else if (k == KeyEvent.VK_DOWN || k == KeyEvent.VK_S) { if (down()) fallT = 0; }
        else if (k == KeyEvent.VK_SPACE || k == KeyEvent.VK_ENTER) hardDrop();
    }
    private void hardDrop() { while (piece != null && down()) { } }

    @Override protected void onPress(double x, double y) {
        if (piece == null || timerReady() || won()) return;
        if (in(bLeft, x, y)) move(-1);
        else if (in(bRight, x, y)) move(1);
        else if (in(bTurn, x, y)) turn();
        else if (in(bDrop, x, y)) hardDrop();
        else if (x >= GX && x < GX + COLS * CS && y >= GY && y < GY + ROWS * CS) {   // tap the field: left / right of the piece, or on it to turn
            int c = (int) ((x - GX) / CS), minC = 99, maxC = -1;
            for (int[] q : piece) { minC = Math.min(minC, pc + q[0]); maxC = Math.max(maxC, pc + q[0]); }
            if (c < minC) move(-1); else if (c > maxC) move(1); else turn();
        }
    }

    // ---------------- drawing ----------------
    /** Sandbag colours, one per piece shape: soft, friendly tones. */
    private static final int[] BAG_COL = {0xD9AE6A, 0x86B86A, 0x5DA6E0, 0xE5805F, 0xF0C24E, 0xA884CF, 0x4DB6A8, 0xEE8FAE};

    private static Image house;                                       // the house and walkway never change: drawn once (smooth)
    private static final Image[] BAG_IMG = new Image[BAG_COL.length], BAG_SMALL = new Image[BAG_COL.length];

    /** The front of the house and the brick walkway (drawn once into a picture). */
    private static void paintHouse(Graphics2D g) {
        double fy = GY + ROWS * CS;                                       // ground line
        // ---- the front of the house ----
        g.setPaint(new GradientPaint(0, 0, new Color(0xF4E6CC), 0, (float) fy, new Color(0xE6D2B2))); g.fill(new Rectangle2D.Double(0, 0, W, fy));
        for (double y = 18; y < fy; y += 24) { Art.ln(g, 0xD6BE98, 2f, 0, y, W, y); Art.ln(g, 0xFBF2E0, 1f, 0, y + 2, W, y + 2); }   // siding boards
        Art.rr(g, 0x7A4E36, 0, 0, W, 16, 0); Art.rr(g, 0x5A3624, 0, 14, W, 5, 0);                       // eave
        for (int k = 0; k < 2; k++) window(g, k == 0 ? 14 : W - 154, 112);
        double dx = W / 2.0 - 84, dy = GY + 36, dw = 168, dh = fy - dy;   // the front door behind the barrier
        Art.rr(g, 0x4A2E1C, dx - 18, dy - 18, dw + 36, dh + 18, 6); Art.rr(g, 0xF4ECDC, dx - 12, dy - 12, dw + 24, dh + 12, 4);
        g.setPaint(new GradientPaint((float) dx, 0, new Color(0x3E7A8E), (float) (dx + dw), 0, new Color(0x2C5E70))); g.fill(new Rectangle2D.Double(dx, dy, dw, dh));
        for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) { Art.rr(g, 0x24505F, dx + 18 + i * 74, dy + 18 + j * 110, 58, 92, 6); Art.rr(g, 0x4A8A9E, dx + 22 + i * 74, dy + 22 + j * 110, 50, 84, 5); }
        Art.ov(g, 0x8A6A20, dx + dw - 26, dy + dh / 2 - 7, 16, 16); Art.ov(g, 0xF0C850, dx + dw - 24, dy + dh / 2 - 5, 12, 12);
        Art.rr(g, 0xF0C850, dx + dw / 2 - 16, dy - 34, 32, 18, 4); ctext(g, "7", dx + dw / 2, dy - 20, 13, true, 0x4A2E1C);
        pottedPlant(g, dx - 62, fy - 64); pottedPlant(g, dx + dw + 22, fy - 64);
        // ---- ground: brick walkway, then the flood water creeping in ----
        g.setColor(new Color(0xB86A50)); g.fillRect(0, (int) fy, W, H - (int) fy);
        for (int r = 0; r < 4; r++) for (int i = -1; i < 22; i++) {
            double bx = i * 52 + (r % 2) * 26, by = fy + r * 18;
            Art.rr(g, (i + r) % 3 == 0 ? 0xC8785A : 0xBE7056, bx + 1, by + 1, 50, 16, 3);
        }
    }

    @Override protected void drawScene(Graphics2D g) {
        double fy = GY + ROWS * CS;
        if (house == null) house = bake(W, H, 2, SandbagGame::paintHouse);
        if (house != null) g.drawImage(house, 0, 0, W, H, null); else paintHouse(g);
        g.setColor(new Color(0x3C86D2)); g.setGlobalAlpha(0.72);
        Path2D water = new Path2D.Double(); water.moveTo(0, H);
        for (int x = 0; x <= W; x += 16) water.lineTo(x, H - 30 + Math.sin(x * 0.04 + waveT * 0.08) * 5);
        water.lineTo(W, H); water.closePath(); g.fill(water); g.setGlobalAlpha(1);
        for (int x = 0; x < W; x += 60) Art.ln(g, 0xDCF0FF, 2f, x + (waveT * 0.6) % 60, H - 30 + Math.sin(x * 0.04 + waveT * 0.08) * 5, x + 26 + (waveT * 0.6) % 60, H - 30 + Math.sin(x * 0.04 + waveT * 0.08) * 5);
        for (int i = 0; i < 26; i++) {                                                   // rain
            double rx = (i * 97 + waveT * 7) % (W + 40) - 20, ry = (i * 53 + waveT * 11) % (H + 40) - 20;
            Art.ln(g, 0xB8D4EC, 1.4f, rx, ry, rx - 5, ry + 14);
        }

        double sx = shake > 0 ? Math.sin(shake * 2.2) * 2 : 0;
        // ---- the field: frosted panel, a soft grid, the rows to fill and the "too high" line ----
        Art.rra(g, 0x000000, 50, GX - 2, GY + 2, COLS * CS + 8, ROWS * CS + 4, 14);
        Art.rra(g, 0xFFFFFF, 95, GX - 6, GY - 6, COLS * CS + 12, ROWS * CS + 8, 14);
        g.setColor(new Color(255, 255, 255, 120)); g.setStroke(new BasicStroke(1f));
        for (int x = 1; x < COLS; x++) g.draw(new Line2D.Double(GX + x * CS, GY, GX + x * CS, GY + ROWS * CS));
        for (int y = 1; y < ROWS; y++) g.draw(new Line2D.Double(GX, GY + y * CS, GX + COLS * CS, GY + y * CS));
        Art.rra(g, 0x5AB8E8, 70, GX - 2, GY + (ROWS - GOAL) * CS - 2, COLS * CS + 4, GOAL * CS + 2, 10);   // the rows to fill
        g.setColor(new Color(0x2A88C8));
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f, new float[]{2f, 6f}, 0f));
        for (int x = 0; x < COLS; x++) for (int y = ROWS - GOAL; y < ROWS; y++)
            if (cell[x][y] == 0) g.draw(new RoundRectangle2D.Double(GX + x * CS + 5, GY + y * CS + 5, CS - 10, CS - 10, 10, 10));
        g.setStroke(new BasicStroke(1f));
        String fl = Lang.tr("Fill these rows");
        g.setFont(new Font("SansSerif", Font.BOLD, 12)); double fw = g.getFontMetrics().stringWidth(fl) + 20, ly = GY + (ROWS - GOAL) * CS;
        Art.rr(g, 0x2A88C8, GX + COLS * CS / 2.0 - fw / 2, ly - 11, fw, 20, 10);
        ctext(g, fl, GX + COLS * CS / 2.0, ly + 4, 12, true, 0xFFFFFF);
        g.setColor(new Color(0xE04848)); g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f, new float[]{10f, 7f}, 0f));
        g.draw(new Line2D.Double(GX - 6, GY + CS, GX + COLS * CS + 6, GY + CS)); g.setStroke(new BasicStroke(1f));   // too-high line
        Art.rr(g, 0xE04848, GX + COLS * CS + 8, GY + CS - 11, 22, 22, 11); ctext(g, "!", GX + COLS * CS + 19, GY + CS + 6, 15, true, 0xFFFFFF);
        // ---- bags ----
        for (int y = 0; y < ROWS; y++) for (int x = 0; x < COLS; x++) if (cell[x][y] != 0) bag(g, GX + x * CS + sx, GY + y * CS, cell[x][y] - 1);
        if (piece != null) {
            int gr = pr; while (fits(piece, pc, gr + 1)) gr++;                       // ghost: where it will land
            g.setColor(new Color(BAG_COL[pType])); g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f, new float[]{6f, 5f}, 0f));
            for (int[] c : piece) if (gr + c[1] >= 0) {
                Art.rra(g, BAG_COL[pType], 60, GX + (pc + c[0]) * CS + 3, GY + (gr + c[1]) * CS + 3, CS - 6, CS - 6, 12);
                g.draw(new RoundRectangle2D.Double(GX + (pc + c[0]) * CS + 3, GY + (gr + c[1]) * CS + 3, CS - 6, CS - 6, 12, 12));
            }
            g.setStroke(new BasicStroke(1f));
            for (int[] c : piece) if (pr + c[1] >= 0) bag(g, GX + (pc + c[0]) * CS, GY + (pr + c[1]) * CS, pType);
        }
        // ---- next piece ----
        double nx = GX + COLS * CS + 40, ny = GY;
        Art.rra(g, 0x000000, 50, nx + 3, ny + 5, 150, 134, 16);
        Art.rr(g, 0xFFFFFF, nx, ny, 150, 134, 16); Art.rr(g, 0x34495E, nx, ny, 150, 30, 16); Art.rr(g, 0x34495E, nx, ny + 14, 150, 16, 0);
        ctext(g, Lang.tr("NEXT"), nx + 75, ny + 21, 15, true, 0xFFFFFF);
        int w = 0, h = 0; for (int[] c : SHAPES[nextType]) { w = Math.max(w, c[0] + 1); h = Math.max(h, c[1] + 1); }
        for (int[] c : SHAPES[nextType]) bagAt(g, nx + 75 - w * 14 + c[0] * 28, ny + 84 - h * 14 + c[1] * 28, 28, nextType);
        // ---- buttons ----
        button(g, bLeft, "◀", "Left"); button(g, bRight, "▶", "Right"); button(g, bTurn, "⟳", "Turn"); button(g, bDrop, "▼", "Drop");
        String keys = Lang.tr("Arrows / A D = move, W = turn, S = down, SPACE = drop");
        g.setFont(new Font("SansSerif", Font.BOLD, 13)); double kw = g.getFontMetrics().stringWidth(keys) + 28;
        Art.rra(g, 0x1A2030, 170, W / 2.0 - kw / 2, H - 27, kw, 22, 11);
        ctext(g, keys, W / 2.0, H - 11, 13, true, 0xFFFFFF);
        timerDraw(g);
    }

    private void button(Graphics2D g, Rectangle r, String s, String label) {
        boolean hov = in(r, mx, my);
        Art.rra(g, 0x000000, 70, r.x + 2, r.y + 6, r.width, r.height, 18);
        Art.rr(g, 0x1E4F86, r.x, r.y, r.width, r.height, 18);
        g.setPaint(new GradientPaint(0, r.y, new Color(hov ? 0x6AB4F4 : 0x58A6EC), 0, r.y + r.height, new Color(hov ? 0x3A86D8 : 0x2E74C4)));
        g.fill(new RoundRectangle2D.Double(r.x + 3, r.y + 3, r.width - 6, r.height - 8, 15, 15));
        Art.rra(g, 0xFFFFFF, 70, r.x + 9, r.y + 6, r.width - 18, 10, 5);
        ctext(g, s, r.x + r.width / 2.0 + 1, r.y + r.height / 2.0 + 11, 30, true, 0x16385E);
        ctext(g, s, r.x + r.width / 2.0, r.y + r.height / 2.0 + 9, 30, true, 0xFFFFFF);
        ctext(g, Lang.tr(label), r.x + r.width / 2.0, r.y + r.height + 18, 12, true, 0x34495E);
    }
    private static void window(Graphics2D g, double x, double y) {
        Art.rr(g, 0x4A2E1C, x - 6, y - 6, 152, 132, 6);
        Art.rr(g, 0xF4ECDC, x, y, 140, 120, 4);
        g.setPaint(new GradientPaint(0, (float) y, new Color(0x8FB8D8), 0, (float) (y + 120), new Color(0x5A7A98))); g.fill(new Rectangle2D.Double(x + 8, y + 8, 124, 104));
        Art.rr(g, 0xF4ECDC, x + 67, y + 8, 6, 104, 0); Art.rr(g, 0xF4ECDC, x + 8, y + 57, 124, 6, 0);
        Art.ova(g, 0xFFFFFF, 60, x + 16, y + 14, 40, 14);
        g.setColor(new Color(0xE88AA0)); g.fillPolygon(new int[]{(int) x + 8, (int) x + 40, (int) x + 8}, new int[]{(int) y + 8, (int) y + 8, (int) y + 70}, 3);   // curtains
        g.fillPolygon(new int[]{(int) x + 132, (int) x + 100, (int) x + 132}, new int[]{(int) y + 8, (int) y + 8, (int) y + 70}, 3);
        Art.rr(g, 0x7A4E36, x - 10, y + 120, 160, 10, 3);                                           // sill
        for (int i = 0; i < 5; i++) Art.ov(g, i % 2 == 0 ? 0xE85A6A : 0xF4C040, x + 4 + i * 28, y + 108, 16, 14);   // flower box
        Art.rr(g, 0x8A5A3A, x - 2, y + 116, 144, 14, 3);
    }
    private static void pottedPlant(Graphics2D g, double x, double y) {
        Art.ov(g, 0x2F7A38, x + 2, y - 4, 26, 26); Art.ov(g, 0x3E9446, x + 14, y - 12, 26, 26); Art.ov(g, 0x58B058, x + 8, y - 20, 22, 22);
        g.setColor(new Color(0x8A4A2A)); g.fillPolygon(new int[]{(int) x, (int) x + 40, (int) x + 34, (int) x + 6}, new int[]{(int) y + 18, (int) y + 18, (int) y + 64, (int) y + 64}, 4);
        g.setColor(new Color(0xC8704A)); g.fillPolygon(new int[]{(int) x + 3, (int) x + 37, (int) x + 32, (int) x + 8}, new int[]{(int) y + 20, (int) y + 20, (int) y + 62, (int) y + 62}, 4);
        Art.rr(g, 0xA85A38, x - 2, y + 16, 44, 8, 3);
    }
    private static void bag(Graphics2D g, double x, double y, int tone) { bagAt(g, x + 1, y + 1, CS - 2, tone); }
    private static void bagAt(Graphics2D g, double x, double y, double size, int tone) {
        int t = tone % BAG_COL.length;
        Image[] cache = size > 30 ? BAG_IMG : BAG_SMALL;
        if (cache[t] == null) { final double sz = size; cache[t] = bake(sz + 8, sz + 8, 2, gg -> sandbag(gg, 4, 4, sz, sz, BAG_COL[t])); }
        if (cache[t] != null) g.drawImage(cache[t], (int) Math.round(x - 4), (int) Math.round(y - 4), (int) Math.round(size + 8), (int) Math.round(size + 8), null);
        else sandbag(g, x, y, size, size, BAG_COL[t]);
    }

    /** One burlap sandbag filling the box (x, y, w, h). */
    static void sandbag(Graphics2D g, double x, double y, double w, double h) { sandbag(g, x, y, w, h, 0xD9AE6A); }

    /** A plump coloured sandbag: soft pillow shape, woven texture, stitched seam and a tied neck. */
    static void sandbag(Graphics2D g, double x, double y, double w, double h, int col) {
        double in = Math.max(1.5, w * 0.05);
        Path2D p = new Path2D.Double();                                           // pillow: sides bulge out a little
        double cx0 = x + in + w * 0.05, cx1 = x + w - in - w * 0.07, cy0 = y + in + h * 0.04, cy1 = y + h - in - h * 0.02;
        p.moveTo(cx0, cy0);
        p.quadTo(x + w / 2, y - h * 0.03, cx1, cy0);
        p.quadTo(x + w + w * 0.03, y + h / 2, cx1, cy1);
        p.quadTo(x + w / 2, y + h + h * 0.03, cx0, cy1);
        p.quadTo(x - w * 0.03, y + h / 2, cx0, cy0);
        p.closePath();
        AffineTransform o = g.getTransform();
        g.translate(1.5, 3); g.setColor(new Color(0, 0, 0, 55)); g.fill(p); g.setTransform(o);          // soft shadow
        g.setPaint(new GradientPaint(0, (float) y, new Color(Art.shade(col, 1.18)), 0, (float) (y + h), new Color(Art.shade(col, 0.8)))); g.fill(p);
        Shape oc = g.getClip(); g.clip(p);
        g.setColor(new Color(255, 255, 255, 40)); g.setStroke(new BasicStroke(1f));
        for (double d = -h; d < w; d += Math.max(4, w / 7)) g.draw(new Line2D.Double(x + d, y, x + d + h, y + h));   // woven texture
        g.setColor(new Color(0, 0, 0, 25));
        for (double d = 0; d < w + h; d += Math.max(4, w / 7)) g.draw(new Line2D.Double(x + d, y, x + d - h, y + h));
        Art.ova(g, 0xFFFFFF, 90, x + w * 0.22, y + h * 0.12, w * 0.46, h * 0.22);                  // shine
        Art.ova(g, Art.shade(col, 0.6), 70, x + w * 0.1, y + h * 0.7, w * 0.75, h * 0.3);             // shade underneath
        g.setClip(oc);
        g.setColor(new Color(Art.shade(col, 0.5))); g.setStroke(new BasicStroke((float) Math.max(1.4, w * 0.045), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(p);
        g.setColor(new Color(Art.shade(col, 0.55)));                                                // stitched seam on the left
        g.setStroke(new BasicStroke((float) Math.max(1, w * 0.03), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f, new float[]{(float) (w * 0.06), (float) (w * 0.06)}, 0f));
        g.draw(new Line2D.Double(x + w * 0.24, y + h * 0.18, x + w * 0.24, y + h * 0.82));
        g.setStroke(new BasicStroke(1f));
        double nx = x + w * 0.8, ny = y + h / 2;                                                    // tied neck with a little string
        g.setColor(new Color(Art.shade(col, 0.6))); g.fillPolygon(new int[]{(int) (nx - w * 0.06), (int) (nx + w * 0.12), (int) (nx + w * 0.12), (int) (nx - w * 0.06)}, new int[]{(int) (ny - h * 0.2), (int) (ny - h * 0.08), (int) (ny + h * 0.08), (int) (ny + h * 0.2)}, 4);
        Art.rr(g, 0xF4E8C8, nx - w * 0.02, ny - h * 0.14, w * 0.07, h * 0.28, w * 0.03);
        Art.ln(g, 0xF4E8C8, (float) Math.max(1, w * 0.035), nx + w * 0.02, ny + h * 0.1, nx + w * 0.1, ny + h * 0.24);
    }
}

/* =====================================================================================
 * HAZARDOUS MATERIALS (Move hazardous materials higher)
 *   Drag every item from the garage floor onto the shelf section with the right label:
 *   red = Flammable, orange = Corrosive, yellow = Reactive. A wrong shelf sends it back.
 *   Timer: TIME seconds, then everything goes back to the floor.
 * ===================================================================================== */
final class ShelfGame extends MiniGame {
    private static final double TIME = 10.0;                         // seconds
    private static final double SX = 140, SW = 680, TOP = 92, BOARD = 252;  // shelf
    // hazardous materials (garage)
    private static final String[] HAZ_CAT = {"Flammable", "Corrosive", "Reactive"};
    private static final int[] HAZ_COL = {0xD82020, 0xF89A30, 0xF0C820};
    private static final String[] HAZ_NAMES = {"Gasoline", "Paint thinner", "Aerosol can", "Turpentine",
            "Air freshener", "Laundry detergent", "Drain cleaner", "Glass cleaner", "Bleach", "Baking soda"};
    private static final int[] HAZ_CATS = {0, 0, 0, 0, 1, 1, 1, 2, 2, 2};
    // pantry food (dining room)
    private static final String[] FOOD_CAT = {"Canned goods", "Biscuits & crackers", "Drinks"};
    private static final int[] FOOD_COL = {0xD82020, 0xF89A30, 0x3A86D8};
    private static final String[] FOOD_NAMES = {"Sardines", "Corned beef", "Canned beans", "Crackers", "Biscuits", "Cookies",
            "Bottled water", "Juice box", "Sports drink", "Canned tuna", "Condensed milk", "Wafers", "Rice crackers", "Milk carton", "Coconut water"};
    private static final int[] FOOD_CATS = {0, 0, 0, 1, 1, 1, 2, 2, 2, 0, 0, 1, 1, 2, 2};

    private final boolean pantry;
    private final String[] CAT, NAMES;
    private final int[] CAT_COL, CATS;

    private static final class Item { int id, cat, slot = -1; double x, y, hx, hy, tx, ty; boolean shelved; }

    private final List<Item> items = new ArrayList<>();
    private Item drag;
    private double dox, doy;
    private int wrongZone = -1, wrongT = 0;

    ShelfGame(String task, boolean pantry) {
        super(task);
        this.pantry = pantry;
        CAT = pantry ? FOOD_CAT : HAZ_CAT; CAT_COL = pantry ? FOOD_COL : HAZ_COL;
        NAMES = pantry ? FOOD_NAMES : HAZ_NAMES; CATS = pantry ? FOOD_CATS : HAZ_CATS;
        reset(); timerStart(TIME, 45);
    }

    private void reset() {
        items.clear(); drag = null;
        // 3 random items of each kind: they change every time it starts over
        List<Integer> order = new ArrayList<>();
        for (int c = 0; c < 3; c++) {
            List<Integer> kind = new ArrayList<>();
            for (int i = 0; i < NAMES.length; i++) if (CATS[i] == c) kind.add(i);
            Collections.shuffle(kind, RNG);
            order.addAll(kind.subList(0, Math.min(3, kind.size())));
        }
        Collections.shuffle(order, RNG);
        for (int k = 0; k < order.size(); k++) {
            Item it = new Item(); it.id = order.get(k); it.cat = CATS[it.id];
            it.hx = 140 + (k % 5) * 170; it.hy = k < 5 ? 404 : 496;   // bottom-centre on the floor
            it.x = it.tx = it.hx; it.y = it.ty = it.hy;
            items.add(it);
        }
    }

    @Override protected String title() { return Lang.tr(task); }
    @Override protected String hint() { return Lang.tr("Put each item on the shelf with the right label."); }
    @Override boolean wantsHand() { return drag != null || itemAt(mx, my) != null; }

    @Override protected void step() {
        if (wrongT > 0) wrongT--;
        for (Item it : items) if (it != drag) { it.x += (it.tx - it.x) * 0.2; it.y += (it.ty - it.y) * 0.2; }
        if (timerStep()) { banner(Lang.tr("Too slow! Try again."), 0xFF8A7A, 70); reset(); timerStart(TIME, 60); }
    }

    private Item itemAt(double x, double y) {
        for (int i = items.size() - 1; i >= 0; i--) {
            Item it = items.get(i);
            if (!it.shelved && Math.abs(x - it.x) < 30 && y < it.y + 4 && y > it.y - 70) return it;
        }
        return null;
    }

    @Override protected void onPress(double x, double y) {
        if (timerReady()) return;
        Item it = itemAt(x, y);
        if (it == null) return;
        drag = it; dox = x - it.x; doy = y - it.y;
        items.remove(it); items.add(it);
    }
    @Override protected void onMove(double x, double y) { if (drag != null) { drag.x = x - dox; drag.y = y - doy; } }
    @Override protected void onRelease() {
        if (drag == null) return;
        Item it = drag; drag = null;
        double cy = it.y - 30;
        if (it.x > SX && it.x < SX + SW && cy > TOP && cy < BOARD + 30) {
            int zone = (int) ((it.x - SX) / (SW / 3));
            if (zone == it.cat) {                                     // right shelf: put it in the next free spot
                int used = 0;
                for (Item o : items) if (o.shelved && o.cat == zone) used++;
                it.shelved = true; it.slot = used;
                it.tx = SX + zone * (SW / 3) + 36 + used * 52; it.ty = BOARD;
                boolean all = true;
                for (Item o : items) if (!o.shelved) all = false;
                if (all) win();
                return;
            }
            wrongZone = zone; wrongT = 30;
            banner(Lang.tr("Wrong shelf! Read the label."), 0xFF8A7A, 60);
        }
        it.tx = it.hx; it.ty = it.hy;                                 // back to the floor
    }

    // ---------------- drawing ----------------
    @Override protected void drawScene(Graphics2D g) {
        if (pantry) {                                                                    // dining room wall + wooden floor
            g.setColor(new Color(0xF6E3A8)); g.fillRect(0, 0, W, 330);
            for (int i = 0; i < 24; i++) { g.setColor(new Color(0xEED69A)); g.fillRect(i * 44, 0, 14, 330); }
            g.setPaint(new GradientPaint(0, 330, new Color(0xCFA06A), 0, H, new Color(0xA8784A))); g.fill(new Rectangle2D.Double(0, 330, W, H - 330));
            for (int i = 0; i < 5; i++) Art.ln(g, 0x9A6A3C, 1.4f, 0, 360 + i * 40, W, 360 + i * 40);
        } else {
            g.setColor(new Color(0xCDD2D8)); g.fillRect(0, 0, W, 330);                // garage wall
            for (int i = 0; i < 8; i++) Art.ln(g, 0xBCC2CA, 1.4f, 0, 40 + i * 40, W, 40 + i * 40);
            g.setPaint(new GradientPaint(0, 330, new Color(0xA8ADB2), 0, H, new Color(0x8A9096))); g.fill(new Rectangle2D.Double(0, 330, W, H - 330));   // floor
            Art.ova(g, 0x6A7078, 60, 380, 440, 160, 40);                                // oil stain
        }

        // shelf unit (like the sketch)
        Art.rr(g, 0x000000, SX - 14, TOP - 8, SW + 40, 230, 4);
        Art.rr(g, 0xC07A48, SX - 22, TOP - 12, SW + 44, 228, 4);
        Art.rr(g, 0x8E4A3A, SX, TOP, SW, 204, 0);
        g.setColor(new Color(0x6A3828)); g.fillPolygon(new int[]{(int) SX, (int) (SX + SW), (int) (SX + SW - 24), (int) SX + 24}, new int[]{(int) TOP, (int) TOP, (int) TOP + 18, (int) TOP + 18}, 4);
        Art.rr(g, 0xD89A68, SX, BOARD, SW, 8, 0);
        for (int z = 0; z < 3; z++) {                                                   // coloured label strip
            double zx = SX + z * (SW / 3);
            boolean bad = wrongT > 0 && wrongZone == z && (wrongT / 4) % 2 == 0;
            Art.rr(g, bad ? 0x400000 : CAT_COL[z], zx, BOARD + 8, SW / 3, 20, 0);
            ctext(g, Lang.tr(CAT[z]), zx + SW / 6, BOARD + 23, 13, true, CAT_COL[z] == 0xF0C820 ? 0x5A4A00 : 0xFFFFFF);
            if (drag != null && drag.x > zx && drag.x < zx + SW / 3 && drag.y - 30 < BOARD + 30 && drag.y - 30 > TOP)
                Art.rra(g, 0xFFFFFF, 50, zx + 4, TOP + 4, SW / 3 - 8, BOARD - TOP - 6, 8);
        }
        Art.rr(g, 0xC07A48, SX - 22, BOARD + 28, SW + 44, 14, 2);

        for (Item it : items) if (it != drag) {
            drawItem(g, pantry ? 20 + it.id : it.id, it.x, it.y);
            if (!it.shelved && Math.abs(it.x - it.hx) < 4 && Math.abs(it.y - it.hy) < 4) nameTag(g, Lang.tr(NAMES[it.id]), it.x, it.y + 6);
        }
        if (drag != null) { Art.ova(g, 0x000000, 50, drag.x - 26, drag.y - 4, 52, 12); drawItem(g, pantry ? 20 + drag.id : drag.id, drag.x, drag.y); nameTag(g, Lang.tr(NAMES[drag.id]), drag.x, drag.y + 6); }
        timerDraw(g);
    }

    private static void nameTag(Graphics2D g, String s, double cx, double y) {
        g.setFont(new Font("SansSerif", Font.BOLD, 12));
        double w = g.getFontMetrics().stringWidth(s) + 14;
        Art.rra(g, 0x1A2030, 190, cx - w / 2, y, w, 18, 9);
        ctext(g, s, cx, y + 13, 12, true, 0xFFFFFF);
    }

    /** Item drawn standing on (x, y) = bottom centre. */
    private static void drawItem(Graphics2D g, int id, double x, double y) {
        AffineTransform o = g.getTransform(); g.translate(x, y);
        Art.ova(g, 0x000000, 50, -22, -6, 44, 10);
        switch (id) {
            case 0: // gasoline (red jerry can)
                Art.rr(g, 0xD82828, -22, -50, 44, 50, 6); Art.rr(g, 0xA81818, -16, -58, 20, 10, 3); Art.rr(g, 0x30343C, 8, -60, 8, 14, 2);
                Art.ln(g, 0xA81818, 3f, -16, -40, 16, -10); Art.ln(g, 0xA81818, 3f, 16, -40, -16, -10); break;
            case 1: // paint thinner (metal can)
                Art.rr(g, 0xB8BCC4, -18, -54, 36, 54, 4); Art.rr(g, 0xE8ECF0, -18, -40, 36, 22, 0); Art.rr(g, 0xD83030, -18, -34, 36, 8, 0);
                Art.rr(g, 0x8A909A, 6, -60, 8, 7, 2); break;
            case 2: // aerosol can
                Art.rr(g, 0xE04848, -12, -56, 24, 56, 6); Art.rr(g, 0xF4F4F4, -12, -40, 24, 16, 0); Art.rr(g, 0x8A909A, -8, -64, 16, 10, 4); Art.rr(g, 0x30343C, -3, -68, 6, 5, 1); break;
            case 3: // turpentine (amber bottle)
                Art.rr(g, 0xA8601C, -15, -46, 30, 46, 8); Art.rr(g, 0xA8601C, -6, -58, 12, 14, 3); Art.rr(g, 0x30343C, -7, -64, 14, 7, 2);
                Art.rr(g, 0xF4E4C0, -15, -34, 30, 16, 0); Art.ova(g, 0xFFFFFF, 90, -11, -44, 5, 28); break;
            case 4: // air freshener (spray can)
                Art.rr(g, 0x58C8B0, -12, -54, 24, 54, 6); Art.rr(g, 0xFFFFFF, -12, -40, 24, 18, 0); Art.ov(g, 0xE85A9A, -5, -36, 10, 10);
                Art.rr(g, 0xE0E4EA, -9, -64, 18, 12, 5); break;
            case 5: // laundry detergent (jug)
                Art.rr(g, 0x3A7AD8, -23, -48, 46, 48, 8); Art.rr(g, 0xF08A20, 8, -58, 12, 12, 3);
                g.setColor(new Color(0x3A7AD8)); g.setStroke(new BasicStroke(5f)); g.drawArc(-18, -60, 22, 22, 0, 180); g.setStroke(new BasicStroke(1f));
                Art.rr(g, 0xFFFFFF, -16, -34, 28, 18, 4); Art.ov(g, 0xF08A20, -8, -30, 10, 10); break;
            case 6: // drain cleaner (bottle with warning sign)
                Art.rr(g, 0x3A9A4A, -16, -52, 32, 52, 6); Art.rr(g, 0x2A6A34, -8, -62, 16, 12, 3);
                g.setColor(new Color(0xF0C820)); g.fillPolygon(new int[]{-10, 0, 10, 0}, new int[]{-28, -40, -28, -16}, 4);
                Art.ln(g, 0x20120A, 2f, 0, -34, 0, -28); break;
            case 7: // glass cleaner (spray bottle)
                Art.rr(g, 0x68B8F0, -14, -50, 28, 50, 6); Art.rr(g, 0xFFFFFF, -14, -38, 28, 14, 0);
                Art.rr(g, 0x2A5AA8, -8, -64, 16, 16, 3); Art.rr(g, 0x2A5AA8, 6, -64, 12, 6, 2); Art.ln(g, 0x2A5AA8, 3f, 4, -50, 10, -40); break;
            case 8: // bleach (white jug, blue label - like the sketch)
                Art.rr(g, 0xF4F6F8, -22, -54, 44, 54, 8); Art.outline(g, 0xB4BCC6, -22, -54, 44, 54, 8); Art.rr(g, 0x58A8E8, -8, -64, 16, 12, 3);
                Art.rr(g, 0x9CD0F0, -18, -38, 36, 22, 3);
                g.setColor(new Color(0x2A4AA8)); g.fillPolygon(new int[]{-12, 0, 12, 0}, new int[]{-27, -35, -27, -19}, 4); break;
            case 20: // sardines (flat oval tin)
                Art.rr(g, 0xC8CCD4, -24, -22, 48, 22, 10); Art.rr(g, 0x3A78C8, -24, -16, 48, 10, 0); Art.ov(g, 0xE8ECF0, -6, -14, 12, 6); break;
            case 21: // corned beef (tapered tin)
                g.setColor(new Color(0xD84A3A)); g.fillPolygon(new int[]{-18, 18, 14, -14}, new int[]{0, 0, -40, -40}, 4);
                Art.rr(g, 0xC8CCD4, -15, -44, 30, 6, 2); Art.rr(g, 0xF4D040, -14, -26, 28, 10, 0); break;
            case 22: // canned beans
                Art.rr(g, 0x4A9A4A, -16, -46, 32, 46, 5); Art.rr(g, 0xE8E8EE, -16, -46, 32, 6, 3); Art.rr(g, 0xF4E4C0, -16, -30, 32, 14, 0);
                for (int i = 0; i < 3; i++) Art.ov(g, 0xA0522D, -9 + i * 7, -27, 6, 8); break;
            case 23: // crackers (box)
                Art.rr(g, 0xF0B030, -22, -36, 44, 36, 3); Art.rr(g, 0xFFF0C0, -16, -28, 32, 18, 3);
                for (int i = 0; i < 4; i++) Art.ov(g, 0xD89A30, -12 + i * 7, -21, 3, 3); break;
            case 24: // biscuits (long pack)
                Art.rr(g, 0xA02020, -26, -24, 52, 24, 10); Art.ov(g, 0xF4C840, -20, -19, 14, 14);
                g.setFont(new Font("SansSerif", Font.BOLD, 9)); g.setColor(new Color(0xF4C840)); g.drawString("BISCUIT", -4f, -9f); break;
            case 25: // cookies (jar)
                Art.rr(g, 0xDCEEF8, -18, -44, 36, 44, 8); Art.rr(g, 0x8A5A36, -16, -50, 32, 8, 3);
                for (int i = 0; i < 4; i++) Art.ov(g, 0xC8884A, -12 + (i % 2) * 12, -36 + (i / 2) * 14, 12, 12); break;
            case 26: // bottled water
                Art.rr(g, 0x9CD8F0, -12, -50, 24, 50, 8); Art.rr(g, 0x2A6AC8, -6, -58, 12, 8, 2); Art.rr(g, 0xFFFFFF, -12, -32, 24, 10, 0); break;
            case 27: // juice box
                Art.rr(g, 0xF08A20, -16, -44, 32, 44, 3); Art.rr(g, 0xFFFFFF, -12, -32, 24, 16, 2); Art.ov(g, 0xF08A20, -6, -28, 12, 10);
                Art.ln(g, 0xE8E8EE, 3f, 8, -44, 14, -56); break;
            case 28: // sports drink
                Art.rr(g, 0x58C8E8, -12, -52, 24, 52, 9); Art.rr(g, 0x20242C, -8, -60, 16, 9, 3); Art.rr(g, 0xF0F040, -12, -34, 24, 12, 0); break;
            case 29: // canned tuna (short tin)
                Art.rr(g, 0xC8CCD4, -20, -26, 40, 26, 5); Art.rr(g, 0x2A9AC8, -20, -20, 40, 12, 0); Art.ov(g, 0xF4F4F0, -8, -18, 16, 8); Art.rr(g, 0xE8ECF0, -20, -28, 40, 5, 2); break;
            case 30: // condensed milk (tin)
                Art.rr(g, 0xF4F0E0, -16, -44, 32, 44, 5); Art.rr(g, 0xE8E8EE, -16, -46, 32, 6, 3); Art.rr(g, 0x2A5AA8, -16, -32, 32, 14, 0);
                Art.ov(g, 0xFFFFFF, -6, -30, 12, 10); break;
            case 31: // wafers (pack)
                Art.rr(g, 0x8A3AA8, -24, -26, 48, 26, 6); for (int i = 0; i < 3; i++) Art.rr(g, 0xF4D08A, -16 + i * 12, -22, 9, 18, 2);
                for (int i = 0; i < 3; i++) Art.ln(g, 0xC89A50, 1f, -16 + i * 12, -14, -7 + i * 12, -14); break;
            case 32: // rice crackers (round pack)
                Art.ov(g, 0xE04A3A, -22, -40, 44, 40); Art.ov(g, 0xF4E0B0, -14, -32, 28, 24); Art.ov(g, 0xD8B070, -8, -26, 16, 12); break;
            case 33: // milk carton
                Art.rr(g, 0xF4F8FF, -16, -46, 32, 46, 2); g.setColor(new Color(0xF4F8FF)); g.fillPolygon(new int[]{-16, 0, 16}, new int[]{-46, -58, -46}, 3);
                Art.rr(g, 0x3A86D8, -16, -30, 32, 12, 0); Art.outline(g, 0xB4BCC6, -16, -46, 32, 46, 2); break;
            case 34: // coconut water (bottle)
                Art.rr(g, 0xE8F0DC, -12, -50, 24, 50, 8); Art.rr(g, 0x3A8A3A, -6, -58, 12, 9, 2); Art.rr(g, 0x7A5A3A, -12, -34, 24, 14, 0); Art.ov(g, 0xF4F0E0, -5, -31, 10, 8); break;
            default: // baking soda (box)
                Art.rr(g, 0x58B8F0, -24, -50, 48, 50, 3); Art.rr(g, 0xF4E8D0, -24, -50, 48, 12, 2);
                g.setFont(new Font("SansSerif", Font.BOLD, 13)); g.setColor(new Color(0x2A4AA8)); g.drawString("SODA", -20f, -20f);
        }
        g.setTransform(o);
    }
}

/* =====================================================================================
 * EVACUATION ROUTES (Identify evacuation routes)
 *   Robi uses a laptop. 3 rounds; each shows 2 routes and the player clicks the one that
 *   will NOT flood. Timer: TIME seconds per round; if it runs out, back to round 1.
 * ===================================================================================== */
final class RouteGame extends MiniGame {
    private static final double TIME = 7.0;                          // seconds per round (change to balance)
    private static final int ROUNDS = 3;
    /** Route pictures. SAFE and UNSAFE list which is which; every new try picks different ones. */
    private static final String[] NAMES = {"Mountain road", "Road by the sea", "Flyover", "Underpass tunnel", "Elevated rail trail", "City street",
            "Road to the evacuation center", "High concrete bridge", "Marked evacuation route", "Wide road to higher ground",
            "Path along the riverbank", "Street with fallen power lines", "Old wooden footbridge", "Road below a steep cliff"};
    private static final int[] SAFE = {0, 2, 4, 6, 7, 8, 9}, UNSAFE = {1, 3, 5, 10, 11, 12, 13};
    private static final String[] QUESTIONS = {"Which route is safe from floods?", "Which way is safer to evacuate?",
            "Pick the safest way to the evacuation center.", "A typhoon is coming! Which route should your family take?",
            "Which road should you use to leave the house?", "Which path keeps you away from danger?"};
    private final int[][] rounds = new int[ROUNDS][];                // {safe, unsafe} for each round
    private final int[] questions = new int[ROUNDS];
    private static final double SCR_X = 196, SCR_Y = 96, SCR_W = 568, SCR_H = 300;     // laptop screen
    private final Rectangle[] cards = {new Rectangle(220, 146, 250, 220), new Rectangle(490, 146, 250, 220)};

    private int round = 0, okT = 0, wrongT = 0, wrongCard = -1, pickedCard = -1;
    private boolean safeLeft;

    RouteGame(String task) { super(task); pickRounds(); newRound(); timerStart(TIME, 45); }

    /** New random questions and pictures (at the start and after every fail), so answers can't be memorised. */
    private void pickRounds() {
        List<Integer> sf = new ArrayList<>(), un = new ArrayList<>(), q = new ArrayList<>();
        for (int i : SAFE) sf.add(i);
        for (int i : UNSAFE) un.add(i);
        for (int i = 0; i < QUESTIONS.length; i++) q.add(i);
        Collections.shuffle(sf, RNG); Collections.shuffle(un, RNG); Collections.shuffle(q, RNG);
        for (int r = 0; r < ROUNDS; r++) { rounds[r] = new int[]{sf.get(r), un.get(r)}; questions[r] = q.get(r); }
    }
    private void newRound() { safeLeft = RNG.nextBoolean(); pickedCard = -1; }
    private int pic(int card) { int[] r = rounds[Math.min(round, ROUNDS - 1)]; return (card == 0) == safeLeft ? r[0] : r[1]; }   // stays on the last round while "Nicely done!" shows

    @Override protected String title() { return Lang.tr(task); }
    @Override protected String hint() { return Lang.tr("Click the SAFE route."); }
    @Override boolean wantsHand() { return okT == 0 && (cards[0].contains((int) mx, (int) my) || cards[1].contains((int) mx, (int) my)); }

    @Override protected void step() {
        if (wrongT > 0) wrongT--;
        if (okT > 0) {                                                // short pause on a correct answer, then next round
            if (--okT == 0) {
                round++;
                if (round >= ROUNDS) { win(); return; }
                newRound(); timerStart(TIME, 20);
            }
            return;
        }
        if (timerStep()) { banner(Lang.tr("Too slow! Try again."), 0xFF8A7A, 70); round = 0; pickRounds(); newRound(); timerStart(TIME, 60); }
    }

    @Override protected void onPress(double x, double y) {
        if (timerReady() || okT > 0) return;
        for (int c = 0; c < 2; c++) {
            if (!cards[c].contains((int) x, (int) y)) continue;
            if ((c == 0) == safeLeft) { pickedCard = c; okT = 45; banner(Lang.tr("Safe route!"), 0x7CE07C, 40); }
            else { wrongCard = c; wrongT = 30; banner(Lang.tr("That route is dangerous! Pick the other one."), 0xFF8A7A, 60); }
        }
    }

    // ---------------- drawing ----------------
    @Override protected void drawScene(Graphics2D g) {
        g.setColor(new Color(0xF0CFA4)); g.fillRect(0, 0, W, H);                       // hallway wall
        g.setPaint(new GradientPaint(0, 430, new Color(0xA8744A), 0, H, new Color(0x7A5030))); g.fill(new Rectangle2D.Double(0, 430, W, H - 430));   // desk
        // laptop base + keyboard
        g.setColor(new Color(0xB8BEC6)); g.fillPolygon(new int[]{160, 800, 860, 100}, new int[]{410, 410, 500, 500}, 4);
        Art.rr(g, 0x9AA2AC, 100, 496, 760, 12, 6);
        for (int r = 0; r < 4; r++) for (int k = 0; k < 14; k++) {
            double t = r / 4.0, x0 = 180 - t * 40 + k * (44 + t * 6), y0 = 418 + r * 15;
            Art.rr(g, 0x3A4250, x0, y0, 36 + t * 5, 11, 3);
        }
        Art.rr(g, 0xA4ACB6, 420, 480, 120, 14, 4);
        // lid + screen
        Art.rr(g, 0x2A3240, SCR_X - 18, SCR_Y - 18, SCR_W + 36, SCR_H + 30, 14);
        Art.rr(g, 0xF4F8FC, SCR_X, SCR_Y, SCR_W, SCR_H, 4);
        ctext(g, Lang.f("Round %d / %d", Math.min(round + 1, ROUNDS), ROUNDS) + ": " + Lang.tr(QUESTIONS[questions[Math.min(round, ROUNDS - 1)]]), SCR_X + SCR_W / 2, SCR_Y + 30, 15, true, 0x22385E);
        for (int c = 0; c < 2; c++) drawCard(g, c);
        for (int i = 0; i < ROUNDS; i++) {                                              // progress dots
            double dx = SCR_X + SCR_W / 2 - 30 + i * 30;
            Art.ov(g, i < round || (i == round && okT > 0) ? 0x3CC060 : 0xC8D0DA, dx - 8, SCR_Y + SCR_H - 22, 16, 16);
        }
        timerDraw(g);
    }

    private void drawCard(Graphics2D g, int c) {
        Rectangle r = cards[c];
        double sx = wrongT > 0 && wrongCard == c ? Math.sin(wrongT * 1.5) * 6 : 0;
        double x = r.x + sx, y = r.y, w = r.width, h = r.height;
        boolean hov = okT == 0 && r.contains((int) mx, (int) my);
        Art.rra(g, 0x000000, 40, x + 3, y + 5, w, h, 16);
        Art.rr(g, hov ? 0xFFF4C0 : 0xFFFFFF, x, y, w, h, 16);
        Shape oc = g.getClip();
        g.clip(new RoundRectangle2D.Double(x + 8, y + 8, w - 16, h - 52, 12, 12));
        AffineTransform o = g.getTransform(); g.translate(x + 8, y + 8);
        picture(g, pic(c), w - 16, h - 52);
        g.setTransform(o);
        g.setClip(oc);
        String nm = Lang.tr(NAMES[pic(c)]);
        int fs = 15;                                                                       // shrink long names to fit the card
        do { g.setFont(new Font("SansSerif", Font.BOLD, fs)); } while (g.getFontMetrics().stringWidth(nm) > w - 18 && --fs > 9);
        ctext(g, nm, x + w / 2, y + h - 16, fs, true, 0x22385E);
        g.setColor(new Color(hov ? 0xF0B030 : 0xC8D0DA)); g.setStroke(new BasicStroke(hov ? 4f : 2f)); g.draw(new RoundRectangle2D.Double(x, y, w, h, 16, 16)); g.setStroke(new BasicStroke(1f));
        if (okT > 0 && pickedCard == c) {                                                // green check
            Art.ov(g, 0x3CC060, x + w / 2 - 34, y + h / 2 - 50, 68, 68);
            Art.ln(g, 0xFFFFFF, 7f, x + w / 2 - 16, y + h / 2 - 16, x + w / 2 - 4, y + h / 2 - 4); Art.ln(g, 0xFFFFFF, 7f, x + w / 2 - 4, y + h / 2 - 4, x + w / 2 + 18, y + h / 2 - 32);
        }
        if (wrongT > 0 && wrongCard == c) {                                              // red X
            Art.ov(g, 0xE03030, x + w / 2 - 34, y + h / 2 - 50, 68, 68);
            Art.ln(g, 0xFFFFFF, 7f, x + w / 2 - 14, y + h / 2 - 30, x + w / 2 + 14, y + h / 2 - 2); Art.ln(g, 0xFFFFFF, 7f, x + w / 2 + 14, y + h / 2 - 30, x + w / 2 - 14, y + h / 2 - 2);
        }
    }

    /** The 6 route pictures, drawn in a w x h box. */
    private void picture(Graphics2D g, int id, double w, double h) {
        g.setPaint(new GradientPaint(0, 0, new Color(0xA8DCF8), 0, (float) h, new Color(0xE4F4FC))); g.fill(new Rectangle2D.Double(0, 0, w, h));
        Art.ov(g, 0xFFFFFF, w - 90, 14, 60, 22); Art.ov(g, 0xFFFFFF, w - 70, 6, 40, 22);              // cloud
        switch (id) {
            case 0: { // mountain road (safe): high ground
                g.setColor(new Color(0x8A9AB0)); g.fillPolygon(new int[]{0, 60, 130, 200, (int) w, (int) w, 0}, new int[]{90, 30, 70, 20, 80, (int) h, (int) h}, 7);
                Art.ov(g, 0x6AB84A, -40, h * 0.5, w * 0.8, h); Art.ov(g, 0x58A83C, w * 0.3, h * 0.6, w, h);
                g.setColor(new Color(0xD8C08A)); g.setStroke(new BasicStroke(14f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                Path2D p = new Path2D.Double(); p.moveTo(w * 0.35, h + 10); p.curveTo(w * 0.9, h * 0.8, w * 0.1, h * 0.65, w * 0.55, h * 0.45); g.draw(p);
                g.setStroke(new BasicStroke(1f));
                break; }
            case 1: { // road right next to the sea (unsafe)
                Art.rr(g, 0x2A8AC8, 0, h * 0.35, w, h * 0.65, 0);
                for (int i = 0; i < 6; i++) Art.ln(g, 0xDCF0FF, 2f, 10 + i * 36, h * 0.45 + (i % 2) * 14, 30 + i * 36, h * 0.45 + (i % 2) * 14);
                Art.ov(g, 0x5A6A50, w * 0.6, h * 0.28, w * 0.5, 20);
                g.setColor(new Color(0x30343C)); g.fillPolygon(new int[]{0, (int) (w * 0.55), (int) w, (int) w, 0}, new int[]{(int) (h * 0.95), (int) (h * 0.62), (int) (h * 0.66), (int) h, (int) h}, 5);
                Art.ln(g, 0xF4F4F4, 2f, 10, h * 0.94, w * 0.6, h * 0.72);
                Art.ova(g, 0xFFFFFF, 160, w * 0.3, h * 0.66, 40, 16); Art.ova(g, 0xFFFFFF, 140, w * 0.55, h * 0.58, 30, 14);   // waves splashing over
                break; }
            case 2: { // flyover (safe): road up on pillars
                for (int i = 0; i < 6; i++) Art.rr(g, i % 2 == 0 ? 0xB4BCC6 : 0x9AA2AC, i * 40, h * 0.55 - (i % 3) * 14, 34, h, 2);
                Art.rr(g, 0x7A8290, 0, h * 0.82, w, h * 0.2, 0);
                for (int i = 0; i < 4; i++) Art.rr(g, 0xC8CCD4, 20 + i * 62, h * 0.38, 12, h * 0.5, 2);
                Art.rr(g, 0x40464E, -4, h * 0.3, w + 8, 18, 3); Art.rr(g, 0xD8DCE0, -4, h * 0.27, w + 8, 5, 2);
                Art.rr(g, 0xE05A48, w * 0.3, h * 0.24, 26, 10, 3); Art.rr(g, 0x4A8AD8, w * 0.65, h * 0.24, 26, 10, 3);
                break; }
            case 3: { // underpass tunnel (unsafe): road goes down, water collects inside
                Art.rr(g, 0x7A8A6A, 0, h * 0.3, w, h * 0.7, 0);
                Art.rr(g, 0x8A8E96, w * 0.2, h * 0.25, w * 0.6, h * 0.5, 30);
                Art.rr(g, 0x101418, w * 0.28, h * 0.34, w * 0.44, h * 0.5, 40);
                g.setColor(new Color(0x30343C)); g.fillPolygon(new int[]{(int) (w * 0.05), (int) (w * 0.95), (int) (w * 0.66), (int) (w * 0.34)}, new int[]{(int) h, (int) h, (int) (h * 0.7), (int) (h * 0.7)}, 4);
                Art.ova(g, 0x3C86D2, 210, w * 0.26, h * 0.66, w * 0.48, h * 0.16);             // flooded
                Art.ln(g, 0xDCF0FF, 1.6f, w * 0.35, h * 0.73, w * 0.5, h * 0.73);
                break; }
            case 4: { // elevated rail trail (safe)
                Art.ov(g, 0x58A83C, -20, h * 0.55, 90, 70); Art.ov(g, 0x4A9A34, w - 80, h * 0.5, 100, 80);
                Art.rr(g, 0x6AB84A, 0, h * 0.8, w, h * 0.2, 0);
                for (int i = 0; i < 4; i++) Art.rr(g, 0xA4ACB6, 16 + i * 62, h * 0.45, 10, h * 0.5, 2);
                Art.rr(g, 0x8A6A4A, -4, h * 0.38, w + 8, 14, 2);
                for (int i = 0; i < 12; i++) Art.rr(g, 0x5A4030, i * 20, h * 0.36, 6, 18, 1);   // rail ties
                Art.ln(g, 0x4A505A, 2f, 0, h * 0.28, w, h * 0.28);                              // railing
                for (int i = 0; i < 8; i++) Art.ln(g, 0x4A505A, 1.6f, i * 32, h * 0.28, i * 32, h * 0.38);
                Art.ov(g, 0xF0B030, w * 0.45, h * 0.16, 10, 10); Art.ln(g, 0x22385E, 3f, w * 0.45 + 5, h * 0.24, w * 0.45 + 5, h * 0.36);   // person walking
                break; }
            case 6: { // road up to the evacuation center (safe): school on a hill with a sign
                Art.ov(g, 0x6AB84A, -60, h * 0.45, w * 1.4, h * 1.2);
                Art.rr(g, 0xF4E8C8, w * 0.52, h * 0.12, w * 0.4, h * 0.3, 2); Art.rr(g, 0xC84A3A, w * 0.5, h * 0.06, w * 0.44, h * 0.08, 2);
                for (int i = 0; i < 4; i++) Art.rr(g, 0x7AB8E0, w * 0.55 + i * w * 0.09, h * 0.2, w * 0.06, h * 0.07, 1);
                Art.rr(g, 0x3CA050, w * 0.56, h * 0.33, w * 0.32, h * 0.07, 2);
                g.setFont(new Font("SansSerif", Font.BOLD, 9)); g.setColor(Color.WHITE); g.drawString("EVAC CENTER", (float) (w * 0.57), (float) (h * 0.385));
                g.setColor(new Color(0xD8C08A)); g.setStroke(new BasicStroke(14f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                Path2D p = new Path2D.Double(); p.moveTo(w * 0.15, h + 10); p.curveTo(w * 0.2, h * 0.7, w * 0.6, h * 0.75, w * 0.7, h * 0.45); g.draw(p); g.setStroke(new BasicStroke(1f));
                break; }
            case 7: { // high concrete bridge well above the river (safe)
                Art.rr(g, 0x6AB84A, 0, h * 0.55, w, h * 0.45, 0);
                Art.rr(g, 0x3C86D2, 0, h * 0.78, w, h * 0.22, 0);
                for (int i = 0; i < 5; i++) Art.ln(g, 0xDCF0FF, 1.6f, 10 + i * 50, h * 0.86, 30 + i * 50, h * 0.86);
                for (int i = 0; i < 3; i++) Art.rr(g, 0xB4BCC6, w * 0.15 + i * w * 0.32, h * 0.38, 14, h * 0.5, 2);
                Art.rr(g, 0x8A929C, -4, h * 0.3, w + 8, 16, 3); Art.rr(g, 0x4A505A, -4, h * 0.26, w + 8, 6, 2);
                for (int i = 0; i < 12; i++) Art.ln(g, 0x4A505A, 1.6f, i * 22, h * 0.18, i * 22, h * 0.26); Art.ln(g, 0x4A505A, 2f, 0, h * 0.18, w, h * 0.18);
                break; }
            case 8: { // marked evacuation route (safe): green sign, dry road going uphill
                Art.ov(g, 0x6AB84A, -40, h * 0.5, w * 1.3, h);
                g.setColor(new Color(0x40464E)); g.fillPolygon(new int[]{(int) (w * 0.4), (int) (w * 0.6), (int) (w * 0.9), (int) (w * 0.1)}, new int[]{(int) (h * 0.4), (int) (h * 0.4), (int) h, (int) h}, 4);
                Art.ln(g, 0xF4F4F4, 2.4f, w * 0.5, h * 0.45, w * 0.5, h * 0.95);
                Art.rr(g, 0x6A707A, w * 0.12, h * 0.25, 5, h * 0.5, 1);
                Art.rr(g, 0xFFFFFF, w * 0.02, h * 0.12, w * 0.32, h * 0.22, 4); Art.rr(g, 0x1E9A48, w * 0.03, h * 0.13, w * 0.3, h * 0.2, 3);
                Art.ov(g, 0xFFFFFF, w * 0.08, h * 0.15, 7, 7); Art.ln(g, 0xFFFFFF, 3f, w * 0.1, h * 0.19, w * 0.09, h * 0.26);
                Art.ln(g, 0xFFFFFF, 3f, w * 0.17, h * 0.23, w * 0.29, h * 0.23); g.setColor(Color.WHITE); g.fillPolygon(new int[]{(int) (w * 0.29), (int) (w * 0.32), (int) (w * 0.29)}, new int[]{(int) (h * 0.19), (int) (h * 0.23), (int) (h * 0.27)}, 3);
                break; }
            case 9: { // wide road climbing to higher ground (safe)
                g.setColor(new Color(0x8A9AB0)); g.fillPolygon(new int[]{0, 90, 170, (int) w, (int) w, 0}, new int[]{60, 20, 50, 30, (int) h, (int) h}, 6);
                Art.ov(g, 0x58A83C, -60, h * 0.35, w * 1.5, h * 1.3);
                g.setColor(new Color(0x40464E)); g.fillPolygon(new int[]{(int) (w * 0.55), (int) (w * 0.68), (int) (w * 0.95), (int) (w * 0.2)}, new int[]{(int) (h * 0.32), (int) (h * 0.32), (int) h, (int) h}, 4);
                for (int i = 0; i < 4; i++) Art.ln(g, 0xF4F0A0, 2.4f, w * (0.6 - i * 0.03), h * (0.4 + i * 0.15), w * (0.6 - i * 0.03 - 0.01), h * (0.46 + i * 0.15));
                Art.rr(g, 0x4A8AD8, w * 0.48, h * 0.62, 26, 12, 3);
                break; }
            case 10: { // path along an overflowing riverbank (unsafe)
                Art.rr(g, 0x6AB84A, 0, h * 0.4, w, h * 0.6, 0);
                g.setColor(new Color(0x3C86D2)); g.fillPolygon(new int[]{0, (int) w, (int) w, 0}, new int[]{(int) (h * 0.45), (int) (h * 0.4), (int) (h * 0.75), (int) (h * 0.85)}, 4);
                for (int i = 0; i < 6; i++) Art.ln(g, 0xDCF0FF, 2f, 10 + i * 40, h * 0.55 + (i % 2) * 10, 34 + i * 40, h * 0.53 + (i % 2) * 10);
                Art.rra(g, 0x3C86D2, 200, -10, h * 0.72, w + 20, h * 0.16, 12);                  // water spilling over the path
                Art.rr(g, 0xC8A870, 0, h * 0.86, w, h * 0.14, 0);
                Art.rra(g, 0x5A9AE0, 170, w * 0.2, h * 0.84, w * 0.5, h * 0.08, 8);
                break; }
            case 11: { // street with fallen power lines (unsafe)
                for (int i = 0; i < 3; i++) Art.rr(g, 0xC8A880 - i * 0x080808, i * 30 - 10, h * 0.2 + i * 12, 40, h, 2);
                g.setColor(new Color(0x40464E)); g.fillPolygon(new int[]{(int) (w * 0.3), (int) (w * 0.7), (int) w, 0}, new int[]{(int) (h * 0.5), (int) (h * 0.5), (int) h, (int) h}, 4);
                g.setColor(new Color(0x7A5A3A)); g.fillPolygon(new int[]{(int) (w * 0.62), (int) (w * 0.67), (int) (w * 0.95), (int) (w * 0.9)}, new int[]{(int) (h * 0.1), (int) (h * 0.08), (int) (h * 0.8), (int) (h * 0.84)}, 4);   // leaning pole
                g.setColor(new Color(0x111111)); g.setStroke(new BasicStroke(2.4f));
                Path2D wl = new Path2D.Double(); wl.moveTo(w * 0.64, h * 0.12); wl.curveTo(w * 0.4, h * 0.3, w * 0.5, h * 0.9, w * 0.2, h * 0.8); g.draw(wl);
                wl = new Path2D.Double(); wl.moveTo(w * 0.66, h * 0.14); wl.curveTo(w * 0.7, h * 0.5, w * 0.45, h * 0.75, w * 0.6, h * 0.92); g.draw(wl);
                g.setStroke(new BasicStroke(1f));
                for (int i = 0; i < 3; i++) { double sx = w * (0.2 + i * 0.2), sy = h * (0.8 + (i % 2) * 0.1); Art.ln(g, 0xFFE040, 2.4f, sx - 6, sy - 8, sx + 2, sy); Art.ln(g, 0xFFE040, 2.4f, sx + 2, sy, sx - 4, sy + 6); }   // sparks
                break; }
            case 12: { // old wooden footbridge over a rushing river (unsafe)
                Art.rr(g, 0x6AB84A, 0, h * 0.35, w, h * 0.65, 0);
                Art.rr(g, 0x4A7AB0, 0, h * 0.55, w, h * 0.45, 0);
                for (int i = 0; i < 8; i++) Art.ln(g, 0xDCF0FF, 2.4f, i * 32, h * 0.7 + (i % 3) * 10, i * 32 + 22, h * 0.68 + (i % 3) * 10);
                for (int i = 0; i < 9; i++) Art.rr(g, i == 5 ? 0x4A7AB0 : 0x9A6A3A, i * 28, h * 0.5 + (i == 4 ? 6 : 0), 24, 10, 2);   // a missing plank
                Art.ln(g, 0x5A3A1A, 2f, 0, h * 0.42, w, h * 0.46); Art.ln(g, 0x5A3A1A, 2f, w * 0.55, h * 0.44, w * 0.62, h * 0.56);   // broken rope rail
                break; }
            case 13: { // road under a steep cliff with falling rocks (unsafe)
                g.setColor(new Color(0x8A7A6A)); g.fillPolygon(new int[]{0, (int) (w * 0.55), (int) (w * 0.62), 0}, new int[]{0, 0, (int) (h * 0.7), (int) (h * 0.7)}, 4);
                for (int i = 0; i < 4; i++) Art.ln(g, 0x6A5A4A, 2f, w * 0.1 * i + 10, h * 0.05, w * 0.1 * i + 30, h * 0.6);
                g.setColor(new Color(0x40464E)); g.fillPolygon(new int[]{0, (int) w, (int) w, 0}, new int[]{(int) (h * 0.7), (int) (h * 0.66), (int) h, (int) h}, 4);
                double[][] rk = {{0.25, 0.3, 3, 0.3}, {0.42, 0.55, 0, 0.42}, {0.6, 0.78, 2, 0.38}};       // rocks tumbling down
                for (double[] q : rk) { AffineTransform o2 = g.getTransform(); g.translate(w * q[0], h * q[1]); GutterGame.rock(g, (int) q[2], q[3]); g.setTransform(o2); }
                Art.rr(g, 0xF0C020, w * 0.75, h * 0.42, 34, 30, 4); g.setFont(new Font("SansSerif", Font.BOLD, 20)); g.setColor(new Color(0x111111)); g.drawString("!", (float) (w * 0.75 + 13), (float) (h * 0.42 + 24));
                break; }
            default: { // city street at ground level (unsafe): flooded
                for (int i = 0; i < 3; i++) Art.rr(g, 0xC8A880 - i * 0x080808, i * 30 - 10, h * 0.1 + i * 12, 40, h, 2);
                for (int i = 0; i < 3; i++) Art.rr(g, 0xB0B8C4 - i * 0x080808, w - 40 - i * 30, h * 0.15 + i * 10, 40, h, 2);
                g.setColor(new Color(0x40464E)); g.fillPolygon(new int[]{(int) (w * 0.3), (int) (w * 0.7), (int) w, 0}, new int[]{(int) (h * 0.45), (int) (h * 0.45), (int) h, (int) h}, 4);
                Art.rra(g, 0x3C86D2, 190, -10, h * 0.62, w + 20, h * 0.5, 20);                   // flood water
                Art.rr(g, 0xE05A48, w * 0.42, h * 0.56, 34, 14, 4); Art.rra(g, 0x3C86D2, 200, w * 0.38, h * 0.64, 50, 10, 4);   // car in water
                for (int i = 0; i < 4; i++) Art.ln(g, 0xDCF0FF, 1.6f, 20 + i * 55, h * 0.78 + (i % 2) * 10, 44 + i * 55, h * 0.78 + (i % 2) * 10);
            }
        }
    }
}

/* =====================================================================================
 * SURVIVAL KIT (Prepare survival kit (food, water, first aid)) - needs the bag
 *   Items are found in 3 places, one after the other: kitchen table, cabinet, drawer.
 *   Each place has 3 things you NEED and 2 you DON'T. The bag shows the shape of every item
 *   of that place; drag an item onto its own shape to pack it (drag it out again to unpack).
 *   Everything counts against the weight limit. NEXT checks the place:
 *     junk packed / something needed missing / too heavy -> try again; all good -> next place.
 *   Timer: TIME seconds per place; if it runs out, that place starts over.
 * ===================================================================================== */
final class KitGame extends MiniGame {
    private static final double TIME = 15.0;                         // seconds per place: 15 at the kitchen counter, 15 at the closet
    static final int LIMIT = 17;                                     // kg: the 10 essentials weigh 16
    private static final String[] AREAS = {"Kitchen table", "Closet"};
    /** Pools for each place. Every time a place (re)starts, 5 needed things and a bunch of
     *  unneeded ones are picked at random, so the player has to think instead of memorising. */
    private static final int[][] NEED_POOL = {
            {0, 1, 2, 6, 5, 27, 28, 29},                          // kitchen: biscuits, water, cans, first aid, flashlight, batteries, medicine, can opener
            {12, 13, 14, 7, 8, 30, 31, 32, 33, 34}};               // closet: clothes, documents, toiletries, radio, whistle, raincoat, blanket, cash, power bank, face masks
    private static final int[][] JUNK_POOL = {
            {3, 4, 19, 20, 21, 9, 35, 36, 11},                     // pan, meat, ice cream, toaster, soda, candle, blender, cake, measuring tape
            {15, 16, 17, 18, 24, 25, 26, 10, 22, 23, 37, 38, 39}}; // eyelashes, slippers, sponge, pillow, perfume, heels, laptop, remote, hair dryer, console, board game, makeup, sunglasses
    private static final int NEED_PER_PLACE = 5, MAX_NEED_KG = 8;   // 2 x 8 kg of essentials always fit under LIMIT
    private static final int[] JUNK_PER_PLACE = {6, 7};
    private static final String[] NAMES = {
            "Biscuits", "Water bottles", "Canned goods", "Frying pan", "Raw meat",
            "Flashlight", "First aid kit", "Radio", "Whistle", "Candle", "TV remote", "Measuring tape",
            "Extra clothes", "Documents", "Toiletries", "Fake eyelashes", "Fuzzy slippers", "Bath sponge", "Pillow",
            "Ice cream", "Toaster", "Soda", "Hair dryer", "Game console", "Perfume", "High heels", "Laptop",
            "Batteries", "Medicine", "Can opener", "Raincoat", "Blanket", "Cash", "Power bank", "Face masks",
            "Blender", "Birthday cake", "Board game", "Makeup kit", "Sunglasses"};
    private static final boolean[] NEED = {
            true, true, true, false, false,
            true, true, true, true, false, false, false,
            true, true, true, false, false, false, false,
            false, false, false, false, false, false, false, false,
            true, true, true, true, true, true, true, true,
            false, false, false, false, false};
    private static final int[] KG = {1, 3, 2, 3, 2, 1, 2, 2, 1, 1, 1, 1, 2, 1, 1, 1, 1, 1, 2, 1, 3, 2, 2, 2, 1, 1, 2,
            1, 1, 1, 1, 2, 1, 1, 1, 3, 2, 2, 1, 1};
    private static final double[][] SIZE = {
            {84, 52}, {62, 82}, {70, 66}, {98, 44}, {86, 60},
            {32, 84}, {86, 66}, {86, 64}, {58, 36}, {24, 72}, {30, 86}, {58, 50},
            {80, 62}, {80, 66}, {66, 78}, {68, 38}, {86, 54}, {54, 62}, {92, 66},
            {56, 56}, {74, 54}, {34, 82}, {74, 58}, {74, 38}, {42, 60}, {84, 52}, {86, 58},
            {56, 48}, {54, 62}, {72, 40}, {70, 72}, {84, 52}, {72, 46}, {44, 74}, {72, 46},
            {52, 86}, {78, 62}, {84, 56}, {74, 54}, {82, 34}};
    /** Home spots (centres): a 4 x 3 grid over the table / shelves. */
    private static final double[][] HOME = new double[12][];
    static { for (int i = 0; i < 12; i++) HOME[i] = new double[]{100 + (i % 4) * 133, i < 4 ? 196 : i < 8 ? 344 : 466}; }
    /** The open tote bag (top view); packed things sit in a 4 x 3 grid in its opening. */
    private static final Rectangle BAG = new Rectangle(586, 92, 368, 372);
    private static final double IN_X = 640, IN_Y = 182, IN_W = 260, IN_H = 192;      // the opening of the bag
    private static final double PACK = 0.5;                           // items are drawn smaller inside the bag
    private static final int CELLS = 12;
    private static final double[][] CELL = new double[CELLS][];
    static { for (int i = 0; i < CELLS; i++) CELL[i] = new double[]{IN_X + IN_W / 8 + (i % 4) * IN_W / 4, IN_Y + IN_H / 6 + (i / 4) * IN_H / 3}; }
    private final Rectangle nextBtn = new Rectangle(690, 494, 160, 40);

    private static final class Item { int type; double x, y, hx, hy, tx, ty; boolean packed; int slot = -1; }

    private final List<Item> items = new ArrayList<>();
    private final List<Item> kept = new ArrayList<>();                // packed in earlier places: they stay in the bag
    private int area = 0, nextT = 0, packedKg = 0, bagShake = 0;
    private Item drag;
    private double dox, doy;

    private Runnable onKitchenDone;                                   // the game pauses here: Robi walks to the closet

    KitGame(String task) { this(task, 0, null); }
    /** start = 0 kitchen, 1 closet; packed = what is already in the bag (from the kitchen). */
    KitGame(String task, int start, List<Integer> packed) {
        super(task);
        area = start;
        if (packed != null) for (int type : packed) {
            Item it = new Item(); it.type = type; it.packed = true; it.slot = kept.size();
            it.x = it.tx = CELL[it.slot][0]; it.y = it.ty = CELL[it.slot][1];
            kept.add(it); packedKg += KG[type];
        }
        loadArea(); timerStart(TIME, 45);
    }
    void setOnKitchenDone(Runnable r) { onKitchenDone = r; }
    /** What is in the bag now (item numbers). */
    List<Integer> packedTypes() { List<Integer> l = new ArrayList<>(); for (Item k : kept) l.add(k.type); return l; }

    private void loadArea() {
        items.clear(); drag = null;
        // pick this try's things: 5 needed (light enough) + some unneeded ones
        List<Integer> need = new ArrayList<>(), junk = new ArrayList<>();
        for (int i : NEED_POOL[area]) need.add(i);
        for (int i : JUNK_POOL[area]) junk.add(i);
        int kg;
        do {
            Collections.shuffle(need, RNG);
            if (area == 0) { need.remove(Integer.valueOf(1)); need.add(0, 1); }  // water is always on the kitchen table
            kg = 0; for (int i = 0; i < NEED_PER_PLACE; i++) kg += KG[need.get(i)];
        } while (kg > MAX_NEED_KG);
        Collections.shuffle(junk, RNG);
        List<Integer> pick = new ArrayList<>(need.subList(0, NEED_PER_PLACE));
        pick.addAll(junk.subList(0, JUNK_PER_PLACE[area]));
        int n = pick.size();
        List<Integer> spots = new ArrayList<>();
        for (int i = 0; i < n; i++) spots.add(i);
        Collections.shuffle(spots, RNG);
        List<Integer> homes = new ArrayList<>();
        for (int i = 0; i < 12; i++) homes.add(i);
        Collections.shuffle(homes, RNG);
        for (int i = 0; i < n; i++) {
            Item it = new Item(); it.type = pick.get(i);
            double[] h = HOME[homes.get(i)];
            it.hx = h[0]; it.hy = h[1]; it.x = it.tx = it.hx; it.y = it.ty = it.hy;
            items.add(it);
        }
    }

    @Override protected String title() { return Lang.tr("Pack the survival kit!"); }
    @Override protected String hint() { return Lang.tr("Pack only what you NEED: drag it into the bag. Mind the weight!"); }
    @Override boolean wantsHand() { return drag != null || itemAt(mx, my) != null || nextBtn.contains((int) mx, (int) my); }

    private int weight() { int w = packedKg; for (Item it : items) if (it.packed) w += KG[it.type]; return w; }

    @Override protected void step() {
        if (bagShake > 0) bagShake--;
        for (Item it : items) if (it != drag) { it.x += (it.tx - it.x) * 0.22; it.y += (it.ty - it.y) * 0.22; }
        if (nextT > 0) {                                             // short pause, then the next place
            if (--nextT == 0) {
                if (area == 0 && onKitchenDone != null) { onKitchenDone.run(); return; }   // pause: go to the closet
                area++;
                if (area >= AREAS.length) { win(); return; }
                loadArea(); timerStart(TIME, 25);
            }
            return;
        }
        if (timerStep()) {                                           // too slow: this place starts over
            banner(Lang.tr("Too slow! Try again."), 0xFF8A7A, 70);
            loadArea(); timerStart(TIME, 60);
        }
    }

    private Item itemAt(double x, double y) {
        for (int i = items.size() - 1; i >= 0; i--) {
            Item it = items.get(i);
            double[] s = SIZE[it.type]; double k = it.packed ? PACK : 1;
            if (Math.abs(x - it.x) < s[0] * k / 2 + 8 && Math.abs(y - it.y) < s[1] * k / 2 + 8) return it;
        }
        return null;
    }
    /** Is (x,y) over the bag? */
    private static boolean overBag(double x, double y) { return x > BAG.x + 10 && x < BAG.x + BAG.width - 10 && y > BAG.y + 50 && y < BAG.y + BAG.height - 50; }
    private int freeCell() {
        boolean[] used = new boolean[CELLS];
        for (Item k : kept) used[k.slot] = true;
        for (Item k : items) if (k.packed && k != drag) used[k.slot] = true;
        for (int c = 0; c < CELLS; c++) if (!used[c]) return c;
        return -1;
    }

    @Override protected void onPress(double x, double y) {
        if (timerReady() || nextT > 0) return;
        if (nextBtn.contains((int) x, (int) y)) { check(); return; }
        Item it = itemAt(x, y);
        if (it == null) return;
        it.packed = false;                                           // picking it up (also out of the bag)
        drag = it; dox = x - it.x; doy = y - it.y;
        items.remove(it); items.add(it);
    }
    @Override protected void onMove(double x, double y) { if (drag != null) { drag.x = x - dox; drag.y = y - doy; } }
    @Override protected void onRelease() {
        if (drag == null) return;
        Item it = drag; drag = null;
        if (overBag(it.x, it.y) || overBag(mx, my)) {                 // dropped in the bag: it goes into the next free spot
            int c = freeCell();
            if (c >= 0) {
                it.packed = true; it.slot = c; it.tx = CELL[c][0]; it.ty = CELL[c][1];
                if (weight() > LIMIT) { bagShake = 20; banner(Lang.tr("Too heavy! Take something out."), 0xFF8A7A, 60); }
                return;
            }
            bagShake = 20; banner(Lang.tr("The bag is full!"), 0xFF8A7A, 50);
        }
        it.packed = false; it.slot = -1;
        it.tx = it.hx; it.ty = it.hy;                                 // back to the table / shelf
    }

    /** NEXT / DONE: is this place packed right? */
    private void check() {
        boolean junk = false, missing = false;
        for (Item it : items) { if (it.packed && !NEED[it.type]) junk = true; if (!it.packed && NEED[it.type]) missing = true; }
        if (weight() > LIMIT) { bagShake = 20; banner(Lang.tr("Too heavy! Take something out."), 0xFF8A7A, 80); }
        else if (junk) banner(Lang.tr("Take out the things you don't need."), 0xFF8A7A, 80);
        else if (missing) banner(Lang.tr("Something important is still missing."), 0xFFD060, 80);
        else {
            for (Item it : items) if (it.packed) { packedKg += KG[it.type]; kept.add(it); }   // these stay in the bag till the end
            items.clear();
            nextT = 55;
            if (area + 1 < AREAS.length) banner(Lang.tr("Kitchen done! Now go to the closet in the Bedroom."), 0x7CE07C, 50);
        }
    }

    // ---------------- drawing ----------------
    @Override protected void drawScene(Graphics2D g) {
        g.setColor(new Color(0xF9CFE0)); g.fillRect(0, 0, W, H);                          // pink background
        for (int i = 0; i < 14; i++) for (int j = 0; j < 8; j++) if ((i + j) % 2 == 0) Art.ova(g, 0xFFFFFF, 60, i * 72 + 20, j * 72 + 24, 10, 10);   // polka dots
        drawPlace(g);
        drawBag(g);
        for (Item it : kept) icon(g, it.type, it.x + shake(), it.y, PACK);               // packed earlier: still in the bag
        for (Item it : items) if (it != drag) icon(g, it.type, it.x + (it.packed ? shake() : 0), it.y, it.packed ? PACK : 1);
        if (drag != null) { Art.ova(g, 0x000000, 50, drag.x - 30, drag.y + SIZE[drag.type][1] / 2, 60, 12); icon(g, drag.type, drag.x, drag.y, 1.08); }
        for (Item it : items) if (!it.packed) {
            boolean home = Math.abs(it.x - it.hx) < 3 && Math.abs(it.y - it.hy) < 3;
            if (!home && it != drag) continue;
            g.setFont(new Font("SansSerif", Font.BOLD, 12));
            String nm = Lang.tr(NAMES[it.type]);
            double w = g.getFontMetrics().stringWidth(nm) + 14, ty = it.y + SIZE[it.type][1] / 2 + 8;
            Art.rra(g, 0x1A2030, 180, it.x - w / 2, ty, w, 18, 9);
            ctext(g, nm, it.x, ty + 13, 12, true, 0xFFFFFF);
            weightBadge(g, it.x + SIZE[it.type][0] / 2 + 4, it.y - SIZE[it.type][1] / 2 - 2, KG[it.type]);
        }
        // place name, weight meter, NEXT / DONE
        double lw = 250;
        Art.rra(g, 0x1A2030, 200, 20, 100, lw, 34, 14);
        ctext(g, Lang.f("%d/%d: %s", Math.min(area + 1, AREAS.length), AREAS.length, Lang.tr(AREAS[Math.min(area, AREAS.length - 1)])), 20 + lw / 2, 123, 16, true, 0xFFE060);
        int w = weight(); boolean over = w > LIMIT;
        double mx0 = BAG.x + 30, my0 = 468, mw = BAG.width - 60, mh = 18;
        g.setColor(Color.WHITE); g.fill(new RoundRectangle2D.Double(mx0 - 3, my0 - 3, mw + 6, mh + 6, 12, 12));
        Art.rr(g, 0x4A5058, mx0, my0, mw, mh, 10);
        if (w > 0) Art.rr(g, over ? 0xE84040 : w == LIMIT ? 0xF0B030 : 0x3CC060, mx0, my0, Math.max(10, Math.min(mw, mw * w / (double) LIMIT)), mh, 10);
        ctext(g, Lang.f("Weight: %d / %d kg", w, LIMIT), mx0 + mw / 2, my0 + 14, 13, true, 0xFFFFFF);
        boolean hov = nextBtn.contains((int) mx, (int) my);
        g.setColor(Color.WHITE); g.fill(new RoundRectangle2D.Double(nextBtn.x - 3, nextBtn.y - 3, nextBtn.width + 6, nextBtn.height + 6, 20, 20));
        g.setPaint(new GradientPaint(0, nextBtn.y, new Color(hov ? 0xA4F060 : 0x8EE24A), 0, nextBtn.y + nextBtn.height, new Color(0x3FA81A)));
        g.fill(new RoundRectangle2D.Double(nextBtn.x, nextBtn.y, nextBtn.width, nextBtn.height, 16, 16));
        octext(g, Lang.tr(area + 1 < AREAS.length ? "NEXT" : "DONE"), nextBtn.x + nextBtn.width / 2.0, nextBtn.y + 29, 20, 0xFFFFFF);
        timerDraw(g);
    }
    private double shake() { return bagShake > 0 ? Math.sin(bagShake * 1.6) * 5 : 0; }

    private static void weightBadge(Graphics2D g, double x, double y, int kg) {
        Art.ov(g, 0xF0B030, x - 13, y - 11, 26, 22); Art.outline(g, 0x9A6000, x - 13, y - 11, 26, 22, 22);
        ctext(g, kg + "kg", x, y + 4, 10, true, 0x5A3400);
    }

    /** Where the items are: kitchen table, open cabinet or open drawer. */
    private void drawPlace(Graphics2D g) {
        if (area == 0) {                                             // kitchen table
            g.setPaint(new GradientPaint(0, 150, new Color(0xD2A46C), 0, H, new Color(0x9C6A3A))); g.fill(new RoundRectangle2D.Double(30, 150, 540, 380, 20, 20));
            for (int i = 0; i < 6; i++) Art.ln(g, 0x8A5A30, 1.6f, 30, 200 + i * 60, 570, 200 + i * 60);
        } else {                                                     // open cabinet / closet with three shelves
            boolean closet = area >= 1;
            Art.rr(g, closet ? 0x5A3A5A : 0x6A4228, 40, 128, 520, 410, 8);
            Art.rr(g, closet ? 0xF0E6F4 : 0xF4EAD8, 60, 140, 480, 400, 4);
            for (double sy : new double[]{240, 396}) { Art.rr(g, closet ? 0xB89AC0 : 0xC8A070, 60, sy, 480, 12, 2); Art.ln(g, 0x000000, 1f, 60, sy + 12, 540, sy + 12); }
            Art.rr(g, closet ? 0x7A5A80 : 0x8A5A36, 0, 128, 44, 410, 4); Art.rr(g, closet ? 0x7A5A80 : 0x8A5A36, 556, 128, 44, 410, 4);   // open doors
        }
    }

    /** Open red tote bag seen from above (like the design), with the dashed shapes of this place's items. */
    private void drawBag(Graphics2D g) {
        double sh = shake(), cx = BAG.x + BAG.width / 2.0 + sh;
        Art.ova(g, 0x000000, 50, BAG.x + 10 + sh, BAG.y + 60, BAG.width - 20, BAG.height - 90);
        // handles (loops at the top and bottom)
        g.setStroke(new BasicStroke(16f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(0x6A1414)); g.draw(new Arc2D.Double(cx - 62, BAG.y, 124, 110, 10, 160, Arc2D.OPEN)); g.draw(new Arc2D.Double(cx - 62, BAG.y + BAG.height - 110, 124, 110, 190, 160, Arc2D.OPEN));
        g.setStroke(new BasicStroke(11f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(0xD83030)); g.draw(new Arc2D.Double(cx - 62, BAG.y, 124, 110, 10, 160, Arc2D.OPEN)); g.draw(new Arc2D.Double(cx - 62, BAG.y + BAG.height - 110, 124, 110, 190, 160, Arc2D.OPEN));
        g.setStroke(new BasicStroke(1f));
        // body: a wide lens shape, pointed at the zip ends left and right
        Path2D body = new Path2D.Double();
        double l = BAG.x + sh, r = BAG.x + BAG.width + sh, t = BAG.y + 46, bt = BAG.y + BAG.height - 46, my = (t + bt) / 2;
        body.moveTo(l, my); body.quadTo(l + 18, t + 18, l + 74, t); body.quadTo(cx, t - 14, r - 74, t); body.quadTo(r - 18, t + 18, r, my);
        body.quadTo(r - 18, bt - 18, r - 74, bt); body.quadTo(cx, bt + 14, l + 74, bt); body.quadTo(l + 18, bt - 18, l, my); body.closePath();
        g.setColor(new Color(0x6A1010)); g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(body); g.setStroke(new BasicStroke(1f));
        g.setColor(new Color(0xE03A3A)); g.fill(body);
        Art.ln(g, 0xB02424, 2f, l + 22, my - 24, l + 74, t + 12);                                     // zip line
        Art.ln(g, 0xB02424, 2f, r - 22, my - 24, r - 74, t + 12);
        Art.rr(g, 0x6A1010, l + 8, my - 9, 14, 18, 4); Art.rr(g, 0xF06A6A, l + 10, my - 7, 10, 14, 3);  // zip pullers
        Art.rr(g, 0x6A1010, r - 22, my - 9, 14, 18, 4); Art.rr(g, 0xF06A6A, r - 20, my - 7, 10, 14, 3);
        // the opening
        Path2D op = new Path2D.Double();                                                    // the opening: a soft trapezoid, darker inside
        op.moveTo(IN_X + 6 + sh, IN_Y); op.quadTo(cx, IN_Y - 10, IN_X + IN_W - 6 + sh, IN_Y); op.lineTo(IN_X + IN_W + sh, IN_Y + IN_H);
        op.quadTo(cx, IN_Y + IN_H + 8, IN_X + sh, IN_Y + IN_H); op.closePath();
        g.setColor(new Color(0x6A1010)); g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(op); g.setStroke(new BasicStroke(1f));
        g.setColor(new Color(0xC42A2A)); g.fill(op);
        Art.rr(g, 0xCE3434, IN_X + 22 + sh, IN_Y + 22, IN_W - 44, IN_H - 40, 8);
        Art.ln(g, 0x9A1E1E, 2f, IN_X + 6 + sh, IN_Y + 2, IN_X + 22 + sh, IN_Y + 22); Art.ln(g, 0x9A1E1E, 2f, IN_X + IN_W - 6 + sh, IN_Y + 2, IN_X + IN_W - 22 + sh, IN_Y + 22);
        Art.ln(g, 0x9A1E1E, 2f, IN_X + sh, IN_Y + IN_H, IN_X + 22 + sh, IN_Y + IN_H - 18); Art.ln(g, 0x9A1E1E, 2f, IN_X + IN_W + sh, IN_Y + IN_H, IN_X + IN_W - 22 + sh, IN_Y + IN_H - 18);
        if (drag != null && (overBag(drag.x, drag.y) || overBag(mx, my))) {              // drop here
            g.setColor(new Color(0x7CF09A)); g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(op); g.setStroke(new BasicStroke(1f));
        }
    }

    /** Item pictures (from the design sheet), drawn centred on (cx, cy). */
    private static void icon(Graphics2D g, int type, double cx, double cy, double s) {
        AffineTransform o = g.getTransform(); g.translate(cx, cy); g.scale(s, s);
        final int K = 0x22242C;                                          // outline colour
        switch (type) {
            case 0: { // biscuit pack: green, black top with "BISCUIT.", a round biscuit
                g.setColor(new Color(K)); g.fillPolygon(new int[]{-44, 44, 40, 44, -44, -40}, new int[]{-28, -28, 0, 28, 28, 0}, 6);
                g.setColor(new Color(0x48A860)); g.fillPolygon(new int[]{-41, 41, 37, 41, -41, -37}, new int[]{-25, -25, 0, 25, 25, 0}, 6);
                Art.rr(g, 0x3A2418, -38, -24, 76, 18, 2);
                g.setFont(new Font("SansSerif", Font.BOLD, 13)); g.setColor(Color.WHITE); g.drawString("BISCUIT.", -31f, -10f);
                Art.ov(g, 0x8A5A20, -18, -4, 36, 22); Art.ov(g, 0xE0A848, -16, -6, 32, 20);
                for (int i = 0; i < 5; i++) for (int j = 0; j < 3; j++) Art.ov(g, 0xB07A30, -10 + i * 5, -2 + j * 5, 2, 2);
                break;
            }
            case 1: // two water bottles
                bottle(g, -15, 4, -0.08); bottle(g, 16, 2, 0.18); break;
            case 2: { // stack of three cans (fish, tomato, peas)
                can(g, -18, 12, 0xE04A3A); can(g, 18, 12, 0xB8D060); can(g, 0, -16, 0xE88A30); break;
            }
            case 3: // frying pan
                Art.rr(g, K, 12, -6, 46, 12, 6); Art.rr(g, 0x4A505A, 14, -4, 42, 8, 4); Art.ov(g, K, 48, -3, 6, 6);
                Art.ov(g, K, -50, -22, 66, 44); Art.ov(g, 0x5A606A, -48, -20, 62, 40); Art.ov(g, 0x30343C, -42, -15, 50, 30); Art.ova(g, 0xFFFFFF, 50, -38, -12, 22, 8);
                g.translate(4, 0); break;
            case 4: { // raw meat in a plastic tray
                Art.rr(g, 0x7A8AA0, -43, -30, 86, 60, 10); Art.rr(g, 0xD8E4F0, -40, -27, 80, 54, 8);
                Art.rr(g, 0x6A1A1A, -32, -18, 64, 38, 10); Art.rr(g, 0xC83A3A, -30, -16, 60, 34, 9);
                Art.ln(g, 0xF4D4D0, 3f, -26, -6, 24, -10); Art.ln(g, 0xF4D4D0, 3f, -24, 6, 26, 2); Art.ln(g, 0xA82424, 2f, -20, 0, 16, -4);
                g.setColor(new Color(255, 255, 255, 140)); g.setStroke(new BasicStroke(1.4f));
                for (int i = 0; i < 4; i++) g.draw(new Line2D.Double(-36 + i * 20, -24, -20 + i * 18, 22));
                g.setStroke(new BasicStroke(1f));
                break;
            }
            case 5: // flashlight, standing up
                Art.rr(g, K, -12, -26, 24, 70, 8); Art.rr(g, 0x4A505A, -10, -24, 20, 66, 6); Art.rr(g, 0xE04040, -3, -6, 6, 14, 2);
                Art.rr(g, K, -17, -44, 34, 22, 6); Art.rr(g, 0x6A707A, -15, -42, 30, 18, 5); Art.ov(g, K, -15, -48, 30, 12); Art.ov(g, 0xF4E890, -13, -47, 26, 9);
                break;
            case 6: // red first aid case
                Art.rr(g, K, -14, -36, 28, 12, 5); Art.rr(g, 0x404650, -11, -33, 22, 7, 3);
                Art.rr(g, K, -43, -26, 86, 58, 12); Art.rr(g, 0xE03A3A, -41, -24, 82, 54, 10); Art.rr(g, 0xC02A2A, -41, 16, 82, 14, 8);
                Art.ov(g, 0xC83030, -20, -18, 40, 40); Art.rr(g, 0xFFFFFF, -5, -13, 10, 30, 2); Art.rr(g, 0xFFFFFF, -15, -3, 30, 10, 2);
                break;
            case 7: // radio
                Art.ln(g, K, 3f, -12, -30, 4, -44); Art.rr(g, K, -26, -34, 52, 10, 4); Art.rr(g, 0x3A5A9A, -24, -32, 48, 6, 3);
                Art.rr(g, K, -43, -26, 86, 56, 8); Art.rr(g, 0xE8704A, -41, -24, 82, 52, 7); Art.rr(g, 0xF4C870, -37, -20, 74, 44, 5);
                Art.rr(g, 0xF4F0E0, -33, -17, 46, 9, 2); Art.ln(g, 0x6A707A, 1.4f, -30, -13, 8, -13);
                for (int i = 0; i < 4; i++) Art.rr(g, 0xC84A3A, -33, -3 + i * 6, 22, 3, 1);
                Art.ov(g, K, 2, -6, 28, 28); Art.ov(g, 0x2A3A5A, 4, -4, 24, 24); Art.ov(g, K, 22, -18, 9, 9);
                break;
            case 8: { // red whistle on a cord
                g.setColor(new Color(0xE04A4A)); g.setStroke(new BasicStroke(2f)); g.draw(new Ellipse2D.Double(14, -16, 14, 18)); g.setStroke(new BasicStroke(1f));
                Art.rr(g, K, -28, -12, 40, 22, 10); Art.rr(g, 0xE83A3A, -26, -10, 36, 18, 8);
                Art.ov(g, K, -30, -6, 24, 24); Art.ov(g, 0xE83A3A, -28, -4, 20, 20); Art.ov(g, 0xB02020, -20, -2, 6, 6);
                Art.ln(g, 0xF48A8A, 2f, -20, -6, 4, -6);
                break;
            }
            case 9: // white candle
                Art.ln(g, K, 1.6f, 0, -36, 0, -30);
                Art.rr(g, K, -11, -31, 22, 66, 4); Art.rr(g, 0xF4ECD8, -9, -29, 18, 62, 3); Art.ova(g, 0xFFFFFF, 160, -6, -24, 4, 50); Art.rr(g, 0xD8CCB0, 3, -29, 6, 62, 2);
                break;
            case 10: { // TV remote
                Art.rr(g, K, -15, -43, 30, 86, 10); Art.rr(g, 0x3A3E48, -13, -41, 26, 82, 8);
                Art.ov(g, 0xE03A3A, -8, -36, 6, 6);
                for (int i = 0; i < 4; i++) for (int j = 0; j < 3; j++) Art.rr(g, 0x8A909A, -9 + j * 7, -26 + i * 7, 4, 4, 1);
                Art.ov(g, 0x6A707A, -8, 4, 16, 16); Art.ov(g, 0x3A3E48, -3, 9, 6, 6);
                Art.ov(g, 0xE03A3A, -9, 26, 4, 4); Art.ov(g, 0x58B058, -3, 26, 4, 4); Art.ov(g, 0xF0C020, 3, 26, 4, 4); Art.ov(g, 0x3A86D8, 9 - 4, 31, 4, 4);
                break;
            }
            case 11: // measuring tape
                Art.ln(g, K, 9f, 10, 10, 32, 22); Art.ln(g, 0xF4D040, 6f, 10, 10, 32, 22);
                for (int i = 0; i < 4; i++) Art.ln(g, K, 1f, 14 + i * 5, 10 + i * 3, 13 + i * 5, 13 + i * 3);
                Art.rr(g, K, -26, -24, 46, 46, 14); Art.rr(g, 0xF0C020, -24, -22, 42, 42, 12);
                Art.ov(g, K, -20, -18, 30, 30); Art.ov(g, 0x3A3E48, -17, -15, 24, 24); Art.ov(g, 0xF0C020, -9, -7, 8, 8);
                break;
            case 12: { // folded clothes stack (blue polo on top)
                int[] cols = {0x1E3A7A, 0x2A8A5A, 0xF0B830, 0xF4F0E8};
                for (int i = 0; i < 4; i++) { double y0 = 26 - i * 11; Art.rr(g, K, -40, y0 - 6, 80, 14, 5); Art.rr(g, cols[i], -38, y0 - 4, 76, 10, 4); }
                Art.rr(g, K, -40, -28, 80, 24, 7); Art.rr(g, 0x2A6AC8, -38, -26, 76, 20, 6);
                g.setColor(new Color(0x1E4A9A)); g.fillPolygon(new int[]{-10, 0, 10, 6, 0, -6}, new int[]{-26, -18, -26, -26, -21, -26}, 6);
                Art.ov(g, 0xFFFFFF, -2, -16, 4, 4); Art.ov(g, 0xFFFFFF, -2, -10, 4, 4);
                break;
            }
            case 13: { // yellow folder with a paper sticking out
                Art.rr(g, 0xE03A5A, -34, -30, 64, 56, 4); Art.rr(g, 0x4A70C8, -30, -28, 62, 54, 4);
                Art.rr(g, K, -26, -36, 52, 40, 4); Art.rr(g, 0xF4F8FF, -24, -34, 48, 36, 3);
                Art.ov(g, 0x7A9AC8, -20, -30, 9, 9); Art.ln(g, 0xF0B830, 2.4f, -8, -27, 16, -27); Art.ln(g, 0xF0B830, 2.4f, -8, -20, 18, -20);
                g.setColor(new Color(K)); g.fillPolygon(new int[]{-40, -10, -4, 40, 36, -36}, new int[]{-12, -12, -6, -6, 33, 33}, 6);
                g.setColor(new Color(0xF8B830)); g.fillPolygon(new int[]{-38, -11, -5, 38, 34, -34}, new int[]{-10, -10, -4, -4, 31, 31}, 6);
                Art.rr(g, 0xFFF0D0, 8, 12, 20, 9, 3);
                break;
            }
            case 14: { // toiletry pouch: toothpaste, mouthwash, toothbrush
                Art.rr(g, K, -33, -39, 66, 78, 10); Art.rr(g, 0x6A70C8, -31, -37, 62, 74, 9); Art.rr(g, 0xA8D8F0, -26, -30, 52, 62, 6);
                g.setColor(new Color(0x2A8A9A)); g.setStroke(new BasicStroke(2f)); g.draw(new Line2D.Double(-28, -34, 28, -34)); g.setStroke(new BasicStroke(1f));
                Art.rr(g, K, -21, -18, 14, 46, 3); Art.rr(g, 0x2A6A4A, -19, -16, 10, 42, 2); Art.rr(g, 0x1A3A2A, -17, -22, 6, 6, 1);
                Art.rr(g, K, -4, 0, 16, 28, 4); Art.rr(g, 0x7AB040, -2, 2, 12, 24, 3); Art.rr(g, 0x4A7A20, 0, -5, 8, 7, 2);
                Art.rr(g, 0x2A6A4A, 15, -22, 4, 50, 2); Art.rr(g, 0xF0F0F0, 14, -24, 6, 12, 1);
                break;
            }
            case 15: { // fake eyelashes in a pink case
                Art.rr(g, K, -34, -19, 68, 38, 8); Art.rr(g, 0xF4A8C8, -32, -17, 64, 34, 7); Art.rr(g, 0xFFE0EC, -27, -12, 54, 24, 5);
                for (int side = -1; side <= 1; side += 2) {
                    g.setColor(new Color(0x111111)); g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g.draw(new Arc2D.Double(side * 12 - 10, -6, 20, 14, 10, 160, Arc2D.OPEN));
                    g.setStroke(new BasicStroke(1.2f));
                    for (int i = 0; i < 6; i++) { double a = Math.PI * (0.15 + i * 0.14); g.draw(new Line2D.Double(side * 12 + Math.cos(a) * 9, 1 - Math.sin(a) * 6, side * 12 + Math.cos(a) * 13, -3 - Math.sin(a) * 10)); }
                }
                g.setStroke(new BasicStroke(1f));
                break;
            }
            case 16: // fuzzy pink slippers
                for (int k = 0; k < 2; k++) {
                    double ox = -20 + k * 26, oy = -6 + k * 8;
                    Art.rr(g, K, ox - 20, oy - 16, 44, 30, 14); Art.rr(g, 0xE8788A, ox - 18, oy - 14, 40, 26, 12);
                    for (int i = 0; i < 6; i++) Art.ov(g, 0xF8B4C8, ox - 14 + i * 5.5, oy - 18 + (i % 2) * 3, 12, 12);
                }
                break;
            case 17: // bath sponge on a string
                g.setColor(new Color(0x8A909A)); g.setStroke(new BasicStroke(2f)); g.draw(new Ellipse2D.Double(-6, -34, 12, 18)); g.setStroke(new BasicStroke(1f));
                for (int i = 0; i < 9; i++) { double a = i * 0.7, rr = i == 0 ? 0 : 12; Art.ov(g, 0x3A8A8A, Math.cos(a) * rr - 12, Math.sin(a) * rr - 6, 24, 22); }
                for (int i = 0; i < 9; i++) { double a = i * 0.7, rr = i == 0 ? 0 : 12; Art.ov(g, 0x8AD8D0, Math.cos(a) * rr - 10, Math.sin(a) * rr - 4, 20, 18); }
                break;
            case 19: // ice cream tub
                Art.rr(g, K, -26, -14, 52, 40, 8); Art.rr(g, 0xF4F0E8, -24, -12, 48, 36, 7); Art.rr(g, 0x8A5A3A, -24, -2, 48, 14, 0);
                Art.ov(g, K, -26, -28, 52, 22); Art.ov(g, 0xF8B8D0, -24, -27, 48, 18); Art.ov(g, 0xFFE0EC, -14, -25, 20, 8);
                g.setFont(new Font("SansSerif", Font.BOLD, 9)); g.setColor(Color.WHITE); g.drawString("ICE CREAM", -23f, 8f);
                break;
            case 20: // toaster
                Art.rr(g, K, -37, -24, 74, 50, 14); Art.rr(g, 0xC8CCD4, -35, -22, 70, 46, 12); Art.rr(g, K, -22, -24, 16, 6, 2); Art.rr(g, K, 6, -24, 16, 6, 2);
                Art.ova(g, 0xFFFFFF, 140, -28, -14, 34, 6); Art.rr(g, K, 30, -4, 9, 12, 2); Art.rr(g, 0x8A909A, -35, 14, 70, 8, 6);
                break;
            case 21: // soda bottle
                Art.rr(g, K, -15, -26, 30, 66, 9); Art.rr(g, 0x8A3A1E, -13, -24, 26, 62, 8); Art.rr(g, 0xE03A3A, -13, -6, 26, 18, 0);
                g.setFont(new Font("SansSerif", Font.BOLD, 8)); g.setColor(Color.WHITE); g.drawString("SODA", -11f, 6f);
                Art.rr(g, K, -7, -40, 14, 16, 3); Art.rr(g, 0xE03A3A, -5, -38, 10, 8, 2); Art.ova(g, 0xFFFFFF, 120, -9, -20, 4, 50);
                break;
            case 22: // hair dryer
                Art.rr(g, K, -37, -28, 54, 30, 14); Art.rr(g, 0xE87AB0, -35, -26, 50, 26, 12); Art.rr(g, K, 12, -26, 22, 26, 5); Art.rr(g, 0xC85A90, 14, -24, 18, 22, 4);
                Art.rr(g, K, -18, -4, 18, 36, 7); Art.rr(g, 0xE87AB0, -16, -4, 14, 34, 6); Art.rr(g, 0x30343C, -15, 22, 12, 4, 1);
                break;
            case 23: // game console
                Art.rr(g, K, -37, -19, 74, 38, 18); Art.rr(g, 0x3A3E48, -35, -17, 70, 34, 16);
                Art.ov(g, 0x6E7884, -26, -8, 14, 14); Art.ov(g, 0xE05A48, 14, -10, 7, 7); Art.ov(g, 0x58B058, 21, -3, 7, 7); Art.ov(g, 0x4A8AD8, 7, -3, 7, 7); Art.ov(g, 0xF0C020, 14, 4, 7, 7);
                break;
            case 24: // perfume
                Art.rr(g, K, -20, -12, 40, 42, 10); Art.rr(g, 0xC08AE0, -18, -10, 36, 38, 9); Art.ova(g, 0xFFFFFF, 130, -12, -5, 8, 24);
                Art.rr(g, K, -8, -22, 16, 12, 2); Art.rr(g, 0xE0C060, -6, -20, 12, 9, 2); Art.rr(g, K, -6, -30, 12, 9, 2);
                break;
            case 25: // high heels
                for (int k = 0; k < 2; k++) {
                    double ox = -14 + k * 26, oy = k * 6;
                    g.setColor(new Color(K)); g.fillPolygon(new int[]{(int) ox - 26, (int) ox + 4, (int) ox + 16, (int) ox + 18, (int) ox + 8, (int) ox - 24}, new int[]{(int) oy + 6, (int) oy - 4, (int) oy - 22, (int) oy + 18, (int) oy + 18, (int) oy + 14}, 6);
                    g.setColor(new Color(0xD02A4A)); g.fillPolygon(new int[]{(int) ox - 23, (int) ox + 4, (int) ox + 14, (int) ox + 15, (int) ox + 7, (int) ox - 21}, new int[]{(int) oy + 7, (int) oy - 2, (int) oy - 18, (int) oy + 2, (int) oy + 9, (int) oy + 12}, 6);
                    Art.rr(g, K, ox + 12, oy - 2, 5, 22, 1);
                }
                break;
            case 26: // laptop
                Art.rr(g, K, -40, -29, 80, 46, 5); Art.rr(g, 0x6A707A, -38, -27, 76, 42, 4); Art.rr(g, 0x3A86D8, -34, -23, 68, 34, 2);
                Art.ova(g, 0xFFFFFF, 90, -30, -20, 26, 8);
                Art.rr(g, K, -44, 15, 88, 12, 4); Art.rr(g, 0xB8BCC4, -42, 16, 84, 9, 3); Art.rr(g, 0x8A909A, -10, 18, 20, 4, 2);
                break;
            case 27: // batteries
                for (int i = 0; i < 3; i++) { double bx = -24 + i * 17; Art.rr(g, K, bx - 1.5, -20.5, 17, 43, 4); Art.rr(g, 0xE0A020, bx, -19, 14, 40, 3); Art.rr(g, 0x30343C, bx, -19, 14, 13, 3); Art.rr(g, K, bx + 3, -25, 8, 6, 1); }
                break;
            case 28: // medicine: pill bottle + blister pack
                Art.rr(g, K, -26, -10, 30, 40, 5); Art.rr(g, 0xF4F4F4, -24, -8, 26, 36, 4); Art.rr(g, 0xF08A20, -24, 2, 26, 14, 0);
                Art.rr(g, K, -27, -20, 32, 12, 3); Art.rr(g, 0xF4F4F4, -25, -18, 28, 8, 2);
                Art.rr(g, K, 4, -30, 24, 44, 4); Art.rr(g, 0xC8CCD4, 6, -28, 20, 40, 3);
                for (int i = 0; i < 3; i++) for (int j = 0; j < 2; j++) Art.ov(g, 0xE04A6A, 8 + j * 9, -24 + i * 12, 8, 8);
                break;
            case 29: // can opener
                Art.ln(g, K, 10f, -34, 4, 6, -2); Art.ln(g, 0xE04A3A, 6f, -34, 4, 6, -2);
                Art.ln(g, K, 10f, -34, 14, 6, 6); Art.ln(g, 0xE04A3A, 6f, -34, 14, 6, 6);
                Art.ov(g, K, 2, -10, 26, 26); Art.ov(g, 0xB8BCC4, 4, -8, 22, 22); Art.ov(g, K, 11, -1, 8, 8);
                Art.rr(g, K, 22, -6, 14, 8, 2); Art.rr(g, 0xB8BCC4, 23, -5, 12, 6, 2);
                break;
            case 30: { // yellow raincoat
                g.setColor(new Color(K)); g.fillPolygon(new int[]{-12, 12, 34, 30, 20, 20, -20, -20, -30, -34}, new int[]{-34, -34, -14, 4, 0, 34, 34, 0, 4, -14}, 10);
                g.setColor(new Color(0xF4D030)); g.fillPolygon(new int[]{-10, 10, 31, 28, 18, 18, -18, -18, -28, -31}, new int[]{-32, -32, -13, 1, -3, 32, 32, -3, 1, -13}, 10);
                Art.ov(g, K, -12, -40, 24, 18); Art.ov(g, 0xE8C020, -10, -38, 20, 14);
                Art.ln(g, K, 2f, 0, -24, 0, 32); for (int i = 0; i < 3; i++) Art.ov(g, K, 2, -14 + i * 14, 5, 5);
                break;
            }
            case 31: // folded blanket
                Art.rr(g, K, -42, -24, 84, 50, 10); Art.rr(g, 0x3A8A8A, -40, -22, 80, 46, 9);
                for (int i = 0; i < 3; i++) Art.ln(g, 0x2A6A6A, 2f, -40, -8 + i * 12, 40, -8 + i * 12);
                for (int i = 0; i < 6; i++) Art.ln(g, 0xF4E8C8, 2f, -40 + i * 16, -22, -40 + i * 16, 24);
                break;
            case 32: // cash in a wallet
                Art.rr(g, K, -30, -24, 50, 30, 3); Art.rr(g, 0x7AC07A, -28, -22, 46, 26, 2); Art.ov(g, 0x4A9A4A, -12, -16, 14, 14);
                Art.rr(g, K, -36, -10, 72, 34, 8); Art.rr(g, 0x8A5A30, -34, -8, 68, 30, 7); Art.rr(g, 0x6A4220, 12, -2, 22, 16, 4); Art.ov(g, 0xE0C060, 22, 4, 6, 6);
                break;
            case 33: // power bank
                Art.rr(g, K, -20, -36, 40, 72, 9); Art.rr(g, 0x3A3E48, -18, -34, 36, 68, 8);
                for (int i = 0; i < 4; i++) Art.rr(g, i < 3 ? 0x58E070 : 0x5A606A, -10 + i * 6, -24, 4, 8, 1);
                Art.rr(g, K, -6, 30, 12, 8, 2); Art.ln(g, 0xF0C020, 2.4f, 2, -6, -3, 4); Art.ln(g, 0xF0C020, 2.4f, -3, 4, 3, 4); Art.ln(g, 0xF0C020, 2.4f, 3, 4, -2, 14);
                break;
            case 34: // face masks
                for (int k = 0; k < 2; k++) {
                    double ox = -10 + k * 18, oy = -6 + k * 10;
                    g.setColor(new Color(0x6A9AC8)); g.setStroke(new BasicStroke(1.6f)); g.draw(new Ellipse2D.Double(ox - 34, oy - 8, 14, 16)); g.draw(new Ellipse2D.Double(ox + 20, oy - 8, 14, 16)); g.setStroke(new BasicStroke(1f));
                    Art.rr(g, K, ox - 22, oy - 14, 44, 28, 8); Art.rr(g, 0x9AD0F0, ox - 20, oy - 12, 40, 24, 7);
                    for (int i = 0; i < 3; i++) Art.ln(g, 0x6A9AC8, 1.4f, ox - 18, oy - 6 + i * 6, ox + 18, oy - 6 + i * 6);
                }
                break;
            case 35: // blender
                Art.rr(g, K, -22, 20, 44, 24, 5); Art.rr(g, 0xE04A3A, -20, 22, 40, 20, 4); Art.ov(g, 0xF4F4F4, -4, 27, 8, 8);
                g.setColor(new Color(K)); g.fillPolygon(new int[]{-20, 20, 14, -14}, new int[]{-38, -38, 20, 20}, 4);
                g.setColor(new Color(0xDCEEF8)); g.fillPolygon(new int[]{-18, 18, 12, -12}, new int[]{-36, -36, 18, 18}, 4);
                Art.rra(g, 0xF08AB0, 220, -14, -6, 28, 22, 4); Art.rr(g, K, -20, -44, 40, 9, 3);
                break;
            case 36: // birthday cake
                Art.rr(g, K, -38, -10, 76, 40, 6); Art.rr(g, 0xF4D8B0, -36, -8, 72, 36, 5); Art.rr(g, 0xF08AB0, -36, -8, 72, 12, 5);
                for (int i = 0; i < 5; i++) Art.ov(g, 0xF08AB0, -36 + i * 15, 0, 12, 10);
                for (int i = 0; i < 3; i++) { Art.rr(g, 0x3A86D8, -16 + i * 14, -26, 5, 18, 1); Art.ov(g, 0xF0C020, -17 + i * 14, -33, 7, 9); }
                break;
            case 37: // board game
                Art.rr(g, K, -42, -28, 84, 56, 5); Art.rr(g, 0x2A7A4A, -40, -26, 80, 52, 4); Art.rr(g, 0xF4E8C0, -32, -18, 64, 36, 3);
                for (int i = 0; i < 4; i++) for (int j = 0; j < 3; j++) if ((i + j) % 2 == 0) Art.rr(g, 0xE05A48, -30 + i * 15, -16 + j * 11, 14, 10, 1);
                Art.rr(g, 0xF4F4F4, 18, 4, 12, 12, 2); Art.ov(g, K, 22, 8, 4, 4);
                break;
            case 38: // makeup kit
                Art.rr(g, K, -37, -22, 74, 48, 8); Art.rr(g, 0xF0A0C0, -35, -20, 70, 44, 7);
                Art.ov(g, 0xD04A6A, -28, -12, 18, 18); Art.ov(g, 0xC89A70, -6, -12, 18, 18); Art.ov(g, 0x8A5AC8, 16, -12, 14, 14);
                Art.rr(g, K, -26, 10, 40, 8, 3); Art.rr(g, 0xE03A5A, 18, 6, 8, 16, 2);
                break;
            case 39: // sunglasses
                Art.ln(g, K, 4f, -6, -6, 6, -6);
                Art.rr(g, K, -40, -14, 36, 26, 10); Art.rr(g, 0x2A2E3A, -38, -12, 32, 22, 9); Art.ova(g, 0xFFFFFF, 90, -34, -10, 10, 6);
                Art.rr(g, K, 4, -14, 36, 26, 10); Art.rr(g, 0x2A2E3A, 6, -12, 32, 22, 9); Art.ova(g, 0xFFFFFF, 90, 10, -10, 10, 6);
                Art.ln(g, K, 3f, -40, -10, -44, -14); Art.ln(g, K, 3f, 40, -10, 44, -14);
                break;
            default: { // pink pillow
                Path2D pl = new Path2D.Double();
                pl.moveTo(-46, -32); pl.quadTo(0, -24, 46, -32); pl.quadTo(38, 0, 46, 32); pl.quadTo(0, 24, -46, 32); pl.quadTo(-38, 0, -46, -32); pl.closePath();
                g.setColor(new Color(0xC0587A)); g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(pl); g.setStroke(new BasicStroke(1f));
                g.setColor(new Color(0xF8B8D0)); g.fill(pl);
                Art.ova(g, 0xFFFFFF, 130, -32, -20, 22, 8); Art.ln(g, 0xE890B0, 2f, -30, 14, -10, 10);
            }
        }
        g.setTransform(o);
    }

    private static void bottle(Graphics2D g, double x, double y, double rot) {
        AffineTransform o = g.getTransform(); g.translate(x, y); g.rotate(rot);
        Art.rr(g, 0x22242C, -14, -28, 28, 66, 9); Art.rr(g, 0xB8E4F8, -12, -26, 24, 62, 8);
        Art.rr(g, 0x3A9AE0, -12, -6, 24, 18, 0); Art.ova(g, 0xFFFFFF, 170, -8, -22, 4, 50);
        for (int i = 0; i < 3; i++) Art.ln(g, 0x7AC4EC, 1.2f, -12, 18 + i * 5, 12, 18 + i * 5);
        Art.rr(g, 0x22242C, -8, -38, 16, 13, 3); Art.rr(g, 0x2A86D8, -6, -36, 12, 9, 2);
        g.setTransform(o);
    }
    private static void can(Graphics2D g, double x, double y, int label) {
        Art.rr(g, 0x22242C, x - 17, y - 15, 34, 30, 5); Art.rr(g, 0xC8CCD4, x - 15, y - 13, 30, 26, 4);
        Art.rr(g, label, x - 15, y - 7, 30, 14, 0); Art.ov(g, 0xF4F4F0, x - 6, y - 5, 12, 10);
        Art.ov(g, 0x22242C, x - 15, y - 17, 30, 9); Art.ov(g, 0xE0E4EA, x - 13, y - 16, 26, 6);
    }
}

/* =====================================================================================
 * LOADING BAR - tasks without a mini game: a short "LOADING ... 100%" bar, then done.
 * ===================================================================================== */
final class LoadingGame extends MiniGame {
    private static final double SECONDS = 2.2;                      // how long the bar takes to fill
    private static final double ROBI_H = 112;                       // Robi's height on the pop-up (pixels)
    private double p = 0;
    private int hold = 0;

    LoadingGame(String task) { super(task); }

    @Override protected boolean chrome() { return false; }
    @Override protected String title() { return ""; }
    @Override protected String hint() { return ""; }
    @Override protected void step() {
        if (p < 1) p = Math.min(1, p + DT / SECONDS);
        else if (++hold == 24) winQuick(1);
    }

    @Override protected void drawScene(Graphics2D g) {
        g.setColor(new Color(0, 0, 0, 110)); g.fillRect(0, 0, W, H);           // the house stays visible behind
        double bw = 380, bh = 150, x = (W - bw) / 2, y = (H - bh) / 2 + 50;
        // pop-up box, with a little stage on top for Robi
        Art.rra(g, 0x000000, 70, x + 4, y + 6, bw, bh, 14);
        Art.rr(g, 0xF4F1EA, x, y, bw, bh, 14);
        Art.rr(g, 0xFFC61E, x, y, bw, 10, 6);
        ctext(g, Lang.tr(task), W / 2.0, y + 34, 13, false, 0x4A4A4A);
        ctext(g, Lang.tr("LOADING") + dots(), W / 2.0, y + 64, 22, true, 0x111111);
        double ox = x + 46, oy = y + 78, ow = bw - 92, oh = 30;              // pixel-style bar: thick black frame
        g.setColor(new Color(0x111111));
        g.fillRect((int) ox, (int) oy, (int) ow, 5); g.fillRect((int) ox, (int) (oy + oh - 5), (int) ow, 5);
        g.fillRect((int) (ox - 7), (int) (oy + 5), 7, (int) (oh - 10)); g.fillRect((int) (ox + ow), (int) (oy + 5), 7, (int) (oh - 10));
        int fill = (int) ((ow - 12) * p);
        g.setColor(new Color(0x22CC44)); g.fillRect((int) (ox + 6), (int) (oy + 9), fill, (int) (oh - 18));
        g.setColor(new Color(0x7CF08C)); g.fillRect((int) (ox + 6), (int) (oy + 9), fill, 3);
        ctext(g, (int) Math.round(p * 100) + "%", W / 2.0, y + 136, 20, true, 0x111111);
        dance(g, W / 2.0, y);
    }

    private String dots() { int n = (tick / 12) % 4; return n == 0 ? "" : n == 1 ? "." : n == 2 ? ".." : "..."; }

    /** Robi dancing on top of the pop-up: hops, sways, turns around and waves his arms to the beat. */
    private void dance(Graphics2D g, double cx, double top) {
        double beat = tick / 16.0;                                             // one hop every 16 steps (~0.26 s)
        double hop = Math.abs(Math.sin(beat * Math.PI)) * 16;
        double sway = Math.sin(beat * Math.PI / 2) * 0.16;
        int face = ((int) (beat / 2)) % 2 == 0 ? 1 : -1;                      // turns around every two hops
        double squash = 1 + 0.06 * Math.cos(beat * 2 * Math.PI);              // squash on landing, stretch in the air
        double slide = Math.sin(beat * Math.PI / 4) * 26;                     // shuffles left and right
        // shadow on the box
        Art.ova(g, 0x000000, (int) (70 - hop * 2), cx + slide - 26 + hop / 2, top - 7, 52 - hop, 12);
        // music notes floating up
        for (int i = 0; i < 4; i++) {
            double t = ((tick + i * 22) % 88) / 88.0, nx = cx + (i % 2 == 0 ? -80 : 80) + Math.sin(t * 6 + i) * 14, ny = top - 30 - t * 90;
            int a = (int) (255 * Math.sin(t * Math.PI));
            g.setColor(new Color(i % 2 == 0 ? 0x3A86D8 : 0xE85A9A)); g.setGlobalAlpha(a / 255.0);
            g.setFont(new Font("SansSerif", Font.BOLD, 26)); g.drawString(i % 2 == 0 ? "♪" : "♫", (float) nx, (float) ny);
            g.setGlobalAlpha(1);
        }
        AffineTransform o = g.getTransform();
        g.translate(cx + slide, top - hop);
        g.rotate(sway);
        g.scale(face * (2 - squash), squash);
        double ch = ROBI_H / Sprites.ROBOT_H, cw = ch * Sprites.ASPECT;
        double sx = -Sprites.CX * cw, sy = -Sprites.FEET * ch + 2;
        int fr = ((int) beat) % 2 == 0 ? 0 : 1;                                  // eyes look one way, then the other
        Image body = Sprites.FRAMES[fr], hands = Sprites.FRAMES[4];
        if (body != null) g.drawImage(body, (int) Math.round(sx), (int) Math.round(sy), (int) Math.round(cw), (int) Math.round(ch), null);
        if (hands != null) {                                                      // arms pump up and down to the beat
            double up = -Math.abs(Math.sin(beat * Math.PI)) * ROBI_H * 0.14;
            g.drawImage(hands, (int) Math.round(sx), (int) Math.round(sy + up), (int) Math.round(cw), (int) Math.round(ch), null);
        }
        if (body == null) {                                                       // no sprite sheet: simple stand-in
            Art.rr(g, 0xF4D040, -24, -ROBI_H, 48, ROBI_H - 6, 14); Art.rr(g, 0x1A1A20, -18, -ROBI_H + 16, 36, 18, 6);
        }
        g.setTransform(o);
    }
}

/* =====================================================================================
 * LPG VALVE (Turn off the LPG tank valve)
 *   Grab the red handwheel by its rim and turn it clockwise (drag around it) until the gauge
 *   reads CLOSED. The old valve is stiff, and its spring turns it back whenever you let go.
 *   Timer: TIME seconds; if it runs out, the valve is open again.
 * ===================================================================================== */
final class ValveGame extends MiniGame {
    private static final double TIME = 7.0;                         // seconds
    private static final double TURNS = 3.0;                        // full turns to close the valve
    private static final double STIFF = 0.6;                        // how much of your drag really turns the stiff old wheel
    private static final double SLIP = 4.6;                         // radians per second it turns back while you let go
    private static final double CX = 600, CY = 300, R = 118;        // the handwheel

    private double turned = 0, lastA = 0;
    private boolean grabbing = false;
    private int wrongCool = 0, rimCool = 0;

    ValveGame(String task) { super(task); timerStart(TIME, 45); }

    @Override protected String title() { return Lang.tr(task); }
    @Override protected String hint() { return Lang.tr("Hold the rim and turn the wheel clockwise. Don't let go or it turns back!"); }
    @Override boolean wantsHand() { return grabbing || Math.hypot(mx - CX, my - CY) < R + 30; }

    private double done() { return Math.min(1, turned / (TURNS * 2 * Math.PI)); }

    @Override protected void step() {
        if (wrongCool > 0) wrongCool--;
        if (rimCool > 0) rimCool--;
        if (!grabbing && !timerReady() && turned > 0) turned = Math.max(0, turned - SLIP * DT);   // the spring turns it back
        if (timerStep()) { banner(Lang.tr("Too slow! Try again."), 0xFF8A7A, 70); turned = 0; grabbing = false; timerStart(TIME, 60); }
    }

    @Override protected void onPress(double x, double y) {
        if (timerReady()) return;
        double d = Math.hypot(x - CX, y - CY);
        if (d < R * 0.45) { if (rimCool == 0) { banner(Lang.tr("Grab the rim of the wheel!"), 0xFFD060, 40); rimCool = 40; } return; }
        if (d < R + 40) { grabbing = true; lastA = Math.atan2(y - CY, x - CX); }
    }
    @Override protected void onMove(double x, double y) {
        if (!grabbing || timerReady()) return;
        double a = Math.atan2(y - CY, x - CX), d = a - lastA;
        while (d > Math.PI) d -= 2 * Math.PI;
        while (d < -Math.PI) d += 2 * Math.PI;
        lastA = a;
        if (Math.hypot(x - CX, y - CY) < R * 0.35) { grabbing = false; return; }       // slipped off the rim
        if (d < -0.04 && wrongCool == 0) { banner(Lang.tr("Other way! Turn it clockwise."), 0xFFD060, 45); wrongCool = 50; }
        turned = Math.max(0, turned + d * (d > 0 ? STIFF : 1));
        if (done() >= 1) { grabbing = false; win(); }
    }
    @Override protected void onRelease() { grabbing = false; }

    // ---------------- drawing ----------------
    @Override protected void drawScene(Graphics2D g) {
        // outside wall of the house (siding) and the ground
        g.setColor(new Color(0xC9D6DE)); g.fillRect(0, 0, W, 420);
        for (int i = 0; i < 14; i++) { double y = i * 32; Art.rr(g, 0xB4C4CE, 0, y + 26, W, 6, 0); Art.rr(g, 0xDCE6EC, 0, y + 2, W, 3, 0); }
        g.setPaint(new GradientPaint(0, 400, new Color(0xA8A49C), 0, H, new Color(0x8A8680))); g.fill(new Rectangle2D.Double(0, 400, W, H - 400));   // concrete pad
        for (int i = 0; i < 6; i++) Art.ln(g, 0x7A766E, 1.6f, i * 190 - 20, 400, i * 190 - 80, H);
        Art.rr(g, 0x6E6A62, 0, 398, W, 6, 0);
        // pipe from the valve into the wall
        Art.rr(g, 0x4A4E56, CX + 40, CY - 14, W - CX, 28, 6); Art.rr(g, 0x8A929C, CX + 40, CY - 10, W - CX, 6, 3);
        Art.rr(g, 0x3A3E46, W - 70, CY - 30, 26, 60, 4);
        // the LPG tank
        double tx = 120, tw = 210, ty = 140, th = 300;
        Art.ova(g, 0x000000, 70, tx - 20, ty + th - 24, tw + 40, 40);
        Art.rr(g, 0x3A3E46, tx + 14, ty + th - 30, tw - 28, 32, 6);                                   // foot ring
        g.setPaint(new GradientPaint((float) tx, 0, new Color(0xF0724A), (float) (tx + tw), 0, new Color(0xA8381E)));
        g.fill(new RoundRectangle2D.Double(tx, ty, tw, th - 18, 110, 110));
        Art.rra(g, 0xFFFFFF, 70, tx + 26, ty + 40, 22, th - 110, 11);                                 // shine
        Art.rr(g, 0xF4F0E8, tx, ty + 120, tw, 70, 0); Art.rr(g, 0xD8D0C4, tx, ty + 186, tw, 4, 0);       // label band
        ctext(g, "LPG", tx + tw / 2 - 18, ty + 160, 30, true, 0xC83A20);
        ctext(g, "11 kg", tx + tw / 2 - 18, ty + 180, 13, true, 0x5A5048);
        g.setColor(new Color(0x2A2A2A)); g.fillPolygon(new int[]{(int) (tx + tw - 50), (int) (tx + tw - 30), (int) (tx + tw - 10), (int) (tx + tw - 30)}, new int[]{(int) ty + 155, (int) ty + 135, (int) ty + 155, (int) ty + 175}, 4);
        g.setColor(new Color(0xF0C020)); g.fillPolygon(new int[]{(int) (tx + tw - 46), (int) (tx + tw - 30), (int) (tx + tw - 14), (int) (tx + tw - 30)}, new int[]{(int) ty + 155, (int) ty + 139, (int) ty + 155, (int) ty + 171}, 4);
        ctext(g, "!", tx + tw - 30, ty + 162, 16, true, 0x2A2A2A);
        Art.rr(g, 0x3A3E46, tx + 40, ty - 34, tw - 80, 46, 14); Art.rr(g, 0x5A606A, tx + 46, ty - 30, tw - 92, 38, 12);   // collar guard
        Art.ov(g, 0x2A2E34, tx + 62, ty - 22, 26, 18); Art.ov(g, 0x2A2E34, tx + tw - 88, ty - 22, 26, 18);
        // regulator on top and the black hose to the valve
        Art.rr(g, 0xB8963A, tx + tw / 2 - 18, ty - 54, 36, 30, 6); Art.ov(g, 0xD8B85A, tx + tw / 2 - 12, ty - 50, 24, 22);
        g.setColor(new Color(0x16181C)); g.setStroke(new BasicStroke(14f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D hose = new Path2D.Double(); hose.moveTo(tx + tw / 2 + 14, ty - 40); hose.curveTo(tx + tw + 90, ty - 120, CX - 140, CY + 30, CX - 60, CY); g.draw(hose);
        g.setColor(new Color(0x3A3E46)); g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(hose);
        g.setStroke(new BasicStroke(1f));
        // valve body (brass)
        Art.rr(g, 0x6A4A18, CX - 66, CY - 26, 132, 52, 10);
        g.setPaint(new GradientPaint(0, (float) (CY - 24), new Color(0xE8C060), 0, (float) (CY + 24), new Color(0x9A7428))); g.fill(new RoundRectangle2D.Double(CX - 64, CY - 24, 128, 48, 9, 9));
        // gas hissing out while it's open
        double leak = 1 - done();
        for (int i = 0; i < 12; i++) {
            double t = ((tick * (1 + i % 3) + i * 23) % 60) / 60.0;
            Art.ova(g, 0xDCE8B0, (int) (170 * (1 - t) * leak), CX - 40 - t * 140 - (i % 3) * 14, CY - 70 - t * 90 - (i % 4) * 12, 18 + t * 30, 14 + t * 22);
        }
        if (leak > 0.05) { g.setColor(new Color(90, 90, 60, (int) (200 * leak))); g.setFont(new Font("SansSerif", Font.BOLD, 22)); g.drawString("ssss", (float) (CX - 170), (float) (CY - 110 + Math.sin(tick * 0.4) * 3)); }
        // the handwheel
        double rot = turned;
        Art.ova(g, 0x000000, 70, CX - R + 8, CY - R + 12, R * 2, R * 2);
        for (int k = 0; k < 5; k++) {                                                              // spokes (behind the rim)
            double a = rot + k * 2 * Math.PI / 5, ex = CX + Math.cos(a) * (R - 14), ey = CY + Math.sin(a) * (R - 14);
            Art.ln(g, 0x6A1010, 18f, CX, CY, ex, ey); Art.ln(g, 0xC82828, 12f, CX, CY, ex, ey); Art.ln(g, 0xF06A5A, 3f, CX + Math.cos(a - 0.08) * 20, CY + Math.sin(a - 0.08) * 20, ex, ey);
        }
        g.setStroke(new BasicStroke(28f)); g.setColor(new Color(0x6A1010)); g.draw(new Ellipse2D.Double(CX - R + 13, CY - R + 13, R * 2 - 26, R * 2 - 26));
        g.setStroke(new BasicStroke(22f)); g.setColor(new Color(0xD42E2E)); g.draw(new Ellipse2D.Double(CX - R + 13, CY - R + 13, R * 2 - 26, R * 2 - 26));
        g.setStroke(new BasicStroke(6f)); g.setColor(new Color(0xF4807A)); g.draw(new Arc2D.Double(CX - R + 10, CY - R + 10, R * 2 - 20, R * 2 - 20, 100, 120, Arc2D.OPEN));
        g.setStroke(new BasicStroke(4f)); g.setColor(new Color(0x8A1818)); g.draw(new Arc2D.Double(CX - R + 18, CY - R + 18, R * 2 - 36, R * 2 - 36, 280, 120, Arc2D.OPEN));
        g.setStroke(new BasicStroke(1f));
        for (int k = 0; k < 10; k++) { double a = rot * 1 + k * Math.PI / 5; Art.ov(g, 0xA81E1E, CX + Math.cos(a) * (R - 13) - 4, CY + Math.sin(a) * (R - 13) - 4, 8, 8); }   // grip bumps
        Art.ov(g, 0x3A3E46, CX - 28, CY - 28, 56, 56); Art.ov(g, 0xB8BCC4, CX - 24, CY - 24, 48, 48);   // hub and nut
        AffineTransform o = g.getTransform(); g.translate(CX, CY); g.rotate(rot);
        g.setColor(new Color(0x6E7682)); g.fillPolygon(new int[]{-14, 0, 14, 14, 0, -14}, new int[]{-8, -16, -8, 8, 16, 8}, 6);
        g.setTransform(o);
        Art.ova(g, 0xFFFFFF, 120, CX - 18, CY - 20, 14, 8);
        if (grabbing) { double a = lastA; Art.ova(g, 0xFFF4A0, 140, CX + Math.cos(a) * (R - 13) - 16, CY + Math.sin(a) * (R - 13) - 16, 32, 32); }
        // clockwise arrows
        g.setColor(new Color(255, 255, 255, 210)); g.setStroke(new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Double(CX - R - 36, CY - R - 36, (R + 36) * 2, (R + 36) * 2, 70, -60, Arc2D.OPEN));
        g.setStroke(new BasicStroke(1f));
        double ea = Math.toRadians(-10), ex = CX + Math.cos(ea) * (R + 36), ey = CY + Math.sin(ea) * (R + 36);
        g.setColor(Color.WHITE); g.fillPolygon(new int[]{(int) ex - 11, (int) ex + 11, (int) ex}, new int[]{(int) ey - 6, (int) ey - 6, (int) ey + 14}, 3);
        // pressure gauge: needle goes from OPEN (red) to CLOSED (green)
        double gx = 845, gy = 190, gr = 62;
        Art.ova(g, 0x000000, 60, gx - gr + 4, gy - gr + 6, gr * 2, gr * 2);
        Art.ov(g, 0x3A3E46, gx - gr, gy - gr, gr * 2, gr * 2); Art.ov(g, 0xF4F4F0, gx - gr + 7, gy - gr + 7, gr * 2 - 14, gr * 2 - 14);
        g.setStroke(new BasicStroke(9f));
        g.setColor(new Color(0x3CC060)); g.draw(new Arc2D.Double(gx - gr + 16, gy - gr + 16, gr * 2 - 32, gr * 2 - 32, 200, -50, Arc2D.OPEN));
        g.setColor(new Color(0xF0C020)); g.draw(new Arc2D.Double(gx - gr + 16, gy - gr + 16, gr * 2 - 32, gr * 2 - 32, 150, -80, Arc2D.OPEN));
        g.setColor(new Color(0xE03A3A)); g.draw(new Arc2D.Double(gx - gr + 16, gy - gr + 16, gr * 2 - 32, gr * 2 - 32, 70, -90, Arc2D.OPEN));
        g.setStroke(new BasicStroke(1f));
        double na = Math.toRadians(200 - (1 - done()) * 220);                                      // needle angle
        Art.ln(g, 0x22242C, 4f, gx, gy, gx + Math.cos(-na) * (gr - 20), gy + Math.sin(-na) * (gr - 20));
        Art.ov(g, 0x22242C, gx - 7, gy - 7, 14, 14);
        ctext(g, Lang.tr("CLOSED"), gx - 30, gy + 34, 10, true, 0x2A8A3A); ctext(g, Lang.tr("OPEN"), gx + 30, gy + 34, 10, true, 0xC83A20);
        Art.rr(g, 0x3A3E46, gx - 8, gy + gr - 4, 16, 50, 3);
        octext(g, (int) Math.round(done() * 100) + "%", gx, gy + gr + 70, 20, 0xFFFFFF);
        timerDraw(g);
    }
}

/* =====================================================================================
 * PRUNING (Prune tree branches) - needs the loppers. Played like the fruit-slicing game:
 *   Little branches keep sprouting from the tree. Swipe across them (drag the mouse / finger)
 *   to snip them off with the loppers. Don't cut the bird's nest!
 *   Cut GOAL branches before the timer runs out.
 * ===================================================================================== */
final class PruneGame extends MiniGame {
    private static final double TIME = 10.0;                         // seconds
    private static final int GOAL = 12;                             // branches to cut
    private static final int MAX_LIVE = 4;                          // branches on the tree at once
    private static final double TX = 480, CANOPY_Y = 212, RX = 220, RY = 100;   // tree trunk centre and canopy

    /** A little branch sticking out of the tree. */
    private static final class Twig {
        double x, y, ang, len, grow = 0; int age = 0; boolean nest; int slot; long seed;
        double tipX() { return x + Math.cos(ang) * len * grow; }
        double tipY() { return y + Math.sin(ang) * len * grow; }
    }
    /** A cut-off piece falling down (or a bird flying away). */
    private static final class Piece { double x, y, vx, vy, rot, vr, len, ang; boolean nest, bird; int life = 90; long seed; }
    private static final class Leaf { double x, y, vx, vy; int life; int col; }

    private final List<Twig> twigs = new ArrayList<>();
    private final List<Piece> pieces = new ArrayList<>();
    private final List<Leaf> leaves = new ArrayList<>();
    private final List<double[]> trail = new ArrayList<>();         // swipe trail {x, y, age}
    private final double[][] slots;                                  // where branches can grow {x, y, angle}
    private final List<double[]> clumps = new ArrayList<>();        // leaf clumps of the crown {x, y, radius, seed}
    private final boolean[] used;
    private boolean down = false;
    private double lx, ly;
    private int cut = 0, spawnT = 20, combo = 0, comboT = 0;

    PruneGame(String task) {
        super(task);
        List<double[]> sl = new ArrayList<>();
        for (int i = 0; i < 4; i++) {                                // along both sides of the trunk
            double ya = 340 + i * 30, yb = 352 + i * 30;
            sl.add(new double[]{TX - halfW(ya) + 3, ya, Math.PI + 0.45 - i * 0.12});
            sl.add(new double[]{TX + halfW(yb) - 3, yb, -0.45 + i * 0.12});
        }
        for (int i = 0; i <= 8; i++) {                               // around the edge of the leaves
            double a = Math.PI * (1.05 + i * 0.9 / 8);              // from the left side, over the top, to the right side
            double ex = TX + Math.cos(a) * RX * 0.92, ey = CANOPY_Y + Math.sin(a) * RY * 0.92;
            sl.add(new double[]{ex, ey, Math.atan2(Math.sin(a) / RY, Math.cos(a) / RX)});
        }
        sl.add(new double[]{TX - RX * 0.9, CANOPY_Y + 40, Math.PI - 0.2});
        sl.add(new double[]{TX + RX * 0.9, CANOPY_Y + 40, 0.2});
        slots = sl.toArray(new double[0][]);
        java.util.Random r = new java.util.Random(7);                // the same tree every time
        for (int ring = 0; ring < 3; ring++) {                       // leaf clumps filling the crown, outer ring first
            int n = ring == 0 ? 14 : ring == 1 ? 9 : 4;
            double f = ring == 0 ? 0.80 : ring == 1 ? 0.45 : 0.12;
            for (int i = 0; i < n; i++) {
                double a = i * 2 * Math.PI / n + ring * 0.4 + r.nextDouble() * 0.2;
                double cx = TX + Math.cos(a) * RX * f, cy = CANOPY_Y + Math.sin(a) * RY * f;
                double rad = ring == 0 ? 40 + r.nextInt(12) : 46 + r.nextInt(12);
                clumps.add(new double[]{cx, cy, rad, r.nextLong()});
            }
        }
        clumps.sort((p, q) -> Double.compare(p[1], q[1]));           // back (top) first
        used = new boolean[slots.length];
        timerStart(TIME, 45);
    }

    @Override protected String title() { return Lang.tr(task); }
    @Override protected String hint() { return Lang.tr("Swipe across the little branches to cut them. Don't cut the bird's nest!"); }
    @Override boolean customCursor() { return true; }

    private void reset() {
        twigs.clear(); java.util.Arrays.fill(used, false); cut = 0; spawnT = 20; combo = 0;
    }

    private void spawn() {
        int free = 0; for (boolean u : used) if (!u) free++;
        if (free == 0) return;
        int k = RNG.nextInt(free);
        for (int i = 0; i < slots.length; i++) if (!used[i] && k-- == 0) {
            Twig t = new Twig(); t.slot = i; used[i] = true;
            t.x = slots[i][0]; t.y = slots[i][1]; t.ang = slots[i][2] + (RNG.nextDouble() - 0.5) * 0.4;
            t.len = 50 + RNG.nextInt(26); t.seed = RNG.nextLong();
            t.nest = RNG.nextInt(6) == 0 && twigs.stream().noneMatch(q -> q.nest);
            twigs.add(t);
            return;
        }
    }

    @Override protected void step() {
        for (int i = trail.size() - 1; i >= 0; i--) if (++trail.get(i)[2] > 8) trail.remove(i);
        for (Piece q : pieces) { q.x += q.vx; q.y += q.vy; q.vy += q.bird ? -0.05 : 0.45; q.rot += q.vr; q.life--; }
        pieces.removeIf(q -> q.life <= 0);
        for (Leaf l : leaves) { l.x += l.vx; l.y += l.vy; l.vy += 0.18; l.vx *= 0.97; l.life--; }
        leaves.removeIf(l -> l.life <= 0);
        if (comboT > 0 && --comboT == 0) combo = 0;
        if (timerStep()) { banner(Lang.tr("Too slow! Try again."), 0xFF8A7A, 70); reset(); timerStart(TIME, 60); return; }
        if (timerReady()) return;
        for (Twig t : twigs) { t.age++; if (t.grow < 1) t.grow = Math.min(1, t.grow + 0.09); }
        for (int i = twigs.size() - 1; i >= 0; i--) {               // a nest's bird flies off by itself after a while
            Twig t = twigs.get(i);
            if (t.nest && t.age > 200) { used[t.slot] = false; twigs.remove(i); }
        }
        long live = twigs.stream().filter(t -> !t.nest).count();
        if (--spawnT <= 0 && live < MAX_LIVE) { spawn(); spawnT = 22 + RNG.nextInt(22); }
    }

    @Override protected void onPress(double x, double y) { down = true; lx = x; ly = y; trail.clear(); trail.add(new double[]{x, y, 0}); }
    @Override protected void onRelease() { down = false; }
    @Override protected void onMove(double x, double y) {
        if (!down) return;
        trail.add(new double[]{x, y, 0});
        if (!timerReady()) slice(lx, ly, x, y);
        lx = x; ly = y;
    }

    /** Does the swipe from (ax,ay) to (bx,by) pass through a branch? */
    private void slice(double ax, double ay, double bx, double by) {
        double d = Math.hypot(bx - ax, by - ay);
        if (d < 3) return;
        for (int i = twigs.size() - 1; i >= 0; i--) {
            Twig t = twigs.get(i);
            if (t.grow < 0.5) continue;
            boolean hit = false;
            for (double s = 0; s <= 1.0001 && !hit; s += Math.min(1, 4 / d)) {
                double px = ax + (bx - ax) * s, py = ay + (by - ay) * s;
                // only the outer part of the branch can be cut (not right at the trunk)
                if (segDist(px, py, t.x + Math.cos(t.ang) * 8, t.y + Math.sin(t.ang) * 8, t.tipX(), t.tipY()) < (t.nest ? 16 : 11)) hit = true;
            }
            if (!hit) continue;
            twigs.remove(i); used[t.slot] = false;
            Piece q = new Piece(); q.x = t.x; q.y = t.y; q.ang = t.ang; q.len = t.len; q.nest = t.nest; q.seed = t.seed;
            q.vx = (bx - ax) / d * 3 + Math.cos(t.ang) * 1.5; q.vy = -3 - RNG.nextDouble() * 2; q.vr = (RNG.nextDouble() - 0.5) * 0.3;
            pieces.add(q);
            for (int k = 0; k < 7; k++) {
                Leaf l = new Leaf(); l.x = (t.x + t.tipX()) / 2; l.y = (t.y + t.tipY()) / 2; l.vx = (RNG.nextDouble() - 0.5) * 6; l.vy = -RNG.nextDouble() * 4;
                l.life = 30 + RNG.nextInt(20); l.col = RNG.nextBoolean() ? 0x3E9446 : 0x6CC060; leaves.add(l);
            }
            if (t.nest) {                                            // oops: the bird flies away, and you lose some cuts
                Piece bird = new Piece(); bird.bird = true; bird.x = t.tipX(); bird.y = t.tipY() - 10; bird.vx = 3.2; bird.vy = -2.5; bird.life = 80; pieces.add(bird);
                cut = Math.max(0, cut - 2); combo = 0;
                banner(Lang.tr("Don't cut the bird's nest! (-2)"), 0xFF8A7A, 60);
                continue;
            }
            cut++; combo++; comboT = 18;
            if (combo == 3) banner(Lang.tr("Combo!"), 0x7CE07C, 30);
            if (cut >= GOAL) { win(); return; }
        }
    }
    private static double segDist(double px, double py, double x1, double y1, double x2, double y2) {
        double dx = x2 - x1, dy = y2 - y1, l2 = dx * dx + dy * dy;
        double t = l2 == 0 ? 0 : Math.max(0, Math.min(1, ((px - x1) * dx + (py - y1) * dy) / l2));
        return Math.hypot(px - (x1 + t * dx), py - (y1 + t * dy));
    }

    // ---------------- drawing ----------------
    @Override protected void drawScene(Graphics2D g) {
        if (scene == null) scene = bake(this);                        // sky + tree never change: drawn once, then reused (smooth)
        if (scene != null) g.drawImage(scene, 0, 0, W, H, null);
        else paintStatic(g);
        // the little branches
        for (Twig t : twigs) if (t.grow >= 1 && !t.nest) Art.ova(g, 0xFFF4A0, (int) (30 + 20 * Math.sin(tick * 0.2)), (t.x + t.tipX()) / 2 - t.len * 0.6, (t.y + t.tipY()) / 2 - t.len * 0.6, t.len * 1.2, t.len * 1.2);   // soft glow: cut me!
        for (Twig t : twigs) twig(g, t.x, t.y, t.ang + Math.sin((tick + t.slot * 9) * 0.08) * 0.05, t.len * t.grow, t.nest, false, t.seed);
        for (Piece q : pieces) {
            AffineTransform o = g.getTransform(); g.translate(q.x, q.y); g.rotate(q.rot);
            g.setGlobalAlpha(Math.min(1, q.life / 20.0));
            if (q.bird) bird(g, 0, 0, tick);
            else twig(g, 0, 0, q.ang, q.len, q.nest, true, q.seed);
            g.setGlobalAlpha(1); g.setTransform(o);
        }
        for (Leaf l : leaves) { g.setGlobalAlpha(Math.min(1, l.life / 15.0)); Art.ov(g, l.col, l.x - 4, l.y - 3, 8, 6); }
        g.setGlobalAlpha(1);
        // swipe trail
        for (int i = 1; i < trail.size(); i++) {
            double[] a = trail.get(i - 1), b = trail.get(i);
            float w = (float) Math.max(1, 9 - b[2]);
            Art.ln(g, 0xFFFFFF, w, a[0], a[1], b[0], b[1]);
        }
        octext(g, cut + " / " + GOAL, 100, 150, 36, 0xFFFFFF);
        timerDraw(g);
        loppers(g, mx, my, down);
    }

    // ---------------- the tree ----------------
    private static Image scene;                                      // cached picture of the background and the tree
    private static final double BAKE_SCALE = 2;                      // cache resolution (2 = sharp up to 1920x1080)

    /** Draw the background and tree once onto an off-screen canvas and keep the picture. */
    private static Image bake(PruneGame game) {
        try {
            javafx.scene.canvas.Canvas c = new javafx.scene.canvas.Canvas(W * BAKE_SCALE, H * BAKE_SCALE);
            javafx.scene.canvas.GraphicsContext gc = c.getGraphicsContext2D();
            gc.scale(BAKE_SCALE, BAKE_SCALE);
            game.paintStatic(new Graphics2D(gc));
            javafx.scene.SnapshotParameters sp = new javafx.scene.SnapshotParameters();
            sp.setFill(javafx.scene.paint.Color.rgb(0, 0, 0, 0.0));
            return c.snapshot(sp, null);
        } catch (Throwable e) { return null; }                       // fall back to drawing it every frame
    }

    private void paintStatic(Graphics2D g) {
        g.setPaint(new GradientPaint(0, 0, new Color(0x6EC0F0), 0, 420, new Color(0xCFEFFF))); g.fillRect(0, 0, W, H);
        Art.ov(g, 0xFFFFFF, 90, 120, 100, 30); Art.ov(g, 0xFFFFFF, 125, 106, 70, 32); Art.ov(g, 0xFFFFFF, 760, 150, 110, 30); Art.ov(g, 0xFFFFFF, 790, 138, 60, 28);
        g.setColor(new Color(0x9AB4C8)); g.fillPolygon(new int[]{0, 160, 300, 470, 620, 780, W, W, 0}, new int[]{400, 330, 380, 320, 375, 330, 395, 470, 470}, 9);
        g.setColor(new Color(0x58A83C)); g.fillRect(0, 460, W, H - 460);
        Art.rr(g, 0x4A9A30, 0, 460, W, 8, 0);
        Art.ova(g, 0x000000, 50, TX - 110, 455, 220, 26);
        drawTree(g);
    }

    private static final int BARK = 0x8A5A2E, BARK_DARK = 0x4A2E16, BARK_LIGHT = 0xB8834A, INK = 0x183A22;
    private static final int[] LEAF = {0x2E7A48, 0x3F9A52, 0x74BE4C, 0xA8DC66};   // dark, mid, light, highlight

    /** Half the trunk's width at height y. */
    private static double halfW(double y) { return 16 + Math.max(0, (y - 280) / 190) * 14; }

    private void drawTree(Graphics2D g) {
        Art.ova(g, 0x000000, 50, TX - 130, 452, 260, 30);
        // back leaves: a dark mass behind everything
        for (double[] c : clumps) clump(g, c[0], c[1] - 8, c[2] * 1.05, LEAF[0], LEAF[0], (long) c[3], false);
        // roots + trunk (tapered, with flared roots and bark lines)
        Path2D tr = new Path2D.Double();
        tr.moveTo(TX - 70, 472); tr.curveTo(TX - 40, 466, TX - 30, 450, TX - halfW(420), 420);
        tr.lineTo(TX - halfW(280), 280); tr.lineTo(TX - 14, 230); tr.lineTo(TX + 14, 230); tr.lineTo(TX + halfW(280), 280);
        tr.lineTo(TX + halfW(420), 420); tr.curveTo(TX + 30, 450, TX + 40, 466, TX + 74, 472);
        tr.lineTo(TX + 30, 474); tr.lineTo(TX + 8, 466); tr.lineTo(TX - 14, 474); tr.closePath();
        g.setColor(new Color(BARK_DARK)); g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(tr);
        g.setStroke(new BasicStroke(1f));
        g.setPaint(new GradientPaint((float) (TX - 34), 0, new Color(BARK_LIGHT), (float) (TX + 34), 0, new Color(0x6E4422))); g.fill(tr);
        // main limbs spreading into the crown (tapered, each with a fork)
        double[][] limbs = {{TX - 4, 300, TX - 120, 215, 13}, {TX + 4, 292, TX + 125, 205, 13}, {TX, 262, TX - 10, 150, 12},
                {TX - 8, 330, TX - 175, 270, 9}, {TX + 8, 322, TX + 180, 262, 9}, {TX - 2, 240, TX + 60, 140, 8}, {TX - 2, 250, TX - 75, 140, 8}};
        for (double[] l : limbs) {
            taper(g, l[0], l[1], l[2], l[3], l[4], l[4] * 0.35, BARK, BARK_DARK);
            double mx2 = l[0] + (l[2] - l[0]) * 0.6, my2 = l[1] + (l[3] - l[1]) * 0.6;   // a fork off each limb
            double side = l[2] < TX ? -1 : 1;
            taper(g, mx2, my2, mx2 + side * 36, my2 - 40, l[4] * 0.45, 2.5, BARK, BARK_DARK);
        }
        // bark texture
        for (int i = 0; i < 7; i++) {
            double bx = TX - 18 + i * 6, wob = (i % 2 == 0 ? 1 : -1) * 3;
            Path2D bl = new Path2D.Double(); bl.moveTo(bx + (bx - TX) * 0.5, 462);
            bl.curveTo(bx + wob, 420, bx - wob, 360, bx * 0.7 + TX * 0.3, 300);
            g.setColor(new Color(i % 3 == 0 ? 0xC89058 : 0x5A3818)); g.setStroke(new BasicStroke(i % 3 == 0 ? 1.4f : 1.8f)); g.draw(bl);
        }
        g.setStroke(new BasicStroke(1f));
        Art.ova(g, 0x3A2210, 200, TX + 2, 380, 9, 13); Art.ova(g, 0x3A2210, 200, TX - 12, 420, 7, 10);   // knots
        // front leaves: clumps with light tops; the lower middle stays open so the limbs show
        for (double[] c : clumps) {
            double dx = (c[0] - TX) / RX, dy = (c[1] - CANOPY_Y) / RY;
            if (dy > 0.3 && Math.abs(dx) < 0.6) continue;
            clump(g, c[0], c[1], c[2], LEAF[1], dy < 0.2 ? LEAF[2] : LEAF[1], (long) c[3], true);
        }
    }

    /** A bumpy, cloud-shaped bunch of leaves with an ink outline, a light top and little speckles. */
    private static void clump(Graphics2D g, double cx, double cy, double r, int base, int light, long seed, boolean detail) {
        java.util.Random rr = new java.util.Random(seed);
        int n = 7;
        double[][] c = new double[n + 1][];
        for (int i = 0; i < n; i++) {
            double a = i * 2 * Math.PI / n + rr.nextDouble() * 0.3;
            c[i] = new double[]{cx + Math.cos(a) * r * 0.55, cy + Math.sin(a) * r * 0.45, r * (0.42 + rr.nextDouble() * 0.12)};
        }
        c[n] = new double[]{cx, cy, r * 0.6};
        for (double[] q : c) Art.ov(g, INK, q[0] - q[2] - 2.5, q[1] - q[2] - 2.5, q[2] * 2 + 5, q[2] * 2 + 5);
        for (double[] q : c) Art.ov(g, base, q[0] - q[2], q[1] - q[2], q[2] * 2, q[2] * 2);
        if (!detail) return;
        Art.ova(g, 0x1E5A34, 90, cx - r * 0.75, cy + r * 0.05, r * 1.5, r * 0.6);      // shade underneath
        for (int i = 0; i < 4; i++) {                                                    // light bumps on top
            double a = Math.PI * (1.15 + i * 0.23), hr = r * (0.28 + rr.nextDouble() * 0.08);
            double hx = cx + Math.cos(a) * r * 0.38, hy = cy + Math.sin(a) * r * 0.32 - r * 0.05;
            Art.ov(g, light, hx - hr, hy - hr, hr * 2, hr * 2);
        }
        for (int i = 0; i < (r < 20 ? 3 : 9); i++) {                                    // speckles = single leaves
            double a = rr.nextDouble() * Math.PI * 2, d = rr.nextDouble() * r * 0.6, sz = 2 + rr.nextDouble() * 3;
            double sx = cx + Math.cos(a) * d, sy = cy + Math.sin(a) * d * 0.7 - r * 0.15;
            Art.ov(g, i % 3 == 0 ? LEAF[3] : (light == base ? LEAF[2] : LEAF[3]), sx, sy, sz, sz * 0.8);
        }
    }

    /** A tapering branch from (x1,y1) [width w1] to (x2,y2) [width w2], with an outline and a light edge. */
    private static void taper(Graphics2D g, double x1, double y1, double x2, double y2, double w1, double w2, int col, int edge) {
        double a = Math.atan2(y2 - y1, x2 - x1), nx = -Math.sin(a), ny = Math.cos(a);
        Path2D p = new Path2D.Double();
        p.moveTo(x1 + nx * w1 / 2, y1 + ny * w1 / 2); p.lineTo(x2 + nx * w2 / 2, y2 + ny * w2 / 2);
        p.lineTo(x2 - nx * w2 / 2, y2 - ny * w2 / 2); p.lineTo(x1 - nx * w1 / 2, y1 - ny * w1 / 2); p.closePath();
        g.setColor(new Color(edge)); g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(p);
        g.setStroke(new BasicStroke(1f));
        g.setColor(new Color(col)); g.fill(p);
        Art.ln(g, BARK_LIGHT, (float) Math.max(1, w1 * 0.18), x1 - nx * w1 * 0.18, y1 - ny * w1 * 0.18, x2 - nx * w2 * 0.1, y2 - ny * w2 * 0.1);
    }

    /** A little branch of the same tree: tapered bark stem, two side forks, leaf bunches.
     *  cutEnd = it was cut off, so the base shows the light wood inside. */
    private void twig(Graphics2D g, double x, double y, double ang, double len, boolean nest, boolean cutEnd, long seed) {
        if (len < 2) return;
        java.util.Random rr = new java.util.Random(seed);
        double ex = x + Math.cos(ang) * len, ey = y + Math.sin(ang) * len;
        taper(g, x, y, ex, ey, 9, 3, BARK, BARK_DARK);
        if (cutEnd) { Art.ov(g, BARK_DARK, x - 5.5, y - 5.5, 11, 11); Art.ov(g, 0xF0D8A0, x - 4, y - 4, 8, 8); Art.ov(g, 0xC8A060, x - 1.5, y - 1.5, 3, 3); }
        if (len < 14) return;
        List<double[]> tips = new ArrayList<>();
        tips.add(new double[]{ex, ey});
        for (int k = 0; k < 2; k++) {                                     // side forks, one each way
            double f = 0.4 + k * 0.22 + rr.nextDouble() * 0.08, s2 = k == 0 ? -1 : 1;
            double fx = x + Math.cos(ang) * len * f, fy = y + Math.sin(ang) * len * f;
            double fa = ang + s2 * (0.6 + rr.nextDouble() * 0.3), fl = len * (0.32 + rr.nextDouble() * 0.12);
            double tx2 = fx + Math.cos(fa) * fl, ty2 = fy + Math.sin(fa) * fl;
            taper(g, fx, fy, tx2, ty2, 4.5, 1.6, BARK, BARK_DARK);
            tips.add(new double[]{tx2, ty2});
        }
        if (nest) {                                                      // bird's nest with a little bird in it
            Art.ov(g, 0x5A3E22, ex - 20, ey - 10, 40, 19); Art.ov(g, 0x8A6238, ex - 18, ey - 9, 36, 16); Art.ov(g, 0xA87A4A, ex - 14, ey - 9, 28, 8);
            for (int i = 0; i < 6; i++) Art.ln(g, 0x5A3E22, 1.4f, ex - 17 + i * 6.5, ey - 3, ex - 13 + i * 6.5, ey + 5);
            if (!cutEnd) bird(g, ex, ey - 14, -1);
            tips.remove(0);
        }
        for (double[] t : tips) {                                        // leaf bunches like the crown's, just smaller
            double r = 11 + rr.nextDouble() * 4;
            clump(g, t[0], t[1], r, LEAF[1], LEAF[2], rr.nextLong(), true);
        }
    }
    private static void bird(Graphics2D g, double x, double y, int tick) {
        double flap = tick < 0 ? 0 : Math.sin(tick * 0.6) * 8;
        Art.ov(g, 0x3A86D8, x - 10, y - 7, 20, 14); Art.ov(g, 0x3A86D8, x + 4, y - 12, 12, 11);
        Art.ln(g, 0x2A66B0, 4f, x - 2, y - 2, x - 12, y - 6 - flap);
        Art.ov(g, 0xFFFFFF, x + 10, y - 9, 4, 4); Art.ov(g, 0x111111, x + 11, y - 8, 2, 2);
        g.setColor(new Color(0xF0A020)); g.fillPolygon(new int[]{(int) x + 15, (int) x + 21, (int) x + 15}, new int[]{(int) y - 8, (int) y - 6, (int) y - 4}, 3);
    }
    /** The loppers as the cursor: open, or snapped shut while swiping. */
    private static void loppers(Graphics2D g, double x, double y, boolean shut) {
        AffineTransform o = g.getTransform(); g.translate(x, y); g.rotate(-0.6); g.translate(14, 0);   // the blades sit on the pointer
        double op = shut ? 0.05 : 0.32;
        for (int s = -1; s <= 1; s += 2) {
            AffineTransform o2 = g.getTransform(); g.rotate(s * op);
            g.setColor(new Color(0xB8BCC4)); g.fillPolygon(new int[]{0, -26, -24, 0}, new int[]{-3 * s, -1 * s, 4 * s, 3 * s}, 4);
            Art.ln(g, 0x6E7682, 1.5f, 0, 0, -24, 0);
            Art.ln(g, 0xE05A48, 6f, 4, 0, 46, 0); Art.ln(g, 0x9A2A20, 2f, 4, 0, 46, 0);
            g.setTransform(o2);
        }
        Art.ov(g, 0x5A626E, -4, -4, 8, 8);
        g.setTransform(o);
    }
}

/* =====================================================================================
 * WATER JUGS (Fill water jugs with clean water)
 *   Hold the mouse / finger down to fill the jug, let go when the water is in the orange band.
 *   Too little: keep filling. Too much: it spills and the jug starts again. Fill all JUGS.
 * ===================================================================================== */
final class JugGame extends MiniGame {
    private static final double TIME = 7.0;                         // seconds
    private static final int JUGS = 3;
    private static final double FILL_SECONDS = 1.5;                 // empty -> full while holding
    private static final double JX = 480, JTOP = 210, JW = 140, JH = 200;   // the jug under the tap

    private double level = 0, lo, hi;
    private boolean filling = false;
    private int filled = 0, nextT = 0, spillT = 0;

    JugGame(String task) { super(task); newJug(); timerStart(TIME, 45); }

    private void newJug() { level = 0; lo = 0.68 + RNG.nextDouble() * 0.14; hi = lo + 0.09; }

    @Override protected String title() { return Lang.tr(task); }
    @Override protected String hint() { return Lang.tr("Hold to fill. Let go when the water reaches the orange line."); }
    @Override boolean wantsHand() { return true; }

    @Override protected void step() {
        if (spillT > 0) spillT--;
        if (nextT > 0) {
            if (--nextT == 0) { filled++; if (filled >= JUGS) { win(); return; } newJug(); }
            return;
        }
        if (filling && !timerReady()) {
            level += DT / FILL_SECONDS;
            if (level > hi) { filling = false; spillT = 30; banner(Lang.tr("Too much! It spilled."), 0xFF8A7A, 50); level = 0; }
        }
        if (timerStep()) { banner(Lang.tr("Too slow! Try again."), 0xFF8A7A, 70); filled = 0; filling = false; newJug(); timerStart(TIME, 60); }
    }

    @Override protected void onPress(double x, double y) { if (!timerReady() && nextT == 0) filling = true; }
    @Override protected void onRelease() {
        if (!filling) return;
        filling = false;
        if (level >= lo && level <= hi) { nextT = 30; banner(Lang.tr("Perfect!"), 0x7CE07C, 30); }
    }

    @Override protected void drawScene(Graphics2D g) {
        g.setColor(new Color(0xBFE0F0)); g.fillRect(0, 0, W, H);                         // kitchen tiles
        for (int i = 0; i < 24; i++) Art.ln(g, 0xA8CCE0, 1f, i * 40, 0, i * 40, 380);
        for (int j = 0; j < 10; j++) Art.ln(g, 0xA8CCE0, 1f, 0, j * 40, W, j * 40);
        Art.rr(g, 0xC4B49C, 0, 380, W, H - 380, 0); Art.rr(g, 0x8A6A48, 0, 380, W, 8, 0);   // counter
        // tap
        Art.rr(g, 0x9AA4AE, JX - 90, 90, 110, 22, 8); Art.rr(g, 0x9AA4AE, JX - 12, 100, 24, 44, 6);
        Art.rr(g, 0x6E7682, JX - 32, 80, 18, 14, 4);
        if (filling) {                                                                      // water stream
            Art.rra(g, 0x5AA8E8, 200, JX - 7, 142, 14, JTOP + JH * (1 - level) - 140, 6);
            for (int i = 0; i < 4; i++) Art.ova(g, 0xDCF0FF, 180, JX - 10 + i * 5, JTOP + JH * (1 - level) - 6 + (tick + i * 3) % 6, 6, 6);
        }
        // jug
        double wob = spillT > 0 ? Math.sin(spillT * 1.2) * 4 : 0;
        double x = JX - JW / 2 + wob, y = JTOP;
        Art.ova(g, 0x000000, 60, x - 10, y + JH - 10, JW + 20, 22);
        Shape oc = g.getClip();
        g.clip(new RoundRectangle2D.Double(x, y, JW, JH, 30, 30));
        Art.rra(g, 0xE8F4FC, 200, x, y, JW, JH, 30);
        double wy = y + JH * (1 - level);
        Art.rra(g, 0x3C86D2, 200, x, wy, JW, JH * level + 4, 0);
        Art.ova(g, 0xDCF0FF, 160, x + 10, wy - 4, JW - 20, 8);
        g.setClip(oc);
        Art.outline(g, 0x3A78C8, x, y, JW, JH, 30);
        Art.rr(g, 0x3A78C8, JX - 22 + wob, y - 18, 44, 22, 6);                             // neck / cap ring
        Art.ova(g, 0xFFFFFF, 120, x + 12, y + 20, 12, JH - 50);
        if (spillT > 0) for (int i = 0; i < 6; i++) Art.ova(g, 0x5AA8E8, 200, x - 20 + i * 34, y + JH + (30 - spillT), 10, 8);
        // side meter with the orange band (like the sketch)
        double mxx = 640, my0 = JTOP - 10, mh = JH + 20;
        Art.rr(g, 0xFFFFFF, mxx - 4, my0 - 4, 34, mh + 8, 6);
        Art.rr(g, 0xD8E4EC, mxx, my0, 26, mh, 4);
        Art.rr(g, 0x58B868, mxx, my0 + mh * (1 - Math.min(1, level)), 26, mh * Math.min(1, level), 2);
        Art.rr(g, 0xF08A20, mxx - 4, my0 + mh * (1 - hi), 34, Math.max(6, mh * (hi - lo)), 2);
        // jugs already filled
        for (int i = 0; i < JUGS; i++) {
            double fx = 80 + i * 70, fy = 300;
            Art.rra(g, 0xE8F4FC, 220, fx, fy, 50, 70, 12); Art.outline(g, 0x3A78C8, fx, fy, 50, 70, 12);
            if (i < filled || (i == filled && nextT > 0)) Art.rra(g, 0x3C86D2, 210, fx + 2, fy + 16, 46, 52, 10);
        }
        octext(g, Math.min(JUGS, filled + (nextT > 0 ? 1 : 0)) + " / " + JUGS, 185, 400, 22, 0xFFFFFF);
        if (!filling && nextT == 0 && !timerReady()) octext(g, Lang.tr("HOLD"), JX, JTOP + JH + 52, 20, 0xFFFFFF);
        timerDraw(g);
    }
}

/* =====================================================================================
 * CIRCUIT BREAKER (Fix the circuit breaker) - power outage day, needs the flashlight
 *   START is the power on top of the first column, END is the bulb on the right side.
 *   Tap / click a wire piece to turn it. Pieces that get power light up (yellow), pieces
 *   that don't stay grey - so you can see which turn helped. Make one unbroken line of
 *   lit pieces from START to END. Other pieces don't matter.
 *   Timer: TIME seconds; if it runs out, the wires get scrambled again.
 * ===================================================================================== */
final class CircuitGame extends MiniGame {
    private static final double TIME = 10.0;                        // seconds
    private static final int N = 5;                                 // 5 x 5 wire pieces
    private static final double TS = 64, GX0 = W / 2.0 - (N * 64 + 70) / 2.0, GY0 = 150;
    private static final int UP = 1, RIGHT = 2, DOWN = 4, LEFT = 8;
    private static final int[][] DIRS = {{0, -1, UP, DOWN}, {1, 0, RIGHT, LEFT}, {0, 1, DOWN, UP}, {-1, 0, LEFT, RIGHT}};

    private final int[][] mask = new int[N][N];                     // wire ends of each tile (bit set)
    private final double[][] spin = new double[N][N];               // animation: visual turn still to catch up
    private final boolean[][] lit = new boolean[N][N];
    private final boolean[][] route = new boolean[N][N];            // the solution path (used by the tests)
    final int[][] goal = new int[N][];                              // one solved layout (used by the tests)
    private int endRow;                                             // the bulb is on the right of this row

    CircuitGame(String task) { super(task); build(); timerStart(TIME, 45); }

    private static int rot(int m) { return ((m << 1) | (m >> 3)) & 15; }   // turn 90 degrees clockwise

    /** A random path from START (top of column 0) to END (right of endRow); every other piece is a random decoy. */
    private void build() {
        endRow = 1 + RNG.nextInt(N - 1);
        List<int[]> path;
        do path = walk(); while (path == null);
        for (boolean[] r : route) java.util.Arrays.fill(r, false);
        for (int x = 0; x < N; x++) for (int y = 0; y < N; y++) {                        // decoys: straight, bend or T
            int[] shapes = {UP | DOWN, UP | RIGHT, UP | RIGHT | DOWN, UP | DOWN, UP | RIGHT};
            int m = shapes[RNG.nextInt(shapes.length)];
            for (int k = RNG.nextInt(4); k > 0; k--) m = rot(m);
            mask[x][y] = m;
        }
        for (int i = 0; i < path.size(); i++) {                                          // the path pieces
            int[] c = path.get(i);
            int in = i == 0 ? UP : dirTo(c, path.get(i - 1));
            int out = i == path.size() - 1 ? RIGHT : dirTo(c, path.get(i + 1));
            mask[c[0]][c[1]] = in | out; route[c[0]][c[1]] = true;
        }
        for (int x = 0; x < N; x++) goal[x] = mask[x].clone();
        do {                                                                             // scramble: path pieces need 1-2 taps each
            for (int x = 0; x < N; x++) for (int y = 0; y < N; y++) {
                spin[x][y] = 0;
                if (!route[x][y]) continue;
                mask[x][y] = goal[x][y];
                pendingWin = false;
                boolean straight = mask[x][y] == (UP | DOWN) || mask[x][y] == (LEFT | RIGHT);
                int r = RNG.nextInt(5) == 0 ? 0 : straight ? 1 : (RNG.nextBoolean() ? 2 : 3);   // a few are already right   // a few are already right
                for (int k = 0; k < r; k++) mask[x][y] = rot(mask[x][y]);
            }
            power();
        } while (solved());                                                              // never start already solved
    }
    private static int dirTo(int[] a, int[] b) {
        for (int[] d : DIRS) if (a[0] + d[0] == b[0] && a[1] + d[1] == b[1]) return d[2];
        return 0;
    }
    /** Random self-avoiding walk from (0,0) to (N-1, endRow), 7..11 pieces long, or null. */
    private List<int[]> walk() {
        List<int[]> p = new ArrayList<>();
        boolean[][] seen = new boolean[N][N];
        int x = 0, y = 0; p.add(new int[]{0, 0}); seen[0][0] = true;
        for (int step = 0; step < 40; step++) {
            if (x == N - 1 && y == endRow) return p.size() >= 7 && p.size() <= 11 ? p : null;
            List<int[]> opts = new ArrayList<>();
            for (int[] d : DIRS) {
                int nx = x + d[0], ny = y + d[1];
                if (nx < 0 || ny < 0 || nx >= N || ny >= N || seen[nx][ny]) continue;
                if (nx == N - 1 && ny != endRow && x != N - 1) { if (Math.abs(ny - endRow) > 1) continue; }
                opts.add(new int[]{nx, ny});
                if (d[0] == 1) opts.add(new int[]{nx, ny});                              // lean to the right
                if (ny != y && Integer.signum(endRow - y) == ny - y) opts.add(new int[]{nx, ny});   // and toward the bulb's row
            }
            if (opts.isEmpty()) return null;
            int[] n = opts.get(RNG.nextInt(opts.size()));
            x = n[0]; y = n[1]; seen[x][y] = true; p.add(n);
        }
        return null;
    }
    /** Which tiles get power from START? */
    private void power() {
        for (boolean[] r : lit) java.util.Arrays.fill(r, false);
        if ((mask[0][0] & UP) == 0) return;
        ArrayDeque<int[]> q = new ArrayDeque<>();
        q.add(new int[]{0, 0}); lit[0][0] = true;
        while (!q.isEmpty()) {
            int[] c = q.poll();
            for (int[] k : DIRS) {
                int nx = c[0] + k[0], ny = c[1] + k[1];
                if (nx < 0 || ny < 0 || nx >= N || ny >= N || lit[nx][ny]) continue;
                if ((mask[c[0]][c[1]] & k[2]) != 0 && (mask[nx][ny] & k[3]) != 0) { lit[nx][ny] = true; q.add(new int[]{nx, ny}); }
            }
        }
    }
    /** Solved when the last piece lines up perfectly: it points into the bulb, and every other end of it
     *  plugs into a lit wire before it (no loose end). */
    private boolean solved() {
        int x = N - 1, y = endRow, m = mask[x][y];
        if (!lit[x][y] || (m & RIGHT) == 0) return false;
        for (int[] k : DIRS) {
            if ((m & k[2]) == 0 || k[2] == RIGHT) continue;
            int nx = x + k[0], ny = y + k[1];
            if (nx < 0 || ny < 0 || nx >= N || ny >= N || !lit[nx][ny] || (mask[nx][ny] & k[3]) == 0) return false;
        }
        return true;
    }
    private boolean settled() { for (double[] r : spin) for (double v : r) if (v != 0) return false; return true; }
    private boolean pendingWin = false;

    @Override protected String title() { return Lang.tr(task); }
    @Override protected String hint() { return Lang.tr("Tap the wires to turn them. Make a lit line from START to the bulb (END)."); }
    @Override boolean wantsHand() { return mx > GX0 && mx < GX0 + N * TS && my > GY0 && my < GY0 + N * TS; }

    @Override protected void step() {
        for (int x = 0; x < N; x++) for (int y = 0; y < N; y++) { spin[x][y] *= 0.6; if (Math.abs(spin[x][y]) < 0.01) spin[x][y] = 0; }   // snaps exactly into place
        if (won()) return;
        if (pendingWin) { if (!solved()) pendingWin = false; else if (settled()) { pendingWin = false; win(); return; } }   // win once the last piece has turned into place
        if (timerStep()) { banner(Lang.tr("Too slow! Try again."), 0xFF8A7A, 70); build(); timerStart(TIME, 60); }
    }

    @Override protected void onPress(double x, double y) {
        if (timerReady() || won()) return;
        int cx = (int) Math.floor((x - GX0) / TS), cy = (int) Math.floor((y - GY0) / TS);
        if (cx < 0 || cy < 0 || cx >= N || cy >= N) return;
        mask[cx][cy] = rot(mask[cx][cy]);
        spin[cx][cy] -= Math.PI / 2;                                  // turns smoothly into place
        power();
        pendingWin = solved();
    }

    @Override protected void drawScene(Graphics2D g) {
        g.setColor(new Color(0x1E1A24)); g.fillRect(0, 0, W, H);                         // dark garage, flashlight beam
        Art.ova(g, 0xFFF0A0, 30, W / 2.0 - 330, 70, 660, 470);
        double px0 = GX0 - 26, py0 = GY0 - 50, pw = N * TS + 52 + 64, ph = N * TS + 76;
        Art.rr(g, 0x4A505A, px0 - 6, py0 - 6, pw + 12, ph + 12, 10);                       // breaker box
        Art.rr(g, 0x2A2E36, px0, py0, pw, ph, 8);
        for (int i = 0; i < 4; i++) Art.ov(g, 0x8A909A, i < 2 ? px0 + 8 : px0 + pw - 16, i % 2 == 0 ? py0 + 8 : py0 + ph - 16, 8, 8);
        // START: power source on top of the first column
        double sx = GX0 + TS / 2;
        Art.rr(g, 0xF0C020, sx - 22, GY0 - 44, 44, 32, 6);
        g.setColor(new Color(0x2A2A30)); g.fillPolygon(new int[]{(int) sx + 4, (int) sx - 8, (int) sx - 1, (int) sx - 5, (int) sx + 8, (int) sx + 1}, new int[]{GY0_I - 41, GY0_I - 27, GY0_I - 27, GY0_I - 15, GY0_I - 31, GY0_I - 31}, 6);
        Art.ln(g, 0xFFD040, 8f, sx, GY0 - 12, sx, GY0 + 2);
        octext(g, Lang.tr("START"), sx - 58, GY0 - 22, 13, 0xFFE060);
        // tiles
        for (int x = 0; x < N; x++) for (int y = 0; y < N; y++) {
            double tx = GX0 + x * TS, ty = GY0 + y * TS;
            boolean hov = mx > tx && mx < tx + TS && my > ty && my < ty + TS;
            Art.rr(g, hov ? 0x4A5262 : 0x3A404A, tx + 2, ty + 2, TS - 4, TS - 4, 6);
            AffineTransform o = g.getTransform(); g.translate(tx + TS / 2, ty + TS / 2); g.rotate(spin[x][y]);
            int col = lit[x][y] ? 0xFFD040 : 0x9AA2AE;
            if (lit[x][y]) for (int k = 0; k < 4; k++) if ((mask[x][y] & (1 << k)) != 0) wire(g, k, 0xFFF4A0, 14f);
            for (int k = 0; k < 4; k++) if ((mask[x][y] & (1 << k)) != 0) wire(g, k, col, 8f);
            Art.ov(g, col, -7, -7, 14, 14);
            g.setTransform(o);
        }
        // END: the bulb on the right
        boolean on = solved() && settled();
        double bx = GX0 + N * TS + 40, by = GY0 + endRow * TS + TS / 2;
        Art.ln(g, on ? 0xFFD040 : 0x9AA2AE, 8f, GX0 + N * TS - 2, by, bx - 16, by);
        if (on) Art.ova(g, 0xFFF0A0, 120, bx - 40, by - 36, 80, 72);
        Art.ov(g, on ? 0xFFF080 : 0x6A6E78, bx - 18, by - 18, 36, 36);
        Art.rr(g, 0x8A909A, bx + 14, by - 10, 12, 20, 3);
        octext(g, Lang.tr("END"), bx + 4, by + 38, 13, 0xFFE060);
        timerDraw(g);
    }
    private static final int GY0_I = (int) GY0;
    /** One wire arm from the tile centre toward side k (0 up, 1 right, 2 down, 3 left). */
    private static void wire(Graphics2D g, int k, int col, float w) {
        double a = -Math.PI / 2 + k * Math.PI / 2;
        Art.ln(g, col, w, 0, 0, Math.cos(a) * TS / 2, Math.sin(a) * TS / 2);
    }
}

/* =====================================================================================
 * FLASHLIGHT BATTERIES (Find a flashlight) - power outage
 *   The flashlight is open. Drag both batteries into it with the + end toward the light.
 *   Tap a battery to flip it around. Timer: TIME seconds (the batteries get mixed up again).
 * ===================================================================================== */
final class BatteryGame extends MiniGame {
    private static final double TIME = 7.0;                         // seconds
    private static final double FX = 230, FY = 200, BW = 120, BH = 52;   // the flashlight's battery tube (first slot left)
    private static final class Bat { double x, y, hx, hy; boolean plusRight, in; int slot = -1; }
    private final List<Bat> bats = new ArrayList<>();
    private Bat drag;
    private double dox, doy, pressX, pressY;
    private int wrongT = 0;

    BatteryGame(String task) { super(task); reset(); timerStart(TIME, 45); }

    private void reset() {
        bats.clear(); drag = null;
        for (int i = 0; i < 2; i++) {
            Bat b = new Bat(); b.hx = b.x = 330 + i * 230; b.hy = b.y = 430; b.plusRight = RNG.nextBoolean();
            bats.add(b);
        }
        if (bats.get(0).plusRight && bats.get(1).plusRight) bats.get(RNG.nextInt(2)).plusRight = false;   // at least one needs flipping
    }

    @Override protected String title() { return Lang.tr(task); }
    @Override protected String hint() { return Lang.tr("Drag the batteries in with + toward the light. Tap a battery to flip it."); }
    @Override boolean wantsHand() { return drag != null || batAt(mx, my) != null; }

    private Bat batAt(double x, double y) {
        for (int i = bats.size() - 1; i >= 0; i--) { Bat b = bats.get(i); if (!b.in && Math.abs(x - b.x) < BW / 2 + 6 && Math.abs(y - b.y) < BH / 2 + 6) return b; }
        return null;
    }

    @Override protected void step() {
        if (wrongT > 0) wrongT--;
        for (Bat b : bats) if (b != drag && !b.in) { b.x += (b.hx - b.x) * 0.25; b.y += (b.hy - b.y) * 0.25; }
        if (timerStep()) { banner(Lang.tr("Too slow! Try again."), 0xFF8A7A, 70); reset(); timerStart(TIME, 60); }
    }

    @Override protected void onPress(double x, double y) {
        if (timerReady() || won()) return;
        Bat b = batAt(x, y);
        if (b == null) return;
        drag = b; dox = x - b.x; doy = y - b.y; pressX = x; pressY = y;
        bats.remove(b); bats.add(b);
    }
    @Override protected void onMove(double x, double y) { if (drag != null) { drag.x = x - dox; drag.y = y - doy; } }
    @Override protected void onRelease() {
        if (drag == null) return;
        Bat b = drag; drag = null;
        if (Math.hypot(mx - pressX, my - pressY) < 8) { b.plusRight = !b.plusRight; b.x = b.hx; b.y = b.hy; return; }   // a tap flips it
        if (b.x > FX - 40 && b.x < FX + BW * 2 + 40 && Math.abs(b.y - FY) < 70) {
            if (!b.plusRight) { wrongT = 30; banner(Lang.tr("Wrong way! The + end goes toward the light."), 0xFF8A7A, 60); return; }
            int used = 0; for (Bat o : bats) if (o.in) used++;
            b.in = true; b.slot = used; b.x = FX + BW / 2 + used * BW; b.y = FY;
            if (used + 1 == 2) win();
        }
    }

    @Override protected void drawScene(Graphics2D g) {
        g.setPaint(new GradientPaint(0, 0, new Color(0x1E2230), 0, H, new Color(0x2E3446))); g.fillRect(0, 0, W, H);   // dark room
        Art.ova(g, 0xFFF0C0, 22, 120, 120, 720, 380);
        g.setPaint(new GradientPaint(0, 330, new Color(0x8A5A34), 0, H, new Color(0x5A3A20))); g.fill(new Rectangle2D.Double(60, 330, W - 120, H - 330));   // table top
        Art.rr(g, 0x4A2E18, 60, 326, W - 120, 8, 2);
        // flashlight: tube (open), head with lens, end cap lying next to it
        Art.ova(g, 0x000000, 80, FX - 40, FY + 34, BW * 2 + 230, 26);
        Art.rr(g, 0x14161C, FX - 14, FY - 38, BW * 2 + 18, 76, 14); Art.rr(g, 0x3A3E48, FX - 10, FY - 34, BW * 2 + 10, 68, 12);
        Art.rr(g, 0x101218, FX - 4, FY - 28, BW * 2, 56, 10);                                   // inside of the tube
        Art.rr(g, 0x6A707A, FX - 10, FY - 34, BW * 2 + 10, 8, 4);
        double hx = FX + BW * 2 + 8;
        g.setColor(new Color(0x14161C)); g.fillPolygon(new int[]{(int) hx, (int) hx + 70, (int) hx + 70, (int) hx}, new int[]{(int) FY - 40, (int) FY - 64, (int) FY + 64, (int) FY + 40}, 4);
        g.setColor(new Color(0x4A505A)); g.fillPolygon(new int[]{(int) hx + 4, (int) hx + 66, (int) hx + 66, (int) hx + 4}, new int[]{(int) FY - 36, (int) FY - 58, (int) FY + 58, (int) FY + 36}, 4);
        boolean on = won();
        Art.ov(g, 0x14161C, hx + 56, FY - 66, 30, 132); Art.ov(g, on ? 0xFFF4B0 : 0x9AA4B0, hx + 60, FY - 60, 22, 120);
        if (on) { g.setColor(new Color(255, 244, 176, 110)); g.fillPolygon(new int[]{(int) hx + 76, W, W}, new int[]{(int) FY, (int) FY - 200, (int) FY + 200}, 3); }
        ctext(g, "+", hx - 24, FY - 44, 22, true, 0xF0C020);                                 // + mark: toward the light
        Art.ln(g, 0xF0C020, 3f, FX + 30, FY - 46, hx - 40, FY - 46); g.setColor(new Color(0xF0C020)); g.fillPolygon(new int[]{(int) hx - 40, (int) hx - 52, (int) hx - 52}, new int[]{(int) FY - 46, (int) FY - 52, (int) FY - 40}, 3);
        Art.rr(g, 0x14161C, 90, FY - 32, 40, 64, 10); Art.rr(g, 0x3A3E48, 94, FY - 28, 32, 56, 8); Art.ov(g, 0x8A909A, 100, FY - 8, 20, 16);   // end cap (spring)
        for (int i = 0; i < 2; i++) if (!slotFull(i)) {                                           // empty slots
            g.setColor(new Color(255, 255, 255, 70)); g.setStroke(new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{6f, 5f}, 0f));
            g.draw(new RoundRectangle2D.Double(FX + i * BW + 4, FY - BH / 2, BW - 8, BH, 10, 10)); g.setStroke(new BasicStroke(1f));
        }
        for (Bat b : bats) if (b != drag) battery(g, b, b.in ? 0 : (wrongT > 0 && !b.in ? Math.sin(wrongT * 1.5) * 4 : 0));
        if (drag != null) battery(g, drag, 0);
        timerDraw(g);
    }
    private boolean slotFull(int i) { for (Bat b : bats) if (b.in && b.slot == i) return true; return false; }

    private static void battery(Graphics2D g, Bat b, double shake) {
        double x = b.x - BW / 2 + shake, y = b.y - BH / 2;
        Art.ova(g, 0x000000, 60, x + 4, y + BH - 4, BW, 12);
        Art.rr(g, 0x14161C, x - 2, y - 2, BW + 4, BH + 4, 10);
        double cap = b.plusRight ? x + BW - 30 : x;                                            // copper end = the + end
        Art.rr(g, 0x2A2E36, x, y, BW, BH, 9);
        Art.rr(g, 0xE0A020, cap, y, 30, BH, 9); Art.rr(g, 0xE0A020, b.plusRight ? cap : cap + 10, y, 20, BH, 0);
        Art.rra(g, 0xFFFFFF, 60, x + 6, y + 6, BW - 12, 8, 4);
        double nub = b.plusRight ? x + BW : x - 8;
        Art.rr(g, 0x14161C, nub - 1, b.y - 10, 10, 20, 3); Art.rr(g, 0xB8BCC4, nub, b.y - 9, 8, 18, 2);   // the + nub
        ctext(g, "+", b.plusRight ? x + BW - 15 : x + 15, b.y + 8, 22, true, 0x14161C);
        ctext(g, "-", b.plusRight ? x + 20 : x + BW - 20, b.y + 8, 24, true, 0xF4F4F4);
    }
}

/* =====================================================================================
 * FENCE (Repair the loose fence)
 *   Some pickets of the fence are missing (light blue gaps). The tray below holds the
 *   matching piece and some pieces that don't belong. Drag the matching piece into every gap.
 *   The fence style and the wrong pieces change every time the game (re)starts.
 * ===================================================================================== */
final class FenceGame extends MiniGame {
    private static final double TIME = 7.0;
    private static final int N = 13;                                  // pickets in the fence
    private static final double FX0 = 72, STEP = 68.0, PWID = 46, TOP = 138, PH = 180;   // fence layout
    private static final double RAIL1 = TOP + PH * 0.24, RAIL2 = TOP + PH * 0.74;         // the two rails (centre lines)
    private static final int[] STYLES = {0, 1, 5};                    // what the fence itself can be made of
    private static final int TYPES = 7;
    private static final double TRAY_Y = 360, TRAY_H = 168;

    private int style;
    private final int[] tray = new int[5];                            // piece types in the tray
    private final boolean[] missing = new boolean[N], filled = new boolean[N];
    private final int[] pop = new int[N];                             // little bounce when a piece goes in
    private int trayShake = -1, shakeT = 0, trayPop = 0;
    private int dragType = -1, dragFrom = -1;
    private double dx, dy;                                            // dragged piece: centre x, top y
    private double backX, backY, backTx, backTy; private int backType = -1;   // a wrong piece flying back
    private static Image bg;

    FenceGame(String task) { super(task); layout(); timerStart(TIME, 45); }

    private void layout() {
        style = STYLES[RNG.nextInt(STYLES.length)];
        java.util.Arrays.fill(missing, false); java.util.Arrays.fill(filled, false);
        int want = 3 + RNG.nextInt(2), got = 0;
        while (got < want) {
            int i = 1 + RNG.nextInt(N - 2);
            if (missing[i] || missing[i - 1] || missing[i + 1]) continue;
            missing[i] = true; got++;
        }
        shuffleTray();
        dragType = -1; backType = -1;
    }
    /** New wrong pieces and new places for everything in the tray (after every drag, to make it harder). */
    private void shuffleTray() {
        int oldPos = -1; for (int i = 0; i < 5; i++) if (tray[i] == style) oldPos = i;
        List<Integer> others = new ArrayList<>();
        for (int t = 0; t < TYPES; t++) if (t != style) others.add(t);
        do {
            Collections.shuffle(others, RNG);
            List<Integer> opts = new ArrayList<>(others.subList(0, 4)); opts.add(style);
            Collections.shuffle(opts, RNG);
            for (int i = 0; i < 5; i++) tray[i] = opts.get(i);
        } while (oldPos >= 0 && tray[oldPos] == style);              // the right piece always moves somewhere else
        trayPop = 12;
    }

    @Override protected String title() { return Lang.tr("Repair the loose fence!"); }
    @Override protected String hint() { return Lang.tr("Drag the matching fence piece into every gap. The pieces move after every drag!"); }
    @Override boolean wantsHand() { return dragType >= 0 || trayAt(mx, my) >= 0; }

    private static double slotX(int i) { return FX0 + i * STEP; }
    private static double trayX(int i) { return W / 2.0 + (i - 2) * 150; }
    private static final double TS = 0.72;                            // tray pieces are drawn smaller
    private int trayAt(double x, double y) {
        if (y < TRAY_Y + 8 || y > TRAY_Y + TRAY_H - 4) return -1;
        for (int i = 0; i < 5; i++) if (Math.abs(x - trayX(i)) < 60) return i;
        return -1;
    }
    private int gapAt(double x, double top) {
        int best = -1; double bd = 60;
        for (int i = 0; i < N; i++) if (missing[i] && !filled[i]) {
            double d = Math.abs(x - slotX(i));
            if (d < bd && top > TOP - 90 && top < TOP + 110) { bd = d; best = i; }
        }
        return best;
    }

    @Override protected void step() {
        if (shakeT > 0) shakeT--;
        if (trayPop > 0) trayPop--;
        for (int i = 0; i < N; i++) if (pop[i] > 0) pop[i]--;
        if (backType >= 0) {
            backX += (backTx - backX) * 0.2; backY += (backTy - backY) * 0.2;
            if (Math.abs(backX - backTx) < 2 && Math.abs(backY - backTy) < 2) backType = -1;
        }
        if (won()) return;
        if (timerStep()) { banner(Lang.tr("Too slow! Try again."), 0xFF8A7A, 70); layout(); timerStart(TIME, 60); }
    }

    @Override protected void onPress(double x, double y) {
        if (timerReady() || won()) return;
        int t = trayAt(x, y);
        if (t < 0) return;
        dragType = tray[t]; dragFrom = t;
        dx = x; dy = y - PH * 0.4;
    }
    @Override protected void onMove(double x, double y) { if (dragType >= 0) { dx = x; dy = y - PH * 0.4; } }
    @Override protected void onRelease() {
        if (dragType < 0) return;
        int gi = gapAt(dx, dy);
        if (gi >= 0 && dragType == style) {
            filled[gi] = true; pop[gi] = 14; dragType = -1;
            boolean all = true; for (int i = 0; i < N; i++) if (missing[i] && !filled[i]) all = false;
            if (all) win(); else shuffleTray();
            return;
        }
        if (gi >= 0) banner(Lang.tr("That piece doesn't match the fence!"), 0xFF8A7A, 60);
        dragType = -1;
        shuffleTray();                                                // the pieces move around after every drag
    }

    // ---------------- drawing ----------------
    private static void paintBg(Graphics2D g) {
        g.setPaint(new GradientPaint(0, 0, new Color(0x8FB8D8), 0, 300, new Color(0xD4E6F0))); g.fillRect(0, 0, W, 320);
        for (int i = 0; i < 6; i++) { double cx = 80 + i * 170 + (i % 2) * 40, cy = 100 + (i % 3) * 18; Art.ova(g, 0xFFFFFF, 150, cx - 60, cy - 18, 120, 36); Art.ova(g, 0xFFFFFF, 170, cx - 30, cy - 34, 70, 44); }
        for (int i = 0; i < 9; i++) { double bx = -20 + i * 115; Art.ov(g, 0x3E7A3A, bx, 236, 140, 110); Art.ov(g, 0x4C8E44, bx + 14, 246, 110, 86); }   // bushes behind the fence
        g.setPaint(new GradientPaint(0, 300, new Color(0x6DBA52), 0, H, new Color(0x4E9A3C))); g.fillRect(0, 300, W, H - 300);
        Art.rr(g, 0x8A6A44, 0, TOP + PH - 4, W, 16, 4);                                                      // the soil strip under the fence
        Random r = new Random(7);
        for (int i = 0; i < 160; i++) { double x = r.nextDouble() * W, y = 330 + r.nextDouble() * 210; Art.ln(g, r.nextBoolean() ? 0x3E8A30 : 0x7CCB5C, 2f, x, y, x + r.nextDouble() * 4 - 2, y - 6 - r.nextDouble() * 5); }
        // the tray
        Art.rra(g, 0x000000, 50, 92, TRAY_Y + 6, W - 184, TRAY_H, 24);
        g.setPaint(new GradientPaint(0, (float) TRAY_Y, new Color(0xF6EAD2), 0, (float) (TRAY_Y + TRAY_H), new Color(0xE2CDA6)));
        g.fill(new RoundRectangle2D.Double(92, TRAY_Y, W - 184, TRAY_H, 24, 24));
        g.setColor(new Color(0xA48452)); g.setStroke(new BasicStroke(3f)); g.draw(new RoundRectangle2D.Double(92, TRAY_Y, W - 184, TRAY_H, 24, 24)); g.setStroke(new BasicStroke(1f));
        for (int i = 0; i < 5; i++) Art.rra(g, 0xFFFFFF, 90, trayX(i) - 62, TRAY_Y + 12, 124, TRAY_H - 24, 16);
    }

    @Override protected void drawScene(Graphics2D g) {
        if (bg == null) bg = bake(W, H, 2, FenceGame::paintBg);
        if (bg != null) g.drawImage(bg, 0, 0, W, H, null); else paintBg(g);
        // fence: rails behind the pickets, gaps show the rails in light blue
        int rail = style == 5 ? 0xE8E4DA : 0x5A2F14, railD = style == 5 ? 0xA8A49A : 0x3A1C08;
        for (double ry : new double[]{RAIL1, RAIL2}) { Art.rr(g, railD, 30, ry - 10, W - 60, 20, 4); Art.rr(g, rail, 30, ry - 8, W - 60, 15, 3); }
        int hover = dragType >= 0 ? gapAt(dx, dy) : -1;
        for (int i = 0; i < N; i++) {
            double x = slotX(i);
            if (missing[i] && !filled[i]) {
                ghost(g, style, x, TOP, PWID, PH, i == hover ? (dragType == style ? 0x7CF09A : 0xFF9A8A) : 0xBFE2F4);
                for (double ry : new double[]{RAIL1, RAIL2}) Art.rra(g, 0x6A7480, 120, x - PWID / 2, ry - 8, PWID, 15, 2);
                continue;
            }
            double b = pop[i] > 0 ? Math.sin(pop[i] / 14.0 * Math.PI) * 10 : 0;
            Art.rra(g, 0x000000, 40, x - PWID / 2 + 4, TOP + 8, PWID, PH - 6, 8);
            piece(g, style, x, TOP - b, PWID, PH);
            if (style != 3 && style != 4) for (double ry : new double[]{RAIL1, RAIL2}) { Art.ov(g, 0x2A2A30, x - 4, ry - b - 3, 6, 6); }   // nails
        }
        // tray
        for (int i = 0; i < 5; i++) {
            double sx = trayX(i) + (i == trayShake && shakeT > 0 ? Math.sin(shakeT * 1.4) * 6 : 0);
            double popY = trayPop > 0 ? Math.sin(trayPop / 12.0 * Math.PI) * 14 : 0;
            boolean hov = dragType < 0 && trayAt(mx, my) == i && !timerReady();
            if (hov) Art.rra(g, 0xFFE070, 130, trayX(i) - 62, TRAY_Y + 12, 124, TRAY_H - 24, 16);
            piece(g, tray[i], sx, TRAY_Y + 18 - popY, PWID * TS * 1.1, PH * TS);
        }
        if (backType >= 0) piece(g, backType, backX, backY, PWID * 0.9, PH * 0.8);
        if (dragType >= 0) { Art.ova(g, 0x000000, 50, dx - 30, dy + PH + 4, 60, 12); piece(g, dragType, dx, dy, PWID, PH); }
        int left = 0; for (int i = 0; i < N; i++) if (missing[i] && !filled[i]) left++;
        Art.rra(g, 0x1A2030, 200, 20, 96, 190, 32, 14);
        ctext(g, Lang.f("Gaps left: %d", left), 115, 118, 16, true, 0xFFE060);
        timerDraw(g);
    }

    /** The outline of a piece, filled with one colour (the gaps in the fence). */
    private static void ghost(Graphics2D g, int type, double cx, double top, double w, double h, int col) {
        g.setColor(Art.ca(col, 200)); g.fill(outlineOf(type, cx, top, w, h));
        g.setColor(Art.ca(0xFFFFFF, 200)); g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{6, 5}, 0));
        g.draw(outlineOf(type, cx, top, w, h)); g.setStroke(new BasicStroke(1f));
    }
    private static Path2D outlineOf(int type, double cx, double top, double w, double h) {
        Path2D p = new Path2D.Double(); double l = cx - w / 2, r = cx + w / 2, b = top + h;
        if (type == 0 || type == 5) { p.moveTo(l, b); p.lineTo(l, top + w * 0.45); p.lineTo(cx, top); p.lineTo(r, top + w * 0.45); p.lineTo(r, b); }
        else if (type == 1) { double rr = w / 2; p.moveTo(l, b); p.lineTo(l, top + rr); p.curveTo(l, top + rr * 0.45, cx - rr * 0.55, top, cx, top); p.curveTo(cx + rr * 0.55, top, r, top + rr * 0.45, r, top + rr); p.lineTo(r, b); }
        else { p.moveTo(l, top + 6); p.quadTo(l, top, l + 6, top); p.lineTo(r - 6, top); p.quadTo(r, top, r, top + 6); p.lineTo(r, b); p.lineTo(l, b); }
        p.closePath(); return p;
    }

    /** One fence piece standing up: centre x, top y, width, height. */
    static void piece(Graphics2D g, int type, double cx, double top, double w, double h) {
        double l = cx - w / 2, b = top + h;
        switch (type) {
            case 0: case 5: case 1: {                                        // wooden pickets (brown pointed, white pointed, brown round)
                int fill = type == 5 ? 0xF4F0E6 : type == 1 ? 0x7A4524 : 0x6E3B1C, dark = type == 5 ? 0x9C988E : 0x3E1E0A, grain = type == 5 ? 0xDCD6C8 : 0x58300F;
                Path2D o = outlineOf(type, cx, top, w, h);
                g.setColor(new Color(fill)); g.fill(o);
                g.setColor(new Color(grain)); g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Line2D.Double(l + w * 0.3, top + w * 0.6, l + w * 0.32, b - 8)); g.draw(new Line2D.Double(l + w * 0.68, top + w * 0.7, l + w * 0.66, b - 16));
                g.draw(new Arc2D.Double(l + w * 0.42, top + h * 0.5, w * 0.2, h * 0.08, 0, 300, Arc2D.OPEN));
                g.setColor(new Color(255, 255, 255, type == 5 ? 160 : 45)); g.fill(new Rectangle2D.Double(l + 3, top + w * 0.5, w * 0.16, h - w * 0.5 - 4));
                g.setColor(new Color(dark)); g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(o); g.setStroke(new BasicStroke(1f));
                break;
            }
            case 2: {                                                        // orange post with a ball on top
                double pw = w * 0.72;
                Art.rr(g, 0x8A3A10, cx - pw / 2 - 2, top + w * 0.7, pw + 4, h - w * 0.7, 6); Art.rr(g, 0xE07A3C, cx - pw / 2, top + w * 0.72, pw, h - w * 0.74, 5);
                Art.rr(g, 0xF4A468, cx - pw / 2 + 3, top + w * 0.76, pw * 0.25, h - w * 0.9, 3);
                Art.rr(g, 0x8A3A10, cx - pw / 2 - 5, top + w * 0.62, pw + 10, 12, 4); Art.rr(g, 0xE88A4C, cx - pw / 2 - 3, top + w * 0.64, pw + 6, 8, 3);
                Art.ov(g, 0x8A3A10, cx - w * 0.42, top - 2, w * 0.84, w * 0.84); Art.ov(g, 0xE88A4C, cx - w * 0.38, top + 1, w * 0.76, w * 0.76); Art.ova(g, 0xFFFFFF, 110, cx - w * 0.22, top + 6, w * 0.24, w * 0.18);
                break;
            }
            case 3: {                                                        // grey metal frame
                g.setColor(new Color(0x4E545C)); g.setStroke(new BasicStroke(9f)); g.draw(new Rectangle2D.Double(l + 6, top + 10, w - 12, h - 18));
                g.setColor(new Color(0x9AA0A8)); g.setStroke(new BasicStroke(5f)); g.draw(new Rectangle2D.Double(l + 6, top + 10, w - 12, h - 18));
                g.setStroke(new BasicStroke(1f));
                Art.rr(g, 0x4E545C, l, top, w, 14, 3); Art.rr(g, 0xB4BAC2, l + 2, top + 2, w - 4, 9, 2);
                Art.rr(g, 0x4E545C, l, b - 14, w, 14, 3); Art.rr(g, 0xB4BAC2, l + 2, b - 12, w - 4, 9, 2);
                break;
            }
            case 4: {                                                        // chain-link panel with barbed wire on top
                double t2 = top + 22;
                Art.rr(g, 0x6A7078, l - 2, t2 - 2, w + 4, h - 20, 3);
                g.getClip(); g.clip(new Rectangle2D.Double(l, t2, w, h - 24));
                Art.rr(g, 0xE6EAEE, l, t2, w, h - 24, 2);
                g.setColor(new Color(0x7A8088)); g.setStroke(new BasicStroke(1.4f));
                for (double k = -h; k < h; k += 10) { g.draw(new Line2D.Double(l, t2 + k, l + w, t2 + k + w)); g.draw(new Line2D.Double(l + w, t2 + k, l, t2 + k + w)); }
                g.setStroke(new BasicStroke(1f)); g.setClip(null);
                g.setColor(new Color(0x5A6068)); g.setStroke(new BasicStroke(1.8f));
                for (int i = 0; i < 3; i++) g.draw(new Ellipse2D.Double(l + 2 + i * (w - 4) / 3.0, top + 2, (w - 4) / 3.0 + 4, 16));
                g.setStroke(new BasicStroke(1f));
                break;
            }
            default: {                                                       // green bamboo pole
                double pw = w * 0.62;
                Art.rr(g, 0x4A6A20, cx - pw / 2 - 2, top - 2, pw + 4, h + 4, 10); Art.rr(g, 0x8CBC4A, cx - pw / 2, top, pw, h, 9);
                Art.rr(g, 0xB4DC74, cx - pw / 2 + 3, top + 4, pw * 0.25, h - 8, 4);
                for (int i = 1; i < 4; i++) { double sy = top + h * i / 4.0; Art.rr(g, 0x4A6A20, cx - pw / 2 - 2, sy - 3, pw + 4, 6, 3); }
                break;
            }
        }
    }
}

/* =====================================================================================
 * DRAIN DITCH (Dig a drainage ditch)
 *   Hold SPACE (or hold the button) to grow the yellow circle; let go while its edge is
 *   inside the green ring. 3 good digs make the ditch. The ring moves and the circle grows
 *   faster every dig.
 * ===================================================================================== */
final class DitchGame extends MiniGame {
    private static final double TIME = 7.0;
    private static final int DIGS = 3;
    private static final double GX = 742, GYc = 312, RMAX = 112, R0 = 16;   // the gauge
    private static final double HX = 320, HY = 318;                         // the hole

    private double r = R0, t0, t1, speed;
    private boolean holding, spaceDown;
    private int depth = 0, resultT = 0, digT = 0;
    private boolean lastOk;
    private final List<double[]> dirt = new ArrayList<>();             // flying dirt: x, y, vx, vy, life
    private static Image bg;
    private static final Image[] HOLE = new Image[DIGS + 1];

    DitchGame(String task) { super(task); newRound(); timerStart(TIME, 45); }

    private void newRound() {
        double half = 13 - depth * 2;
        double c = 58 + RNG.nextDouble() * 34;
        t0 = c - half; t1 = c + half;
        speed = 78 + depth * 26 + RNG.nextDouble() * 10;
        r = R0; holding = false;
    }

    @Override protected String title() { return Lang.tr("Dig a drain ditch!"); }
    @Override protected String hint() { return Lang.tr("Hold SPACE (or the button) and let go when the circle reaches the green ring."); }
    @Override boolean wantsHand() { return Math.hypot(mx - GX, my - GYc) < RMAX; }

    @Override void key(int k) { if (k == KeyEvent.VK_SPACE) { if (!spaceDown) { spaceDown = true; startHold(); } } }
    @Override void keyUp(int k) { if (k == KeyEvent.VK_SPACE) { spaceDown = false; letGo(); } }
    @Override protected void onPress(double x, double y) { startHold(); }
    @Override protected void onRelease() { if (!spaceDown) letGo(); }

    private void startHold() { if (!timerReady() && resultT == 0 && !won()) holding = true; }
    private void letGo() {
        if (!holding) return;
        holding = false;
        judge(r >= t0 && r <= t1, r < t0 ? "Not enough! Hold a bit longer." : "Too far!");
    }
    private void judge(boolean ok, String bad) {
        lastOk = ok; resultT = 40;
        if (ok) {
            depth++; digT = 30;
            for (int i = 0; i < 26; i++) dirt.add(new double[]{HX + RNG.nextGaussian() * 18, HY - 10, 3 + RNG.nextDouble() * 5, -6 - RNG.nextDouble() * 5, 40});
            if (depth >= DIGS) { win(); return; }
            banner(Lang.f("Dig %d/%d!", depth, DIGS), 0x7CE07C, 40);
        } else banner(Lang.tr(bad), 0xFF8A7A, 50);
    }

    @Override protected void step() {
        if (digT > 0) digT--;
        for (int i = dirt.size() - 1; i >= 0; i--) { double[] d = dirt.get(i); d[0] += d[2]; d[1] += d[3]; d[3] += 0.45; if (--d[4] <= 0) dirt.remove(i); }
        if (won()) return;
        if (resultT > 0) { if (--resultT == 0) newRound(); return; }
        if (holding) { r += speed * DT; if (r >= RMAX) { r = RMAX; holding = false; judge(false, "Too far!"); } }
        if (timerStep()) { banner(Lang.tr("Too slow! Try again."), 0xFF8A7A, 70); depth = 0; resultT = 0; newRound(); timerStart(TIME, 60); }
    }

    // ---------------- drawing ----------------
    private static void paintBg(Graphics2D g) {
        g.setPaint(new GradientPaint(0, 0, new Color(0x7CBF5A), 0, H, new Color(0x4F9A3C))); g.fillRect(0, 0, W, H);
        Random rr = new Random(11);
        for (int i = 0; i < 240; i++) { double x = rr.nextDouble() * W, y = 70 + rr.nextDouble() * (H - 70); Art.ln(g, rr.nextBoolean() ? 0x3E8A30 : 0x9AD870, 2f, x, y, x + rr.nextDouble() * 4 - 2, y - 6 - rr.nextDouble() * 6); }
        for (int i = 0; i < 6; i++) { double fx = 60 + i * 95 + rr.nextDouble() * 30, fy = 470 + rr.nextDouble() * 40; Art.ov(g, 0xFFE070, fx, fy, 8, 8); Art.ov(g, 0xFFFFFF, fx - 6, fy + 2, 7, 6); Art.ov(g, 0xFFFFFF, fx + 7, fy + 1, 7, 6); }
        // gauge card on the right
        Art.rra(g, 0x000000, 50, GX - 150, GYc - 150, 300, 318, 30);
        g.setColor(new Color(0xEAF6FC)); g.fill(new RoundRectangle2D.Double(GX - 152, GYc - 156, 300, 318, 30, 30));
        g.setColor(new Color(0x9AB0C0)); g.setStroke(new BasicStroke(3f)); g.draw(new RoundRectangle2D.Double(GX - 152, GYc - 156, 300, 318, 30, 30)); g.setStroke(new BasicStroke(1f));
        Art.ov(g, 0xFFFFFF, GX - RMAX - 8, GYc - RMAX - 8, (RMAX + 8) * 2, (RMAX + 8) * 2);
        Art.ov(g, 0xC8CED4, GX - RMAX, GYc - RMAX, RMAX * 2, RMAX * 2);
    }
    /** The hole, getting bigger and deeper with every dig, and the dirt pile next to it. */
    private static void paintHole(Graphics2D g, int d, double cx, double cy) {
        double R = 62 + d * 32;
        Random rr = new Random(31 + d);
        // dirt pile
        if (d > 0) { double px = cx + R * 0.9, py = cy + R * 0.55, s = 30 + d * 22; Art.ov(g, 0x7A4A22, px - s, py - s * 0.55, s * 2, s * 1.1); Art.ov(g, 0x9C6430, px - s * 0.8, py - s * 0.6, s * 1.6, s * 0.9); Art.ov(g, 0xB87A40, px - s * 0.5, py - s * 0.55, s, s * 0.5); }
        // rough rim
        Path2D rim = new Path2D.Double();
        int n = 28;
        for (int i = 0; i <= n; i++) { double a = i * 2 * Math.PI / n, k = 1.12 + rr.nextDouble() * 0.12; double x = cx + Math.cos(a) * R * k, y = cy + Math.sin(a) * R * k * 0.82; if (i == 0) rim.moveTo(x, y); else rim.lineTo(x, y); }
        rim.closePath();
        g.setColor(new Color(0x6A3E1C)); g.fill(rim);
        // layers getting darker towards the bottom
        int L = 4 + d * 2;
        for (int i = 0; i <= L; i++) {
            double f = i / (double) L, rx = R * (1.05 - f * 0.82), ry = rx * 0.8, oy = f * R * 0.16;
            int col = lerp(0xC0844A, 0x120804, Math.pow(f, 0.8));
            Art.ov(g, col, cx - rx, cy - ry + oy, rx * 2, ry * 2);
            if (i < L) for (int j = 0; j < 6; j++) { double a = rr.nextDouble() * Math.PI * 2; Art.ova(g, 0xFFFFFF, 25, cx + Math.cos(a) * rx * 0.85 - 6, cy + oy + Math.sin(a) * ry * 0.85 - 3, 12, 5); }
        }
        // crumbs around the hole
        for (int i = 0; i < 26 + d * 10; i++) {
            double a = rr.nextDouble() * Math.PI * 2, dd = R * (1.15 + rr.nextDouble() * 0.4), s = 3 + rr.nextDouble() * 7;
            double x = cx + Math.cos(a) * dd, y = cy + Math.sin(a) * dd * 0.82;
            Art.ov(g, 0x5A3214, x - s / 2, y - s / 2 + 1, s, s * 0.8); Art.ov(g, rr.nextBoolean() ? 0xB07A44 : 0x8A5A2C, x - s / 2, y - s / 2, s * 0.9, s * 0.7);
        }
    }
    private static Image hole(int d) {
        if (HOLE[d] == null) { final int dd = d; HOLE[d] = bake(560, 420, 1.5, gg -> paintHole(gg, dd, 240, 200)); }
        return HOLE[d];
    }

    @Override protected void drawScene(Graphics2D g) {
        if (bg == null) bg = bake(W, H, 2, DitchGame::paintBg);
        if (bg != null) g.drawImage(bg, 0, 0, W, H, null); else paintBg(g);
        Image h = hole(Math.min(depth, DIGS));
        if (h != null) g.drawImage(h, (int) HX - 240, (int) HY - 200, 560, 420, null); else paintHole(g, Math.min(depth, DIGS), HX, HY);
        for (double[] d : dirt) Art.ov(g, 0x8A5A2C, d[0] - 4, d[1] - 4, 8, 7);
        shovel(g);
        // gauge: green target ring, the growing yellow circle
        Art.ov(g, 0x4CC284, GX - t1, GYc - t1, t1 * 2, t1 * 2);
        Art.ov(g, 0xC8F0DA, GX - t0, GYc - t0, t0 * 2, t0 * 2);
        g.setColor(new Color(0x2E9A5E)); g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{6, 5}, 0));
        g.draw(new Ellipse2D.Double(GX - t1, GYc - t1, t1 * 2, t1 * 2)); g.draw(new Ellipse2D.Double(GX - t0, GYc - t0, t0 * 2, t0 * 2)); g.setStroke(new BasicStroke(1f));
        boolean in = r >= t0 && r <= t1;
        int ycol = resultT > 0 ? (lastOk ? 0x7CE07C : 0xFF8A7A) : 0xFFD84A;
        Art.ov(g, 0xC89A10, GX - r - 2, GYc - r - 2, r * 2 + 4, r * 2 + 4); Art.ov(g, ycol, GX - r, GYc - r, r * 2, r * 2);
        Art.ova(g, 0xFFFFFF, 90, GX - r * 0.6, GYc - r * 0.75, r * 0.9, r * 0.5);
        if (holding && in) { g.setColor(new Color(0xFFFFFF)); g.setStroke(new BasicStroke(3f)); g.draw(new Ellipse2D.Double(GX - r - 4, GYc - r - 4, r * 2 + 8, r * 2 + 8)); g.setStroke(new BasicStroke(1f)); }
        ctext(g, Lang.tr(holding ? "HOLD..." : "HOLD"), GX, GYc + 6, r > 30 ? 16 : 11, true, 0x6A4A00);
        ctext(g, Lang.f("Dig %d/%d", Math.min(depth, DIGS), DIGS), GX, GYc + RMAX + 36, 18, true, 0x2A3A4A);
        for (int i = 0; i < DIGS; i++) { Art.ov(g, 0x6A7A8A, GX - 34 + i * 26, GYc - RMAX - 32, 18, 18); if (i < depth) Art.ov(g, 0x3CC060, GX - 32 + i * 26, GYc - RMAX - 30, 14, 14); }
        timerDraw(g);
    }

    private void shovel(Graphics2D g) {
        double dip = digT > 0 ? Math.sin((30 - digT) / 30.0 * Math.PI) * 26 : 0;
        AffineTransform o = g.getTransform();
        g.translate(HX + 30, HY - 30 + dip); g.rotate(-0.42);
        Art.rr(g, 0x7A2A0A, -6, 0, 12, 190, 5); Art.rr(g, 0xE0602A, -4, 0, 8, 188, 4); Art.rr(g, 0xF49060, -3, 6, 3, 170, 2);   // handle
        Art.rr(g, 0x3A3A40, -16, 186, 32, 10, 4); Art.ov(g, 0x3A3A40, -14, 190, 28, 26); Art.ov(g, 0xEAEAEA, -8, 196, 16, 14);  // grip
        Path2D bl = new Path2D.Double();                                                                                     // blade
        bl.moveTo(-26, -6); bl.lineTo(26, -6); bl.lineTo(24, -60); bl.quadTo(0, -96, -24, -60); bl.closePath();
        g.setColor(new Color(0x5A6068)); g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(bl); g.setStroke(new BasicStroke(1f));
        g.setPaint(new GradientPaint(-26, 0, new Color(0xD8DCE0), 26, 0, new Color(0x8A9098))); g.fill(bl);
        Art.rr(g, 0x6A7078, -8, -10, 16, 16, 3);
        g.setTransform(o);
    }
}

/* =====================================================================================
 * FIRST AID KIT (Restock the first aid kit)
 *   Same idea as the survival kit: things that belong in a first aid kit and things that
 *   don't are on the shelf. Drag only the right ones into the open kit, then press DONE.
 *   Every (re)start picks different things.
 * ===================================================================================== */
final class MedKitGame extends MiniGame {
    private static final double TIME = 7.0;
    static final String[] NAMES = {"Ice pack", "Thermometer", "Bandages", "Elastic bandage", "Pain relievers", "Medical gloves", "Wet wipes", "Adhesive bandage",
            "Ruler", "Craft knife", "Hair clips", "Nails", "Magnet", "Nail polish", "Pliers", "Fork", "IV fluid bag"};
    private static final int GOOD = 8, NEED = 5, JUNK = 5;
    private static final double[][] HOME = new double[10][];
    static { for (int i = 0; i < 10; i++) HOME[i] = new double[]{88 + (i % 5) * 108, i < 5 ? 214 : 392}; }
    private static final double KX = 600, KY = 92, KW = 336, KH = 380;                      // the open kit
    private static final double IN_X = KX + 30, IN_Y = KY + 214, IN_W = KW - 60, IN_H = 136; // its inside (bottom half)
    private static final double PACK = 0.62;
    private static final int CELLS = 8;
    private static final double[][] CELL = new double[CELLS][];
    static { for (int i = 0; i < CELLS; i++) CELL[i] = new double[]{IN_X + IN_W / 8 + (i % 4) * IN_W / 4, IN_Y + IN_H / 4 + (i / 4) * IN_H / 2}; }
    private final Rectangle doneBtn = new Rectangle((int) (KX + KW / 2 - 80), 486, 160, 40);

    private static final class Item { int type; double x, y, hx, hy, tx, ty; boolean packed; int slot = -1; }
    private final List<Item> items = new ArrayList<>();
    private Item drag; private double dox, doy;
    private int shakeT = 0;
    private static Image bg;
    private static final Image[] ICON = new Image[NAMES.length];

    MedKitGame(String task) { super(task); load(); timerStart(TIME, 45); }

    private void load() {
        items.clear(); drag = null;
        List<Integer> good = new ArrayList<>(), bad = new ArrayList<>();
        for (int i = 0; i < GOOD; i++) good.add(i);
        for (int i = GOOD; i < NAMES.length; i++) bad.add(i);
        Collections.shuffle(good, RNG); Collections.shuffle(bad, RNG);
        List<Integer> pick = new ArrayList<>(good.subList(0, NEED)); pick.addAll(bad.subList(0, JUNK));
        Collections.shuffle(pick, RNG);
        for (int i = 0; i < pick.size(); i++) {
            Item it = new Item(); it.type = pick.get(i);
            it.hx = it.x = it.tx = HOME[i][0]; it.hy = it.y = it.ty = HOME[i][1];
            items.add(it);
        }
    }
    static boolean belongs(int type) { return type < GOOD; }

    @Override protected String title() { return Lang.tr("Restock the first aid kit!"); }
    @Override protected String hint() { return Lang.tr("Drag only the first aid things into the kit, then press DONE."); }
    @Override boolean wantsHand() { return drag != null || itemAt(mx, my) != null || doneBtn.contains((int) mx, (int) my); }

    @Override protected void step() {
        if (shakeT > 0) shakeT--;
        for (Item it : items) if (it != drag) { it.x += (it.tx - it.x) * 0.22; it.y += (it.ty - it.y) * 0.22; }
        if (won()) return;
        if (timerStep()) { banner(Lang.tr("Too slow! Try again."), 0xFF8A7A, 70); load(); timerStart(TIME, 60); }
    }
    private Item itemAt(double x, double y) {
        for (int i = items.size() - 1; i >= 0; i--) {
            Item it = items.get(i); double k = it.packed ? PACK : 1;
            if (Math.abs(x - it.x) < 46 * k && Math.abs(y - it.y) < 42 * k) return it;
        }
        return null;
    }
    private static boolean overKit(double x, double y) { return x > KX && x < KX + KW && y > KY + 40 && y < KY + KH; }
    private int freeCell() {
        boolean[] used = new boolean[CELLS];
        for (Item k : items) if (k.packed && k != drag && k.slot >= 0) used[k.slot] = true;
        for (int c = 0; c < CELLS; c++) if (!used[c]) return c;
        return -1;
    }
    @Override protected void onPress(double x, double y) {
        if (timerReady() || won()) return;
        if (doneBtn.contains((int) x, (int) y)) { check(); return; }
        Item it = itemAt(x, y);
        if (it == null) return;
        it.packed = false; it.slot = -1; drag = it; dox = x - it.x; doy = y - it.y;
        items.remove(it); items.add(it);
    }
    @Override protected void onMove(double x, double y) { if (drag != null) { drag.x = x - dox; drag.y = y - doy; } }
    @Override protected void onRelease() {
        if (drag == null) return;
        Item it = drag; drag = null;
        if (overKit(it.x, it.y) || overKit(mx, my)) {
            int c = freeCell();
            if (c >= 0) { it.packed = true; it.slot = c; it.tx = CELL[c][0]; it.ty = CELL[c][1]; return; }
            shakeT = 20; banner(Lang.tr("The kit is full!"), 0xFF8A7A, 50);
        }
        it.tx = it.hx; it.ty = it.hy;
    }
    private void check() {
        boolean junk = false, missing = false;
        for (Item it : items) { if (it.packed && !belongs(it.type)) junk = true; if (!it.packed && belongs(it.type)) missing = true; }
        if (junk) { shakeT = 20; banner(Lang.tr("Something there doesn't belong in a first aid kit!"), 0xFF8A7A, 80); }
        else if (missing) banner(Lang.tr("Something important is still missing."), 0xFFD060, 80);
        else win();
    }

    // ---------------- drawing ----------------
    private static void paintBg(Graphics2D g) {
        g.setColor(new Color(0xCDEFE8)); g.fillRect(0, 0, W, H);                                      // bathroom tiles
        g.setColor(new Color(0xB4E0D8)); for (int x = 0; x <= W; x += 48) g.fillRect(x, 0, 2, H); for (int y = 0; y <= H; y += 48) g.fillRect(0, y, W, 2);
        // the cabinet with two shelves
        Art.rra(g, 0x000000, 50, 30, 138, 548, 392, 14);
        Art.rr(g, 0xF6F8FA, 24, 128, 548, 396, 12); Art.rr(g, 0xE2EAF0, 36, 140, 524, 372, 8);
        for (double sy : new double[]{266, 444}) { Art.rr(g, 0xB8C8D4, 36, sy, 524, 12, 3); Art.ln(g, 0x8A9AA8, 1.4f, 36, sy + 12, 560, sy + 12); }
        Art.rr(g, 0xD0DCE4, 36, 140, 524, 10, 4);
        // the open orange case: lid on top, base below (like the photo)
        double cx = KX + KW / 2;
        Art.rra(g, 0x000000, 50, KX + 8, KY + 14, KW, KH, 20);
        g.setColor(new Color(0x6A2A04)); g.setStroke(new BasicStroke(12f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(new Arc2D.Double(cx - 44, KY - 6, 88, 60, 0, 180, Arc2D.OPEN));
        g.setColor(new Color(0xF0601E)); g.setStroke(new BasicStroke(8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(new Arc2D.Double(cx - 44, KY - 6, 88, 60, 0, 180, Arc2D.OPEN)); g.setStroke(new BasicStroke(1f));
        Art.rr(g, 0xA83A0A, KX, KY + 18, KW, 178, 20); Art.rr(g, 0xF26A22, KX + 4, KY + 22, KW - 8, 170, 18); Art.rr(g, 0xD8541A, KX + 22, KY + 40, KW - 44, 134, 10);  // lid
        Art.rra(g, 0xFFFFFF, 60, KX + 26, KY + 44, KW - 52, 20, 8);
        Art.rr(g, 0xFFFFFF, cx - 28, KY + 82, 56, 56, 12); Art.rr(g, 0xE03030, cx - 8, KY + 90, 16, 40, 3); Art.rr(g, 0xE03030, cx - 20, KY + 102, 40, 16, 3);   // white cross
        for (double hx : new double[]{KX + 30, KX + KW - 52}) { Art.rr(g, 0x8A8A90, hx, KY + 186, 22, 22, 4); Art.rr(g, 0xD8D8DE, hx + 3, KY + 189, 16, 16, 3); }   // hinges
        Art.rr(g, 0xA83A0A, KX, KY + 198, KW, 182, 20); Art.rr(g, 0xF26A22, KX + 4, KY + 202, KW - 8, 174, 18); Art.rr(g, 0xC44A12, IN_X, IN_Y, IN_W, IN_H, 10);  // base
        Art.rr(g, 0xB0400E, IN_X + 4, IN_Y + 4, IN_W - 8, 8, 4);
        Art.rr(g, 0xA83A0A, cx - 40, KY + KH - 20, 80, 14, 7);                                      // bottom handle
    }
    private static Image icon(int t) {
        if (ICON[t] == null) { final int tt = t; ICON[t] = bake(120, 110, 2, gg -> { gg.translate(60, 55); item(gg, tt); }); }
        return ICON[t];
    }
    private static void drawItem(Graphics2D g, int t, double x, double y, double s) {
        Image im = icon(t);
        if (im != null) g.drawImage(im, (int) Math.round(x - 60 * s), (int) Math.round(y - 55 * s), (int) Math.round(120 * s), (int) Math.round(110 * s), null);
        else { AffineTransform o = g.getTransform(); g.translate(x, y); g.scale(s, s); item(g, t); g.setTransform(o); }
    }

    @Override protected void drawScene(Graphics2D g) {
        if (bg == null) bg = bake(W, H, 2, MedKitGame::paintBg);
        double sh = shakeT > 0 ? Math.sin(shakeT * 1.6) * 5 : 0;
        if (bg != null) g.drawImage(bg, 0, 0, W, H, null); else paintBg(g);
        if (drag != null && (overKit(drag.x, drag.y) || overKit(mx, my))) { g.setColor(new Color(0x7CF09A)); g.setStroke(new BasicStroke(4f)); g.draw(new RoundRectangle2D.Double(IN_X - 4, IN_Y - 4, IN_W + 8, IN_H + 8, 12, 12)); g.setStroke(new BasicStroke(1f)); }
        for (Item it : items) if (it != drag) drawItem(g, it.type, it.x + (it.packed ? sh : 0), it.y, it.packed ? PACK : 1);
        if (drag != null) { Art.ova(g, 0x000000, 50, drag.x - 30, drag.y + 40, 60, 12); drawItem(g, drag.type, drag.x, drag.y, 1.08); }
        for (Item it : items) if (!it.packed && it != drag && Math.abs(it.x - it.hx) < 3 && Math.abs(it.y - it.hy) < 3) {
            g.setFont(new Font("SansSerif", Font.BOLD, 12));
            String nm = Lang.tr(NAMES[it.type]);
            double w = g.getFontMetrics().stringWidth(nm) + 14, ty = it.y + 46;
            Art.rra(g, 0x1A2030, 180, it.x - w / 2, ty, w, 18, 9);
            ctext(g, nm, it.x, ty + 13, 12, true, 0xFFFFFF);
        }
        int n = 0; for (Item it : items) if (it.packed) n++;
        Art.rra(g, 0x1A2030, 200, 24, 92, 230, 32, 14);
        ctext(g, Lang.f("In the kit: %d", n), 139, 114, 16, true, 0xFFE060);
        boolean hov = doneBtn.contains((int) mx, (int) my);
        g.setColor(Color.WHITE); g.fill(new RoundRectangle2D.Double(doneBtn.x - 3, doneBtn.y - 3, doneBtn.width + 6, doneBtn.height + 6, 20, 20));
        g.setPaint(new GradientPaint(0, doneBtn.y, new Color(hov ? 0xA4F060 : 0x8EE24A), 0, doneBtn.y + doneBtn.height, new Color(0x3FA81A)));
        g.fill(new RoundRectangle2D.Double(doneBtn.x, doneBtn.y, doneBtn.width, doneBtn.height, 16, 16));
        octext(g, Lang.tr("DONE"), doneBtn.x + doneBtn.width / 2.0, doneBtn.y + 29, 20, 0xFFFFFF);
        timerDraw(g);
    }

    /** The item pictures (from the design sheet), centred on (0, 0), about 90 x 80. */
    static void item(Graphics2D g, int t) {
        final int K = 0x22242C;
        switch (t) {
            case 0: {                                                        // blue ice pack with a silver cap
                Path2D b = new Path2D.Double(); b.moveTo(-34, -6); b.curveTo(-40, 26, -14, 36, 4, 34); b.curveTo(30, 32, 42, 14, 34, -6); b.curveTo(26, -24, -24, -26, -34, -6); b.closePath();
                g.setColor(new Color(K)); g.setStroke(new BasicStroke(4f)); g.draw(b); g.setStroke(new BasicStroke(1f));
                g.setColor(new Color(0x1E6AC8)); g.fill(b);
                for (int i = 0; i < 4; i++) Art.ln(g, 0x174E98, 1.6f, -28 + i * 4, -8 + i * 10, 28 - i * 3, -10 + i * 10);
                Art.ova(g, 0xFFFFFF, 90, -24, -6, 18, 10);
                Art.ov(g, K, -18, -38, 36, 22); Art.ov(g, 0xB8C0CC, -16, -36, 32, 18); Art.ov(g, 0xE8ECF2, -10, -34, 18, 8);
                break;
            }
            case 1: {                                                        // digital thermometer (tilted)
                AffineTransform o = g.getTransform(); g.rotate(-0.7);
                Art.rr(g, K, -44, -10, 88, 20, 10); Art.rr(g, 0xE8F2F8, -42, -8, 84, 16, 8);
                Art.rr(g, 0x8AA4BC, -14, -5, 26, 10, 3); Art.rr(g, 0x9EE0F8, -12, -3, 22, 6, 2);
                Art.rr(g, K, 38, -3, 18, 6, 3); Art.ov(g, 0x3A7AC8, 18, -4, 8, 8);
                g.setTransform(o); break;
            }
            case 2: {                                                        // box of bandages
                Art.rr(g, K, -30, -40, 60, 80, 4); Art.rr(g, 0x8CC63E, -28, -38, 56, 76, 3); Art.rr(g, 0xFFFFFF, -24, -34, 48, 14, 2);
                ctext(g, "BANDAGES", 0, -23, 8, true, 0x2A6A1A);
                g.setColor(new Color(0xF2C89A)); g.fill(new RoundRectangle2D.Double(-22, -10, 44, 16, 8, 8));
                Art.ov(g, 0xE0A070, -6, -6, 12, 8); Art.ln(g, 0xE04A3A, 2f, -14, 22, 14, 22); Art.ln(g, 0xE04A3A, 2f, -14, 28, 6, 28);
                break;
            }
            case 3: {                                                        // elastic bandage roll
                Art.ov(g, K, -36, -30, 54, 62); Art.rr(g, K, -10, -28, 46, 58, 4);
                Art.rr(g, 0xF0C49A, -10, -26, 44, 54, 3); Art.ov(g, 0xF4D0AA, -34, -28, 50, 58);
                for (int i = 0; i < 5; i++) Art.ln(g, 0xD8A478, 1.2f, -2 + i * 7, -24, -2 + i * 7, 26);
                Art.ov(g, 0xE4B88E, -24, -16, 30, 34); Art.ov(g, 0xFAF0E0, -16, -6, 14, 14);
                break;
            }
            case 4: {                                                        // blister pack of pills
                Art.rr(g, K, -40, -26, 80, 52, 8); Art.rr(g, 0xC8DCF0, -38, -24, 76, 48, 6);
                for (int i = 0; i < 4; i++) for (int j = 0; j < 2; j++) { double x = -30 + i * 17, y = -18 + j * 20; Art.ov(g, 0x8AA8C8, x, y, 14, 14); Art.ov(g, 0xFFFFFF, x + 2, y + 2, 10, 10); }
                break;
            }
            case 5: {                                                        // blue medical gloves
                for (int s = -1; s <= 1; s += 2) {
                    double ox = s * 14;
                    Art.rr(g, 0x4A8AB0, ox - 13, 0, 26, 36, 8); Art.rr(g, 0x9CD0EC, ox - 11, 2, 22, 32, 7);
                    for (int f = 0; f < 4; f++) { Art.rr(g, 0x4A8AB0, ox - 13 + f * 6.5, -30 + Math.abs(f - 1.5) * 4, 7, 34, 4); Art.rr(g, 0x9CD0EC, ox - 12 + f * 6.5, -29 + Math.abs(f - 1.5) * 4, 5, 32, 3); }
                    Art.rr(g, 0x4A8AB0, ox + s * 10 - 4, -6, 8, 20, 4); Art.rr(g, 0x9CD0EC, ox + s * 10 - 3, -5, 6, 18, 3);
                }
                break;
            }
            case 6: {                                                        // pack of wet wipes
                Art.rr(g, K, -42, -24, 84, 48, 12); Art.rr(g, 0x1E64C8, -40, -22, 80, 44, 10);
                Art.rr(g, 0xFFFFFF, -24, -12, 48, 22, 6); ctext(g, "WET", 0, -2, 9, true, 0x1E64C8); ctext(g, "WIPES", 0, 8, 9, true, 0x1E64C8);
                for (int i = 0; i < 5; i++) Art.ln(g, 0x154C98, 1.4f, -40, -18 + i * 9, -34, -18 + i * 9);
                for (int i = 0; i < 5; i++) Art.ln(g, 0x154C98, 1.4f, 34, -18 + i * 9, 40, -18 + i * 9);
                break;
            }
            case 7: {                                                        // adhesive bandage (plaster)
                Art.rr(g, K, -40, -18, 80, 36, 14); Art.rr(g, 0xF2B48A, -38, -16, 76, 32, 12);
                Art.rr(g, 0xE89A6E, -14, -12, 28, 24, 4); Art.rr(g, 0xF8D4B4, -11, -9, 22, 18, 3);
                for (int i = 0; i < 3; i++) for (int j = 0; j < 2; j++) { Art.ov(g, 0xE0A07A, -32 + i * 5, -6 + j * 8, 2, 2); Art.ov(g, 0xE0A07A, 22 + i * 5, -6 + j * 8, 2, 2); }
                break;
            }
            case 8: {                                                        // yellow ruler
                AffineTransform o = g.getTransform(); g.rotate(-0.85);
                Art.rr(g, K, -50, -10, 100, 20, 2); Art.rr(g, 0xF4C430, -48, -8, 96, 16, 1);
                for (int i = 0; i < 19; i++) Art.ln(g, 0x6A5000, 1f, -45 + i * 5, -8, -45 + i * 5, i % 2 == 0 ? -1 : -4);
                g.setTransform(o); break;
            }
            case 9: {                                                        // craft knife / scalpel
                AffineTransform o = g.getTransform(); g.rotate(-0.75);
                Art.rr(g, K, -42, -6, 56, 12, 6); Art.rr(g, 0x8A949E, -40, -4, 52, 8, 4);
                Path2D b = new Path2D.Double(); b.moveTo(12, -5); b.lineTo(44, -2); b.quadTo(36, 6, 12, 5); b.closePath();
                g.setColor(new Color(K)); g.setStroke(new BasicStroke(2f)); g.draw(b); g.setStroke(new BasicStroke(1f)); g.setColor(new Color(0xD8DEE4)); g.fill(b);
                g.setTransform(o); break;
            }
            case 10: {                                                       // two hair clips
                for (int k = 0; k < 2; k++) {
                    AffineTransform o = g.getTransform(); g.translate(k * 6 - 4, k * 18 - 10); g.rotate(-0.25 + k * 0.3);
                    int col = k == 0 ? 0xB89AE0 : 0xF0A0C8;
                    Path2D c = new Path2D.Double(); c.moveTo(-36, 0); c.curveTo(-20, -12, 10, -12, 36, -2); c.lineTo(34, 4); c.curveTo(10, -4, -20, -2, -36, 6); c.closePath();
                    g.setColor(new Color(K)); g.setStroke(new BasicStroke(2f)); g.draw(c); g.setStroke(new BasicStroke(1f)); g.setColor(new Color(col)); g.fill(c);
                    g.setTransform(o);
                }
                break;
            }
            case 11: {                                                       // three nails
                for (int k = 0; k < 3; k++) {
                    AffineTransform o = g.getTransform(); g.translate(-18 + k * 18, k % 2 * 6 - 4); g.rotate(-0.4 + k * 0.35);
                    Art.rr(g, K, -3, -24, 6, 50, 2); Art.rr(g, 0x9AA2AC, -2, -23, 4, 48, 1);
                    g.setColor(new Color(K)); g.fillPolygon(new int[]{-3, 3, 0}, new int[]{25, 25, 33}, 3);
                    Art.ov(g, K, -9, -30, 18, 9); Art.ov(g, 0xB4BCC4, -8, -29, 16, 7);
                    g.setTransform(o);
                }
                break;
            }
            case 12: {                                                       // horseshoe magnet
                g.setColor(new Color(K)); g.setStroke(new BasicStroke(20f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND)); g.draw(new Arc2D.Double(-30, -34, 60, 60, 0, 180, Arc2D.OPEN)); g.draw(new Line2D.Double(-30, -4, -30, 20)); g.draw(new Line2D.Double(30, -4, 30, 20));
                g.setColor(new Color(0xD82828)); g.setStroke(new BasicStroke(15f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND)); g.draw(new Arc2D.Double(-30, -34, 60, 60, 0, 180, Arc2D.OPEN)); g.draw(new Line2D.Double(-30, -4, -30, 18)); g.draw(new Line2D.Double(30, -4, 30, 18));
                g.setStroke(new BasicStroke(1f));
                Art.rr(g, K, -40, 16, 20, 18, 2); Art.rr(g, 0xD8DCE0, -38, 18, 16, 14, 1); Art.rr(g, K, 20, 16, 20, 18, 2); Art.rr(g, 0xD8DCE0, 22, 18, 16, 14, 1);
                break;
            }
            case 13: {                                                       // nail polish
                Art.rr(g, K, -10, -40, 20, 30, 4); Art.rr(g, 0x2A2A30, -8, -38, 16, 26, 3);
                Art.rr(g, K, -22, -12, 44, 50, 10); Art.rr(g, 0xF06A9A, -20, -10, 40, 46, 9); Art.rr(g, 0xFFFFFF, -12, 4, 24, 18, 4); Art.rra(g, 0xFFFFFF, 120, -16, -6, 6, 34, 3);
                break;
            }
            case 14: {                                                       // pliers
                AffineTransform o = g.getTransform(); g.rotate(0.2);
                Art.rr(g, K, -14, -42, 12, 36, 4); Art.rr(g, 0x9AA2AC, -12, -40, 8, 32, 3); Art.rr(g, K, 2, -42, 12, 36, 4); Art.rr(g, 0x9AA2AC, 4, -40, 8, 32, 3);
                Art.ov(g, K, -9, -12, 18, 18); Art.ov(g, 0xC8CED4, -6, -9, 12, 12);
                Art.rr(g, K, -20, 2, 16, 42, 6); Art.rr(g, 0xF0C020, -18, 4, 12, 38, 5); Art.rr(g, K, 4, 2, 16, 42, 6); Art.rr(g, 0xF0C020, 6, 4, 12, 38, 5);
                Art.rr(g, 0x2A2A30, -18, 26, 12, 16, 5); Art.rr(g, 0x2A2A30, 6, 26, 12, 16, 5);
                g.setTransform(o); break;
            }
            case 15: {                                                       // fork
                Art.rr(g, K, -5, -4, 10, 46, 4); Art.rr(g, 0xC8CED4, -3, -2, 6, 42, 3);
                Art.rr(g, K, -14, -16, 28, 16, 6); Art.rr(g, 0xC8CED4, -12, -14, 24, 12, 5);
                for (int i = 0; i < 4; i++) { Art.rr(g, K, -14 + i * 7.3, -42, 6, 30, 2); Art.rr(g, 0xC8CED4, -13 + i * 7.3, -41, 4, 28, 1); }
                break;
            }
            default: {                                                       // IV fluid bag
                Art.rr(g, K, -30, -40, 60, 70, 14); Art.rr(g, 0x9AD4F4, -28, -38, 56, 66, 12); Art.rr(g, 0xC8ECFC, -24, -34, 20, 56, 8);
                Art.rr(g, 0xFFFFFF, -14, -16, 28, 26, 3); Art.rr(g, 0x3A9AD8, -4, -13, 8, 20, 1); Art.rr(g, 0x3A9AD8, -10, -7, 20, 8, 1);
                Art.ov(g, K, -6, -48, 12, 12); Art.ov(g, 0x9AD4F4, -4, -46, 8, 8);
                Art.rr(g, K, -5, 30, 10, 14, 2); Art.rr(g, 0x9AD4F4, -3, 32, 6, 10, 1);
                break;
            }
        }
    }
}