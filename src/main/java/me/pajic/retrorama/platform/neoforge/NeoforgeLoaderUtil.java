package me.pajic.retrorama.platform.neoforge;

//? if neoforge {

/*import me.pajic.retrorama.Retrorama;
import me.pajic.retrorama.platform.MultiLoaderUtil;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;

import java.nio.file.Path;

public class NeoforgeLoaderUtil implements MultiLoaderUtil {

	@Override
	public Path getConfigDir() {
		return FMLPaths.CONFIGDIR.get();
	}

	@Override
	public Path getGameDir() {
		return FMLPaths.GAMEDIR.get();
	}

	@Override
	public String getModVersion() {
		return ModList.get().getModContainerById(Retrorama.MOD_ID)
				.map(container -> container.getModInfo().getVersion().toString())
				.orElse("unknown");
	}

	@Override
	public String getMinecraftVersion() {
		return ModList.get().getModContainerById("minecraft")
				.map(container -> container.getModInfo().getVersion().toString())
				.orElse("");
	}
}
*///?}
