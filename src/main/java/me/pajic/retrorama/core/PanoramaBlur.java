package me.pajic.retrorama.core;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

public final class PanoramaBlur {

	private static final int SIZE = 256;
	private static final double SIGMA = 4.0;
	private static final int RADIUS = (int) Math.ceil(SIGMA * 3.0);
	private static final int PADDED = SIZE + RADIUS * 2;
	private static final double[][][] FACES = {
			{{-1, -1, 1}, {2, 0, 0}, {0, 2, 0}},
			{{1, -1, 1}, {0, 0, -2}, {0, 2, 0}},
			{{1, -1, -1}, {-2, 0, 0}, {0, 2, 0}},
			{{-1, -1, -1}, {0, 0, 2}, {0, 2, 0}},
			{{-1, -1, -1}, {2, 0, 0}, {0, 0, 2}},
			{{-1, 1, 1}, {2, 0, 0}, {0, 0, -2}}
	};

	public static void derive(List<Path> sources, List<Path> targets) throws IOException {
		if (sources.size() != FACES.length || targets.size() != FACES.length) throw new IOException("Panorama needs " + FACES.length + " faces");
		int[][] faces = new int[FACES.length][];
		for (int face = 0; face < FACES.length; face++) {
			BufferedImage original = ImageIO.read(sources.get(face).toFile());
			if (original == null) throw new IOException("Unreadable panorama face " + sources.get(face));
			faces[face] = resample(original);
		}
		float[] kernel = kernel();
		for (int face = 0; face < FACES.length; face++) {
			int[] pixels = pad(faces, face);
			pixels = pass(pixels, kernel, true);
			pixels = pass(pixels, kernel, false);
			int[] cropped = new int[SIZE * SIZE];
			for (int y = 0; y < SIZE; y++) System.arraycopy(pixels, (y + RADIUS) * PADDED + RADIUS, cropped, y * SIZE, SIZE);
			BufferedImage blurred = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
			blurred.setRGB(0, 0, SIZE, SIZE, cropped, 0, SIZE);
			ClassicAssets.write(blurred, targets.get(face));
		}
	}

	private static int[] pad(int[][] faces, int face) {
		int[] result = new int[PADDED * PADDED];
		double[][] basis = FACES[face];
		for (int y = 0; y < PADDED; y++) {
			int fy = y - RADIUS;
			for (int x = 0; x < PADDED; x++) {
				int fx = x - RADIUS;
				if (fx >= 0 && fx < SIZE && fy >= 0 && fy < SIZE) {
					result[y * PADDED + x] = faces[face][fy * SIZE + fx];
					continue;
				}
				double u = (fx + 0.5) / SIZE, v = (fy + 0.5) / SIZE;
				double[] direction = new double[3];
				for (int axis = 0; axis < 3; axis++) direction[axis] = basis[0][axis] + u * basis[1][axis] + v * basis[2][axis];
				result[y * PADDED + x] = sample(faces, direction);
			}
		}
		return result;
	}

	private static int sample(int[][] faces, double[] direction) {
		int axis = 0;
		for (int i = 1; i < 3; i++) if (Math.abs(direction[i]) > Math.abs(direction[axis])) axis = i;
		double scale = 1.0 / Math.abs(direction[axis]);
		double[] point = {direction[0] * scale, direction[1] * scale, direction[2] * scale};
		int face = switch (axis) {
			case 0 -> point[0] > 0 ? 1 : 3;
			case 1 -> point[1] > 0 ? 5 : 4;
			default -> point[2] > 0 ? 0 : 2;
		};
		double[][] basis = FACES[face];
		double u = 0, v = 0;
		for (int i = 0; i < 3; i++) {
			double offset = point[i] - basis[0][i];
			u += offset * basis[1][i] / 4.0;
			v += offset * basis[2][i] / 4.0;
		}
		return bilinear(faces[face], u * SIZE - 0.5, v * SIZE - 0.5);
	}

	private static int bilinear(int[] pixels, double x, double y) {
		x = Math.clamp(x, 0, SIZE - 1);
		y = Math.clamp(y, 0, SIZE - 1);
		int x0 = (int) x, y0 = (int) y;
		int x1 = Math.min(x0 + 1, SIZE - 1), y1 = Math.min(y0 + 1, SIZE - 1);
		double tx = x - x0, ty = y - y0;
		int c00 = pixels[y0 * SIZE + x0], c10 = pixels[y0 * SIZE + x1];
		int c01 = pixels[y1 * SIZE + x0], c11 = pixels[y1 * SIZE + x1];
		int result = 0;
		for (int shift = 0; shift < 32; shift += 8) {
			double top = (c00 >>> shift & 0xFF) * (1 - tx) + (c10 >>> shift & 0xFF) * tx;
			double bottom = (c01 >>> shift & 0xFF) * (1 - tx) + (c11 >>> shift & 0xFF) * tx;
			result |= (int) Math.round(top * (1 - ty) + bottom * ty) << shift;
		}
		return result;
	}

	private static int[] resample(BufferedImage image) {
		int width = image.getWidth();
		int height = image.getHeight();
		int[] result = new int[SIZE * SIZE];
		for (int y = 0; y < SIZE; y++) {
			int y0 = y * height / SIZE, y1 = Math.max((y + 1) * height / SIZE, y0 + 1);
			for (int x = 0; x < SIZE; x++) {
				int x0 = x * width / SIZE, x1 = Math.max((x + 1) * width / SIZE, x0 + 1);
				long a = 0, r = 0, g = 0, b = 0;
				for (int sy = y0; sy < y1; sy++) {
					for (int sx = x0; sx < x1; sx++) {
						int argb = image.getRGB(sx, sy);
						a += argb >>> 24;
						r += argb >> 16 & 0xFF;
						g += argb >> 8 & 0xFF;
						b += argb & 0xFF;
					}
				}
				int count = (y1 - y0) * (x1 - x0);
				result[y * SIZE + x] = (int) (a / count) << 24 | (int) (r / count) << 16 | (int) (g / count) << 8 | (int) (b / count);
			}
		}
		return result;
	}

	private static float[] kernel() {
		float[] kernel = new float[RADIUS * 2 + 1];
		float sum = 0.0F;
		for (int i = -RADIUS; i <= RADIUS; i++) {
			kernel[i + RADIUS] = (float) Math.exp(-(i * i) / (2.0 * SIGMA * SIGMA));
			sum += kernel[i + RADIUS];
		}
		for (int i = 0; i < kernel.length; i++) kernel[i] /= sum;
		return kernel;
	}

	private static int[] pass(int[] pixels, float[] kernel, boolean horizontal) {
		int[] result = new int[pixels.length];
		for (int y = 0; y < PADDED; y++) {
			for (int x = 0; x < PADDED; x++) {
				float a = 0, r = 0, g = 0, b = 0;
				for (int i = -RADIUS; i <= RADIUS; i++) {
					int sx = horizontal ? Math.clamp(x + i, 0, PADDED - 1) : x;
					int sy = horizontal ? y : Math.clamp(y + i, 0, PADDED - 1);
					int argb = pixels[sy * PADDED + sx];
					float weight = kernel[i + RADIUS];
					a += (argb >>> 24) * weight;
					r += (argb >> 16 & 0xFF) * weight;
					g += (argb >> 8 & 0xFF) * weight;
					b += (argb & 0xFF) * weight;
				}
				result[y * PADDED + x] = Math.round(a) << 24 | Math.round(r) << 16 | Math.round(g) << 8 | Math.round(b);
			}
		}
		return result;
	}
}
