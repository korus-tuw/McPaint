package ichttt.mods.mcpaint.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import ichttt.mods.mcpaint.client.MCPaintConfig;
import ichttt.mods.mcpaint.common.block.CanvasBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws the pictures of a canvas onto its faces. The canvas' block model itself is handled by {@link CanvasBlockStateModel},
 * which stands in for the painted block.
 */
public class CanvasRenderer implements BlockEntityRenderer<CanvasBlockEntity, CanvasRenderState> {
    /**
     * Pictures are drawn this far in front of their face to keep them from z-fighting with the block model.
     */
    private static final double Z_FIGHT_OFFSET = 0.0015D;

    public CanvasRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public CanvasRenderState createRenderState() {
        return new CanvasRenderState();
    }

    @Override
    public void extractRenderState(
            CanvasBlockEntity canvas, CanvasRenderState state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress
    ) {
        BlockEntityRenderer.super.extractRenderState(canvas, state, partialTicks, cameraPosition, breakProgress);
        state.extract(canvas, cameraPosition);
    }

    @Override
    public void submit(CanvasRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        for (int i = 0; i < state.faceCount(); i++) {
            CanvasRenderState.FaceState face = state.face(i);
            poseStack.pushPose();
            setupFace(poseStack, face.facing(), state.viewerDistSq());            submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.textBackground(), face);
            poseStack.popPose();
        }
    }

    /**
     * Moves the pose to the face the picture with the given key belongs to, so that the picture lies on the unit square
     * x,y ∈ [0,1] of the XY plane with the viewer on the local +Z side.
     * <p>
     * The key is the side opposite to the one that was clicked to paint on, so {@code NORTH} means the south face.
     */
    private static void setupFace(PoseStack pose, Direction facing, double viewerDistSq) {
        int xOffset = 0;
        int yOffset = 0;
        int zOffset = 0;
        int angle = 0;
        double offsetX = 0D;
        double offsetY = 0D;
        double offsetZ = 0D;
        switch (facing) {
            case NORTH -> {
                zOffset = 1;
                offsetZ = Z_FIGHT_OFFSET;
            }
            case EAST -> {
                angle = 270;
                offsetX = -Z_FIGHT_OFFSET;
            }
            case SOUTH -> {
                angle = 180;
                xOffset = 1;
                offsetZ = -Z_FIGHT_OFFSET;
            }
            case WEST -> {
                angle = 90;
                xOffset = 1;
                zOffset = 1;
                offsetX = Z_FIGHT_OFFSET;
            }
            case UP -> {
                xOffset = 1;
                zOffset = 1;
                offsetY = -Z_FIGHT_OFFSET;
            }
            case DOWN -> {
                yOffset = 1;
                zOffset = 1;
                offsetY = Z_FIGHT_OFFSET;
            }
        }
        // The closer the viewer, the smaller the offset has to be to stay invisible; far away a bigger one is needed
        // to win against the depth buffer.
        if (viewerDistSq < 16D) {
            offsetX /= 2D;
            offsetY /= 2D;
            offsetZ /= 2D;
        }
        if (viewerDistSq < 36D) {
            offsetX /= 4D;
            offsetY /= 4D;
            offsetZ /= 4D;
        }
        if (viewerDistSq < 64D) {
            offsetX /= 2D;
            offsetY /= 2D;
            offsetZ /= 2D;
        }
        if (viewerDistSq > 256D) {
            offsetX *= 2D;
            offsetY *= 2D;
            offsetZ *= 2D;
        }
        if (viewerDistSq > 1024D) {
            offsetX *= 2D;
            offsetY *= 2D;
            offsetZ *= 2D;
        }
        if (viewerDistSq > 4096D) {
            offsetX *= 2D;
            offsetY *= 2D;
            offsetZ *= 2D;
        }
        if (viewerDistSq > 9216D) {
            offsetX *= 2D;
            offsetY *= 2D;
            offsetZ *= 2D;
        }
        pose.translate(offsetX + xOffset, offsetY + yOffset, offsetZ + zOffset);
        if (angle != 0) {
            pose.mulPose(Axis.YP.rotationDegrees(angle));
        } else if (facing.getAxis().isVertical()) {
            pose.mulPose(Axis.XP.rotationDegrees(facing == Direction.DOWN ? -90F : 90F));
            pose.mulPose(Axis.ZP.rotationDegrees(facing == Direction.UP ? 180F : 0F));
        }
    }

    /**
     * @param distSq squared distance between the viewer and the block
     * @return the resolution pictures should be drawn with there: 128, 64, 32, 16 or 8
     */
    public static int getRes(double distSq) {
        if (distSq < 32 * 32) {
            return 128;
        }
        if (distSq < 64 * 64) {
            return 64;
        }
        if (distSq < 96 * 96) {
            return 32;
        }
        if (distSq < 128 * 128) {
            return 16;
        }
        return 8;
    }

    /**
     * The maximum paint distance plus a margin, so that canvases leaving the range are still visited once to clean up.
     */
    @Override
    public int getViewDistance() {
        return MCPaintConfig.maxPaintRenderDistance + 8;
    }
}
