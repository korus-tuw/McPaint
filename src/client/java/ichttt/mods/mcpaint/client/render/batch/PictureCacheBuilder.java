package ichttt.mods.mcpaint.client.render.batch;

import ichttt.mods.mcpaint.MCPaint;
import ichttt.mods.mcpaint.client.render.OptimizedPictureData;
import ichttt.mods.mcpaint.client.render.OptimizedPictureRenderer;
import ichttt.mods.mcpaint.client.render.batch.pixel.PixelInfo;
import ichttt.mods.mcpaint.client.render.batch.pixel.PixelLine;
import ichttt.mods.mcpaint.client.render.batch.pixel.PixelRect;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;

/**
 * Merges the pixels of a picture into as few rectangles as possible. Runs on the optimizer thread.
 */
public final class PictureCacheBuilder {

    /**
     * @param picture       the pixels of the picture, indexed {@code [x][y]}
     * @param scaleFactor   the scale factor the picture will be drawn with
     * @param shouldDiscard gets the number of resulting rectangles; if it returns true, null is returned
     * @param maxTotalVar   see {@link LossyCompression#colorCompress}
     * @param maxSingleVar  see {@link LossyCompression#colorCompress}
     * @return the merged picture, or null if it was discarded, the callback is invalid or the merge failed
     */
    public static @Nullable OptimizedPictureRenderer batch(
            int[][] picture, byte scaleFactor, IOptimisationCallback callback, IntPredicate shouldDiscard, int maxTotalVar, int maxSingleVar
    ) {
        Map<Integer, List<PixelInfo>> colorMap = new HashMap<>();
        // Divide the picture into colors, leaving out transparent pixels right away
        int pixelsToDraw = 0;
        for (int x = 0; x < picture.length; x++) {
            int[] column = picture[x];
            for (int y = 0; y < column.length; y++) {
                int color = column[y];
                if (color >>> 24 <= 2) {
                    continue;
                }
                pixelsToDraw++;
                colorMap.computeIfAbsent(color, key -> new ArrayList<>()).add(new PixelInfo(x, y, color));
            }
        }
        if (callback.isInvalid()) {
            return null;
        }

        List<PixelRect> allRects = new ArrayList<>();
        for (List<PixelInfo> pixels : colorMap.values()) {
            // Join the pixels into horizontal runs
            List<PixelLine> lines = new ArrayList<>();
            for (PixelInfo pixel : pixels) {
                PixelLine target = null;
                Iterator<PixelLine> iterator = lines.iterator();
                while (iterator.hasNext()) {
                    PixelLine line = iterator.next();
                    if (!line.canAdd(pixel)) {
                        continue;
                    }
                    if (target == null) {
                        target = line;
                    } else {
                        target.addAll(line);
                        iterator.remove();
                    }
                }
                if (target == null) {
                    lines.add(new PixelLine(pixel));
                } else {
                    target.add(pixel);
                }
            }
            if (callback.isInvalid()) {
                return null;
            }

            // Stack identical runs of neighboring rows into rectangles
            List<PixelRect> rects = new ArrayList<>();
            for (PixelLine line : lines) {
                boolean added = false;
                for (PixelRect rect : rects) {
                    if (rect.addLine(line)) {
                        added = true;
                        break;
                    }
                }
                if (!added) {
                    rects.add(new PixelRect(line));
                }
            }
            allRects.addAll(rects);
        }
        if (callback.isInvalid()) {
            return null;
        }

        int allPixels = 0;
        for (PixelRect rect : allRects) {
            for (PixelLine line : rect) {
                allPixels += line.size();
            }
        }
        if (pixelsToDraw != allPixels) {
            MCPaint.LOGGER.warn("Lost or duplicated information while optimizing a picture: {} pixels in array, {} in rectangles", pixelsToDraw, allPixels);
            callback.optimizationFailed();
            return null;
        }
        MCPaint.LOGGER.debug("Merged {} pixels in picture to {} rectangles", pixelsToDraw, allRects.size());
        allRects = LossyCompression.colorCompress(maxTotalVar, maxSingleVar, allRects);
        if (shouldDiscard.test(allRects.size())) {
            return null;
        }

        OptimizedPictureData[] data = new OptimizedPictureData[allRects.size()];
        for (int i = 0; i < data.length; i++) {
            PixelRect rect = allRects.get(i);
            int left = Integer.MAX_VALUE;
            int top = Integer.MAX_VALUE;
            int right = Integer.MIN_VALUE;
            int bottom = Integer.MIN_VALUE;
            for (PixelLine line : rect) {
                for (PixelInfo info : line) {
                    left = Math.min(left, info.x);
                    right = Math.max(right, info.x);
                    top = Math.min(top, info.y);
                    bottom = Math.max(bottom, info.y);
                }
            }
            int color = rect.drawColor();
            float x0 = left * scaleFactor / 128F;
            float x1 = (right + 1) * scaleFactor / 128F;
            float y1 = 1F - top * scaleFactor / 128F;
            float y0 = 1F - (bottom + 1) * scaleFactor / 128F;
            data[i] = new OptimizedPictureData(color, x0, y0, x1, y1);
        }
        return new OptimizedPictureRenderer(data);
    }

    private PictureCacheBuilder() {
    }
}
