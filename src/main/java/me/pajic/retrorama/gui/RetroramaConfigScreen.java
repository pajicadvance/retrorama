package me.pajic.retrorama.gui;

import me.pajic.retrorama.config.RetroramaConfig;
import me.pajic.retrorama.core.RetroVersion;
import me.pajic.retrorama.core.RetroramaManager;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ImageWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public class RetroramaConfigScreen extends Screen {

	private static final int GAP = 6;
	private static final int LABEL_HEIGHT = 12;
	private static final int MIN_CARD_WIDTH = 72;
	private static final int MAX_CARD_WIDTH = 200;
	private static final int COLOR_WHITE = 0xFFFFFFFF;
	private static final int COLOR_GRAY = 0xFF9A9A9A;
	private static final int COLOR_YELLOW = 0xFFFFDD55;
	private static final int COLOR_GREEN = 0xFF55FF55;
	private static final int COLOR_RED = 0xFFFF5555;

	private final @Nullable Screen parent;
	private final RetroramaConfig edited;
	private final List<Card> cards = new ArrayList<>();
	private int page;
	private int pageCount;
	private int cardWidth;
	private int thumbHeight;
	private int areaTop;
	private int areaBottom;
	private @Nullable Component overridingPack;

	public RetroramaConfigScreen(@Nullable Screen parent) {
		super(Component.translatable("retrorama.config.title"));
		this.parent = parent;
		this.edited = RetroramaManager.config().copy();
	}

	@Override
	protected void init() {
		cards.clear();
		overridingPack = RetroramaManager.panoramaOverride();
		List<RetroVersion> versions = new ArrayList<>(RetroramaManager.versions()).reversed();

		int rowWidth = Math.min(408, width - 20);
		int rowX = (width - rowWidth) / 2;
		int toggleWidth = (rowWidth - 4) / 2;
		int actionWidth = (rowWidth - 12) / 4;
		int firstToggleY = height - 76;
		int secondToggleY = height - 52;
		int actionY = height - 28;
		addRenderableWidget(toggle("retrorama.config.music", () -> edited.matchingMusic, value -> edited.matchingMusic = value)
				.bounds(rowX, firstToggleY, toggleWidth, 20).build());
		addRenderableWidget(toggle("retrorama.config.exclusive", () -> edited.exclusiveMusicOnly, value -> edited.exclusiveMusicOnly = value)
				.bounds(rowX + toggleWidth + 4, firstToggleY, toggleWidth, 20).build());
		addRenderableWidget(toggle("retrorama.config.shuffle_on_exit", () -> edited.shuffleOnWorldExit, value -> edited.shuffleOnWorldExit = value)
				.bounds(rowX, secondToggleY, toggleWidth, 20).build());
		addRenderableWidget(toggle("retrorama.config.options_button", () -> edited.optionsButton, value -> edited.optionsButton = value)
				.bounds(rowX + toggleWidth + 4, secondToggleY, toggleWidth, 20).build());
		Button enableAll = addRenderableWidget(Button.builder(Component.translatable("retrorama.config.enable_all"), b -> setAll(true))
				.bounds(rowX, actionY, actionWidth, 20).build());
		Button disableAll = addRenderableWidget(Button.builder(Component.translatable("retrorama.config.disable_all"), b -> setAll(false))
				.bounds(rowX + actionWidth + 4, actionY, actionWidth, 20).build());
		enableAll.active = disableAll.active = overridingPack == null;
		addRenderableWidget(Button.builder(Component.translatable("retrorama.config.shuffle"), b -> {
			if (!RetroramaManager.applyConfig(edited.copy())) RetroramaManager.shuffle();
		}).bounds(rowX + (actionWidth + 4) * 2, actionY, actionWidth, 20).build());
		addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
				.bounds(rowX + (actionWidth + 4) * 3, actionY, rowWidth - (actionWidth + 4) * 3, 20).build());

		areaTop = 34;
		areaBottom = height - 102;
		int areaHeight = Math.max(areaBottom - areaTop, 1);
		int areaWidth = width - 20;
		int perPage = layout(versions.size(), areaWidth, areaHeight);
		pageCount = overridingPack != null ? 1 : Math.max(1, (versions.size() + perPage - 1) / perPage);
		page = overridingPack != null ? 0 : Math.min(page, pageCount - 1);

		int cardHeight = thumbHeight + LABEL_HEIGHT;
		int columns = Math.max(1, (areaWidth + GAP) / (cardWidth + GAP));
		int start = page * perPage;
		int end = overridingPack != null ? start : Math.min(versions.size(), start + perPage);
		int shown = end - start;
		int usedColumns = Math.clamp(shown, 1, columns);
		int usedRows = (shown + columns - 1) / columns;
		int gridWidth = usedColumns * cardWidth + (usedColumns - 1) * GAP;
		int gridHeight = usedRows * cardHeight + Math.max(usedRows - 1, 0) * GAP;
		int gridX = (width - gridWidth) / 2;
		int gridY = areaTop + Math.max((areaHeight - gridHeight) / 2, 0);

		for (int i = start; i < end; i++) {
			RetroVersion version = versions.get(i);
			int index = i - start;
			int x = gridX + (index % columns) * (cardWidth + GAP);
			int y = gridY + (index / columns) * (cardHeight + GAP);
			Button button = addWidget(Button.builder(cardMessage(version), b -> toggle(version))
					.bounds(x, y, cardWidth, cardHeight).build());
			Card card = new Card(version, button);
			cards.add(card);
			addPreview(card);
		}

		int arrowY = height - 99;
		Button previous = addRenderableWidget(Button.builder(Component.literal("<"), b -> changePage(-1))
				.bounds(width / 2 - 64, arrowY, 20, 20).build());
		Button next = addRenderableWidget(Button.builder(Component.literal(">"), b -> changePage(1))
				.bounds(width / 2 + 44, arrowY, 20, 20).build());
		previous.active = page > 0;
		next.active = page < pageCount - 1;
		previous.visible = next.visible = pageCount > 1;
	}

	private int layout(int count, int areaWidth, int areaHeight) {
		for (int candidate = MAX_CARD_WIDTH; candidate >= MIN_CARD_WIDTH; candidate -= 2) {
			int candidateThumb = candidate * Previews.HEIGHT / Previews.WIDTH;
			int columns = (areaWidth + GAP) / (candidate + GAP);
			int rows = (areaHeight + GAP) / (candidateThumb + LABEL_HEIGHT + GAP);
			if (columns > 0 && rows > 0 && columns * rows >= count) {
				cardWidth = candidate;
				thumbHeight = candidateThumb;
				return Math.max(count, 1);
			}
		}
		cardWidth = MIN_CARD_WIDTH;
		thumbHeight = MIN_CARD_WIDTH * Previews.HEIGHT / Previews.WIDTH;
		int columns = Math.max(1, (areaWidth + GAP) / (cardWidth + GAP));
		int rows = Math.max(1, (areaHeight + GAP) / (thumbHeight + LABEL_HEIGHT + GAP));
		return columns * rows;
	}

	private void addPreview(Card card) {
		if (card.image != null || !Previews.isReady(card.version)) return;
		ImageWidget image = ImageWidget.texture(cardWidth, thumbHeight, Previews.location(card.version), cardWidth, thumbHeight);
		image.setPosition(card.button.getX(), card.button.getY());
		card.image = addRenderableWidget(image);
	}

	@Override
	public void tick() {
		super.tick();
		for (Card card : cards) {
			addPreview(card);
		}
	}

	private void changePage(int delta) {
		page = Math.clamp(page + delta, 0, pageCount - 1);
		rebuildWidgets();
	}

	private void toggle(RetroVersion version) {
		edited.setEnabled(version.id(), !edited.isEnabled(version.id()));
		for (Card card : cards) {
			if (card.version == version) card.button.setMessage(cardMessage(version));
		}
	}

	private void setAll(boolean enabled) {
		for (RetroVersion version : RetroramaManager.versions()) {
			edited.setEnabled(version.id(), enabled);
		}
		for (Card card : cards) {
			card.button.setMessage(cardMessage(card.version));
		}
	}

	private static Button.Builder toggle(String key, BooleanSupplier getter, Consumer<Boolean> setter) {
		return Button.builder(toggleMessage(key, getter.getAsBoolean()), button -> {
			boolean value = !getter.getAsBoolean();
			setter.accept(value);
			button.setMessage(toggleMessage(key, value));
		}).tooltip(Tooltip.create(Component.translatable(key + ".tooltip")));
	}

	private static Component toggleMessage(String key, boolean value) {
		return Component.translatable(key, value ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF);
	}

	private Component cardMessage(RetroVersion version) {
		return Component.translatable(
				"retrorama.config.card.narration",
				version.label(),
				Component.translatable(edited.isEnabled(version.id()) ? "retrorama.config.enabled" : "retrorama.config.disabled")
		);
	}

	@Override
	//~ if <26.1 'extractRenderState' -> 'render'
	public void extractRenderState(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		//~ if <26.1 'extractRenderState' -> 'render'
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		drawCentered(graphics, title, width / 2, 8, COLOR_WHITE);
		if (overridingPack != null) {
			drawOverrideNotice(graphics, overridingPack);
			return;
		}
		drawCentered(graphics, Component.translatable("retrorama.config.subtitle"), width / 2, 20, COLOR_GRAY);

		RetroVersion active = RetroramaManager.active();
		for (Card card : cards) {
			drawCard(graphics, card, card.version.equals(active), mouseX, mouseY);
		}

		int infoY = height - 93;
		if (RetroramaManager.versions().stream().noneMatch(version -> edited.isEnabled(version.id()))) {
			drawCentered(graphics, Component.translatable("retrorama.config.none_enabled"), width / 2, infoY, COLOR_YELLOW);
		} else if (pageCount > 1) {
			drawCentered(graphics, Component.translatable("retrorama.config.page", page + 1, pageCount), width / 2, infoY, COLOR_GRAY);
		}
	}

	private void drawOverrideNotice(GuiGraphicsExtractor graphics, Component pack) {
		int wrapWidth = Math.min(width - 40, 320);
		List<FormattedCharSequence> lines = new ArrayList<>();
		List<Integer> colors = new ArrayList<>();
		for (FormattedCharSequence line : font.split(Component.translatable("retrorama.config.overridden.title"), wrapWidth)) {
			lines.add(line);
			colors.add(COLOR_YELLOW);
		}
		lines.add(FormattedCharSequence.EMPTY);
		colors.add(COLOR_WHITE);
		for (FormattedCharSequence line : font.split(Component.translatable("retrorama.config.overridden.pack", pack), wrapWidth)) {
			lines.add(line);
			colors.add(COLOR_WHITE);
		}
		lines.add(FormattedCharSequence.EMPTY);
		colors.add(COLOR_WHITE);
		for (FormattedCharSequence line : font.split(Component.translatable("retrorama.config.overridden.hint"), wrapWidth)) {
			lines.add(line);
			colors.add(COLOR_GRAY);
		}
		int lineHeight = font.lineHeight + 2;
		int y = areaTop + Math.max((areaBottom - areaTop - lines.size() * lineHeight) / 2, 0);
		for (int i = 0; i < lines.size(); i++) {
			drawCentered(graphics, lines.get(i), width / 2, y + i * lineHeight, colors.get(i));
		}
	}

	private void drawCard(GuiGraphicsExtractor graphics, Card card, boolean active, int mouseX, int mouseY) {
		Button button = card.button;
		RetroVersion version = card.version;
		boolean enabled = edited.isEnabled(version.id());
		int x = button.getX();
		int y = button.getY();
		int w = button.getWidth();

		boolean hovered = mouseX >= x && mouseY >= y && mouseX < x + w && mouseY < y + button.getHeight();
		int border = hovered || button.isFocused() ? COLOR_WHITE : active ? COLOR_GREEN : 0xFF000000;
		graphics.fill(x - 1, y - 1, x + w + 1, y, border);
		graphics.fill(x - 1, y + thumbHeight, x + w + 1, y + thumbHeight + 1, border);
		graphics.fill(x - 1, y, x, y + thumbHeight, border);
		graphics.fill(x + w, y, x + w + 1, y + thumbHeight, border);

		if (card.image == null) {
			graphics.fill(x, y, x + w, y + thumbHeight, 0xFF1E1E1E);
			Component status = Component.translatable(Previews.hasFailed(version) ? "retrorama.config.unavailable" : "retrorama.config.downloading");
			drawCentered(graphics, status, x + w / 2, y + (thumbHeight - 8) / 2, COLOR_GRAY);
		}

		if (!enabled) {
			graphics.fill(x, y, x + w, y + thumbHeight, 0xB0000000);
			drawCentered(graphics, Component.translatable("retrorama.config.disabled"), x + w / 2, y + (thumbHeight - 8) / 2, COLOR_RED);
		}

		if (active) {
			Component badge = Component.translatable("retrorama.config.active");
			int badgeWidth = font.width(badge) + 6;
			graphics.fill(x, y, x + badgeWidth, y + 11, 0xC0000000);
			drawText(graphics, badge, x + 3, y + 2, COLOR_GREEN);
		}

		drawCentered(graphics, version.label(), x + w / 2, y + thumbHeight + 3, enabled ? COLOR_WHITE : COLOR_GRAY);
	}

	private void drawCentered(GuiGraphicsExtractor graphics, Component text, int x, int y, int color) {
		//~ if <26.1 'centeredText' -> 'drawCenteredString'
		graphics.centeredText(font, text, x, y, color);
	}

	private void drawCentered(GuiGraphicsExtractor graphics, FormattedCharSequence text, int x, int y, int color) {
		//~ if <26.1 'centeredText' -> 'drawCenteredString'
		graphics.centeredText(font, text, x, y, color);
	}

	private void drawText(GuiGraphicsExtractor graphics, Component text, int x, int y, int color) {
		//~ if <26.1 'text(' -> 'drawString('
		graphics.text(font, text, x, y, color);
	}

	@Override
	public void onClose() {
		RetroramaManager.applyConfig(edited.copy());
		//~ if <26.1 'setScreenAndShow' -> 'setScreen'
		minecraft.setScreenAndShow(parent);
	}

	@Override
	public void removed() {
		Previews.clear();
	}

	private static final class Card {

		private final RetroVersion version;
		private final Button button;
		private @Nullable ImageWidget image;

		private Card(RetroVersion version, Button button) {
			this.version = version;
			this.button = button;
		}
	}
}
