package ichttt.mods.mcpaint.client.gui;

import ichttt.mods.mcpaint.networking.DrawAbortPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Asks for the resolution of a new picture before the editor opens. The base is 8 × 8 pixels; every step doubles it
 * up to 128 × 128.
 */
public class SetupCanvasScreen extends Screen {
    private static final int TEXTURE_OFFSET_Y = 166;
    private static final int X_SIZE = 106;
    private static final int Y_SIZE = 79;
    private static final int MAX_MULTIPLIER = 16;
    private static final int COLOR_WHITE = 0xFFFFFFFF;

    private final BlockPos pos;
    private final Direction facing;
    private final BlockState state;
    private final int baseX;
    private final int baseY;

    private boolean handled;
    private Button moreSize;
    private Button lessSize;
    private int currentMultiplier;
    private int guiLeft;
    private int guiTop;

    public SetupCanvasScreen(BlockPos pos, Direction facing, BlockState state, int baseX, int baseY) {
        super(Component.translatable("mcpaint.drawsetup"));
        this.pos = pos;
        this.facing = facing;
        this.state = state;
        this.baseX = baseX;
        this.baseY = baseY;
        this.currentMultiplier = 2;
    }

    @Override
    protected void init() {
        this.guiLeft = (this.width - X_SIZE) / 2;
        this.guiTop = (this.height - Y_SIZE) / 2;
        this.lessSize = Button.builder(Component.literal("<"), button -> {
            this.currentMultiplier /= 2;
            handleSizeChanged();
        }).bounds(this.guiLeft + 5, this.guiTop + 26, 20, 20).build();
        this.moreSize = Button.builder(Component.literal(">"), button -> {
            this.currentMultiplier *= 2;
            handleSizeChanged();
        }).bounds(this.guiLeft + 83, this.guiTop + 26, 20, 20).build();
        Button done = Button.builder(Component.translatable("gui.done"), button -> {
            this.handled = true;
            // 128 pixels divided by the chosen size is the scale factor of the picture
            this.minecraft.setScreen(new DrawScreen((byte) (16 / this.currentMultiplier), this.pos, this.facing, this.state));
        }).bounds(this.guiLeft + 5, this.guiTop + 56, X_SIZE - 8, 20).build();

        addRenderableWidget(done);
        addRenderableWidget(this.lessSize);
        addRenderableWidget(this.moreSize);
        handleSizeChanged();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, DrawScreen.BACKGROUND, this.guiLeft, this.guiTop, 0, TEXTURE_OFFSET_Y, X_SIZE, Y_SIZE, 256, 256);
        graphics.centeredText(this.font, Component.translatable("mcpaint.gui.resolution"), this.guiLeft + (X_SIZE / 2) + 1, this.guiTop + 8, COLOR_WHITE);
        graphics.centeredText(this.font, this.baseX * this.currentMultiplier + "x" + this.baseY * this.currentMultiplier, this.guiLeft + (X_SIZE / 2) + 1, this.guiTop + 32, COLOR_WHITE);
        super.extractRenderState(graphics, mouseX, mouseY, partialTicks);
    }

    @Override
    public void removed() {
        if (!this.handled) {
            // The player backed out: the block the brush turned into a canvas becomes that block again
            ClientPlayNetworking.send(new DrawAbortPayload(this.pos));
        }
    }

    private void handleSizeChanged() {
        if (this.currentMultiplier >= MAX_MULTIPLIER) {
            this.currentMultiplier = MAX_MULTIPLIER;
            this.moreSize.active = false;
        } else {
            this.moreSize.active = true;
        }
        if (this.currentMultiplier <= 1) {
            this.currentMultiplier = 1;
            this.lessSize.active = false;
        } else {
            this.lessSize.active = true;
        }
    }
}
