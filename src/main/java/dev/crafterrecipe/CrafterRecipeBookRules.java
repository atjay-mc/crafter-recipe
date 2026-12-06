package dev.crafterrecipe;

import com.google.gson.JsonObject;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;

/**
 * The book's server-side settings, read from {@code data/crafter_recipe/rules.json} on every data reload, so a datapack (or a modpack) can change them
 * without code: the highest-priority pack that has the file wins. The core behaviour stays in code; this only holds numbers and switches.
 * <pre>
 * { "max_title_length": 32, "max_copy_generation": 1, "allow_copying": true, "wipe_refunds_original": true, "books_per_bundle": 64 }
 * </pre>
 * A missing file, key or a bad value gives the default (bad values are logged). The settings are global to the running server.
 */
public final class CrafterRecipeBookRules {
	private static final Identifier FILE = Identifier.fromNamespaceAndPath(CrafterRecipeBook.MOD_ID, "rules.json");
	private static final int DEFAULT_MAX_TITLE = 32, MAX_TITLE_LIMIT = 256, DEFAULT_MAX_COPY_GENERATION = 1, MAX_COPY_GENERATION_LIMIT = 8;

	private static volatile int maxTitleLength = DEFAULT_MAX_TITLE;
	private static volatile int maxCopyGeneration = DEFAULT_MAX_COPY_GENERATION;
	private static volatile boolean allowCopying = true;
	private static volatile boolean wipeRefundsOriginal = true;
	private static volatile int booksPerBundle = 64;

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

	/** How many recipe books or Locked Crafters fill a bundle: 64 (the default) weighs each as 1/64, 1 gives vanilla's whole bundle. */
	public static int booksPerBundle() {
		return booksPerBundle;
	}

	/** The client takes the server's value (bundles are weighed on both sides): see {@link BundleRulePayload}. */
	public static void setBooksPerBundle(int count) {
		booksPerBundle = count;
	}

	/** Set the rules from the JSON of rules.json (an empty object gives the defaults). Bad values are logged and replaced by the default. */
	public static void apply(JsonObject json) {
		maxTitleLength = JsonSettings.intIn(json, "max_title_length", DEFAULT_MAX_TITLE, 1, MAX_TITLE_LIMIT, FILE);
		maxCopyGeneration = JsonSettings.intIn(json, "max_copy_generation", DEFAULT_MAX_COPY_GENERATION, 0, MAX_COPY_GENERATION_LIMIT, FILE);
		allowCopying = JsonSettings.boolIn(json, "allow_copying", true, FILE);
		wipeRefundsOriginal = JsonSettings.boolIn(json, "wipe_refunds_original", true, FILE);
		booksPerBundle = JsonSettings.intIn(json, "books_per_bundle", 64, 1, 64, FILE);
	}

	/** Register the reload listener: call once from the mod entrypoint. */
	public static void init() {
		JsonSettings.onReload(PackType.SERVER_DATA, "rules", FILE, CrafterRecipeBookRules::apply);
	}
}
