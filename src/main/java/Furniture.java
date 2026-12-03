/**
 * Detailed cartoon furniture for every room (dark outlines, little objects, patterns) and the
 * decorations on the walls (windows, paintings, photos, shelves, mirror, pegboard, ...).
 * Furniture never changes, so each piece is drawn once into a picture and reused (smooth).
 */
final class Furniture {
    private Furniture() { }

    private static final int INK = 0x2A1E16;
    private static final double PAD = 18;

    private static Color c(int rgb) { return new Color(rgb); }
    private static int sh(int rgb, double k) {
        int r = (int) Math.max(0, Math.min(255, ((rgb >> 16) & 255) * k)), gg = (int) Math.max(0, Math.min(255, ((rgb >> 8) & 255) * k)), b = (int) Math.max(0, Math.min(255, (rgb & 255) * k));
        return (r << 16) | (gg << 8) | b;
    }
    private static void inked(Graphics2D g, Shape s, int fill, float lw) { Decor.inked(g, s, fill, lw); }
    private static void line(Graphics2D g, int col, float w, double x0, double y0, double x1, double y1) { Decor.line(g, col, w, x0, y0, x1, y1); }
    private static void oval(Graphics2D g, int col, double x, double y, double w, double h) { Decor.oval(g, col, x, y, w, h); }
    private static void ovalA(Graphics2D g, int col, int a, double x, double y, double w, double h) { Decor.ovalA(g, col, a, x, y, w, h); }
    private static void rect(Graphics2D g, int col, double x, double y, double w, double h, double r) { Decor.rect(g, col, x, y, w, h, r); }
    private static RoundRectangle2D rr(double x, double y, double w, double h, double r) { return new RoundRectangle2D.Double(x, y, w, h, r, r); }

    /** Furniture block seen from the front-top: shadow, darker front of height d, lighter top, dark outline. */
    private static void block(Graphics2D g, double x, double y, double w, double h, double d, int top) {
        g.setColor(new Color(0, 0, 0, 55)); g.fill(rr(x + 2, y + 5, w, h, 10));
        inked(g, rr(x, y, w, h, 9), sh(top, 0.74), 2f);
        g.setPaint(new GradientPaint(0, (float) y, c(sh(top, 1.1)), 0, (float) (y + h - d), c(top)));
        g.fill(rr(x + 1, y + 1, w - 2, h - d - 1, 8));
        line(g, sh(top, 0.6), 1.2f, x + 3, y + h - d, x + w - 3, y + h - d);
        line(g, sh(top, 1.25), 1.2f, x + 6, y + 3, x + w - 6, y + 3);
    }
    private static void knob(Graphics2D g, double x, double y) { oval(g, INK, x - 2.6, y - 2.6, 5.2, 5.2); oval(g, 0xF0C860, x - 1.6, y - 1.6, 3.2, 3.2); }
    private static void book(Graphics2D g, double x, double y, double w, double h, int col) {
        inked(g, rr(x, y, w, h, 1.5), col, 1f); line(g, sh(col, 1.35), 0.8f, x + w / 2, y + 2, x + w / 2, y + h - 2);
    }
    private static void leafPlant(Graphics2D g, double cx, double by, double s) {     // small plant in a pot (by = bottom)
        double pw = s * 0.5, ph = s * 0.38;
        for (int i = 0; i < 5; i++) {
            double a = -Math.PI / 2 + (i - 2) * 0.55, len = s * (0.42 + (i % 2) * 0.12);
            double lx = cx + Math.cos(a) * len, ly = by - ph + Math.sin(a) * len;
            Path2D lf = new Path2D.Double(); lf.moveTo(cx, by - ph);
            lf.quadTo(cx + Math.cos(a - 0.5) * len * 0.7, by - ph + Math.sin(a - 0.5) * len * 0.7, lx, ly);
            lf.quadTo(cx + Math.cos(a + 0.5) * len * 0.7, by - ph + Math.sin(a + 0.5) * len * 0.7, cx, by - ph); lf.closePath();
            inked(g, lf, i % 2 == 0 ? 0x3E9A3E : 0x5CB84A, 1.4f);
            line(g, 0x2E7A30, 0.8f, cx, by - ph, (cx + lx) / 2, (by - ph + ly) / 2);
        }
        Path2D pot = new Path2D.Double(); pot.moveTo(cx - pw / 2, by - ph); pot.lineTo(cx + pw / 2, by - ph); pot.lineTo(cx + pw * 0.38, by); pot.lineTo(cx - pw * 0.38, by); pot.closePath();
        inked(g, pot, 0xD0743E, 1.6f);
        inked(g, rr(cx - pw / 2 - 2, by - ph - 2, pw + 4, ph * 0.32, 2), 0xE08A50, 1.4f);
    }
    private static void fringe(Graphics2D g, double x, double y, double w, double h, int col) {
        for (double u = x + 8; u < x + w - 6; u += 5) { line(g, col, 1.3f, u, y + 2, u, y - 3); line(g, col, 1.3f, u, y + h - 2, u, y + h + 3); }
    }

    /** @return true if the prop was drawn here. */
    static boolean draw(Graphics2D g, Floorplan.Prop p, int tick) {
        final double x = p.x, y = p.y, w = p.w, h = p.h;
        final int col = p.col;
        final String room = p.room == null ? "" : p.room.name;
        switch (p.type) {
            case "wallclock": return false;
            case "rug": case "mat": case "cabinet": case "tv": case "sofa": case "coffee": case "armchair": case "plant": case "shelf":
            case "sink": case "counter": case "stove": case "fridge": case "toilet": case "tub": case "desk": case "table": case "crate":
            case "trunk": case "bench": case "bin": case "wardrobe": case "nightstand": case "pantry": case "washer":
            case "painting": case "photos": case "wallshelf": case "utensils": case "plates": case "pegboard": case "roundwindow": case "cobweb":
            case "map": case "diploma": case "mirror": case "hooks": case "winwall": case "beam": case "floorlamp": case "basket": case "boxes": {
                String key = "f_" + p.type + "_" + (int) w + "x" + (int) h + "_" + col + ("sink".equals(p.type) ? room : "");
                Decor.cached(g, key, x - PAD, y - PAD, w + PAD * 2, h + PAD * 2, gg -> paint(gg, p.type, PAD, PAD, w, h, col, room));
                return true;
            }
            default: return false;
        }
    }

    private static void paint(Graphics2D g, String type, double x, double y, double w, double h, int col, String room) {
        switch (type) {
            // ------------------------------------------------------------------ rugs
            case "rug": {
                int k = col == 0 ? 0xB8505A : col;
                fringe(g, x, y, w, h, 0xF4ECDC);
                inked(g, rr(x, y, w, h, 14), k, 2f);
                g.setColor(c(0xF4ECDC)); g.setStroke(new BasicStroke(2.2f)); g.draw(rr(x + 6, y + 6, w - 12, h - 12, 10)); g.setStroke(new BasicStroke(1f));
                rect(g, sh(k, 1.18), x + 10, y + 10, w - 20, h - 20, 8);
                Shape clip = g.getClip(); g.clip(rr(x + 10, y + 10, w - 20, h - 20, 8));
                double cx = x + w / 2, cy = y + h / 2;
                for (double u = x + 4; u < x + w; u += 24) for (double v = y + 4; v < y + h; v += 24) {   // small diamond pattern
                    Path2D d = new Path2D.Double(); d.moveTo(u, v - 4); d.lineTo(u + 4, v); d.lineTo(u, v + 4); d.lineTo(u - 4, v); d.closePath();
                    g.setColor(c(sh(k, 0.85))); g.fill(d);
                }
                g.setClip(clip);
                Path2D md = new Path2D.Double(); md.moveTo(cx, cy - h * 0.3); md.lineTo(cx + w * 0.22, cy); md.lineTo(cx, cy + h * 0.3); md.lineTo(cx - w * 0.22, cy); md.closePath();   // big medallion
                g.setColor(c(0xF4ECDC)); g.fill(md);
                Path2D md2 = new Path2D.Double(); md2.moveTo(cx, cy - h * 0.22); md2.lineTo(cx + w * 0.15, cy); md2.lineTo(cx, cy + h * 0.22); md2.lineTo(cx - w * 0.15, cy); md2.closePath();
                g.setColor(c(sh(k, 0.78))); g.fill(md2);
                oval(g, 0xF0C060, cx - 5, cy - 5, 10, 10);
                break;
            }
            case "mat": {                                                                     // fluffy striped bath mat
                inked(g, rr(x, y, w, h, 14), col == 0 ? 0x6AA6D0 : col, 2f);
                for (double v = y + 7; v < y + h - 4; v += 7) line(g, 0xFFFFFF, 2f, x + 7, v, x + w - 7, v);
                for (double u = x + 6; u < x + w - 4; u += 6) { line(g, sh(col == 0 ? 0x6AA6D0 : col, 0.8), 1f, u, y + h - 1, u, y + h + 3); }
                break;
            }
            // ------------------------------------------------------------------ living room
            case "cabinet": {
                block(g, x, y, w, h, 16, 0xB07A4A);
                double fy = y + h - 15;
                inked(g, rr(x + 5, fy + 1, w / 2 - 7, 11, 2), 0xA06A3C, 1.2f); inked(g, rr(x + w / 2 + 2, fy + 1, w / 2 - 7, 11, 2), 0xA06A3C, 1.2f);
                knob(g, x + w / 2 - 6, fy + 6.5); knob(g, x + w / 2 + 6, fy + 6.5);
                leafPlant(g, x + 11, y + h - 18, 18);                                         // small plant on the left end
                break;
            }
            case "tv": {
                block(g, x, y + h * 0.48, w, h * 0.52, 10, 0x7A5236);
                for (int i = 0; i < 3; i++) { inked(g, rr(x + 6 + i * (w - 12) / 3, y + h - 10, (w - 12) / 3 - 3, 7, 2), 0x6A4428, 1f); oval(g, 0xF0C860, x + 6 + i * (w - 12) / 3 + (w - 12) / 6 - 3, y + h - 8, 3, 3); }
                rect(g, INK, x + w / 2 - 8, y + h * 0.42, 16, 6, 2);                          // stand
                inked(g, rr(x + 7, y - 4, w - 14, h * 0.5, 4), 0x1A1D26, 2f);                 // screen
                g.setPaint(new GradientPaint(0, (float) y, c(0x2C4870), 0, (float) (y + h * 0.4), c(0x1C2A44))); g.fill(new Rectangle2D.Double(x + 11, y - 1, w - 22, h * 0.5 - 7));
                Path2D gl = new Path2D.Double(); gl.moveTo(x + 14, y - 1); gl.lineTo(x + 30, y - 1); gl.lineTo(x + 20, y + h * 0.5 - 8); gl.lineTo(x + 11, y + h * 0.5 - 8); gl.lineTo(x + 11, y + 4); gl.closePath();
                g.setColor(new Color(255, 255, 255, 50)); g.fill(gl);
                oval(g, 0x6AE07A, x + w - 14, y + h * 0.5 - 9, 2.5, 2.5);
                inked(g, rr(x + 4, y + h * 0.48 + 2, 8, 12, 2), 0x3A3E48, 1.2f); oval(g, 0x1A1D26, x + 5.5, y + h * 0.48 + 5, 5, 5);   // speakers
                inked(g, rr(x + w - 12, y + h * 0.48 + 2, 8, 12, 2), 0x3A3E48, 1.2f); oval(g, 0x1A1D26, x + w - 10.5, y + h * 0.48 + 5, 5, 5);
                break;
            }
            case "sofa": {
                g.setColor(new Color(0, 0, 0, 55)); g.fill(rr(x, y + 8, w + 2, h, 18));
                int base = 0xC85A78;
                inked(g, rr(x + 4, y, w - 8, h * 0.5, 16), sh(base, 0.9), 2.2f);              // back rest
                for (int i = 0; i < 3; i++) line(g, sh(base, 0.72), 1.2f, x + 4 + (w - 8) * (i + 1) / 3.0, y + 4, x + 4 + (w - 8) * (i + 1) / 3.0, y + h * 0.45);
                inked(g, rr(x + 6, y + h * 0.32, w - 12, h * 0.62, 10), base, 2f);            // seat
                int n = 3; double cw = (w - 24) / n;
                for (int i = 0; i < n; i++) {
                    inked(g, rr(x + 12 + i * cw, y + h * 0.36, cw - 2, h * 0.42, 8), sh(base, 1.12), 1.4f);
                    line(g, sh(base, 1.3), 1.2f, x + 18 + i * cw, y + h * 0.42, x + 6 + (i + 1) * cw, y + h * 0.42);
                }
                rect(g, sh(base, 0.75), x + 8, y + h * 0.8, w - 16, h * 0.12, 4);
                for (int s = 0; s < 2; s++) inked(g, rr(s == 0 ? x - 2 : x + w - 14, y + h * 0.22, 16, h * 0.74, 8), sh(base, 0.85), 2f);   // arm rests
                inked(g, rr(x + 14, y + h * 0.18, 20, 16, 6), 0xF4D070, 1.6f); line(g, 0xD8A840, 1f, x + 18, y + h * 0.18 + 8, x + 30, y + h * 0.18 + 8);   // throw pillows
                inked(g, rr(x + w - 36, y + h * 0.18, 20, 16, 6), 0x7AB8E0, 1.6f); oval(g, 0xFFFFFF, x + w - 29, y + h * 0.18 + 5, 6, 6);
                for (double u = x + 12; u < x + w - 12; u += 10) oval(g, INK, u, y + h - 1, 3, 3);   // little feet
                break;
            }
            case "coffee": {
                block(g, x, y, w, h, 11, 0xB98450);
                for (double u = x + 10; u < x + w - 8; u += 12) line(g, 0xA87444, 0.8f, u, y + 4, u + 4, y + h - 14);   // wood grain
                inked(g, rr(x + 8, y + 6, 22, 15, 2), 0xFFFFFF, 1.2f); rect(g, 0xE85A6A, x + 10, y + 8, 18, 5, 1); line(g, 0x9AA4AE, 0.8f, x + 11, y + 16, x + 26, y + 16);   // magazine
                oval(g, INK, x + w - 26, y + 6, 12, 12); oval(g, 0xFFFFFF, x + w - 25, y + 7, 10, 10); oval(g, 0x8A5A34, x + w - 23, y + 9, 6, 6);   // mug of coffee
                g.setColor(c(INK)); g.setStroke(new BasicStroke(1.4f)); g.draw(new Arc2D.Double(x + w - 17, y + 8, 7, 7, -90, 180, Arc2D.OPEN)); g.setStroke(new BasicStroke(1f));
                oval(g, 0x7AB8E0, x + w / 2 - 6, y + 9, 12, 8); line(g, INK, 1.4f, x + w / 2 - 8, y + 6, x + w / 2 + 6, y + 14);   // remote
                break;
            }
            case "armchair": {
                g.setColor(new Color(0, 0, 0, 55)); g.fill(rr(x + 1, y + 6, w, h, 16));
                int base = 0x5A8CC8;
                inked(g, rr(x + 3, y, w - 6, h * 0.48, 14), sh(base, 0.9), 2.2f);
                inked(g, rr(x + 5, y + h * 0.3, w - 10, h * 0.64, 10), base, 2f);
                inked(g, rr(x + 11, y + h * 0.36, w - 22, h * 0.42, 8), sh(base, 1.14), 1.4f);
                for (int s = 0; s < 2; s++) inked(g, rr(s == 0 ? x - 2 : x + w - 12, y + h * 0.22, 14, h * 0.74, 7), sh(base, 0.85), 2f);
                inked(g, rr(x + w / 2 - 9, y + h * 0.16, 18, 14, 5), 0xF4A8C8, 1.4f);     // pillow
                g.setColor(c(0xFFFFFF)); g.setFont(new Font("SansSerif", Font.BOLD, 9)); g.drawString("♥", (float) (x + w / 2 - 3.5), (float) (y + h * 0.16 + 10.5));
                oval(g, INK, x + 8, y + h - 2, 4, 4); oval(g, INK, x + w - 12, y + h - 2, 4, 4);
                break;
            }
            case "plant": {
                double s = Math.min(w, h);
                ovalA(g, 0x000000, 50, x + s * 0.2, y + s * 0.82, s * 0.66, s * 0.2);
                for (int i = 0; i < 7; i++) {                                                 // big leaves
                    double a = -Math.PI / 2 + (i - 3) * 0.48, len = s * (0.5 + (i % 2) * 0.12), bx = x + s / 2, byy = y + s * 0.56;
                    double lx = bx + Math.cos(a) * len, ly = byy + Math.sin(a) * len * 0.95;
                    Path2D lf = new Path2D.Double(); lf.moveTo(bx, byy);
                    lf.quadTo(bx + Math.cos(a - 0.6) * len * 0.75, byy + Math.sin(a - 0.6) * len * 0.75, lx, ly);
                    lf.quadTo(bx + Math.cos(a + 0.6) * len * 0.75, byy + Math.sin(a + 0.6) * len * 0.75, bx, byy); lf.closePath();
                    inked(g, lf, i % 2 == 0 ? 0x3E9A3E : 0x62BE4E, 1.5f);
                    line(g, 0x2A7030, 0.9f, bx, byy, (bx + lx) / 2, (byy + ly) / 2);
                }
                Path2D pot = new Path2D.Double(); double px = x + s * 0.25, pw = s * 0.5, py = y + s * 0.56;
                pot.moveTo(px, py); pot.lineTo(px + pw, py); pot.lineTo(px + pw * 0.86, y + s * 0.96); pot.lineTo(px + pw * 0.14, y + s * 0.96); pot.closePath();
                inked(g, pot, 0xD0743E, 1.8f);
                inked(g, rr(px - 2, py - 2, pw + 4, s * 0.12, 3), 0xE48C52, 1.6f);
                line(g, 0xF0A878, 1.2f, px + pw * 0.25, py + s * 0.14, px + pw * 0.3, y + s * 0.9);
                break;
            }
            case "shelf": {                                                                   // bookshelf full of books and little things
                int wood = 0x8E5E38;
                block(g, x, y, w, h, Math.min(12, h * 0.25), wood);
                int[] cols = {0xD84A4A, 0x4A8AD8, 0xE8C040, 0x58B058, 0xA05AC8, 0xF08A3A, 0x3A6A9A};
                java.util.Random r = new java.util.Random((long) (w * 31 + h));
                if (h > w) {                                                                  // standing against a side wall: book spines in rows
                    inked(g, rr(x + 4, y + 4, w - 8, h - 16, 3), 0x5A3A22, 1.2f);
                    double v = y + 6; int k = 0;
                    while (v < y + h - 20) {
                        double bh = 4 + r.nextInt(4), bw = (w - 14) * (0.65 + r.nextDouble() * 0.3);
                        if (k % 5 == 3) { leafPlantSmall(g, x + w / 2, v + 7, 9); v += 10; }
                        else book(g, x + 6, v, bw, bh, cols[k % cols.length]);
                        v += bh + 1; k++;
                    }
                } else {                                                                      // against the back wall: books standing up
                    double sy = y + 4, shH = h - 18;
                    inked(g, rr(x + 4, sy, w - 8, shH, 3), 0x5A3A22, 1.2f);
                    double u = x + 7; int k = 0;
                    while (u < x + w - 14) {
                        if (k % 7 == 4) {                                                     // a little box or jar between the books
                            inked(g, rr(u, sy + shH - 12, 12, 10, 3), k % 2 == 0 ? 0x9AC8E8 : 0xE8D8A0, 1.2f); u += 15; k++; continue;
                        }
                        double bw = 5 + r.nextInt(4), bh = shH - 4 - r.nextInt(6);
                        book(g, u, sy + shH - bh - 1, bw, bh, cols[k % cols.length]);
                        u += bw + 1; k++;
                    }
                }
                break;
            }
            // ------------------------------------------------------------------ kitchen
            case "sink": {
                boolean bath = room.equals("Bathroom");
                block(g, x, y, w, h, 14, bath ? 0xEEF2F6 : 0xC4B49C);
                double bw = w * (bath ? 0.56 : 0.68), bx = x + (w - bw) / 2;
                inked(g, rr(bx, y + 6, bw, h - 25, bath ? 14 : 6), 0xB8C4CE, 1.6f);
                inked(g, rr(bx + 3, y + 8, bw - 6, h - 29, bath ? 12 : 4), 0xDCE8F2, 1f);
                oval(g, 0x7A8490, bx + bw / 2 - 2, y + 6 + (h - 25) / 2 - 2, 4, 4);
                rect(g, INK, x + w / 2 - 3, y - 2, 6, 9, 2); rect(g, 0xB8C0CA, x + w / 2 - 2, y - 1, 4, 7, 1);       // faucet
                oval(g, INK, x + w / 2 - 9, y - 1, 5, 5); oval(g, 0xE04848, x + w / 2 - 8, y, 3, 3);
                oval(g, INK, x + w / 2 + 4, y - 1, 5, 5); oval(g, 0x4A8AD8, x + w / 2 + 5, y, 3, 3);
                if (bath) {
                    inked(g, rr(x + w - 13, y + 4, 7, 11, 2), 0xF4A8C8, 1f); rect(g, 0xFFFFFF, x + w - 12, y + 1, 5, 4, 1);   // soap pump
                    line(g, INK, 1.6f, x + 7, y + 6, x + 13, y + 14); line(g, 0x6AC8E0, 1f, x + 7, y + 6, x + 13, y + 14);   // toothbrush
                    for (int d = 0; d < 2; d++) { inked(g, rr(x + w * 0.3 + d * w * 0.35, y + h - 12, w * 0.3, 8, 2), 0xDCE4EA, 1f); oval(g, 0xC8B060, x + w * 0.45 + d * w * 0.35 - 1.5, y + h - 9.5, 3, 3); }
                } else {
                    inked(g, rr(x + 3, y + 7, 7, 5, 1), 0xF4D040, 1f); rect(g, 0x5AB04A, x + 3, y + 7, 7, 2, 1);     // sponge
                    inked(g, rr(x + w - 9, y + 4, 6, 11, 2), 0x6AC8E8, 1f);                    // dish soap
                    inked(g, rr(x + 4, y + h - 12, w - 8, 8, 2), 0xB4A48A, 1f); knob(g, x + w / 2, y + h - 8);
                }
                break;
            }
            case "counter": {
                block(g, x, y, w, h, 15, 0xD4C4A8);
                for (double u = x + 6; u < x + w - 4; u += 12) oval(g, 0xC0AE90, u, y + 5 + ((int) (u) % 3) * 4, 2, 2);   // speckled stone top
                int nd = Math.max(2, (int) (w / 34));
                for (int i = 0; i < nd; i++) { double dx = x + 4 + i * (w - 8) / nd; inked(g, rr(dx, y + h - 13, (w - 8) / nd - 3, 9, 2), 0xB89A70, 1f); line(g, INK, 1.8f, dx + (w - 8) / nd / 2 - 6, y + h - 9, dx + (w - 8) / nd / 2 + 3, y + h - 9); }
                if (w > 80) {                                                                 // cutting board with a knife + jars
                    inked(g, rr(x + w - 34, y + 4, 26, 13, 4), 0xD8A868, 1.2f); oval(g, 0xE85A48, x + w - 30, y + 7, 7, 6); oval(g, 0x7AC050, x + w - 22, y + 8, 6, 5);
                    for (int j = 0; j < 3; j++) { inked(g, rr(x + 6 + j * 9, y + 3, 7, 12, 2), 0xE8F0F4, 1f); rect(g, new int[]{0xE8C040, 0x8A5A34, 0xF4F4F4}[j], x + 7 + j * 9, y + 8, 5, 6, 1); rect(g, 0xC86A3A, x + 6 + j * 9, y + 2, 7, 3, 1); }
                } else {                                                                      // fruit bowl
                    oval(g, INK, x + 6, y + 5, 22, 12); oval(g, 0x8AC8E8, x + 7, y + 6, 20, 10);
                    oval(g, 0xE85A48, x + 9, y + 3, 8, 8); oval(g, 0xF4C040, x + 16, y + 2, 8, 8); oval(g, 0x7AC050, x + 12, y + 7, 7, 6);
                }
                break;
            }
            case "stove": {
                block(g, x, y, w, h, 14, 0x5A5E68);
                for (int a = 0; a < 2; a++) for (int b = 0; b < 2; b++) {
                    double bx = x + 5 + a * (w / 2 - 2), byy = y + 3 + b * ((h - 18) / 2);
                    oval(g, INK, bx, byy, w / 2 - 8, (h - 18) / 2 - 2); oval(g, 0x3A3E48, bx + 2, byy + 1.5, w / 2 - 12, (h - 18) / 2 - 5);
                    g.setColor(c(0x8A929C)); g.setStroke(new BasicStroke(1f)); g.draw(new Ellipse2D.Double(bx + 4, byy + 3, w / 2 - 16, (h - 18) / 2 - 8));
                }
                oval(g, INK, x + 3, y + 1, w / 2 - 3, (h - 18) / 2 + 2); oval(g, 0xC8D0DA, x + 4.5, y + 2.5, w / 2 - 6, (h - 18) / 2 - 1); oval(g, 0x9AA4AE, x + 8, y + 5, w / 2 - 13, (h - 18) / 2 - 6);   // pot
                rect(g, INK, x + w / 2 - 2, y + 5, 8, 3, 1);
                for (int k = 0; k < 4; k++) { oval(g, INK, x + 5 + k * (w - 10) / 4, y + h - 13, 6, 6); oval(g, 0xDCE0E6, x + 6 + k * (w - 10) / 4, y + h - 12, 4, 4); }
                rect(g, 0x2A2E38, x + w / 2 - 9, y + h - 6, 18, 3, 1);
                break;
            }
            case "fridge": {
                block(g, x, y, w, h, 26, 0xE8EEF4);
                line(g, 0xB4BCC6, 1.4f, x + 3, y + h - 27, x + w - 3, y + h - 27);
                line(g, 0xB4BCC6, 1.4f, x + 3, y + h - 14, x + w - 3, y + h - 14);
                rect(g, INK, x + w - 9, y + h - 25, 4, 9, 2); rect(g, INK, x + w - 9, y + h - 12, 4, 8, 2);
                int[] mc = {0xE85A5A, 0x4A8AD8, 0xF4C040, 0x5AB04A};
                for (int i = 0; i < 4; i++) oval(g, mc[i], x + 6 + i * 7, y + 6 + (i % 2) * 6, 5, 5);    // magnets
                inked(g, rr(x + 8, y + h * 0.22, 14, 12, 1), 0xFFFFFF, 1f); line(g, 0xC8CED6, 0.8f, x + 10, y + h * 0.22 + 4, x + 20, y + h * 0.22 + 4); line(g, 0xC8CED6, 0.8f, x + 10, y + h * 0.22 + 7, x + 18, y + h * 0.22 + 7);   // note
                break;
            }
            case "bin": {
                ovalA(g, 0x000000, 50, x, y + h * 0.75, w, h * 0.3);
                inked(g, rr(x + 2, y + h * 0.2, w - 4, h * 0.78, 6), 0x7A8490, 1.8f);
                for (double u = x + 6; u < x + w - 4; u += 5) line(g, 0x9AA4AE, 1f, u, y + h * 0.3, u, y + h * 0.9);
                inked(g, new Ellipse2D.Double(x, y, w, h * 0.42), 0x9AA4AE, 1.8f);
                oval(g, 0xC0C8D0, x + 4, y + 3, w - 8, h * 0.22);
                rect(g, INK, x + w / 2 - 4, y + h - 3, 8, 3, 1);
                break;
            }
            case "pantry": {
                block(g, x, y, w, h, 14, 0xA87848);
                int[] cc = {0xE85A48, 0xF4C040, 0x5AB04A, 0x4A8AD8, 0xE88A3A};
                for (int i = 0; i < (int) ((w - 12) / 11); i++) { inked(g, rr(x + 6 + i * 11, y + 4, 8, 11, 2), cc[i % 5], 1f); rect(g, 0xE8E8EE, x + 6 + i * 11, y + 4, 8, 3, 1); }
                for (int i = 0; i < 3; i++) { inked(g, rr(x + 5 + i * (w - 10) / 3, y + h - 12, (w - 10) / 3 - 3, 8, 2), 0x956236, 1f); knob(g, x + 5 + i * (w - 10) / 3 + (w - 10) / 6 - 1.5, y + h - 8); }
                break;
            }
            // ------------------------------------------------------------------ bathroom
            case "toilet": {
                ovalA(g, 0x000000, 50, x + 3, y + h * 0.4, w - 2, h * 0.64);
                inked(g, rr(x + 4, y, w - 8, h * 0.32, 6), 0xF4F8FA, 2f);                    // tank
                rect(g, 0xDCE4EA, x + 7, y + 3, w - 14, 4, 2); rect(g, 0xB8C0CA, x + w - 14, y + h * 0.32 - 7, 6, 3, 1);
                inked(g, new Ellipse2D.Double(x + 2, y + h * 0.26, w - 4, h * 0.72), 0xFFFFFF, 2f);   // seat
                inked(g, new Ellipse2D.Double(x + 7, y + h * 0.36, w - 14, h * 0.5), 0xB8D8EC, 1.4f); // water
                ovalA(g, 0xFFFFFF, 150, x + 10, y + h * 0.42, w * 0.25, h * 0.1);
                inked(g, rr(x + w + 1, y + h * 0.2, 9, 10, 3), 0xFFFFFF, 1.2f); oval(g, 0xC8D0DA, x + w + 3.5, y + h * 0.2 + 3, 4, 4);   // toilet paper
                break;
            }
            case "tub": {
                g.setColor(new Color(0, 0, 0, 55)); g.fill(rr(x + 2, y + 6, w, h, 18));
                inked(g, rr(x, y, w, h, 18), 0xF4F8FA, 2.2f);
                rect(g, 0xD8E0E8, x + 2, y + h - 12, w - 4, 10, 8);
                inked(g, rr(x + 6, y + 5, w - 12, h - 22, 14), 0x8CCCF0, 1.6f);
                for (int i = 0; i < 8; i++) { double bx = x + 14 + (i * 13) % (w - 30), byy = y + 8 + (i * 7) % (h - 30); oval(g, 0xFFFFFF, bx, byy, 7 + i % 3 * 2, 7 + i % 3 * 2); }   // bubbles
                double dx = x + w * 0.62, dy = y + h * 0.36;                                  // rubber duck
                oval(g, INK, dx - 1, dy - 1, 14, 10); oval(g, 0xF8D040, dx, dy, 12, 8); oval(g, INK, dx + 6, dy - 6, 9, 9); oval(g, 0xF8D040, dx + 7, dy - 5, 7, 7);
                rect(g, 0xF08A2A, dx + 13, dy - 2, 4, 2.5, 1); oval(g, INK, dx + 10, dy - 3, 2, 2);
                rect(g, INK, x + w / 2 - 4, y - 3, 8, 8, 2); rect(g, 0xC0C8D0, x + w / 2 - 3, y - 2, 6, 6, 1);   // tap
                break;
            }
            // ------------------------------------------------------------------ study / attic / garage
            case "desk": {
                block(g, x, y, w, h, 14, 0xA87848);
                for (int i = 0; i < 2; i++) { inked(g, rr(x + w - 34, y + h - 13 + i * 0, 28, 9, 2), 0x956236, 1f); }
                knob(g, x + w - 20, y + h - 8.5); inked(g, rr(x + 6, y + h - 13, 28, 9, 2), 0x956236, 1f); knob(g, x + 20, y + h - 8.5);
                double mx = x + w * 0.58;
                rect(g, INK, mx + 14, y + 16, 8, 6, 1);
                inked(g, rr(mx, y - 6, 36, 24, 3), 0x20242C, 2f);                                 // monitor
                g.setPaint(new GradientPaint(0, (float) y, c(0x6AA4E8), 0, (float) (y + 16), c(0x3A6AC0))); g.fill(new Rectangle2D.Double(mx + 3, y - 3, 30, 17));
                rect(g, 0xFFFFFF, mx + 6, y, 12, 2, 1); rect(g, 0xE8F0FF, mx + 6, y + 4, 18, 2, 1); rect(g, 0xF4C040, mx + 6, y + 8, 8, 4, 1);
                inked(g, rr(mx - 2, y + 22, 34, 8, 2), 0xD8DCE4, 1.2f);                        // keyboard
                for (int k = 0; k < 6; k++) line(g, 0xA8B0BC, 1f, mx + 2 + k * 5, y + 25, mx + 4 + k * 5, y + 25);
                inked(g, new Ellipse2D.Double(mx + 36, y + 22, 7, 9), 0xD8DCE4, 1.2f);            // mouse
                double lx = x + w - 12;                                                        // desk lamp
                ovalA(g, 0xFFF0A0, 80, lx - 12, y - 2, 24, 22);
                oval(g, INK, lx - 5, y + 18, 10, 5); line(g, INK, 2f, lx, y + 20, lx - 3, y + 6); line(g, INK, 2f, lx - 3, y + 6, lx + 3, y);
                Path2D sh2 = new Path2D.Double(); sh2.moveTo(lx - 2, y - 4); sh2.lineTo(lx + 8, y - 2); sh2.lineTo(lx + 6, y + 6); sh2.closePath(); inked(g, sh2, 0x5AB04A, 1.3f);
                for (int k = 0; k < 2; k++) { inked(g, rr(x + 8 + k * 4, y + 5 - k * 2, 20, 14, 1), 0xFFFFFF, 1f); }   // papers
                line(g, 0xB8C0CA, 0.8f, x + 15, y + 7, x + 28, y + 7); line(g, 0xB8C0CA, 0.8f, x + 15, y + 10, x + 26, y + 10);
                line(g, INK, 2.2f, x + 34, y + 6, x + 42, y + 14); line(g, 0xF4C040, 1.2f, x + 34, y + 6, x + 41, y + 13);   // pencil
                oval(g, INK, x + 44, y + 2, 11, 11); oval(g, 0xE85A6A, x + 45, y + 3, 9, 9); oval(g, 0x6A3A1A, x + 47, y + 5, 5, 5);    // mug
                break;
            }
            case "table": {
                block(g, x, y, w, h, 10, 0xB98450);
                inked(g, new Ellipse2D.Double(x + w / 2 - 14, y + 3, 28, 15), 0xF4F0E8, 1f);         // doily
                for (int i = 0; i < 10; i++) { double a = i * Math.PI / 5; oval(g, 0xF4F0E8, x + w / 2 + Math.cos(a) * 14 - 2, y + 10.5 + Math.sin(a) * 7.5 - 2, 4, 4); }
                rect(g, 0x6A4428, x + 4, y + h - 2, 4, 5, 1); rect(g, 0x6A4428, x + w - 8, y + h - 2, 4, 5, 1);
                break;
            }
            case "crate": {
                g.setColor(new Color(0, 0, 0, 55)); g.fill(rr(x + 2, y + 5, w, h, 6));
                inked(g, rr(x, y, w, h, 4), 0xC49A58, 2f);
                rect(g, 0xA87C40, x + 1, y + h - 13, w - 2, 12, 3);
                for (double v = y + 6; v < y + h - 14; v += 8) line(g, 0x8A6128, 1f, x + 3, v, x + w - 3, v);
                line(g, 0x8A6128, 2.6f, x + 4, y + 4, x + w - 4, y + h - 16); line(g, 0x8A6128, 2.6f, x + w - 4, y + 4, x + 4, y + h - 16);
                for (int i = 0; i < 4; i++) oval(g, INK, (i % 2 == 0 ? x + 3 : x + w - 6), (i < 2 ? y + 3 : y + h - 16), 3, 3);
                g.setColor(c(0x6A4820)); g.setFont(new Font("SansSerif", Font.BOLD, 7)); g.drawString("FRAGILE", (float) (x + w / 2 - 14), (float) (y + h - 4));
                break;
            }
            case "trunk": {
                block(g, x, y, w, h, 16, 0x7A4E3A);
                rect(g, 0x5A3A28, x + 2, y + 2, w - 4, 6, 3);
                for (int s = 0; s < 2; s++) { double bx = s == 0 ? x + w * 0.22 : x + w * 0.72; inked(g, rr(bx, y + 1, 7, h - 2, 1), 0xC8A050, 1f); }   // metal bands
                for (int i = 0; i < 4; i++) inked(g, rr(i % 2 == 0 ? x + 1 : x + w - 9, i < 2 ? y + 1 : y + h - 9, 8, 8, 2), 0xC8A050, 1f);
                inked(g, rr(x + w / 2 - 5, y + h - 15, 10, 10, 2), 0xF0C860, 1.2f); oval(g, INK, x + w / 2 - 1.5, y + h - 12, 3, 4);
                break;
            }
            case "bench": {                                                                   // work bench with a vise and some tools
                block(g, x, y, w, h, 16, 0xA88050);
                for (double u = x + 8; u < x + w - 4; u += 16) line(g, 0x8A6438, 1f, u, y + 3, u, y + h - 17);
                rect(g, 0x5A3A22, x + 6, y + h - 14, 6, 12, 1); rect(g, 0x5A3A22, x + w - 12, y + h - 14, 6, 12, 1);
                inked(g, rr(x + w / 2 - 22, y + h - 14, 44, 10, 2), 0x8A6438, 1f); knob(g, x + w / 2, y + h - 9);   // drawer
                inked(g, rr(x + 6, y + 2, 18, 14, 2), 0x4A78B0, 1.4f); rect(g, 0x9AA4AE, x + 9, y - 1, 12, 4, 1); line(g, INK, 2f, x + 15, y + 16, x + 15, y + 20);   // vise
                line(g, INK, 3f, x + 32, y + 8, x + 50, y + 4); line(g, 0xE0C060, 1.6f, x + 32, y + 8, x + 41, y + 6);   // screwdriver
                inked(g, new Ellipse2D.Double(x + w - 40, y + 4, 14, 14), 0xF4C040, 1.2f); oval(g, 0x3A3E48, x + w - 35, y + 9, 4, 4);   // tape measure
                for (int i = 0; i < 5; i++) oval(g, 0x8A929C, x + w - 22 + i * 3, y + 8 + (i % 2) * 3, 2.5, 2.5);   // screws
                inked(g, rr(x + 58, y + 6, 26, 10, 2), 0xE8D8B0, 1f); line(g, 0xA89870, 0.8f, x + 60, y + 11, x + 82, y + 11);   // plan sheet
                break;
            }
            case "washer": {
                block(g, x, y, w, h, 24, 0xEEF2F6);
                rect(g, 0xC8D0DA, x + 4, y + 3, w - 8, 6, 2); oval(g, 0x5AB04A, x + w - 10, y + 4, 4, 4); oval(g, INK, x + 6, y + 4, 4, 4);
                inked(g, new Ellipse2D.Double(x + w / 2 - 11, y + h - 23, 22, 18), 0x9AA4AE, 1.6f);
                oval(g, 0x7AC0E8, x + w / 2 - 8, y + h - 20.5, 16, 13); ovalA(g, 0xFFFFFF, 160, x + w / 2 - 5, y + h - 19, 6, 4);
                break;
            }
            case "wardrobe": {
                block(g, x, y, w, h, 22, 0x8A5E3C);
                rect(g, 0xA87448, x + 3, y + 3, w - 6, 5, 2);
                inked(g, rr(x + 4, y + h - 21, w / 2 - 5, 17, 2), 0x7A5032, 1f); inked(g, rr(x + w / 2 + 1, y + h - 21, w / 2 - 5, 17, 2), 0x7A5032, 1f);
                knob(g, x + w / 2 - 4, y + h - 12); knob(g, x + w / 2 + 4, y + h - 12);
                inked(g, rr(x + 6, y + 9, 14, 9, 3), 0xD85A8A, 1.2f); rect(g, 0xF4A8C8, x + 8, y + 10, 10, 3, 1);   // hat box on top
                break;
            }
            case "nightstand": {
                ovalA(g, 0xFFF0A0, 90, x - 8, y - 14, w + 16, h * 0.7 + 18);
                block(g, x, y, w, h, 12, 0xA87848);
                inked(g, rr(x + 4, y + h - 11, w - 8, 7, 2), 0x956236, 1f); knob(g, x + w / 2, y + h - 7.5);
                rect(g, INK, x + w * 0.3 + 3, y + 2, 4, 6, 1); oval(g, INK, x + w * 0.3, y + 6, 10, 4);
                Path2D shd = new Path2D.Double(); shd.moveTo(x + w * 0.3 - 3, y + 3); shd.lineTo(x + w * 0.3 + 13, y + 3); shd.lineTo(x + w * 0.3 + 10, y - 7); shd.lineTo(x + w * 0.3, y - 7); shd.closePath();
                inked(g, shd, 0xF8D8A0, 1.3f);
                inked(g, rr(x + w - 11, y + 4, 7, 5, 1), 0x3A3E48, 1f);                       // phone
                break;
            }
            // ------------------------------------------------------------------ on the walls
            case "painting": {                                                                // landscape painting in a gold frame
                inked(g, rr(x, y, w, h, 3), 0xC8963C, 2f); rect(g, 0xE0B860, x + 2, y + 2, w - 4, 2, 1);
                g.setPaint(new GradientPaint(0, (float) y, c(col == 0 ? 0x9CD4F4 : col), 0, (float) (y + h), c(0xF8E0B0))); g.fill(new Rectangle2D.Double(x + 4, y + 4, w - 8, h - 8));
                oval(g, 0xF8C040, x + w * 0.7, y + 6, 8, 8);
                Path2D m = new Path2D.Double(); m.moveTo(x + 4, y + h - 4); m.lineTo(x + w * 0.3, y + h * 0.35); m.lineTo(x + w * 0.5, y + h * 0.65); m.lineTo(x + w * 0.66, y + h * 0.45); m.lineTo(x + w - 4, y + h - 4); m.closePath();
                g.setColor(c(0x6AA45A)); g.fill(m);
                Path2D sn = new Path2D.Double(); sn.moveTo(x + w * 0.25, y + h * 0.42); sn.lineTo(x + w * 0.3, y + h * 0.35); sn.lineTo(x + w * 0.35, y + h * 0.42); sn.closePath(); g.setColor(c(0xFFFFFF)); g.fill(sn);
                rect(g, 0x4A8A3A, x + 4, y + h - 9, w - 8, 5, 0);
                break;
            }
            case "photos": {                                                                  // family photos in different frames
                int[] fr = {0x8A5A34, 0xF4F0E8, 0x3A3E48, 0xC8963C};
                int[] bg = {0xF8D8B0, 0xBEE4F8, 0xF4C8D8, 0xD8F0C0};
                double[][] f = {{0, 0.1, 0.3, 0.8}, {0.34, 0, 0.3, 0.62}, {0.68, 0.12, 0.32, 0.76}};
                for (int i = 0; i < f.length; i++) {
                    double fx = x + w * f[i][0], fyy = y + h * f[i][1], fw = w * f[i][2], fh = h * f[i][3];
                    line(g, INK, 0.8f, fx + fw / 2, y - 3, fx + fw / 2, fyy);
                    inked(g, rr(fx, fyy, fw, fh, 2), fr[i % 4], 1.6f);
                    rect(g, bg[i % 4], fx + 3, fyy + 3, fw - 6, fh - 6, 1);
                    double pc = fx + fw / 2;                                                  // a smiling person
                    oval(g, 0xE8B48A, pc - 3.5, fyy + fh * 0.3, 7, 7); rect(g, new int[]{0x4A8AD8, 0xE85A6A, 0x5AB04A}[i], pc - 5, fyy + fh * 0.3 + 7, 10, fh * 0.7 - 10, 3);
                    oval(g, 0x5A3A22, pc - 4, fyy + fh * 0.27, 8, 3.5);
                }
                break;
            }
            case "wallshelf": {                                                               // floating shelf with jars
                int[] jc = {0xE85A48, 0xF4C040, 0x5AB04A, 0xE88A3A, 0x8A5A34};
                int n = (int) ((w - 6) / 11);
                for (int i = 0; i < n; i++) {
                    double jx = x + 4 + i * 11, jh = h * (0.5 + (i % 2) * 0.15);
                    inked(g, rr(jx, y + h - 6 - jh, 9, jh, 2), 0xE8F4F8, 1.1f); rect(g, jc[i % 5], jx + 1, y + h - 6 - jh * 0.6, 7, jh * 0.6 - 1, 1);
                    rect(g, i % 2 == 0 ? 0xC86A3A : 0x3A3E48, jx - 0.5, y + h - 8 - jh, 10, 3, 1);
                }
                inked(g, rr(x, y + h - 6, w, 5, 1), 0xA87448, 1.4f);
                rect(g, INK, x + 6, y + h - 2, 3, 4, 1); rect(g, INK, x + w - 9, y + h - 2, 3, 4, 1);
                break;
            }
            case "utensils": {                                                                // rail with hanging ladle, spatula, pan
                inked(g, rr(x, y + 2, w, 4, 2), 0xB8C0CA, 1.2f);
                double s1 = x + w * 0.15;
                line(g, INK, 2.4f, s1, y + 4, s1, y + h * 0.7); line(g, 0xC8D0DA, 1.2f, s1, y + 4, s1, y + h * 0.7); inked(g, new Ellipse2D.Double(s1 - 4, y + h * 0.66, 8, 7), 0xC8D0DA, 1.2f);   // ladle
                double s2 = x + w * 0.35;
                line(g, INK, 2.4f, s2, y + 4, s2, y + h * 0.62); line(g, 0xD84A4A, 1.2f, s2, y + 4, s2, y + h * 0.62); inked(g, rr(s2 - 4, y + h * 0.6, 8, 9, 2), 0x3A3E48, 1.2f);   // spatula
                double s3 = x + w * 0.68;                                                    // frying pan
                line(g, INK, 3f, s3, y + 4, s3, y + h * 0.4); line(g, 0x8A5A34, 1.6f, s3, y + 4, s3, y + h * 0.4);
                inked(g, new Ellipse2D.Double(s3 - h * 0.32, y + h * 0.38, h * 0.64, h * 0.6), 0x3A3E48, 1.6f); oval(g, 0x5A5E68, s3 - h * 0.22, y + h * 0.45, h * 0.44, h * 0.42);
                break;
            }
            case "plates": {                                                                  // decorative plates
                for (int i = 0; i < 3; i++) {
                    double d = h * (i == 1 ? 0.95 : 0.75), px = x + w * (0.05 + i * 0.33), py = y + (h - d) / 2;
                    inked(g, new Ellipse2D.Double(px, py, d, d), 0xFFFFFF, 1.6f);
                    g.setColor(c(i == 1 ? 0x4A8AD8 : 0xE85A6A)); g.setStroke(new BasicStroke(1.4f)); g.draw(new Ellipse2D.Double(px + 3, py + 3, d - 6, d - 6)); g.setStroke(new BasicStroke(1f));
                    oval(g, i == 1 ? 0x4A8AD8 : 0xE85A6A, px + d / 2 - 2.5, py + d / 2 - 2.5, 5, 5);
                }
                break;
            }
            case "pegboard": {                                                                // pegboard full of tools
                inked(g, rr(x, y, w, h, 3), 0xD8B47A, 2f);
                for (double u = x + 5; u < x + w - 3; u += 6) for (double v = y + 5; v < y + h - 3; v += 6) oval(g, 0xA88250, u, v, 1.6, 1.6);
                double t = x + 8;
                line(g, INK, 3f, t, y + 5, t, y + h - 5); line(g, 0x8A5A34, 1.6f, t, y + 9, t, y + h - 5); rect(g, INK, t - 5, y + 4, 10, 5, 1);   // hammer
                t += 14; inked(g, new Ellipse2D.Double(t - 5, y + 4, 10, 10), 0x9AA4AE, 1.2f); oval(g, 0xD8B47A, t - 2, y + 7, 4, 4); line(g, INK, 2.4f, t, y + 13, t, y + h - 4);   // wrench
                t += 14; line(g, INK, 2.6f, t, y + 4, t, y + h * 0.55); line(g, 0xE0C060, 1.4f, t, y + 4, t, y + h * 0.45); line(g, 0x9AA4AE, 1.2f, t, y + h * 0.55, t, y + h - 4);   // screwdriver
                t += 16; inked(g, new Ellipse2D.Double(t - 7, y + 5, 14, 14), 0xE8A030, 1.2f); oval(g, 0xD8B47A, t - 3, y + 9, 6, 6);   // tape roll
                t += 16; if (t < x + w - 8) { line(g, INK, 2.2f, t - 3, y + 4, t + 2, y + h - 5); line(g, INK, 2.2f, t + 3, y + 4, t - 2, y + h - 5); line(g, 0xD84A4A, 1.2f, t - 2, y + h * 0.6, t + 1, y + h - 5); }   // pliers
                t += 14; if (t < x + w - 8) { inked(g, rr(t - 6, y + 5, 12, h - 10, 2), 0xE85A48, 1.2f); line(g, 0xFFFFFF, 1f, t - 3, y + 9, t + 3, y + 9); }   // saw handle / box
                t += 14; if (t < x + w - 8) { for (int k = 0; k < 3; k++) inked(g, new Ellipse2D.Double(t - 5, y + 5 + k * 6, 10, 5), 0x5AB04A, 0.8f); }
                break;
            }
            case "roundwindow": {
                double d = Math.min(w, h);
                inked(g, new Ellipse2D.Double(x, y, d, d), 0xA87448, 2f);
                g.setPaint(new GradientPaint(0, (float) y, c(0x5A7AA8), 0, (float) (y + d), c(0x9AB8D8))); g.fill(new Ellipse2D.Double(x + 4, y + 4, d - 8, d - 8));
                line(g, 0xA87448, 2.2f, x + d / 2, y + 4, x + d / 2, y + d - 4); line(g, 0xA87448, 2.2f, x + 4, y + d / 2, x + d - 4, y + d / 2);
                line(g, 0xC8D8F0, 1f, x + 8, y + 8, x + 11, y + d / 2 - 3);
                break;
            }
            case "cobweb": {
                double cx = col == 1 ? x + w : x, sgn = col == 1 ? -1 : 1;
                g.setColor(new Color(240, 240, 250, 150)); g.setStroke(new BasicStroke(0.8f));
                for (int i = 0; i < 5; i++) { double a = i * Math.PI / 8; g.draw(new Line2D.Double(cx, y, cx + sgn * Math.cos(a) * w, y + Math.sin(a) * h)); }
                for (int r2 = 1; r2 <= 3; r2++) { Path2D web = new Path2D.Double(); for (int i = 0; i < 5; i++) { double a = i * Math.PI / 8, rr2 = r2 * w / 3.5; double px2 = cx + sgn * Math.cos(a) * rr2, py2 = y + Math.sin(a) * rr2 * h / w; if (i == 0) web.moveTo(px2, py2); else web.lineTo(px2, py2); } g.draw(web); }
                g.setStroke(new BasicStroke(1f));
                oval(g, INK, cx + sgn * w * 0.4 - 2, y + h * 0.35, 4, 4);
                break;
            }
            case "beam": {                                                                    // wooden roof beam across the attic ceiling
                inked(g, rr(x, y, w, h, 2), 0x8A5E3C, 1.6f); line(g, 0xA87448, 1.2f, x + 4, y + 3, x + w - 4, y + 3);
                for (double u = x + 20; u < x + w - 10; u += 40) oval(g, 0x6A4428, u, y + h / 2 - 1.5, 3, 3);
                break;
            }
            case "map": {                                                                     // world map
                inked(g, rr(x, y, w, h, 2), 0x8A5A34, 1.6f);
                rect(g, 0x9CD4F4, x + 3, y + 3, w - 6, h - 6, 1);
                oval(g, 0x7AC050, x + w * 0.12, y + h * 0.2, w * 0.22, h * 0.32); oval(g, 0x7AC050, x + w * 0.2, y + h * 0.5, w * 0.12, h * 0.32);
                oval(g, 0xE8C060, x + w * 0.45, y + h * 0.2, w * 0.2, h * 0.5); oval(g, 0x7AC050, x + w * 0.6, y + h * 0.16, w * 0.28, h * 0.3); oval(g, 0xE8C060, x + w * 0.74, y + h * 0.58, w * 0.14, h * 0.2);
                oval(g, INK, x + w * 0.79 - 2, y + h * 0.42 - 2, 4, 4); oval(g, 0xE04848, x + w * 0.79 - 1.2, y + h * 0.42 - 1.2, 2.4, 2.4);   // "we live here"
                break;
            }
            case "diploma": {
                inked(g, rr(x, y, w, h, 2), 0x3A3E48, 1.6f); rect(g, 0xFFF8E8, x + 3, y + 3, w - 6, h - 6, 1);
                line(g, 0xA89870, 0.9f, x + 6, y + 7, x + w - 6, y + 7); line(g, 0xA89870, 0.9f, x + 7, y + 11, x + w - 7, y + 11);
                oval(g, 0xE04848, x + w / 2 - 3, y + h - 10, 6, 6);
                break;
            }
            case "mirror": {
                inked(g, rr(x, y, w, h, Math.min(w, h)), 0xC8963C, 2f);
                g.setPaint(new GradientPaint((float) x, (float) y, c(0xE8F4FC), (float) (x + w), (float) (y + h), c(0xA8C8E0))); g.fill(rr(x + 4, y + 4, w - 8, h - 8, Math.min(w, h) - 8));
                line(g, 0xFFFFFF, 2f, x + w * 0.3, y + h * 0.25, x + w * 0.45, y + h * 0.15); line(g, 0xFFFFFF, 1.4f, x + w * 0.3, y + h * 0.42, x + w * 0.55, y + h * 0.22);
                break;
            }
            case "hooks": {                                                                   // key rack with keys and a little bag
                inked(g, rr(x, y + 2, w, 8, 2), 0xA87448, 1.4f);
                for (int i = 0; i < 3; i++) {
                    double hx = x + 6 + i * (w - 12) / 2;
                    oval(g, INK, hx - 1.5, y + 7, 3, 4);
                    if (i == 1) { inked(g, rr(hx - 6, y + 12, 12, 13, 4), 0xE88A3A, 1.2f); line(g, INK, 1f, hx - 3, y + 12, hx, y + 8); line(g, INK, 1f, hx + 3, y + 12, hx, y + 8); }
                    else { line(g, 0xC8A050, 1.4f, hx, y + 10, hx, y + 18); oval(g, 0xE0C060, hx - 3, y + 16, 6, 6); oval(g, 0xFFFFFF, hx - 1, y + 18, 2, 2); }
                }
                break;
            }
            case "winwall": {                                                                 // window with curtains in the room's colour
                Decor.wallWindow(g, x + 4, y + 4, w - 8, h - 4);
                if (col != 0) {                                                               // re-colour the curtains
                    for (int s = -1; s <= 1; s += 2) {
                        double cx = s < 0 ? x : x + w - 14;
                        Path2D cu = new Path2D.Double(); cu.moveTo(cx, y + 1); cu.lineTo(cx + 14, y + 1); cu.quadTo(cx + (s < 0 ? 8 : 6), y + 4 + (h - 4) * 0.5, cx + 14, y + h + 2); cu.lineTo(cx, y + h + 2); cu.closePath();
                        inked(g, cu, col, 1.6f); line(g, sh(col, 0.8), 1f, cx + 4, y + 4, cx + 4, y + h);
                    }
                    rect(g, INK, x - 2, y - 2, w + 4, 4, 2); rect(g, 0xB88A5A, x - 1, y - 1.5, w + 2, 2.5, 1);
                }
                break;
            }
            // ------------------------------------------------------------------ extra floor things
            case "floorlamp": {
                double cx = x + w / 2;
                ovalA(g, 0xFFF0A0, 70, cx - w, y - h * 0.4, w * 2, h * 1.1);
                oval(g, INK, cx - w * 0.3, y + h - 6, w * 0.6, 7); oval(g, 0x3A3E48, cx - w * 0.3 + 1.5, y + h - 5, w * 0.6 - 3, 4);
                line(g, INK, 2.4f, cx, y + h - 3, cx, y + h * 0.35);
                Path2D shd = new Path2D.Double(); shd.moveTo(cx - w * 0.45, y + h * 0.4); shd.lineTo(cx + w * 0.45, y + h * 0.4); shd.lineTo(cx + w * 0.3, y); shd.lineTo(cx - w * 0.3, y); shd.closePath();
                inked(g, shd, 0xF8E0A8, 1.6f); line(g, 0xE8C080, 1f, cx - w * 0.38, y + h * 0.36, cx + w * 0.38, y + h * 0.36);
                break;
            }
            case "basket": {                                                                  // basket of magazines / toys
                ovalA(g, 0x000000, 50, x + 1, y + h * 0.6, w, h * 0.45);
                inked(g, rr(x, y + h * 0.3, w, h * 0.7, 6), 0xC89A58, 1.6f);
                for (double v = y + h * 0.4; v < y + h - 2; v += 4) line(g, 0xA87C40, 0.9f, x + 2, v, x + w - 2, v);
                inked(g, rr(x + 4, y + h * 0.08, 8, h * 0.4, 1), 0xE85A6A, 1f); inked(g, rr(x + 12, y + h * 0.02, 8, h * 0.46, 1), 0x4A8AD8, 1f); oval(g, INK, x + w - 13, y + h * 0.1, 11, 11); oval(g, 0xF4C040, x + w - 12, y + h * 0.1 + 1, 9, 9);
                break;
            }
            case "boxes": {                                                                   // stacked cardboard boxes
                for (int i = 0; i < 2; i++) {
                    double bx = x + i * w * 0.08, byy = y + (1 - i) * h * 0.42, bw = w * (0.92 - i * 0.18), bh = h * 0.58;
                    inked(g, rr(bx, byy, bw, bh, 3), i == 0 ? 0xC89A5A : 0xD8AE6E, 1.8f);
                    rect(g, 0xE8D8A8, bx + bw / 2 - 4, byy + 1, 8, bh - 2, 0);
                    rect(g, sh(0xC89A5A, 0.8), bx + 1, byy + bh - 6, bw - 2, 5, 2);
                }
                break;
            }
            default:
        }
    }

    private static void leafPlantSmall(Graphics2D g, double cx, double cy, double s) {
        oval(g, INK, cx - s * 0.5, cy - s * 0.2, s, s * 0.7); oval(g, 0xD0743E, cx - s * 0.5 + 1, cy - s * 0.2 + 1, s - 2, s * 0.7 - 2);
        for (int i = -1; i <= 1; i++) { oval(g, INK, cx + i * s * 0.35 - s * 0.3, cy - s * 0.75, s * 0.6, s * 0.6); oval(g, 0x5CB84A, cx + i * s * 0.35 - s * 0.3 + 1, cy - s * 0.75 + 1, s * 0.6 - 2, s * 0.6 - 2); }
    }
}