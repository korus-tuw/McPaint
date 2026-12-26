package ichttt.mods.mcpaint.common.item;

import ichttt.mods.mcpaint.MCPaint;
import ichttt.mods.mcpaint.common.ClientBridge;
import ichttt.mods.mcpaint.common.Picture;
import ichttt.mods.mcpaint.common.RegistryObjects;
import ichttt.mods.mcpaint.common.block.BlockCanvas;
import ichttt.mods.mcpaint.common.block.CanvasBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * A brush that carries a picture. The picture lives in the {@link RegistryObjects#PAINT} item component, so it is saved
 * with the item and synced to the client by vanilla (upstream used a capability plus share tags for this).
 */
public class ItemStamp extends ItemBrush {
    public ItemStamp(Item.Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult processMiss(Level level, Player player, InteractionHand hand, ItemStack stack, @Nullable HitResult result) {
        boolean missed = result == null || result.getType() == HitResult.Type.MISS;
        if (missed && player.isCrouching() && stack.get(RegistryObjects.PAINT) != null) {
            if (!level.isClientSide()) {
                stack.remove(RegistryObjects.PAINT);
            }
            return success(level);
        }
        return InteractionResult.PASS;
    }

    @Override
    protected InteractionResult processHit(Level level, Player player, InteractionHand hand, BlockPos pos, BlockState state, Direction facing) {
        ItemStack held = player.getItemInHand(hand);
        if (held.get(RegistryObjects.PAINT) != null) {
            return super.processHit(level, player, hand, pos, state, facing);
        }
        if (player.isCrouching()) {
            // Sneak-clicking a painted face copies its picture onto the stamp.
            Direction paintSide = facing.getOpposite();
            if (state.getBlock() instanceof BlockCanvas && level.getBlockEntity(pos) instanceof CanvasBlockEntity canvas) {
                Picture paint = canvas.getPaint(paintSide);
                if (paint != null) {
                    if (!level.isClientSide()) {
                        held.set(RegistryObjects.PAINT, paint);
                    }
                    return success(level);
                }
            }
        }
        return InteractionResult.FAIL;
    }

    @Override
    protected void startPainting(CanvasBlockEntity canvas, Level level, ItemStack heldItem, BlockPos pos, Direction facing, BlockState state) {
        ClientBridge client = MCPaint.CLIENT;
        Picture heldPaint = heldItem.get(RegistryObjects.PAINT);
        BlockState contained = canvas.getContainedState();
        if (!level.isClientSide() || client == null || heldPaint == null || contained == null) {
            return;
        }
        if (client.stampAppliesDirectly()) {
            client.applyStamp(canvas, facing, heldPaint);
            return;
        }
        // The stamp's picture is what gets edited; whatever is already on the face is kept as the undo state.
        Picture existing = canvas.getPaint(facing);
        List<Picture> images = new ArrayList<>(2);
        if (existing != null) {
            images.add(existing);
        }
        images.add(heldPaint);
        client.showDrawScreen(images, pos, facing, contained);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag tooltipFlag) {
        builder.accept(Component.translatable(stack.get(RegistryObjects.PAINT) != null ? "mcpaint.tooltip.stamp.paint" : "mcpaint.tooltip.stamp.nopaint"));
    }
}
