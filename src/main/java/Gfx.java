import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.scene.transform.Affine;

import java.util.ArrayList;
import java.util.List;

/*
 * A tiny drop-in replacement for the parts of java.awt / java.awt.geom that the game's drawing code uses,
 * implemented on top of the JavaFX GraphicsContext. java.awt does not exist on Android / iOS, so the game
 * draws through these classes instead. The class names match the AWT ones on purpose so the drawing code
 * in GamePanel did not need to be rewritten.
 */

interface Shape { void path(GraphicsContext gc); }
interface Paint { javafx.scene.paint.Paint fx(); }
interface Stroke { }

final class KeyEvent {
    static final int VK_ENTER = 10, VK_SPACE = 32, VK_LEFT = 37, VK_UP = 38, VK_RIGHT = 39, VK_DOWN = 40,
            VK_0 = 48, VK_1 = 49, VK_2 = 50, VK_3 = 51, VK_4 = 52, VK_5 = 53, VK_6 = 54, VK_7 = 55, VK_8 = 56, VK_9 = 57,
            VK_A = 65, VK_D = 68, VK_E = 69, VK_F = 70, VK_S = 83, VK_W = 87;
    private KeyEvent() { }
}

final class RenderingHints {
    static final Object KEY_ANTIALIASING = "aa", VALUE_ANTIALIAS_ON = "on", KEY_TEXT_ANTIALIASING = "taa",
            VALUE_TEXT_ANTIALIAS_ON = "on", KEY_STROKE_CONTROL = "sc", VALUE_STROKE_PURE = "pure",
            KEY_INTERPOLATION = "interp", VALUE_INTERPOLATION_BICUBIC = "bicubic";
    private RenderingHints() { }
}

final class Color implements Paint {
    static final Color WHITE = new Color(255, 255, 255), BLACK = new Color(0, 0, 0);
    final int r, g, b, a;
    private javafx.scene.paint.Color fx;
    Color(int r, int g, int b) { this(r, g, b, 255); }
    Color(int rgb) { this((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, 255); }
    Color(int argb, boolean hasAlpha) { this((argb >> 16) & 255, (argb >> 8) & 255, argb & 255, hasAlpha ? (argb >>> 24) & 255 : 255); }
    Color(int r, int g, int b, int a) { this.r = clamp(r); this.g = clamp(g); this.b = clamp(b); this.a = clamp(a); }
    private static int clamp(int v) { return Math.max(0, Math.min(255, v)); }
    public javafx.scene.paint.Paint fx() {
        if (fx == null) fx = javafx.scene.paint.Color.rgb(r, g, b, a / 255.0);
        return fx;
    }
}

final class GradientPaint implements Paint {
    private final float x1, y1, x2, y2; private final Color c1, c2;
    GradientPaint(float x1, float y1, Color c1, float x2, float y2, Color c2) {
        this.x1 = x1; this.y1 = y1; this.c1 = c1; this.x2 = x2; this.y2 = y2; this.c2 = c2;
    }
    public javafx.scene.paint.Paint fx() {
        if (x1 == x2 && y1 == y2) return c1.fx();
        return new LinearGradient(x1, y1, x2, y2, false, CycleMethod.NO_CYCLE,
                new Stop(0, (javafx.scene.paint.Color) c1.fx()), new Stop(1, (javafx.scene.paint.Color) c2.fx()));
    }
}

final class BasicStroke implements Stroke {
    static final int CAP_BUTT = 0, CAP_ROUND = 1, CAP_SQUARE = 2, JOIN_MITER = 0, JOIN_ROUND = 1, JOIN_BEVEL = 2;
    final float width, miter, phase; final int cap, join; final float[] dash;
    BasicStroke(float w) { this(w, CAP_SQUARE, JOIN_MITER, 10f, null, 0f); }
    BasicStroke(float w, int cap, int join) { this(w, cap, join, 10f, null, 0f); }
    BasicStroke(float w, int cap, int join, float miter, float[] dash, float phase) {
        this.width = w; this.cap = cap; this.join = join; this.miter = miter; this.dash = dash; this.phase = phase;
    }
}

final class Font {
    static final int PLAIN = 0, BOLD = 1;
    final String name; final int style, size;
    private javafx.scene.text.Font fx;
    Font(String name, int style, int size) { this.name = name; this.style = style; this.size = size; }
    javafx.scene.text.Font fx() {
        if (fx == null) fx = javafx.scene.text.Font.font("System", style == BOLD ? javafx.scene.text.FontWeight.BOLD
                : javafx.scene.text.FontWeight.NORMAL, size);
        return fx;
    }
}

final class FontMetrics {
    private final Font f;
    FontMetrics(Font f) { this.f = f; }
    int stringWidth(String s) {
        javafx.scene.text.Text t = new javafx.scene.text.Text(s);
        t.setFont(f.fx());
        return (int) Math.ceil(t.getLayoutBounds().getWidth());
    }
}

final class AffineTransform {
    final Affine a;
    AffineTransform(Affine a) { this.a = a; }
}

class Rectangle implements Shape {
    int x, y, width, height;
    Rectangle(int x, int y, int w, int h) { this.x = x; this.y = y; this.width = w; this.height = h; }
    boolean contains(int px, int py) { return px >= x && px < x + width && py >= y && py < y + height; }
    public void path(GraphicsContext gc) {
        gc.moveTo(x, y); gc.lineTo(x + width, y); gc.lineTo(x + width, y + height); gc.lineTo(x, y + height); gc.closePath();
    }
}

class Rectangle2D implements Shape {
    public void path(GraphicsContext gc) { }
    static class Double extends Rectangle2D {
        final double x, y, w, h;
        Double(double x, double y, double w, double h) { this.x = x; this.y = y; this.w = w; this.h = h; }
        @Override public void path(GraphicsContext gc) {
            gc.moveTo(x, y); gc.lineTo(x + w, y); gc.lineTo(x + w, y + h); gc.lineTo(x, y + h); gc.closePath();
        }
    }
}

class RoundRectangle2D implements Shape {
    public void path(GraphicsContext gc) { }
    static class Double extends RoundRectangle2D {
        final double x, y, w, h, aw, ah;
        Double(double x, double y, double w, double h, double aw, double ah) { this.x = x; this.y = y; this.w = w; this.h = h; this.aw = aw; this.ah = ah; }
        @Override public void path(GraphicsContext gc) {
            double rx = Math.max(0, Math.min(aw / 2, w / 2)), ry = Math.max(0, Math.min(ah / 2, h / 2)), k = 0.5522847498;
            double kx = rx * k, ky = ry * k, r = x + w, b = y + h;
            gc.moveTo(x + rx, y);
            gc.lineTo(r - rx, y); gc.bezierCurveTo(r - rx + kx, y, r, y + ry - ky, r, y + ry);
            gc.lineTo(r, b - ry); gc.bezierCurveTo(r, b - ry + ky, r - rx + kx, b, r - rx, b);
            gc.lineTo(x + rx, b); gc.bezierCurveTo(x + rx - kx, b, x, b - ry + ky, x, b - ry);
            gc.lineTo(x, y + ry); gc.bezierCurveTo(x, y + ry - ky, x + rx - kx, y, x + rx, y);
            gc.closePath();
        }
    }
}

class Ellipse2D implements Shape {
    public void path(GraphicsContext gc) { }
    static class Double extends Ellipse2D {
        final double x, y, w, h;
        Double(double x, double y, double w, double h) { this.x = x; this.y = y; this.w = w; this.h = h; }
        @Override public void path(GraphicsContext gc) {
            double k = 0.5522847498, cx = x + w / 2, cy = y + h / 2, rx = w / 2, ry = h / 2;
            gc.moveTo(cx + rx, cy);
            gc.bezierCurveTo(cx + rx, cy + ry * k, cx + rx * k, cy + ry, cx, cy + ry);
            gc.bezierCurveTo(cx - rx * k, cy + ry, cx - rx, cy + ry * k, cx - rx, cy);
            gc.bezierCurveTo(cx - rx, cy - ry * k, cx - rx * k, cy - ry, cx, cy - ry);
            gc.bezierCurveTo(cx + rx * k, cy - ry, cx + rx, cy - ry * k, cx + rx, cy);
            gc.closePath();
        }
    }
}

class Line2D implements Shape {
    public void path(GraphicsContext gc) { }
    static class Double extends Line2D {
        final double x1, y1, x2, y2;
        Double(double x1, double y1, double x2, double y2) { this.x1 = x1; this.y1 = y1; this.x2 = x2; this.y2 = y2; }
        @Override public void path(GraphicsContext gc) { gc.moveTo(x1, y1); gc.lineTo(x2, y2); }
    }
}

class Arc2D implements Shape {
    static final int OPEN = 0, CHORD = 1, PIE = 2;
    public void path(GraphicsContext gc) { }
    static class Double extends Arc2D {
        final double x, y, w, h, start, extent; final int type;
        Double(double x, double y, double w, double h, double start, double extent, int type) {
            this.x = x; this.y = y; this.w = w; this.h = h; this.start = start; this.extent = extent; this.type = type;
        }
        @Override public void path(GraphicsContext gc) {
            double cx = x + w / 2, cy = y + h / 2, rx = w / 2, ry = h / 2;
            int n = Math.max(6, (int) (Math.abs(extent) / 6));
            for (int i = 0; i <= n; i++) {
                double a = Math.toRadians(start + extent * i / n);
                double px = cx + rx * Math.cos(a), py = cy - ry * Math.sin(a);
                if (i == 0) gc.moveTo(px, py); else gc.lineTo(px, py);
            }
            if (type == PIE) { gc.lineTo(cx, cy); gc.closePath(); } else if (type == CHORD) gc.closePath();
        }
    }
}

class QuadCurve2D implements Shape {
    public void path(GraphicsContext gc) { }
    static class Double extends QuadCurve2D {
        final double x1, y1, cx, cy, x2, y2;
        Double(double x1, double y1, double cx, double cy, double x2, double y2) { this.x1 = x1; this.y1 = y1; this.cx = cx; this.cy = cy; this.x2 = x2; this.y2 = y2; }
        @Override public void path(GraphicsContext gc) { gc.moveTo(x1, y1); gc.quadraticCurveTo(cx, cy, x2, y2); }
    }
}

class CubicCurve2D implements Shape {
    public void path(GraphicsContext gc) { }
    static class Double extends CubicCurve2D {
        final double x1, y1, c1x, c1y, c2x, c2y, x2, y2;
        Double(double x1, double y1, double c1x, double c1y, double c2x, double c2y, double x2, double y2) {
            this.x1 = x1; this.y1 = y1; this.c1x = c1x; this.c1y = c1y; this.c2x = c2x; this.c2y = c2y; this.x2 = x2; this.y2 = y2;
        }
        @Override public void path(GraphicsContext gc) { gc.moveTo(x1, y1); gc.bezierCurveTo(c1x, c1y, c2x, c2y, x2, y2); }
    }
}

class Path2D implements Shape {
    private final List<double[]> ops = new ArrayList<>();   // {type, args...}  0 move 1 line 2 quad 3 cubic 4 close
    void moveTo(double x, double y) { ops.add(new double[]{0, x, y}); }
    void lineTo(double x, double y) { ops.add(new double[]{1, x, y}); }
    void quadTo(double cx, double cy, double x, double y) { ops.add(new double[]{2, cx, cy, x, y}); }
    void curveTo(double a, double b, double c, double d, double x, double y) { ops.add(new double[]{3, a, b, c, d, x, y}); }
    void closePath() { ops.add(new double[]{4}); }
    public void path(GraphicsContext gc) {
        for (double[] o : ops) {
            switch ((int) o[0]) {
                case 0: gc.moveTo(o[1], o[2]); break;
                case 1: gc.lineTo(o[1], o[2]); break;
                case 2: gc.quadraticCurveTo(o[1], o[2], o[3], o[4]); break;
                case 3: gc.bezierCurveTo(o[1], o[2], o[3], o[4], o[5], o[6]); break;
                default: gc.closePath();
            }
        }
    }
    static class Double extends Path2D { }
    static class Float extends Path2D { }
}

/** The "Graphics2D" the game draws with: same method names as java.awt.Graphics2D, drawing to a JavaFX canvas. */
final class Graphics2D {
    private final GraphicsContext gc;
    private Paint paint = Color.BLACK;
    private BasicStroke stroke = new BasicStroke(1f);
    private Font font = new Font("SansSerif", Font.PLAIN, 12);

    Graphics2D(GraphicsContext gc) { this.gc = gc; }

    void setColor(Color c) { paint = c; }
    void setPaint(Paint p) { paint = p; }
    void setStroke(Stroke s) { stroke = (BasicStroke) s; }
    Stroke getStroke() { return stroke; }
    void setFont(Font f) { font = f; }
    void setGlobalAlpha(double a) { gc.setGlobalAlpha(a); }
    FontMetrics getFontMetrics() { return new FontMetrics(font); }
    void setRenderingHint(Object k, Object v) { }
    void dispose() { }

    private void applyFill() { gc.setFill(paint.fx()); }
    private void applyStroke() {
        gc.setStroke(paint.fx());
        gc.setLineWidth(stroke.width);
        gc.setLineCap(stroke.cap == BasicStroke.CAP_BUTT ? StrokeLineCap.BUTT : stroke.cap == BasicStroke.CAP_ROUND ? StrokeLineCap.ROUND : StrokeLineCap.SQUARE);
        gc.setLineJoin(stroke.join == BasicStroke.JOIN_ROUND ? StrokeLineJoin.ROUND : stroke.join == BasicStroke.JOIN_BEVEL ? StrokeLineJoin.BEVEL : StrokeLineJoin.MITER);
        gc.setMiterLimit(stroke.miter);
        if (stroke.dash != null) {
            double[] d = new double[stroke.dash.length];
            for (int i = 0; i < d.length; i++) d[i] = stroke.dash[i];
            gc.setLineDashes(d); gc.setLineDashOffset(stroke.phase);
        } else gc.setLineDashes((double[]) null);
    }

    void fill(Shape s) { applyFill(); gc.beginPath(); s.path(gc); gc.fill(); }
    void draw(Shape s) { applyStroke(); gc.beginPath(); s.path(gc); gc.stroke(); }
    void fillRect(int x, int y, int w, int h) { applyFill(); gc.fillRect(x, y, w, h); }
    void drawRect(int x, int y, int w, int h) { draw(new Rectangle2D.Double(x, y, w, h)); }
    void fillOval(int x, int y, int w, int h) { fill(new Ellipse2D.Double(x, y, w, h)); }
    void drawOval(int x, int y, int w, int h) { draw(new Ellipse2D.Double(x, y, w, h)); }
    void fillRoundRect(int x, int y, int w, int h, int aw, int ah) { fill(new RoundRectangle2D.Double(x, y, w, h, aw, ah)); }
    void drawRoundRect(int x, int y, int w, int h, int aw, int ah) { draw(new RoundRectangle2D.Double(x, y, w, h, aw, ah)); }
    void drawArc(int x, int y, int w, int h, int start, int ext) { draw(new Arc2D.Double(x, y, w, h, start, ext, Arc2D.OPEN)); }
    void drawLine(int x1, int y1, int x2, int y2) { draw(new Line2D.Double(x1, y1, x2, y2)); }
    void fillPolygon(int[] xs, int[] ys, int n) {
        Path2D p = new Path2D.Double();
        for (int i = 0; i < n; i++) { if (i == 0) p.moveTo(xs[i], ys[i]); else p.lineTo(xs[i], ys[i]); }
        p.closePath(); fill(p);
    }
    void drawString(String s, float x, float y) { applyFill(); gc.setFont(font.fx()); gc.fillText(s, x, y); }
    void drawString(String s, int x, int y) { drawString(s, (float) x, (float) y); }
    void drawImage(Image img, int x, int y, int w, int h, Object observer) { gc.drawImage(img, x, y, w, h); }

    void translate(double x, double y) { gc.translate(x, y); }
    void translate(int x, int y) { gc.translate(x, y); }
    void scale(double sx, double sy) { gc.scale(sx, sy); }
    void rotate(double rad) { gc.rotate(Math.toDegrees(rad)); }
    void rotate(double rad, double cx, double cy) { gc.translate(cx, cy); gc.rotate(Math.toDegrees(rad)); gc.translate(-cx, -cy); }
    AffineTransform getTransform() { return new AffineTransform(gc.getTransform()); }
    void setTransform(AffineTransform t) { gc.setTransform(t.a); }

    /** getClip()/setClip() pair up as save()/restore(); clip(shape) intersects the clip. */
    Shape getClip() { gc.save(); return gc2 -> { }; }
    void setClip(Shape s) { gc.restore(); }
    void clip(Shape s) { gc.beginPath(); s.path(gc); gc.clip(); }
}