package ichttt.mods.mcpaint.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import ichttt.mods.mcpaint.common.Picture;

/**
 * Draws pictures made of {@link Picture} pixels.
 * <p>
 * All coordinates are in the local frame of the picture: it covers the unit square {@code x, y ∈ [0, 1]}, column 0 of
 * the picture is at low x, row 0 at high y, and the viewer looks at it from the local +Z side (the normal).
 */
public final class RenderUtil {
    /**
     * Light value for pictures that are not in the world: block light 15 and sky light 15.
     */
    public static final int FULL_LIGHT = 0xF000F0;
    /**
     * Overlay value for {@link #drawQuad} meaning "the vertex format has no uv, overlay and normal elements"
     * (the text pipelines). Pass a real overlay coordinate for the entity pipelines instead.
     */
    public static final int NO_EXTRA_DATA = -1;

    /**
     * Draws one quad.
     *
     * @param x0 low x
     * @param y0 low y
     * @param x1 high x
     * @param y1 high y
     * @return true if the color is transparent and nothing was drawn
     */
    public static boolean drawQuad(VertexConsumer buffer, PoseStack.Pose pose, int color, float x0, float y0, float x1, float y1, int light, int overlayCoords) {
        int a = color >>> 24;
        if (a <= 2) {
            return true;
        }
        int r = color >> 16 & 255;
        int g = color >> 8 & 255;
        int b = color & 255;
        // Counter-clockwise as seen from the local +Z side, because the engine culls back faces.
        buffer.addVertex(pose, x0, y1, 0F).setColor(r, g, b, a);
        finishVertex(buffer, pose, light, overlayCoords);
        buffer.addVertex(pose, x0, y0, 0F).setColor(r, g, b, a);
        finishVertex(buffer, pose, light, overlayCoords);
        buffer.addVertex(pose, x1, y0, 0F).setColor(r, g, b, a);
        finishVertex(buffer, pose, light, overlayCoords);
        buffer.addVertex(pose, x1, y1, 0F).setColor(r, g, b, a);
        finishVertex(buffer, pose, light, overlayCoords);
        return false;
    }

    private static void finishVertex(VertexConsumer buffer, PoseStack.Pose pose, int light, int overlayCoords) {
        if (overlayCoords < 0) {
            buffer.setLight(light);
        } else {
            // The texture is a single white texel, so every vertex can sample its center.
            buffer.setUv(0.5F, 0.5F).setOverlay(overlayCoords).setLight(light).setNormal(pose, 0F, 0F, 1F);
        }
    }

    /**
     * Draws a picture pixel by pixel onto the unit square. This is the unoptimized path used until the picture has
     * been merged into rectangles by {@code PictureCacheBuilder}.
     */
    public static void renderPicture(VertexConsumer buffer, PoseStack.Pose pose, Picture picture, int light, int overlayCoords) {
        byte scale = picture.scaleFactor;
        float size = scale / 128F;
        int pictureSize = picture.size;
        for (int x = 0; x < pictureSize; x++) {
            for (int y = 0; y < pictureSize; y++) {
                drawQuad(buffer, pose, picture.color(x, y), x * size, 1F - (y + 1) * size, (x + 1) * size, 1F - y * size, light, overlayCoords);
            }
        }
    }

    private RenderUtil() {
    }
}
