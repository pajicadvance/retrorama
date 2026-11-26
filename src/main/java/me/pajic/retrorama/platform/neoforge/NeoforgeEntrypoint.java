package me.pajic.retrorama.platform.neoforge;

//? if neoforge {

/*import me.pajic.retrorama.Retrorama;
import me.pajic.retrorama.gui.RetroramaConfigScreen;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = Retrorama.MOD_ID, dist = Dist.CLIENT)
public class NeoforgeEntrypoint {

	public NeoforgeEntrypoint(ModContainer container) {
		Retrorama.init();
		container.registerExtensionPoint(IConfigScreenFactory.class, new IConfigScreenFactory() {
			@Override
			public Screen createScreen(ModContainer modContainer, Screen parent) {
				return new RetroramaConfigScreen(parent);
			}
		});
	}
}
*///?}
