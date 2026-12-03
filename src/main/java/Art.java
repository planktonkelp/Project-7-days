/** Drawing code for the top-down world: furniture and the "problem" visuals (pending / fixed) for every task. */
final class Art {
    /** The flashlight lives on its table in the Garage (after the first power outage). */
    static boolean flashlightHome = false;
    private Art() { }

    // ---------------- tiny helpers ----------------
    static Color c(int rgb) { return new Color(rgb); }
    static Color ca(int rgb, int a) { return new Color((a << 24) | (rgb & 0xFFFFFF), true); }
    static int shade(int rgb, double f) {
        int r = (int) Math.min(255, ((rgb >> 16) & 255) * f), g = (int) Math.min(255, ((rgb >> 8) & 255) * f), b = (int) Math.min(255, (rgb & 255) * f);
        return (r << 16) | (g << 8) | b;
    }
    static void rr(Graphics2D g, int rgb, double x, double y, double w, double h, double arc) { g.setColor(c(rgb)); g.fill(new RoundRectangle2D.Double(x, y, w, h, arc, arc)); }
    static void rra(Graphics2D g, int rgb, int a, double x, double y, double w, double h, double arc) { g.setColor(ca(rgb, a)); g.fill(new RoundRectangle2D.Double(x, y, w, h, arc, arc)); }
    static void ov(Graphics2D g, int rgb, double x, double y, double w, double h) { g.setColor(c(rgb)); g.fill(new Ellipse2D.Double(x, y, w, h)); }
    static void ova(Graphics2D g, int rgb, int a, double x, double y, double w, double h) { g.setColor(ca(rgb, a)); g.fill(new Ellipse2D.Double(x, y, w, h)); }
    static void ln(Graphics2D g, int rgb, float w, double x1, double y1, double x2, double y2) {
        g.setColor(c(rgb)); g.setStroke(new BasicStroke(w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(new Line2D.Double(x1, y1, x2, y2)); g.setStroke(new BasicStroke(1f));
    }
    static void outline(Graphics2D g, int rgb, double x, double y, double w, double h, double arc) {
        g.setColor(c(rgb)); g.setStroke(new BasicStroke(1.4f)); g.draw(new RoundRectangle2D.Double(x, y, w, h, arc, arc)); g.setStroke(new BasicStroke(1f));
    }
    /** Furniture block in 3/4 view: lighter top face, darker front face of height d at the bottom. */
    static void box(Graphics2D g, double x, double y, double w, double h, double d, int top) {
        g.setColor(new Color(0, 0, 0, 55)); g.fill(new RoundRectangle2D.Double(x + 2, y + 4, w, h, 8, 8));
        rr(g, shade(top, 0.72), x, y + h - d - 4, w, d + 4, 6);
        g.setPaint(new GradientPaint(0, (float) y, c(shade(top, 1.08)), 0, (float) (y + h - d), c(top)));
        g.fill(new RoundRectangle2D.Double(x, y, w, h - d, 8, 8));
        outline(g, shade(top, 0.55), x, y, w, h, 8);
    }
    static void puddle(Graphics2D g, double x, double y, double w, double h) {
        ova(g, 0x3C86D2, 170, x, y, w, h); ova(g, 0xDCF0FF, 150, x + w * 0.2, y + h * 0.2, w * 0.3, h * 0.2);
    }
    static void drops(Graphics2D g, int tick, double x, double y0, double y1) {
        for (int i = 0; i < 3; i++) { double t = ((tick * 2 + i * 23) % 70) / 70.0; ova(g, 0x6EB4F0, 220, x + i * 7 - 7, y0 + (y1 - y0) * t, 4, 7); }
    }
    static void zig(Graphics2D g, double x, double y, double dx, double dy, int n) {
        Path2D p = new Path2D.Double(); p.moveTo(x, y);
        for (int i = 1; i <= n; i++) p.lineTo(x + dx * i / n + (i % 2 == 0 ? -3 : 3), y + dy * i / n);
        g.draw(p);
    }
    static void plank(Graphics2D g, double x, double y, double w, double h) {
        rr(g, 0xD9AE70, x, y, w, h, 3); outline(g, 0x8A6128, x, y, w, h, 3);
        ov(g, 0x4A4A52, x + 3, y + h / 2 - 2, 4, 4); ov(g, 0x4A4A52, x + w - 7, y + h / 2 - 2, 4, 4);
    }
    static void wind(Graphics2D g, int tick, double x, double y) {
        g.setColor(ca(0xFFFFFF, 190)); g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < 3; i++) {
            double o = ((tick * 3 + i * 17) % 50) - 25;
            Path2D p = new Path2D.Double(); p.moveTo(x + o, y + i * 9); p.curveTo(x + o + 12, y + i * 9 - 5, x + o + 24, y + i * 9 + 5, x + o + 36, y + i * 9);
            g.draw(p);
        }
        g.setStroke(new BasicStroke(1f));
    }
    static void can(Graphics2D g, double x, double y, int rgb) { rr(g, rgb, x, y, 9, 11, 3); rr(g, 0xE8E8EE, x, y, 9, 3, 2); }
    static void leaf(Graphics2D g, double x, double y, int rgb) { ova(g, rgb, 230, x, y, 9, 5); }
    static void pot(Graphics2D g, double x, double y, double w) {
        rr(g, 0xB9653A, x + w * 0.25, y + w * 0.55, w * 0.5, w * 0.4, 4);
        for (int i = 0; i < 5; i++) ov(g, i % 2 == 0 ? 0x3E9A4A : 0x58B85C, x + w * (0.05 + 0.17 * i), y + w * (0.1 + (i % 3) * 0.12), w * 0.34, w * 0.34);
    }

    // ================== furniture / decoration ==================
    /** state: for trees, the status of the matching task (0 not today, 1 pending, 2 done). */
    static void prop(Graphics2D g, Floorplan.Prop p, int tick, int state) {
        double x = p.x, y = p.y, w = p.w, h = p.h;
        if (Furniture.draw(g, p, tick)) return;                                    // the detailed furniture + wall decorations
        switch (p.type) {
            case "rug": {
                int col = p.col == 0 ? 0xB8505A : p.col;
                rr(g, col, x, y, w, h, 14); rr(g, shade(col, 1.18), x + 5, y + 5, w - 10, h - 10, 10);
                outline(g, shade(col, 0.7), x + 5, y + 5, w - 10, h - 10, 10);
                for (double u = x + 16; u < x + w - 10; u += 22) ova(g, shade(col, 0.8) , 150, u, y + h / 2 - 5, 10, 10);
                break;
            }
            case "stairs": {
                boolean up = p.room.floor == 0;
                rr(g, 0x5A4636, x - 3, y, w + 6, h, 4);
                int n = 6; double sh = h / n;
                for (int i = 0; i < n; i++) {
                    int c1 = up ? shade(0xD6B07C, 0.78 + 0.07 * i) : shade(0xD6B07C, 1.1 - 0.07 * i);
                    rr(g, c1, x, y + i * sh, w, sh - 1.5, 2);
                    rr(g, shade(c1, 0.75), x, y + (i + 1) * sh - 3.5, w, 2, 1);
                }
                g.setFont(new Font("SansSerif", Font.BOLD, 13)); g.setColor(Color.WHITE);
                String t = up ? "UP" : "DOWN"; g.drawString(t, (float) (x + w / 2 - g.getFontMetrics().stringWidth(t) / 2.0), (float) (y + h / 2 + 5));
                break;
            }
            case "path": {
                rr(g, 0xCFC6B4, x, y, w, h, 6);
                for (double v = y + 4; v < y + h - 8; v += 22) { outline(g, 0xA89E8A, x + 3, v, w - 6, 18, 5); }
                break;
            }
            case "mat": rr(g, p.col, x, y, w, h, 10); outline(g, shade(p.col, 0.7), x + 3, y + 3, w - 6, h - 6, 8); break;
            case "garden": garden(g, x, y, w, h, tick); break;
            case "cabinet": box(g, x, y, w, h, 16, 0xA8744A); rr(g, 0x7A4E2E, x + w * 0.25, y + h - 12, 6, 4, 2); rr(g, 0x7A4E2E, x + w * 0.7, y + h - 12, 6, 4, 2); break;
            case "tv": {
                box(g, x, y + h * 0.55, w, h * 0.45, 8, 0x6B4A32);
                rr(g, 0x1A1D26, x + 8, y, w - 16, h * 0.62, 5); rr(g, 0x2C3A52, x + 12, y + 4, w - 24, h * 0.62 - 9, 3);
                ova(g, 0x7CB4FF, 90, x + 18, y + 7, w * 0.3, 8);
                break;
            }
            case "sofa": {
                box(g, x, y, w, h, 20, 0xC85A78);
                rr(g, 0xB04868, x - 4, y + 6, 12, h - 6, 6); rr(g, 0xB04868, x + w - 8, y + 6, 12, h - 6, 6);
                int n = (int) (w / 38);
                for (int i = 0; i < n; i++) rr(g, 0xDC7090, x + 8 + i * ((w - 16) / n), y + 5, (w - 16) / n - 3, h - 22, 6);
                break;
            }
            case "coffee": box(g, x, y, w, h, 10, 0xB98450); ova(g, 0xFFFFFF, 80, x + 8, y + 5, w * 0.4, 6); break;
            case "armchair": box(g, x, y, w, h, 16, 0x5A8CC8); rr(g, 0x4A78B0, x - 3, y + 8, 10, h - 8, 5); rr(g, 0x4A78B0, x + w - 7, y + 8, 10, h - 8, 5); rr(g, 0x72A4DC, x + 8, y + 6, w - 16, h - 24, 6); break;
            case "plant": pot(g, x, y, Math.min(w, h)); break;
            case "shelf": {
                box(g, x, y, w, h, 12, 0x8E5E38);
                boolean vert = h > w;
                int[] cols = {0xD84A4A, 0x4A8AD8, 0xE8C040, 0x58B058, 0xA05AC8};
                if (vert) for (double v = y + 6, k = 0; v < y + h - 18; v += 10, k++) rr(g, cols[(int) k % 5], x + 6, v, w - 12, 7, 2);
                else for (double u = x + 6, k = 0; u < x + w - 12; u += 12, k++) rr(g, cols[(int) k % 5], u, y + 6, 9, h - 22, 2);
                break;
            }
            case "sink": box(g, x, y, w, h, 12, 0xE8EEF2); ov(g, 0xB4D0E4, x + w * 0.2, y + 4, w * 0.6, h - 20); rr(g, 0x9AA4AE, x + w / 2 - 2, y + 1, 4, 8, 2); break;
            case "counter": box(g, x, y, w, h, 16, 0xC4B49C); rr(g, 0x8A6A48, x + 3, y + h - 15, w - 6, 3, 1); break;
            case "stove": {
                box(g, x, y, w, h, 14, 0x4A4E58);
                for (int a = 0; a < 2; a++) for (int b = 0; b < 2; b++) { ov(g, 0x20222A, x + 6 + a * (w / 2 - 4), y + 3 + b * 9, 12, 8); }
                ov(g, 0xA4AEB8, x + 3, y + 1, 17, 12); ov(g, 0x6E7884, x + 6, y + 3, 11, 8); rr(g, 0x3A3E48, x + 19, y + 5, 7, 3, 1);
                ov(g, 0x30333C, x + w / 2 + 2, y + 10, 14, 10); ln(g, 0x30333C, 3f, x + w / 2 + 14, y + 15, x + w / 2 + 22, y + 15);
                break;
            }
            case "fridge": box(g, x, y, w, h, 26, 0xE4EAF0); rr(g, 0x9AA4AE, x + w - 10, y + h - 24, 4, 14, 2); ln(g, 0xB4BCC6, 1.4f, x + 4, y + h - 27, x + w - 4, y + h - 27); break;
            case "island": {
                box(g, x, y, w, h, 14, 0xD2B488);
                ov(g, 0xFFFFFF, x + 10, y + 8, 15, 10); ov(g, 0xDCE8F4, x + 13, y + 10, 9, 6); ov(g, 0xFFFFFF, x + 32, y + 8, 15, 10); ov(g, 0xDCE8F4, x + 35, y + 10, 9, 6);
                ov(g, 0xE05A48, x + w - 36, y + 7, 14, 10); ov(g, 0xF4A830, x + w - 32, y + 5, 7, 6); ov(g, 0x6AB84A, x + w - 26, y + 6, 6, 5); ov(g, 0xE85A5A, x + w - 16, y + 9, 8, 8);
                break;
            }
            case "bin": ov(g, 0x6E7884, x, y + h * 0.15, w, h * 0.85); ov(g, 0x8A94A0, x + 2, y + 2, w - 4, h * 0.6); break;
            case "dtable": diningTable(g, x, y, w, h); break;
            case "pantry": {
                box(g, x, y, w, h, 14, 0xB4814E);
                for (int r = 0; r < 2; r++) ln(g, 0x6E4A28, 3f, x + 5, y + 6 + r * 14, x + w - 5, y + 6 + r * 14);
                break;
            }
            case "shoes": box(g, x, y, w, h, 12, 0x8E6A4A); rr(g, 0xE8E8EE, x + 6, y + 4, 12, 7, 3); rr(g, 0xD84A4A, x + 24, y + 4, 12, 7, 3); break;
            case "coat": ln(g, 0x6E4A28, 4f, x + w / 2, y, x + w / 2, y + h - 4); rr(g, 0x5A8CC8, x + 2, y + 6, w - 4, h * 0.6, 6); ov(g, 0x6E4A28, x + w / 2 - 8, y + h - 8, 16, 8); break;
            case "car": carTop(g, x + w / 2, y + h / 2, -Math.PI / 2, false); break;           // parked in the garage, nose in
            case "drivecar": carTop(g, x + w / 2, y + h / 2, -Math.PI / 2, false); break;      // waiting on the driveway
            case "leak": {                                                                   // attic: rain drips through the ceiling into a puddle (state 1)
                if (state != 1) break;
                double lx = x + w / 2, ly = y + h * 0.35;
                ov(g, 0x6A5A3E, lx - 22, ly - 14, 44, 18); ov(g, 0x4A3E2A, lx - 14, ly - 10, 28, 10);   // wet stain on the ceiling
                puddle(g, lx - 34, y + h - 30, 68, 26);
                drops(g, tick, lx - 6, ly - 4, y + h - 18); drops(g, tick + 17, lx + 8, ly - 2, y + h - 14);
                break;
            }
            case "parkspot": {                                                               // state 1: the parking place is marked
                if (state != 1) break;
                g.setColor(ca(0xFFE070, 230)); g.setStroke(new BasicStroke(4f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{12f, 8f}, 0f));
                g.draw(new RoundRectangle2D.Double(x, y, w, h, 10, 10)); g.setStroke(new BasicStroke(1f));
                ova(g, 0xFFE070, 40, x + 4, y + 4, w - 8, h - 8);
                g.setFont(new Font("SansSerif", Font.BOLD, 44)); g.setColor(ca(0xFFE070, 200));
                g.drawString("P", (float) (x + w / 2 - 14), (float) (y + h / 2 + 16));
                break;
            }
            case "bench": box(g, x, y, w, h, 18, 0x9A7448); rr(g, 0x5A3A22, x + 6, y + h - 14, 5, 12, 1); rr(g, 0x5A3A22, x + w - 11, y + h - 14, 5, 12, 1); break;
            case "bush": Decor.bush(g, x, y, w, h, p.x + p.y); break;                       // leafy bush with little flowers
            case "tree": {
                boolean big = p.col == 1;
                if (big && state == 2) {                                                   // removed: stump + logs
                    double sx = x + w * 0.38, sy = y + h * 0.5;
                    ov(g, 0x5A2A1A, sx - 2, sy - 2, 44, 30); ov(g, 0xC97A5A, sx, sy, 40, 26); ov(g, 0xF0C890, sx + 5, sy + 3, 30, 16);
                    g.setColor(c(0xC89A62)); g.setStroke(new BasicStroke(1.2f)); g.draw(new Ellipse2D.Double(sx + 11, sy + 7, 18, 8)); g.setStroke(new BasicStroke(1f));
                    log(g, x + w * 0.08, y + h * 0.78, 56); log(g, x + w * 0.6, y + h * 0.84, 50);
                    break;
                }
                // cartoon tree like the reference: flared trunk with a fork, wavy leafy crown.
                // Neat and round once pruned (state 2); shaggy and overgrown before.
                boolean neat = !big && state == 2;
                cartoonTree(g, x, y, w, h, big ? 10 : 0, neat, p.x * 7 + p.y);
                break;
            }
            case "mailbox": rr(g, 0x6E4A28, x + w * 0.4, y + h * 0.4, 5, h * 0.6, 1); rr(g, 0x4A78B0, x, y, w, h * 0.5, 6); rr(g, 0xE04040, x + w - 4, y - 3, 3, 9, 1); break;
            case "palm": Decor.bigTree(g, x, y, w, h); break;                                // the big round tree in the Backyard
            case "bed": Decor.bed(g, x, y, w, h); break;
            case "dresser": Decor.dresser(g, x, y, w, h); break;
            case "bedrug": Decor.bedRug(g, x, y, w, h); break;
            case "wallwindow": Decor.wallWindow(g, x, y, w, h); break;
            case "wallart": Decor.wallArt(g, x, y, w, h); break;
            case "wallclock": Decor.wallClock(g, x, y, w, h, tick); break;
            case "slippers": Decor.slippers(g, x, y, w, h); break;
            case "toilet": rr(g, 0xE8EEF2, x + 4, y, w - 8, 14, 4); ov(g, 0xF4F8FA, x + 2, y + 10, w - 4, h - 12); ov(g, 0xC8D8E4, x + 8, y + 16, w - 16, h - 24); break;
            case "tub": {
                box(g, x, y, w, h, 14, 0xEEF2F6); rr(g, 0x9CD0F0, x + 6, y + 6, w - 12, h - 26, 14); ova(g, 0xFFFFFF, 110, x + 12, y + 10, w * 0.3, 7);
                break;
            }
            case "desk": box(g, x, y, w, h, 14, 0xA07848); rr(g, 0x20242C, x + w * 0.55, y + 2, 34, 22, 3); rr(g, 0x4C7CC0, x + w * 0.55 + 3, y + 4, 28, 16, 2); rr(g, 0xD8DCE4, x + w * 0.2, y + h - 28, 40, 10, 3); break;
            case "table": box(g, x, y, w, h, 10, 0xB98450); break;
            case "crate": box(g, x, y, w, h, 10, 0xC49A58); ln(g, 0x8A6128, 1.6f, x + 3, y + 3, x + w - 3, y + h - 12); ln(g, 0x8A6128, 1.6f, x + w - 3, y + 3, x + 3, y + h - 12); break;
            case "trunk": box(g, x, y, w, h, 14, 0x7A4E3A); rr(g, 0xE0C060, x + w / 2 - 4, y + h - 18, 8, 8, 2); break;
            case "lamp": ov(g, 0xFFF0A0, x - 6, y - 6, w + 12, h + 12); ova(g, 0xFFF0A0, 90, x - 14, y - 14, w + 28, h + 28); ov(g, 0xE8B040, x, y, w, h); break;
            case "sidetable": box(g, x, y, w, h, 8, 0xA87848); ova(g, 0xFFF0A0, 90, x - 8, y - 8, w + 16, h * 0.8 + 16); ov(g, 0xE8B040, x + w * 0.28, y + h * 0.08, w * 0.44, w * 0.44); rr(g, 0x4A78B0, x + w * 0.1, y + h * 0.45, 9, 7, 2); break;
            case "fan": {
                double d = Math.min(w, h), cx = x + d / 2, cy = y + d / 2;
                ova(g, 0x000000, 50, x + 2, y + 4, d, d); ov(g, 0x8A94A0, x, y, d, d); ova(g, 0xDCE8F0, 220, x + 2, y + 2, d - 4, d - 4);
                for (int k = 0; k < 3; k++) { double an = tick * 0.35 + k * 2.094; ln(g, 0x6E9CC0, 6f, cx, cy, cx + Math.cos(an) * d * 0.4, cy + Math.sin(an) * d * 0.4); }
                ov(g, 0x4A4E58, cx - 4, cy - 4, 8, 8); break;
            }
            case "cart": {
                box(g, x, y, w, h, 10, 0xDDE4EA);
                ov(g, 0xFFFFFF, x + 6, y + 5, 14, 9); ov(g, 0xDCE8F4, x + 9, y + 7, 8, 5); ov(g, 0xFFFFFF, x + 8, y + 8, 14, 9); ov(g, 0xE05A48, x + w - 20, y + 6, 9, 9); ov(g, 0x5A8CC8, x + w - 28, y + 9, 8, 8);
                ln(g, 0x9AA4AE, 2f, x + 4, y + h - 14, x + w - 4, y + h - 14); break;
            }
            case "ktable": {
                rr(g, 0x8A5A36, x + w * 0.18, y - 10, 16, 14, 4); rr(g, 0x8A5A36, x + w * 0.62, y + h - 4, 16, 14, 4);
                box(g, x, y, w, h, 12, 0xC9A070);
                ov(g, 0xFFFFFF, x + w * 0.14, y + 6, 14, 9); ov(g, 0xDCE8F4, x + w * 0.14 + 3, y + 8, 8, 5); ov(g, 0xFFFFFF, x + w * 0.62, y + 6, 14, 9); ov(g, 0xDCE8F4, x + w * 0.62 + 3, y + 8, 8, 5);
                ov(g, 0xE05A48, x + w * 0.4, y + 8, 12, 9); ov(g, 0xFFFFFF, x + w * 0.45, y + 18, 8, 6); break;
            }
            case "sideboard": {
                box(g, x, y, w, h, 16, 0x7A5236);
                ov(g, 0xFFFFFF, x + 6, y + 4, 13, 8); ov(g, 0xDCE8F4, x + 8, y + 5, 9, 5); ov(g, 0xFFFFFF, x + 8, y + 7, 13, 8);
                ov(g, 0x9CD0F0, x + w - 24, y + 5, 7, 7); ov(g, 0x9CD0F0, x + w - 14, y + 6, 7, 7);
                ln(g, 0xD8C09A, 1.4f, x + w / 2, y + h - 15, x + w / 2, y + h - 4); break;
            }
            case "console": {
                box(g, x, y, w, h, 10, 0x6B4A32);
                ov(g, 0x4A8AD8, x + w * 0.12, y + 4, 11, 9); leaf(g, x + w * 0.12 - 3, y - 2, 0xE85A9A); leaf(g, x + w * 0.12 + 4, y - 3, 0x58B058);
                rr(g, 0xD8C09A, x + w * 0.6, y + 4, 16, 8, 3); ov(g, 0xE8B040, x + w * 0.6 + 4, y + 6, 4, 4); break;
            }
            case "umbrella": {
                ov(g, 0x6E7884, x, y + h * 0.25, w, h * 0.75);
                ov(g, 0xD84A4A, x + 1, y, w * 0.5, w * 0.5); ov(g, 0x4A78B0, x + w * 0.38, y + 3, w * 0.5, w * 0.5); ov(g, 0xE8C040, x + w * 0.1, y + w * 0.35, w * 0.5, w * 0.5);
                ln(g, 0x4A3A2A, 2f, x + w * 0.3, y + w * 0.25, x + w * 0.4, y + h * 0.7); break;
            }
            case "charger": {                                                                 // Robi's charging station: a pad + a post with a screen
                boolean ready = (state & 1) != 0, sleeping = (state & 2) != 0;
                double cx = x + w / 2, glow = 0.5 + 0.5 * Math.sin(tick * 0.12);
                // post with a little screen at the back (against the wall)
                rr(g, 0x2A3040, cx - 12, y - 2, 24, 30, 6); rr(g, 0x4A5468, cx - 10, y, 20, 26, 5);
                rr(g, sleeping ? 0x50F080 : ready ? 0x7CF0A0 : 0x2E7AC8, cx - 7, y + 4, 14, 10, 3);
                g.setColor(c(0xFFFFFF)); g.fillPolygon(new int[]{(int) cx + 1, (int) cx - 3, (int) cx, (int) cx - 1, (int) cx + 3, (int) cx}, new int[]{(int) y + 5, (int) y + 10, (int) y + 10, (int) y + 13, (int) y + 8, (int) y + 8}, 6);
                // the pad
                double py0 = y + 22, ph = h - 22;
                if (ready || sleeping) ova(g, sleeping ? 0x50F080 : 0x7CF0A0, (int) (60 + 80 * glow), x - 6, py0 - 6, w + 12, ph + 12);
                ov(g, 0x1E2230, x, py0, w, ph); ov(g, 0x3A4258, x + 3, py0 + 2, w - 6, ph - 5);
                g.setColor(c(ready || sleeping ? 0x7CF0A0 : 0x3CB4FF)); g.setStroke(new BasicStroke(3f)); g.draw(new Ellipse2D.Double(x + 9, py0 + 6, w - 18, ph - 14)); g.setStroke(new BasicStroke(1f));
                double bx = cx, by = py0 + ph / 2 - 2;                                           // lightning bolt on the pad
                g.setColor(c(ready || sleeping ? 0xFFF080 : 0xFFD040));
                g.fillPolygon(new int[]{(int) bx + 4, (int) bx - 8, (int) bx - 1, (int) bx - 5, (int) bx + 8, (int) bx + 1}, new int[]{(int) by - 12, (int) by + 2, (int) by + 2, (int) by + 12, (int) by - 3, (int) by - 3}, 6);
                break;
            }
            case "toolbox": {                                                                 // red metal toolbox with a handle (3/4 view)
                ova(g, 0x000000, 50, x + 2, y + h - 10, w, 12);
                rr(g, 0x6A1010, x, y + 8, w, h - 10, 6);                                   // body
                g.setPaint(new GradientPaint(0, (float) y + 8, c(0xE83A30), 0, (float) (y + h), c(0xA81E18)));
                g.fill(new RoundRectangle2D.Double(x + 2, y + 10, w - 4, h - 14, 5, 5));
                rr(g, 0x6A1010, x - 1, y + 4, w + 2, 12, 4); rr(g, 0xF0584A, x + 1, y + 6, w - 2, 8, 3);   // lid
                rra(g, 0xFFFFFF, 70, x + 4, y + 7, w - 8, 3, 2);
                rr(g, 0x2A2A30, x + w / 2 - 12, y - 2, 24, 7, 3); rr(g, 0x8A9098, x + w / 2 - 10, y, 20, 3, 2);   // handle
                for (double lx : new double[]{x + 7, x + w - 13}) { rr(g, 0x3A3A40, lx, y + 13, 6, 8, 2); rr(g, 0xD8DCE0, lx + 1, y + 14, 4, 4, 1); }   // latches
                rr(g, 0x8A1414, x + 4, y + h * 0.62, w - 8, 3, 1);                               // drawer line
                rr(g, 0xD8DCE0, x + w / 2 - 6, y + h * 0.62 + 6, 12, 4, 2);                      // drawer pull
                break;
            }
            case "washer": {
                box(g, x, y, w, h, 10, 0xE4EAF0);
                ov(g, 0x9AA4AE, x + w / 2 - 11, y + h * 0.28, 22, 22); ov(g, 0x7CB4E8, x + w / 2 - 8, y + h * 0.28 + 3, 16, 16); ova(g, 0xFFFFFF, 130, x + w / 2 - 5, y + h * 0.28 + 5, 6, 5);
                ov(g, 0x4A78B0, x + 4, y + 3, 5, 5); ov(g, 0xE05A48, x + 12, y + 3, 5, 5); break;
            }
            case "ladder": {
                ova(g, 0x000000, 45, x + 3, y + 3, w, h);
                ln(g, 0xB07840, 4f, x + 4, y, x + 4, y + h); ln(g, 0xB07840, 4f, x + w - 4, y, x + w - 4, y + h);
                for (double v = y + 6; v < y + h - 3; v += 11) ln(g, 0xD8A060, 3f, x + 4, v, x + w - 4, v); break;
            }
            case "bike": Decor.bike(g, x, y, w, h); break;                                   // red bicycle with a basket
            case "grill": {
                double d = Math.min(w, h);
                ova(g, 0x000000, 50, x + 2, y + 4, d, d); ov(g, 0x2A2A30, x, y, d, d); ov(g, 0x4A4E58, x + 3, y + 3, d - 6, d - 6);
                for (int k = 1; k < 5; k++) ln(g, 0x8A94A0, 1.5f, x + 6, y + k * d / 5, x + d - 6, y + k * d / 5);
                ova(g, 0xFF8A30, 160, x + d * 0.3, y + d * 0.3, d * 0.4, d * 0.4); break;
            }
            case "nightstand": box(g, x, y, w, h, 8, 0xA87848); ova(g, 0xFFF0A0, 90, x - 8, y - 8, w + 16, h * 0.7 + 16); ov(g, 0xE8B040, x + w * 0.3, y + h * 0.08, w * 0.4, w * 0.4); rr(g, 0x20242C, x + w * 0.1, y + h * 0.5, 10, 6, 2); break;
            case "wardrobe": {
                box(g, x, y, w, h, 20, 0x8A5E3C);
                ln(g, 0x5A3A22, 1.6f, x + w / 2, y + h - 20, x + w / 2, y + h - 3); rr(g, 0xE0C060, x + w / 2 - 6, y + h - 14, 3, 7, 1); rr(g, 0xE0C060, x + w / 2 + 3, y + h - 14, 3, 7, 1); break;
            }
            case "hamper": {
                ov(g, 0xB89050, x, y + h * 0.1, w, h * 0.9); ov(g, 0xE8C888, x + 3, y + 2, w - 6, h * 0.7);
                shirt(g, x + w * 0.38, y + h * 0.12, w * 0.42, 0x5A8CC8); shirt(g, x + w * 0.64, y + h * 0.22, w * 0.36, 0xE85A5A);   // clothes in the basket
                ln(g, 0x8A6A3A, 1.4f, x + w * 0.15, y + h * 0.55, x + w * 0.85, y + h * 0.55); break;
            }
            case "towels": {
                rr(g, 0xC8D0D8, x, y, w, 4, 2);
                rr(g, 0x5A8CC8, x + 3, y + 2, w * 0.28, h, 3); rr(g, 0xF4A8C0, x + w * 0.36, y + 2, w * 0.28, h, 3); rr(g, 0xFFFFFF, x + w * 0.68, y + 2, w * 0.28, h, 3); break;
            }
            case "chair": {
                ova(g, 0x000000, 40, x + 2, y + 3, w, h); rr(g, 0x8A5A36, x, y + h * 0.35, w, h * 0.65, 5); rr(g, 0x6E4A28, x, y, w, h * 0.3, 3); ova(g, 0xD84A4A, 200, x + 4, y + h * 0.45, w - 8, h * 0.4); break;
            }
            case "globe": {
                rr(g, 0x6E4A28, x + w * 0.22, y + w * 0.8, w * 0.56, w * 0.2, 2);
                ov(g, 0x4A8AD8, x, y, w, w); ova(g, 0x58B058, 230, x + w * 0.2, y + w * 0.22, w * 0.35, w * 0.3); ova(g, 0x58B058, 230, x + w * 0.55, y + w * 0.5, w * 0.25, w * 0.25);
                ln(g, 0xC8A050, 1.6f, x + w * 0.1, y + w * 0.9, x + w * 0.9, y + w * 0.1); break;
            }
            case "roofladder": {                                                         // ladder going up through a hole in the ceiling
                rr(g, 0x1A1410, x - 2, y - 2, w + 4, h * 0.45 + 4, 4); rr(g, 0x2A2418, x, y, w, h * 0.45, 3);
                rr(g, 0x8A5A2E, x + w * 0.12, y + 2, 6, h - 4, 2); rr(g, 0x8A5A2E, x + w * 0.88 - 6, y + 2, 6, h - 4, 2);
                for (int i = 0; i < 5; i++) rr(g, 0xB8834A, x + w * 0.12, y + 8 + i * (h - 14) / 4.0, w * 0.76, 5, 2);
                break;
            }
            case "hatch": {                                                              // the open roof hatch (the ladder comes up here)
                rr(g, 0x3A2A1E, x, y, w, h, 4); rr(g, 0x14100C, x + 5, y + 5, w - 10, h - 10, 3);
                rr(g, 0xB8834A, x + w * 0.3, y + 6, 5, h - 12, 1); rr(g, 0xB8834A, x + w * 0.7 - 5, y + 6, 5, h - 12, 1);
                for (int i = 0; i < 3; i++) rr(g, 0xD8A060, x + w * 0.3, y + 10 + i * (h - 20) / 2.0, w * 0.4, 3, 1);
                rr(g, 0x7A5A3A, x - 2, y - 14, w + 4, 12, 3);                              // lid flipped open
                break;
            }
            case "tirezone": {                                                           // state: -1 hidden, else bit mask of tires already placed
                if (state < 0) break;
                double[][] mk = {{x + w * 0.15, y + h * 0.5}, {x + w * 0.5, y + h * 0.42}, {x + w * 0.85, y + h * 0.5}};
                for (int i = 0; i < 3; i++) {
                    if ((state & (1 << i)) != 0) { tire(g, mk[i][0], mk[i][1] + 10, 1.0); continue; }
                    g.setColor(ca(0xFFF4C0, 220)); g.setStroke(new BasicStroke(3f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{7f, 5f}, 0f));
                    g.draw(new Ellipse2D.Double(mk[i][0] - 24, mk[i][1] - 18, 48, 36)); g.setStroke(new BasicStroke(1f));
                    ln(g, 0xFFF4C0, 3f, mk[i][0] - 8, mk[i][1] - 6, mk[i][0] + 8, mk[i][1] + 6); ln(g, 0xFFF4C0, 3f, mk[i][0] + 8, mk[i][1] - 6, mk[i][0] - 8, mk[i][1] + 6);
                }
                break;
            }
            case "tirepile": {                                                           // state: tires still here (0..3), +100 = the roof task is on: glow
                int n = state % 100; boolean glow = state >= 100;
                double tx = x + w / 2, ty = y + h * 0.72;
                if (glow && n > 0) carryGlow(g, tx, ty + 8, 34, tick);
                for (int i = 0; i < Math.min(3, n); i++) tire(g, tx + (i == 1 ? 3 : 0), ty - i * 11, 1.0);   // stacked
                break;
            }
            case "outdoorzone": {                                                       // state = items already here, -1 = hidden
                if (state < 0) break;
                rra(g, 0xFFF4C0, 90, x, y, w, h, 10);
                g.setColor(ca(0xC89A40, 220));
                g.setStroke(new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{7f, 5f}, 0f));
                g.draw(new RoundRectangle2D.Double(x, y, w, h, 10, 10)); g.setStroke(new BasicStroke(1f));
                if ((state & 1) != 0) outdoor(g, "chair", x + w * 0.25, y + h * 0.5, 0.9);      // state bits: which items are here
                if ((state & 2) != 0) outdoor(g, "ball", x + w * 0.58, y + h * 0.62, 0.9);
                if ((state & 4) != 0) outdoor(g, "bucket", x + w * 0.82, y + h * 0.45, 0.9);
                break;
            }
            case "dropzone": {                                                          // state = valuables already here, -1 = hidden
                if (state < 0) break;
                rra(g, 0xFFF4C0, 90, x, y, w, h, 10);
                g.setColor(ca(0xC89A40, 220));
                g.setStroke(new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{7f, 5f}, 0f));
                g.draw(new RoundRectangle2D.Double(x, y, w, h, 10, 10)); g.setStroke(new BasicStroke(1f));
                if (state >= 1) valuable(g, "tv", x + w * 0.22, y + h * 0.55, 1.2);
                if (state >= 2) valuable(g, "trunk", x + w * 0.52, y + h * 0.55, 1.2);
                if (state >= 3) valuable(g, "box", x + w * 0.8, y + h * 0.55, 1.1);
                break;
            }
            case "dogbed": {                                                            // state 2 = the dog is asleep on it
                ova(g, 0x000000, 50, x + 2, y + 5, w, h);
                ov(g, 0xA8443A, x, y, w, h); ov(g, 0xC85A48, x + 3, y + 2, w - 6, h - 6);
                ov(g, 0xF4DCB4, x + 9, y + 8, w - 18, h - 16);
                for (int i = 0; i < 3; i++) ov(g, 0xE8C890, x + w * 0.3 + i * 10, y + h * 0.42, 5, 5);           // paw print
                if (state == 2) dog(g, x + w / 2, y + h / 2 - 2, 1.0, true);
                break;
            }
            default: box(g, x, y, w, h, 12, 0xA8A8A8);
        }
    }

    // ================== task problems ==================
    /** st: 1 = problem still there, 2 = fixed. Draws inside the spec rectangle. */
    static void problem(Graphics2D g, String task, int st, double x, double y, double w, double h, int tick) {
        boolean bad = st == 1;
        double cx = x + w / 2, cy = y + h / 2;
        switch (task) {
            case "Bring outdoor items indoors":
                if (!bad) break;
                outdoorItems(g, cx, cy, 0, tick);
                break;
            case "Patch ceiling damage":                                                      // a hole in the roof shingles (it leaks into the Attic)
                if (bad) {
                    g.setColor(c(0x3A1A10)); g.fillPolygon(new int[]{(int) cx - 34, (int) cx - 10, (int) cx + 6, (int) cx + 32, (int) cx + 24, (int) cx + 30, (int) cx - 2, (int) cx - 28},
                            new int[]{(int) cy - 14, (int) cy - 24, (int) cy - 16, (int) cy - 20, (int) cy - 2, (int) cy + 16, (int) cy + 20, (int) cy + 12}, 8);
                    g.setColor(c(0x14100C)); g.fillPolygon(new int[]{(int) cx - 26, (int) cx - 8, (int) cx + 4, (int) cx + 24, (int) cx + 18, (int) cx + 22, (int) cx - 2, (int) cx - 20},
                            new int[]{(int) cy - 10, (int) cy - 18, (int) cy - 11, (int) cy - 14, (int) cy - 1, (int) cy + 11, (int) cy + 14, (int) cy + 8}, 8);
                    for (int i = 0; i < 3; i++) ln(g, 0x6A4A2E, 3f, cx - 20 + i * 18, cy - 12 + (i % 2) * 6, cx - 12 + i * 18, cy + 8);   // broken rafters
                    for (int i = 0; i < 4; i++) { double sx = cx - 40 + i * 24, sy = cy + (i % 2 == 0 ? -26 : 18); rr(g, 0x5A2018, sx, sy, 16, 9, 2); rr(g, 0xB85A44, sx + 1, sy + 1, 14, 6, 2); }   // loose shingles
                    drops(g, tick, cx - 4, cy - 30, cy - 6);
                } else {                                                                     // patched: a fresh square of shingles nailed on
                    rr(g, 0x5A2018, cx - 34, cy - 24, 68, 46, 4);
                    for (int r = 0; r < 3; r++) for (int i = 0; i < 4; i++) rr(g, (r + i) % 2 == 0 ? 0xC8604A : 0xB85440, cx - 32 + i * 16 + (r % 2) * 4, cy - 22 + r * 14, 15, 13, 3);
                    for (int i = 0; i < 4; i++) ov(g, 0x3C4064, cx - 30 + i * 19, cy + 15, 5, 5);
                }
                break;
            case "Reinforce the doors": {
                double dx = x + (w - 64) / 2, dy = y + h - 32;
                if (bad) { g.setColor(c(0x20120A)); g.setStroke(new BasicStroke(2f)); zig(g, dx + 14, dy, 6, 30, 5); zig(g, dx + 46, dy + 2, -6, 28, 5); g.setStroke(new BasicStroke(1f)); }
                else { plank(g, dx + 2, dy + 5, 60, 8); plank(g, dx + 2, dy + 19, 60, 8); }
                break;
            }
            case "Reinforce windows with plywood": {
                rr(g, 0xF4F0E4, x, y + 6, w, h - 8, 6); outline(g, 0x8A7A5A, x, y + 6, w, h - 8, 6);
                if (bad) { rr(g, 0xA8D8F4, x + 5, y + 11, w - 10, h - 18, 3); g.setColor(c(0xFFFFFF)); g.setStroke(new BasicStroke(1.8f)); zig(g, x + w * 0.3, y + 11, w * 0.3, h - 20, 4); zig(g, x + w * 0.7, y + 11, -w * 0.2, h - 20, 4); g.setStroke(new BasicStroke(1f)); }
                else { plank(g, x + 3, y + 9, w - 6, (h - 12) / 2.0 - 1); plank(g, x + 3, y + 9 + (h - 12) / 2.0, w - 6, (h - 12) / 2.0 - 1); }
                break;
            }
            case "Clear gutters and drains":
                rr(g, 0x58606A, cx - 36, cy - 12, 72, 24, 5); for (int i = 0; i < 6; i++) ln(g, 0x20262E, 2f, cx - 30 + i * 12, cy - 9, cx - 30 + i * 12, cy + 9);
                if (bad) { for (int i = 0; i < 9; i++) leaf(g, cx - 34 + (i * 29) % 62, cy - 12 + (i * 11) % 18, i % 2 == 0 ? 0x8A6A2A : 0x6A8A2A); puddle(g, cx - 40, cy + 8, 80, 18); }
                break;
            case "Turn on the radio for advisories": {
                rr(g, 0x2A2E38, cx - 18, cy - 6, 36, 20, 4); ov(g, 0x8A94A0, cx - 14, cy - 2, 12, 12); rr(g, bad ? 0x3A3F4A : 0x58E070, cx + 2, cy - 2, 13, 6, 2);
                ln(g, 0xB4BAC4, 2f, cx + 10, cy - 6, cx + 20, cy - 22);
                if (!bad) { g.setColor(ca(0x58E070, 200)); g.setStroke(new BasicStroke(2f)); g.drawArc((int) cx + 12, (int) cy - 30, 14, 14, 0, 90); g.drawArc((int) cx + 16, (int) cy - 34, 22, 22, 0, 90); g.setStroke(new BasicStroke(1f)); }
                break;
            }
            case "Prepare survival kit (food, water, first aid)":
                if (bad) { can(g, x + 30, y + 6, 0xD8503A); can(g, x + 46, y + 10, 0xE0B030); rr(g, 0x58A8E8, x + 64, y + 6, 9, 18, 4); rr(g, 0xFFFFFF, x + 76, y + 8, 18, 14, 3); rr(g, 0xE03030, x + 83, y + 10, 4, 10, 1); rr(g, 0xE03030, x + 79, y + 13, 12, 4, 1); }
                else { rr(g, 0xE03A3A, cx - 16, y + 2, 32, 24, 10); rr(g, 0xF4A09A, cx - 10, y + 12, 20, 10, 4); ln(g, 0x6A1010, 3f, cx - 6, y + 4, cx + 6, y + 4); }
                break;
            case "Put survival kit near the exit":
                if (bad) { g.setColor(ca(0xFFFFFF, 190)); g.setStroke(new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{6f, 5f}, 0f)); g.draw(new RoundRectangle2D.Double(x + 4, y + 8, w - 8, h - 14, 10, 10)); g.setStroke(new BasicStroke(1f)); }
                else { ova(g, 0x000000, 50, cx - 16, cy + 8, 32, 10); rr(g, 0xE03A3A, cx - 15, cy - 14, 30, 28, 11); rr(g, 0xF4A09A, cx - 10, cy, 20, 10, 4); ln(g, 0x6A1010, 3f, cx - 6, cy - 14, cx + 6, cy - 14); }
                break;
            case "Store documents in waterproof container":
                if (bad) { for (int i = 0; i < 4; i++) { g.setColor(c(0xFFFFFF)); g.fill(new RoundRectangle2D.Double(x + 8 + i * 14, y + 4 + (i % 2) * 6, 16, 20, 2, 2)); ln(g, 0x9AA4B4, 1f, x + 11 + i * 14, y + 10 + (i % 2) * 6, x + 21 + i * 14, y + 10 + (i % 2) * 6); } }
                else { rr(g, 0x58A8E8, cx - 24, y + 2, 48, 24, 6); rr(g, 0x3A86C8, cx - 24, y + 2, 48, 8, 5); rr(g, 0xE8F4FF, cx - 5, y + 10, 10, 6, 2); }
                break;
            case "Prepare flashlights and batteries":
                rr(g, bad ? 0x484850 : 0x5A5A68, cx - 28, cy - 5, 30, 10, 4); rr(g, 0xB8BCC4, cx + 2, cy - 8, 12, 16, 3); ov(g, bad ? 0x6A6A58 : 0xFFE880, cx + 12, cy - 5, 8, 10);
                if (bad) { rr(g, 0xE0A020, cx + 16, cy + 14, 9, 18, 2); rr(g, 0xE0A020, cx + 28, cy + 12, 9, 18, 2); }
                else { ova(g, 0xFFF0A0, 120, cx + 12, cy - 18, 46, 36); }
                break;
            case "Seal clothes and blankets in plastic":
                if (bad) {                                                               // a messy pile of clothes
                    folded(g, cx - 38, cy - 2, 44, 18, 0xE8C040);                        // blanket
                    pants(g, cx + 12, cy - 22, 22, 0x3A5A9A);
                    shirt(g, cx - 18, cy - 20, 28, 0xE0587A);
                    shirt(g, cx + 22, cy - 6, 22, 0x58B058);
                } else {                                                                 // folded and sealed in a clear bag
                    folded(g, cx - 30, cy + 2, 60, 12, 0xE8C040);
                    folded(g, cx - 26, cy - 10, 52, 12, 0x3A5A9A);
                    folded(g, cx - 22, cy - 22, 44, 12, 0xE0587A);
                    ova(g, 0xDCF0FF, 120, cx - 40, cy - 30, 80, 52);
                    g.setColor(ca(0xFFFFFF, 220)); g.setStroke(new BasicStroke(1.6f)); g.draw(new Ellipse2D.Double(cx - 40, cy - 30, 80, 52)); g.setStroke(new BasicStroke(1f));
                    rr(g, 0xE04848, cx - 4, cy - 34, 8, 8, 3);
                }
                break;
            case "Pack whistle and hygiene supplies":
                if (bad) { rr(g, 0x58C8A8, x + 6, y + 4, 8, 16, 3); rr(g, 0xF4E8C8, x + 20, y + 10, 16, 9, 4); ov(g, 0xE0C040, x + 42, y + 6, 12, 10); rr(g, 0xFFFFFF, x + 58, y + 5, 9, 14, 3); }
                else { rr(g, 0x3A86C8, cx - 18, y + 2, 36, 22, 8); rr(g, 0x58A8E8, cx - 18, y + 2, 36, 8, 6); ov(g, 0xE0C040, cx - 5, y + 11, 10, 8); }
                break;
            case "Restock the first aid kit":
                rr(g, 0xDCE4EC, x, y + 4, w, h - 6, 6); outline(g, 0x7A8A9A, x, y + 4, w, h - 6, 6);
                if (bad) { ln(g, 0x9AA4B4, 2f, x + 4, y + h / 2 + 2, x + w - 4, y + h / 2 + 2); g.setFont(new Font("SansSerif", Font.BOLD, 12)); g.setColor(c(0xD04040)); g.drawString("empty", (float) (x + 6), (float) (y + h / 2 - 4)); }
                else { rr(g, 0xFFFFFF, cx - 12, y + 9, 24, 16, 3); rr(g, 0xE03030, cx - 2, y + 11, 4, 12, 1); rr(g, 0xE03030, cx - 6, y + 15, 12, 4, 1); }
                break;
            case "Elevate the electric panel": {
                double py = bad ? y + h - 26 : y + 6;
                rr(g, 0x8A94A0, x + 6, py, w - 12, 20, 3); outline(g, 0x4A5260, x + 6, py, w - 12, 20, 3);
                for (int i = 0; i < 4; i++) rr(g, i % 2 == 0 ? 0xE8C040 : 0x58C060, x + 10 + i * ((w - 20) / 4.0), py + 4, 8, 6, 1);
                if (bad && (tick / 5) % 3 != 0) { g.setColor(c(0xFFE040)); g.setStroke(new BasicStroke(2f)); zig(g, x + w - 6, py - 2, 8, 12, 3); g.setStroke(new BasicStroke(1f)); }
                else if (!bad) { ln(g, 0x4A5260, 3f, x + 12, py + 20, x + 12, y + h - 6); ln(g, 0x4A5260, 3f, x + w - 12, py + 20, x + w - 12, y + h - 6); }
                break;
            }
            case "Build a sandbag barrier":
                if (bad) { puddle(g, x + 4, y + 8, w - 8, 18); drops(g, tick, cx, y, y + 14); }
                else for (int r = 0; r < 2; r++) for (int i = 0; i < 4 - r; i++) { ov(g, 0xD8C890, x + 6 + i * ((w - 12) / 4.0) + r * 14, y + 14 - r * 11, (w - 12) / 4.0 + 3, 16); ln(g, 0xA89860, 1.2f, x + 12 + i * ((w - 12) / 4.0) + r * 14, y + 22 - r * 11, x + 22 + i * ((w - 12) / 4.0) + r * 14, y + 22 - r * 11); }
                break;
            case "Install check valves on drains":
                ov(g, 0x4A4E58, cx - 22, cy - 12, 44, 24); ov(g, 0x20222A, cx - 17, cy - 8, 34, 16);
                if (bad) { ova(g, 0x6A5A38, 200, cx - 17, cy - 8, 34, 16); for (int i = 0; i < 3; i++) { double t = ((tick + i * 14) % 40) / 40.0; ova(g, 0x8A7A4A, (int) (200 * (1 - t)), cx - 10 + i * 9, cy - 8 - t * 16, 6, 6); } }
                else { rr(g, 0x40A0A0, cx - 24, cy - 5, 48, 10, 4); rr(g, 0x2E7C7C, cx - 7, cy - 14, 14, 28, 4); }
                break;
            case "Move valuables and furniture upstairs":
                if (!bad) break;
                valuables(g, cx, cy, 0);
                break;
            case "Move hazardous materials higher":
                if (bad) { can(g, x + 6, y + 14, 0xD8503A); can(g, x + 20, y + 10, 0x58A858); can(g, x + 34, y + 16, 0xE0B030); ov(g, 0xE0E030, x + 6, y + 36, 14, 8); puddle(g, x + 4, y + 30, 40, 14); }
                else { rr(g, 0x8E5E38, x + 2, y + 10, w - 4, 8, 2); can(g, x + 6, y, 0xD8503A); can(g, x + 20, y, 0x58A858); can(g, x + 34, y, 0xE0B030); rr(g, 0x6E4A28, x + 4, y + 18, 4, 18, 1); rr(g, 0x6E4A28, x + w - 8, y + 18, 4, 18, 1); }
                break;
            case "Disconnect electrical appliances":
                rr(g, 0xB8BCC4, cx - 18, cy - 8, 28, 16, 3); rr(g, 0x20222A, cx - 14, cy - 4, 14, 8, 2);
                if (bad) { ln(g, 0x20222A, 2f, cx + 10, cy, cx + 20, cy + 6); rr(g, 0x20222A, cx + 18, cy + 4, 8, 8, 2); if ((tick / 4) % 3 != 0) { g.setColor(c(0xFFE040)); g.setStroke(new BasicStroke(2f)); zig(g, cx + 22, cy - 6, 6, 10, 3); g.setStroke(new BasicStroke(1f)); } }
                else { ln(g, 0x20222A, 2f, cx + 10, cy, cx + 30, cy + 8); rr(g, 0x20222A, cx + 28, cy + 4, 8, 8, 2); }
                break;
            case "Identify evacuation routes":
                rr(g, 0xF4F0E4, x, y + 4, w, h - 6, 3); outline(g, 0x7A6A4A, x, y + 4, w, h - 6, 3);
                g.setColor(ca(0x8A94A0, 200)); g.draw(new Rectangle2D.Double(x + 5, y + 9, w - 10, h - 16)); ln(g, 0xB4BAC4, 1.2f, x + w / 2, y + 9, x + w / 2, y + h - 7);
                if (bad) { g.setFont(new Font("SansSerif", Font.BOLD, 14)); g.setColor(c(0xD04040)); g.drawString("?", (float) (cx - 3), (float) (cy + 6)); }
                else { g.setColor(c(0xE03030)); g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); Path2D r = new Path2D.Double(); r.moveTo(x + 8, y + h - 10); r.lineTo(x + 8, y + 14); r.lineTo(x + w - 10, y + 14); g.draw(r); g.setStroke(new BasicStroke(1f)); ov(g, 0xE03030, x + w - 14, y + 10, 8, 8); }
                break;
            case "Prune tree branches":
                if (!bad) {                                                                 // cut branches lying on the grass
                    for (int k = 0; k < 2; k++) {
                        double bx = x + w * (0.9 + k * 0.05), by = y + h * (0.86 + k * 0.07), L = 40 - k * 4;
                        ln(g, TREE_INK, 5f, bx, by, bx + L, by - 3); ln(g, TRUNK, 3f, bx, by, bx + L, by - 3);
                        ln(g, TREE_INK, 3f, bx + L * 0.5, by - 1.5, bx + L * 0.65, by - 10); ln(g, TRUNK, 1.6f, bx + L * 0.5, by - 1.5, bx + L * 0.65, by - 10);
                        ova(g, CROWN_INK, 255, bx + L * 0.6, by - 16, 13, 10); ova(g, CROWN, 255, bx + L * 0.6 + 1, by - 15, 11, 8);
                    }
                }
                break;
            case "Remove large tree": break;
            case "Fix the circuit breaker": {                                           // breaker box on the wall
                rr(g, 0x5A6270, x + 4, y + 6, w - 8, h - 10, 4); rr(g, 0x8A94A0, x + 8, y + 10, w - 16, h - 18, 3);
                for (int i = 0; i < 4; i++) {
                    double sx = x + 13 + i * ((w - 26) / 4.0);
                    rr(g, 0x30343C, sx, y + 16, 7, 18, 2);
                    rr(g, bad && i % 2 == 0 ? 0xE04040 : 0xE8ECF0, sx + 1, bad && i % 2 == 0 ? y + 25 : y + 17, 5, 8, 1);   // tripped switches are down
                }
                ov(g, bad ? 0xE04040 : 0x58E070, x + w - 18, y + 12, 7, 7);
                if (bad && (tick / 5) % 3 != 0) { g.setColor(c(0xFFE040)); g.setStroke(new BasicStroke(2f)); zig(g, x + w - 8, y + 2, 8, 12, 3); g.setStroke(new BasicStroke(1f)); }
                break;
            }
            case "Weigh down the roof with old tires":                                       // loose shingles flapping in the wind (the tires are drawn by "tirezone")
                if (bad) {
                    for (int i = 0; i < 4; i++) {
                        double sx = x + w * (0.12 + i * 0.25), sy = y + h * (i % 2 == 0 ? 0.15 : 0.75), lift = Math.sin(tick * 0.3 + i) * 4;
                        g.setColor(c(0x5A2018)); g.fillPolygon(new int[]{(int) sx, (int) sx + 22, (int) sx + 24, (int) sx + 2}, new int[]{(int) sy, (int) sy, (int) (sy + 10 - lift), (int) (sy + 12 - lift)}, 4);
                        g.setColor(c(0xB85A44)); g.fillPolygon(new int[]{(int) sx + 1, (int) sx + 21, (int) sx + 22, (int) sx + 3}, new int[]{(int) sy + 1, (int) sy + 1, (int) (sy + 8 - lift), (int) (sy + 10 - lift)}, 4);
                    }
                    wind(g, tick, cx - 30, cy - 10);
                }
                break;
            case "Find a flashlight": case "Find the batteries":                              // small table: the flashlight (no batteries) waits here
                rr(g, 0x5A3A20, x + 4, y + 8, w - 8, h - 14, 4); rr(g, 0x9A6A3E, x + 6, y + 6, w - 12, h - 18, 4);
                rr(g, 0x5A3A20, x + 10, y + h - 10, 5, 10, 1); rr(g, 0x5A3A20, x + w - 15, y + h - 10, 5, 10, 1);
                if (bad) {
                    rr(g, 0x22242C, cx - 18, cy - 8, 30, 12, 5); rr(g, 0x4A505A, cx - 16, cy - 7, 26, 10, 4); rr(g, 0x8A909A, cx + 8, cy - 11, 12, 18, 3); ov(g, 0x6A6E78, cx + 15, cy - 9, 6, 14);
                    g.setColor(ca(0xFFFFFF, 200)); g.setFont(new Font("SansSerif", Font.BOLD, 14)); g.drawString("?", (float) (cx - 4), (float) (cy - 14));
                } else if (flashlightHome) {                                                // after the first outage the flashlight rests here
                    rr(g, 0x22242C, cx - 18, cy - 8, 30, 12, 5); rr(g, 0xE8C030, cx - 16, cy - 7, 26, 10, 4); rr(g, 0x8A909A, cx + 8, cy - 11, 12, 18, 3); ov(g, 0xFFF4B0, cx + 15, cy - 9, 6, 14);
                }
                break;
            case "Secure outdoor items with rope":
                rr(g, 0xC49A58, cx - 20 + (bad ? 6 : 0), cy - 12, 40, 28, 4); ln(g, 0x8A6128, 1.8f, cx - 18 + (bad ? 6 : 0), cy - 10, cx + 18 + (bad ? 6 : 0), cy + 14);
                if (bad) wind(g, tick, cx - 40, cy - 22);
                else { g.setColor(c(0xE0C080)); g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(new Line2D.Double(cx - 22, cy - 6, cx + 22, cy + 12)); g.draw(new Line2D.Double(cx - 22, cy + 12, cx + 22, cy - 6)); g.setStroke(new BasicStroke(1f)); ln(g, 0x6A5A3E, 4f, cx - 26, cy + 16, cx - 26, cy + 26); }
                break;
            case "Tie down trash bin lids":
                ov(g, 0x4A7A58, cx - 14, cy - 8, 28, 30); ov(g, 0x5A9A6C, cx - 14, cy - 12, 28, 14);
                if (bad) { g.setColor(c(0x5A9A6C)); g.fill(new RoundRectangle2D.Double(cx - 14, cy - 34, 28, 16, 8, 8)); wind(g, tick, cx - 18, cy - 14); }
                else { ln(g, 0xE0C080, 3f, cx - 14, cy - 2, cx + 14, cy - 2); }
                break;
            case "Pick up neighborhood debris":
                if (!bad) break;
                for (int i = 0; i < 12; i++) {
                    double dx = x + 12 + (i * 53) % (w - 28), dy = y + 6 + (i * 29) % (h - 14);
                    switch (i % 4) { case 0: rr(g, 0xF4F0E4, dx, dy, 10, 7, 2); break; case 1: can(g, dx, dy - 2, 0xC0C4CC); break; case 2: rr(g, 0x58A8E8, dx, dy, 5, 11, 2); break; default: ln(g, 0x6A4A2E, 3f, dx, dy, dx + 12, dy + 4); }
                }
                break;
            case "Charge phones and power banks":
                for (int i = 0; i < 2; i++) { rr(g, 0x20242C, x + 8 + i * 34, y + 4, 16, 26, 3); rr(g, bad ? 0x3A4050 : 0x58B8F0, x + 10 + i * 34, y + 7, 12, 17, 2); }
                rr(g, 0x5A6A7A, x + 72, y + 8, 20, 18, 3);
                if (bad) { rr(g, 0xE04040, x + 11, y + 20, 4, 3, 1); } else { rr(g, 0x58E070, x + 11, y + 20, 10, 3, 1); ln(g, 0x20242C, 1.6f, x + 16, y + 30, x + 20, y + h - 2); }
                break;
            case "Write emergency contacts on the notice board":
                rr(g, 0xB4824E, x, y + 4, w, h - 6, 4); rr(g, 0xD8B078, x + 3, y + 7, w - 6, h - 12, 3);
                if (bad) { g.setFont(new Font("SansSerif", Font.BOLD, 15)); g.setColor(c(0xD04040)); g.drawString("?", (float) (cx - 3), (float) (cy + 6)); }
                else for (int i = 0; i < 3; i++) { rr(g, 0xFFF8C8, x + 8 + i * ((w - 16) / 3.0), y + 10, (w - 16) / 3.0 - 4, h - 20, 2); ln(g, 0x3A4A80, 1.2f, x + 11 + i * ((w - 16) / 3.0), y + 16, x + 11 + i * ((w - 16) / 3.0) + 14, y + 16); ln(g, 0x3A4A80, 1.2f, x + 11 + i * ((w - 16) / 3.0), y + 21, x + 11 + i * ((w - 16) / 3.0) + 10, y + 21); }
                break;
            case "Stock canned food and biscuits":
                if (bad) { g.setFont(new Font("SansSerif", Font.BOLD, 11)); g.setColor(c(0xFFE0A0)); g.drawString("empty", (float) (x + 8), (float) (y + 22)); }
                else { for (int r = 0; r < 2; r++) for (int i = 0; i < 5; i++) { if (r == 0) can(g, x + 8 + i * 15, y + 2 + r * 14, i % 2 == 0 ? 0xD8503A : 0xE0B030); else rr(g, 0xE8C888, x + 8 + i * 15, y + 3 + r * 14, 12, 9, 2); } }
                break;
            case "Fill water jugs with clean water":
                if (bad) for (int i = 0; i < 2; i++) { rr(g, 0xDCEEF8, x + 6 + i * 18, y + 10, 14, 20, 5); outline(g, 0x3A78C8, x + 6 + i * 18, y + 10, 14, 20, 5); rr(g, 0x3A78C8, x + 9 + i * 18, y + 6, 8, 6, 2); }   // empty, in the sink
                else for (int i = 0; i < 2; i++) {                                         // full, standing on the counter next to the sink
                    double jx = x + w + 1 + i * 13;
                    rr(g, 0xE8F4FC, jx, y + 4, 12, 22, 4); rr(g, 0x3C86D2, jx + 1, y + 10, 10, 15, 3); outline(g, 0x3A78C8, jx, y + 4, 12, 22, 4); rr(g, 0x3A78C8, jx + 3, y + 1, 6, 4, 1);
                }
                break;
            case "Bring the dog inside": {
                rr(g, 0xB4482E, cx - 30, cy - 18, 60, 44, 6); g.setColor(c(0x7A2E1A)); g.fillPolygon(new int[]{(int) cx - 36, (int) cx, (int) cx + 36}, new int[]{(int) cy - 14, (int) cy - 36, (int) cy - 14}, 3);
                rr(g, 0x20120A, cx - 12, cy + 2, 24, 24, 12);
                if (bad) { ov(g, 0xB8864A, cx - 11, cy + 8, 22, 16); ov(g, 0xB8864A, cx - 9, cy + 2, 18, 14); ov(g, 0x20120A, cx - 5, cy + 7, 3, 3); ov(g, 0x20120A, cx + 2, cy + 7, 3, 3); drops(g, tick, cx - 20, cy - 40, cy - 10); drops(g, tick + 20, cx + 18, cy - 44, cy - 12); }
                else { ov(g, 0xE0A040, cx + 22, cy + 18, 16, 8); }
                break;
            }
            case "Harvest coconuts and loose fruit":
                if (!bad) break;
                for (int i = 0; i < 5; i++) ov(g, 0x6A4A2E, x + w * 0.4 + (i * 17) % 30, y + h * 0.28 + (i * 7) % 16, 12, 12);
                for (int i = 0; i < 3; i++) ov(g, 0x6A4A2E, x + w * 0.2 + i * 40, y + h * 0.85, 13, 13);
                break;
            case "Turn off the LPG tank valve":
                rr(g, 0xC8CCD4, cx - 16, cy - 20, 32, 50, 14); rr(g, 0xE04848, cx - 16, cy - 4, 32, 14, 2); rr(g, 0x8A909A, cx - 6, cy - 28, 12, 10, 3);
                if (bad) { ln(g, 0xE04040, 4f, cx - 10, cy - 28, cx + 10, cy - 32); for (int i = 0; i < 3; i++) { double t = ((tick + i * 12) % 36) / 36.0; ova(g, 0xDCE8B0, (int) (180 * (1 - t)), cx + 12 + t * 20, cy - 34 - t * 14, 12, 10); } }
                else { ln(g, 0x3AB45A, 4f, cx - 10, cy - 28, cx + 10, cy - 28); }
                break;
            case "Dig a drainage ditch":
                if (bad) { rr(g, 0x8A6A44, x, y + 6, w, h - 8, 8); puddle(g, x + w * 0.2, y + 6, w * 0.6, h - 10); }
                else { rr(g, 0x4A3418, x, y + h * 0.3, w, h * 0.4, 6); rr(g, 0x3C86D2, x + 4, y + h * 0.4, w - 8, h * 0.2, 4); ln(g, 0xDCF0FF, 1.6f, x + 10, y + h * 0.5, x + w - 14, y + h * 0.5); }
                break;
            case "Repair the loose fence":
                for (int i = 0; i < 9; i++) {
                    double fx = x + 4 + i * ((w - 8) / 9.0);
                    if (bad && (i == 2 || i == 5 || i == 7)) { g.setColor(c(0xB89058)); g.fill(new RoundRectangle2D.Double(fx + 2, y + 14 + (i % 3) * 3, 8, h - 12, 2, 2)); }
                    else { rr(g, 0xD9B078, fx, y + 4, 10, h - 6, 2); outline(g, 0x8A6128, fx, y + 4, 10, h - 6, 2); }
                }
                ln(g, 0x8A6128, 3f, x + 2, y + h * 0.4, x + w - 2, y + h * 0.4);
                break;
            case "Take down the laundry":
                ln(g, 0x6E4A28, 4f, x + 6, y + h - 4, x + 6, y + 8); ln(g, 0x6E4A28, 4f, x + w - 6, y + h - 4, x + w - 6, y + 8); ln(g, 0x8A94A0, 1.6f, x + 6, y + 10, x + w - 6, y + 10);
                if (bad) {                                                               // wet clothes flapping on the line
                    double step = (w - 28) / 4.0;
                    for (int i = 0; i < 4; i++) {
                        double sw = Math.sin(tick * 0.15 + i) * 3, lx = x + 14 + i * step + step / 2 + sw;
                        rr(g, 0xF4F4F4, lx - 2, y + 7, 4, 6, 1);                         // clothes peg
                        if (i == 1) pants(g, lx, y + 11, 20, 0x3A5A9A);
                        else if (i == 3) { rr(g, 0xE85A5A, lx - 8, y + 11, 6, 16, 2); rr(g, 0xE85A5A, lx + 2, y + 11, 6, 16, 2); }   // socks
                        else shirt(g, lx, y + 11, 24, i == 0 ? 0xE0587A : 0xF0C040);
                    }
                }
                break;
            default: break;
        }
    }

    /** The valuables on the Living Room floor: TV, trunk, box of papers. Pieces before 'from' were already taken away. */
    static void valuables(Graphics2D g, double cx, double cy, int from) {
        if (from <= 0) { valuable(g, "tv", cx - 21, cy + 2, 1); }
        if (from <= 1) { valuable(g, "trunk", cx + 13, cy - 1, 1); }
        if (from <= 2) { valuable(g, "box", cx - 6, cy + 24, 1); }
    }
    /** One valuable centred on (x, y). */
    static void valuable(Graphics2D g, String kind, double x, double y, double s) {
        AffineTransform o = g.getTransform(); g.translate(x, y); g.scale(s, s);
        switch (kind) {
            case "tv": rr(g, 0x2A2E38, -15, -10, 30, 20, 3); rr(g, 0x8AC0F0, -12, -7, 24, 13, 2); rr(g, 0x2A2E38, -4, 10, 8, 3, 1); break;
            case "trunk": rr(g, 0x7A4E3A, -13, -9, 26, 18, 4); rr(g, 0x5A3A28, -13, -9, 26, 5, 3); rr(g, 0xE0C060, -3, -3, 6, 5, 1); break;
            default: rr(g, 0xF4E8C8, -14, -10, 28, 20, 2); outline(g, 0x8A6A3A, -14, -10, 28, 20, 2); ln(g, 0x8A6A3A, 1.2f, -14, -4, 14, -4);
                rr(g, 0xFFFFFF, -9, -14, 14, 6, 1); rr(g, 0xFFFFFF, -4, -15, 12, 6, 1);                                      // papers sticking out
        }
        g.setTransform(o);
    }
    /** The loose things in the Front Yard: chair, ball, bucket. Pieces before 'from' were already carried inside. */
    static void outdoorItems(Graphics2D g, double cx, double cy, int from, int tick) {
        if (from <= 0) outdoor(g, "chair", cx - 20, cy + 6, 1);
        if (from <= 1) outdoor(g, "ball", cx + 19, cy + 17, 1);
        if (from <= 2) outdoor(g, "bucket", cx + 6, cy - 19, 1);
        if (from < 3) wind(g, tick, cx - 20, cy - 36);
    }
    /** One outdoor item centred on (x, y). */
    static void outdoor(Graphics2D g, String kind, double x, double y, double s) {
        AffineTransform o = g.getTransform(); g.translate(x, y); g.scale(s, s);
        switch (kind) {
            case "chair": rr(g, 0xE08A3A, -20, -14, 40, 22, 5); ln(g, 0x8A4A1A, 3f, -18, 6, -24, 22); ln(g, 0x8A4A1A, 3f, 14, 6, 18, 22); break;
            case "ball": ov(g, 0xE04858, -11, -11, 22, 22); ov(g, 0xFFFFFF, -5, -6, 8, 8); break;
            default: rr(g, 0x58A8E8, -10, -9, 20, 18, 4); rr(g, 0x3A78C8, -10, -9, 20, 4, 2); g.setColor(c(0x8A94A0)); g.setStroke(new BasicStroke(1.6f)); g.drawArc(-8, -16, 16, 14, 0, 180); g.setStroke(new BasicStroke(1f));
        }
        g.setTransform(o);
    }
    /** The packed survival kit (pink bag). */
    static void kitBag(Graphics2D g, double x, double y, double s) {
        AffineTransform o = g.getTransform(); g.translate(x, y); g.scale(s, s);
        rr(g, 0x4A0A0A, -17, -16, 34, 32, 13); rr(g, 0xE03A3A, -15, -14, 30, 28, 11); rr(g, 0xF4A09A, -10, 0, 20, 10, 4); ln(g, 0x6A1010, 3f, -6, -14, 6, -14);
        g.setTransform(o);
    }
    /** What Robi holds in his arms: the dog, a valuable, an outdoor item or the survival kit. */
    /** Soft steady glow on the ground under something Robi should carry (no blinking), with a small bobbing arrow. */
    static void carryGlow(Graphics2D g, double x, double y, double r, int tick) {
        ova(g, 0xFFE070, 70, x - r * 1.3, y - r * 0.55, r * 2.6, r * 1.1);
        ova(g, 0xFFF4B0, 90, x - r, y - r * 0.4, r * 2, r * 0.8);
        g.setColor(ca(0xFFD040, 230)); g.setStroke(new BasicStroke(2.4f)); g.draw(new Ellipse2D.Double(x - r * 1.2, y - r * 0.5, r * 2.4, r)); g.setStroke(new BasicStroke(1f));
        double ay = y - r * 2.1 + Math.sin(tick * 0.12) * 4;
        g.setColor(c(0x7A5A00)); g.fillPolygon(new int[]{(int) x - 9, (int) x + 9, (int) x}, new int[]{(int) ay - 2, (int) ay - 2, (int) ay + 11}, 3);
        g.setColor(c(0xFFD040)); g.fillPolygon(new int[]{(int) x - 7, (int) x + 7, (int) x}, new int[]{(int) ay - 1, (int) ay - 1, (int) ay + 9}, 3);
    }

    /** An old car tire lying flat (seen from above at an angle), centre of its top at (x, y). */
    static void tire(Graphics2D g, double x, double y, double s) {
        double rw = 25 * s, rh = 16 * s, th = 9 * s;                       // radii of the tire and its thickness
        ova(g, 0x000000, 60, x - rw - 2, y - rh * 0.2 + th, rw * 2 + 6, rh * 1.5);              // shadow
        // side wall (the thickness), with tread blocks
        Path2D side = new Path2D.Double();
        side.moveTo(x - rw, y);
        for (int i = 0; i <= 16; i++) { double an = Math.PI * i / 16; side.lineTo(x - Math.cos(an) * rw, y + th + Math.sin(an) * rh); }   // lower edge
        side.lineTo(x + rw, y); side.closePath();
        g.setColor(c(0x0E0F12)); g.fill(side);
        for (int i = 0; i < 9; i++) {                                                            // tread grooves
            double a = Math.PI * (0.06 + i * 0.11), tx = x - Math.cos(a) * rw;
            double ty = y + Math.sin(a) * rh;
            rr(g, 0x2A2C32, tx - 2.2 * s, ty + 1.5 * s, 4.4 * s, th - 2 * s, 1);
        }
        // top face
        g.setPaint(new GradientPaint((float) (x - rw), (float) (y - rh), c(0x45474E), (float) (x + rw), (float) (y + rh), c(0x1C1D22)));
        g.fill(new Ellipse2D.Double(x - rw, y - rh, rw * 2, rh * 2));
        g.setColor(c(0x0A0B0D)); g.setStroke(new BasicStroke((float) (1.8 * s))); g.draw(new Ellipse2D.Double(x - rw, y - rh, rw * 2, rh * 2));
        g.setColor(c(0x5A5C64)); g.setStroke(new BasicStroke((float) (1.4 * s)));
        g.draw(new Arc2D.Double(x - rw * 0.8, y - rh * 0.8, rw * 1.6, rh * 1.6, 100, 120, Arc2D.OPEN));        // sidewall rim line
        g.setColor(c(0xB8BCC4)); g.setStroke(new BasicStroke((float) (1.2 * s)));
        g.draw(new Arc2D.Double(x - rw * 0.72, y - rh * 0.72, rw * 1.44, rh * 1.44, 20, 40, Arc2D.OPEN));        // worn white lettering
        g.draw(new Arc2D.Double(x - rw * 0.72, y - rh * 0.72, rw * 1.44, rh * 1.44, 200, 40, Arc2D.OPEN));
        g.setStroke(new BasicStroke(1f));
        // the hole in the middle (you see the inside wall and the ground)
        ov(g, 0x0A0B0D, x - rw * 0.5, y - rh * 0.5, rw, rh);
        ov(g, 0x2A2C32, x - rw * 0.46, y - rh * 0.42, rw * 0.92, rh * 0.84);
        ov(g, 0x0E0F12, x - rw * 0.42, y - rh * 0.25, rw * 0.84, rh * 0.68);
        ova(g, 0xFFFFFF, 55, x - rw * 0.8, y - rh * 0.85, rw * 0.7, rh * 0.35);                       // shine
    }

    static void carried(Graphics2D g, String kind, double x, double y) {
        switch (kind) {
            case "dog": dog(g, x, y, 1.0, false); break;
            case "chair": case "ball": case "bucket": outdoor(g, kind, x, y + 4, 1.25); break;
            case "kitbag": kitBag(g, x, y + 4, 1.2); break;
            case "tire": tire(g, x, y + 4, 1.0); break;
            default: valuable(g, kind, x, y + 4, 1.35);
        }
    }

    // ---------- clothes ----------
    /** A T-shirt seen from the front, top-centre at (cx, top). */
    static void shirt(Graphics2D g, double cx, double top, double w, int col) {
        double h = w * 0.95, sl = w * 0.28;
        g.setColor(c(col));
        g.fillPolygon(new int[]{(int) (cx - w * 0.22), (int) (cx - w * 0.5 - sl * 0.6), (int) (cx - w * 0.5 - sl * 0.2), (int) (cx - w * 0.38), (int) (cx - w * 0.38),
                        (int) (cx + w * 0.38), (int) (cx + w * 0.38), (int) (cx + w * 0.5 + sl * 0.2), (int) (cx + w * 0.5 + sl * 0.6), (int) (cx + w * 0.22)},
                new int[]{(int) top, (int) (top + h * 0.18), (int) (top + h * 0.42), (int) (top + h * 0.34), (int) (top + h),
                        (int) (top + h), (int) (top + h * 0.34), (int) (top + h * 0.42), (int) (top + h * 0.18), (int) top}, 10);
        ov(g, shade(col, 0.7), cx - w * 0.14, top - w * 0.06, w * 0.28, w * 0.16);                // collar
        ln(g, shade(col, 0.8), 1.2f, cx - w * 0.38, top + h * 0.36, cx - w * 0.38, top + h * 0.95);
        ln(g, shade(col, 1.2), 1.2f, cx - w * 0.2, top + h * 0.3, cx - w * 0.2, top + h * 0.9);
    }
    /** Pants seen from the front, waist-centre at (cx, top). */
    static void pants(Graphics2D g, double cx, double top, double w, int col) {
        double h = w * 1.3;
        rr(g, shade(col, 0.8), cx - w / 2, top, w, h * 0.14, 2);                                    // waistband
        g.setColor(c(col));
        g.fillPolygon(new int[]{(int) (cx - w / 2), (int) (cx + w / 2), (int) (cx + w / 2 + 1), (int) (cx + w * 0.06), (int) cx, (int) (cx - w * 0.06), (int) (cx - w / 2 - 1)},
                new int[]{(int) (top + h * 0.12), (int) (top + h * 0.12), (int) (top + h), (int) (top + h), (int) (top + h * 0.42), (int) (top + h), (int) (top + h)}, 7);
        ln(g, shade(col, 0.75), 1.2f, cx, top + h * 0.14, cx, top + h * 0.4);
    }
    /** A folded piece of clothing / blanket seen from above. */
    static void folded(Graphics2D g, double x, double y, double w, double h, int col) {
        rr(g, shade(col, 0.75), x, y + 3, w, h, 4);
        rr(g, col, x, y, w, h, 4);
        ln(g, shade(col, 0.8), 1.2f, x + 4, y + h * 0.5, x + w - 4, y + h * 0.5);
        rr(g, shade(col, 1.15), x + 3, y + 2, w - 6, 3, 2);
    }

    /** The family dog, centred on (x, y). sleeping = curled up with closed eyes. */
    static void dog(Graphics2D g, double x, double y, double s, boolean sleeping) {
        AffineTransform o = g.getTransform(); g.translate(x, y); g.scale(s, s);
        ova(g, 0x000000, 50, -18, 8, 36, 10);
        if (sleeping) { g.setTransform(o); Decor.sleepingDog(g, x, y, s); return; }       // the orange sleeping dog from the design
        if (false) {
            ov(g, 0xB8864A, -18, -9, 36, 22); ov(g, 0xC89A5E, -12, -6, 20, 12);
            ov(g, 0xB8864A, 4, -12, 18, 16); ov(g, 0x7A5428, 4, -14, 8, 10); ov(g, 0x7A5428, 15, -14, 8, 10);
            ln(g, 0x20120A, 1.4f, 9, -4, 13, -4); ln(g, 0x20120A, 1.4f, 15, -4, 19, -4);       // closed eyes
            ov(g, 0x20120A, 18, -1, 4, 3);
            ln(g, 0xB8864A, 4f, -16, 8, -6, 10);                                              // tail curled round
        } else {
            ln(g, 0xB8864A, 4f, -16, 0, -24, -10);                                            // tail
            ov(g, 0xB8864A, -18, -8, 30, 18); ov(g, 0xC89A5E, -12, -4, 16, 9);                // body
            rr(g, 0xA87A40, -14, 6, 6, 9, 3); rr(g, 0xA87A40, 4, 6, 6, 9, 3);                 // legs
            ov(g, 0xB8864A, 4, -20, 20, 18);                                                  // head
            ov(g, 0x7A5428, 2, -22, 8, 12); ov(g, 0x7A5428, 18, -22, 8, 12);                  // ears
            ov(g, 0x20120A, 9, -14, 4, 4); ov(g, 0x20120A, 16, -14, 4, 4);
            ov(g, 0x20120A, 12, -9, 5, 4); ov(g, 0xE85A6A, 13, -6, 4, 4);                     // nose, tongue
        }
        g.setTransform(o);
    }

    /** Door leaf for a doorway rectangle (pixels). open = swung out of the way. */
    static void door(Graphics2D g, double x, double y, double w, double h, boolean horiz, boolean open) {
        if (!open) {
            rr(g, 0x4A3A2A, x, y, w, h, 2);
            g.setPaint(new GradientPaint((float) x, (float) y, c(0xB8824E), (float) (x + w), (float) (y + h), c(0x8E5E34)));
            g.fill(new RoundRectangle2D.Double(x + 2, y + 2, w - 4, h - 4, 4, 4));
            outline(g, 0x5A3A1E, x + 2, y + 2, w - 4, h - 4, 4);
            if (horiz) { ln(g, 0x5A3A1E, 1.4f, x + w / 2, y + 3, x + w / 2, y + h - 3); ov(g, 0xE8C860, x + w / 2 - 7, y + h / 2 - 2, 4, 4); ov(g, 0xE8C860, x + w / 2 + 3, y + h / 2 - 2, 4, 4); }
            else { ln(g, 0x5A3A1E, 1.4f, x + 3, y + h / 2, x + w - 3, y + h / 2); ov(g, 0xE8C860, x + w / 2 - 2, y + h / 2 - 7, 4, 4); ov(g, 0xE8C860, x + w / 2 - 2, y + h / 2 + 3, 4, 4); }
        } else {
            if (horiz) { rr(g, 0xB8824E, x + 2, y + 2, 6, h - 4, 2); rr(g, 0xB8824E, x + w - 8, y + 2, 6, h - 4, 2); }
            else { rr(g, 0xB8824E, x + 2, y + 2, w - 4, 6, 2); rr(g, 0xB8824E, x + 2, y + h - 8, w - 4, 6, 2); }
        }
    }

    // ---------------- cartoon trees (yard decoration) ----------------
    private static final int TRUNK = 0xC97A5A, TRUNK_DK = 0xA45A40, TRUNK_LT = 0xE09A78, TREE_INK = 0x2A1A12;
    private static final int CROWN = 0x4E9A44, CROWN_DK = 0x3A7A34, CROWN_LT = 0x7EC060, CROWN_INK = 0x1E3A16;

    static void log(Graphics2D g, double x, double y, double len) {
        rr(g, TREE_INK, x - 1.5, y - 1.5, len + 3, 15, 7); rr(g, TRUNK, x, y, len, 12, 6);
        ln(g, TRUNK_LT, 1.6f, x + 6, y + 3.5, x + len - 10, y + 3.5);
        ov(g, TREE_INK, x + len - 10, y - 1.5, 13, 15); ov(g, 0xF0C890, x + len - 8.5, y, 10, 12);
    }

    /** Tree in the box (x,y,w,h). lean = crown offset; neat = trimmed round crown, else shaggy overgrown crown. */
    static void cartoonTree(Graphics2D g, double x, double y, double w, double h, double lean, boolean neat, double seed) {
        g.setColor(new Color(0, 0, 0, 55)); g.fill(new Ellipse2D.Double(x + w * 0.12, y + h * 0.8, w * 0.8, h * 0.2));
        double tx = x + w * 0.5, base = y + h * 0.95, top = y + h * 0.52, tw = w * 0.17;
        // trunk with flared roots, then a Y fork into the crown
        Path2D t = new Path2D.Double();
        t.moveTo(tx - tw * 1.55, base); t.curveTo(tx - tw * 0.8, base - h * 0.03, tx - tw * 0.55, base - h * 0.08, tx - tw * 0.5, base - h * 0.2);
        t.lineTo(tx - tw * 0.42, top + h * 0.06); t.lineTo(tx - tw * 1.3 + lean * 0.3, top - h * 0.06); t.lineTo(tx - tw * 1.0 + lean * 0.3, top - h * 0.1);
        t.lineTo(tx - tw * 0.1 + lean * 0.3, top - h * 0.01); t.lineTo(tx + tw * 0.5 + lean * 0.3, top - h * 0.12); t.lineTo(tx + tw * 0.75 + lean * 0.3, top - h * 0.07);
        t.lineTo(tx + tw * 0.42, top + h * 0.07); t.lineTo(tx + tw * 0.5, base - h * 0.2);
        t.curveTo(tx + tw * 0.6, base - h * 0.08, tx + tw * 0.9, base - h * 0.03, tx + tw * 1.6, base);
        t.lineTo(tx + tw * 0.35, base - h * 0.015); t.lineTo(tx - tw * 0.05, base + h * 0.01); t.lineTo(tx - tw * 0.45, base - h * 0.015); t.closePath();
        g.setColor(c(TREE_INK)); g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(t);
        g.setStroke(new BasicStroke(1f));
        g.setColor(c(TRUNK)); g.fill(t);
        rra(g, TRUNK_DK, 150, tx + tw * 0.12, top + h * 0.06, tw * 0.3, base - top - h * 0.12, 4);        // shading on the right
        for (int i = 0; i < 3; i++) ln(g, i == 1 ? TRUNK_LT : TRUNK_DK, 1.2f, tx - tw * 0.3 + i * tw * 0.25, base - h * 0.06, tx - tw * 0.22 + i * tw * 0.22, top + h * 0.14);
        // crown
        double cx = x + w * 0.5 + lean, cy = y + h * 0.34, rx = w * 0.47, ry = h * 0.33;
        java.util.Random r = new java.util.Random((long) seed);
        Path2D crown = new Path2D.Double();
        int n = neat ? 44 : 60;
        double ph = r.nextDouble() * 6;
        for (int i = 0; i <= n; i++) {
            double a = i * 2 * Math.PI / n, k;
            if (neat) k = 1 + 0.045 * Math.sin(a * 11 + ph);                                      // gentle scallops
            else k = 0.95 + 0.07 * Math.sin(a * 5 + ph) + ((i % 3 == 0) ? 0.13 + r.nextDouble() * 0.08 : 0);   // shaggy tufts poking out
            double px = cx + Math.cos(a) * rx * k, py = cy + Math.sin(a) * ry * k;
            if (i == 0) crown.moveTo(px, py); else crown.lineTo(px, py);
        }
        crown.closePath();
        g.setColor(c(CROWN_INK)); g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(crown);
        g.setStroke(new BasicStroke(1f));
        g.setColor(c(CROWN)); g.fill(crown);
        Shape oc = g.getClip(); g.clip(crown);
        ova(g, CROWN_DK, 255, cx - rx * 1.1, cy + ry * 0.25, rx * 2.2, ry * 1.1);               // darker underside
        // light leafy swooshes (like brush strokes in the picture)
        g.setStroke(new BasicStroke((float) Math.max(2.5, w * 0.035), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < 9; i++) {
            double sx = cx + (r.nextDouble() - 0.5) * rx * 1.5, sy = cy + (r.nextDouble() - 0.7) * ry * 1.2, sl = rx * (0.18 + r.nextDouble() * 0.2);
            g.setColor(c(i % 3 == 0 ? 0xA8D880 : CROWN_LT));
            Path2D sw = new Path2D.Double(); sw.moveTo(sx - sl, sy + sl * 0.15); sw.quadTo(sx, sy - sl * 0.35, sx + sl, sy + sl * 0.1); g.draw(sw);
        }
        g.setColor(c(CROWN_DK)); g.setStroke(new BasicStroke((float) Math.max(1.5, w * 0.02), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < 5; i++) {                                                             // darker leaf creases
            double sx = cx + (r.nextDouble() - 0.5) * rx * 1.4, sy = cy + (r.nextDouble() - 0.3) * ry, sl = rx * 0.16;
            Path2D sw = new Path2D.Double(); sw.moveTo(sx - sl, sy); sw.quadTo(sx, sy + sl * 0.3, sx + sl, sy - sl * 0.1); g.draw(sw);
        }
        g.setStroke(new BasicStroke(1f));
        g.setClip(oc);
        // the fork shows through the bottom of the crown
        ln(g, TREE_INK, 5f, tx - tw * 0.1 + lean * 0.3, top + h * 0.02, tx - tw * 0.7 + lean * 0.6, top - h * 0.1);
        ln(g, TRUNK, 3f, tx - tw * 0.1 + lean * 0.3, top + h * 0.02, tx - tw * 0.7 + lean * 0.6, top - h * 0.1);
        ln(g, TREE_INK, 5f, tx + tw * 0.1 + lean * 0.3, top + h * 0.01, tx + tw * 0.75 + lean * 0.6, top - h * 0.12);
        ln(g, TRUNK, 3f, tx + tw * 0.1 + lean * 0.3, top + h * 0.01, tx + tw * 0.75 + lean * 0.6, top - h * 0.12);
        if (!neat) for (int i = 0; i < 4; i++) {                                                // overgrown: stray twigs sticking out
            double a = Math.PI * (1.1 + i * 0.27) + r.nextDouble() * 0.2;
            double ex = cx + Math.cos(a) * rx * 1.02, ey = cy + Math.sin(a) * ry * 1.02;
            double fx = ex + Math.cos(a) * w * 0.1, fy = ey + Math.sin(a) * h * 0.1;
            ln(g, TREE_INK, 3.4f, ex, ey, fx, fy); ln(g, TRUNK, 1.8f, ex, ey, fx, fy);
            ova(g, CROWN_INK, 255, fx - 5, fy - 4, 10, 8); ova(g, CROWN_LT, 255, fx - 4, fy - 3, 8, 6);
        }
    }

    /** The family car seen from above, centred on (cx, cy), pointing at angle a (front = +x). */
    static void carTop(Graphics2D g, double cx, double cy, double a, boolean robiInside) {
        AffineTransform o = g.getTransform(); g.translate(cx, cy); g.rotate(a);
        double L = 118, Wd = 72;
        g.setColor(new Color(0, 0, 0, 70)); g.fill(new RoundRectangle2D.Double(-L / 2 + 5, -Wd / 2 + 7, L, Wd, 26, 26));
        for (int i = -1; i <= 1; i += 2) for (int k = -1; k <= 1; k += 2) rr(g, 0x16171B, i * L * 0.3 - 13, k * (Wd / 2) - 7, 26, 14, 4);   // wheels
        g.setPaint(new GradientPaint(0, (float) (-Wd / 2), c(0xF0624E), 0, (float) (Wd / 2), c(0xA8281E)));
        g.fill(new RoundRectangle2D.Double(-L / 2, -Wd / 2, L, Wd, 30, 30));
        g.setColor(c(0x6A1810)); g.setStroke(new BasicStroke(2.4f)); g.draw(new RoundRectangle2D.Double(-L / 2, -Wd / 2, L, Wd, 30, 30)); g.setStroke(new BasicStroke(1f));
        rr(g, 0xC83A2C, -L * 0.26, -Wd * 0.36, L * 0.5, Wd * 0.72, 12);                         // roof
        g.setColor(c(0x7EB8E0)); g.fillPolygon(new int[]{(int) (L * 0.24), (int) (L * 0.36), (int) (L * 0.36), (int) (L * 0.24)}, new int[]{(int) (-Wd * 0.34), (int) (-Wd * 0.4), (int) (Wd * 0.4), (int) (Wd * 0.34)}, 4);   // windshield
        g.setColor(c(0x6AA4CE)); g.fillPolygon(new int[]{(int) (-L * 0.26), (int) (-L * 0.36), (int) (-L * 0.36), (int) (-L * 0.26)}, new int[]{(int) (-Wd * 0.32), (int) (-Wd * 0.37), (int) (Wd * 0.37), (int) (Wd * 0.32)}, 4);   // rear window
        ova(g, 0xFFFFFF, 90, L * 0.26, -Wd * 0.3, 5, Wd * 0.4);
        if (robiInside) { ov(g, 0x2A2A30, -4, -Wd * 0.22, 26, 24); ov(g, 0xF4D040, -2, -Wd * 0.2, 22, 20); ov(g, 0x1A1A20, 8, -Wd * 0.17, 9, 12); }   // Robi at the wheel
        ova(g, 0xFFFFFF, 60, -L * 0.2, -Wd * 0.3, L * 0.38, 6);
        rr(g, 0x6A1810, L * 0.36 - 2, -Wd / 2 - 4, 8, 6, 2); rr(g, 0x6A1810, L * 0.36 - 2, Wd / 2 - 2, 8, 6, 2);   // mirrors
        ov(g, 0xFFF4B0, L / 2 - 12, -Wd / 2 + 6, 10, 12); ov(g, 0xFFF4B0, L / 2 - 12, Wd / 2 - 18, 10, 12);       // headlights
        rr(g, 0xFF3A3A, -L / 2 + 2, -Wd / 2 + 7, 6, 12, 2); rr(g, 0xFF3A3A, -L / 2 + 2, Wd / 2 - 19, 6, 12, 2);    // tail lights
        g.setTransform(o);
    }

    /** Roll-up garage door: metal slats when closed, rolled up into a thin band when open. */
    static void garageDoor(Graphics2D g, double x, double y, double w, double h, boolean open) {
        if (open) { rr(g, 0x5A606A, x, y, w, 7, 2); rr(g, 0x9AA2AC, x + 2, y + 1, w - 4, 3, 1); return; }
        rr(g, 0x3A3E46, x, y - 2, w, h + 4, 3);
        g.setPaint(new GradientPaint(0, (float) y, c(0xC8CDD4), 0, (float) (y + h), c(0x9AA0A8))); g.fill(new Rectangle2D.Double(x + 2, y, w - 4, h));
        for (double u = y + 6; u < y + h; u += 7) ln(g, 0x7A808A, 1.4f, x + 3, u, x + w - 3, u);
        rr(g, 0x4A505A, x + w / 2 - 14, y + h - 7, 28, 4, 2);
    }

    // ---------------- dining table with a family meal ----------------
    static void diningTable(Graphics2D g, double x, double y, double w, double h) {
        int n = 3;
        for (int k = 0; k < n; k++) {                                                          // 6 chairs with cushions
            double cx = x + 16 + k * (w - 32) / 2.0;
            for (int side = 0; side < 2; side++) {
                double cy = side == 0 ? y - 14 : y + h - 2;
                rr(g, 0x5A3820, cx - 11, cy, 22, 16, 4); rr(g, 0x8A5A36, cx - 10, cy + 1, 20, 13, 4); rr(g, 0xE0605A, cx - 7, cy + 3, 14, 9, 3);
            }
        }
        g.setColor(new Color(0, 0, 0, 60)); g.fill(new RoundRectangle2D.Double(x + 3, y + 6, w, h, 12, 12));
        rr(g, 0x6E4426, x - 2, y - 2, w + 4, h + 4, 12); rr(g, 0xA8703E, x, y, w, h, 10);              // wood table
        rr(g, 0xFFFDF6, x + 5, y + 4, w - 10, h - 8, 8);                                            // white tablecloth
        for (int i = 0; i < (int) ((w - 10) / 8); i++) for (int j = 0; j < 2; j++) if ((i + j) % 2 == 0)   // red checked runner down the middle
            rr(g, 0xE0505A, x + 5 + i * 8, y + h / 2 - 8 + j * 8, 8, 8, 0);
        // a plate at each seat: rice and a different dish each
        int[][] dish = {{0xC8803A, 0x6AB84A}, {0x8A4A2A, 0xF4D040}, {0xE08A3A, 0x3E9446}, {0x6A3A20, 0xE05A48}, {0xF4D040, 0x58B058}, {0xC0603A, 0xF0A030}};
        for (int k = 0; k < n; k++) for (int side = 0; side < 2; side++) {
            double px = x + 16 + k * (w - 32) / 2.0, py = side == 0 ? y + 13 : y + h - 13;
            int[] d = dish[k * 2 + side];
            ov(g, 0xC8CCD4, px - 12, py - 9, 24, 18); ov(g, 0xFFFFFF, px - 11, py - 8, 22, 16); ov(g, 0xEEF2F6, px - 8, py - 6, 16, 12);
            ov(g, 0xF8F8F2, px - 8, py - 5, 9, 8); ov(g, 0xE8E8E0, px - 6, py - 4, 4, 3);              // rice
            ov(g, d[0], px + 1, py - 4, 8, 7); ov(g, d[1], px - 2, py + 1, 6, 4);                       // the dish + a side
            ln(g, 0xA8B0BA, 1.4f, px + 14, py - 6, px + 14, py + 6); ln(g, 0xA8B0BA, 1.4f, px - 14, py - 6, px - 14, py + 6);   // spoon and fork
            double gx = px + (k == 1 ? -18 : 18), gy = side == 0 ? py + 9 : py - 13;                 // a glass of juice or water
            ov(g, 0x8A9AA8, gx - 4, gy - 1, 9, 9); ov(g, (k + side) % 2 == 0 ? 0xF4A030 : 0x8ACCF0, gx - 3, gy, 7, 7);
        }
        // the middle: soup pot, fruit bowl and a water pitcher
        double mx = x + w / 2;
        ov(g, 0x3A3E46, mx - 15, y + h / 2 - 10, 30, 20); ov(g, 0xC8A050, mx - 12, y + h / 2 - 8, 24, 15);   // sinigang soup
        ov(g, 0x58A83C, mx - 8, y + h / 2 - 6, 7, 5); ov(g, 0xE05A48, mx + 1, y + h / 2 - 5, 5, 5); ov(g, 0x6AB84A, mx - 2, y + h / 2 - 1, 8, 4);
        double fx = x + w * 0.24, fy = y + h / 2;
        ov(g, 0x8A5A30, fx - 13, fy - 8, 26, 17); ov(g, 0xC8884A, fx - 11, fy - 7, 22, 13);                  // fruit basket
        ov(g, 0xE04040, fx - 9, fy - 6, 8, 8); ov(g, 0x8A4AB0, fx + 1, fy - 3, 4, 4); ov(g, 0x8A4AB0, fx + 4, fy - 5, 4, 4); ov(g, 0x8A4AB0, fx + 3, fy - 1, 4, 4);
        g.setColor(c(0xF4D040)); g.setStroke(new BasicStroke(3.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(new Arc2D.Double(fx - 7, fy - 9, 14, 12, 200, 140, Arc2D.OPEN)); g.setStroke(new BasicStroke(1f));
        double jx = x + w * 0.76, jy = y + h / 2;
        rr(g, 0x7A9AB8, jx - 7, jy - 9, 14, 17, 4); rr(g, 0xBFE4F8, jx - 5, jy - 7, 10, 13, 3); ova(g, 0xFFFFFF, 140, jx - 4, jy - 6, 3, 9);   // pitcher
    }

    // ---------------- backyard vegetable & flower plot ----------------
    static void garden(Graphics2D g, double x, double y, double w, double h, int tick) {
        g.setColor(new Color(0, 0, 0, 55)); g.fill(new RoundRectangle2D.Double(x + 3, y + 6, w, h, 8, 8));
        rr(g, 0x5A3820, x - 2, y - 2, w + 4, h + 4, 6); rr(g, 0x9A6A3E, x, y, w, h, 5);                 // raised wooden bed
        for (double u = x + 22; u < x + w - 4; u += 24) ln(g, 0x7A4E2C, 1.2f, u, y + 1, u, y + 5);
        ln(g, 0xC0905A, 1.6f, x + 3, y + 2, x + w - 3, y + 2);
        for (int k = 0; k < 4; k++) rr(g, 0x6E4426, k % 2 == 0 ? x - 3 : x + w - 7, k < 2 ? y - 3 : y + h - 7, 10, 10, 2);   // corner posts
        rr(g, 0x4A2E1A, x + 6, y + 6, w - 12, h - 12, 4);                                          // soil
        for (int r = 0; r < 4; r++) ln(g, 0x3A2212, 2f, x + 8, y + 12 + r * (h - 20) / 3.0, x + w - 8, y + 12 + r * (h - 20) / 3.0);   // furrows
        java.util.Random rd = new java.util.Random(11);
        for (int i = 0; i < 40; i++) ov(g, i % 2 == 0 ? 0x5E3C22 : 0x34200E, x + 8 + rd.nextDouble() * (w - 18), y + 8 + rd.nextDouble() * (h - 18), 2.4, 2);
        double rowH = (h - 16) / 3.0, sway = Math.sin(tick * 0.05) * 1.2;
        // row 1: lettuce heads
        for (double u = x + 16; u < x + w - 12; u += 22) {
            double cy = y + 8 + rowH * 0.5;
            ov(g, 0x2F7A38, u - 9, cy - 7, 18, 15); ov(g, 0x58B058, u - 7, cy - 6, 14, 12); ov(g, 0x8AD870, u - 4, cy - 4, 8, 7); ov(g, 0xB8EC98, u - 2, cy - 3, 3, 3);
        }
        // row 2: tomato plants on stakes and carrots in between
        for (int i = 0; i < 6; i++) {
            double u = x + 14 + i * (w - 26) / 5.0, cy = y + 8 + rowH * 1.5;
            if (i % 2 == 0) {
                ln(g, 0xC09060, 2f, u, cy - 12, u, cy + 8);
                ov(g, 0x2F7A38, u - 9, cy - 10, 18, 16); ov(g, 0x3E9446, u - 6, cy - 12, 12, 10);
                ov(g, 0xE0302A, u - 7, cy - 2, 7, 7); ov(g, 0xF04A3A, u + 1, cy - 6, 6, 6); ov(g, 0xE0302A, u + 1, cy + 2, 6, 6); ova(g, 0xFFFFFF, 120, u - 6, cy - 1, 2, 2);
            } else {
                ov(g, 0xF08A20, u - 4, cy + 1, 8, 6);
                for (int k = -1; k <= 1; k++) ln(g, 0x58B058, 1.6f, u, cy + 2, u + k * 5 + sway, cy - 9);
            }
        }
        // row 3: flowers (marigolds and petunias)
        int[] fc = {0xF0A020, 0xE85A9A, 0xF4D040, 0xB06AD8, 0xF06A4A, 0xE85A9A};
        for (int i = 0; i < 7; i++) {
            double u = x + 14 + i * (w - 26) / 6.0, cy = y + 8 + rowH * 2.5;
            ln(g, 0x3E8A3A, 1.6f, u, cy + 6, u + sway * 0.5, cy - 2);
            ov(g, 0x3E9446, u - 7, cy + 1, 7, 5); ov(g, 0x3E9446, u, cy + 2, 7, 5);
            int col = fc[i % fc.length];
            for (int k = 0; k < 5; k++) { double an = k * Math.PI * 2 / 5; ov(g, col, u + Math.cos(an) * 3.6 - 3 + sway * 0.5, cy - 4 + Math.sin(an) * 3.6 - 3, 6, 6); }
            ov(g, 0xF8E060, u - 2 + sway * 0.5, cy - 6, 4, 4);
        }
        // a clay flower pot and a little watering can by the corner
        double fx = x + w + 4, fy = y + h - 22;
        ov(g, 0x3E9446, fx - 1, fy - 12, 16, 12); for (int k = 0; k < 4; k++) ov(g, 0xE85A6A, fx + k * 3.4, fy - 14 + (k % 2) * 3, 5, 5);
        g.setColor(c(0x8A4A2A)); g.fillPolygon(new int[]{(int) fx, (int) fx + 15, (int) fx + 12, (int) fx + 3}, new int[]{(int) fy - 3, (int) fy - 3, (int) fy + 12, (int) fy + 12}, 4);
        g.setColor(c(0xC8704A)); g.fillPolygon(new int[]{(int) fx + 1, (int) fx + 14, (int) fx + 11, (int) fx + 4}, new int[]{(int) fy - 2, (int) fy - 2, (int) fy + 11, (int) fy + 11}, 4);
        double wx = x - 18, wy = y + h - 16;
        rr(g, 0x2A6A9A, wx - 1, wy - 1, 16, 14, 4); rr(g, 0x4A9AD8, wx, wy, 14, 12, 3); ln(g, 0x2A6A9A, 2.4f, wx + 14, wy + 4, wx + 22, wy - 2);
        g.setColor(c(0x2A6A9A)); g.setStroke(new BasicStroke(2f)); g.draw(new Arc2D.Double(wx + 2, wy - 6, 10, 10, 0, 180, Arc2D.OPEN)); g.setStroke(new BasicStroke(1f));
    }
}