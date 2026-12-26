package ichttt.mods.mcpaint.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

/**
 * A picture at one level of detail, merged into as few rectangles as possible. Drawing it costs one quad per rectangle.
 */
public class OptimizedPictureRenderer {
    private final OptimizedPictureData[] data;

    public OptimizedPictureRenderer(OptimizedPictureData[] data) {
        this.data = data;
    }

    public void renderPicture(PoseStack.Pose pose, VertexConsumer buffer, int light, int overlayCoords) {
        for (OptimizedPictureData rect : data) {
            RenderUtil.drawQuad(buffer, pose, rect.color(), rect.x0(), rect.y0(), rect.x1(), rect.y1(), light, overlayCoords);
        }
    }

    public int getInstructionCount() {
        return data.length;
    }
}
