package ichttt.mods.mcpaint.networking;

import ichttt.mods.mcpaint.MCPaint;
import ichttt.mods.mcpaint.common.Picture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client to server: "put this picture on that face". The picture is never null, clearing goes through
 * {@link ClearPaintPayload}.
 */
public record PaintPayload(BlockPos pos, Direction facing, Picture picture) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PaintPayload> TYPE = new CustomPacketPayload.Type<>(MCPaint.id("paint"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PaintPayload> STREAM_CODEC = StreamCodec.ofMember(PaintPayload::write, PaintPayload::new);

    private PaintPayload(RegistryFriendlyByteBuf buf) {
        this(buf.readBlockPos(), Direction.from3DDataValue(buf.readByte()), Picture.STREAM_CODEC.decode(buf));
    }

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeBlockPos(this.pos);
        buf.writeByte(this.facing.get3DDataValue());
        Picture.STREAM_CODEC.encode(buf, this.picture);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
