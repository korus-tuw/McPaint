package ichttt.mods.mcpaint.client.gui.drawutil;

import ichttt.mods.mcpaint.common.MCPaintUtil;
import ichttt.mods.mcpaint.common.Picture;

import java.util.Arrays;

/**
 * One version of the picture being edited: its pixels and scale factor. Instances own their pixel array.
 */
public class PictureState {
    public final int[][] picture;
    public final byte scaleFactor;

    /**
     * Copies the given pixels.
     */
    public PictureState(int[][] picture, byte scaleFactor) {
        this.picture = MCPaintUtil.copyOf(picture);
        this.scaleFactor = scaleFactor;
    }

    public PictureState(PictureState state) {
        this(state.picture, state.scaleFactor);
    }

    public PictureState(Picture picture) {
        this(picture.pixels, picture.scaleFactor);
    }

    public boolean isSame(PictureState other) {
        return other != null && Arrays.deepEquals(other.picture, this.picture);
    }

    public Picture toPicture() {
        return Picture.copyOf(scaleFactor, picture);
    }
}
