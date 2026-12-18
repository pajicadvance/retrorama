package me.pajic.retrorama.gui;

import me.pajic.retrorama.core.CustomPanoramas;
import me.pajic.retrorama.core.RetroVersion;
import me.pajic.retrorama.core.RetroramaManager;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

public class RenameScreen extends Screen {

	private static final int PANEL_WIDTH = 236;
	private static final int PANEL_HEIGHT = 84;

	private final Screen parent;
	private final RetroVersion version;
	private int panelX;
	private int panelY;
	private EditBox nameBox;
	private Button done;

	public RenameScreen(Screen parent, RetroVersion version) {
		super(Component.translatable("retrorama.config.rename.title"));
		this.parent = parent;
		this.version = version;
	}

	@Override
	protected void init() {
		panelX = (width - PANEL_WIDTH) / 2;
		panelY = (height - PANEL_HEIGHT) / 2;
		int innerX = panelX + 8;
		int innerWidth = PANEL_WIDTH - 16;
		String current = nameBox != null ? nameBox.getValue() : version.label().getString();
		nameBox = new EditBox(font, innerX, panelY + 24, innerWidth, 20, title);
		nameBox.setMaxLength(CustomPanoramas.MAX_NAME_LENGTH);
		nameBox.setValue(current);
		nameBox.setResponder(value -> done.active = !value.isBlank());
		addRenderableWidget(nameBox);
		int buttonWidth = (innerWidth - 4) / 2;
		addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose())
				.bounds(innerX, panelY + 54, buttonWidth, 20).build());
		done = addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> confirm())
				.bounds(innerX + innerWidth - buttonWidth, panelY + 54, buttonWidth, 20).build());
		done.active = !current.isBlank();
		setInitialFocus(nameBox);
	}

	private void confirm() {
		String name = nameBox.getValue();
		if (name.isBlank()) return;
		RetroramaManager.renameCustom(version, name);
		onClose();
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
		GuiCompat.drawPanel(graphics, panelX, panelY, panelX + PANEL_WIDTH, panelY + PANEL_HEIGHT);
		GuiCompat.centered(graphics, font, title, width / 2, panelY + 8, 0xFFFFFFFF);
	}

	@Override
	public void onClose() {
		GuiCompat.setScreen(parent);
	}
}
