package me.pajic.retrorama.core;

import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public record RetroVersion(String id, String first, String last, List<Asset> panorama, List<Track> music) {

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

	public Component label() {
		if (first.equals(last)) return Component.literal(first);
		return Component.translatable("retrorama.config.version_range", first, last);
	}
}
