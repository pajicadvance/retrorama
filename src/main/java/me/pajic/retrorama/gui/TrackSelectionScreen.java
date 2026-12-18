package me.pajic.retrorama.gui;

import me.pajic.retrorama.config.RetroramaConfig;
import me.pajic.retrorama.core.RetroVersion;
import me.pajic.retrorama.core.RetroramaManager;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class TrackSelectionScreen extends Screen {

	private static final int BUTTON_WIDTH = 200;
	private static final int GAP = 4;
	private static final int ROW = 24;
	private static final int COLOR_WHITE = 0xFFFFFFFF;
	private static final int COLOR_GRAY = 0xFF9A9A9A;

	private final Screen parent;
	private final Set<String> selected;
	private final List<RetroVersion.Track> tracks;
	private final List<TrackButton> buttons = new ArrayList<>();
	private int page;
	private int pageCount;

	public TrackSelectionScreen(Screen parent, RetroramaConfig edited, RetroVersion version) {
		super(Component.translatable("retrorama.config.tracks.title", version.label()));
		this.parent = parent;
		this.selected = edited.customTracks(version.id());
		this.tracks = RetroramaManager.selectableTracks();
	}

	@Override
	protected void init() {
		buttons.clear();
		int columns = width >= BUTTON_WIDTH * 2 + GAP + 20 ? 2 : 1;
		int top = 46;
		int bottom = height - 58;
		int rows = Math.max(1, (bottom - top) / ROW);
		int perPage = rows * columns;
		pageCount = Math.max(1, (tracks.size() + perPage - 1) / perPage);
		page = Math.min(page, pageCount - 1);
		int gridWidth = columns * BUTTON_WIDTH + (columns - 1) * GAP;
		int gridX = (width - gridWidth) / 2;
		int start = page * perPage;
		int end = Math.min(tracks.size(), start + perPage);
		for (int i = start; i < end; i++) {
			RetroVersion.Track track = tracks.get(i);
			int index = i - start;
			int x = gridX + (index % columns) * (BUTTON_WIDTH + GAP);
			int y = top + (index / columns) * ROW;
			Button button = addRenderableWidget(Button.builder(message(track), b -> toggle(track))
					.bounds(x, y, BUTTON_WIDTH, 20).build());
			buttons.add(new TrackButton(track, button));
		}

		int arrowY = height - 54;
		Button previous = addRenderableWidget(Button.builder(Component.literal("<"), b -> changePage(-1))
				.bounds(width / 2 - 64, arrowY, 20, 20).build());
		Button next = addRenderableWidget(Button.builder(Component.literal(">"), b -> changePage(1))
				.bounds(width / 2 + 44, arrowY, 20, 20).build());
		previous.active = page > 0;
		next.active = page < pageCount - 1;
		GuiCompat.setVisible(previous, pageCount > 1);
		GuiCompat.setVisible(next, pageCount > 1);

		int rowWidth = Math.min(408, width - 20);
		int rowX = (width - rowWidth) / 2;
		int actionWidth = (rowWidth - 8) / 3;
		int actionY = height - 28;
		addRenderableWidget(Button.builder(Component.translatable("retrorama.config.tracks.all"), b -> {
			for (RetroVersion.Track track : tracks) selected.add(track.name());
			refresh();
		}).bounds(rowX, actionY, actionWidth, 20).build());
		addRenderableWidget(Button.builder(Component.translatable("retrorama.config.tracks.clear"), b -> {
			selected.clear();
			refresh();
		}).bounds(rowX + actionWidth + 4, actionY, actionWidth, 20).build());
		addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
				.bounds(rowX + (actionWidth + 4) * 2, actionY, rowWidth - (actionWidth + 4) * 2, 20).build());
	}

	private void changePage(int delta) {
		page = Math.clamp(page + delta, 0, pageCount - 1);
		rebuildWidgets();
	}

	private void toggle(RetroVersion.Track track) {
		if (!selected.remove(track.name())) selected.add(track.name());
		refresh();
	}

	private void refresh() {
		for (TrackButton button : buttons) {
			button.button().setMessage(message(button.track()));
		}
	}

	private Component message(RetroVersion.Track track) {
		Component title = Component.literal(RetroramaManager.trackTitle(track));
		return selected.contains(track.name())
				? Component.literal("✔ ").append(title).withStyle(ChatFormatting.GREEN)
				: title.copy().withStyle(ChatFormatting.GRAY);
	}

	@Override
	//? if >=26.4-alpha {
	public void extractRenderState(@NotNull GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
	//?} else {
	/*//~ if <26.1 'extractRenderState' -> 'render'
	public void extractRenderState(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		//~ if <26.1 'extractRenderState' -> 'render'
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
	*///?}
		GuiCompat.centered(graphics, font, title, width / 2, 8, COLOR_WHITE);
		Component hint = selected.isEmpty()
				? Component.translatable("retrorama.config.tracks.any")
				: Component.translatable(selected.size() == 1 ? "retrorama.config.tracks.selected.one" : "retrorama.config.tracks.selected", selected.size());
		GuiCompat.centered(graphics, font, hint, width / 2, 24, COLOR_GRAY);
		if (pageCount > 1) {
			GuiCompat.centered(graphics, font, Component.translatable("retrorama.config.page", page + 1, pageCount), width / 2, height - 48, COLOR_GRAY);
		}
	}

	@Override
	public void onClose() {
		GuiCompat.setScreen(parent);
	}

	private record TrackButton(RetroVersion.Track track, Button button) {}
}
