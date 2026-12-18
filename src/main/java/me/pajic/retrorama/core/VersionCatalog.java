package me.pajic.retrorama.core;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import me.pajic.retrorama.Retrorama;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

public final class VersionCatalog {

	public static final int SCHEMA = 1;

	private static final String BUNDLED_PATH = "/assets/" + Retrorama.MOD_ID + "/versions.json";
	private static final Set<String> SOURCE_HOSTS = Set.of("piston-data.mojang.com", "launcher.mojang.com");
	private static final Pattern HASH = Pattern.compile("[0-9a-f]{40}");
	private static final Pattern VERSION_ID = Pattern.compile("[0-9A-Za-z._-]{1,32}");
	private static final Pattern TRACK_NAME = Pattern.compile("[a-z0-9_]+(/[a-z0-9_]+){0,4}");
	private static final Pattern ENTRY = Pattern.compile("[A-Za-z0-9_][A-Za-z0-9_./-]{0,199}");
	private static final long MAX_SIZE = 64L * 1024 * 1024;
	private static final int MAX_TITLE_LENGTH = 100;
	private static final int PANORAMA_FACES = 6;
	private static final int MAX_NAME_LENGTH = 48;

	private final int revision;
	private final List<RetroVersion> versions;
	private final List<RetroVersion> legacy;
	private final Map<String, String> titles;

	private VersionCatalog(int revision, List<RetroVersion> versions, List<RetroVersion> legacy, Map<String, String> titles) {
		this.revision = revision;
		this.versions = List.copyOf(versions);
		this.legacy = List.copyOf(legacy);
		this.titles = Map.copyOf(titles);
	}

	public static VersionCatalog bundled() {
		try (InputStream stream = VersionCatalog.class.getResourceAsStream(BUNDLED_PATH)) {
			if (stream == null) throw new IOException("Missing " + BUNDLED_PATH);
			VersionCatalog catalog = parse(new String(stream.readAllBytes(), StandardCharsets.UTF_8), "bundled");
			if (catalog != null) return catalog;
		} catch (IOException e) {
			Retrorama.LOGGER.error("Failed to load the bundled version catalog", e);
		}
		return new VersionCatalog(0, List.of(), List.of(), Map.of());
	}

	public static @Nullable VersionCatalog parse(String json, String origin) {
		Data data;
		try {
			data = new Gson().fromJson(json, Data.class);
		} catch (JsonParseException e) {
			Retrorama.LOGGER.warn("Ignoring {} version catalog: {}", origin, e.getMessage());
			return null;
		}
		if (data == null || data.schema() != SCHEMA || data.versions() == null) {
			Retrorama.LOGGER.warn("Ignoring {} version catalog: unsupported schema {}", origin, data == null ? "none" : data.schema());
			return null;
		}
		Set<String> ids = new HashSet<>();
		List<RetroVersion> versions = validEntries(data.versions(), ids, false, origin);
		List<RetroVersion> legacy = data.legacy() == null ? List.of() : validEntries(data.legacy(), ids, true, origin);
		if (versions.isEmpty()) {
			Retrorama.LOGGER.warn("Ignoring {} version catalog: no valid entries", origin);
			return null;
		}
		Map<String, String> titles = new LinkedHashMap<>();
		if (data.titles() != null) {
			data.titles().forEach((name, title) -> {
				if (name != null && title != null && TRACK_NAME.matcher(name).matches() && title.length() <= MAX_TITLE_LENGTH) {
					titles.put(name, title);
				}
			});
		}
		return new VersionCatalog(data.revision(), versions, legacy, titles);
	}

	private static List<RetroVersion> validEntries(List<RetroVersion> entries, Set<String> ids, boolean legacy, String origin) {
		List<RetroVersion> valid = new ArrayList<>();
		for (RetroVersion version : entries) {
			if (isValid(version, legacy) && ids.add(version.id())) {
				valid.add(version.withOptIn(legacy));
			} else {
				Retrorama.LOGGER.warn("Skipping invalid entry {} in {} version catalog", version == null ? "null" : version.id(), origin);
			}
		}
		return valid;
	}

	private static boolean isValid(@Nullable RetroVersion version, boolean legacy) {
		if (version == null || version.id() == null || version.first() == null || version.last() == null) return false;
		if (!VERSION_ID.matcher(version.id()).matches() || !VERSION_ID.matcher(version.first()).matches() || !VERSION_ID.matcher(version.last()).matches()) return false;
		if (version.id().startsWith(RetroVersion.CUSTOM_PREFIX)) return false;
		if (version.name() != null && (version.name().isBlank() || version.name().length() > MAX_NAME_LENGTH)) return false;
		if (version.panorama() == null) return false;
		RetroVersion.Classic classic = version.classic();
		if (classic != null) {
			if (!legacy || !version.panorama().isEmpty() || !isValid(classic.background()) || !isValid(classic.terrain())) return false;
		} else if (version.panorama().size() != PANORAMA_FACES) {
			return false;
		}
		for (RetroVersion.Asset asset : version.panorama()) {
			if (!isValid(asset)) return false;
		}
		if (version.logo() != null && (!legacy || classic != null || !isValid(version.logo()))) return false;
		if (version.music() == null) return false;
		for (RetroVersion.Track track : version.music()) {
			if (track == null || track.name() == null || !TRACK_NAME.matcher(track.name()).matches()) return false;
			if (!isValidHash(track.hash(), track.size())) return false;
			if (!Float.isFinite(track.volume()) || track.volume() < 0 || track.volume() > 1) return false;
			if (track.weight() < 1 || track.weight() > 100) return false;
		}
		return true;
	}

	private static boolean isValid(@Nullable RetroVersion.Asset asset) {
		if (asset == null || !isValidHash(asset.hash(), asset.size())) return false;
		RetroVersion.Source source = asset.source();
		if (source == null) return true;
		if (source.url() == null || source.entry() == null) return false;
		if (!ENTRY.matcher(source.entry()).matches() || source.entry().contains("..")) return false;
		try {
			URI uri = new URI(source.url());
			return "https".equals(uri.getScheme()) && uri.getHost() != null && SOURCE_HOSTS.contains(uri.getHost()) && uri.getPort() == -1 && uri.getUserInfo() == null;
		} catch (URISyntaxException e) {
			return false;
		}
	}

	@SuppressWarnings("BooleanMethodIsAlwaysInverted")
    private static boolean isValidHash(@Nullable String hash, long size) {
		return hash != null && HASH.matcher(hash).matches() && size > 0 && size <= MAX_SIZE;
	}

	public int revision() {
		return revision;
	}

	public List<RetroVersion> versions() {
		return versions;
	}

	public List<RetroVersion> legacy() {
		return legacy;
	}

	public Map<String, String> titles() {
		return titles;
	}

	private record Data(
			int schema,
			int revision,
			@Nullable Map<String, String> titles,
			@Nullable List<RetroVersion> versions,
			@Nullable List<RetroVersion> legacy
	) {}
}
