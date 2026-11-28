package me.pajic.retrorama.mixin.client;

import me.pajic.retrorama.core.RetroramaManager;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class MinecraftMixin {

	@Inject(
			method = "tick",
			at = @At("TAIL")
	)
	private void trackWorldExit(CallbackInfo ci) {
		RetroramaManager.onClientTick(((Minecraft) (Object) this).level != null);
	}
}
