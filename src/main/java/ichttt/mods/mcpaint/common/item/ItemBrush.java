package ichttt.mods.mcpaint.common.item;

import ichttt.mods.mcpaint.MCPaint;
import ichttt.mods.mcpaint.common.ClientBridge;
import ichttt.mods.mcpaint.common.Picture;
import ichttt.mods.mcpaint.common.block.BlockCanvas;
import ichttt.mods.mcpaint.common.block.CanvasBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class ItemBrush extends Item {
    public ItemBrush(Item.Properties properties) {
        super(properties.stacksTo(1).durability(32));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        HitResult hitResult = getPlayerPOVHitResult(level, player, ClipContext.Fluid.NONE);
        if (hitResult.getType() != HitResult.Type.BLOCK) {
            return processMiss(level, player, hand, held, hitResult);
        }
        BlockHitResult blockHit = (BlockHitResult) hitResult;
        BlockPos pos = blockHit.getBlockPos();
        return processHit(level, player, hand, pos, level.getBlockState(pos), blockHit.getDirection());
    }

    protected InteractionResult processMiss(Level level, Player player, InteractionHand hand, ItemStack stack, @Nullable HitResult result) {
        return InteractionResult.PASS;
    }

    protected InteractionResult processHit(Level level, Player player, InteractionHand hand, BlockPos pos, BlockState state, Direction facing) {
        if (state.getBlock() instanceof BlockCanvas) {
            return paintExisting(level, player, hand, pos, facing, state);
        }

        // Only plain, solid, full-model blocks can be painted over. Blocks with a block entity are skipped.
        if (Block.canSupportCenter(level, pos, facing)
                && state.shouldSpawnTerrainParticles()
                && state.getPistonPushReaction() == PushReaction.NORMAL
                && state.getRenderShape() == RenderShape.MODEL
                && !(state.getBlock() instanceof EntityBlock)) {
            // Must be computed while the original block is still there.
            Set<Direction> blockedFaces = BlockCanvas.findBlockedFaces(level, pos);
            level.setBlockAndUpdate(pos, BlockCanvas.stateFor(state));
            if (!(level.getBlockEntity(pos) instanceof CanvasBlockEntity canvas)) {
                return InteractionResult.FAIL;
            }
            canvas.setInitialData(state, blockedFaces);
            ItemStack held = player.getItemInHand(hand);
            startPainting(canvas, level, held, pos, facing.getOpposite(), state);
            held.hurtAndBreak(1, player, hand);
            return success(level);
        }
        return InteractionResult.FAIL;
    }

    private InteractionResult paintExisting(Level level, Player player, InteractionHand hand, BlockPos pos, Direction facing, BlockState state) {
        if (!(level.getBlockEntity(pos) instanceof CanvasBlockEntity canvas) || canvas.isSideBlockedForPaint(facing)) {
            return InteractionResult.FAIL;
        }
        ItemStack held = player.getItemInHand(hand);
        startPainting(canvas, level, held, pos, facing.getOpposite(), state);
        held.hurtAndBreak(1, player, hand);
        return success(level);
    }

    /**
     * Opens the editor on the client. The paint is stored under the side opposite to the one that was clicked.
     */
    protected void startPainting(CanvasBlockEntity canvas, Level level, ItemStack heldItem, BlockPos pos, Direction facing, BlockState state) {
        ClientBridge client = MCPaint.CLIENT;
        if (!level.isClientSide() || client == null) {
            return;
        }
        BlockState contained = canvas.getContainedState();
        if (contained == null) {
            MCPaint.LOGGER.warn("Canvas at {} has no block state to paint on", pos);
            return;
        }
        Picture paint = canvas.getPaint(facing);
        if (paint != null) {
            List<Picture> images = new ArrayList<>(1);
            images.add(paint);
            client.showDrawScreen(images, pos, facing, contained);
        } else {
            client.showSetupScreen(pos, facing, contained);
        }
    }

    /**
     * The client swings on its own prediction, so on the server the result has to request the swing for everyone else.
     */
    protected static InteractionResult success(Level level) {
        return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.SUCCESS_SERVER;
    }
}
