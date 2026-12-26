package ichttt.mods.mcpaint.client.gui.button;

import ichttt.mods.mcpaint.client.gui.drawutil.EnumDrawType;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/**
 * A button for one of the drawing tools. The active tool is marked with a green frame around its button.
 */
public class GuiButtonTextToggle extends Button {
    private static final int TOGGLE_COLOR = 0xFF00FF00;
    public final EnumDrawType type;
    public boolean toggled = true;

    public GuiButtonTextToggle(int x, int y, int width, int height, EnumDrawType type, OnPress onPress) {
        super(x, y, width, height, Component.translatable("mcpaint.gui." + type.name().toLowerCase(Locale.ENGLISH)), onPress, DEFAULT_NARRATION);
        this.type = type;
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        if (this.toggled) {
            int x = this.getX();
            int y = this.getY();
            graphics.verticalLine(x - 1, y - 1, y + this.height, TOGGLE_COLOR);
            graphics.verticalLine(x + this.width, y - 1, y + this.height, TOGGLE_COLOR);
            graphics.horizontalLine(x - 1, x + this.width, y - 1, TOGGLE_COLOR);
            graphics.horizontalLine(x - 1, x + this.width, y + this.height, TOGGLE_COLOR);
        }
        this.extractDefaultSprite(graphics);
        this.extractDefaultLabel(graphics.textRendererForWidget(this, GuiGraphicsExtractor.HoveredTextEffects.NONE));
    }
}
