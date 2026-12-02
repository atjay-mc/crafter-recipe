package dev.crafterrecipe.client;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.TextColor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client settings, read once at startup from {@code config/crafter_recipe.json} (created with the defaults if missing; restart the game after editing).
 * Each colour is a hex colour such as "#FFAA00", or a name such as "gold" or "aqua". A bad value is logged and the default is used.
 * "makesColor" is the "Makes 4× Stick" tooltip line, "loreColor" the paragraph about the result item.
 */
public final class CrafterRecipeBookConfig {
	private static final Logger LOGGER = LoggerFactory.getLogger("crafter_recipe");
	private static final String FILE = "crafter_recipe.json", MAKES_COLOR = "makesColor", LORE_COLOR = "loreColor";
	private static final String DEFAULT_MAKES_COLOR = "#FFAA00", DEFAULT_LORE_COLOR = "#AA00AA";

	/** RGB colour of the "Makes ..." tooltip line. */
	public static int makesColor = 0xFFAA00;
	/** RGB colour of the lore paragraph in the tooltip. */
	public static int loreColor = 0xAA00AA;

	private CrafterRecipeBookConfig() {}

	public static void load() {
		Path path = FabricLoader.getInstance().getConfigDir().resolve(FILE);
		JsonObject json = new JsonObject();
		try {
			if (Files.exists(path)) json = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
		} catch (IOException | RuntimeException e) {
			LOGGER.warn("Could not read {}, using the defaults", path, e);
		}
		boolean missing = !json.has(MAKES_COLOR) || !json.has(LORE_COLOR);
		makesColor = color(json, MAKES_COLOR, DEFAULT_MAKES_COLOR);
		loreColor = color(json, LORE_COLOR, DEFAULT_LORE_COLOR);

		if (missing) {
			if (!json.has(MAKES_COLOR)) json.addProperty(MAKES_COLOR, DEFAULT_MAKES_COLOR);
			if (!json.has(LORE_COLOR)) json.addProperty(LORE_COLOR, DEFAULT_LORE_COLOR);
			try {
				Files.writeString(path, new GsonBuilder().setPrettyPrinting().create().toJson(json));
			} catch (IOException e) {
				LOGGER.warn("Could not write {}", path, e);
			}
		}
	}

	/** The colour under {@code key} as RGB, or {@code fallback} (also logged) if it is missing or not a colour. */
	private static int color(JsonObject json, String key, String fallback) {
		String text = json.has(key) ? json.get(key).getAsString() : fallback;
		var parsed = TextColor.parseColor(text).result();
		if (parsed.isPresent()) return parsed.get().getValue();
		LOGGER.warn("{}: \"{}\" under {} is not a colour (use \"#RRGGBB\" or a name such as \"gold\"), using {}", FILE, text, key, fallback);
		return TextColor.parseColor(fallback).result().orElseThrow().getValue();
	}
}
