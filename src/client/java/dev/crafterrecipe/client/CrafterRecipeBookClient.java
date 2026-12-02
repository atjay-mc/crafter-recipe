package dev.crafterrecipe.client;

import dev.crafterrecipe.CrafterRecipeBookMenus;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.gui.screens.MenuScreens;

public class CrafterRecipeBookClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		// MenuScreens.register is made accessible by crafter_recipe.classtweaker (Fabric's own tweaker is not transitive).
		MenuScreens.register(CrafterRecipeBookMenus.BOOK, CrafterRecipeBookScreen::new);
	}
}
