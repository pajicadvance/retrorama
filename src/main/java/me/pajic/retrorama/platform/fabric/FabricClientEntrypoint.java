package me.pajic.retrorama.platform.fabric;

//? if fabric {

import dev.kikugie.fletching_table.annotation.fabric.Entrypoint;
import me.pajic.retrorama.Retrorama;
import net.fabricmc.api.ClientModInitializer;

@Entrypoint("client")
public class FabricClientEntrypoint implements ClientModInitializer {

	@Override
	public void onInitializeClient() {
		Retrorama.init();
	}
}
//?}
