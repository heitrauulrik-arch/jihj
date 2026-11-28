package dev.obsidian.client.render;

import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix3x2fStack;

/** Kleine 2D-Zeichenhelfer fuer das cleane Design. */
public final class Draw {
    private Draw() {}

    /** Rechteck mit leicht abgerundeten Ecken (2 px). */
    public static void round(GuiGraphics g, int x, int y, int w, int h, int color) {
        if (w <= 4 || h <= 4) {
            g.fill(x, y, x + w, y + h, color);
            return;
        }
        g.fill(x + 2, y, x + w - 2, y + h, color);
        g.fill(x, y + 2, x + 2, y + h - 2, color);
        g.fill(x + w - 2, y + 2, x + w, y + h - 2, color);
        g.fill(x + 1, y + 1, x + 2, y + 2, color);
        g.fill(x + w - 2, y + 1, x + w - 1, y + 2, color);
        g.fill(x + 1, y + h - 2, x + 2, y + h - 1, color);
        g.fill(x + w - 2, y + h - 2, x + w - 1, y + h - 1, color);
    }

    /** Abgerundete Flaeche mit 1 px Rand. */
    public static void card(GuiGraphics g, int x, int y, int w, int h, int fill, int border) {
        round(g, x, y, w, h, border);
        round(g, x + 1, y + 1, w - 2, h - 2, fill);
    }

    /** Pillenform (voll abgerundet), z. B. fuer Schalter und Status. */
    public static void pill(GuiGraphics g, int x, int y, int w, int h, int color) {
        int r = h / 2;
        g.fill(x + r, y, x + w - r, y + h, color);
        for (int i = 0; i < h; i++) {
            double dy = i + 0.5 - h / 2.0;
            int span = (int) Math.round(Math.sqrt(Math.max(0, r * r - dy * dy)));
            g.fill(x + r - span, y + i, x + r, y + i + 1, color);
            g.fill(x + w - r, y + i, x + w - r + span, y + i + 1, color);
        }
    }

    /** Gestrichelter Rahmen fuer freie Slots. */
    public static void dashed(GuiGraphics g, int x, int y, int w, int h, int color) {
        for (int i = 0; i < w; i += 4) {
            int e = Math.min(i + 2, w);
            g.fill(x + i, y, x + e, y + 1, color);
            g.fill(x + i, y + h - 1, x + e, y + h, color);
        }
        for (int i = 0; i < h; i += 4) {
            int e = Math.min(i + 2, h);
            g.fill(x, y + i, x + 1, y + e, color);
            g.fill(x + w - 1, y + i, x + w, y + e, color);
        }
    }

    /** Waagerechter Farbverlauf (fuer die Linie oben am Panel). */
    public static void hGradient(GuiGraphics g, int x, int y, int w, int h, int left, int right) {
        for (int i = 0; i < w; i++) {
            g.fill(x + i, y, x + i + 1, y + h, Theme.lerp(left, right, w <= 1 ? 0 : i / (float) (w - 1)));
        }
    }

    /** Schalter wie im Design. */
    public static void toggle(GuiGraphics g, int x, int y, boolean on) {
        pill(g, x, y, 18, 10, on ? Theme.ACCENT : Theme.TRACK_OFF);
        int kx = on ? x + 9 : x + 1;
        pill(g, kx, y + 1, 8, 8, Theme.KNOB);
    }

    /** Linie beliebiger Richtung (1 px dick). */
    public static void line(GuiGraphics g, float x1, float y1, float x2, float y2, int color) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 0.5f || len > 20000f) return;
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.translate(x1, y1);
        pose.rotate((float) Math.atan2(dy, dx));
        g.fill(0, 0, Math.round(len), 1, color);
        pose.popMatrix();
    }
}
