package ichttt.mods.mcpaint.client.render.batch.pixel;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * A block of {@link PixelLine}s with the same color that stack into one rectangle: every line has the same length and
 * x positions and lies directly below the previous one. It can be drawn as a single quad.
 */
public class PixelRect implements Iterable<PixelLine> {
    private final List<PixelLine> lines = new ArrayList<>();
    public final int color;

    public PixelRect(PixelLine first) {
        lines.add(first);
        this.color = first.pixelInfos.get(0).color;
    }

    /**
     * @return the color all pixels of this rectangle are drawn with; this is the rectangle's own color, which merged
     * pixels have adopted as well
     */
    public int drawColor() {
        return lines.get(0).pixelInfos.get(0).drawColor;
    }

    public boolean canAdd(PixelLine line) {
        for (PixelLine own : lines) {
            if (own.isNeighbour(line)) {
                return true;
            }
        }
        return false;
    }

    public boolean addLine(PixelLine line) {
        if (canAdd(line)) {
            lines.add(line);
            return true;
        }
        return false;
    }

    /**
     * @return all pixels of all lines
     */
    public List<PixelInfo> getMergedPixels() {
        List<PixelInfo> list = new ArrayList<>();
        for (PixelLine line : lines) {
            list.addAll(line.pixelInfos);
        }
        return list;
    }

    /**
     * @return true if every line of the other rect could be added to this one and their colors differ at most by the given amounts
     */
    public boolean couldAdjust(PixelRect other, int maxSingleDiff, int maxTotalDiff) {
        int aDiff = Math.abs((this.color >>> 24) - (other.color >>> 24));
        int rDiff = Math.abs((this.color >> 16 & 255) - (other.color >> 16 & 255));
        int gDiff = Math.abs((this.color >> 8 & 255) - (other.color >> 8 & 255));
        int bDiff = Math.abs((this.color & 255) - (other.color & 255));
        if (aDiff + rDiff + gDiff + bDiff > maxTotalDiff) {
            return false;
        }
        return aDiff <= maxSingleDiff && rDiff <= maxSingleDiff && gDiff <= maxSingleDiff && bDiff <= maxSingleDiff;
    }

    /**
     * @return the sum of the differences of all four color channels
     */
    public int totalDiffTo(PixelRect other) {
        return Math.abs((this.color >>> 24) - (other.color >>> 24))
                + Math.abs((this.color >> 16 & 255) - (other.color >> 16 & 255))
                + Math.abs((this.color >> 8 & 255) - (other.color >> 8 & 255))
                + Math.abs((this.color & 255) - (other.color & 255));
    }

    @Override
    public Iterator<PixelLine> iterator() {
        return lines.iterator();
    }
}
