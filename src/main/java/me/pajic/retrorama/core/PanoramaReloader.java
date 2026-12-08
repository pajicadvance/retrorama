package me.pajic.retrorama.core;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureManager;

//? if >=26.4-alpha {
import net.minecraft.client.renderer.texture.CubemapTextureProvider;
import net.minecraft.resources.Identifier;
//?} else if >=1.21.6 {
/*import net.minecraft.client.renderer.texture.CubeMapTexture;
import net.minecraft.resources.Identifier;
*///?}

public final class PanoramaReloader {

	public static void reload() {
		TextureManager textureManager = Minecraft.getInstance().getTextureManager();
		//? if >=26.4-alpha {
		Identifier location = RetroramaManager.panoramaLocation();
		textureManager.registerProvider(location, new CubemapTextureProvider());
		textureManager.getTexture(location);
		//?} else if >=1.21.6 {
		/*Identifier location = RetroramaManager.panoramaLocation();
		textureManager.registerAndLoad(location, new CubeMapTexture(location));
		*///?} else {
		/*for (int face = 0; face < 6; face++) {
			textureManager.release(RetroramaManager.panoramaFaceLocation(face));
		}
		*///?}
	}
}
