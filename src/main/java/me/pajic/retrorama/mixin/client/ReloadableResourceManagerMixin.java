package me.pajic.retrorama.mixin.client;

import me.pajic.retrorama.core.RetroramaManager;
import me.pajic.retrorama.core.RetroramaPack;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.List;

@Mixin(ReloadableResourceManager.class)
public class ReloadableResourceManagerMixin {

	@Shadow @Final private PackType type;

	@ModifyVariable(
			method = "createReload",
			at = @At("HEAD"),
			argsOnly = true
	)
	private List<PackResources> addRetroramaPack(List<PackResources> resourcePacks) {
		if (type != PackType.CLIENT_RESOURCES) return resourcePacks;
		RetroramaManager.onResourceReload();
		return RetroramaPack.insertInto(resourcePacks);
	}
}
