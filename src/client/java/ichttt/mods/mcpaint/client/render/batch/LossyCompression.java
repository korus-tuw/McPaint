package ichttt.mods.mcpaint.client.render.batch;

import ichttt.mods.mcpaint.MCPaint;
import ichttt.mods.mcpaint.client.render.batch.pixel.PixelInfo;
import ichttt.mods.mcpaint.client.render.batch.pixel.PixelLine;
import ichttt.mods.mcpaint.client.render.batch.pixel.PixelRect;

import java.util.ArrayList;
import java.util.List;

/**
 * Reduces the number of rectangles a picture needs by averaging pixels (mip maps) and merging rectangles of similar colors.
 */
public final class LossyCompression {

    /**
     * Shrinks a picture by averaging every {@code 2^level × 2^level} block of pixels into one pixel.
     *
     * @param level how often the picture is halved; reduced automatically if the picture size is not divisible
     * @throws IllegalArgumentException if the picture is not square or too small
     */
    public static int[][] mipMap(int[][] original, int level) {
        if (level > 4 || level < 0) {
            throw new IllegalArgumentException("Level " + level);
        }
        int wanted = level;
        while (original.length % (1 << level) != 0) {
            level--;
            if (level < 0) {
                throw new IllegalArgumentException("Weird size " + original.length);
            }
        }
        if (level != wanted) {
            MCPaint.LOGGER.debug("Wanted mip level {} but only {} is possible", wanted, level);
        }
        if (original[0].length != original.length) {
            throw new IllegalArgumentException("DiffLen " + original.length + "/" + original[0].length);
        }
        int increment = 1 << level;
        float incSq = (float) increment * increment;
        int size = original.length / increment;
        int[][] newPicture = new int[size][size];
        for (int x = 0; x < original.length; x += increment) {
            for (int y = 0; y < original.length; y += increment) {
                int r = 0;
                int g = 0;
                int b = 0;
                int a = 0;
                for (int subX = x; subX < x + increment; subX++) {
                    for (int subY = y; subY < y + increment; subY++) {
                        int color = original[subX][subY];
                        a += color >>> 24;
                        r += color >> 16 & 255;
                        g += color >> 8 & 255;
                        b += color & 255;
                    }
                }
                r = Math.round(r / incSq);
                g = Math.round(g / incSq);
                b = Math.round(b / incSq);
                a = Math.round(a / incSq);
                newPicture[x / increment][y / increment] = a << 24 | r << 16 | g << 8 | b;
            }
        }
        return newPicture;
    }

    /**
     * Merges rectangles whose colors differ at most by the given amounts, if they can be stacked onto each other.
     * The merged pixels are then drawn in the color of the rectangle they were merged into.
     *
     * @param maxTotalVar the maximum sum of all four channel differences
     * @param maxSingleVar the maximum difference of a single channel
     */
    public static List<PixelRect> colorCompress(int maxTotalVar, int maxSingleVar, List<PixelRect> allRects) {
        if (maxSingleVar <= 0 || maxTotalVar <= 0) {
            return allRects;
        }
        List<PixelRect> kept = new ArrayList<>();
        for (PixelRect rect : allRects) {
            PixelRect best = null;
            int bestDiff = Integer.MAX_VALUE;
            for (PixelRect candidate : kept) {
                if (!canAddAll(candidate, rect) || !candidate.couldAdjust(rect, maxSingleVar, maxTotalVar)) {
                    continue;
                }
                int diff = candidate.totalDiffTo(rect);
                if (diff < bestDiff) {
                    bestDiff = diff;
                    best = candidate;
                }
            }
            if (best != null) {
                for (PixelLine line : rect) {
                    for (PixelInfo info : line) {
                        info.drawColor = best.color;
                    }
                    if (!best.addLine(line)) {
                        throw new IllegalStateException("You said we could be together :(");
                    }
                }
            } else {
                kept.add(rect);
            }
        }
        MCPaint.LOGGER.debug("Reduced {} rectangles to {} rectangles", allRects.size(), kept.size());
        return kept;
    }

    private static boolean canAddAll(PixelRect target, PixelRect other) {
        for (PixelLine line : other) {
            if (!target.canAdd(line)) {
                return false;
            }
        }
        return true;
    }

    private LossyCompression() {
    }
}
