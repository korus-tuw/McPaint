package ichttt.mods.mcpaint.client.render.batch.pixel;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * A run of pixels with the same color on one row of the picture. Pixels are added from left to right, so a line is
 * normally a contiguous horizontal run; lines are merged when a pixel joins two of them at once.
 */
public class PixelLine implements Iterable<PixelInfo> {
    private final int y;
    public final List<PixelInfo> pixelInfos = new ArrayList<>();

    public PixelLine(PixelInfo info) {
        pixelInfos.add(info);
        y = info.y;
    }

    public int y() {
        return y;
    }

    public boolean canAdd(PixelInfo info) {
        if (info.y != y) {
            return false;
        }
        for (PixelInfo own : pixelInfos) {
            if (own.isNeighbourX(info)) {
                return true;
            }
        }
        return false;
    }

    public void add(PixelInfo info) {
        pixelInfos.add(info);
    }

    public boolean isNeighbour(PixelLine line) {
        if (this.pixelInfos.size() != line.pixelInfos.size()) {
            return false;
        }
        if (Math.abs(line.y - this.y) != 1) {
            return false;
        }
        // Same row length and adjacent rows: the x positions have to match exactly for the rows to stack into a rectangle.
        for (PixelInfo external : line.pixelInfos) {
            boolean found = false;
            for (PixelInfo own : this.pixelInfos) {
                if (own.x == external.x) {
                    found = true;
                    break;
                }
            }
            if (!found) {
                return false;
            }
        }
        return true;
    }

    public void addAll(PixelLine other) {
        pixelInfos.addAll(other.pixelInfos);
    }

    public int size() {
        return pixelInfos.size();
    }

    @Override
    public Iterator<PixelInfo> iterator() {
        return pixelInfos.iterator();
    }
}
