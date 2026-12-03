package dev.crafterrecipe;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.reloader.SimpleReloadListener;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;

/**
 * The book's server-side settings, read from {@code data/crafter_recipe/rules.json} on every data reload, so a datapack (or a modpack) can change them
 * without code: the highest-priority pack that has the file wins. The core behaviour stays in code; this only holds numbers and switches.
 * <pre>
 * { "max_title_length": 32, "max_copy_generation": 1, "allow_copying": true, "wipe_refunds_original": true }
 * </pre>
 * A missing file, key or a bad value gives the default (bad values are logged). The settings are global to the running server.
 */
public final class CrafterRecipeBookRules {
	public static final Identifier FILE = Identifier.fromNamespaceAndPath(CrafterRecipeBook.MOD_ID, "rules.json");
	public static final int DEFAULT_MAX_TITLE = 32, MAX_TITLE_LIMIT = 256, DEFAULT_MAX_COPY_GENERATION = 1, MAX_COPY_GENERATION_LIMIT = 8;

	private static volatile int maxTitleLength = DEFAULT_MAX_TITLE;
	private static volatile int maxCopyGeneration = DEFAULT_MAX_COPY_GENERATION;
	private static volatile boolean allowCopying = true;
	private static volatile boolean wipeRefundsOriginal = true;

	private CrafterRecipeBookRules() {}

	/** True (the default): wiping an original signed book in a grindstone gives back the items it was signed with. Copies never do. */
	public static boolean wipeRefundsOriginal() {
		return wipeRefundsOriginal;
	}

	/** The longest title a player can sign with (the same default as a written book). */
	public static int maxTitleLength() {
		return maxTitleLength;
	}

	/** A book can be copied while its generation is at most this: 0 is the original, 1 a copy of it, and so on. Vanilla written books are 1. */
	public static int maxCopyGeneration() {
		return maxCopyGeneration;
	}

	/** False turns copying off completely (the copy recipe never matches). */
	public static boolean allowCopying() {
		return allowCopying;
	}

	/** Set the rules from the JSON of rules.json ({@code null} or an empty object gives the defaults). Bad values are logged and replaced by the default. */
	public static void apply(JsonObject json) {
		maxTitleLength = intIn(json, "max_title_length", DEFAULT_MAX_TITLE, 1, MAX_TITLE_LIMIT);
		maxCopyGeneration = intIn(json, "max_copy_generation", DEFAULT_MAX_COPY_GENERATION, 0, MAX_COPY_GENERATION_LIMIT);
		allowCopying = boolIn(json, "allow_copying", true);
		wipeRefundsOriginal = boolIn(json, "wipe_refunds_original", true);
	}

	private static int intIn(JsonObject json, String key, int fallback, int min, int max) {
		JsonElement element = json.get(key);
		if (element == null) return fallback;
		try {
			int value = element.getAsInt();
			if (value >= min && value <= max) return value;
		} catch (RuntimeException ignored) {
			// not a number: handled below
		}
		CrafterRecipeBook.LOGGER.warn("{}: \"{}\" must be a whole number from {} to {}, using {}", FILE, key, min, max, fallback);
		return fallback;
	}

	private static boolean boolIn(JsonObject json, String key, boolean fallback) {
		JsonElement element = json.get(key);
		if (element == null) return fallback;
		if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isBoolean()) return element.getAsBoolean();
		CrafterRecipeBook.LOGGER.warn("{}: \"{}\" must be true or false, using {}", FILE, key, fallback);
		return fallback;
	}

	/** Register the reload listener: call once from the mod entrypoint. */
	public static void init() {
		ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(Identifier.fromNamespaceAndPath(CrafterRecipeBook.MOD_ID, "rules"), new Loader());
	}

	private static final class Loader extends SimpleReloadListener<JsonObject> {
		@Override
		protected JsonObject prepare(PreparableReloadListener.SharedState state) {
			var resource = state.resourceManager().getResource(FILE);
			if (resource.isEmpty()) return new JsonObject();
			try (Reader reader = resource.get().openAsReader()) {
				return JsonParser.parseReader(reader).getAsJsonObject();
			} catch (IOException | RuntimeException e) {
				CrafterRecipeBook.LOGGER.warn("Could not read {}, using the default rules", FILE, e);
				return new JsonObject();
			}
		}

		@Override
		protected void apply(JsonObject json, PreparableReloadListener.SharedState state) {
			CrafterRecipeBookRules.apply(json);
		}
	}
}
