package ichttt.mods.mcpaint.client.render.batch;

import ichttt.mods.mcpaint.client.render.OptimizedPicture;

/**
 * Receives the result of a {@link PictureOptimizationJob}. The methods are called on the optimizer thread.
 */
public interface IOptimisationCallback {
    /**
     * @return true if the result is not needed anymore and the job should stop
     */
    boolean isInvalid();

    void provideFinishedBuffer(OptimizedPicture picture);

    /**
     * Called when the picture could not be optimized and has to be drawn the slow way.
     */
    default void optimizationFailed() {
    }
}
