package me.pajic.retrorama.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import me.pajic.retrorama.core.PanoramaTransition;
import me.pajic.retrorama.gui.classic.ClassicRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(Screen.class)
public class ScreenMixin {

	@Shadow public int width;
	@Shadow public int height;

	//? if >=26.4-alpha {
	@WrapMethod(method = "extractBackground")
	private void drawClassicBackground(GuiGraphicsExtractor graphics, Operation<Void> original) {
		if (Minecraft.getInstance().level != null || !ClassicRenderer.drawBackground(graphics, width, height)) {
			original.call(graphics);
			return;
		}
		PanoramaTransition.draw(graphics, width, height);
	}

	@WrapMethod(method = "extractPanorama")
	private void drawClassicPanorama(GuiGraphicsExtractor graphics, Operation<Void> original) {
		if (!ClassicRenderer.drawBackground(graphics, width, height)) {
			original.call(graphics);
			ClassicRenderer.drawPanoramaOverlay(graphics, width, height);
		}
		PanoramaTransition.draw(graphics, width, height);
	}
	//?} else {
	/*//~ if <26.1 'extractBackground' -> 'renderBackground'
	@WrapMethod(method = "extractBackground")
	private void drawClassicBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, Operation<Void> original) {
		if (Minecraft.getInstance().level != null || !ClassicRenderer.drawBackground(graphics, width, height)) {
			original.call(graphics, mouseX, mouseY, partialTick);
			return;
		}
		PanoramaTransition.draw(graphics, width, height);
	}

	//~ if <26.1 'extractPanorama' -> 'renderPanorama'
	@WrapMethod(method = "extractPanorama")
	private void drawClassicPanorama(GuiGraphicsExtractor graphics, float partialTick, Operation<Void> original) {
		if (!ClassicRenderer.drawBackground(graphics, width, height)) {
			original.call(graphics, partialTick);
			ClassicRenderer.drawPanoramaOverlay(graphics, width, height);
		}
		PanoramaTransition.draw(graphics, width, height);
	}
	*///?}
}
