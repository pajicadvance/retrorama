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
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceProvider;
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
import java.util.function.Supplier;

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
	private static final String LANG_PREFIX = "lang/";
	private static final String LANG_SUFFIX = ".json";
	public static final String ID = Retrorama.MOD_ID + "_assets";
	private static final PackLocationInfo LOCATION = new PackLocationInfo(
			ID,
			Component.literal("Retrorama"),
			PackSource.BUILT_IN,
			Optional.empty()
	);
	private static final RetroramaPack INSTANCE = new RetroramaPack();
	private static final ThreadLocal<Boolean> BYPASS = ThreadLocal.withInitial(() -> false);

	public static List<PackResources> insertInto(List<PackResources> packs) {
		RetroramaManager.init();
		if (packs.contains(INSTANCE)) return packs;
		List<PackResources> result = new ArrayList<>(packs.size() + 1);
		result.addAll(packs);
		result.add(INSTANCE);
		return result;
	}

	@Override
	public @Nullable IoSupplier<InputStream> getRootResource(@NotNull String... path) {
		return null;
	}

	@Override
	public @Nullable IoSupplier<InputStream> getResource(@NotNull PackType type, @NotNull Identifier location) {
		if (type != PackType.CLIENT_RESOURCES) return null;
		String locationPath = location.getPath();
		if (location.getNamespace().equals(Retrorama.MOD_ID) && locationPath.startsWith(LANG_PREFIX) && locationPath.endsWith(LANG_SUFFIX)) {
			String json = RetroramaManager.langJson(locationPath.substring(LANG_PREFIX.length(), locationPath.length() - LANG_SUFFIX.length()));
			if (json == null) return null;
			byte[] data = json.getBytes(StandardCharsets.UTF_8);
			return () -> new ByteArrayInputStream(data);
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
		if (AssetCache.isDownloaderThread() || BYPASS.get()) return null;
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
			if (path.startsWith(ClassicAssets.TEXTURE_PREFIX) && path.endsWith(PREVIEW_SUFFIX)) {
				return RetroramaManager.classicFile(path.substring(ClassicAssets.TEXTURE_PREFIX.length(), path.length() - PREVIEW_SUFFIX.length()));
			}
		}
		return null;
	}

	public static <T> T bypass(Supplier<T> action) {
		boolean previous = BYPASS.get();
		BYPASS.set(true);
		try {
			return action.get();
		} finally {
			BYPASS.set(previous);
		}
	}

	public static ResourceProvider wrapSoundProvider(ResourceProvider original) {
		return location -> {
			if (location.getNamespace().equals(Retrorama.MOD_ID)) {
				IoSupplier<InputStream> supplier = INSTANCE.getResource(PackType.CLIENT_RESOURCES, location);
				if (supplier != null) return Optional.of(new Resource(INSTANCE, supplier));
			}
			return original.getResource(location);
		};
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
