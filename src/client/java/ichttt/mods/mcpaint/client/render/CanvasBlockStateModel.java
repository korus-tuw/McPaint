package ichttt.mods.mcpaint.client.render;

import ichttt.mods.mcpaint.common.RegistryObjects;
import ichttt.mods.mcpaint.common.block.BlockCanvas;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelModifier;
import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.client.renderer.v1.model.FabricBlockStateModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.function.Predicate;

/**
 * The block model of a canvas. It draws whatever block the canvas stands in for, read from the block entity at the
 * position, so that a painted block looks exactly like the block it replaced.
 * <p>
 * Implementing {@link FabricBlockStateModel} is what makes the terrain renderers (vanilla/Fabric and Sodium) hand over
 * the world and position. Without them, e.g. when the canvas is shown as an item, the plain model from the blockstate
 * file is used.
 */
public class CanvasBlockStateModel extends WrapperBlockStateModel implements FabricBlockStateModel {
    public CanvasBlockStateModel(BlockStateModel wrapped) {
        super(wrapped);
    }

    /**
     * Wraps the baked models of the canvas block states, for use as a {@link ModelModifier.AfterBakeBlock}.
     */
    public static BlockStateModel modify(BlockStateModel model, ModelModifier.AfterBakeBlock.Context context) {
        return context.state().is(RegistryObjects.CANVAS_BLOCK) ? new CanvasBlockStateModel(model) : model;
    }

    private static BlockStateModelSet models() {
        return Minecraft.getInstance().getModelManager().getBlockStateModelSet();
    }

    /**
     * @return the model of the block the canvas stands in for, or the missing model if that is unknown
     */
    private static BlockStateModel resolve(@Nullable BlockState contained) {
        BlockStateModelSet models = models();
        return contained == null ? models.missingModel() : models.get(contained);
    }

    @Override
    public void emitQuads(
            QuadEmitter emitter, BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, Predicate<@Nullable Direction> cullTest
    ) {
        BlockState contained = BlockCanvas.getContainedState(level, pos);
        resolve(contained).emitQuads(emitter, level, pos, contained == null ? state : contained, random, cullTest);
    }

    @Override
    public Material.Baked particleMaterial(BlockAndTintGetter level, BlockPos pos, BlockState state) {
        BlockState contained = BlockCanvas.getContainedState(level, pos);
        return contained == null ? super.particleMaterial(level, pos, state) : resolve(contained).particleMaterial(level, pos, contained);
    }

    @Override
    @BakedQuad.MaterialFlags
    public int materialFlags(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
        BlockState contained = BlockCanvas.getContainedState(level, pos);
        return contained == null ? super.materialFlags(level, pos, state, random) : resolve(contained).materialFlags(level, pos, contained, random);
    }

    @Override
    public boolean hasMaterialFlag(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, @BakedQuad.MaterialFlags int flag) {
        BlockState contained = BlockCanvas.getContainedState(level, pos);
        return contained == null ? super.hasMaterialFlag(level, pos, state, random, flag) : resolve(contained).hasMaterialFlag(level, pos, contained, random, flag);
    }
}
