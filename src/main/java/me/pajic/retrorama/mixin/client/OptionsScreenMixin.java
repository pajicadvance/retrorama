package me.pajic.retrorama.mixin.client;

import me.pajic.retrorama.core.RetroramaManager;
import me.pajic.retrorama.gui.RetroramaConfigScreen;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(OptionsScreen.class)
public abstract class OptionsScreenMixin extends Screen {

	@Unique private Button retrorama$button;

	protected OptionsScreenMixin(Component title) {
		super(title);
	}

	@Inject(
			method = "init",
			at = @At("TAIL")
	)
	private void addRetroramaButton(CallbackInfo ci) {
		Screen parent = this;
		retrorama$button = addRenderableWidget(Button.builder(Component.translatable("retrorama.options.button"), b ->
				//~ if <26.1 'setScreenAndShow' -> 'setScreen'
				minecraft.setScreenAndShow(new RetroramaConfigScreen(parent))
		).build());
		retrorama$updateButton();
	}

	@Inject(
			method = "repositionElements",
			at = @At("TAIL")
	)
	private void repositionRetroramaButton(CallbackInfo ci) {
		if (retrorama$button != null && getFocused() == retrorama$button) setFocused(null);
		retrorama$updateButton();
	}

	@Unique
	private void retrorama$updateButton() {
		if (retrorama$button == null) return;
		AbstractWidget done = retrorama$findDoneButton();
		int doneX = done != null ? done.getX() : (width - 200) / 2;
		int y = done != null ? done.getY() : height - 27;
		int buttonHeight = done != null ? done.getHeight() : 20;
		int buttonWidth = Math.min(90, doneX - 8);
		//? if >=26.4-alpha {
		retrorama$button.setVisible(RetroramaManager.config().optionsButton && buttonWidth >= 40);
		//?} else
		//retrorama$button.visible = RetroramaManager.config().optionsButton && buttonWidth >= 40;
		retrorama$button.setRectangle(Math.max(buttonWidth, 0), buttonHeight, 4, y);
	}

	@Unique
	private @Nullable AbstractWidget retrorama$findDoneButton() {
		for (GuiEventListener child : children()) {
			if (child != retrorama$button && child instanceof Button button && button.getMessage().equals(CommonComponents.GUI_DONE)) {
				return button;
			}
		}
		return null;
	}
}
