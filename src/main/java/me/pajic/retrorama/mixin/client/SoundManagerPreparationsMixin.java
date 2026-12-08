package me.pajic.retrorama.mixin.client;

//? if >=26.4-alpha {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import me.pajic.retrorama.util.MenuMusicEvent;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.injection.At;

import org.spongepowered.asm.mixin.Mixin;

@Mixin(targets = "net.minecraft.client.sounds.SoundManager$Preparations")
public class SoundManagerPreparationsMixin {

	@ModifyExpressionValue(
			method = "handleRegistration",
			at = @At(
					value = "NEW",
					target = "net/minecraft/client/sounds/WeighedSoundEvents"
			)
	)
	private WeighedSoundEvents markMenuMusic(WeighedSoundEvents original, @Local(argsOnly = true) Identifier location) {
		((MenuMusicEvent) original).retrorama$setMenuMusic(
				location.getNamespace().equals(Identifier.DEFAULT_NAMESPACE) && location.getPath().equals("music.menu")
		);
		return original;
	}
}
//?}
