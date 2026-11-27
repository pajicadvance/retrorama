package me.pajic.retrorama.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import me.pajic.retrorama.Retrorama;
import me.pajic.retrorama.config.RetroramaConfig;
import me.pajic.retrorama.core.RetroVersion.Track;
import me.pajic.retrorama.platform.MultiLoaderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.valueproviders.ConstantFloat;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

public final class RetroramaManager {

	private static final String PANORAMA_PATH = "textures/gui/title/background/panorama";
	private static final long PANORAMA_WAIT_SECONDS = 10;
	private static final String SHARED_TRACK_PREFIX = "music/menu/";
	private static final String VANILLA_PACK_ID = "vanilla";
	private static final Random RANDOM = new Random();

	private static boolean initialized;
	private static boolean inWorld;
	private static RetroramaConfig config;
	private static volatile VersionCatalog catalog;
	private static AssetCache cache;
	private static volatile @Nullable RetroVersion active;
	private static volatile @Nullable String currentVersionId;
	private static volatile CompletableFuture<Boolean> activePanorama = CompletableFuture.completedFuture(false);

	public static synchronized void init() {
		if (initialized) return;
		initialized = true;
		config = RetroramaConfig.load();
		Path root = MultiLoaderUtil.INSTANCE.getGameDir().resolve(Retrorama.MOD_ID);
		VersionCatalog bundled = VersionCatalog.bundled();
		RemoteCatalog remote = new RemoteCatalog(root.resolve("versions.json"));
		VersionCatalog cached = remote.loadCached();
		catalog = cached != null && cached.revision() >= bundled.revision() ? cached : bundled;
		currentVersionId = findCurrentVersion(catalog);
		Retrorama.LOGGER.info("Running Minecraft {}, matching panorama entry: {}", MultiLoaderUtil.INSTANCE.getMinecraftVersion(), currentVersionId == null ? "none" : currentVersionId);
		cache = new AssetCache(root.resolve("objects"));
		select(pickRandom(null));
		if (remote.isStale()) remote.refresh(cache, RetroramaManager::onRemoteCatalog);
	}

	private static void onRemoteCatalog(VersionCatalog updated) {
		if (updated.revision() <= catalog.revision()) return;
		Retrorama.LOGGER.info("Updated version catalog to revision {}", updated.revision());
		catalog = updated;
		currentVersionId = findCurrentVersion(updated);
	}

	private static @Nullable String findCurrentVersion(VersionCatalog catalog) {
		String minecraft = MultiLoaderUtil.INSTANCE.getMinecraftVersion();
		if (minecraft.isEmpty()) return null;
		for (RetroVersion version : catalog.versions()) {
			if (compareVersions(version.first(), minecraft) <= 0 && compareVersions(minecraft, version.last()) <= 0) return version.id();
		}
		return null;
	}

	private static int compareVersions(String a, String b) {
		String[] left = a.split("[.+ -]");
		String[] right = b.split("[.+ -]");
		for (int i = 0; i < Math.max(left.length, right.length); i++) {
			int l = i < left.length ? leadingNumber(left[i]) : 0;
			int r = i < right.length ? leadingNumber(right[i]) : 0;
			if (l != r) return Integer.compare(l, r);
		}
		return 0;
	}

	private static int leadingNumber(String part) {
		int end = 0;
		while (end < part.length() && end < 9 && Character.isDigit(part.charAt(end))) end++;
		return end == 0 ? -1 : Integer.parseInt(part.substring(0, end));
	}

	public static boolean isCurrent(RetroVersion version) {
		return version.id().equals(currentVersionId);
	}

	@Nullable
	public static byte[] underlyingPanoramaFace() {
		return RetroramaPack.bypass(() -> {
			Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(panoramaFaceLocation(0));
			if (resource.isEmpty()) return null;
			try (InputStream stream = resource.get().open()) {
				return stream.readAllBytes();
			} catch (IOException e) {
				return null;
			}
		});
	}

	public static @Nullable String langJson(String languageCode) {
		if (!languageCode.matches("[a-z0-9_]{1,16}")) return null;
		JsonObject json = new JsonObject();
		try (InputStream stream = RetroramaManager.class.getResourceAsStream("/assets/" + Retrorama.MOD_ID + "/lang/" + languageCode + ".json")) {
			if (stream != null) {
				JsonElement bundled = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
				if (bundled.isJsonObject()) bundled.getAsJsonObject().entrySet().forEach(entry -> json.add(entry.getKey(), entry.getValue()));
			}
		} catch (IOException | JsonParseException e) {
			Retrorama.LOGGER.warn("Failed to read language file {}: {}", languageCode, e.toString());
		}
		if (languageCode.equals("en_us")) {
			catalog.titles().forEach((name, title) -> {
				String key = Retrorama.MOD_ID + "." + name.replace('/', '.');
				if (!json.has(key)) json.addProperty(key, title);
			});
		}
		return json.isEmpty() ? null : json.toString();
	}

	public static RetroramaConfig config() {
		return config;
	}

	public static List<RetroVersion> versions() {
		return catalog.versions();
	}

	public static AssetCache cache() {
		return cache;
	}

	public static @Nullable RetroVersion active() {
		return active;
	}

	public static Identifier panoramaFaceLocation(int face) {
		return Identifier.withDefaultNamespace(PANORAMA_PATH + "_" + face + ".png");
	}

	public static Identifier panoramaLocation() {
		return Identifier.withDefaultNamespace(PANORAMA_PATH);
	}

	private static @Nullable RetroVersion pickRandom(@Nullable RetroVersion exclude) {
		List<RetroVersion> enabled = new ArrayList<>();
		for (RetroVersion version : catalog.versions()) {
			if (config.isEnabled(version.id())) enabled.add(version);
		}
		if (enabled.size() > 1 && exclude != null) enabled.remove(exclude);
		if (enabled.isEmpty()) return null;
		return enabled.get(RANDOM.nextInt(enabled.size()));
	}

	private static void select(@Nullable RetroVersion version) {
		active = version;
		Retrorama.debugLog("Selected panorama {}", version == null ? "vanilla" : version.id());
		if (version == null) {
			activePanorama = CompletableFuture.completedFuture(false);
			return;
		}
		activePanorama = fetchPanorama(version);
		if (config.matchingMusic) activePanorama.whenComplete((r, t) -> prefetchTrack(version));
	}

	public static CompletableFuture<Boolean> fetchPanorama(RetroVersion version) {
		if (isCurrent(version)) return CompletableFuture.completedFuture(true);
		CompletableFuture<?>[] futures = new CompletableFuture<?>[version.panorama().size()];
		for (int face = 0; face < futures.length; face++) {
			futures[face] = cache.fetch(version.panorama().get(face), panoramaFaceLocation(face));
		}
		return CompletableFuture.allOf(futures).handle((r, throwable) -> throwable == null);
	}

	public static CompletableFuture<Path> fetchPreviewFace(RetroVersion version) {
		return cache.fetch(version.panorama().getFirst(), panoramaFaceLocation(0));
	}

	public static @Nullable Path panoramaFace(int face, boolean wait) {
		RetroVersion version = active;
		if (version == null || isCurrent(version) || face < 0 || face >= version.panorama().size()) return null;
		if (wait) {
			try {
				activePanorama.get(PANORAMA_WAIT_SECONDS, TimeUnit.SECONDS);
			} catch (Exception e) {
				Retrorama.LOGGER.warn("Panorama for {} is not ready, using the default one", version.id());
			}
		}
		RetroVersion.Asset asset = version.panorama().get(face);
		return cache.isCached(asset) ? cache.path(asset.hash()) : null;
	}

	public static @Nullable Component panoramaOverride() {
		return RetroramaPack.bypass(() -> {
			ResourceManager resourceManager = Minecraft.getInstance().getResourceManager();
			for (int face = 0; face < 6; face++) {
				Optional<Resource> resource = resourceManager.getResource(panoramaFaceLocation(face));
				if (resource.isEmpty()) continue;
				String packId = resource.get().sourcePackId();
				if (!packId.equals(RetroramaPack.ID) && !packId.equals(VANILLA_PACK_ID)) return resource.get().source().location().title();
			}
			return null;
		});
	}

	public static Path previewsDir() {
		return MultiLoaderUtil.INSTANCE.getGameDir().resolve(Retrorama.MOD_ID).resolve("previews");
	}

	public static @Nullable Path previewFile(String name) {
		if (!name.matches("[0-9a-f]{40}")) return null;
		Path path = previewsDir().resolve(name + ".png");
		return Files.isRegularFile(path) ? path : null;
	}

	public static @Nullable Path trackFile(String name) {
		RetroVersion version = active;
		if (version != null) {
			for (Track track : version.music()) {
				if (track.name().equals(name) && cache.isCached(track.asset())) return cache.path(track.hash());
			}
		}
		for (RetroVersion other : catalog.versions()) {
			for (Track track : other.music()) {
				if (track.name().equals(name) && cache.isCached(track.asset())) return cache.path(track.hash());
			}
		}
		return null;
	}

	public static @Nullable Sound pickMenuSound() {
		RetroVersion version = active;
		if (version == null || !config.matchingMusic) return null;
		List<Track> available = new ArrayList<>();
		for (Track track : playableTracks(version)) {
			if (cache.isCached(track.asset())) available.add(track);
		}
		prefetchTrack(version);
		Track track = pickWeighted(available);
		if (track == null) return null;
		Retrorama.debugLog("Playing {} from {}", track.name(), version.id());
		return new Sound(
				Retrorama.id(track.name()),
				ConstantFloat.of(track.volume()),
				ConstantFloat.of(1.0F),
				1,
				Sound.Type.FILE,
				true,
				false,
				16
		);
	}

	private static void prefetchTrack(RetroVersion version) {
		List<Track> missing = new ArrayList<>();
		for (Track track : playableTracks(version)) {
			RetroVersion.Asset asset = track.asset();
			if (cache.isPending(asset)) return;
			if (!cache.isCached(asset)) missing.add(track);
		}
		Track track = pickWeighted(missing);
		if (track != null) cache.fetch(track.asset(), Identifier.withDefaultNamespace("sounds/" + track.name() + ".ogg"));
	}

	private static List<Track> playableTracks(RetroVersion version) {
		if (!config.exclusiveMusicOnly) return version.music();
		List<Track> exclusive = new ArrayList<>();
		for (Track track : version.music()) {
			if (!track.name().startsWith(SHARED_TRACK_PREFIX)) exclusive.add(track);
		}
		return exclusive.isEmpty() ? version.music() : exclusive;
	}

	private static @Nullable Track pickWeighted(List<Track> tracks) {
		int total = 0;
		for (Track track : tracks) total += Math.max(track.weight(), 1);
		if (total == 0) return null;
		int index = RANDOM.nextInt(total);
		for (Track track : tracks) {
			index -= Math.max(track.weight(), 1);
			if (index < 0) return track;
		}
		return null;
	}

	public static void onClientTick(boolean hasLevel) {
		if (hasLevel) {
			inWorld = true;
		} else if (inWorld) {
			inWorld = false;
			if (config.shuffleOnWorldExit) shuffle();
		}
	}

	public static void shuffle() {
		select(pickRandom(active));
		applyLive(true);
	}

	public static boolean applyConfig(RetroramaConfig updated) {
		boolean musicChanged = updated.matchingMusic != config.matchingMusic || updated.exclusiveMusicOnly != config.exclusiveMusicOnly;
		config = updated;
		config.save();
		RetroVersion current = active;
		boolean needsNew = current == null ? pickRandom(null) != null : !config.isEnabled(current.id());
		if (needsNew) {
			select(pickRandom(current));
			applyLive(true);
			return true;
		}
		if (musicChanged) {
			if (current != null && config.matchingMusic) prefetchTrack(current);
			applyLive(false);
		}
		return false;
	}

	private static void applyLive(boolean panorama) {
		Minecraft minecraft = Minecraft.getInstance();
		minecraft.getMusicManager().stopPlaying();
		if (panorama) activePanorama.thenRunAsync(PanoramaReloader::reload, minecraft);
	}
}
