package ichttt.mods.mcpaint.client;

import ichttt.mods.mcpaint.client.gui.DrawScreen;
import ichttt.mods.mcpaint.client.gui.SetupCanvasScreen;
import ichttt.mods.mcpaint.common.ClientBridge;
import ichttt.mods.mcpaint.common.Picture;
import ichttt.mods.mcpaint.common.block.CanvasBlockEntity;
import ichttt.mods.mcpaint.networking.PaintPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * Opens the editor screens and keeps the client side of a stamp in step, on behalf of the common code.
 */
public class ClientHooks implements ClientBridge {
    @Override
    public void showSetupScreen(BlockPos pos, Direction facing, BlockState state) {
        Minecraft.getInstance().setScreen(new SetupCanvasScreen(pos, facing, state, 8, 8));
    }

    @Override
    public void showDrawScreen(List<Picture> images, BlockPos pos, Direction facing, BlockState state) {
        List<Picture> history = new ArrayList<>(images.subList(0, images.size() - 1));
        Minecraft.getInstance().setScreen(new DrawScreen(images.getLast(), history, pos, facing, state));
    }

    @Override
    public void applyStamp(CanvasBlockEntity canvas, Direction facing, Picture picture) {
        // Show the picture right away; the server answers with its own sync for everyone watching.
        canvas.setPaint(facing, picture);
        ClientPlayNetworking.send(new PaintPayload(canvas.getBlockPos(), facing, picture));
    }

    @Override
    public void onPaintChanged(CanvasBlockEntity canvas, Direction facing) {
        // Nothing to do: the render cache compares pictures by identity and notices the new one on its own.
    }

    @Override
    public void onDataReloaded(CanvasBlockEntity canvas) {
        // The canvas stands in for the block in its data, so the chunk has to be rebuilt to show the right model.
        if (canvas.getLevel() instanceof ClientLevel) {
            BlockPos pos = canvas.getBlockPos();
            Minecraft.getInstance().levelRenderer.setBlocksDirty(pos.getX(), pos.getY(), pos.getZ(), pos.getX(), pos.getY(), pos.getZ());
        }
    }

    @Override
    public boolean stampAppliesDirectly() {
        return MCPaintConfig.directApplyStamp;
    }
}
