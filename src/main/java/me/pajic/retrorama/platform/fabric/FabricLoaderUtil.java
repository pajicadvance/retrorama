package me.pajic.retrorama.platform.fabric;

//? if fabric {

import me.pajic.retrorama.Retrorama;
import me.pajic.retrorama.platform.MultiLoaderUtil;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Path;

public class FabricLoaderUtil implements MultiLoaderUtil {

	@Override
	public Path getConfigDir() {
		return FabricLoader.getInstance().getConfigDir();
	}

	@Override
	public Path getGameDir() {
		return FabricLoader.getInstance().getGameDir();
	}

	@Override
	public String getModVersion() {
		return FabricLoader.getInstance().getModContainer(Retrorama.MOD_ID)
				.map(container -> container.getMetadata().getVersion().getFriendlyString())
				.orElse("unknown");
	}

	@Override
	public String getMinecraftVersion() {
		return FabricLoader.getInstance().getModContainer("minecraft")
				.map(container -> container.getMetadata().getVersion().getFriendlyString())
				.orElse("");
	}
}
//?}
