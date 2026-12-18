package me.pajic.retrorama.core;

import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public record RetroVersion(
		String id,
		String first,
		String last,
		List<Asset> panorama,
		List<Track> music,
		@Nullable String name,
		@Nullable Classic classic,
		@Nullable Asset logo,
		boolean optIn
) {

	public static final String CUSTOM_PREFIX = "custom/";

	public record Asset(String hash, long size, @Nullable Source source) {

		public Asset(String hash, long size) {
			this(hash, size, null);
		}
	}

	public record Source(String url, String entry) {}

	public record Track(String name, String hash, long size, float volume, int weight) {

		public Asset asset() {
			return new Asset(hash, size);
		}
	}

	public record Classic(Asset background, Asset terrain) {}

	public RetroVersion withOptIn(boolean optIn) {
		return new RetroVersion(id, first, last, panorama, music, name, classic, logo, optIn);
	}

	public boolean isClassic() {
		return classic != null;
	}

	public boolean isBlurred() {
		return optIn && classic == null && !isCustom();
	}

	public boolean isCustom() {
		return id.startsWith(CUSTOM_PREFIX);
	}

	public Component label() {
		if (name != null) return Component.literal(name);
		if (first.equals(last)) return Component.literal(first);
		return Component.translatable("retrorama.config.version_range", first, last);
	}
}
