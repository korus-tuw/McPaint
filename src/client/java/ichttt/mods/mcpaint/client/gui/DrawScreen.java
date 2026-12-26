package ichttt.mods.mcpaint.client.gui;

import ichttt.mods.mcpaint.MCPaint;
import ichttt.mods.mcpaint.client.gui.button.GuiButtonTextToggle;
import ichttt.mods.mcpaint.client.gui.button.GuiColorButton;
import ichttt.mods.mcpaint.client.gui.drawutil.EnumDrawType;
import ichttt.mods.mcpaint.client.gui.drawutil.EnumPaintColor;
import ichttt.mods.mcpaint.client.gui.drawutil.PictureState;
import ichttt.mods.mcpaint.common.MCPaintUtil;
import ichttt.mods.mcpaint.common.Picture;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * The picture editor: the face of the block with the picture on it, a palette, color sliders and the tools.
 */
public class DrawScreen extends Screen implements IDrawGuiCallback {
    private static final int PICTURE_START_LEFT = 6;
    private static final int PICTURE_START_TOP = 9;
    /**
     * The texture of both editor screens.
     */
    static final Identifier BACKGROUND = MCPaint.id("textures/gui/setup.png");
    private static final int TEXTURE_SIZE = 256;
    private static final int X_SIZE = 176;
    private static final int Y_SIZE = 166;
    /**
     * Size of the two side panels (the color sliders and the tools).
     */
    private static final int PANEL_WIDTH = 80;
    private static final int PANEL_HEIGHT = 95;
    private static final int SIZE_WINDOW_HEIGHT = 34;
    private static final int COLOR_WHITE = 0xFFFFFFFF;
    private static final int COLOR_BLUE = 0xFF0000FF;
    private static final int COLOR_BLACK = 0xFF000000;

    private final DrawScreenHelper helper;
    private final List<GuiButtonTextToggle> toolButtons = new ArrayList<>();

    private int guiLeft;
    private int guiTop;
    private Button undo;
    private Button redo;
    private Button lessSize;
    private Button moreSize;
    private ColorSlider redSlider;
    private ColorSlider greenSlider;
    private ColorSlider blueSlider;
    private ColorSlider alphaSlider;

    /**
     * @param picture       the picture to edit
     * @param previousImages earlier versions of the picture, oldest first, offered as undo history
     * @param facing        the side the picture belongs to
     * @param state         the block the canvas stands in for
     */
    public DrawScreen(Picture picture, List<Picture> previousImages, BlockPos pos, Direction facing, BlockState state) {
        super(Component.translatable("mcpaint.drawgui"));
        this.helper = new DrawScreenHelper(picture, previousImages, pos, facing, state, this);
    }

    /**
     * Opens the editor with a new, empty picture of the given resolution.
     */
    public DrawScreen(byte scaleFactor, BlockPos pos, Direction facing, BlockState state) {
        super(Component.translatable("mcpaint.drawgui"));
        this.helper = new DrawScreenHelper(scaleFactor, pos, facing, state, this);
    }

    @Override
    protected void init() {
        this.toolButtons.clear();
        this.guiLeft = (this.width - X_SIZE) / 2;
        this.guiTop = (this.height - Y_SIZE) / 2;
        int left = this.guiLeft;
        int top = this.guiTop;
        int toolLeft = left - PANEL_WIDTH;

        Button saveImage = Button.builder(Component.translatable("mcpaint.gui.export"), button -> this.helper.saveImage())
                .bounds(left + X_SIZE, top + 96, 80, 20)
                .build();
        // The turn buttons are two pixels wider than the others so that their labels fit
        Button rotateRight = Button.builder(Component.translatable("mcpaint.gui.rright"), button -> this.helper.rotateRight())
                .bounds(toolLeft + 41, top + 5 + 22 + 22 + 22, 38, 20)
                .build();
        Button rotateLeft = Button.builder(Component.translatable("mcpaint.gui.rleft"), button -> this.helper.rotateLeft())
                .bounds(toolLeft + 2, top + 5 + 22 + 22 + 22, 38, 20)
                .build();
        this.redo = Button.builder(Component.translatable("mcpaint.gui.redo"), button -> this.helper.redo())
                .bounds(toolLeft + 2 + 39, top + 5 + 22 + 22, 36, 20)
                .build();
        this.undo = Button.builder(Component.translatable("mcpaint.gui.undo"), button -> this.helper.undo())
                .bounds(toolLeft + 3, top + 5 + 22 + 22, 36, 20)
                .build();
        GuiButtonTextToggle pickColor = new GuiButtonTextToggle(toolLeft + 2 + 39, top + 5 + 22, 36, 20, EnumDrawType.PICK_COLOR, this::handleToolButton);
        GuiButtonTextToggle erase = new GuiButtonTextToggle(toolLeft + 3, top + 5 + 22, 36, 20, EnumDrawType.ERASER, this::handleToolButton);
        GuiButtonTextToggle fill = new GuiButtonTextToggle(toolLeft + 2 + 39, top + 5, 36, 20, EnumDrawType.FILL, this::handleToolButton);
        GuiButtonTextToggle pencil = new GuiButtonTextToggle(toolLeft + 3, top + 5, 36, 20, EnumDrawType.PENCIL, this::handleToolButton);
        this.moreSize = Button.builder(Component.literal(">"), button -> {
            this.helper.toolSize++;
            handleSizeChanged();
        }).bounds(toolLeft + 3 + 55, top + PANEL_HEIGHT + 5, 20, 20).build();
        this.lessSize = Button.builder(Component.literal("<"), button -> {
            this.helper.toolSize--;
            handleSizeChanged();
        }).bounds(toolLeft + 3, top + PANEL_HEIGHT + 5, 20, 20).build();
        Button done = Button.builder(Component.translatable("gui.done"), button -> this.helper.saveAndClose())
                .bounds(left + (X_SIZE / 2) - (200 / 2), top + Y_SIZE + 20, 200, 20)
                .build();

        this.redSlider = new ColorSlider(left + X_SIZE + 3, top + 4, Component.translatable("mcpaint.gui.red"));
        this.greenSlider = new ColorSlider(left + X_SIZE + 3, top + 26, Component.translatable("mcpaint.gui.green"));
        this.blueSlider = new ColorSlider(left + X_SIZE + 3, top + 48, Component.translatable("mcpaint.gui.blue"));
        this.alphaSlider = new ColorSlider(left + X_SIZE + 3, top + 70, Component.translatable("mcpaint.gui.alpha"));

        addRenderableWidget(saveImage);
        addRenderableWidget(rotateRight);
        addRenderableWidget(rotateLeft);
        addRenderableWidget(this.redo);
        addRenderableWidget(this.undo);
        addRenderableWidget(pickColor);
        addRenderableWidget(erase);
        addRenderableWidget(fill);
        addRenderableWidget(pencil);
        addRenderableWidget(done);
        // The palette has two columns; the first six colors get a blue hover frame, the others a black one.
        for (int row = 0; row < EnumPaintColor.VALUES.length / 2; row++) {
            int borderColor = row < 3 ? COLOR_BLUE : COLOR_BLACK;
            addRenderableWidget(new GuiColorButton(row * 2, left + 137, top + 9 + row * 18, 16, 16, borderColor, this::handleColorChange));
            addRenderableWidget(new GuiColorButton(row * 2 + 1, left + 137 + 18, top + 9 + row * 18, 16, 16, borderColor, this::handleColorChange));
        }
        addRenderableWidget(this.redSlider);
        addRenderableWidget(this.greenSlider);
        addRenderableWidget(this.blueSlider);
        addRenderableWidget(this.alphaSlider);

        // Show the state of the helper, which also restores everything after the window was resized
        for (GuiButtonTextToggle tool : this.toolButtons) {
            tool.toggled = tool.type == this.helper.activeDrawType();
        }
        this.helper.switchToolButton(this.helper.activeDrawType());
        if (this.helper.hasSizeWindow()) {
            addRenderableWidget(this.moreSize);
            addRenderableWidget(this.lessSize);
        }
        handleSizeChanged();
        updateSliders();
        updateUndoRedoButton(!this.helper.statesForUndo.isEmpty(), !this.helper.statesForRedo.isEmpty());
    }

    @Override
    protected <T extends GuiEventListener & Renderable & NarratableEntry> T addRenderableWidget(T widget) {
        T added = super.addRenderableWidget(widget);
        if (widget instanceof GuiButtonTextToggle toolButton) {
            this.toolButtons.add(toolButton);
        }
        return added;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        int left = this.guiLeft;
        int top = this.guiTop;
        int toolLeft = left - PANEL_WIDTH;
        // The main window
        graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, left, top, 0, 0, X_SIZE, Y_SIZE, TEXTURE_SIZE, TEXTURE_SIZE);
        // The color sliders
        graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, left + X_SIZE, top, X_SIZE, 0, PANEL_WIDTH, PANEL_HEIGHT, TEXTURE_SIZE, TEXTURE_SIZE);
        // The tools
        graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, toolLeft, top, X_SIZE, 0, PANEL_WIDTH, PANEL_HEIGHT, TEXTURE_SIZE, TEXTURE_SIZE);
        // The tool size, right below the tools
        if (this.helper.hasSizeWindow()) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, toolLeft, top + PANEL_HEIGHT + 1, X_SIZE, PANEL_HEIGHT + 1, PANEL_WIDTH, SIZE_WINDOW_HEIGHT, TEXTURE_SIZE, TEXTURE_SIZE);
            graphics.centeredText(this.font, String.valueOf(this.helper.toolSize), toolLeft + 40, top + PANEL_HEIGHT + 11, COLOR_WHITE);
        }

        // The face of the block the picture goes on
        this.helper.renderBackgroundBlock(graphics, left + PICTURE_START_LEFT, top + PICTURE_START_TOP);

        super.extractRenderState(graphics, mouseX, mouseY, partialTicks);

        // The current color
        graphics.fill(left + 138, top + 125, left + 138 + 32, top + 125 + 32, this.helper.color);

        int pictureMouseX = offsetMouseX(mouseX);
        int pictureMouseY = offsetMouseY(mouseY);
        boolean drawTool = isInPicture(pictureMouseX, pictureMouseY) && this.helper.activeDrawType() != EnumDrawType.PICK_COLOR;
        int[][] toDraw = this.helper.getBasePicture();
        if (drawTool) {
            // Show what the tool would do at the mouse position
            int pixelX = pictureMouseX / this.helper.currentState().scaleFactor;
            int pixelY = pictureMouseY / this.helper.currentState().scaleFactor;
            toDraw = MCPaintUtil.copyOf(toDraw);
            this.helper.activeDrawType().draw(toDraw, this.helper.color, pixelX, pixelY, this.helper.toolSize);
        }
        this.helper.renderImage(graphics, left + PICTURE_START_LEFT, top + PICTURE_START_TOP, toDraw);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (this.helper.handleMouseClick(event.x(), event.y(), event.button())) {
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (this.helper.handleMouseDragged(event.x(), event.y(), event.button())) {
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        this.helper.handleMouseReleased(event.x(), event.y(), event.button());
        return super.mouseReleased(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_Z && event.hasControlDown()) {
            if (event.hasShiftDown()) {
                this.helper.redo();
            } else {
                this.helper.undo();
            }
            return true;
        }
        return super.keyPressed(event);
    }

    private void handleColorChange(int color) {
        this.helper.color = color;
        updateSliders();
    }

    private void handleToolButton(Button button) {
        for (GuiButtonTextToggle toolButton : this.toolButtons) {
            boolean toggled = toolButton == button;
            toolButton.toggled = toggled;
            if (toggled) {
                boolean hadSizeWindow = this.helper.switchToolButton(toolButton.type);
                if (this.helper.activeDrawType().hasSizeRegulator && !hadSizeWindow) {
                    addRenderableWidget(this.moreSize);
                    addRenderableWidget(this.lessSize);
                } else if (!this.helper.activeDrawType().hasSizeRegulator && hadSizeWindow) {
                    removeWidget(this.moreSize);
                    removeWidget(this.lessSize);
                }
            }
        }
    }

    @Override
    public void removed() {
        this.helper.onClose();
        this.helper.close();
    }

    private void handleSizeChanged() {
        if (this.helper.toolSize >= 10) {
            this.helper.toolSize = 10;
            this.moreSize.active = false;
        } else {
            this.moreSize.active = true;
        }
        if (this.helper.toolSize <= 1) {
            this.helper.toolSize = 1;
            this.lessSize.active = false;
        } else {
            this.lessSize.active = true;
        }
    }

    private void onChangeSliderValue() {
        this.helper.color = this.alphaSlider.getValueInt() << 24
                | this.redSlider.getValueInt() << 16
                | this.greenSlider.getValueInt() << 8
                | this.blueSlider.getValueInt();
    }

    @Override
    public void updateSliders() {
        int color = this.helper.color;
        this.redSlider.setValueInt(color >> 16 & 255);
        this.blueSlider.setValueInt(color & 255);
        this.greenSlider.setValueInt(color >> 8 & 255);
        this.alphaSlider.setValueInt(color >>> 24);
    }

    @Override
    public void updateUndoRedoButton(boolean hasUndo, boolean hasRedo) {
        this.undo.active = hasUndo;
        this.redo.active = hasRedo;
    }

    @Override
    public boolean isInPicture(int pictureMouseX, int pictureMouseY) {
        PictureState state = this.helper.currentState();
        return pictureMouseX >= 0 && pictureMouseY >= 0
                && pictureMouseX < state.picture.length * state.scaleFactor
                && pictureMouseY < state.picture.length * state.scaleFactor;
    }

    @Override
    public int offsetMouseX(int mouseX) {
        return mouseX - this.guiLeft - PICTURE_START_LEFT;
    }

    @Override
    public int offsetMouseY(int mouseY) {
        return mouseY - this.guiTop - PICTURE_START_TOP;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /**
     * One of the four color sliders, ranging from 0 to 255 and labeled with the channel and its value.
     */
    private final class ColorSlider extends AbstractSliderButton {
        private final String prefix;

        private ColorSlider(int x, int y, Component label) {
            super(x, y, 74, 20, label, 0D);
            this.prefix = label.getString();
            this.updateMessage();
        }

        private int getValueInt() {
            return (int) Math.round(this.value * 255D);
        }

        /**
         * Moves the slider without asking the screen to recompute the color from all four sliders.
         */
        private void setValueInt(int value) {
            this.value = Mth.clamp(value / 255D, 0D, 1D);
            this.updateMessage();
        }

        @Override
        protected void updateMessage() {
            this.setMessage(Component.literal(this.prefix + this.getValueInt()));
        }

        @Override
        protected void applyValue() {
            DrawScreen.this.onChangeSliderValue();
        }
    }
}
