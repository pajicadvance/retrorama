package me.pajic.retrorama.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import me.pajic.retrorama.Retrorama;
import me.pajic.retrorama.core.RetroVersion;
import me.pajic.retrorama.platform.MultiLoaderUtil;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public class RetroramaConfig {

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	public static final int MIN_SHUFFLE_MINUTES = 1;
	public static final int MAX_SHUFFLE_MINUTES = 60;

	public Set<String> disabledVersions = new LinkedHashSet<>();
	public Set<String> enabledExtras = new LinkedHashSet<>();
	public Map<String, Set<String>> customTracks = new LinkedHashMap<>();
	public boolean matchingMusic = true;
	public boolean exclusiveMusicOnly = false;
	public boolean optionsButton = true;
	public boolean shuffleOnWorldExit = true;
	public boolean shuffleOnReload = false;
	public boolean shuffleOnTimer = false;
	public int shuffleMinutes = 10;

	private static Path path() {
		return MultiLoaderUtil.INSTANCE.getConfigDir().resolve(Retrorama.MOD_ID + ".json");
	}

	public static RetroramaConfig load() {
		Path path = path();
		if (Files.isRegularFile(path)) {
			try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
				RetroramaConfig config = GSON.fromJson(reader, RetroramaConfig.class);
				if (config != null) {
					if (config.disabledVersions == null) config.disabledVersions = new LinkedHashSet<>();
					if (config.enabledExtras == null) config.enabledExtras = new LinkedHashSet<>();
					if (config.customTracks == null) config.customTracks = new LinkedHashMap<>();
					config.customTracks.values().removeIf(Objects::isNull);
					config.shuffleMinutes = Math.clamp(config.shuffleMinutes, MIN_SHUFFLE_MINUTES, MAX_SHUFFLE_MINUTES);
					return config;
				}
			} catch (IOException | JsonParseException e) {
				Retrorama.LOGGER.error("Failed to read config, using defaults", e);
			}
		}
		RetroramaConfig config = new RetroramaConfig();
		config.save();
		return config;
	}

	public void save() {
		Path path = path();
		try {
			Files.createDirectories(path.getParent());
			try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
				GSON.toJson(this, writer);
			}
		} catch (IOException e) {
			Retrorama.LOGGER.error("Failed to save config", e);
		}
	}

	public boolean isEnabled(RetroVersion version) {
		return version.optIn() ? enabledExtras.contains(version.id()) : !disabledVersions.contains(version.id());
	}

	public void setEnabled(RetroVersion version, boolean enabled) {
		if (version.optIn()) {
			if (enabled) enabledExtras.add(version.id());
			else enabledExtras.remove(version.id());
		} else {
			if (enabled) disabledVersions.remove(version.id());
			else disabledVersions.add(version.id());
		}
	}

	public Set<String> customTracks(String versionId) {
		return customTracks.computeIfAbsent(versionId, id -> new LinkedHashSet<>());
	}

	public void forget(String versionId) {
		enabledExtras.remove(versionId);
		customTracks.remove(versionId);
	}

	public RetroramaConfig copy() {
		RetroramaConfig copy = new RetroramaConfig();
		copy.disabledVersions = new LinkedHashSet<>(disabledVersions);
		copy.enabledExtras = new LinkedHashSet<>(enabledExtras);
		customTracks.forEach((id, tracks) -> copy.customTracks.put(id, new LinkedHashSet<>(tracks)));
		copy.matchingMusic = matchingMusic;
		copy.exclusiveMusicOnly = exclusiveMusicOnly;
		copy.optionsButton = optionsButton;
		copy.shuffleOnWorldExit = shuffleOnWorldExit;
		copy.shuffleOnReload = shuffleOnReload;
		copy.shuffleOnTimer = shuffleOnTimer;
		copy.shuffleMinutes = shuffleMinutes;
		return copy;
	}
}
