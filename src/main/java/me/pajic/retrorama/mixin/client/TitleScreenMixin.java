package me.pajic.retrorama.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.pajic.retrorama.gui.classic.ClassicRenderer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

//? if <1.21.6 {
/*import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
*///?}

@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin extends Screen {

	protected TitleScreenMixin(Component title) {
		super(title);
	}

	@WrapOperation(
			//~ if <26.1 'extractRenderState' -> 'render'
			method = "extractRenderState",
			at = @At(
					value = "INVOKE",
					//~ if <26.1 'extractRenderState(' -> 'renderLogo('
					target = "Lnet/minecraft/client/gui/components/LogoRenderer;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IF)V"
			)
	)
	private void drawClassicLogo(LogoRenderer renderer, GuiGraphicsExtractor graphics, int screenWidth, float alpha, Operation<Void> original) {
		if (!ClassicRenderer.drawLogo(graphics, this, screenWidth)) original.call(renderer, graphics, screenWidth, alpha);
	}

	//? if <1.21.6 {
	/*@WrapMethod(method = "renderPanorama")
	private void drawClassicPanorama(GuiGraphicsExtractor graphics, float partialTick, Operation<Void> original) {
		if (ClassicRenderer.drawBackground(graphics, width, height)) return;
		original.call(graphics, partialTick);
		ClassicRenderer.drawPanoramaOverlay(graphics, width, height);
	}
	*///?}
}
