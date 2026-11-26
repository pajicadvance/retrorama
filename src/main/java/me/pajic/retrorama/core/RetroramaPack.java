package me.pajic.retrorama.core;

import me.pajic.retrorama.Retrorama;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
//? if <26.1
/*import net.minecraft.server.packs.AbstractPackResources;*/
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

//? if >=26.1
import net.minecraft.server.packs.metadata.MetadataSectionType;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.ArrayList;
import java.util.Optional;
import java.util.Set;

//? if >=26.1 {
public class RetroramaPack implements PackResources {
//?} else {
/*public class RetroramaPack extends AbstractPackResources {
*///?}

	private static final String PANORAMA_PREFIX = "textures/gui/title/background/panorama_";
	private static final String SOUNDS_PREFIX = "sounds/";
	private static final String SOUNDS_SUFFIX = ".ogg";
	private static final String PREVIEW_PREFIX = "textures/preview/";
	private static final String PREVIEW_SUFFIX = ".png";
	private static final String LANG_PATH = "lang/en_us.json";
	public static final String ID = Retrorama.MOD_ID + "_assets";
	private static final PackLocationInfo LOCATION = new PackLocationInfo(
			ID,
			Component.literal("Retrorama"),
			PackSource.BUILT_IN,
			Optional.empty()
	);

	public static List<PackResources> insertInto(List<PackResources> packs) {
		RetroramaManager.init();
		List<PackResources> result = new ArrayList<>(packs.size() + 1);
		result.addAll(packs);
		int index = Math.min(1, result.size());
		for (int i = 0; i < result.size(); i++) {
			if (result.get(i).packId().equals("vanilla")) index = i + 1;
		}
		result.add(index, new RetroramaPack());
		return result;
	}

	@Override
	public @Nullable IoSupplier<InputStream> getRootResource(@NotNull String... path) {
		return null;
	}

	@Override
	public @Nullable IoSupplier<InputStream> getResource(@NotNull PackType type, @NotNull Identifier location) {
		if (type != PackType.CLIENT_RESOURCES) return null;
		if (location.getNamespace().equals(Retrorama.MOD_ID) && location.getPath().equals(LANG_PATH)) {
			byte[] titles = RetroramaManager.titlesJson().getBytes(StandardCharsets.UTF_8);
			return () -> new ByteArrayInputStream(titles);
		}
		Path path = resolve(location);
		return path == null ? null : IoSupplier.create(path);
	}

	//? if <26.1 {
	/*private RetroramaPack() {
		super(LOCATION);
	}
	*///?}

	private static @Nullable Path resolve(Identifier location) {
		if (AssetCache.isDownloaderThread()) return null;
		String path = location.getPath();
		if (location.getNamespace().equals(Identifier.DEFAULT_NAMESPACE)) {
			if (path.length() == PANORAMA_PREFIX.length() + 5 && path.startsWith(PANORAMA_PREFIX) && path.endsWith(".png")) {
				int face = path.charAt(PANORAMA_PREFIX.length()) - '0';
				return RetroramaManager.panoramaFace(face, !isRenderThread());
			}
		} else if (location.getNamespace().equals(Retrorama.MOD_ID)) {
			if (path.startsWith(SOUNDS_PREFIX) && path.endsWith(SOUNDS_SUFFIX)) {
				return RetroramaManager.trackFile(path.substring(SOUNDS_PREFIX.length(), path.length() - SOUNDS_SUFFIX.length()));
			}
			if (path.startsWith(PREVIEW_PREFIX) && path.endsWith(PREVIEW_SUFFIX)) {
				return RetroramaManager.previewFile(path.substring(PREVIEW_PREFIX.length(), path.length() - PREVIEW_SUFFIX.length()));
			}
		}
		return null;
	}

	@SuppressWarnings("ConstantValue")
    private static boolean isRenderThread() {
		Minecraft minecraft = Minecraft.getInstance();
		return minecraft != null && minecraft.isSameThread();
	}

	@Override
	public void listResources(@NotNull PackType type, @NotNull String namespace, @NotNull String path, @NotNull ResourceOutput output) {
	}

	@Override @NotNull
    public Set<String> getNamespaces(@NotNull PackType type) {
		return type == PackType.CLIENT_RESOURCES ? Set.of(Identifier.DEFAULT_NAMESPACE, Retrorama.MOD_ID) : Set.of();
	}

	//? if >=26.1 {
	@Override
	@Nullable
	public <T> T getMetadataSection(@NotNull MetadataSectionType<T> type) {
		return null;
	}

	@Override @NotNull
	public PackLocationInfo location() {
		return LOCATION;
	}
	//?}

	@Override
	public void close() {
	}
}
