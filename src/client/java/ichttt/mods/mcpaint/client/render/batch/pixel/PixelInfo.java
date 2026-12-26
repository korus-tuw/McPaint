package ichttt.mods.mcpaint.client.render.batch.pixel;

/**
 * One picture pixel while the picture is being merged into rectangles.
 * <p>
 * {@link #drawColor} is the color the pixel will finally be drawn with. It starts out as the pixel's own color and may
 * change when {@link PixelRect}s with similar colors are merged.
 */
public class PixelInfo {
    public final int x;
    public final int y;
    public final int color;
    public int drawColor;

    public PixelInfo(int x, int y, int color) {
        this.x = x;
        this.y = y;
        this.color = color;
        this.drawColor = color;
    }

    public boolean isNeighbourX(PixelInfo other) {
        return other.y == this.y && Math.abs(other.x - this.x) == 1;
    }

    @Override
    public int hashCode() {
        int hash = x;
        hash = hash * 31 + y;
        hash = hash * 31 + color;
        return hash;
    }

    @Override
    public boolean equals(Object obj) {
        return obj == this || (obj instanceof PixelInfo other && other.color == this.color && other.x == this.x && other.y == this.y);
    }

    @Override
    public String toString() {
        return "PixelInfo[x=" + x + ",y=" + y + ",color=" + color + ",drawColor=" + drawColor + "]";
    }
}
