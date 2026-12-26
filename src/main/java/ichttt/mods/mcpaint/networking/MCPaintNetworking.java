package ichttt.mods.mcpaint.networking;

import ichttt.mods.mcpaint.MCPaint;
import ichttt.mods.mcpaint.common.block.CanvasBlockEntity;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Payload types and the server side receivers. The client receiver for {@link SyncPaintPayload} is registered by the
 * client entrypoint, because it needs client-only classes.
 */
public final class MCPaintNetworking {
    /**
     * Upstream allowed the block reach plus five blocks; kept as is.
     */
    private static final double REACH_TOLERANCE = 5D;

    public static void init() {
        PayloadTypeRegistry.serverboundPlay().register(PaintPayload.TYPE, PaintPayload.STREAM_CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ClearPaintPayload.TYPE, ClearPaintPayload.STREAM_CODEC);
        PayloadTypeRegistry.serverboundPlay().register(DrawAbortPayload.TYPE, DrawAbortPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(SyncPaintPayload.TYPE, SyncPaintPayload.STREAM_CODEC);

        ServerPlayNetworking.registerGlobalReceiver(PaintPayload.TYPE,
                (payload, context) -> context.server().execute(() -> handlePaint(context.player(), payload)));
        ServerPlayNetworking.registerGlobalReceiver(ClearPaintPayload.TYPE,
                (payload, context) -> context.server().execute(() -> handleClear(context.player(), payload)));
        ServerPlayNetworking.registerGlobalReceiver(DrawAbortPayload.TYPE,
                (payload, context) -> context.server().execute(() -> handleAbort(context.player(), payload)));
    }

    private static void handlePaint(ServerPlayer player, PaintPayload payload) {
        BlockPos pos = payload.pos();
        ServerLevel level = checkTarget(player, pos, "paint");
        if (level == null) {
            return;
        }
        if (!(level.getBlockEntity(pos) instanceof CanvasBlockEntity canvas)) {
            MCPaint.LOGGER.warn("Invalid block at pos {} has been selected by player {} - not a canvas", pos, player.getName());
            return;
        }
        if (canvas.isSideBlockedForPaint(payload.facing())) {
            MCPaint.LOGGER.warn("Player {} tried to paint the blocked side {} of the canvas at {}", player.getName(), payload.facing(), pos);
            return;
        }
        canvas.setPaint(payload.facing(), payload.picture());
        sendToWatchers(level, pos, new SyncPaintPayload(pos, payload.facing(), payload.picture()));
    }

    private static void handleClear(ServerPlayer player, ClearPaintPayload payload) {
        BlockPos pos = payload.pos();
        ServerLevel level = checkTarget(player, pos, "clear");
        if (level == null) {
            return;
        }
        if (!(level.getBlockEntity(pos) instanceof CanvasBlockEntity canvas)) {
            MCPaint.LOGGER.warn("Invalid block at pos {} has been selected by player {} - not a canvas", pos, player.getName());
            return;
        }
        canvas.setPaint(payload.facing(), null);
        sendToWatchers(level, pos, new SyncPaintPayload(pos, payload.facing(), null));
    }

    private static void handleAbort(ServerPlayer player, DrawAbortPayload payload) {
        BlockPos pos = payload.pos();
        ServerLevel level = checkTarget(player, pos, "reset");
        if (level == null) {
            return;
        }
        if (!(level.getBlockEntity(pos) instanceof CanvasBlockEntity canvas)) {
            return;
        }
        if (!canvas.hasAnyPaint() && canvas.getContainedState() != null) {
            level.setBlockAndUpdate(pos, canvas.getContainedState());
        }
    }

    /**
     * Rejects positions in unloaded chunks (kicking the player, as upstream does) or far outside the player's reach.
     *
     * @return the player's level if the position may be edited, otherwise null
     */
    private static @Nullable ServerLevel checkTarget(ServerPlayer player, BlockPos pos, String action) {
        Level level = player.level();
        if (!level.hasChunkAt(pos)) {
            MCPaint.LOGGER.warn("Player {} is trying to {} a block in an unloaded chunk at {}", player.getName(), action, pos);
            player.connection.disconnect(Component.literal("Trying to write to unloaded block"));
            return null;
        }
        double maxDistance = Math.round(player.blockInteractionRange()) + REACH_TOLERANCE;
        if (Math.sqrt(player.distanceToSqr(pos.getX(), pos.getY(), pos.getZ())) > maxDistance) {
            MCPaint.LOGGER.warn("Player {} is trying to {} a block out of reach at {}", player.getName(), action, pos);
            return null;
        }
        return (ServerLevel) level;
    }

    private static void sendToWatchers(ServerLevel level, BlockPos pos, SyncPaintPayload payload) {
        for (ServerPlayer watcher : level.getChunkSource().chunkMap.getPlayers(level.getChunkAt(pos).getPos(), false)) {
            ServerPlayNetworking.send(watcher, payload);
        }
    }

    private MCPaintNetworking() {
    }
}
