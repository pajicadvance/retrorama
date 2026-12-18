package me.pajic.retrorama.core;

import me.pajic.retrorama.Retrorama;
import me.pajic.retrorama.gui.classic.ClassicLogo;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class ClassicAssets {

	public static final String TEXTURE_PREFIX = "textures/classic/";
	public static final String STONE_SUFFIX = "_stone_";
	private static final int TERRAIN_TILES = 16;
	private static final int STONE_INDEX = 1;
	private static final int THUMBNAIL_WIDTH = 256;
	private static final int THUMBNAIL_HEIGHT = 144;
	private static final int SCREEN_WIDTH = 427;
	private static final int TILE = 32;
	private static final float BACKGROUND_BRIGHTNESS = 0.25F;
	private static final double LOGO_FILL = 0.8;
	private static final double LOGO_CENTER_Y = 0.58;

	public static Identifier backgroundTexture(RetroVersion version) {
		return Retrorama.id(TEXTURE_PREFIX + version.classic().background().hash() + ".png");
	}

	public static Identifier logoTexture(RetroVersion version) {
		return Retrorama.id(TEXTURE_PREFIX + version.logo().hash() + ".png");
	}

	public static Identifier stoneTexture(RetroVersion version, ClassicLogo.Shade shade) {
		return Retrorama.id(TEXTURE_PREFIX + stoneName(version.classic().terrain().hash(), shade) + ".png");
	}

	public static String stoneName(String terrainHash, ClassicLogo.Shade shade) {
		return terrainHash + STONE_SUFFIX + shade.percent();
	}

	public static void deriveStones(Path terrain, Map<ClassicLogo.Shade, Path> targets) throws IOException {
		BufferedImage atlas = ImageIO.read(terrain.toFile());
		if (atlas == null) throw new IOException("Unreadable terrain atlas " + terrain);
		int size = atlas.getWidth() / TERRAIN_TILES;
		if (size <= 0 || atlas.getHeight() < size) throw new IOException("Unexpected terrain atlas size");
		for (Map.Entry<ClassicLogo.Shade, Path> entry : targets.entrySet()) {
			float brightness = entry.getKey().brightness;
			BufferedImage stone = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
			for (int y = 0; y < size; y++) {
				for (int x = 0; x < size; x++) {
					int argb = atlas.getRGB(STONE_INDEX * size + x, y);
					int red = shade(argb >> 16 & 0xFF, brightness);
					int green = shade(argb >> 8 & 0xFF, brightness);
					int blue = shade(argb & 0xFF, brightness);
					stone.setRGB(x, y, 0xFF000000 | red << 16 | green << 8 | blue);
				}
			}
			write(stone, entry.getValue());
		}
	}

	private static int shade(int channel, float brightness) {
		float lit = channel / 255.0F * brightness;
		return Math.min(255, Math.round((lit + lit * lit) * 255.0F));
	}

	public static void thumbnail(Path background, Map<ClassicLogo.Shade, Path> stones, Path target) throws IOException {
		BufferedImage dirt = ImageIO.read(background.toFile());
		if (dirt == null) throw new IOException("Unreadable classic background");
		Map<ClassicLogo.Shade, BufferedImage> textures = new EnumMap<>(ClassicLogo.Shade.class);
		for (Map.Entry<ClassicLogo.Shade, Path> entry : stones.entrySet()) {
			BufferedImage texture = ImageIO.read(entry.getValue().toFile());
			if (texture == null) throw new IOException("Unreadable classic stone texture");
			textures.put(entry.getKey(), texture);
		}
		BufferedImage image = new BufferedImage(THUMBNAIL_WIDTH, THUMBNAIL_HEIGHT, BufferedImage.TYPE_INT_ARGB);
		double scale = (double) THUMBNAIL_WIDTH / SCREEN_WIDTH;
		for (int y = 0; y < THUMBNAIL_HEIGHT; y++) {
			for (int x = 0; x < THUMBNAIL_WIDTH; x++) {
				double guiX = x / scale % TILE / TILE;
				double guiY = y / scale % TILE / TILE;
				int argb = dirt.getRGB((int) (guiX * dirt.getWidth()), (int) (guiY * dirt.getHeight()));
				image.setRGB(x, y, multiply(argb, BACKGROUND_BRIGHTNESS));
			}
		}
		List<ClassicLogo.Shadow> shadows = new ArrayList<>();
		List<ClassicLogo.Quad> faces = new ArrayList<>();
		ClassicLogo.landed().build(SCREEN_WIDTH, 0.0F, new ClassicLogo.Sink() {
			@Override
			public void shadow(ClassicLogo.Shadow shadow) {
				shadows.add(shadow);
			}

			@Override
			public void face(ClassicLogo.Quad quad) {
				faces.add(quad);
			}
		});
		double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
		List<ClassicLogo.Quad> all = new ArrayList<>(faces);
		for (ClassicLogo.Shadow shadow : shadows) all.add(shadow.quad());
		for (ClassicLogo.Quad quad : all) {
			for (int i = 0; i < 4; i++) {
				minX = Math.min(minX, quad.x()[i]);
				maxX = Math.max(maxX, quad.x()[i]);
				minY = Math.min(minY, quad.y()[i]);
				maxY = Math.max(maxY, quad.y()[i]);
			}
		}
		double fit = THUMBNAIL_WIDTH * LOGO_FILL / Math.max(maxX - minX, 1.0);
		double offsetX = (THUMBNAIL_WIDTH - (maxX - minX) * fit) / 2.0 - minX * fit;
		double offsetY = THUMBNAIL_HEIGHT * LOGO_CENTER_Y - (maxY - minY) * fit / 2.0 - minY * fit;
		for (ClassicLogo.Shadow shadow : shadows) {
			double[] xs = transform(shadow.quad().x(), fit, offsetX);
			double[] ys = transform(shadow.quad().y(), fit, offsetY);
			float keep = 1.0F - ClassicLogo.shadowAlpha(shadow.opacity());
			for (int y = 0; y < THUMBNAIL_HEIGHT; y++) {
				double[] span = span(xs, ys, null, null, y + 0.5);
				if (span == null) continue;
				for (int x = Math.max((int) Math.round(span[0]), 0); x < Math.min((int) Math.round(span[1]), THUMBNAIL_WIDTH); x++) {
					image.setRGB(x, y, multiply(image.getRGB(x, y), keep));
				}
			}
		}
		for (ClassicLogo.Quad quad : faces) {
			BufferedImage texture = textures.get(quad.shade());
			double[] xs = transform(quad.x(), fit, offsetX);
			double[] ys = transform(quad.y(), fit, offsetY);
			for (int y = 0; y < THUMBNAIL_HEIGHT; y++) {
				double[] span = span(xs, ys, quad.u(), quad.v(), y + 0.5);
				if (span == null) continue;
				double length = Math.max(span[1] - span[0], 1.0E-6);
				for (int x = Math.max((int) Math.round(span[0]), 0); x < Math.min((int) Math.round(span[1]), THUMBNAIL_WIDTH); x++) {
					double t = Math.clamp((x + 0.5 - span[0]) / length, 0.0, 1.0);
					double u = span[2] + (span[4] - span[2]) * t;
					double v = span[3] + (span[5] - span[3]) * t;
					int tx = Math.clamp((int) (u * texture.getWidth()), 0, texture.getWidth() - 1);
					int ty = Math.clamp((int) (v * texture.getHeight()), 0, texture.getHeight() - 1);
					image.setRGB(x, y, texture.getRGB(tx, ty) | 0xFF000000);
				}
			}
		}
		write(image, target);
	}

	private static double[] transform(double[] values, double scale, double offset) {
		double[] result = new double[values.length];
		for (int i = 0; i < values.length; i++) result[i] = values[i] * scale + offset;
		return result;
	}

	public static @Nullable double[] span(double[] xs, double[] ys, @Nullable double[] us, @Nullable double[] vs, double row) {
		double left = Double.MAX_VALUE, right = -Double.MAX_VALUE;
		double leftU = 0, leftV = 0, rightU = 0, rightV = 0;
		int count = xs.length;
		for (int i = 0; i < count; i++) {
			int j = (i + 1) % count;
			double y0 = ys[i], y1 = ys[j];
			if ((row >= y0 && row < y1) || (row >= y1 && row < y0)) {
				double t = (row - y0) / (y1 - y0);
				double x = xs[i] + (xs[j] - xs[i]) * t;
				double u = us == null ? 0 : us[i] + (us[j] - us[i]) * t;
				double v = vs == null ? 0 : vs[i] + (vs[j] - vs[i]) * t;
				if (x < left) {
					left = x;
					leftU = u;
					leftV = v;
				}
				if (x > right) {
					right = x;
					rightU = u;
					rightV = v;
				}
			}
		}
		return left <= right ? new double[]{left, right, leftU, leftV, rightU, rightV} : null;
	}

	private static int multiply(int argb, float factor) {
		int r = Math.round((argb >> 16 & 0xFF) * factor);
		int g = Math.round((argb >> 8 & 0xFF) * factor);
		int b = Math.round((argb & 0xFF) * factor);
		return 0xFF000000 | r << 16 | g << 8 | b;
	}

	static void write(BufferedImage image, Path target) throws IOException {
		Files.createDirectories(target.getParent());
		Path temp = Files.createTempFile(target.getParent(), target.getFileName().toString(), ".tmp");
		try {
			if (!ImageIO.write(image, "png", temp.toFile())) throw new IOException("No PNG writer available");
			Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} finally {
			Files.deleteIfExists(temp);
		}
	}
}
