package ichttt.mods.mcpaint.client.gui.drawutil;

/**
 * The colors offered by the palette of the editor, in the order they are shown in.
 */
public enum EnumPaintColor {
    BLACK(0xFF000000),
    WHITE(0xFFFFFFFF),
    GRAY(0xFF404040),
    RED(0xFFFF0000),
    ORANGE(0xFFFF6A00),
    YELLOW(0xFFFFFF00),
    LIME(0xFFB6FF00),
    GREEN(0xFF00FF00),
    LIGHT_BLUE(0xFF0094FF),
    DARK_BLUE(0xFF0026FF),
    PURPLE(0xFFB200FF),
    PINK(0xFFFF00DC);

    public static final EnumPaintColor[] VALUES = values();

    /**
     * The color as ARGB.
     */
    public final int argb;

    EnumPaintColor(int argb) {
        this.argb = argb;
    }
}
