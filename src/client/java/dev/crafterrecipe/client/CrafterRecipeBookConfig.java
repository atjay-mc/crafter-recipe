package dev.crafterrecipe.client;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.crafterrecipe.CrafterRecipeBook;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/**
 * An optional per-player override of the book's looks, read at startup from {@code config/crafter_recipe.json}. Write it yourself with only the values you
 * want to change, for example {@code {"makesColor": "aqua"}}, or use the settings screen (Mod Menu), which saves it. Keys: headingColor, ornamentColor,
 * bannedColor, makesColor, loreColor, blockedColor, ghostColor (each a hex colour such as "#FFAA00" or a name such as "gold") and ghostAlpha (0 to 255). What is set here wins
 * over the resource pack's {@code style.json} (see {@link CrafterRecipeBookStyle}), which wins over the built-in look. A bad value is logged and ignored.
 */
public final class CrafterRecipeBookConfig {
	private static final String FILE = "crafter_recipe.json";

	/** The ghost strength key (0 to 255; the higher, the fainter). */
	public static final String ALPHA_KEY = "ghostAlpha";

	private static JsonObject overrides = new JsonObject();

	private CrafterRecipeBookConfig() {}

	/** The parsed config file (empty if there is none or it cannot be read). */
	public static JsonObject overrides() {
		return overrides;
	}

	public static void load() {
		Path path = FabricLoader.getInstance().getConfigDir().resolve(FILE);
		overrides = new JsonObject();
		if (!Files.exists(path)) return;
		try {
			overrides = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
		} catch (IOException | RuntimeException e) {
			CrafterRecipeBook.LOGGER.warn("Could not read {}, ignoring it", path, e);
		}
	}

	/**
	 * Save {@code values} as the config file (only the keys set; the settings screen calls this) and use them from now on. Nothing is written when nothing
	 * changed, so the file only appears once a player sets something, and a file with a typo (which could not be read) is not wiped by just closing the screen.
	 */
	public static void save(JsonObject values) {
		if (values.equals(overrides)) return;
		Path path = FabricLoader.getInstance().getConfigDir().resolve(FILE);
		overrides = values;
		try {
			Files.writeString(path, new GsonBuilder().setPrettyPrinting().create().toJson(values) + "\n");
		} catch (IOException e) {
			CrafterRecipeBook.LOGGER.warn("Could not write {}", path, e);
		}
	}
}
