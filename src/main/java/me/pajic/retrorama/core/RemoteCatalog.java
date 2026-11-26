package me.pajic.retrorama.core;

import me.pajic.retrorama.Retrorama;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.time.Instant;
import java.util.function.Consumer;

final class RemoteCatalog {

	private static final String URL = "https://raw.githubusercontent.com/pajicadvance/retrorama/main/src/main/resources/assets/retrorama/versions.json";
	private static final Duration REFRESH_INTERVAL = Duration.ofHours(24);
	private static final int MAX_BYTES = 1024 * 1024;

	private final Path file;

	RemoteCatalog(Path file) {
		this.file = file;
	}

	@Nullable VersionCatalog loadCached() {
		if (!Files.isRegularFile(file)) return null;
		try {
			return VersionCatalog.parse(Files.readString(file, StandardCharsets.UTF_8), "cached");
		} catch (IOException e) {
			Retrorama.LOGGER.warn("Failed to read the cached version catalog: {}", e.toString());
			return null;
		}
	}

	boolean isStale() {
		try {
			return !Files.isRegularFile(file) || Files.getLastModifiedTime(file).toInstant().isBefore(Instant.now().minus(REFRESH_INTERVAL));
		} catch (IOException e) {
			return true;
		}
	}

	void refresh(AssetCache cache, Consumer<VersionCatalog> onUpdate) {
		cache.fetchText(URL, MAX_BYTES).thenAccept(json -> {
			VersionCatalog catalog = VersionCatalog.parse(json, "remote");
			if (catalog == null) return;
			try {
				Files.createDirectories(file.getParent());
				Path temp = Files.createTempFile(file.getParent(), "versions", ".tmp");
				try {
					Files.writeString(temp, json, StandardCharsets.UTF_8);
					Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
				} finally {
					Files.deleteIfExists(temp);
				}
			} catch (IOException e) {
				Retrorama.LOGGER.warn("Failed to cache the version catalog: {}", e.toString());
			}
			onUpdate.accept(catalog);
		}).exceptionally(throwable -> {
			Retrorama.LOGGER.warn("Failed to update the version catalog: {}", throwable.toString());
			return null;
		});
	}
}
