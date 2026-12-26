package ichttt.mods.mcpaint.client.gui.button;

import ichttt.mods.mcpaint.client.gui.drawutil.EnumPaintColor;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;

import java.util.Locale;
import java.util.function.IntConsumer;

/**
 * One of the twelve colors of the palette. The colors themselves are part of the background texture; this widget only
 * takes the click and frames the color with a border while the mouse is over it.
 */
public class GuiColorButton extends AbstractButton {
    private final int borderColor;
    private final int color;
    private final IntConsumer consumer;

    public GuiColorButton(int colorIndex, int x, int y, int width, int height, int borderColor, IntConsumer consumer) {
        super(x, y, width, height, Component.literal(EnumPaintColor.VALUES[colorIndex].name().toLowerCase(Locale.ENGLISH)));
        this.borderColor = borderColor;
        this.color = EnumPaintColor.VALUES[colorIndex].argb;
        this.consumer = consumer;
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        if (!this.isHovered()) {
            return;
        }
        int x = this.getX();
        int y = this.getY();
        graphics.verticalLine(x - 1, y - 1, y + this.height, this.borderColor);
        graphics.verticalLine(x + this.width, y - 1, y + this.height, this.borderColor);
        graphics.horizontalLine(x - 1, x + this.width, y - 1, this.borderColor);
        graphics.horizontalLine(x - 1, x + this.width, y + this.height, this.borderColor);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
    }

    @Override
    public void onPress(InputWithModifiers input) {
        this.consumer.accept(this.color);
    }
}
