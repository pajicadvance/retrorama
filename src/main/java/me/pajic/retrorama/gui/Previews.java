package me.pajic.retrorama.gui;

import com.mojang.blaze3d.platform.NativeImage;
import me.pajic.retrorama.Retrorama;
import me.pajic.retrorama.core.ClassicAssets;
import me.pajic.retrorama.core.RetroVersion;
import me.pajic.retrorama.core.RetroramaManager;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Set;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

public final class Previews {

	public static final int WIDTH = 256;
	public static final int HEIGHT = 144;

	private static final Set<String> READY = new HashSet<>();
	private static final Set<String> LOADING = new HashSet<>();
	private static final Set<String> FAILED = new HashSet<>();
	private static int generation;
	private static @Nullable String currentKey;
	@Nullable
	private static byte[] currentBytes;

	private static String key(RetroVersion version) {
		RetroVersion.Classic classic = version.classic();
		if (classic != null) return sha1(("classic:" + classic.background().hash() + ":" + classic.terrain().hash()).getBytes(StandardCharsets.UTF_8));
		if (!RetroramaManager.isCurrent(version)) return version.panorama().getFirst().hash();
		if (currentKey == null) {
			currentBytes = RetroramaManager.underlyingPanoramaFace();
			currentKey = currentBytes == null ? "missing" : sha1(currentBytes);
		}
		return currentKey;
	}

	private static String sha1(byte[] data) {
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(data));
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}

	public static Identifier location(RetroVersion version) {
		return Retrorama.id("textures/preview/" + key(version) + ".png");
	}

	public static boolean isReady(RetroVersion version) {
		String key = key(version);
		if (READY.contains(key)) return true;
		if (LOADING.contains(key) || FAILED.contains(key)) return false;
		if (RetroramaManager.previewFile(key) != null) {
			READY.add(key);
			return true;
		}
		load(version, key);
		return false;
	}

	public static boolean hasFailed(RetroVersion version) {
		return FAILED.contains(key(version));
	}

	private static void load(RetroVersion version, String key) {
		Minecraft minecraft = Minecraft.getInstance();
		int currentGeneration = generation;
		LOADING.add(key);
		Path target = RetroramaManager.previewsDir().resolve(key + ".png");
		CompletableFuture<Void> created;
		if (version.isClassic()) {
			created = RetroramaManager.fetchClassic(version).thenAcceptAsync(ready -> {
				if (!ready) throw new CompletionException(new IOException("Classic assets are unavailable"));
				try {
					ClassicAssets.thumbnail(RetroramaManager.classicBackground(version), RetroramaManager.classicStones(version), target);
				} catch (IOException e) {
					throw new CompletionException(e);
				}
			});
		} else {
			byte[] current = RetroramaManager.isCurrent(version) ? currentBytes : null;
			CompletableFuture<byte[]> source = current != null
					? CompletableFuture.completedFuture(current)
					: RetroramaManager.fetchPreviewFace(version).thenApply(Previews::readFile);
			created = source.thenAcceptAsync(data -> createThumbnail(data, target));
		}
		created.whenCompleteAsync((r, throwable) -> {
			if (currentGeneration != generation) return;
			LOADING.remove(key);
			if (throwable != null) {
				Retrorama.LOGGER.warn("Failed to create preview for {}: {}", version.id(), throwable.toString());
				FAILED.add(key);
			} else {
				READY.add(key);
			}
		}, minecraft);
	}

	private static byte[] readFile(Path path) {
		try {
			return Files.readAllBytes(path);
		} catch (IOException e) {
			throw new CompletionException(e);
		}
	}

	private static void createThumbnail(byte[] data, Path target) {
		try (NativeImage image = NativeImage.read(new ByteArrayInputStream(data))) {
			int width = image.getWidth();
			int height = Math.min(image.getHeight(), width * HEIGHT / WIDTH);
			int y = (image.getHeight() - height) / 2;
			try (NativeImage thumbnail = new NativeImage(WIDTH, HEIGHT, false)) {
				image.resizeSubRectTo(0, y, width, height, thumbnail);
				Files.createDirectories(target.getParent());
				Path temp = Files.createTempFile(target.getParent(), target.getFileName().toString(), ".tmp");
				try {
					thumbnail.writeToFile(temp);
					Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
				} finally {
					Files.deleteIfExists(temp);
				}
			}
		} catch (IOException e) {
			throw new CompletionException(e);
		}
	}

	public static void clear() {
		generation++;
		Minecraft minecraft = Minecraft.getInstance();
		for (String key : READY) {
			minecraft.getTextureManager().release(Retrorama.id("textures/preview/" + key + ".png"));
		}
		READY.clear();
		currentKey = null;
		currentBytes = null;
		LOADING.clear();
		FAILED.clear();
	}
}
