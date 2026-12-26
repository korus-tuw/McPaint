package ichttt.mods.mcpaint.common;

public final class MCPaintUtil {
    private MCPaintUtil() {
    }

    public static int[][] copyOf(int[][] array) {
        int[][] copy = new int[array.length][];
        for (int i = 0; i < array.length; i++) {
            copy[i] = array[i].clone();
        }
        return copy;
    }
}
