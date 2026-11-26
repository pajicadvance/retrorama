package me.pajic.retrorama.platform.fabric;

//? if fabric {

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import dev.kikugie.fletching_table.annotation.fabric.Entrypoint;
import me.pajic.retrorama.gui.RetroramaConfigScreen;
import org.jetbrains.annotations.NotNull;

@Entrypoint("modmenu")
public class ModMenuIntegration implements ModMenuApi {

	@Override @NotNull
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return RetroramaConfigScreen::new;
	}
}
//?}
