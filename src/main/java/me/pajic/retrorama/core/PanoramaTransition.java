package me.pajic.retrorama.core;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.CompletableFuture;

public final class PanoramaTransition {

	private static final long FADE_MILLIS = 400;
	private static final long VISIBLE_WINDOW = 250;

	private static volatile long lastDrawn;
	private static @Nullable CompletableFuture<Boolean> pending;
	private static long fadeOutStart = -1;
	private static long fadeInStart = -1;

	public static void start(CompletableFuture<Boolean> ready) {
		pending = ready;
		ready.whenCompleteAsync((b, t) -> {
			if (pending != ready) return;
			long now = System.currentTimeMillis();
			if (now - lastDrawn > VISIBLE_WINDOW) {
				swap();
				return;
			}
			float current = alpha(now);
			fadeInStart = -1;
			fadeOutStart = now - (long) (current * FADE_MILLIS);
		}, Minecraft.getInstance());
	}

	public static void cancel() {
		pending = null;
		fadeOutStart = -1;
		fadeInStart = -1;
	}

	public static void tick() {
		if (pending == null || fadeOutStart < 0) return;
		long now = System.currentTimeMillis();
		if (now - fadeOutStart < FADE_MILLIS && now - lastDrawn <= VISIBLE_WINDOW) return;
		swap();
		fadeInStart = now;
	}

	private static void swap() {
		pending = null;
		fadeOutStart = -1;
		RetroramaManager.showActive();
		PanoramaReloader.reload();
	}

	private static float alpha(long now) {
		if (fadeOutStart >= 0) return Math.min(1.0F, (float) (now - fadeOutStart) / FADE_MILLIS);
		if (fadeInStart >= 0) {
			float alpha = 1.0F - (float) (now - fadeInStart) / FADE_MILLIS;
			if (alpha > 0.0F) return alpha;
			fadeInStart = -1;
		}
		return 0.0F;
	}

	public static void draw(GuiGraphicsExtractor graphics, int width, int height) {
		long now = System.currentTimeMillis();
		lastDrawn = now;
		float alpha = alpha(now);
		if (alpha > 0.0F) graphics.fill(0, 0, width, height, Math.round(alpha * 255.0F) << 24);
	}
}
