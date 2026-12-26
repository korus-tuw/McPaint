package ichttt.mods.mcpaint.common.block;

import com.mojang.serialization.MapCodec;
import ichttt.mods.mcpaint.common.RegistryObjects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

import java.util.EnumSet;
import java.util.Set;

/**
 * A painted block. It replaces the block that was painted and pretends to be it: shapes, destroy speed, drops and most
 * other properties are read from the {@link BlockState} stored in the {@link CanvasBlockEntity}, while the picture is
 * drawn on top by the block entity renderer.
 * <p>
 * Unlike upstream (Forge, where many of these hooks were world-aware), in 26.x light emission, sound, map colour,
 * explosion resistance and skylight propagation are cached per block state without access to the world, so they cannot
 * follow the contained block. The {@link #SOLID} property carries the one bit of that cached data that matters most:
 * whether the contained block is an opaque cube, which drives face culling of neighbours and skylight.
 */
public class BlockCanvas extends Block implements EntityBlock {
    public static final MapCodec<BlockCanvas> CODEC = simpleCodec(BlockCanvas::new);
    /**
     * True if the contained block occludes neighbouring faces (i.e. is a full opaque cube).
     */
    public static final BooleanProperty SOLID = BooleanProperty.create("solid");

    public BlockCanvas(BlockBehaviour.Properties properties) {
        super(properties
                .strength(1F, 4F)
                .isRedstoneConductor((state, level, pos) -> {
                    BlockState contained = getContainedState(level, pos);
                    return contained != null ? contained.isRedstoneConductor(level, pos) : state.isCollisionShapeFullBlock(level, pos);
                })
                .emissiveRendering((state, level, pos) -> {
                    BlockState contained = getContainedState(level, pos);
                    return contained != null && contained.emissiveRendering(level, pos);
                })
                .isValidSpawn((state, level, pos, entityType) -> {
                    BlockState contained = getContainedState(level, pos);
                    return contained != null ? contained.isValidSpawn(level, pos, entityType)
                            : state.isFaceSturdy(level, pos, Direction.UP) && state.getLightEmission() < 14;
                })
                .isSuffocating((state, level, pos) -> {
                    BlockState contained = getContainedState(level, pos);
                    return contained != null ? contained.isSuffocating(level, pos)
                            : state.blocksMotion() && state.isCollisionShapeFullBlock(level, pos);
                })
                .isViewBlocking((state, level, pos) -> {
                    BlockState contained = getContainedState(level, pos);
                    return contained != null ? contained.isViewBlocking(level, pos) : state.isSolidRender();
                })
                // Shapes depend on the contained block, so they must not be cached per state.
                .dynamicShape());
        this.registerDefaultState(this.stateDefinition.any().setValue(SOLID, true));
    }

    /**
     * @return the canvas state to place for the given block
     */
    public static BlockState stateFor(BlockState contained) {
        return RegistryObjects.CANVAS_BLOCK.defaultBlockState().setValue(SOLID, contained.canOcclude());
    }

    /**
     * @return the block state this canvas stands in for, or null if there is no canvas block entity at the position
     */
    public static @Nullable BlockState getContainedState(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof CanvasBlockEntity canvas ? canvas.getContainedState() : null;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CanvasBlockEntity(pos, state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SOLID);
    }

    // ----- properties that are cached per state and have no world access: derived from SOLID -----

    @Override
    protected VoxelShape getOcclusionShape(BlockState state) {
        return state.getValue(SOLID) ? Shapes.block() : Shapes.empty();
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state) {
        return !state.getValue(SOLID);
    }

    // ----- properties with world access: delegate to the contained block -----

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        BlockState contained = getContainedState(level, pos);
        return contained != null ? contained.getShape(level, pos, context) : super.getShape(state, level, pos, context);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        BlockState contained = getContainedState(level, pos);
        return contained != null ? contained.getCollisionShape(level, pos, context) : super.getCollisionShape(state, level, pos, context);
    }

    @Override
    protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        BlockState contained = getContainedState(level, pos);
        return contained != null ? contained.getVisualShape(level, pos, context) : super.getVisualShape(state, level, pos, context);
    }

    @Override
    protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
        BlockState contained = getContainedState(level, pos);
        return contained != null ? contained.getBlockSupportShape(level, pos) : super.getBlockSupportShape(state, level, pos);
    }

    @Override
    protected VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos pos) {
        BlockState contained = getContainedState(level, pos);
        return contained != null ? contained.getInteractionShape(level, pos) : super.getInteractionShape(state, level, pos);
    }

    @Override
    protected boolean isCollisionShapeFullBlock(BlockState state, BlockGetter level, BlockPos pos) {
        BlockState contained = getContainedState(level, pos);
        return contained != null ? contained.isCollisionShapeFullBlock(level, pos) : super.isCollisionShapeFullBlock(state, level, pos);
    }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        BlockState contained = getContainedState(level, pos);
        return contained != null ? contained.getDestroyProgress(player, level, pos) : super.getDestroyProgress(state, player, level, pos);
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        BlockState contained = getContainedState(level, pos);
        return contained != null ? contained.getShadeBrightness(level, pos) : super.getShadeBrightness(state, level, pos);
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        BlockState contained = getContainedState(level, pos);
        return contained != null ? contained.getCloneItemStack(level, pos, includeData) : super.getCloneItemStack(level, pos, state, includeData);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        BlockState contained = getContainedState(level, pos);
        if (contained != null) {
            contained.getBlock().animateTick(contained, level, pos, random);
        } else {
            super.animateTick(state, level, pos, random);
        }
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        BlockState contained = getContainedState(level, pos);
        if (contained != null) {
            contained.getBlock().stepOn(level, pos, contained, entity);
        } else {
            super.stepOn(level, pos, state, entity);
        }
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double fallDistance) {
        BlockState contained = getContainedState(level, pos);
        if (contained != null) {
            contained.getBlock().fallOn(level, contained, pos, entity, fallDistance);
        } else {
            super.fallOn(level, state, pos, entity, fallDistance);
        }
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        BlockState contained = getContainedState(level, pos);
        if (contained != null) {
            // Break particles of the block we stand in for, instead of the canvas' own placeholder model.
            level.levelEvent(player, 2001, pos, Block.getId(contained));
            return state;
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity, ItemStack destroyedWith) {
        BlockState contained = blockEntity instanceof CanvasBlockEntity canvas ? canvas.getContainedState() : null;
        if (contained != null) {
            if (player.hasCorrectToolForDrops(contained)) {
                contained.getBlock().playerDestroy(level, player, pos, contained, blockEntity, destroyedWith);
            } else {
                // Vanilla only calls playerDestroy for blocks the player can harvest. The canvas itself is always
                // harvestable, so repeat the tool check of the contained block to keep drop rules such as "ore needs a pickaxe".
                player.awardStat(Stats.BLOCK_MINED.get(contained.getBlock()));
                player.causeFoodExhaustion(0.005F);
            }
            return;
        }
        super.playerDestroy(level, player, pos, state, blockEntity, destroyedWith);
    }

    /**
     * Faces that can never be painted: those whose centre the player cannot click on (as in upstream).
     */
    public static Set<Direction> findBlockedFaces(LevelReader level, BlockPos pos) {
        Set<Direction> blocked = EnumSet.noneOf(Direction.class);
        for (Direction facing : Direction.values()) {
            if (!Block.canSupportCenter(level, pos, facing)) {
                blocked.add(facing);
            }
        }
        return blocked;
    }
}
