package dev.crafterrecipe.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * An optional per-player override of the book's colours, read once at startup from {@code config/crafter_recipe.json}. The file is never created:
 * write it yourself with only the colours you want to change, for example {@code {"makesColor": "aqua"}}. Keys: headingColor, ornamentColor,
 * bannedColor, makesColor, loreColor. Each is a hex colour such as "#FFAA00" or a name such as "gold". What is set here wins over the resource pack's
 * {@code style.json} (see {@link CrafterRecipeBookStyle}), which wins over the built-in look. A bad value is logged and ignored.
 */
public final class CrafterRecipeBookConfig {
	private static final Logger LOGGER = LoggerFactory.getLogger("crafter_recipe");
	private static final String FILE = "crafter_recipe.json";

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
			LOGGER.warn("Could not read {}, ignoring it", path, e);
		}
	}
}
