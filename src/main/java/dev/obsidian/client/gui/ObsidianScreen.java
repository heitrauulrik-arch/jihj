package dev.obsidian.client.gui;

import dev.obsidian.client.ObsidianClient;
import dev.obsidian.client.module.Module;
import dev.obsidian.client.render.Draw;
import dev.obsidian.client.render.Theme;
import dev.obsidian.client.setting.ActionSetting;
import dev.obsidian.client.setting.BoolSetting;
import dev.obsidian.client.setting.ColorToggleSetting;
import dev.obsidian.client.setting.HintSetting;
import dev.obsidian.client.setting.InfoSetting;
import dev.obsidian.client.setting.IntSetting;
import dev.obsidian.client.setting.ModeSetting;
import dev.obsidian.client.setting.Section;
import dev.obsidian.client.setting.Setting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/** Das Obsidian-GUI: 6 Kaestchen in der Mitte, Klick oeffnet die Einstellungen. */
public class ObsidianScreen extends Screen {
    private static final int PAD = 12;
    private static final int GAP = 6;
    private static final int TILE_H = 64;
    private static final int ROW_H = 14;
    private static final int SLOTS = 6;
    private static final int HEADER_H = 20 + 12;
    private static final int DETAIL_TOP = 30;

    private record Hit(int x, int y, int w, int h, Runnable action, boolean clipped) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private final List<Hit> hits = new ArrayList<>();
    private Module detail = null;
    private double scroll = 0;
    private int maxScroll = 0;
    private int clipTop = 0, clipBottom = 0;
    private boolean clipping = false;

    public ObsidianScreen() {
        super(Component.literal("Obsidian Client"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        if (detail != null) {
            detail = null;
            scroll = 0;
        } else {
            super.onClose();
        }
    }

    @Override
    public void removed() {
        ObsidianClient.saveConfig();
        super.removed();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, Theme.OVERLAY);
    }

    private void addHit(int x, int y, int w, int h, Runnable action) {
        if (clipping && (y + h < clipTop || y > clipBottom)) return;
        hits.add(new Hit(x, y, w, h, action, clipping));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        hits.clear();

        int pw = Math.min(440, width - 16);
        int inner = pw - PAD * 2;
        int contentH = detail == null ? gridHeight() : detailHeight(inner);
        int ph = Math.min(PAD + HEADER_H + contentH + PAD, height - 16);
        int px = (width - pw) / 2;
        int py = Math.max(8, (height - ph) / 2);

        for (int i = 4; i >= 1; i--) {
            Draw.round(g, px - i * 2, py - i * 2, pw + i * 4, ph + i * 4, Theme.withAlpha(Theme.ACCENT_2, 0.035f));
        }
        Draw.card(g, px, py, pw, ph, Theme.PANEL, Theme.PANEL_BORDER);
        Draw.hGradient(g, px + 2, py, pw - 4, 1, Theme.ACCENT, Theme.ACCENT_2);

        drawHeader(g, px, py, pw);
        int top = py + PAD + HEADER_H;
        int visible = ph - PAD - HEADER_H - PAD;
        maxScroll = Math.max(0, contentH - visible);
        scroll = Math.max(0, Math.min(scroll, maxScroll));

        if (detail == null) {
            drawGrid(g, px + PAD, top, inner, mouseX, mouseY);
        } else {
            clipTop = top - 2;
            clipBottom = top + visible + 2;
            clipping = true;
            g.enableScissor(px + 1, clipTop, px + pw - 1, clipBottom);
            drawDetail(g, px + PAD, top - (int) scroll, inner, mouseX, mouseY);
            g.disableScissor();
            clipping = false;
            if (maxScroll > 0) {
                int barH = Math.max(16, visible * visible / contentH);
                int barY = top + (int) ((visible - barH) * (scroll / maxScroll));
                Draw.round(g, px + pw - 6, barY, 3, barH, Theme.withAlpha(Theme.ACCENT, 0.6f));
            }
        }
    }

    // ---------------- Kopfzeile ----------------

    private void drawHeader(GuiGraphics g, int px, int py, int pw) {
        Font f = font;
        int x = px + PAD;
        int y = py + PAD;
        Draw.card(g, x, y, 20, 20, 0xFF1A1426, 0xFF3A2F4D);
        drawShard(g, x + 10, y + 3);

        g.drawString(f, "Obsidian", x + 27, y + 2, Theme.TEXT, false);
        g.drawString(f, "Client", x + 27 + f.width("Obsidian "), y + 2, Theme.ACCENT, false);
        g.drawString(f, "Fabric · 1.21.11", x + 27, y + 12, Theme.MUTED, false);

        String hint = "zum Öffnen";
        String key = "Rechte Shift";
        int hx = px + pw - PAD - f.width(hint);
        g.drawString(f, hint, hx, y + 6, Theme.MUTED, false);
        int kw = f.width(key) + 8;
        Draw.card(g, hx - kw - 5, y + 2, kw, 13, Theme.CARD, Theme.PANEL_BORDER);
        g.drawString(f, key, hx - kw - 1, y + 5, Theme.TEXT, false);
    }

    private void drawShard(GuiGraphics g, int cx, int top) {
        Draw.line(g, cx, top, cx + 6, top + 5, Theme.ACCENT_2);
        Draw.line(g, cx + 6, top + 5, cx + 4, top + 14, Theme.ACCENT_2);
        Draw.line(g, cx + 4, top + 14, cx - 4, top + 14, Theme.ACCENT_2);
        Draw.line(g, cx - 4, top + 14, cx - 6, top + 5, Theme.ACCENT_2);
        Draw.line(g, cx - 6, top + 5, cx, top, Theme.ACCENT_2);
        Draw.line(g, cx, top, cx - 1, top + 8, Theme.ACCENT);
        Draw.line(g, cx - 1, top + 8, cx + 1, top + 14, Theme.ACCENT);
        Draw.line(g, cx - 6, top + 5, cx - 1, top + 8, Theme.ACCENT);
        Draw.line(g, cx - 1, top + 8, cx + 6, top + 5, Theme.ACCENT);
    }

    // ---------------- Uebersicht ----------------

    private int gridHeight() {
        return TILE_H * 2 + GAP;
    }

    private void drawGrid(GuiGraphics g, int x, int y, int w, int mx, int my) {
        int tw = (w - GAP * 2) / 3;
        List<Module> modules = ObsidianClient.MODULES;
        for (int i = 0; i < SLOTS; i++) {
            int tx = x + (i % 3) * (tw + GAP);
            int ty = y + (i / 3) * (TILE_H + GAP);
            if (i < modules.size()) {
                drawTile(g, modules.get(i), tx, ty, tw, mx, my);
            } else {
                drawEmptySlot(g, i + 1, tx, ty, tw);
            }
        }
    }

    private void drawTile(GuiGraphics g, Module m, int x, int y, int w, int mx, int my) {
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + TILE_H;
        boolean on = m.isEnabled();
        if (on) Draw.round(g, x - 1, y - 1, w + 2, TILE_H + 2, Theme.withAlpha(Theme.ACCENT, 0.18f));
        Draw.card(g, x, y, w, TILE_H, hover ? 0xFF1B1628 : Theme.CARD, on ? Theme.ACCENT : Theme.PANEL_BORDER);

        Draw.round(g, x + 7, y + 7, 18, 18, Theme.CHIP);
        drawIcon(g, m.icon, x + 7, y + 7);

        String status = on ? "Aktiv" : "Aus";
        int sw = font.width(status) + 8;
        Draw.pill(g, x + w - 7 - sw, y + 8, sw, 11, on ? Theme.ACCENT : Theme.CHIP);
        g.drawString(font, status, x + w - 7 - sw + 4, y + 10, on ? Theme.ON_ACCENT : Theme.MUTED, false);

        g.drawString(font, m.name, x + 7, y + 31, Theme.TEXT, false);
        List<FormattedCharSequence> lines = font.split(Component.literal(m.description), w - 14);
        for (int i = 0; i < Math.min(2, lines.size()); i++) {
            g.drawString(font, lines.get(i), x + 7, y + 42 + i * 10, Theme.MUTED, false);
        }
        addHit(x, y, w, TILE_H, () -> {
            detail = m;
            scroll = 0;
        });
    }

    private void drawEmptySlot(GuiGraphics g, int n, int x, int y, int w) {
        g.fill(x, y, x + w, y + TILE_H, Theme.withAlpha(Theme.CARD, 0.4f));
        Draw.dashed(g, x, y, w, TILE_H, Theme.DASHED);
        int cx = x + w / 2;
        int cy = y + 22;
        g.fill(cx - 4, cy, cx + 5, cy + 1, Theme.FAINT);
        g.fill(cx, cy - 4, cx + 1, cy + 5, Theme.FAINT);
        String label = "Freier Slot " + n;
        g.drawString(font, label, cx - font.width(label) / 2, y + 36, Theme.FAINT, false);
    }

    private void drawIcon(GuiGraphics g, Module.Icon icon, int x, int y) {
        int c = Theme.ACCENT;
        switch (icon) {
            case EYE -> {
                Draw.line(g, x + 3, y + 9, x + 9, y + 5, c);
                Draw.line(g, x + 9, y + 5, x + 15, y + 9, c);
                Draw.line(g, x + 3, y + 9, x + 9, y + 13, c);
                Draw.line(g, x + 9, y + 13, x + 15, y + 9, c);
                g.fill(x + 8, y + 8, x + 11, y + 11, c);
            }
            case ESP -> {
                g.fill(x + 6, y + 3, x + 12, y + 4, c);
                g.fill(x + 6, y + 14, x + 12, y + 15, c);
                g.fill(x + 6, y + 3, x + 7, y + 15, c);
                g.fill(x + 11, y + 3, x + 12, y + 15, c);
                g.fill(x + 8, y + 5, x + 10, y + 7, c);
                Draw.line(g, x + 6, y + 14, x + 2, y + 16, c);
            }
            case CHUNK -> {
                for (int i = 0; i <= 3; i++) {
                    g.fill(x + 3 + i * 4, y + 3, x + 4 + i * 4, y + 16, c);
                    g.fill(x + 3, y + 3 + i * 4, x + 16, y + 4 + i * 4, c);
                }
                g.fill(x + 8, y + 8, x + 11, y + 11, Theme.CHUNK_CYAN);
            }
            case CAMERA -> {
                g.fill(x + 3, y + 6, x + 12, y + 7, c);
                g.fill(x + 3, y + 13, x + 12, y + 14, c);
                g.fill(x + 3, y + 6, x + 4, y + 14, c);
                g.fill(x + 11, y + 6, x + 12, y + 14, c);
                Draw.line(g, x + 12, y + 9, x + 16, y + 6, c);
                Draw.line(g, x + 12, y + 11, x + 16, y + 14, c);
                g.fill(x + 15, y + 6, x + 16, y + 14, c);
            }
            case BLOCK -> {
                Draw.line(g, x + 9, y + 3, x + 15, y + 6, c);
                Draw.line(g, x + 15, y + 6, x + 9, y + 9, c);
                Draw.line(g, x + 9, y + 9, x + 3, y + 6, c);
                Draw.line(g, x + 3, y + 6, x + 9, y + 3, c);
                g.fill(x + 3, y + 6, x + 4, y + 13, c);
                g.fill(x + 15, y + 6, x + 16, y + 13, c);
                g.fill(x + 9, y + 9, x + 10, y + 16, c);
                Draw.line(g, x + 3, y + 13, x + 9, y + 16, c);
                Draw.line(g, x + 9, y + 16, x + 15, y + 13, c);
                g.fill(x + 8, y + 5, x + 11, y + 7, 0xFF6FD3FF);
            }
        }
    }

    // ---------------- Einstellungsseite: Layout ----------------

    private int colWidth(int inner) {
        return (inner - GAP) / 2;
    }

    private int detailHeight(int inner) {
        int h = DETAIL_TOP;
        for (Section s : detail.sections()) {
            if (s.wide()) h += sectionHeight(s, inner) + GAP;
        }
        int[] cols = new int[2];
        int colW = colWidth(inner);
        for (Section s : detail.sections()) {
            if (s.wide()) continue;
            int col = cols[0] <= cols[1] ? 0 : 1;
            cols[col] += sectionHeight(s, colW) + GAP;
        }
        return h + Math.max(cols[0], cols[1]);
    }

    private int rowHeight(Setting st) {
        return st instanceof ModeSetting ? ROW_H * 2 : ROW_H;
    }

    private int sectionHeight(Section s, int w) {
        int h = 8 + 12;
        for (Setting st : s.settings()) h += rowHeight(st);
        if (s.note() != null) h += font.split(Component.literal(s.note()), w - 16).size() * 10 + 2;
        return h + 6;
    }

    // ---------------- Einstellungsseite: Zeichnen ----------------

    private void drawDetail(GuiGraphics g, int x, int y, int w, int mx, int my) {
        Module m = detail;
        boolean hoverBack = mx >= x && mx < x + 20 && my >= y && my < y + 20;
        Draw.card(g, x, y, 20, 20, hoverBack ? 0xFF1B1628 : Theme.CARD, Theme.PANEL_BORDER);
        Draw.line(g, x + 12, y + 6, x + 8, y + 10, Theme.TEXT);
        Draw.line(g, x + 8, y + 10, x + 12, y + 14, Theme.TEXT);
        addHit(x, y, 20, 20, () -> {
            detail = null;
            scroll = 0;
        });

        g.drawString(font, m.name, x + 27, y + 2, Theme.TEXT, false);
        g.drawString(font, m.description, x + 27, y + 12, Theme.MUTED, false);

        int tx = x + w - 22;
        Draw.pill(g, tx, y + 5, 22, 12, m.isEnabled() ? Theme.ACCENT : Theme.TRACK_OFF);
        Draw.pill(g, m.isEnabled() ? tx + 11 : tx + 1, y + 6, 10, 10, Theme.KNOB);
        addHit(tx - 2, y + 3, 26, 16, m::toggle);

        int cy = y + DETAIL_TOP;
        for (Section s : m.sections()) {
            if (!s.wide()) continue;
            int h = sectionHeight(s, w);
            drawSection(g, s, x, cy, w, h, mx, my);
            cy += h + GAP;
        }
        int colW = colWidth(w);
        int[] colY = { cy, cy };
        for (Section s : m.sections()) {
            if (s.wide()) continue;
            int col = colY[0] <= colY[1] ? 0 : 1;
            int sx = x + col * (colW + GAP);
            int h = sectionHeight(s, colW);
            drawSection(g, s, sx, colY[col], colW, h, mx, my);
            colY[col] += h + GAP;
        }
    }

    private void drawSection(GuiGraphics g, Section s, int x, int y, int w, int h, int mx, int my) {
        Draw.card(g, x, y, w, h, Theme.CARD, Theme.PANEL_BORDER);
        g.drawString(font, s.title().toUpperCase(), x + 8, y + 8, Theme.ACCENT, false);
        if (s.wide() && !s.settings().isEmpty() && s.settings().get(0) instanceof HintSetting) {
            String head = "GEWICHTUNG";
            g.drawString(font, head, x + w - 8 - stepperWidth() / 2 - font.width(head) / 2, y + 8, Theme.MUTED, false);
        }
        int ry = y + 22;
        for (Setting st : s.settings()) {
            drawRow(g, st, x, ry, w, mx, my);
            ry += rowHeight(st);
        }
        if (s.note() != null) {
            ry += 2;
            for (FormattedCharSequence line : font.split(Component.literal(s.note()), w - 16)) {
                g.drawString(font, line, x + 8, ry, Theme.MUTED, false);
                ry += 10;
            }
        }
    }

    private int stepperWidth() {
        return 11 + 4 + 40 + 4 + 11;
    }

    /** Minus/Wert/Plus; liefert nichts, registriert die Klicks. */
    private void drawStepper(GuiGraphics g, int right, int ry, String val, Runnable dec, Runnable inc, int mx, int my) {
        int vw = Math.max(font.width(val), 40);
        int plusX = right - 11;
        int valX = plusX - 4 - vw;
        int minusX = valX - 4 - 11;
        Draw.round(g, minusX - 2, ry - 1, right - minusX + 4, 13, Theme.CARD_DARK);
        drawStepButton(g, minusX, ry, "−", mx, my);
        drawStepButton(g, plusX, ry, "+", mx, my);
        g.drawString(font, val, valX + (vw - font.width(val)) / 2, ry + 2, Theme.TEXT, false);
        addHit(minusX, ry, 11, 11, dec);
        addHit(plusX, ry, 11, 11, inc);
    }

    private void drawRow(GuiGraphics g, Setting st, int x, int ry, int w, int mx, int my) {
        int right = x + w - 8;
        if (st instanceof BoolSetting b) {
            g.drawString(font, b.name, x + 8, ry + 3, Theme.TEXT, false);
            Draw.toggle(g, right - 18, ry + 2, b.get());
            addHit(x + 4, ry, w - 8, ROW_H, b::toggle);
        } else if (st instanceof ColorToggleSetting ct) {
            g.fill(x + 8, ry + 3, x + 15, ry + 10, ct.enabled() ? ct.color : Theme.withAlpha(ct.color, 0.35f));
            g.drawString(font, ct.name, x + 20, ry + 3, ct.enabled() ? Theme.TEXT : Theme.FAINT, false);
            Draw.toggle(g, right - 18, ry + 2, ct.enabled());
            addHit(x + 4, ry, w - 8, ROW_H, ct::toggle);
        } else if (st instanceof HintSetting hs) {
            Draw.toggle(g, x + 8, ry + 2, hs.enabled());
            addHit(x + 4, ry, 24, ROW_H, hs::toggle);
            int labelColor = hs.enabled() ? Theme.TEXT : Theme.FAINT;
            g.drawString(font, hs.name, x + 32, ry + 3, labelColor, false);
            int dx = x + 32 + font.width(hs.name) + 8;
            int maxDetail = right - stepperWidth() - 10 - dx;
            if (maxDetail > 30) {
                String d = font.plainSubstrByWidth(hs.detail, maxDetail);
                g.drawString(font, d, dx, ry + 3, Theme.FAINT, false);
            }
            String val = hs.weight() == 1 ? "1 Punkt" : hs.weight() + " Punkte";
            drawStepper(g, right, ry, val, hs::decrease, hs::increase, mx, my);
        } else if (st instanceof IntSetting n) {
            g.drawString(font, n.name, x + 8, ry + 3, Theme.TEXT, false);
            drawStepper(g, right, ry, n.display(), n::decrease, n::increase, mx, my);
        } else if (st instanceof ModeSetting mode) {
            g.drawString(font, mode.name, x + 8, ry + 3, Theme.TEXT, false);
            int sy = ry + ROW_H;
            int bx = x + 8;
            int bw = w - 16;
            Draw.round(g, bx, sy - 1, bw, 13, Theme.CARD_DARK);
            int segW = (bw - 4) / mode.options.size();
            for (int i = 0; i < mode.options.size(); i++) {
                int sx = bx + 2 + i * segW;
                boolean sel = mode.index() == i;
                if (sel) Draw.round(g, sx, sy + 1, segW, 9, Theme.PANEL_BORDER);
                String opt = mode.options.get(i);
                g.drawString(font, opt, sx + (segW - font.width(opt)) / 2, sy + 2, sel ? Theme.TEXT : Theme.MUTED, false);
                final int idx = i;
                addHit(sx, sy - 1, segW, 13, () -> mode.select(idx));
            }
        } else if (st instanceof InfoSetting info) {
            g.drawString(font, info.name, x + 8, ry + 3, Theme.TEXT, false);
            int vw = font.width(info.value);
            int vx = right - vw;
            if (info.swatch != 0) {
                g.fill(vx - 11, ry + 2, vx - 4, ry + 9, info.swatch);
                g.drawString(font, info.value, vx, ry + 3, Theme.MUTED, false);
            } else {
                Draw.pill(g, vx - 8, ry + 1, vw + 8, 11, Theme.CHIP);
                g.drawString(font, info.value, vx - 4, ry + 3, Theme.MUTED, false);
            }
        } else if (st instanceof ActionSetting a) {
            g.drawString(font, a.name, x + 8, ry + 3, Theme.TEXT, false);
            int bw = font.width(a.button) + 12;
            int bx = right - bw;
            boolean hover = mx >= bx && mx < bx + bw && my >= ry && my < ry + 12;
            Draw.card(g, bx, ry, bw, 12, hover ? 0xFF2A1A14 : Theme.CARD_DARK, Theme.ACCENT);
            g.drawString(font, a.button, bx + 6, ry + 2, Theme.ACCENT, false);
            addHit(bx, ry, bw, 12, a.action);
        }
    }

    private void drawStepButton(GuiGraphics g, int x, int y, String label, int mx, int my) {
        boolean hover = mx >= x && mx < x + 11 && my >= y && my < y + 11;
        if (hover) Draw.round(g, x, y, 11, 11, Theme.PANEL_BORDER);
        g.drawString(font, label, x + (11 - font.width(label)) / 2 + 1, y + 2, Theme.TEXT, false);
    }

    // ---------------- Maus ----------------

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            for (Hit h : new ArrayList<>(hits)) {
                if (h.clipped && (event.y() < clipTop || event.y() > clipBottom)) continue;
                if (h.contains(event.x(), event.y())) {
                    h.action.run();
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (detail != null && maxScroll > 0) {
            scroll = Math.max(0, Math.min(maxScroll, scroll - scrollY * 18));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }
}
