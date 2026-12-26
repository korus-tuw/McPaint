package ichttt.mods.mcpaint.client.render;

/**
 * One rectangle of an optimized picture, in the local frame described in {@link RenderUtil}.
 *
 * @param color ARGB color of the rectangle
 * @param x0 low x
 * @param y0 low y
 * @param x1 high x
 * @param y1 high y
 */
public record OptimizedPictureData(int color, float x0, float y0, float x1, float y1) {
}
