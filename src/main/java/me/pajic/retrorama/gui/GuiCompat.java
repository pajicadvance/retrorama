package me.pajic.retrorama.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;

public final class GuiCompat {

	public static void centered(GuiGraphicsExtractor graphics, Font font, Component text, int x, int y, int color) {
		//~ if <26.1 'centeredText' -> 'drawCenteredString'
		graphics.centeredText(font, text, x, y, color);
	}

	public static void centered(GuiGraphicsExtractor graphics, Font font, FormattedCharSequence text, int x, int y, int color) {
		//~ if <26.1 'centeredText' -> 'drawCenteredString'
		graphics.centeredText(font, text, x, y, color);
	}

	public static void text(GuiGraphicsExtractor graphics, Font font, Component text, int x, int y, int color) {
		//~ if <26.1 'text(' -> 'drawString('
		graphics.text(font, text, x, y, color);
	}

	public static void render(AbstractWidget widget, GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		//? if >=26.4-alpha {
		widget.extractRenderState(graphics);
		//?} else {
		/*//~ if <26.1 'extractRenderState' -> 'render'
		widget.extractRenderState(graphics, mouseX, mouseY, partialTick);
		*///?}
	}

	public static void setVisible(AbstractWidget widget, boolean visible) {
		//? if >=26.4-alpha {
		widget.setVisible(visible);
		//?} else
		//widget.visible = visible;
	}

	public static void tooltip(Screen screen, GuiGraphicsExtractor graphics, Font font, Component tooltip, int mouseX, int mouseY) {
		//? if >=1.21.6 {
		graphics.setTooltipForNextFrame(font, tooltip, mouseX, mouseY);
		//?} else {
		/*screen.setTooltipForNextRenderPass(tooltip);
		*///?}
	}

	public static void setScreen(@Nullable Screen screen) {
		//~ if <26.1 'setScreenAndShow' -> 'setScreen'
		Minecraft.getInstance().setScreenAndShow(screen);
	}

	public static void drawPanel(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1) {
		graphics.fill(x0 - 1, y0 - 1, x1 + 1, y1 + 1, 0xFF000000);
		graphics.fill(x0, y0, x1, y1, 0xFF8B8B8B);
		graphics.fill(x0 + 1, y0 + 1, x1, y1, 0xFF373737);
		graphics.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, 0xF0202020);
	}
}
