package me.pajic.retrorama.gui.classic;

import com.mojang.blaze3d.platform.Window;
import me.pajic.retrorama.core.ClassicAssets;
import me.pajic.retrorama.core.RetroVersion;
import me.pajic.retrorama.core.RetroramaManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;
//? if >=1.21.6 {
import org.joml.Matrix3x2f;
//?} else
/*import org.joml.Matrix4f;*/

//? if <1.21.6 {
/*import net.minecraft.client.gui.components.ImageWidget;

import java.util.HashMap;
import java.util.Map;
*///?}
import java.lang.ref.WeakReference;
import java.util.Random;

public final class ClassicRenderer {

	private static final int TILE = 32;
	private static final int QUAD = 16;
	private static final double SEAM = 1.0;
	private static final int BACKGROUND_SHADE = 0xBF000000;
	private static final int LEGACY_TOP = 0x80FFFFFF;
	private static final int LEGACY_BOTTOM = 0x80000000;
	private static final int LEGACY_LOGO_LEFT = 137;
	private static final int LEGACY_LOGO_Y = 30;
	private static final int LEGACY_LOGO_HALF = 155;
	private static final int LEGACY_LOGO_HEIGHT = 44;
	private static final Random RANDOM = new Random();
	//? if <1.21.6
	/*private static final Map<Identifier, ImageWidget> WIDGETS = new HashMap<>();*/

	private static WeakReference<Screen> owner = new WeakReference<>(null);
	private static @Nullable ClassicLogo logo;
	private static boolean overlayShown;

	public static void holdLogo() {
		overlayShown = true;
	}

	public static boolean drawBackground(GuiGraphicsExtractor graphics, int width, int height) {
		RetroVersion version = RetroramaManager.readyClassic();
		if (version == null) return false;
		Identifier texture = ClassicAssets.backgroundTexture(version);
		for (int x = 0; x < width; x += TILE) {
			for (int y = 0; y < height; y += TILE) {
				texture(graphics, texture, x, y, x + TILE, y + TILE, 0.0F, 1.0F, 0.0F, 1.0F);
			}
		}
		graphics.fill(0, 0, width, height, BACKGROUND_SHADE);
		return true;
	}

	public static void drawPanoramaOverlay(GuiGraphicsExtractor graphics, int width, int height) {
		if (!RetroramaManager.isBlurredActive()) return;
		graphics.fillGradient(0, 0, width, height, LEGACY_TOP, LEGACY_TOP & 0xFFFFFF);
		graphics.fillGradient(0, 0, width, height, 0, LEGACY_BOTTOM);
	}

	public static boolean drawLogo(GuiGraphicsExtractor graphics, Screen screen, int width) {
		RetroVersion version = RetroramaManager.readyClassic();
		if (version == null) return drawLegacyLogo(graphics, width);
		long now = System.currentTimeMillis();
		if (logo == null || owner.get() != screen) {
			owner = new WeakReference<>(screen);
			logo = ClassicLogo.falling(now, RANDOM);
		}
		if (overlayShown) {
			overlayShown = false;
			logo.hold(now);
		}
		float partial = logo.advance(now);
		Window window = Minecraft.getInstance().getWindow();
		double scale = Math.max(1.0, (double) window.getWidth() / Math.max(window.getGuiScaledWidth(), 1));
		float inverse = (float) (1.0 / scale);
		//? if >=1.21.6 {
		graphics.pose().pushMatrix();
		graphics.pose().scale(inverse, inverse);
		//?} else {
		/*graphics.pose().pushPose();
		graphics.pose().scale(inverse, inverse, 1.0F);
		*///?}
		logo.build(width, partial, new ClassicLogo.Sink() {
			@Override
			public void shadow(ClassicLogo.Shadow shadow) {
				int alpha = Math.round(ClassicLogo.shadowAlpha(shadow.opacity()) * 255.0F);
				quad(graphics, shadow.quad(), scale, null, alpha << 24);
			}

			@Override
			public void face(ClassicLogo.Quad quad) {
				quad(graphics, quad, scale, ClassicAssets.stoneTexture(version, quad.shade()), 0);
			}
		});
		//? if >=1.21.6 {
		graphics.pose().popMatrix();
		//?} else {
		/*graphics.pose().popPose();
		*///?}
		return true;
	}

	private static void quad(GuiGraphicsExtractor graphics, ClassicLogo.Quad quad, double scale, @Nullable Identifier texture, int color) {
		double u0 = min(quad.u()), u1 = max(quad.u()), v0 = min(quad.v()), v1 = max(quad.v());
		double uCenter = (u0 + u1) / 2.0, vCenter = (v0 + v1) / 2.0;
		double originX = 0, originY = 0, uX = 0, uY = 0, vX = 0, vY = 0;
		for (int i = 0; i < 4; i++) {
			double x = quad.x()[i] * scale, y = quad.y()[i] * scale;
			originX += x / 4.0;
			originY += y / 4.0;
			uX += x * (quad.u()[i] - uCenter) / (u1 - u0);
			uY += y * (quad.u()[i] - uCenter) / (u1 - u0);
			vX += x * (quad.v()[i] - vCenter) / (v1 - v0);
			vY += y * (quad.v()[i] - vCenter) / (v1 - v0);
		}
		double determinant = uX * vY - uY * vX;
		if (Math.abs(determinant) < 1.0E-3) return;
		boolean flipped = determinant < 0;
		if (flipped) {
			vX = -vX;
			vY = -vY;
		}
		if (texture != null) {
			double uGrow = 1.0 + SEAM / Math.max(Math.hypot(uX, uY), SEAM), vGrow = 1.0 + SEAM / Math.max(Math.hypot(vX, vY), SEAM);
			uX *= uGrow;
			uY *= uGrow;
			vX *= vGrow;
			vY *= vGrow;
		}
		originX -= (uX + vX) / 2.0;
		originY -= (uY + vY) / 2.0;
		float u = (float) (uX / QUAD), w = (float) (uY / QUAD), v = (float) (vX / QUAD), h = (float) (vY / QUAD);
		//? if >=1.21.6 {
		graphics.pose().pushMatrix();
		graphics.pose().mul(new Matrix3x2f(u, w, v, h, (float) originX, (float) originY));
		if (texture == null) graphics.fill(0, 0, QUAD, QUAD, color);
		else graphics.blit(texture, 0, 0, QUAD, QUAD, (float) u0, (float) u1, (float) (flipped ? v1 : v0), (float) (flipped ? v0 : v1));
		graphics.pose().popMatrix();
		//?} else {
		/*graphics.pose().pushPose();
		graphics.pose().mulPose(new Matrix4f(u, w, 0.0F, 0.0F, v, h, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, (float) originX, (float) originY, 0.0F, 1.0F));
		if (texture == null) graphics.fill(0, 0, QUAD, QUAD, color);
		else {
			ImageWidget widget = WIDGETS.computeIfAbsent(texture, location -> ImageWidget.texture(QUAD, QUAD, location, QUAD, QUAD));
			widget.setPosition(0, 0);
			widget.render(graphics, 0, 0, 0.0F);
		}
		graphics.pose().popPose();
		*///?}
	}

	private static double min(double[] values) {
		double result = Double.MAX_VALUE;
		for (double value : values) result = Math.min(result, value);
		return result;
	}

	private static double max(double[] values) {
		double result = -Double.MAX_VALUE;
		for (double value : values) result = Math.max(result, value);
		return result;
	}

	private static boolean drawLegacyLogo(GuiGraphicsExtractor graphics, int width) {
		RetroVersion version = RetroramaManager.readyLogo();
		if (version == null) return false;
		Identifier texture = ClassicAssets.logoTexture(version);
		int x = width / 2 - LEGACY_LOGO_LEFT;
		texture(graphics, texture, x, LEGACY_LOGO_Y, x + LEGACY_LOGO_HALF, LEGACY_LOGO_Y + LEGACY_LOGO_HEIGHT,
				0.0F, LEGACY_LOGO_HALF / 256.0F, 0.0F, LEGACY_LOGO_HEIGHT / 256.0F);
		texture(graphics, texture, x + LEGACY_LOGO_HALF, LEGACY_LOGO_Y, x + LEGACY_LOGO_HALF * 2, LEGACY_LOGO_Y + LEGACY_LOGO_HEIGHT,
				0.0F, LEGACY_LOGO_HALF / 256.0F, (LEGACY_LOGO_HEIGHT + 1) / 256.0F, (LEGACY_LOGO_HEIGHT * 2 + 1) / 256.0F);
		return true;
	}

	private static void texture(GuiGraphicsExtractor graphics, Identifier texture, int x0, int y0, int x1, int y1, float u0, float u1, float v0, float v1) {
		//? if >=1.21.6 {
		graphics.blit(texture, x0, y0, x1, y1, u0, u1, v0, v1);
		//?} else {
		/*ImageWidget widget = WIDGETS.computeIfAbsent(texture, location -> ImageWidget.texture(16, 16, location, 16, 16));
		boolean cropped = u0 != 0.0F || u1 != 1.0F || v0 != 0.0F || v1 != 1.0F;
		float fullWidth = (x1 - x0) / (u1 - u0);
		float fullHeight = (y1 - y0) / (v1 - v0);
		if (cropped) graphics.enableScissor(x0, y0, x1, y1);
		graphics.pose().pushPose();
		graphics.pose().translate(x0 - u0 * fullWidth, y0 - v0 * fullHeight, 0.0F);
		graphics.pose().scale(fullWidth / 16.0F, fullHeight / 16.0F, 1.0F);
		widget.setPosition(0, 0);
		widget.render(graphics, 0, 0, 0.0F);
		graphics.pose().popPose();
		if (cropped) graphics.disableScissor();
		*///?}
	}
}
