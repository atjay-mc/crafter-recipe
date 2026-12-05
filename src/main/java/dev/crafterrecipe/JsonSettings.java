package dev.crafterrecipe;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.reloader.SimpleReloadListener;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;

/** Reading the mod's JSON settings files, shared by the server rules (a datapack's) and the book's look (a resource pack's): a bad value is logged and the default kept. */
public final class JsonSettings {
	private JsonSettings() {}

	/** Hand the file's JSON to {@code onJson} on every reload of {@code type}; an empty object if there is no such file or it cannot be read. */
	public static void onReload(PackType type, String name, Identifier file, Consumer<JsonObject> onJson) {
		ResourceLoader.get(type).registerReloadListener(Identifier.fromNamespaceAndPath(CrafterRecipeBook.MOD_ID, name), new SimpleReloadListener<JsonObject>() {
			@Override
			protected JsonObject prepare(PreparableReloadListener.SharedState state) {
				var resource = state.resourceManager().getResource(file);
				if (resource.isEmpty()) return new JsonObject();
				try (Reader reader = resource.get().openAsReader()) {
					return JsonParser.parseReader(reader).getAsJsonObject();
				} catch (IOException | RuntimeException e) {
					CrafterRecipeBook.LOGGER.warn("Could not read {}, using the defaults", file, e);
					return new JsonObject();
				}
			}

			@Override
			protected void apply(JsonObject json, PreparableReloadListener.SharedState state) {
				onJson.accept(json);
			}
		});
	}

	/** The whole number under {@code key} if it is from {@code min} to {@code max}, else {@code fallback}. {@code source} names the file in the log. */
	public static int intIn(JsonObject json, String key, int fallback, int min, int max, Object source) {
		JsonElement element = json.get(key);
		if (element == null) return fallback;
		try {
			int value = element.getAsBigDecimal().intValueExact(); // getAsInt would silently cut 1.9 to 1 or wrap a huge number
			if (value >= min && value <= max) return value;
		} catch (RuntimeException ignored) {
			// not a number: handled below
		}
		CrafterRecipeBook.LOGGER.warn("{}: \"{}\" must be a whole number from {} to {}, using {}", source, key, min, max, fallback);
		return fallback;
	}

	/** The true or false under {@code key}, else {@code fallback}. {@code source} names the file in the log. */
	public static boolean boolIn(JsonObject json, String key, boolean fallback, Object source) {
		JsonElement element = json.get(key);
		if (element == null) return fallback;
		if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isBoolean()) return element.getAsBoolean();
		CrafterRecipeBook.LOGGER.warn("{}: \"{}\" must be true or false, using {}", source, key, fallback);
		return fallback;
	}
}
