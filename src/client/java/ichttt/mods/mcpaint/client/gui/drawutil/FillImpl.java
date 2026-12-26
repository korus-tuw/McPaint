package ichttt.mods.mcpaint.client.gui.drawutil;

import java.util.ArrayDeque;

/**
 * Flood fill for the fill tool.
 */
public final class FillImpl {

    /**
     * Fills the area of the color of the pixel at (x, y) with the given color.
     */
    public static void floodFillImage(int[][] picture, int x, int y, int color) {
        int sourceColor = picture[x][y];
        int size = picture.length;
        boolean[][] visited = new boolean[size][picture[0].length];
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        queue.add(x | y << 16);

        while (!queue.isEmpty()) {
            int position = queue.removeFirst();
            int currentX = position & 0xFFFF;
            int currentY = position >>> 16;
            if (!fill(picture, visited, currentX, currentY, sourceColor, color)) {
                continue;
            }
            queue.add(currentX | (currentY - 1) << 16);
            queue.add(currentX | (currentY + 1) << 16);
            queue.add(currentX - 1 | currentY << 16);
            queue.add(currentX + 1 | currentY << 16);
        }
    }

    private static boolean fill(int[][] picture, boolean[][] visited, int x, int y, int sourceColor, int targetColor) {
        if (x < 0 || y < 0 || x > picture.length - 1 || y > picture[0].length - 1) {
            return false;
        }
        if (visited[x][y]) {
            return false;
        }
        if (picture[x][y] != sourceColor) {
            return false;
        }
        picture[x][y] = targetColor;
        visited[x][y] = true;
        return true;
    }

    private FillImpl() {
    }
}
