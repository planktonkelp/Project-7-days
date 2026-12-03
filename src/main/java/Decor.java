import javafx.scene.image.Image;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Newer, more detailed cartoon artwork (from the design sheet):
 *  - the big round tree in the Backyard, leafy bushes with little flowers,
 *  - the bicycle in the Front Yard,
 *  - bedroom furniture (bed, dresser, rug, window, pictures, clock, slippers),
 *  - the tool pictures (garbage bag, gloves, loppers, toolkit, first aid kit, sandbags, chainsaw, shovel)
 *  - and the sleeping dog.
 * Everything has a dark cartoon outline. Big pictures (tree, bushes) are drawn once and reused (smooth).
 */
final class Decor {
    private Decor() { }

    private static final Map<String, Image> CACHE = new HashMap<>();
    private static final int INK = 0x2A1E16;

    // ---------- small helpers ----------
    static Color c(int rgb) { return new Color(rgb); }
    /** Filled shape with a dark outline. */
    static void inked(Graphics2D g, Shape s, int fill, float line) {
        g.setColor(c(fill)); g.fill(s);
        g.setColor(c(INK)); g.setStroke(new BasicStroke(line, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(s); g.setStroke(new BasicStroke(1f));
    }
    static void line(Graphics2D g, int col, float w, double x0, double y0, double x1, double y1) {
        g.setColor(c(col)); g.setStroke(new BasicStroke(w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(new Line2D.Double(x0, y0, x1, y1)); g.setStroke(new BasicStroke(1f));
    }
    static void oval(Graphics2D g, int col, double x, double y, double w, double h) { g.setColor(c(col)); g.fill(new Ellipse2D.Double(x, y, w, h)); }
    static void ovalA(Graphics2D g, int col, int a, double x, double y, double w, double h) { g.setColor(new Color((col >> 16) & 255, (col >> 8) & 255, col & 255, a)); g.fill(new Ellipse2D.Double(x, y, w, h)); }
    static void rect(Graphics2D g, int col, double x, double y, double w, double h, double r) { g.setColor(c(col)); g.fill(new RoundRectangle2D.Double(x, y, w, h, r, r)); }
    /** A circle with a scalloped (leafy / fluffy) edge. */
    static Path2D bumpy(double cx, double cy, double r, int bumps, double depth, double rot) {
        Path2D p = new Path2D.Double();
        int n = bumps * 8;
        for (int i = 0; i <= n; i++) {
            double a = rot + i * 2 * Math.PI / n;
            double k = 1 - depth + depth * Math.abs(Math.cos(a * bumps / 2.0 - rot));
            double x = cx + Math.cos(a) * r * k, y = cy + Math.sin(a) * r * k;
            if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
        }
        p.closePath();
        return p;
    }
    /** Draws something once into a picture (w x h) and reuses it after that. */
    static void cached(Graphics2D g, String key, double x, double y, double w, double h, java.util.function.Consumer<Graphics2D> paint) {
        Image img = CACHE.get(key);
        if (img == null && !CACHE.containsKey(key)) { img = MiniGame.bake(w, h, 2, paint); CACHE.put(key, img); }
        if (img != null) g.drawImage(img, (int) Math.round(x), (int) Math.round(y), (int) Math.round(w), (int) Math.round(h), null);
        else { AffineTransform o = g.getTransform(); g.translate(x, y); paint.accept(g); g.setTransform(o); }
    }

    // =====================================================================
    // BIG ROUND TREE (Backyard)
    // =====================================================================
    static void bigTree(Graphics2D g, double x, double y, double w, double h) {
        double pad = 0.12;
        cached(g, "bigtree" + (int) w + "x" + (int) h, x - w * pad, y - h * pad, w * (1 + 2 * pad), h * (1 + 2 * pad),
                gg -> paintTree(gg, w * pad, h * pad, w, h));
    }
    private static void paintTree(Graphics2D g, double x, double y, double w, double h) {
        Random r = new Random(11);
        // ground patch + shadow
        ovalA(g, 0x000000, 45, x + w * 0.12, y + h * 0.82, w * 0.8, h * 0.16);
        oval(g, 0x7CC24E, x + w * 0.1, y + h * 0.84, w * 0.8, h * 0.12); ovalA(g, 0xB8E07A, 160, x + w * 0.2, y + h * 0.86, w * 0.18, h * 0.04);
        // trunk with roots and branches
        double tx = x + w * 0.5, base = y + h * 0.9, top = y + h * 0.5;
        Path2D t = new Path2D.Double();
        t.moveTo(tx - w * 0.2, base); t.quadTo(tx - w * 0.1, base - h * 0.03, tx - w * 0.07, base - h * 0.1);
        t.quadTo(tx - w * 0.04, base - h * 0.25, tx - w * 0.06, top);
        t.lineTo(tx + w * 0.06, top); t.quadTo(tx + w * 0.05, base - h * 0.25, tx + w * 0.08, base - h * 0.1);
        t.quadTo(tx + w * 0.12, base - h * 0.03, tx + w * 0.22, base); t.closePath();
        inked(g, t, 0xA86A3A, 2.4f);
        line(g, 0xC88A52, 2.4f, tx - w * 0.02, base - h * 0.08, tx - w * 0.015, top + h * 0.06);   // light stripe
        line(g, 0x7A4A24, 1.6f, tx + w * 0.03, base - h * 0.05, tx + w * 0.025, top + h * 0.1);
        oval(g, 0x6A3E1C, tx - w * 0.012, base - h * 0.2, w * 0.025, h * 0.035);                      // knot
        for (int s = -1; s <= 1; s += 2) {                                                             // roots
            Path2D rt = new Path2D.Double(); rt.moveTo(tx + s * w * 0.05, base - h * 0.03); rt.quadTo(tx + s * w * 0.16, base - h * 0.01, tx + s * w * 0.26, base + h * 0.01);
            g.setColor(c(INK)); g.setStroke(new BasicStroke(5.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(rt);
            g.setColor(c(0xA86A3A)); g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(rt); g.setStroke(new BasicStroke(1f));
        }
        for (int b = 0; b < 6; b++) {                                                                  // branches into the crown
            double a = -Math.PI / 2 + (b - 2.5) * 0.42, len = h * (0.16 + (b % 2) * 0.05);
            double bx = tx + Math.cos(a) * len * 1.3, by = top + Math.sin(a) * len;
            line(g, INK, 5f, tx, top + h * 0.03, bx, by); line(g, 0xA86A3A, 3f, tx, top + h * 0.03, bx, by);
        }
        // crown: big fluffy clumps. One dark outline around the whole crown, then each clump gets a
        // darker shadow below it and a lighter top, like the picture.
        double cx = x + w * 0.5;
        double[][] k = {
                {0.50, 0.14, 0.17}, {0.30, 0.17, 0.15}, {0.70, 0.17, 0.15},
                {0.16, 0.32, 0.15}, {0.38, 0.30, 0.17}, {0.62, 0.30, 0.17}, {0.84, 0.32, 0.15},
                {0.10, 0.49, 0.13}, {0.30, 0.48, 0.17}, {0.52, 0.46, 0.18}, {0.74, 0.48, 0.16}, {0.91, 0.50, 0.12},
                {0.22, 0.60, 0.13}, {0.44, 0.60, 0.13}, {0.66, 0.60, 0.14}, {0.84, 0.62, 0.11}};
        for (double[] q : k) { q[0] = x + w * q[0] + r.nextGaussian() * w * 0.01; q[1] = y + h * q[1]; q[2] = w * q[2]; }
        g.setColor(c(INK));
        for (int i = 0; i < k.length; i++) g.fill(bumpy(k[i][0], k[i][1], k[i][2] * 1.07 + 2.5, 9, 0.14, i));
        g.setColor(c(0x2E6A1E));
        for (int i = 0; i < k.length; i++) g.fill(bumpy(k[i][0], k[i][1], k[i][2] * 1.07, 9, 0.14, i));
        for (int i = 0; i < k.length; i++) {
            double[] q = k[i];
            g.setColor(c(0x3E8428)); g.fill(bumpy(q[0], q[1] - q[2] * 0.04, q[2] * 0.98, 9, 0.14, i * 1.3));            // the clump
            g.setColor(c(0x5DAE36)); g.fill(bumpy(q[0] - q[2] * 0.08, q[1] - q[2] * 0.14, q[2] * 0.80, 8, 0.16, i * 2.1)); // lit top
            g.setColor(c(0x7EC444)); g.fill(bumpy(q[0] - q[2] * 0.2, q[1] - q[2] * 0.3, q[2] * 0.46, 7, 0.18, i * 0.7));
            g.setColor(c(0x24561A)); g.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));    // soft line under each clump
            g.draw(new Arc2D.Double(q[0] - q[2] * 0.85, q[1] - q[2] * 0.6, q[2] * 1.7, q[2] * 1.5, 200, 140, Arc2D.OPEN)); g.setStroke(new BasicStroke(1f));
            if (i % 2 == 0) { ovalA(g, 0xD8F08A, 220, q[0] - q[2] * 0.45, q[1] - q[2] * 0.3, q[2] * 0.16, q[2] * 0.16); ovalA(g, 0xD8F08A, 200, q[0] - q[2] * 0.25, q[1] - q[2] * 0.12, q[2] * 0.1, q[2] * 0.1); }
        }
    }

    // =====================================================================
    // LEAFY BUSH with little flowers
    // =====================================================================
    static void bush(Graphics2D g, double x, double y, double w, double h, double seed) {
        double pad = 4;
        cached(g, "bush" + (int) w + "x" + (int) h + "_" + (int) seed, x - pad, y - pad - h * 0.35, w + pad * 2, h * 1.35 + pad * 2,
                gg -> paintBush(gg, pad, pad + h * 0.35, w, h, (long) seed));
    }
    private static void paintBush(Graphics2D g, double x, double y, double w, double h, long seed) {
        Random r = new Random(seed * 31 + 7);
        ovalA(g, 0x000000, 50, x + 2, y + h * 0.62, w - 2, h * 0.42);
        // a mound made of fluffy clumps: low at the sides, high in the middle
        int n = 7;
        double[][] k = new double[n][];
        for (int i = 0; i < n; i++) {
            double f = i / (double) (n - 1), hump = Math.sin(f * Math.PI);
            k[i] = new double[]{x + w * (0.1 + f * 0.8), y + h * (0.62 - hump * 0.45) + r.nextGaussian() * 1.2, h * (0.32 + hump * 0.24)};
        }
        Path2D base = new Path2D.Double(); base.moveTo(x + 1, y + h * 0.95); base.lineTo(x + w - 1, y + h * 0.95); base.lineTo(x + w * 0.9, y + h * 0.5); base.lineTo(x + w * 0.1, y + h * 0.5); base.closePath();
        g.setColor(c(INK)); g.setStroke(new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (double[] q : k) g.draw(bumpy(q[0], q[1], q[2], 8, 0.16, q[0]));
        g.draw(new Ellipse2D.Double(x + 1, y + h * 0.4, w - 2, h * 0.58)); g.setStroke(new BasicStroke(1f));
        g.setColor(c(0x4E8E22)); for (double[] q : k) g.fill(bumpy(q[0], q[1], q[2], 8, 0.16, q[0]));
        g.fill(new Ellipse2D.Double(x + 1, y + h * 0.4, w - 2, h * 0.58));
        for (double[] q : k) { g.setColor(c(0x78B832)); g.fill(bumpy(q[0] - q[2] * 0.1, q[1] - q[2] * 0.15, q[2] * 0.72, 7, 0.18, q[1])); }
        for (int i = 0; i < 5; i++) { double fx = x + w * (0.18 + i * 0.16), fy = y + h * (0.3 + (i % 2) * 0.12); g.setColor(c(0x9ACC48)); g.fill(bumpy(fx, fy, h * 0.13, 6, 0.2, i)); }
        g.setColor(c(0x3A721A)); g.fill(new Ellipse2D.Double(x + w * 0.1, y + h * 0.68, w * 0.8, h * 0.26));      // darker bottom
        for (int i = 0; i < 4; i++) {                                                                          // little grass tufts
            double gx = x + w * (0.2 + i * 0.2 + r.nextDouble() * 0.05), gy = y + h * (0.42 + r.nextDouble() * 0.2);
            for (int b = -2; b <= 2; b++) { line(g, INK, 2.2f, gx, gy, gx + b * 2.2, gy - 5 - (2 - Math.abs(b))); line(g, 0xD8E860, 1.2f, gx, gy, gx + b * 2.2, gy - 5 - (2 - Math.abs(b))); }
        }
        for (int i = 0; i < 7; i++) {                                                                          // little pink flowers
            double fx = x + w * (0.12 + r.nextDouble() * 0.76), fy = y + h * (0.25 + r.nextDouble() * 0.45);
            oval(g, 0xE85A6A, fx - 1.8, fy - 1.8, 3.6, 3.6); oval(g, 0xFFE0A0, fx - 0.7, fy - 0.7, 1.4, 1.4);
        }
    }

    // =====================================================================
    // BICYCLE (Front Yard) - side view: red frame, spoked wheels, basket
    // =====================================================================
    static void bike(Graphics2D g, double x, double y, double w, double h) {
        double d = h * 1.05, wy = y + h - d / 2 - 1;
        double lx = x + d / 2, rx = x + w - d / 2;
        ovalA(g, 0x000000, 45, x + 2, y + h - 4, w, 8);
        for (double cx : new double[]{lx, rx}) {                                       // wheels: tyre, rim, spokes, hub
            oval(g, INK, cx - d / 2, wy - d / 2, d, d); oval(g, 0x3A3A44, cx - d / 2 + 1.5, wy - d / 2 + 1.5, d - 3, d - 3);
            oval(g, 0xD8DEE6, cx - d / 2 + 4, wy - d / 2 + 4, d - 8, d - 8); oval(g, 0x6A7480, cx - d / 2 + 5.5, wy - d / 2 + 5.5, d - 11, d - 11);
            oval(g, 0xEEF2F6, cx - d / 2 + 6.5, wy - d / 2 + 6.5, d - 13, d - 13);
            for (int s = 0; s < 8; s++) { double a = s * Math.PI / 4; line(g, 0x9AA4B0, 0.9f, cx, wy, cx + Math.cos(a) * (d / 2 - 6), wy + Math.sin(a) * (d / 2 - 6)); }
            oval(g, INK, cx - 2.5, wy - 2.5, 5, 5); oval(g, 0xB8C0CA, cx - 1.5, wy - 1.5, 3, 3);
        }
        double seatX = x + w * 0.38, seatY = y + 1, crankX = x + w * 0.46, crankY = wy, headX = x + w * 0.7, headY = y + 3;
        int fr = 0xE04848, frd = 0xA82828;
        double[][] tubes = {{lx, wy, crankX, crankY}, {lx, wy, seatX + 1, seatY + 4}, {crankX, crankY, seatX + 1, seatY + 4}, {crankX, crankY, headX, headY + 4}, {seatX + 1, seatY + 4, headX, headY + 3}, {headX, headY + 2, rx, wy}};
        for (double[] t : tubes) line(g, INK, 4.6f, t[0], t[1], t[2], t[3]);
        for (double[] t : tubes) line(g, fr, 2.8f, t[0], t[1], t[2], t[3]);
        line(g, 0xFF9A8A, 1f, crankX, crankY - 1, headX, headY + 3);                                   // shine
        oval(g, INK, crankX - 4, crankY - 4, 8, 8); oval(g, 0xB8C0CA, crankX - 3, crankY - 3, 6, 6);   // chain ring + pedal
        line(g, 0x4A4E58, 1.2f, crankX, crankY, lx, wy); line(g, INK, 2.4f, crankX + 3, crankY + 4, crankX + 6, crankY + 6);
        rect(g, INK, seatX - 6, seatY - 2, 13, 5, 4); rect(g, 0x3A3A44, seatX - 5, seatY - 1.5, 11, 3.5, 3);    // seat
        line(g, INK, 2.6f, headX, headY + 3, headX - 2, headY - 3); line(g, INK, 2.6f, headX - 2, headY - 3, headX + 5, headY - 4);   // handlebars
        rect(g, 0x3A3A44, headX + 3, headY - 6, 5, 4, 2);
        rect(g, INK, headX + 3, headY - 1, 13, 9, 3); rect(g, 0xC8A060, headX + 4, headY, 11, 7, 2);    // little basket
        for (int i = 1; i < 4; i++) line(g, 0x9A7438, 0.8f, headX + 4 + i * 2.8, headY, headX + 4 + i * 2.8, headY + 7);
        line(g, frd, 2f, rx - d * 0.35, wy - d * 0.42, rx + d * 0.2, wy - d * 0.45);                    // front mudguard
        line(g, INK, 1.6f, crankX - 2, crankY + 2, crankX - 7, y + h);                                  // kickstand
    }

    // =====================================================================
    // BEDROOM
    // =====================================================================
    static void bed(Graphics2D g, double x, double y, double w, double h) {
        ovalA(g, 0x000000, 40, x + 4, y + h - 8, w - 4, 14);
        inked(g, new RoundRectangle2D.Double(x, y - 6, w, 26, 14, 14), 0x8A5A34, 2.2f);                 // carved headboard
        rect(g, 0xA87244, x + 4, y - 3, w - 8, 9, 6); for (int i = 1; i < 4; i++) oval(g, 0x6A4224, x + w * i / 4 - 2, y + 9, 4, 4);
        inked(g, new RoundRectangle2D.Double(x + 2, y + 12, w - 4, h - 14, 12, 12), 0xF6F0F8, 2f);          // mattress / sheet
        Shape quilt = new RoundRectangle2D.Double(x + 3, y + h * 0.38, w - 6, h * 0.6 - 4, 10, 10);
        inked(g, quilt, 0x8A6CC0, 2f);
        Shape clip = g.getClip(); g.clip(quilt);                                                         // patchwork squares
        double sq = w / 6;
        for (int i = 0; i < 7; i++) for (int j = 0; j < 5; j++) if ((i + j) % 2 == 0) rect(g, (i + j) % 4 == 0 ? 0xB89AE0 : 0xA084D4, x + 3 + i * sq, y + h * 0.38 + j * sq, sq, sq, 0);
        for (int i = 0; i < 7; i++) for (int j = 0; j < 5; j++) oval(g, 0xF4E8FF, x + 3 + i * sq + sq / 2 - 1.5, y + h * 0.38 + j * sq + sq / 2 - 1.5, 3, 3);
        g.setClip(clip);
        rect(g, 0xF6F0F8, x + 3, y + h * 0.38, w - 6, 9, 6); line(g, 0xC8B8DC, 1.2f, x + 6, y + h * 0.38 + 9, x + w - 6, y + h * 0.38 + 9);   // folded-over sheet
        rect(g, 0xE88A9A, x + 5, y + h - 20, w - 10, 12, 6); line(g, 0xC8607A, 1f, x + 8, y + h - 14, x + w - 8, y + h - 14);              // throw blanket at the foot
        for (int k = 0; k < 2; k++) {                                                                    // two pillows
            double px = x + 7 + k * (w / 2 - 3), pw = w / 2 - 11;
            inked(g, new RoundRectangle2D.Double(px, y + 14, pw, h * 0.2, 12, 12), 0xFFFFFF, 1.8f);
            line(g, 0xD8D0E4, 1.2f, px + 5, y + 14 + h * 0.15, px + pw - 5, y + 14 + h * 0.15);
        }
        teddy(g, x + w * 0.7, y + h * 0.48);
    }
    private static void teddy(Graphics2D g, double cx, double cy) {
        oval(g, INK, cx - 7, cy - 1, 14, 14); oval(g, 0xC8884A, cx - 6, cy, 12, 12);
        oval(g, INK, cx - 6, cy - 9, 12, 11); oval(g, 0xD89A58, cx - 5, cy - 8, 10, 9);
        oval(g, INK, cx - 7, cy - 11, 5, 5); oval(g, INK, cx + 2, cy - 11, 5, 5); oval(g, 0xD89A58, cx - 6, cy - 10, 3, 3); oval(g, 0xD89A58, cx + 3, cy - 10, 3, 3);
        oval(g, 0xF4D8B0, cx - 2.5, cy - 4.5, 5, 4); oval(g, INK, cx - 1, cy - 4.5, 2, 1.6);
        oval(g, INK, cx - 3.5, cy - 6.5, 1.6, 1.6); oval(g, INK, cx + 1.9, cy - 6.5, 1.6, 1.6);
    }
    static void dresser(Graphics2D g, double x, double y, double w, double h) {
        ovalA(g, 0x000000, 40, x + 3, y + h - 6, w - 2, 10);
        inked(g, new RoundRectangle2D.Double(x, y + 8, w, h - 8, 6, 6), 0xA06A3C, 2.2f);
        rect(g, 0xC08850, x + 2, y + 8, w - 4, 8, 4);                                                    // top
        for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) {                                         // 4 drawers
            double dx = x + 5 + i * (w / 2 - 3), dy = y + 19 + j * ((h - 24) / 2);
            inked(g, new RoundRectangle2D.Double(dx, dy, w / 2 - 8, (h - 24) / 2 - 3, 4, 4), 0xB87E48, 1.4f);
            oval(g, 0xF0D070, dx + (w / 2 - 8) / 2 - 2.5, dy + ((h - 24) / 2 - 3) / 2 - 2.5, 5, 5);
        }
        // things on top: lamp, photo, jewellery box
        ovalA(g, 0xFFF0A0, 90, x + 2, y - 14, 30, 28);
        rect(g, INK, x + 13, y - 2, 4, 11, 2); oval(g, INK, x + 9, y + 6, 12, 5);
        Path2D shade = new Path2D.Double(); shade.moveTo(x + 6, y + 1); shade.lineTo(x + 24, y + 1); shade.lineTo(x + 20, y - 11); shade.lineTo(x + 10, y - 11); shade.closePath();
        inked(g, shade, 0xF8D8A0, 1.6f);
        inked(g, new RoundRectangle2D.Double(x + w * 0.44, y - 6, 14, 14, 2, 2), 0xE0B060, 1.4f); rect(g, 0x8AC8F0, x + w * 0.44 + 2.5, y - 3.5, 9, 9, 1); oval(g, 0xF8D8B8, x + w * 0.44 + 5, y - 2, 4, 4);
        inked(g, new RoundRectangle2D.Double(x + w - 22, y, 16, 9, 3, 3), 0xD85A8A, 1.4f); rect(g, 0xF4A8C8, x + w - 20, y + 1, 12, 3, 2);
    }
    static void bedRug(Graphics2D g, double x, double y, double w, double h) {
        for (int i = 0; i < (int) (w / 6); i++) { line(g, 0xE8D8F0, 1.4f, x + 6 + i * 6, y + 2, x + 6 + i * 6, y - 3); line(g, 0xE8D8F0, 1.4f, x + 6 + i * 6, y + h - 2, x + 6 + i * 6, y + h + 3); }   // fringe
        inked(g, new RoundRectangle2D.Double(x, y, w, h, 18, 18), 0x7A5CB0, 1.8f);
        rect(g, 0xE8D8F0, x + 7, y + 7, w - 14, h - 14, 14); rect(g, 0x9A7CD0, x + 11, y + 11, w - 22, h - 22, 12);
        oval(g, 0xE8D8F0, x + w / 2 - w * 0.2, y + h / 2 - h * 0.25, w * 0.4, h * 0.5); oval(g, 0xF4A8C8, x + w / 2 - w * 0.14, y + h / 2 - h * 0.17, w * 0.28, h * 0.34);
        oval(g, 0xE8D8F0, x + w / 2 - w * 0.06, y + h / 2 - h * 0.08, w * 0.12, h * 0.16);
        for (int i = 0; i < 4; i++) {                                                                      // little hearts in the corners
            double hx = i % 2 == 0 ? x + 20 : x + w - 26, hy = i < 2 ? y + 18 : y + h - 24;
            oval(g, 0xF4A8C8, hx, hy, 5, 5); oval(g, 0xF4A8C8, hx + 4, hy, 5, 5);
            g.setColor(c(0xF4A8C8)); g.fillPolygon(new int[]{(int) hx, (int) hx + 9, (int) hx + 4}, new int[]{(int) hy + 3, (int) hy + 3, (int) hy + 9}, 3);
        }
    }
    static void wallWindow(Graphics2D g, double x, double y, double w, double h) {
        inked(g, new RoundRectangle2D.Double(x, y, w, h, 4, 4), 0xF4F0E8, 2f);
        g.setPaint(new GradientPaint(0, (float) y, c(0x6A8AB8), 0, (float) (y + h), c(0xA8C4E0))); g.fill(new Rectangle2D.Double(x + 4, y + 4, w - 8, h - 8));
        line(g, 0xF4F0E8, 2.4f, x + w / 2, y + 4, x + w / 2, y + h - 4); line(g, 0xF4F0E8, 2.4f, x + 4, y + h / 2, x + w - 4, y + h / 2);
        line(g, 0xC8D8F0, 1f, x + 8, y + 8, x + 14, y + h / 2 - 3);                                        // rain on the glass
        for (int s = -1; s <= 1; s += 2) {                                                                // pink curtains + tie-backs
            double cx = s < 0 ? x - 4 : x + w - 10;
            Path2D cu = new Path2D.Double(); cu.moveTo(cx, y - 3); cu.lineTo(cx + 14, y - 3); cu.quadTo(cx + (s < 0 ? 8 : 6), y + h * 0.5, cx + 14, y + h + 2); cu.lineTo(cx, y + h + 2); cu.closePath();
            inked(g, cu, 0xF09AB4, 1.6f); line(g, 0xD8708E, 1f, cx + 4, y, cx + 4, y + h);
        }
        rect(g, INK, x - 6, y - 6, w + 12, 4, 2); rect(g, 0xB88A5A, x - 5, y - 5.5, w + 10, 2.5, 1);       // curtain rod
    }
    static void wallArt(Graphics2D g, double x, double y, double w, double h) {
        double fw = w * 0.42;
        inked(g, new RoundRectangle2D.Double(x, y, fw, h, 3, 3), 0xC8963C, 1.6f);                            // picture 1: a little house
        rect(g, 0xBEE4F8, x + 3, y + 3, fw - 6, h - 6, 1); rect(g, 0x7CC24E, x + 3, y + h - 9, fw - 6, 6, 0);
        g.setColor(c(0xE04848)); g.fillPolygon(new int[]{(int) (x + fw / 2 - 7), (int) (x + fw / 2 + 7), (int) (x + fw / 2)}, new int[]{(int) (y + h - 12), (int) (y + h - 12), (int) (y + 6)}, 3);
        rect(g, 0xF4E0B0, x + fw / 2 - 5, y + h - 13, 10, 7, 0);
        double x2 = x + w - fw;
        inked(g, new RoundRectangle2D.Double(x2, y + 2, fw, h - 4, 3, 3), 0xF4F0E8, 1.6f);                   // picture 2: a sun
        rect(g, 0xFFF4C8, x2 + 3, y + 5, fw - 6, h - 10, 1); oval(g, 0xF8B830, x2 + fw / 2 - 5, y + h / 2 - 5, 10, 10);
    }
    static void wallClock(Graphics2D g, double x, double y, double w, double h, int tick) {
        double d = Math.min(w, h);
        oval(g, INK, x, y, d, d); oval(g, 0x5AB0E0, x + 1.5, y + 1.5, d - 3, d - 3); oval(g, 0xFFFFFF, x + 4, y + 4, d - 8, d - 8);
        double cx = x + d / 2, cy = y + d / 2, a = tick * 0.02;
        line(g, INK, 1.8f, cx, cy, cx + Math.cos(a / 12 - Math.PI / 2) * d * 0.22, cy + Math.sin(a / 12 - Math.PI / 2) * d * 0.22);
        line(g, 0xE04848, 1.2f, cx, cy, cx + Math.cos(a - Math.PI / 2) * d * 0.32, cy + Math.sin(a - Math.PI / 2) * d * 0.32);
        oval(g, INK, cx - 1.5, cy - 1.5, 3, 3);
    }
    static void slippers(Graphics2D g, double x, double y, double w, double h) {
        for (int k = 0; k < 2; k++) {
            double sx = x + k * w * 0.52, sw = w * 0.42;
            inked(g, new RoundRectangle2D.Double(sx, y + k * 2, sw, h - 2, sw, sw), 0xF4A8C8, 1.4f);
            oval(g, 0xFFFFFF, sx + 2, y + k * 2 + 2, sw - 4, (h - 2) * 0.45);
            oval(g, 0xF06A9A, sx + sw / 2 - 2, y + k * 2 + 3, 4, 4);
        }
    }

    // =====================================================================
    // TOOL PICTURES (hotbar, toolbox, the tools lying in the house) - centred, about 48 x 48
    // =====================================================================
    /** @return true if this tool has a new picture (drawn here). */
    static boolean tool(Graphics2D g, String n) {
        switch (n) {
            case "garbage bag": {
                Path2D b = new Path2D.Double();
                b.moveTo(-4, -12); b.curveTo(-14, -8, -22, 6, -18, 16); b.curveTo(-14, 22, 14, 22, 18, 16); b.curveTo(22, 6, 14, -8, 4, -12); b.closePath();
                inked(g, b, 0x5A5E66, 2.2f);
                g.setColor(c(0x7A7E88)); g.fill(new Ellipse2D.Double(-15, -4, 12, 18));
                Path2D top = new Path2D.Double(); top.moveTo(-6, -11); top.lineTo(-10, -20); top.lineTo(-3, -16); top.lineTo(0, -22); top.lineTo(3, -16); top.lineTo(10, -20); top.lineTo(6, -11); top.closePath();
                inked(g, top, 0x4A4E56, 1.8f);
                rect(g, INK, -6, -13, 12, 4, 2);
                g.setColor(c(0xB8BEC8)); g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                Path2D z = new Path2D.Double(); z.moveTo(2, 0); z.lineTo(6, 6); z.lineTo(3, 7); z.lineTo(8, 14); g.draw(z); g.setStroke(new BasicStroke(1f));
                return true;
            }
            case "gloves": {
                Path2D h = new Path2D.Double();
                h.moveTo(-12, 16); h.lineTo(-13, 0); h.lineTo(-20, -6); h.quadTo(-21, -10, -17, -9); h.lineTo(-11, -4);      // thumb
                double[] fx = {-11, -5, 1, 7}; double[] ft = {-18, -22, -21, -16};
                for (int i = 0; i < 4; i++) { h.lineTo(fx[i], ft[i] + 2); h.quadTo(fx[i] + 2.5, ft[i] - 2, fx[i] + 5, ft[i] + 2); h.lineTo(fx[i] + 5, -2); }
                h.lineTo(12, 16); h.closePath();
                inked(g, h, 0xF4C050, 2f);
                g.setColor(c(0xFAD878)); g.fill(new Ellipse2D.Double(-8, -4, 10, 12));
                for (int i = 0; i < 3; i++) line(g, 0xC8902A, 1f, -6 + i * 6, -14, -6 + i * 6, -4);
                inked(g, new RoundRectangle2D.Double(-14, 13, 28, 8, 3, 3), 0xE05A48, 1.8f);
                for (int i = 0; i < 5; i++) line(g, 0xA8302A, 1f, -11 + i * 5.5, 14, -11 + i * 5.5, 20);
                return true;
            }
            case "loppers": {
                for (int s = -1; s <= 1; s += 2) {
                    Path2D hd = new Path2D.Double(); hd.moveTo(s * 2, 2); hd.quadTo(s * 9, 8, s * 15, 20); hd.lineTo(s * 10, 22); hd.quadTo(s * 4, 10, -s * 1, 4); hd.closePath();
                    inked(g, hd, 0xD83A34, 1.8f);
                    line(g, 0xF07A70, 1.2f, s * 5, 7, s * 11, 17);
                    Path2D bl = new Path2D.Double(); bl.moveTo(0, 2); bl.lineTo(-s * 3, 2); bl.lineTo(s * 4, -20); bl.lineTo(s * 7, -18); bl.closePath();
                    inked(g, bl, 0xC8CED6, 1.6f);
                }
                oval(g, INK, -3.5, -1.5, 7, 7); oval(g, 0x8A929C, -2, 0, 4, 4);
                return true;
            }
            case "toolkit": {
                inked(g, new RoundRectangle2D.Double(-8, -20, 16, 9, 5, 5), 0x2A2A30, 2f);
                inked(g, new RoundRectangle2D.Double(-21, -13, 42, 30, 8, 8), 0xE04848, 2.2f);
                rect(g, 0xF07A70, -18, -11, 36, 7, 5); rect(g, 0xB82A2A, -19, 9, 38, 6, 4);
                inked(g, new RoundRectangle2D.Double(-5, -1, 10, 5, 2, 2), 0xF8D040, 1.2f);
                return true;
            }
            case "first aid kit": {
                inked(g, new RoundRectangle2D.Double(-8, -20, 16, 9, 5, 5), 0x3A3A44, 2f);
                inked(g, new RoundRectangle2D.Double(-21, -13, 42, 30, 8, 8), 0xF4F6F8, 2.2f);
                rect(g, 0xC8CED6, -19, 9, 38, 6, 4); line(g, 0x9AA2AC, 1.2f, -21, -3, 21, -3);
                rect(g, 0xE04848, -3, -9, 6, 17, 1); rect(g, 0xE04848, -9, -3, 18, 6, 1);
                return true;
            }
            case "sandbags": {                                                            // flat burlap sack
                Path2D sk = new Path2D.Double();
                sk.moveTo(-23, -2); sk.quadTo(-24, -9, -16, -11); sk.quadTo(0, -15, 16, -12); sk.quadTo(24, -10, 23, -2);
                sk.quadTo(25, 9, 17, 12); sk.quadTo(0, 16, -17, 13); sk.quadTo(-25, 10, -23, -2); sk.closePath();
                inked(g, sk, 0xC88E58, 2.2f);
                Shape clip = g.getClip(); g.clip(sk);
                for (int i = -6; i < 12; i++) { line(g, 0xA8723E, 0.9f, -26 + i * 4.5, -16, -18 + i * 4.5, 16); line(g, 0xE2B07C, 0.8f, -26 + i * 4.5, 16, -18 + i * 4.5, -16); }
                g.setColor(new Color(90, 50, 20, 90)); g.fill(new Ellipse2D.Double(-22, 4, 44, 14));             // shade at the bottom
                g.setClip(clip);
                line(g, 0x8A5428, 1.6f, -14, -9, 14, -10);                                            // seam
                for (int s2 = -1; s2 <= 1; s2 += 2) { inked(g, new Ellipse2D.Double(s2 * 21 - 3, -12, 6, 6), 0xB87A44, 1.2f); }   // tied corners
                return true;
            }
            case "chainsaw": {
                g.rotate(-0.55);
                Path2D bar = new Path2D.Double(); bar.moveTo(-26, -5); bar.lineTo(4, -6); bar.lineTo(4, 6); bar.lineTo(-26, 5); bar.quadTo(-31, 0, -26, -5); bar.closePath();
                for (int i = 0; i < 9; i++) { double tx = -26 + i * 3.6; g.setColor(c(INK)); g.fillPolygon(new int[]{(int) tx, (int) tx + 2, (int) tx + 4}, new int[]{-5, -9, -5}, 3); g.fillPolygon(new int[]{(int) tx, (int) tx + 2, (int) tx + 4}, new int[]{5, 9, 5}, 3); }
                inked(g, bar, 0x9AA2AC, 1.8f);
                line(g, 0xE4E8EE, 1.6f, -22, -1, 0, -2);
                inked(g, new RoundRectangle2D.Double(2, -9, 14, 18, 4, 4), 0xE04848, 1.8f);
                Path2D body = new Path2D.Double(); body.moveTo(10, -8); body.lineTo(24, -10); body.lineTo(26, 8); body.lineTo(12, 10); body.closePath();
                inked(g, body, 0xF08A2A, 1.8f);
                g.setColor(c(INK)); g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(new Arc2D.Double(14, -18, 14, 14, 0, 180, Arc2D.OPEN)); g.setStroke(new BasicStroke(1f));
                rect(g, 0xFFC070, 15, -5, 6, 3, 1);
                return true;
            }
            case "shovel": {
                g.rotate(0.1);
                inked(g, new RoundRectangle2D.Double(-3, -16, 6, 30, 3, 3), 0xD8763A, 1.8f);
                line(g, 0xF4A070, 1f, -1, -14, -1, 12);
                Path2D grip = new Path2D.Double(); grip.moveTo(-8, -18); grip.lineTo(8, -18); grip.lineTo(4, -26); grip.lineTo(-4, -26); grip.closePath();
                g.setColor(c(INK)); g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(grip);
                g.setColor(c(0x2E3A56)); g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(grip); g.setStroke(new BasicStroke(1f));
                Path2D bl = new Path2D.Double(); bl.moveTo(-9, 12); bl.lineTo(9, 12); bl.lineTo(9, 22); bl.quadTo(4, 28, 0, 30); bl.quadTo(-4, 28, -9, 22); bl.closePath();
                inked(g, bl, 0x34446A, 2f);
                line(g, 0x6A7CA8, 1.2f, -5, 15, -5, 23);
                return true;
            }
            default: return false;
        }
    }

    // =====================================================================
    // SLEEPING DOG (orange, curled up)
    // =====================================================================
    static void sleepingDog(Graphics2D g, double x, double y, double s) {
        AffineTransform o = g.getTransform(); g.translate(x, y); g.scale(s, s);
        ovalA(g, 0x000000, 45, -20, 8, 40, 10);
        Path2D tail = new Path2D.Double(); tail.moveTo(14, 6); tail.quadTo(26, 8, 22, 14); tail.quadTo(16, 18, 6, 12);
        g.setColor(c(INK)); g.setStroke(new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(tail);
        g.setColor(c(0xF0A048)); g.setStroke(new BasicStroke(3.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(tail); g.setStroke(new BasicStroke(1f));
        inked(g, new Ellipse2D.Double(-14, -8, 32, 20), 0xF0A048, 2f);                                   // body
        oval(g, 0xF8C478, -6, -4, 18, 9);
        inked(g, new Ellipse2D.Double(-22, -12, 20, 18), 0xF0A048, 2f);                                   // head
        Path2D ear = new Path2D.Double(); ear.moveTo(-16, -10); ear.quadTo(-24, -10, -22, 0); ear.quadTo(-17, -2, -12, -8); ear.closePath();
        inked(g, ear, 0xD87A2A, 1.6f);
        oval(g, 0xF8D498, -20, -2, 12, 7);                                                                 // muzzle
        oval(g, INK, -21, -1, 3.5, 2.6);                                                                   // nose
        g.setColor(c(INK)); g.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Double(-15, -7, 5, 3, 180, 180, Arc2D.OPEN)); g.draw(new Arc2D.Double(-9, -7, 5, 3, 180, 180, Arc2D.OPEN)); g.setStroke(new BasicStroke(1f));
        inked(g, new RoundRectangle2D.Double(-6, 6, 9, 6, 4, 4), 0xF0A048, 1.6f);                           // paws
        inked(g, new RoundRectangle2D.Double(4, 7, 9, 6, 4, 4), 0xF0A048, 1.6f);
        g.setFont(new Font("SansSerif", Font.BOLD, 8)); g.setColor(c(0x5A6A8A)); g.drawString("z", 0f, -12f); g.drawString("z", 5f, -17f);
        g.setTransform(o);
    }
}