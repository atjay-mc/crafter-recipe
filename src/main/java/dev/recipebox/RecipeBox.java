package dev.recipebox;

import net.fabricmc.api.ModInitializer;

public class RecipeBox implements ModInitializer {
	public static final String MOD_ID = "recipe_box";
	public static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOGGER.info("Recipe Box loaded");
	}
}
