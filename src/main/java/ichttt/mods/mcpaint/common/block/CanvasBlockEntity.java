package ichttt.mods.mcpaint.common.block;

import ichttt.mods.mcpaint.MCPaint;
import ichttt.mods.mcpaint.common.Picture;
import ichttt.mods.mcpaint.common.RegistryObjects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * A block that was painted over. It remembers which block state it stands in for and holds one {@link Picture} per face.
 * <p>
 * Block state and picture tags are built as plain {@link CompoundTag}s and then stored through {@code CompoundTag.CODEC},
 * because the {@link ValueOutput}/{@link ValueInput} API has no direct support for byte and int arrays.
 */
public class CanvasBlockEntity extends BlockEntity {
    private static final String BLOCK_STATE_TAG = "blockState";
    private static final String FACES_TAG = "faces";
    private static final String BLOCKED_TAG = "blocked";

    private final Map<Direction, Picture> faces = new EnumMap<>(Direction.class);
    private final Set<Direction> disallowedFaces = EnumSet.noneOf(Direction.class);
    private @Nullable BlockState containedState;

    /**
     * Opaque storage for client-only render data (the optimized picture buffers). Common code never looks inside.
     */
    public @Nullable Object clientData;

    public CanvasBlockEntity(BlockPos pos, BlockState state) {
        super(RegistryObjects.CANVAS_BE, pos, state);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        if (this.containedState != null) {
            output.store(BLOCK_STATE_TAG, BlockState.CODEC, this.containedState);
        }
        if (!this.faces.isEmpty()) {
            CompoundTag facesTag = new CompoundTag();
            this.faces.forEach((facing, picture) -> facesTag.put(facing.getName(), picture.toTag()));
            output.store(FACES_TAG, CompoundTag.CODEC, facesTag);
        }
        if (!this.disallowedFaces.isEmpty()) {
            CompoundTag blockedTag = new CompoundTag();
            for (Direction facing : Direction.values()) {
                blockedTag.putBoolean(facing.getName(), this.disallowedFaces.contains(facing));
            }
            output.store(BLOCKED_TAG, CompoundTag.CODEC, blockedTag);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        this.containedState = input.read(BLOCK_STATE_TAG, BlockState.CODEC).orElse(null);
        this.faces.clear();
        input.read(FACES_TAG, CompoundTag.CODEC).ifPresent(facesTag -> {
            for (String key : facesTag.keySet()) {
                Direction facing = Direction.byName(key);
                if (facing == null) {
                    continue;
                }
                Picture picture = facesTag.getCompound(key).map(Picture::fromTag).orElse(null);
                if (picture != null) {
                    this.faces.put(facing, picture);
                }
            }
        });
        this.disallowedFaces.clear();
        input.read(BLOCKED_TAG, CompoundTag.CODEC).ifPresent(blockedTag -> {
            for (String key : blockedTag.keySet()) {
                Direction facing = Direction.byName(key);
                if (facing != null && blockedTag.getBooleanOr(key, false)) {
                    this.disallowedFaces.add(facing);
                }
            }
        });
        // On a first load (chunk data) the level is not attached yet and there is nothing cached to drop.
        if (this.level != null && this.level.isClientSide() && MCPaint.CLIENT != null) {
            MCPaint.CLIENT.onDataReloaded(this);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveWithoutMetadata(registries);
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /**
     * Fills in the block being replaced. The block state must not have changed since then.
     */
    public void setInitialData(BlockState state, Set<Direction> blockedFaces) {
        this.containedState = state;
        this.disallowedFaces.clear();
        this.disallowedFaces.addAll(blockedFaces);
        this.setChanged();
    }

    public @Nullable BlockState getContainedState() {
        return this.containedState;
    }

    public @Nullable Picture getPaint(Direction facing) {
        return this.faces.get(facing);
    }

    public boolean hasPaintFor(Direction facing) {
        return this.faces.containsKey(facing);
    }

    public boolean hasAnyPaint() {
        return !this.faces.isEmpty();
    }

    public boolean isSideBlockedForPaint(Direction facing) {
        return this.disallowedFaces.contains(facing);
    }

    /**
     * Sets the picture of a face, or removes it when the picture is null.
     */
    public void setPaint(Direction facing, @Nullable Picture picture) {
        if (picture == null) {
            this.faces.remove(facing);
        } else {
            this.faces.put(facing, picture);
        }
        this.setChanged();
        if (this.level != null && this.level.isClientSide() && MCPaint.CLIENT != null) {
            MCPaint.CLIENT.onPaintChanged(this, facing);
        }
    }
}
