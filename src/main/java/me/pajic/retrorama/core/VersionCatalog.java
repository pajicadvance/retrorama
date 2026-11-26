package me.pajic.retrorama.core;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import me.pajic.retrorama.Retrorama;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;

public final class VersionCatalog {

	private static final String PATH = "/assets/" + Retrorama.MOD_ID + "/versions.json";

	private final List<RetroVersion> versions;

	private VersionCatalog(List<RetroVersion> versions) {
		this.versions = List.copyOf(versions);
	}

	public static VersionCatalog load() {
		try (InputStream stream = VersionCatalog.class.getResourceAsStream(PATH)) {
			if (stream == null) throw new IOException("Missing " + PATH);
			try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
				Data data = new Gson().fromJson(reader, Data.class);
				return new VersionCatalog(data.versions());
			}
		} catch (IOException | JsonParseException e) {
			Retrorama.LOGGER.error("Failed to load version catalog", e);
			return new VersionCatalog(List.of());
		}
	}

	public List<RetroVersion> versions() {
		return versions;
	}

	public @Nullable RetroVersion byId(String id) {
		for (RetroVersion version : versions) {
			if (version.id().equals(id)) return version;
		}
		return null;
	}

	private record Data(List<RetroVersion> versions) {}
}
