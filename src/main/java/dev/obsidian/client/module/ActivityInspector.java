package dev.obsidian.client.module;

import dev.obsidian.client.render.Draw;
import dev.obsidian.client.render.Notifications;
import dev.obsidian.client.render.Theme;
import dev.obsidian.client.setting.BoolSetting;
import dev.obsidian.client.setting.IntSetting;
import dev.obsidian.client.setting.ModeSetting;
import dev.obsidian.client.setting.Section;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Zeigt in einer Liste, was andere Spieler gerade machen.
 * Hinweis: Die Anzeigen sind ein erster Vorschlag und werden noch angepasst.
 */
public class ActivityInspector extends Module {
    private final ModeSetting target = new ModeSetting("Ziel", 0, "Alle Spieler", "Nächster");
    private final BoolSetting heldItem = new BoolSetting("Gehaltenes Item", true);
    private final BoolSetting armor = new BoolSetting("Rüstung", true);
    private final BoolSetting coords = new BoolSetting("Koordinaten", false);
    private final BoolSetting look = new BoolSetting("Blickrichtung", false);
    private final BoolSetting lastActive = new BoolSetting("Zuletzt aktiv", true);
    private final IntSetting opacity = new IntSetting("Deckkraft", 80, 20, 100, 10, "%", "%");
    private final ModeSetting hudPos = new ModeSetting("HUD-Position", 0, "Oben links", "Oben rechts");

    private record Track(Vec3 pos, float yaw, long lastChange) {}
    private final Map<UUID, Track> tracks = new HashMap<>();
    private long now = 0;

    public ActivityInspector() {
        super("Activity Inspector", "Zeigt dir, was andere Spieler gerade machen.", Icon.EYE, true);
        sections.add(new Section("Anzeigen", heldItem, armor, coords, look, lastActive));
        sections.add(new Section("Ziel", target));
        sections.add(new Section("Darstellung", opacity, hudPos));
    }

    @Override
    public void onTick(Minecraft mc) {
        now++;
        if (mc.level == null) return;
        for (AbstractClientPlayer p : mc.level.players()) {
            if (p == mc.player) continue;
            Track old = tracks.get(p.getUUID());
            Vec3 pos = p.position();
            float yaw = p.getYRot();
            boolean moved = old == null || old.pos.distanceToSqr(pos) > 0.0004 || Math.abs(old.yaw - yaw) > 0.5f
                    || p.swinging;
            tracks.put(p.getUUID(), new Track(pos, yaw, moved ? now : old.lastChange));
        }
    }

    @Override
    public void onHud(Minecraft mc, GuiGraphics g, DeltaTracker delta) {
        if (mc.level == null || mc.player == null) return;
        List<AbstractClientPlayer> players = new ArrayList<>();
        for (AbstractClientPlayer p : mc.level.players()) {
            if (p != mc.player) players.add(p);
        }
        if (players.isEmpty()) return;
        players.sort(Comparator.comparingDouble(p -> p.distanceToSqr(mc.player)));
        if (target.index() == 1) players = players.subList(0, 1);

        Font font = mc.font;
        float alpha = opacity.get() / 100f;
        List<List<String>> blocks = new ArrayList<>();
        int w = 0;
        for (AbstractClientPlayer p : players) {
            List<String> lines = new ArrayList<>();
            lines.add(p.getName().getString() + "  " + Math.round(Math.sqrt(p.distanceToSqr(mc.player))) + " m");
            if (heldItem.get()) {
                ItemStack held = p.getMainHandItem();
                lines.add("Hält: " + (held.isEmpty() ? "nichts" : held.getHoverName().getString()));
            }
            if (armor.get()) lines.add("Rüstung: " + armorPieces(p) + "/4 Teile");
            if (coords.get()) lines.add("XYZ: " + p.getBlockX() + " " + p.getBlockY() + " " + p.getBlockZ());
            if (look.get()) lines.add("Schaut: " + directionName(Direction.fromYRot(p.getYRot())));
            if (lastActive.get()) lines.add("Aktiv: " + activeText(p.getUUID()));
            for (String l : lines) w = Math.max(w, font.width(l));
            blocks.add(lines);
        }

        int lineH = 10;
        int h = 22;
        for (List<String> b : blocks) h += b.size() * lineH + 6;
        w += 16;
        boolean right = hudPos.index() == 1;
        int x = right ? g.guiWidth() - w - 8 : 8;
        int y = 8;
        if (right) y += Notifications.occupiedHeight();

        Draw.card(g, x, y, w, h, Theme.withAlpha(Theme.CARD_DARK, alpha), Theme.withAlpha(Theme.PANEL_BORDER, alpha));
        Draw.hGradient(g, x + 1, y, w - 2, 1, Theme.ACCENT, Theme.ACCENT_2);
        g.drawString(font, "ACTIVITY INSPECTOR", x + 8, y + 7, Theme.ACCENT, false);
        int cy = y + 22;
        for (List<String> b : blocks) {
            for (int i = 0; i < b.size(); i++) {
                g.drawString(font, b.get(i), x + 8, cy, i == 0 ? Theme.TEXT : Theme.MUTED, false);
                cy += lineH;
            }
            cy += 6;
        }
    }

    private static int armorPieces(AbstractClientPlayer p) {
        int n = 0;
        for (EquipmentSlot slot : new EquipmentSlot[] { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET }) {
            if (!p.getItemBySlot(slot).isEmpty()) n++;
        }
        return n;
    }

    private String activeText(UUID id) {
        Track t = tracks.get(id);
        if (t == null) return "gerade";
        long secs = (now - t.lastChange) / 20;
        if (secs < 2) return "gerade";
        if (secs < 60) return "vor " + secs + " s";
        return "vor " + (secs / 60) + " min";
    }

    private static String directionName(Direction d) {
        return switch (d) {
            case NORTH -> "Norden";
            case SOUTH -> "Süden";
            case EAST -> "Osten";
            case WEST -> "Westen";
            default -> d.getName();
        };
    }
}
