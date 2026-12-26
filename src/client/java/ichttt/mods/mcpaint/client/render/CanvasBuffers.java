package ichttt.mods.mcpaint.client.render;

import ichttt.mods.mcpaint.client.render.batch.RenderCache;
import ichttt.mods.mcpaint.client.render.batch.SimpleCallback;
import ichttt.mods.mcpaint.common.Picture;
import ichttt.mods.mcpaint.common.block.CanvasBlockEntity;
import net.minecraft.core.Direction;
import org.jspecify.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

/**
 * The optimized forms of the pictures on the faces of one canvas. Kept in {@link CanvasBlockEntity#clientData}, so the
 * common code never needs client classes for it.
 * <p>
 * Only the render thread touches the map. The optimizer thread does nothing but store its result into the entry.
 */
public final class CanvasBuffers {
    private final Map<Direction, Entry> entries = new EnumMap<>(Direction.class);

    /**
     * The optimization of the picture of one face.
     */
    public static final class Entry extends SimpleCallback {
        public final Picture picture;
        private volatile @Nullable OptimizedPicture optimized;
        private volatile boolean failed;

        private Entry(Picture picture) {
            this.picture = picture;
        }

        /**
         * @return the optimized picture, or null while it is still being built
         */
        public @Nullable OptimizedPicture optimized() {
            return optimized;
        }

        /**
         * @return true if the picture could not be optimized and has to be drawn pixel by pixel
         */
        public boolean failed() {
            return failed;
        }

        @Override
        public void provideFinishedBuffer(OptimizedPicture picture) {
            if (!this.isInvalid()) {
                this.optimized = picture;
            }
        }

        @Override
        public void optimizationFailed() {
            if (!this.isInvalid()) {
                this.failed = true;
            }
        }
    }

    /**
     * @return the entry for the face, requesting the optimization of the picture if it is new or has changed
     */
    public Entry get(Direction facing, Picture picture) {
        Entry entry = entries.get(facing);
        if (entry == null || entry.picture != picture) {
            if (entry != null) {
                entry.invalidate();
            }
            entry = new Entry(picture);
            entries.put(facing, entry);
            RenderCache.getOrRequest(picture, entry);
        } else if (entry.optimized == null) {
            // Another canvas may have had the very same picture optimized in the meantime
            entry.optimized = RenderCache.getIfPresent(picture);
        }
        return entry;
    }

    /**
     * Forgets all faces. Pending results are ignored when they arrive.
     */
    public void clear() {
        for (Entry entry : entries.values()) {
            entry.invalidate();
        }
        entries.clear();
    }

    public static @Nullable CanvasBuffers get(CanvasBlockEntity canvas) {
        return canvas.clientData instanceof CanvasBuffers buffers ? buffers : null;
    }

    public static CanvasBuffers getOrCreate(CanvasBlockEntity canvas) {
        CanvasBuffers buffers = get(canvas);
        if (buffers == null) {
            buffers = new CanvasBuffers();
            canvas.clientData = buffers;
        }
        return buffers;
    }
}
