package me.pajic.retrorama.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import me.pajic.retrorama.Retrorama;
import me.pajic.retrorama.platform.MultiLoaderUtil;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;

public class RetroramaConfig {

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	public Set<String> disabledVersions = new LinkedHashSet<>();
	public boolean matchingMusic = true;
	public boolean exclusiveMusicOnly = false;
	public boolean optionsButton = true;
	public boolean shuffleOnWorldExit = true;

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

	public boolean isEnabled(String versionId) {
		return !disabledVersions.contains(versionId);
	}

	public void setEnabled(String versionId, boolean enabled) {
		if (enabled) disabledVersions.remove(versionId);
		else disabledVersions.add(versionId);
	}

	public RetroramaConfig copy() {
		RetroramaConfig copy = new RetroramaConfig();
		copy.disabledVersions = new LinkedHashSet<>(disabledVersions);
		copy.matchingMusic = matchingMusic;
		copy.exclusiveMusicOnly = exclusiveMusicOnly;
		copy.optionsButton = optionsButton;
		copy.shuffleOnWorldExit = shuffleOnWorldExit;
		return copy;
	}
}
