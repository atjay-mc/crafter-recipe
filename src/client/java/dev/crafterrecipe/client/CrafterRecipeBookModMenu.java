package dev.crafterrecipe.client;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/** Adds the config button in Mod Menu (only loaded when Mod Menu is installed; the mod works the same without it). */
public class CrafterRecipeBookModMenu implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return CrafterRecipeBookConfigScreen::new;
	}
}
