package dev.crafterrecipebook;

import net.fabricmc.api.ModInitializer;

public class CrafterRecipeBook implements ModInitializer {
	public static final String MOD_ID = "crafter_recipe_book";
	public static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		CrafterRecipeBookItems.init();
		LOGGER.info("Crafter Recipe Book loaded");
	}
}
