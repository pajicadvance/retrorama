package me.pajic.retrorama.gui.classic;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

public final class ClassicLogo {

	public static final int VIEW_HEIGHT = 120;
	public static final int SHADOW_ALPHA = 178;

	private static final String[] LOGO = {
			" *   * * *   * *** *** *** *** *** ***",
			" ** ** * **  * *   *   * * * * *    * ",
			" * * * * * * * **  *   **  *** **   * ",
			" *   * * *  ** *   *   * * * * *    * ",
			" *   * * *   * *** *** * * * * *    * "
	};
	private static final int COLUMNS = LOGO[0].length();
	private static final int ROWS = LOGO.length;
	private static final double FOCAL = 1.0 / Math.tan(Math.toRadians(35.0));
	private static final double NEAR = 0.05;
	private static final double SIN = Math.sin(Math.toRadians(15.0));
	private static final double COS = Math.cos(Math.toRadians(15.0));
	private static final long TICK_MILLIS = 50;
	private static final long MAX_FRAME_GAP = 200;
	private static final int[][] FACES = {
			{4, 5, 7, 6},
			{0, 1, 3, 2},
			{0, 1, 5, 4},
			{2, 3, 7, 6},
			{0, 2, 6, 4},
			{1, 3, 7, 5}
	};
	private static final Shade[] FACE_SHADES = {Shade.SIDE, Shade.SIDE, Shade.LOWER, Shade.UPPER, Shade.FRONT, Shade.FRONT};

	public enum Shade {
		LOWER(1.0F, true), FRONT(0.8F, true), SIDE(0.6F, false), UPPER(0.5F, true);

		public final float brightness;
		public final boolean rows;

		Shade(float brightness, boolean rows) {
			this.brightness = brightness;
			this.rows = rows;
		}

		public int percent() {
			return Math.round(brightness * 100.0F);
		}
	}

	public record Quad(double[] x, double[] y, double[] u, double[] v, Shade shade) {}

	public record Shadow(Quad quad, double opacity) {}

	public interface Sink {
		void shadow(Shadow shadow);

		void face(Quad quad);
	}

	private final double[][] position = new double[COLUMNS][ROWS];
	private final double[][] previous = new double[COLUMNS][ROWS];
	private final double[][] velocity = new double[COLUMNS][ROWS];
	private long start;
	private long lastFrame;
	private long ticks;

	private ClassicLogo(long start) {
		this.start = start;
	}

	public static ClassicLogo falling(long now, Random random) {
		ClassicLogo logo = new ClassicLogo(now);
		for (int column = 0; column < COLUMNS; column++) {
			for (int row = 0; row < ROWS; row++) {
				double height = 10 + row + random.nextDouble() * 32.0 + column;
				logo.position[column][row] = height;
				logo.previous[column][row] = height;
			}
		}
		return logo;
	}

	public static float shadowAlpha(double opacity) {
		double alpha = SHADOW_ALPHA / 255.0 * Math.clamp(opacity, 0.0, 1.0);
		return (float) (1.0 - (1.0 - alpha) * (1.0 - alpha));
	}

	public static ClassicLogo landed() {
		return new ClassicLogo(0);
	}

	public void hold(long now) {
		start = now;
		lastFrame = 0;
		ticks = 0;
	}

	public float advance(long now) {
		if (lastFrame != 0 && now - lastFrame > MAX_FRAME_GAP) start += now - lastFrame - TICK_MILLIS;
		lastFrame = now;
		long target = Math.max(0, (now - start) / TICK_MILLIS);
		long steps = Math.min(target - ticks, 200);
		for (long i = 0; i < steps; i++) step();
		ticks = target;
		return (float) ((now - start) % TICK_MILLIS) / TICK_MILLIS;
	}

	private void step() {
		for (int column = 0; column < COLUMNS; column++) {
			for (int row = 0; row < ROWS; row++) {
				previous[column][row] = position[column][row];
				if (position[column][row] > 0.0) velocity[column][row] -= 0.6;
				position[column][row] += velocity[column][row];
				velocity[column][row] *= 0.9;
				if (position[column][row] < 0.0) {
					position[column][row] = 0.0;
					velocity[column][row] = 0.0;
				}
			}
		}
	}

	public void build(double width, float partial, Sink sink) {
		double aspect = width / VIEW_HEIGHT;
		List<Block> blocks = new ArrayList<>();
		for (int row = 0; row < ROWS; row++) {
			for (int column = 0; column < COLUMNS; column++) {
				if (LOGO[row].charAt(column) == ' ') continue;
				double height = previous[column][row] + (position[column][row] - previous[column][row]) * partial;
				double size = height * 0.04 + 1.0;
				double[][] shadow = corners(column, row, 0.0, size, true);
				double[] shadowCenter = center(shadow);
				for (int index = 0; index < FACES.length; index++) {
					if (!visible(shadow, FACES[index], shadowCenter)) continue;
                    for (Quad quad : project(shadow, FACES[index], width, aspect, FACE_SHADES[index])) sink.shadow(new Shadow(quad, 1.0 / size));
				}
				double[][] corners = corners(column, row, height, 1.0, false);
				boolean clipped = false;
				for (double[] corner : corners) {
					if (-corner[2] < NEAR) {
						clipped = true;
						break;
					}
				}
				if (!clipped) blocks.add(new Block(corners));
			}
		}
		blocks.sort(Comparator.comparingDouble(Block::distance).reversed());
		for (Block block : blocks) {
			double[] center = center(block.corners());
			for (int index = 0; index < FACES.length; index++) {
				if (!visible(block.corners(), FACES[index], center)) continue;
				for (Quad quad : project(block.corners(), FACES[index], width, aspect, FACE_SHADES[index])) sink.face(quad);
			}
		}
	}

	private static boolean visible(double[][] corners, int[] face, double[] center) {
		double[] a = corners[face[0]];
		double[] normal = cross(sub(corners[face[1]], a), sub(corners[face[3]], a));
		double[] faceCenter = average(corners, face);
		if (dot(normal, sub(faceCenter, center)) < 0) normal = scale(normal, -1);
		return dot(normal, scale(faceCenter, -1)) > 0;
	}

	private static double[] center(double[][] corners) {
		double[] sum = new double[3];
		for (double[] corner : corners) {
			for (int axis = 0; axis < 3; axis++) sum[axis] += corner[axis] / corners.length;
		}
		return sum;
	}

	private static double[][] corners(int column, int row, double height, double size, boolean shadow) {
		double[][] corners = new double[8][];
		for (int i = 0; i < 8; i++) {
			double x = ((i & 4) == 0 ? -0.5 : 0.5) * size + column - COLUMNS * 0.5;
			double y = ((i & 2) == 0 ? -0.5 : 0.5) * size + row - ROWS * 0.5;
			double z = ((i & 1) == 0 ? -0.5 : 0.5) * size + height;
			x *= 0.89;
			z *= 0.4;
			double rotatedY = y * COS - z * SIN;
			double rotatedZ = y * SIN + z * COS;
			y = -rotatedY;
			z = rotatedZ;
			if (shadow) {
				x *= 0.98;
				y -= 0.4;
			}
			corners[i] = new double[]{x + 0.4, y + 0.6, z - 13.0};
		}
		return corners;
	}

	private static List<Quad> project(double[][] corners, int[] face, double width, double aspect, Shade shade) {
		double[][] grid = new double[4][];
		double near = Double.MAX_VALUE, far = 0.0;
		for (int index : face) {
			int x = (index & 4) == 0 ? 0 : 1;
			int y = (index & 2) == 0 ? 0 : 1;
			int z = (index & 1) == 0 ? 0 : 1;
			int u = shade == Shade.SIDE ? z : x;
			int v = shade == Shade.LOWER || shade == Shade.UPPER ? z : y;
			grid[u + 2 * v] = corners[index];
			near = Math.min(near, -corners[index][2]);
			far = Math.max(far, -corners[index][2]);
		}
		double ratio = far / Math.max(near, NEAR);
		int pieces = ratio < 1.15 ? 1 : ratio < 2.0 ? 2 : ratio < 4.0 ? 4 : 8;
		double step = 1.0 / pieces;
		List<Quad> quads = new ArrayList<>(pieces * pieces);
		for (int i = 0; i < pieces; i++) {
			for (int j = 0; j < pieces; j++) {
				double[] us = {i * step, (i + 1) * step, (i + 1) * step, i * step};
				double[] vs = {j * step, j * step, (j + 1) * step, (j + 1) * step};
				double[] xs = new double[4];
				double[] ys = new double[4];
				for (int k = 0; k < 4; k++) {
					double[] point = screen(mix(mix(grid[0], grid[1], us[k]), mix(grid[2], grid[3], us[k]), vs[k]), width, aspect);
					xs[k] = point[0];
					ys[k] = point[1];
				}
				quads.add(new Quad(xs, ys, us, vs, shade));
			}
		}
		return quads;
	}

	private static double[] mix(double[] a, double[] b, double t) {
		return new double[]{a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t};
	}

	private static double[] screen(double[] corner, double width, double aspect) {
		double depth = Math.max(-corner[2], NEAR);
		return new double[]{(FOCAL / aspect * corner[0] / depth + 1.0) * 0.5 * width, (1.0 - FOCAL * corner[1] / depth) * 0.5 * VIEW_HEIGHT};
	}

	private static double[] average(double[][] corners, int[] face) {
		double[] sum = new double[3];
		for (int index : face) {
			for (int axis = 0; axis < 3; axis++) sum[axis] += corners[index][axis] / face.length;
		}
		return sum;
	}

	private static double[] sub(double[] a, double[] b) {
		return new double[]{a[0] - b[0], a[1] - b[1], a[2] - b[2]};
	}

	private static double[] scale(double[] a, double factor) {
		return new double[]{a[0] * factor, a[1] * factor, a[2] * factor};
	}

	private static double[] cross(double[] a, double[] b) {
		return new double[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
	}

	private static double dot(double[] a, double[] b) {
		return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
	}

	private record Block(double[][] corners) {

		private double distance() {
			double[] center = center(corners);
			return dot(center, center);
		}
	}
}
