package me.pajic.retrorama.gui;

import me.pajic.retrorama.config.RetroramaConfig;
import me.pajic.retrorama.core.RetroVersion;
import me.pajic.retrorama.core.RetroramaKeys;
import me.pajic.retrorama.core.RetroramaManager;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ImageWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public class RetroramaConfigScreen extends Screen {

	private static final int MARGIN = 10;
	private static final int GAP = 6;
	private static final int PADDING = 4;
	private static final int BUTTON_GAP = 4;
	private static final int LINE_HEIGHT = 10;
	private static final int LABEL_HEIGHT = 12;
	private static final int MAX_CARD_WIDTH = 200;
	private static final int MIN_SIDE_WIDTH = 120;
	private static final int MAX_SIDE_WIDTH = 200;
	private static final int SCROLLBAR_WIDTH = 6;
	private static final int SMALL_BUTTON = 12;
	private static final int TOP = 24;
	private static final int TITLE_Y = 8;
	private static final int COLOR_WHITE = 0xFFFFFFFF;
	private static final int COLOR_GRAY = 0xFF9A9A9A;
	private static final int COLOR_YELLOW = 0xFFFFDD55;
	private static final int COLOR_GREEN = 0xFF55FF55;
	private static final int COLOR_RED = 0xFFFF5555;

	private final @Nullable Screen parent;
	private final RetroramaConfig edited;
	private final List<Card> cards = new ArrayList<>();
	private boolean customTab;
	private boolean keepPreviews;
	private int cardWidth;
	private int thumbHeight;
	private int listLeft;
	private int listTop;
	private int listRight;
	private int listBottom;
	private int contentHeight;
	private double scroll;
	private boolean dragging;
	private boolean grabbed;
	private @Nullable Button scrollbar;
	private double dragOffset;
	private List<FormattedCharSequence> header = List.of();
	private @Nullable Component overridingPack;

	public RetroramaConfigScreen(@Nullable Screen parent) {
		super(Component.translatable("retrorama.config.title"));
		this.parent = parent;
		this.edited = RetroramaManager.config().copy();
	}

	private List<RetroVersion> entries() {
		return customTab ? RetroramaManager.custom() : RetroramaManager.builtIn();
	}

	@Override
	protected void init() {
		cards.clear();
		keepPreviews = false;
		dragging = false;
		grabbed = false;
		overridingPack = RetroramaManager.panoramaOverride();
		List<RetroVersion> versions = entries();

		int sideWidth = Math.clamp(width / 3, MIN_SIDE_WIDTH, MAX_SIDE_WIDTH);
		int sideX = width - MARGIN - sideWidth;
		int halfWidth = (sideWidth - BUTTON_GAP) / 2;
		int secondX = sideX + halfWidth + BUTTON_GAP;
		int secondWidth = sideWidth - halfWidth - BUTTON_GAP;
		int rowStep = 20 + BUTTON_GAP;

		Button builtInTab = addRenderableWidget(Button.builder(Component.translatable("retrorama.config.tab.built_in"), b -> switchTab(false))
				.bounds(sideX, TOP, halfWidth, 20).build());
		Button customTabButton = addRenderableWidget(Button.builder(Component.translatable("retrorama.config.tab.custom"), b -> switchTab(true))
				.bounds(secondX, TOP, secondWidth, 20).build());
		builtInTab.active = customTab;
		customTabButton.active = !customTab;

		int middleHeight = rowStep * 4 - BUTTON_GAP;
		int actionY = Math.max(height - MARGIN - 20, TOP + rowStep + BUTTON_GAP + middleHeight + BUTTON_GAP + rowStep);
		int bulkY = actionY - rowStep;
		int y = (TOP + 20 + bulkY - middleHeight) / 2;
		addRenderableWidget(toggle("retrorama.config.music", () -> edited.matchingMusic, value -> edited.matchingMusic = value)
				.bounds(sideX, y, sideWidth, 20).build());
		y += rowStep;
		addRenderableWidget(toggle("retrorama.config.exclusive", () -> edited.exclusiveMusicOnly, value -> edited.exclusiveMusicOnly = value)
				.bounds(sideX, y, sideWidth, 20).build());
		y += rowStep;
		addRenderableWidget(Button.builder(Component.translatable("retrorama.config.shuffle_when"), b -> openChild(new ShuffleOptionsScreen(this, edited)))
				.bounds(sideX, y, sideWidth, 20)
				.tooltip(Tooltip.create(Component.translatable("retrorama.config.shuffle_when.tooltip")))
				.build());
		y += rowStep;
		addRenderableWidget(toggle("retrorama.config.options_button", () -> edited.optionsButton, value -> edited.optionsButton = value)
				.bounds(sideX, y, sideWidth, 20).build());

		Button enableAll = addRenderableWidget(Button.builder(Component.translatable("retrorama.config.enable_all"), b -> setAll(true))
				.bounds(sideX, bulkY, halfWidth, 20).build());
		Button disableAll = addRenderableWidget(Button.builder(Component.translatable("retrorama.config.disable_all"), b -> setAll(false))
				.bounds(secondX, bulkY, secondWidth, 20).build());
		enableAll.active = !versions.isEmpty();
		disableAll.active = !versions.isEmpty();
		addRenderableWidget(Button.builder(Component.translatable("retrorama.config.shuffle"), b -> {
			if (!RetroramaManager.applyConfig(edited.copy())) RetroramaManager.shuffle();
		}).bounds(sideX, actionY, halfWidth, 20).build());
		addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
				.bounds(secondX, actionY, secondWidth, 20).build());

		listLeft = MARGIN;
		listRight = sideX - MARGIN;
		int areaWidth = listRight - listLeft;
		header = font.split(headerText(), areaWidth);
		listTop = listTop();
		listBottom = Math.max(actionY + 19, listTop + 40);

		int innerWidth = areaWidth - PADDING * 3 - SCROLLBAR_WIDTH;
		int columns = Math.max(2, (innerWidth + MAX_CARD_WIDTH + GAP - 1) / (MAX_CARD_WIDTH + GAP));
		while (columns > 1 && (innerWidth - (columns - 1) * GAP) / columns < 60) columns--;
		cardWidth = (innerWidth - (columns - 1) * GAP) / columns;
		thumbHeight = cardWidth * Previews.HEIGHT / Previews.WIDTH;
		int cardHeight = thumbHeight + LABEL_HEIGHT;
		int rows = (versions.size() + columns - 1) / columns;
		contentHeight = rows == 0 ? 0 : rows * (cardHeight + GAP) - GAP;
		scroll = Math.clamp(scroll, 0, maxScroll());

		for (int i = 0; i < versions.size(); i++) {
			RetroVersion version = versions.get(i);
			int offsetX = listLeft + PADDING + (i % columns) * (cardWidth + GAP);
			int offsetY = (i / columns) * (cardHeight + GAP);
			List<Button> extras = new ArrayList<>();
			if (version.isCustom()) {
				extras.add(addWidget(Button.builder(Component.literal("x"), b -> confirmDelete(version))
						.bounds(offsetX + cardWidth - SMALL_BUTTON - 2, 0, SMALL_BUTTON, SMALL_BUTTON)
						.tooltip(Tooltip.create(Component.translatable("retrorama.config.delete")))
						.build()));
				extras.add(addWidget(Button.builder(Component.literal("\u266A"), b -> openChild(new TrackSelectionScreen(this, edited, version)))
						.bounds(offsetX + cardWidth - SMALL_BUTTON * 2 - 4, 0, SMALL_BUTTON, SMALL_BUTTON)
						.tooltip(Tooltip.create(musicTooltip(version)))
						.build()));
				extras.add(addWidget(Button.builder(Component.literal("\u270E"), b -> openChild(new RenameScreen(this, version)))
						.bounds(offsetX + cardWidth - SMALL_BUTTON * 3 - 6, 0, SMALL_BUTTON, SMALL_BUTTON)
						.tooltip(Tooltip.create(Component.translatable("retrorama.config.rename")))
						.build()));
			}
			Button button = addWidget(Button.builder(cardMessage(version), b -> toggle(version))
					.bounds(offsetX, 0, cardWidth, cardHeight).build());
			Card card = new Card(version, button, extras, offsetY);
			cards.add(card);
			addPreview(card);
		}
		scrollbar = addWidget(Button.builder(Component.empty(), b -> grabbed = true)
				.bounds(scrollbarLeft(), viewTop(), SCROLLBAR_WIDTH, viewBottom() - viewTop()).build());
		layoutCards(-1, -1);
	}

	private Component headerText() {
		return noneEnabled()
				? Component.translatable("retrorama.config.none_enabled").withColor(COLOR_YELLOW)
				: Component.translatable("retrorama.config.subtitle");
	}

	private int viewTop() {
		return listTop + PADDING;
	}

	private int viewBottom() {
		return listBottom - PADDING;
	}

	private int maxScroll() {
		return Math.max(0, contentHeight - (viewBottom() - viewTop()));
	}

	private int listTop() {
		return Math.max(TOP + 1, TITLE_Y + header.size() * LINE_HEIGHT + 3);
	}

	private int clipTop() {
		return listTop + 1;
	}

	private int clipBottom() {
		return listBottom - 1;
	}

	private boolean inView(double mouseX, double mouseY) {
		return mouseX >= listLeft && mouseX < listRight && mouseY >= clipTop() && mouseY < clipBottom();
	}

	private void layoutCards(int mouseX, int mouseY) {
		boolean mouseInView = inView(mouseX, mouseY);
		if (scrollbar != null) scrollbar.active = maxScroll() > 0;
		int top = viewTop();
		for (Card card : cards) {
			int y = top + card.offsetY - (int) scroll;
			card.button.setY(y);
			for (Button extra : card.extras) extra.setY(y + 2);
			if (card.image != null) card.image.setPosition(card.button.getX(), y);
			card.button.active = clickable(y, card.button.getHeight(), mouseInView);
			for (Button extra : card.extras) extra.active = clickable(extra.getY(), extra.getHeight(), mouseInView);
		}
	}

	private boolean clickable(int y, int height, boolean mouseInView) {
		if (y + height <= clipTop() || y >= clipBottom()) return false;
		return mouseInView || y >= clipTop() && y + height <= clipBottom();
	}

	private Component musicTooltip(RetroVersion version) {
		Set<String> tracks = edited.customTracks.get(version.id());
		int count = tracks == null ? 0 : tracks.size();
		return count == 0
				? Component.translatable("retrorama.config.music_any")
				: Component.translatable(count == 1 ? "retrorama.config.music_count.one" : "retrorama.config.music_count", count);
	}

	private void switchTab(boolean custom) {
		if (customTab == custom) return;
		customTab = custom;
		scroll = 0;
		if (custom) RetroramaManager.reloadCustom();
		rebuildWidgets();
	}

	private void openChild(Screen screen) {
		keepPreviews = true;
		GuiCompat.setScreen(screen);
	}

	private void confirmDelete(RetroVersion version) {
		openChild(new ConfirmScreen(confirmed -> {
			if (confirmed && RetroramaManager.deleteCustom(version)) edited.forget(version.id());
			GuiCompat.setScreen(this);
		}, Component.translatable("retrorama.config.delete.title"), Component.translatable("retrorama.config.delete.message", version.label())));
	}

	private void addPreview(Card card) {
		if (card.image != null || !Previews.isReady(card.version)) return;
		ImageWidget image = ImageWidget.texture(cardWidth, thumbHeight, Previews.location(card.version), cardWidth, thumbHeight);
		image.setPosition(card.button.getX(), card.button.getY());
		card.image = image;
	}

	@Override
	public void tick() {
		super.tick();
		for (Card card : cards) {
			addPreview(card);
		}
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (mouseX >= listLeft && mouseX < listRight && mouseY >= listTop && mouseY < listBottom && maxScroll() > 0) {
			scroll = Math.clamp(scroll - scrollY * (thumbHeight + LABEL_HEIGHT + GAP) / 2.0, 0, maxScroll());
			layoutCards((int) mouseX, (int) mouseY);
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	private void toggle(RetroVersion version) {
		edited.setEnabled(version, !edited.isEnabled(version));
		refreshMessages();
	}

	private void setAll(boolean enabled) {
		for (RetroVersion version : entries()) {
			edited.setEnabled(version, enabled);
		}
		refreshMessages();
	}

	private void refreshMessages() {
		for (Card card : cards) {
			card.button.setMessage(cardMessage(card.version));
		}
		header = font.split(headerText(), listRight - listLeft);
		int top = listTop();
		if (top != listTop) rebuildWidgets();
	}

	private static Button.Builder toggle(String key, BooleanSupplier getter, Consumer<Boolean> setter) {
		return Button.builder(toggleMessage(key, getter.getAsBoolean()), button -> {
			boolean value = !getter.getAsBoolean();
			setter.accept(value);
			button.setMessage(toggleMessage(key, value));
		}).tooltip(Tooltip.create(Component.translatable(key + ".tooltip")));
	}

	static Component toggleMessage(String key, boolean value) {
		return Component.translatable(key, value ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF);
	}

	private Component cardMessage(RetroVersion version) {
		return Component.translatable(
				"retrorama.config.card.narration",
				version.label(),
				Component.translatable(edited.isEnabled(version) ? "retrorama.config.enabled" : "retrorama.config.disabled")
		);
	}

	private int scrollbarLeft() {
		return listRight - PADDING - SCROLLBAR_WIDTH;
	}

	private int thumbSize() {
		int track = viewBottom() - viewTop();
		return Math.min(track, Math.max(16, track * track / Math.max(contentHeight, 1)));
	}

	private void updateDrag(int mouseY) {
		int max = maxScroll();
		if (grabbed) {
			grabbed = false;
			if (max > 0) {
				int thumbTop = viewTop() + (int) ((viewBottom() - viewTop() - thumbSize()) * scroll / max);
				dragOffset = mouseY >= thumbTop && mouseY < thumbTop + thumbSize() ? mouseY - thumbTop : thumbSize() / 2.0;
				dragging = true;
			}
		}
		if (!isDragging()) dragging = false;
		if (dragging) {
			int range = viewBottom() - viewTop() - thumbSize();
			scroll = range <= 0 ? 0 : Math.clamp((mouseY - dragOffset - viewTop()) * max / range, 0, max);
		}
	}

	@Override
	//? if >=26.4-alpha {
	public void extractRenderState(@NotNull GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		int mouseX = graphics.mouseX();
		int mouseY = graphics.mouseY();
		float partialTick = 0.0F;
	//?} else {
	/*//~ if <26.1 'extractRenderState' -> 'render'
	public void extractRenderState(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		//~ if <26.1 'extractRenderState' -> 'render'
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
	*///?}
		GuiCompat.centered(graphics, font, title, (listRight + MARGIN + width - MARGIN) / 2, TITLE_Y, COLOR_WHITE);
		int headerCenter = (listLeft + listRight) / 2;
		for (int i = 0; i < header.size(); i++) {
			GuiCompat.centered(graphics, font, header.get(i), headerCenter, TITLE_Y + i * LINE_HEIGHT, COLOR_WHITE);
		}

		updateDrag(mouseY);
		layoutCards(mouseX, mouseY);

		graphics.fill(listLeft - 1, listTop - 1, listRight + 1, listBottom + 1, 0xFF000000);
		graphics.fill(listLeft, listTop, listRight, listBottom, 0xFF8B8B8B);
		graphics.fill(listLeft + 1, listTop + 1, listRight - 1, listBottom - 1, 0xC0101010);

		graphics.enableScissor(listLeft + 1, clipTop(), listRight - 1, clipBottom());
		RetroVersion active = RetroramaManager.active();
		boolean mouseInView = inView(mouseX, mouseY);
		for (Card card : cards) {
			int y = card.button.getY();
			if (y + card.button.getHeight() <= clipTop() || y >= clipBottom()) continue;
			if (card.image != null) GuiCompat.render(card.image, graphics, mouseX, mouseY, partialTick);
			drawCard(graphics, card, card.version.equals(active), mouseInView, mouseX, mouseY);
			for (Button extra : card.extras) {
				GuiCompat.render(extra, graphics, mouseX, mouseY, partialTick);
			}
		}
		graphics.disableScissor();

		int max = maxScroll();
		if (max > 0) {
			int left = scrollbarLeft();
			int thumb = thumbSize();
			int thumbTop = viewTop() + (int) ((viewBottom() - viewTop() - thumb) * scroll / max);
			graphics.fill(left, viewTop(), left + SCROLLBAR_WIDTH, viewBottom(), 0xFF000000);
			graphics.fill(left, thumbTop, left + SCROLLBAR_WIDTH, thumbTop + thumb, 0xFF808080);
			graphics.fill(left, thumbTop, left + SCROLLBAR_WIDTH - 1, thumbTop + thumb - 1, 0xFFC0C0C0);
		}

		if (customTab && cards.isEmpty()) {
			int centerX = (listLeft + listRight) / 2;
			int centerY = (listTop + listBottom) / 2;
			int textWidth = listRight - listLeft - PADDING * 2;
			List<FormattedCharSequence> lines = new ArrayList<>(font.split(Component.translatable("retrorama.config.custom.empty"), textWidth));
			int hintStart = lines.size();
			KeyMapping key = RetroramaKeys.PANORAMA;
			if (key != null) {
				Component hint = key.isUnbound()
						? Component.translatable("retrorama.config.custom.bind", Component.translatable("key.retrorama.panorama"))
						: Component.translatable("retrorama.config.custom.press", key.getTranslatedKeyMessage());
				lines.addAll(font.split(hint, textWidth));
			}
			int startY = centerY - lines.size() * LINE_HEIGHT / 2;
			for (int i = 0; i < lines.size(); i++) {
				GuiCompat.centered(graphics, font, lines.get(i), centerX, startY + i * LINE_HEIGHT, i < hintStart ? COLOR_WHITE : COLOR_GRAY);
			}
		}
	}

	private boolean noneEnabled() {
		for (RetroVersion version : RetroramaManager.builtIn()) {
			if (edited.isEnabled(version)) return false;
		}
		for (RetroVersion version : RetroramaManager.custom()) {
			if (edited.isEnabled(version)) return false;
		}
		return true;
	}

	private void drawCard(GuiGraphicsExtractor graphics, Card card, boolean active, boolean mouseInView, int mouseX, int mouseY) {
		Button button = card.button;
		RetroVersion version = card.version;
		boolean enabled = edited.isEnabled(version);
		int x = button.getX();
		int y = button.getY();
		int w = button.getWidth();

		boolean hovered = mouseInView && mouseX >= x && mouseY >= y && mouseX < x + w && mouseY < y + button.getHeight();
		int border = hovered || button.isFocused() ? COLOR_WHITE : active ? COLOR_GREEN : 0xFF000000;
		graphics.fill(x - 1, y - 1, x + w + 1, y, border);
		graphics.fill(x - 1, y + thumbHeight, x + w + 1, y + thumbHeight + 1, border);
		graphics.fill(x - 1, y, x, y + thumbHeight, border);
		graphics.fill(x + w, y, x + w + 1, y + thumbHeight, border);

		if (card.image == null) {
			graphics.fill(x, y, x + w, y + thumbHeight, 0xFF1E1E1E);
			Component status = Component.translatable(Previews.hasFailed(version) ? "retrorama.config.unavailable" : "retrorama.config.downloading");
			GuiCompat.centered(graphics, font, status, x + w / 2, y + (thumbHeight - 8) / 2, COLOR_GRAY);
		}

		if (!enabled) {
			graphics.fill(x, y, x + w, y + thumbHeight, 0xB0000000);
			GuiCompat.centered(graphics, font, Component.translatable("retrorama.config.disabled"), x + w / 2, y + (thumbHeight - 8) / 2, COLOR_RED);
		}

		if (active) {
			Component badge = Component.translatable("retrorama.config.active");
			int badgeWidth = font.width(badge) + 6;
			graphics.fill(x, y, x + badgeWidth, y + 11, 0xC0000000);
			GuiCompat.text(graphics, font, badge, x + 3, y + 2, COLOR_GREEN);
		}

		if (overridingPack != null && RetroramaManager.isCurrent(version)) {
			String name = ellipsize(overridingPack.getString(), w - 10);
			int badgeWidth = font.width(name) + 6;
			graphics.fill(x + w - badgeWidth, y + thumbHeight - 11, x + w, y + thumbHeight, 0xC0000000);
			GuiCompat.text(graphics, font, Component.literal(name), x + w - badgeWidth + 3, y + thumbHeight - 9, COLOR_YELLOW);
			if (hovered) GuiCompat.tooltip(this, graphics, font, Component.translatable("retrorama.config.replaced_by", overridingPack), mouseX, mouseY);
		}

		String label = ellipsize(version.label().getString(), w);
		GuiCompat.centered(graphics, font, Component.literal(label), x + w / 2, y + thumbHeight + 3, enabled ? COLOR_WHITE : COLOR_GRAY);
	}

	private String ellipsize(String text, int maxWidth) {
		if (font.width(text) <= maxWidth) return text;
		return font.plainSubstrByWidth(text, Math.max(maxWidth - font.width("…"), 0)) + "…";
	}

	@Override
	public void onClose() {
		RetroramaManager.applyConfig(edited.copy());
		GuiCompat.setScreen(parent);
	}

	@Override
	public void removed() {
		if (!keepPreviews) Previews.clear();
	}

	private static final class Card {

		private final RetroVersion version;
		private final Button button;
		private final List<Button> extras;
		private final int offsetY;
		private @Nullable ImageWidget image;

		private Card(RetroVersion version, Button button, List<Button> extras, int offsetY) {
			this.version = version;
			this.button = button;
			this.extras = extras;
			this.offsetY = offsetY;
		}
	}
}
