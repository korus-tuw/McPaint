package ichttt.mods.mcpaint.common;

import ichttt.mods.mcpaint.common.block.CanvasBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Gateway from common code into client-only screens and render caches.
 * The screens live in the client source set, which does not exist on a dedicated server, so common code
 * must only reach it through this interface. Implemented by the client entrypoint.
 */
public interface ClientBridge {
    /**
     * Opens the resolution picker for a face that has no picture yet.
     */
    void showSetupScreen(BlockPos pos, Direction facing, BlockState state);

    /**
     * Opens the editor. The last image is the one being edited, earlier ones are offered as undo history.
     */
    void showDrawScreen(List<Picture> images, BlockPos pos, Direction facing, BlockState state);

    /**
     * Copies the stamp's picture onto the face and uploads it to the server, without opening the editor.
     */
    void applyStamp(CanvasBlockEntity canvas, Direction facing, Picture picture);

    /**
     * Called after the picture of one face changed on the client, so cached render data can be dropped.
     */
    void onPaintChanged(CanvasBlockEntity canvas, Direction facing);

    /**
     * Called after the block entity reloaded its data, so cached render data for all faces can be dropped.
     */
    void onDataReloaded(CanvasBlockEntity canvas);

    boolean stampAppliesDirectly();
}
