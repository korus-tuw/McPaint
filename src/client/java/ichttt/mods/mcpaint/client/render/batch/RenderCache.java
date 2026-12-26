package ichttt.mods.mcpaint.client.render.batch;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import ichttt.mods.mcpaint.MCPaint;
import ichttt.mods.mcpaint.client.MCPaintConfig;
import ichttt.mods.mcpaint.client.render.OptimizedPicture;
import ichttt.mods.mcpaint.common.Picture;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Cache of optimized pictures shared by all canvases and stamps, plus the thread that builds them.
 * <p>
 * Every picture is optimized at most once at a time; everyone asking for it in the meantime gets the same result.
 */
public final class RenderCache {
    private static final Cache<Picture, OptimizedPicture> PICTURE_CACHE = CacheBuilder.newBuilder()
            .concurrencyLevel(2)
            .expireAfterAccess(30L, TimeUnit.SECONDS)
            .build();
    /**
     * Pictures that are being optimized or waiting for it, with the callbacks to notify when they are done.
     */
    private static final ConcurrentMap<Picture, List<IOptimisationCallback>> WAITING = new ConcurrentHashMap<>();
    /**
     * Pictures whose optimization failed; they are always drawn pixel by pixel afterwards.
     */
    private static final Set<Picture> FAILED = Collections.newSetFromMap(new ConcurrentHashMap<>());

    private static final ThreadPoolExecutor OPTIMIZER_POOL = new ThreadPoolExecutor(1, 1, 30L, TimeUnit.SECONDS, new LinkedBlockingQueue<>(), runnable -> {
        Thread thread = new Thread(runnable, "MCPaint PictureOptimizer");
        thread.setDaemon(true);
        return thread;
    });

    static {
        OPTIMIZER_POOL.allowCoreThreadTimeOut(true);
    }

    /**
     * Hands the optimized form of the picture to the callback, either right away or once the optimizer thread is done.
     * Does nothing while picture optimization is disabled.
     */
    public static void getOrRequest(Picture picture, IOptimisationCallback callback) {
        if (!MCPaintConfig.optimizePictures) {
            return;
        }
        OptimizedPicture optimized = getIfPresent(picture);
        if (optimized != null) {
            callback.provideFinishedBuffer(optimized);
            return;
        }
        if (FAILED.contains(picture)) {
            callback.optimizationFailed();
            return;
        }
        AtomicBoolean newlyScheduled = new AtomicBoolean();
        List<IOptimisationCallback> waiting = WAITING.compute(picture, (key, callbacks) -> {
            if (callbacks == null) {
                callbacks = new CopyOnWriteArrayList<>();
                newlyScheduled.set(true);
            }
            if (!callbacks.contains(callback)) {
                callbacks.add(callback);
            }
            return callbacks;
        });
        if (newlyScheduled.get()) {
            // Scheduled only once the waiting list is in the map, so that the job cannot finish before it is there.
            OPTIMIZER_POOL.execute(new PictureOptimizationJob(picture, new GroupCallback(picture, waiting), () -> WAITING.remove(picture, waiting)));
        }
    }

    public static @Nullable OptimizedPicture getIfPresent(Picture picture) {
        return PICTURE_CACHE.getIfPresent(picture);
    }

    private static void cache(Picture picture, OptimizedPicture optimized) {
        if (MCPaintConfig.optimizePictures) {
            PICTURE_CACHE.put(picture, optimized);
        }
    }

    public static void uncache(Picture picture) {
        PICTURE_CACHE.invalidate(picture);
    }

    /**
     * Drops everything, e.g. when the world is unloaded.
     */
    public static void clear() {
        PICTURE_CACHE.invalidateAll();
        PICTURE_CACHE.cleanUp();
        FAILED.clear();
        MCPaint.LOGGER.debug("Cleared the picture cache");
    }

    /**
     * Lets the cache drop entries that have not been used for a while.
     */
    public static void scheduleCleanup() {
        if (MCPaintConfig.optimizePictures) {
            OPTIMIZER_POOL.execute(PICTURE_CACHE::cleanUp);
        }
    }

    public static void onConfigReload() {
        clear();
    }

    /**
     * Speaks for everyone waiting for one picture: cache the result, tell each of them, stop when none needs it anymore.
     */
    private static final class GroupCallback implements IOptimisationCallback {
        private final Picture picture;
        private final List<IOptimisationCallback> waiting;

        private GroupCallback(Picture picture, List<IOptimisationCallback> waiting) {
            this.picture = picture;
            this.waiting = waiting;
        }

        @Override
        public boolean isInvalid() {
            for (IOptimisationCallback callback : waiting) {
                if (!callback.isInvalid()) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public void provideFinishedBuffer(OptimizedPicture optimized) {
            cache(picture, optimized);
            for (IOptimisationCallback callback : waiting) {
                if (!callback.isInvalid()) {
                    callback.provideFinishedBuffer(optimized);
                }
            }
        }

        @Override
        public void optimizationFailed() {
            FAILED.add(picture);
            for (IOptimisationCallback callback : waiting) {
                if (!callback.isInvalid()) {
                    callback.optimizationFailed();
                }
            }
        }
    }

    private RenderCache() {
    }
}
