package me.pajic.retrorama.gui;

import me.pajic.retrorama.config.RetroramaConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public class ShuffleOptionsScreen extends Screen {

	private static final int PANEL_WIDTH = 236;
	private static final int ROW = 24;
	private static final int ROWS = 5;

	private final Screen parent;
	private final RetroramaConfig edited;
	private int panelX;
	private int panelY;
	private int panelHeight;
	private AbstractSliderButton slider;

	public ShuffleOptionsScreen(Screen parent, RetroramaConfig edited) {
		super(Component.translatable("retrorama.config.shuffle_when.title"));
		this.parent = parent;
		this.edited = edited;
	}

	@Override
	protected void init() {
		panelHeight = 28 + ROWS * ROW;
		panelX = (width - PANEL_WIDTH) / 2;
		panelY = (height - panelHeight) / 2;
		int buttonX = panelX + 8;
		int buttonWidth = PANEL_WIDTH - 16;
		int y = panelY + 24;
		addRenderableWidget(toggle("retrorama.config.shuffle_on_exit", () -> edited.shuffleOnWorldExit, value -> edited.shuffleOnWorldExit = value)
				.bounds(buttonX, y, buttonWidth, 20).build());
		y += ROW;
		addRenderableWidget(toggle("retrorama.config.shuffle_on_reload", () -> edited.shuffleOnReload, value -> edited.shuffleOnReload = value)
				.bounds(buttonX, y, buttonWidth, 20).build());
		y += ROW;
		addRenderableWidget(toggle("retrorama.config.shuffle_on_timer", () -> edited.shuffleOnTimer, value -> {
			edited.shuffleOnTimer = value;
			slider.active = value;
		}).bounds(buttonX, y, buttonWidth, 20).build());
		y += ROW;
		int range = RetroramaConfig.MAX_SHUFFLE_MINUTES - RetroramaConfig.MIN_SHUFFLE_MINUTES;
		slider = addRenderableWidget(new AbstractSliderButton(buttonX, y, buttonWidth, 20, minutesMessage(edited.shuffleMinutes),
				(double) (edited.shuffleMinutes - RetroramaConfig.MIN_SHUFFLE_MINUTES) / range) {
			@Override
			protected void updateMessage() {
				setMessage(minutesMessage(minutes(value)));
			}

			@Override
			protected void applyValue() {
				edited.shuffleMinutes = minutes(value);
			}
		});
		slider.active = edited.shuffleOnTimer;
		y += ROW;
		addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
				.bounds(buttonX, y, buttonWidth, 20).build());
	}

	private static int minutes(double value) {
		int range = RetroramaConfig.MAX_SHUFFLE_MINUTES - RetroramaConfig.MIN_SHUFFLE_MINUTES;
		return RetroramaConfig.MIN_SHUFFLE_MINUTES + (int) Math.round(value * range);
	}

	private static Component minutesMessage(int minutes) {
		return Component.translatable(minutes == 1 ? "retrorama.config.shuffle_minutes.one" : "retrorama.config.shuffle_minutes", minutes);
	}

	private static Button.Builder toggle(String key, BooleanSupplier getter, Consumer<Boolean> setter) {
		return Button.builder(RetroramaConfigScreen.toggleMessage(key, getter.getAsBoolean()), button -> {
			boolean value = !getter.getAsBoolean();
			setter.accept(value);
			button.setMessage(RetroramaConfigScreen.toggleMessage(key, value));
		}).tooltip(Tooltip.create(Component.translatable(key + ".tooltip")));
	}

	//? if <1.21.6 {
	/*private static final float PARENT_DEPTH = -500.0F;
	*///?}

	@Override
	//? if >=26.4-alpha {
	public void extractBackground(@NotNull GuiGraphicsExtractor graphics) {
		extractBackgroundScreen(graphics, parent);
		graphics.nextStratum();
		extractTransparentBackground(graphics);
		drawPanel(graphics);
	}
	//?} else if >=1.21.6 {
	/*//~ if <26.1 'extractBackground' -> 'renderBackground'
	public void extractBackground(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		//~ if <26.1 'extractBackground' -> 'renderBackground'
		parent.extractBackground(graphics, mouseX, mouseY, partialTick);
		graphics.nextStratum();
		//~ if <26.1 'extractRenderState' -> 'render'
		parent.extractRenderState(graphics, -1, -1, partialTick);
		graphics.nextStratum();
		//~ if <26.1 'extractTransparentBackground' -> 'renderTransparentBackground'
		extractTransparentBackground(graphics);
		drawPanel(graphics);
	}
	*///?} else {
	/*public void renderBackground(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		graphics.pose().pushPose();
		graphics.pose().translate(0.0F, 0.0F, PARENT_DEPTH);
		parent.render(graphics, -1, -1, partialTick);
		graphics.flush();
		graphics.pose().popPose();
		renderTransparentBackground(graphics);
		drawPanel(graphics);
		graphics.flush();
	}
	*///?}

	private void drawPanel(GuiGraphicsExtractor graphics) {
		GuiCompat.drawPanel(graphics, panelX, panelY, panelX + PANEL_WIDTH, panelY + panelHeight);
		GuiCompat.centered(graphics, font, title, width / 2, panelY + 8, 0xFFFFFFFF);
	}

	@Override
	public void onClose() {
		GuiCompat.setScreen(parent);
	}
}
