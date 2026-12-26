package ichttt.mods.mcpaint.client.render.batch;

/**
 * An {@link IOptimisationCallback} that can be invalidated from any thread.
 */
public abstract class SimpleCallback implements IOptimisationCallback {
    private volatile boolean invalid;

    public void invalidate() {
        this.invalid = true;
    }

    @Override
    public boolean isInvalid() {
        return invalid;
    }
}
