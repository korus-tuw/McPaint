package ichttt.mods.mcpaint.client;

import ichttt.mods.mcpaint.MCPaint;
import ichttt.mods.mcpaint.client.render.CanvasBlockStateModel;
import ichttt.mods.mcpaint.client.render.CanvasBlockTints;
import ichttt.mods.mcpaint.client.render.CanvasRenderer;
import ichttt.mods.mcpaint.client.render.StampItemModel;
import ichttt.mods.mcpaint.client.render.batch.RenderCache;
import ichttt.mods.mcpaint.common.RegistryObjects;
import ichttt.mods.mcpaint.common.block.CanvasBlockEntity;
import ichttt.mods.mcpaint.networking.SyncPaintPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelModifier;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.minecraft.client.multiplayer.ClientLevel;

public class MCPaintClient implements ClientModInitializer {
    /**
     * Every 60 seconds the picture cache drops what has not been used for a while.
     */
    private static final int CLEANUP_INTERVAL_TICKS = 20 * 60;
    private int ticksUntilCleanup = CLEANUP_INTERVAL_TICKS;

    @Override
    @SuppressWarnings("deprecation")
    public void onInitializeClient() {
        MCPaintConfig.load();
        MCPaint.CLIENT = new ClientHooks();

        ModelLoadingPlugin.register(plugin -> {
            plugin.modifyBlockModelAfterBake().register(ModelModifier.WRAP_PHASE, CanvasBlockStateModel::modify);
            plugin.modifyItemModelAfterBake().register(ModelModifier.WRAP_PHASE, StampItemModel::modify);
        });
        BlockColorRegistry.register(new CanvasBlockTints(), RegistryObjects.CANVAS_BLOCK);
        BlockEntityRendererRegistry.register(RegistryObjects.CANVAS_BE, CanvasRenderer::new);

        ClientPlayNetworking.registerGlobalReceiver(SyncPaintPayload.TYPE, (payload, context) -> context.client().execute(() -> {
            ClientLevel level = context.client().level;
            if (level != null && level.getBlockEntity(payload.pos()) instanceof CanvasBlockEntity canvas) {
                canvas.setPaint(payload.facing(), payload.picture());
            }
        }));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> RenderCache.clear());
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (--this.ticksUntilCleanup <= 0) {
                this.ticksUntilCleanup = CLEANUP_INTERVAL_TICKS;
                RenderCache.scheduleCleanup();
            }
        });
        MCPaint.LOGGER.info("Mc Paint client initialized");
    }
}
