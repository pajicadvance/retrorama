package me.pajic.retrorama.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import me.pajic.retrorama.core.RetroramaPack;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.server.packs.resources.ResourceProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SoundManager.class)
public class SoundManagerMixin {

	@ModifyExpressionValue(
			method = "<init>",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/server/packs/resources/ResourceProvider;fromMap(Ljava/util/Map;)Lnet/minecraft/server/packs/resources/ResourceProvider;"
			)
	)
	private ResourceProvider serveRetroramaSounds(ResourceProvider original) {
		return RetroramaPack.wrapSoundProvider(original);
	}
}
