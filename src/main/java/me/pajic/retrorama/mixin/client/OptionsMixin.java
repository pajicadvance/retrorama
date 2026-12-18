package me.pajic.retrorama.mixin.client;

import me.pajic.retrorama.core.RetroramaKeys;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Arrays;

@Mixin(Options.class)
public class OptionsMixin {

	@Mutable @Shadow @Final public KeyMapping[] keyMappings;

	@Inject(
			method = "load",
			at = @At("HEAD")
	)
	private void addRetroramaKeys(CallbackInfo ci) {
		if (RetroramaKeys.PANORAMA == null) return;
		for (KeyMapping mapping : keyMappings) {
			if (mapping == RetroramaKeys.PANORAMA) return;
		}
		KeyMapping[] mappings = Arrays.copyOf(keyMappings, keyMappings.length + 1);
		mappings[keyMappings.length] = RetroramaKeys.PANORAMA;
		keyMappings = mappings;
	}
}
