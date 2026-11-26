package me.pajic.retrorama.mixin.client;

import me.pajic.retrorama.core.RetroramaManager;
import me.pajic.retrorama.core.RetroramaPack;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.PackResources;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(Minecraft.class)
public class MinecraftMixin {

	@ModifyArg(
			method = {"<init>", "reloadResourcePacks"},
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/server/packs/resources/ReloadableResourceManager;createReload(Ljava/util/concurrent/Executor;Ljava/util/concurrent/Executor;Ljava/util/concurrent/CompletableFuture;Ljava/util/List;)Lnet/minecraft/server/packs/resources/ReloadInstance;"
			),
			index = 3
	)
	private List<PackResources> addRetroramaPack(List<PackResources> packs) {
		return RetroramaPack.insertInto(packs);
	}

	@Inject(
			method = "tick",
			at = @At("TAIL")
	)
	private void trackWorldExit(CallbackInfo ci) {
		RetroramaManager.onClientTick(((Minecraft) (Object) this).level != null);
	}
}
