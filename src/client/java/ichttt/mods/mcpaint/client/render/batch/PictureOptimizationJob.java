package ichttt.mods.mcpaint.client.render.batch;

import ichttt.mods.mcpaint.MCPaint;
import ichttt.mods.mcpaint.client.MCPaintConfig;
import ichttt.mods.mcpaint.client.render.CanvasRenderer;
import ichttt.mods.mcpaint.client.render.OptimizedPicture;
import ichttt.mods.mcpaint.client.render.OptimizedPictureRenderer;
import ichttt.mods.mcpaint.common.Picture;

/**
 * Merges a picture into rectangles on the optimizer thread, first at full resolution and then as mip maps.
 */
public class PictureOptimizationJob implements Runnable {
    private final Picture picture;
    private final IOptimisationCallback callback;
    private final Runnable onFinished;

    /**
     * @param onFinished called when the job is done, whether it succeeded or not
     */
    public PictureOptimizationJob(Picture picture, IOptimisationCallback callback, Runnable onFinished) {
        this.picture = picture;
        this.callback = callback;
        this.onFinished = onFinished;
    }

    @Override
    public void run() {
        try {
            optimize();
        } catch (RuntimeException e) {
            // The callbacks have to hear about the failure, otherwise the picture would never be drawn.
            MCPaint.LOGGER.error("Failed to optimize picture {}", picture, e);
            callback.optimizationFailed();
        } finally {
            onFinished.run();
        }
    }

    private void optimize() {
        if (callback.isInvalid()) {
            return;
        }
        OptimizedPicture cached = RenderCache.getIfPresent(picture);
        if (cached != null) {
            callback.provideFinishedBuffer(cached);
            return;
        }
        int[][] pixels = picture.pixels;
        byte scaleFactor = picture.scaleFactor;
        OptimizedPictureRenderer renderer = PictureCacheBuilder.batch(pixels, scaleFactor, callback, rects -> false, 0, 0);
        if (renderer == null) {
            return;
        }
        int maxMips = MCPaintConfig.enableMipMaps ? getMaxPass(pixels.length) : 0;
        OptimizedPicture optimized = new OptimizedPicture(renderer, maxMips, pixels.length);
        callback.provideFinishedBuffer(optimized);
        for (int level = 1; level <= maxMips; level++) {
            int[][] mipPixels = LossyCompression.mipMap(pixels, level);
            byte mipScaleFactor = (byte) (scaleFactor * (1 << level));
            int maxTotalDiff = MCPaintConfig.maxTotalColorDiffPerMip * level;
            int maxSingleDiff = MCPaintConfig.maxSingleColorDiffPerMip * level;
            final int currentLevel = level;
            renderer = PictureCacheBuilder.batch(mipPixels, mipScaleFactor, callback, rects -> optimized.needDiscard(rects, currentLevel), maxTotalDiff, maxSingleDiff);
            optimized.putMips(renderer, level - 1);
        }
        optimized.complete();
    }

    /**
     * @return how many mip levels are needed so that the smallest one is not larger than what the lowest resolution
     * used at the maximum paint distance needs
     */
    private static int getMaxPass(int resolution) {
        int lowestResolution = CanvasRenderer.getRes((long) MCPaintConfig.maxPaintRenderDistance * MCPaintConfig.maxPaintRenderDistance);
        int mips = 0;
        while (lowestResolution < resolution) {
            lowestResolution *= 2;
            mips++;
        }
        return mips;
    }
}
