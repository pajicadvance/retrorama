package me.pajic.retrorama.gui;

import com.mojang.blaze3d.platform.NativeImage;
import me.pajic.retrorama.Retrorama;
import me.pajic.retrorama.core.RetroVersion;
import me.pajic.retrorama.core.RetroramaManager;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CompletionException;

public final class Previews {

	public static final int WIDTH = 256;
	public static final int HEIGHT = 144;

	private static final Set<String> READY = new HashSet<>();
	private static final Set<String> LOADING = new HashSet<>();
	private static final Set<String> FAILED = new HashSet<>();
	private static int generation;

	private static String key(RetroVersion version) {
		return version.panorama().getFirst().hash();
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
		RetroramaManager.fetchPreviewFace(version)
				.thenAcceptAsync(face -> createThumbnail(face, RetroramaManager.previewsDir().resolve(key + ".png")))
				.whenCompleteAsync((r, throwable) -> {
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

	private static void createThumbnail(Path face, Path target) {
		try (InputStream stream = Files.newInputStream(face); NativeImage image = NativeImage.read(stream)) {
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
		LOADING.clear();
		FAILED.clear();
	}
}
