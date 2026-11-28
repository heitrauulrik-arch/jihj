package dev.obsidian.client.render;

/** Farben des Obsidian-Designs (ARGB, Alpha muss gesetzt sein). */
public final class Theme {
    public static final int OVERLAY = 0xB80C0616;
    public static final int PANEL = 0xF70D0B14;
    public static final int PANEL_BORDER = 0xFF2A2238;
    public static final int CARD = 0xFF15111F;
    public static final int CARD_DARK = 0xFF0D0B14;
    public static final int CHIP = 0xFF221A31;
    public static final int TRACK_OFF = 0xFF352B47;
    public static final int DASHED = 0xFF352B47;
    public static final int TEXT = 0xFFF2ECFA;
    public static final int MUTED = 0xFFA69CB8;
    public static final int FAINT = 0xFF9186A6;
    public static final int KNOB = 0xFFFFF8F2;

    /** Glut-Orange: Hauptakzent. */
    public static final int ACCENT = 0xFFFF7A3D;
    /** Crying-Obsidian-Magenta: Zweitfarbe. */
    public static final int ACCENT_2 = 0xFFC23CF0;
    /** Text auf Akzentflaechen. */
    public static final int ON_ACCENT = 0xFF1A0D06;

    /** Feste Signalfarben. */
    public static final int ESP_ORANGE = 0xFFFF8A1F;
    public static final int CHUNK_CYAN = 0xFF2EE6D6;

    private Theme() {}

    public static int withAlpha(int color, float alpha) {
        int a = Math.max(0, Math.min(255, Math.round(alpha * 255)));
        return (a << 24) | (color & 0x00FFFFFF);
    }

    public static int lerp(int c1, int c2, float t) {
        int a = (int) (((c1 >>> 24) & 255) + (((c2 >>> 24) & 255) - ((c1 >>> 24) & 255)) * t);
        int r = (int) (((c1 >> 16) & 255) + (((c2 >> 16) & 255) - ((c1 >> 16) & 255)) * t);
        int g = (int) (((c1 >> 8) & 255) + (((c2 >> 8) & 255) - ((c1 >> 8) & 255)) * t);
        int b = (int) ((c1 & 255) + ((c2 & 255) - (c1 & 255)) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
