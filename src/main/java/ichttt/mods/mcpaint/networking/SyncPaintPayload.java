package ichttt.mods.mcpaint.networking;

import ichttt.mods.mcpaint.MCPaint;
import ichttt.mods.mcpaint.common.Picture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.jspecify.annotations.Nullable;

/**
 * Server to every player watching the chunk: the picture of one face changed. A null picture means the face was cleared.
 * <p>
 * Only the changed face is sent, instead of the full block entity tag, to keep the packet small.
 */
public record SyncPaintPayload(BlockPos pos, Direction facing, @Nullable Picture picture) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SyncPaintPayload> TYPE = new CustomPacketPayload.Type<>(MCPaint.id("sync_paint"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SyncPaintPayload> STREAM_CODEC = StreamCodec.ofMember(SyncPaintPayload::write, SyncPaintPayload::new);

    private SyncPaintPayload(RegistryFriendlyByteBuf buf) {
        this(buf.readBlockPos(), Direction.from3DDataValue(buf.readByte()), buf.readBoolean() ? Picture.STREAM_CODEC.decode(buf) : null);
    }

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeBlockPos(this.pos);
        buf.writeByte(this.facing.get3DDataValue());
        buf.writeBoolean(this.picture != null);
        if (this.picture != null) {
            Picture.STREAM_CODEC.encode(buf, this.picture);
        }
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
