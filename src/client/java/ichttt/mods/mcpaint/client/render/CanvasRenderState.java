package ichttt.mods.mcpaint.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import ichttt.mods.mcpaint.client.MCPaintConfig;
import ichttt.mods.mcpaint.common.Picture;
import ichttt.mods.mcpaint.common.block.CanvasBlockEntity;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Render state of a canvas: for every painted face what to draw and with which light.
 */
public class CanvasRenderState extends BlockEntityRenderState {
    private static final Direction[] FACINGS = Direction.values();

    /**
     * The picture of one face. Doubles as the geometry the engine draws, see {@link SubmitNodeCollector.CustomGeometryRenderer}.
     */
    static final class FaceState implements SubmitNodeCollector.CustomGeometryRenderer {
        private Direction facing;
        /**
         * The merged picture; null if it has to be drawn pixel by pixel.
         */
        private @Nullable OptimizedPictureRenderer renderer;
        private @Nullable Picture picture;
        private int light;

        Direction facing() {
            return this.facing;
        }

        @Override
        public void render(PoseStack.Pose pose, VertexConsumer buffer) {
            if (renderer != null) {
                renderer.renderPicture(pose, buffer, light, RenderUtil.NO_EXTRA_DATA);
            } else if (picture != null) {
                RenderUtil.renderPicture(buffer, pose, picture, light, RenderUtil.NO_EXTRA_DATA);
            }
        }
    }

    private final FaceState[] faces = new FaceState[FACINGS.length];
    private int faceCount;
    /**
     * Squared distance between the camera and the centre of the block.
     */
    private double viewerDistSq;

    CanvasRenderState() {
        for (int i = 0; i < faces.length; i++) {
            faces[i] = new FaceState();
        }
    }

    /**
     * Decides for every painted face whether its picture is drawn merged, pixel by pixel or not at all this frame.
     * <p>
     * While a picture is still being merged in the background it is drawn pixel by pixel nearby, so that fresh
     * pictures show up at once. Farther away nothing is drawn until merging is done, so that walking towards or away
     * from pictures does not cause stutters.
     */
    void extract(CanvasBlockEntity canvas, Vec3 cameraPosition) {
        faceCount = 0;
        Level level = canvas.getLevel();
        if (level == null) {
            return;
        }
        BlockPos pos = canvas.getBlockPos();
        viewerDistSq = Vec3.atCenterOf(pos).distanceToSqr(cameraPosition);
        int maxDistance = MCPaintConfig.maxPaintRenderDistance;
        CanvasBuffers buffers = CanvasBuffers.get(canvas);
        if (viewerDistSq >= (double) maxDistance * maxDistance) {
            // Out of range. Forget this canvas' data; the shared cache keeps the pictures a little longer.
            if (buffers != null) {
                buffers.clear();
            }
            return;
        }
        boolean optimize = MCPaintConfig.optimizePictures;
        double slowRadius = maxDistance - 8;
        double slowRadiusSq = slowRadius * slowRadius;
        for (Direction facing : FACINGS) {
            Picture picture = canvas.getPaint(facing);
            if (picture == null || picture.isBlank()) {
                continue;
            }
            CanvasBuffers.Entry entry = optimize ? CanvasBuffers.getOrCreate(canvas).get(facing, picture) : null;
            OptimizedPicture optimized = entry != null ? entry.optimized() : null;
            if (entry != null && optimized == null && !entry.failed() && viewerDistSq >= slowRadiusSq) {
                continue;
            }
            FaceState face = faces[faceCount++];
            face.facing = facing;
            face.renderer = optimized != null ? optimized.get(CanvasRenderer.getRes(viewerDistSq)) : null;
            face.picture = optimized != null ? null : picture;
            BlockPos inFront = pos.relative(facing.getOpposite());
            face.light = LevelRenderer.getLightCoords(LevelRenderer.BrightnessGetter.DEFAULT, level, level.getBlockState(inFront), inFront);
        }
    }

    int faceCount() {
        return faceCount;
    }

    FaceState face(int index) {
        return faces[index];
    }

    double viewerDistSq() {
        return viewerDistSq;
    }
}
