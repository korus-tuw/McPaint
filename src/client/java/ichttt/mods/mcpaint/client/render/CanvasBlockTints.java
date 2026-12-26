package ichttt.mods.mcpaint.client.render;

import ichttt.mods.mcpaint.common.block.BlockCanvas;
import it.unimi.dsi.fastutil.ints.IntList;
import net.fabricmc.fabric.api.client.rendering.v1.BlockTintsFactory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Gives a canvas the tint layers of the block it stands in for, so that e.g. a painted grass block stays green.
 */
public class CanvasBlockTints implements BlockTintsFactory {
    @Override
    public void collect(BlockState state, BlockAndTintGetter level, BlockPos pos, IntList tints) {
        BlockState contained = BlockCanvas.getContainedState(level, pos);
        if (contained == null) {
            return;
        }
        // Looked up here and not stored: this is registered before the client has created its block colors
        BlockColors blockColors = Minecraft.getInstance().getBlockColors();
        List<BlockTintSource> sources = blockColors.getTintSources(contained);
        for (BlockTintSource source : sources) {
            tints.add(source.colorInWorld(contained, level, pos));
        }
    }
}
