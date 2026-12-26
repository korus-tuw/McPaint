package ichttt.mods.mcpaint.client.gui.drawutil;

import ichttt.mods.mcpaint.common.Picture;

/**
 * The drawing tools of the editor.
 */
public enum EnumDrawType {
    PENCIL(true) {
        @Override
        public int draw(int[][] picture, int color, int pixelX, int pixelY, int size) {
            drawInSize(picture, color, pixelX, pixelY, size);
            return color;
        }
    },
    FILL(false) {
        @Override
        public int draw(int[][] picture, int color, int pixelX, int pixelY, int size) {
            if (picture[pixelX][pixelY] == color) {
                return color;
            }
            FillImpl.floodFillImage(picture, pixelX, pixelY, color);
            return color;
        }
    },
    ERASER(true) {
        @Override
        public int draw(int[][] picture, int color, int pixelX, int pixelY, int size) {
            drawInSize(picture, Picture.TRANSPARENT, pixelX, pixelY, size);
            return color;
        }
    },
    PICK_COLOR(false) {
        @Override
        public int draw(int[][] picture, int color, int pixelX, int pixelY, int size) {
            return picture[pixelX][pixelY];
        }
    };

    /**
     * True if the size of the tool can be changed with the {@code <} and {@code >} buttons.
     */
    public final boolean hasSizeRegulator;

    /**
     * Draws with the tool and returns the color to continue drawing with (the tool may pick up a new one).
     */
    public abstract int draw(int[][] picture, int color, int pixelX, int pixelY, int size);

    EnumDrawType(boolean hasSizeRegulator) {
        this.hasSizeRegulator = hasSizeRegulator;
    }

    static void drawInSize(int[][] picture, int color, int pixelX, int pixelY, int size) {
        if (size == 1) {
            picture[pixelX][pixelY] = color;
            return;
        }
        size--;
        int minPixelX = Math.max(0, pixelX - size);
        int maxPixelX = Math.min(picture.length - 1, pixelX + size);
        int minPixelY = Math.max(0, pixelY - size);
        int maxPixelY = Math.min(picture.length - 1, pixelY + size);
        for (int x = 0; x <= maxPixelX - minPixelX; x++) {
            for (int y = 0; y <= maxPixelY - minPixelY; y++) {
                picture[minPixelX + x][minPixelY + y] = color;
            }
        }
    }
}
