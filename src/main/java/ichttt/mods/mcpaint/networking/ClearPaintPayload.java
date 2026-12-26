package ichttt.mods.mcpaint.networking;

import ichttt.mods.mcpaint.MCPaint;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client to server: "remove the picture from that face".
 */
public record ClearPaintPayload(BlockPos pos, Direction facing) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ClearPaintPayload> TYPE = new CustomPacketPayload.Type<>(MCPaint.id("clear_paint"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ClearPaintPayload> STREAM_CODEC = StreamCodec.ofMember(ClearPaintPayload::write, ClearPaintPayload::new);

    private ClearPaintPayload(RegistryFriendlyByteBuf buf) {
        this(buf.readBlockPos(), Direction.from3DDataValue(buf.readByte()));
    }

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeBlockPos(this.pos);
        buf.writeByte(this.facing.get3DDataValue());
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
