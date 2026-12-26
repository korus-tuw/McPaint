package ichttt.mods.mcpaint.networking;

import ichttt.mods.mcpaint.MCPaint;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client to server: the editor was closed without painting. A canvas that never received a picture is turned back
 * into the block it replaced.
 */
public record DrawAbortPayload(BlockPos pos) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<DrawAbortPayload> TYPE = new CustomPacketPayload.Type<>(MCPaint.id("draw_abort"));
    public static final StreamCodec<RegistryFriendlyByteBuf, DrawAbortPayload> STREAM_CODEC = StreamCodec.ofMember(DrawAbortPayload::write, DrawAbortPayload::new);

    private DrawAbortPayload(RegistryFriendlyByteBuf buf) {
        this(buf.readBlockPos());
    }

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeBlockPos(this.pos);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
