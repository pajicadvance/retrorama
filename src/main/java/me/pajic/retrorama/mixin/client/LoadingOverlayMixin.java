package me.pajic.retrorama.mixin.client;

import me.pajic.retrorama.gui.classic.ClassicRenderer;
import net.minecraft.client.gui.screens.LoadingOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LoadingOverlay.class)
public class LoadingOverlayMixin {

	@Inject(
			//~ if <26.1 'extractRenderState' -> 'render'
			method = "extractRenderState",
			at = @At("HEAD")
	)
	private void holdClassicLogo(CallbackInfo ci) {
		ClassicRenderer.holdLogo();
	}
}
