package me.pajic.retrorama.core;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.jetbrains.annotations.Nullable;

//? if >=1.21.6 && <1.21.11 {
/*import me.pajic.retrorama.Retrorama;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
*///?}

public final class RetroramaKeys {

	private static final String PANORAMA_NAME = "key.retrorama.panorama";
	private static final String DEFAULT_KEY = "key.keyboard.f6";
	public static final @Nullable KeyMapping PANORAMA = create(PANORAMA_NAME);

	private static @Nullable KeyMapping create(String name) {
		int key = InputConstants.getKey(DEFAULT_KEY).getValue();
		//? if >=1.21.11 {
		return new KeyMapping(name, key, KeyMapping.Category.MISC);
		//?} else if >=1.21.6 {
		/*try {
			for (Constructor<?> constructor : KeyMapping.class.getConstructors()) {
				Class<?>[] types = constructor.getParameterTypes();
				if (types.length == 3 && types[0] == String.class && types[1] == int.class) {
					Object category = types[2] == String.class ? "key.categories.misc" : miscCategory(types[2]);
					if (category != null) return (KeyMapping) constructor.newInstance(name, key, category);
				}
			}
		} catch (ReflectiveOperationException | RuntimeException e) {
			Retrorama.LOGGER.error("Failed to create key mapping {}", name, e);
			return null;
		}
		Retrorama.LOGGER.error("No usable key mapping constructor for {}", name);
		return null;
		*///?} else {
		/*return new KeyMapping(name, key, "key.categories.misc");
		*///?}
	}

	//? if >=1.21.6 && <1.21.11 {
	/*private static Object miscCategory(Class<?> type) throws IllegalAccessException {
		for (Field field : type.getDeclaredFields()) {
			if (Modifier.isStatic(field.getModifiers()) && field.getType() == type) {
				field.setAccessible(true);
				Object value = field.get(null);
				if (value != null && value.toString().contains("misc")) return value;
			}
		}
		return null;
	}
	*///?}
}
