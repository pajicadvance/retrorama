package me.pajic.retrorama.platform;

//$ loader_util_import
import me.pajic.retrorama.platform.fabric.FabricLoaderUtil;

import java.nio.file.Path;

public interface MultiLoaderUtil {
	MultiLoaderUtil INSTANCE = /*$ loader_util_inst*/ new FabricLoaderUtil();

	Path getConfigDir();
	Path getGameDir();
	String getModVersion();
	String getMinecraftVersion();
}
