package ichttt.mods.mcpaint.client.render;

import ichttt.mods.mcpaint.MCPaint;
import ichttt.mods.mcpaint.client.MCPaintConfig;
import org.jspecify.annotations.Nullable;

import java.util.concurrent.atomic.AtomicReferenceArray;

/**
 * An optimized picture together with its mip maps (smaller, more aggressively merged versions for greater distances).
 * <p>
 * The base level is published first. The mip levels are added one after another by the optimizer thread while the
 * render thread may already be reading; unpublished levels fall back to the full size.
 */
public class OptimizedPicture {
    /**
     * Index {@code i} holds mip level {@code i + 1}, i.e. the picture halved {@code i + 1} times.
     */
    private final AtomicReferenceArray<OptimizedPictureRenderer> mips;
    private final OptimizedPictureRenderer fullSize;
    /**
     * Side length of the picture in pixels at full resolution.
     */
    private final int maxSize;
    /**
     * Rectangle counts per mip level while building. Only used by the optimizer thread; null once complete.
     */
    private @Nullable int[] sizes;

    public OptimizedPicture(OptimizedPictureRenderer fullSize, int maxMips, int maxSize) {
        this.fullSize = fullSize;
        this.maxSize = maxSize;
        this.mips = new AtomicReferenceArray<>(maxMips);
        this.sizes = new int[maxMips];
    }

    /**
     * @param resolution the side length the picture should have at most, in picture pixels
     * @return the smallest available mip level for that resolution; never bigger than requested
     */
    public OptimizedPictureRenderer get(int resolution) {
        if (resolution >= maxSize) {
            return fullSize;
        }
        // Both are powers of two, so this is log2(maxSize / resolution) - 1, the index of the fitting level.
        int index = Integer.numberOfTrailingZeros(maxSize / resolution) - 1;
        index = Math.min(index, mips.length() - 1);
        for (; index >= 0; index--) {
            OptimizedPictureRenderer renderer = mips.get(index);
            if (renderer != null) {
                return renderer;
            }
        }
        return fullSize;
    }

    /**
     * Stores a mip level. Only called by the optimizer thread.
     *
     * @param index the index to store the level at
     * @param renderer the level, or null if it was discarded (the previous level is used instead then)
     */
    public void putMips(@Nullable OptimizedPictureRenderer renderer, int index) {
        if (mips.get(index) != null) {
            throw new IllegalStateException("Mip at index " + index + " already present");
        }
        int[] rectCounts = this.sizes;
        if (rectCounts == null) {
            throw new IllegalStateException("Already complete!");
        }
        if (renderer == null) {
            mips.set(index, index == 0 ? fullSize : mips.get(index - 1));
            rectCounts[index] = getRects(index - 1);
        } else {
            mips.set(index, renderer);
            rectCounts[index] = renderer.getInstructionCount();
        }
    }

    private int getRects(int index) {
        if (index == -1) {
            return fullSize.getInstructionCount();
        }
        int rects = sizes[index];
        if (rects == 0) {
            throw new IllegalStateException("Index " + index + " does not have mip info");
        }
        return rects;
    }

    /**
     * Marks the picture as complete; missing levels fall back to the full size. Only called by the optimizer thread.
     */
    public void complete() {
        sizes = null;
        for (int i = 0; i < mips.length(); i++) {
            if (mips.get(i) == null) {
                mips.set(i, fullSize);
            }
        }
    }

    /**
     * Only called by the optimizer thread.
     *
     * @param rects number of rectangles of the level that was just built
     * @param level the mip level that was just built, starting at 1
     * @return true if the level is not worth its memory compared to the level below it
     */
    public boolean needDiscard(int rects, int level) {
        boolean discard = !MCPaintConfig.enableMipMaps || rects / (float) getRects(level - 2) > MCPaintConfig.maxMipSize;
        if (discard) {
            MCPaint.LOGGER.debug("Discarding mip level {}, with {} rects", level, rects);
        }
        return discard;
    }
}
