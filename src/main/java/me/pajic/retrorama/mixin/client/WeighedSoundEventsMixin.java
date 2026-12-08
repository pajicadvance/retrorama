package me.pajic.retrorama.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import me.pajic.retrorama.core.RetroramaManager;
import me.pajic.retrorama.util.MenuMusicEvent;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WeighedSoundEvents.class)
public class WeighedSoundEventsMixin implements MenuMusicEvent {

	@Unique private boolean retrorama$menuMusic;

	@Override
	public void retrorama$setMenuMusic(boolean menuMusic) {
		retrorama$menuMusic = menuMusic;
	}

	//? if <26.4-alpha {
	/*@Inject(
			method = "<init>",
			at = @At("TAIL")
	)
	private void checkIfMenuMusic(Identifier location, @Nullable String subtitle, CallbackInfo ci) {
		retrorama$menuMusic = location.getNamespace().equals(Identifier.DEFAULT_NAMESPACE) && location.getPath().equals("music.menu");
	}
	*///?}

	@ModifyReturnValue(
			method = "getSound",
			at = @At("RETURN")
	)
	private Sound replaceMenuMusic(Sound original) {
		if (!retrorama$menuMusic) return original;
		Sound replacement = RetroramaManager.pickMenuSound();
		return replacement != null ? replacement : original;
	}
}
