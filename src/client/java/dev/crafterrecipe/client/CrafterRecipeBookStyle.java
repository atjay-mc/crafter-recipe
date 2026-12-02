package dev.crafterrecipe.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.crafterrecipe.CrafterRecipeBook;
import java.io.IOException;
import java.io.Reader;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.reloader.SimpleReloadListener;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import org.jspecify.annotations.Nullable;

/**
 * How the book looks, read from {@code assets/crafter_recipe/style.json} on every resource reload (F3+T), so a resource pack restyles the book by
 * replacing that file. The built-in file is the default; the player's {@link CrafterRecipeBookConfig} wins over the pack for the colours.
 * <pre>
 * { "heading_color": "#7A4A0A", "heading_bold": true, "heading_font": "minecraft:default", "ornament": true,
 *   "ornament_color": "#B07A1E", "banned_color": "#AA0000", "makes_color": "#FFAA00", "lore_color": "#AA00AA" }
 * </pre>
 * Colours are "#RRGGBB" or a name such as "gold". "heading_font" is the id of any font (a pack can add its own in assets/&lt;namespace&gt;/font/).
 * A missing key or a bad value (logged) keeps the built-in value. Only looks live here: the layout and the behaviour stay in code.
 */
public final class CrafterRecipeBookStyle {
	public static final Identifier FILE = Identifier.fromNamespaceAndPath(CrafterRecipeBook.MOD_ID, "style.json");
	/** Colours are stored as RGB; this makes one opaque for drawing. */
	public static final int OPAQUE = 0xFF000000;

	private static volatile int headingColor = 0x7A4A0A, ornamentColor = 0xB07A1E, bannedColor = 0xAA0000, makesColor = 0xFFAA00, loreColor = 0xAA00AA;
	private static volatile boolean headingBold = true, ornament = true;
	private static volatile @Nullable FontDescription headingFont;

	private CrafterRecipeBookStyle() {}

	public static int headingColor() {
		return headingColor;
	}

	public static int ornamentColor() {
		return ornamentColor;
	}

	public static int bannedColor() {
		return bannedColor;
	}

	public static int makesColor() {
		return makesColor;
	}

	public static int loreColor() {
		return loreColor;
	}

	public static boolean headingBold() {
		return headingBold;
	}

	/** Whether the rule with the diamond is drawn above and under the heading. */
	public static boolean ornament() {
		return ornament;
	}

	/** The heading's font, or null for the normal one. */
	public static @Nullable FontDescription headingFont() {
		return headingFont;
	}

	/** Set the style from the pack's style.json, then the player's config on top. Bad values are logged and keep the built-in value. */
	public static void apply(JsonObject pack) {
		JsonObject config = CrafterRecipeBookConfig.overrides();
		headingColor = color(pack, "heading_color", config, "headingColor", 0x7A4A0A);
		ornamentColor = color(pack, "ornament_color", config, "ornamentColor", 0xB07A1E);
		bannedColor = color(pack, "banned_color", config, "bannedColor", 0xAA0000);
		makesColor = color(pack, "makes_color", config, "makesColor", 0xFFAA00);
		loreColor = color(pack, "lore_color", config, "loreColor", 0xAA00AA);
		headingBold = bool(pack, "heading_bold", true);
		ornament = bool(pack, "ornament", true);
		headingFont = font(pack, "heading_font");
	}

	/** The colour from the config under {@code configKey}, else the pack's under {@code packKey}, else {@code fallback}. */
	private static int color(JsonObject pack, String packKey, JsonObject config, String configKey, int fallback) {
		Integer fromConfig = parseColor(config, configKey, "config/crafter_recipe.json");
		if (fromConfig != null) return fromConfig;
		Integer fromPack = parseColor(pack, packKey, FILE.toString());
		return fromPack != null ? fromPack : fallback;
	}

	private static @Nullable Integer parseColor(JsonObject json, String key, String source) {
		JsonElement element = json.get(key);
		if (element == null) return null;
		try {
			var parsed = TextColor.parseColor(element.getAsString()).result();
			if (parsed.isPresent()) return parsed.get().getValue();
		} catch (RuntimeException ignored) {
			// not a string: handled below
		}
		CrafterRecipeBook.LOGGER.warn("{}: \"{}\" is not a colour (use \"#RRGGBB\" or a name such as \"gold\"), ignoring it", source, key);
		return null;
	}

	private static boolean bool(JsonObject json, String key, boolean fallback) {
		JsonElement element = json.get(key);
		if (element == null) return fallback;
		if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isBoolean()) return element.getAsBoolean();
		CrafterRecipeBook.LOGGER.warn("{}: \"{}\" must be true or false, using {}", FILE, key, fallback);
		return fallback;
	}

	private static @Nullable FontDescription font(JsonObject json, String key) {
		JsonElement element = json.get(key);
		if (element == null) return null;
		Identifier id = null;
		try {
			id = Identifier.tryParse(element.getAsString());
		} catch (RuntimeException ignored) {
			// not a string: handled below
		}
		if (id == null) {
			CrafterRecipeBook.LOGGER.warn("{}: \"{}\" is not a font id, using the normal font", FILE, key);
			return null;
		}
		return id.equals(Identifier.withDefaultNamespace("default")) ? null : new FontDescription.Resource(id);
	}

	/** Register the reload listener: call once from the client entrypoint, after {@link CrafterRecipeBookConfig#load()}. */
	public static void init() {
		ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(Identifier.fromNamespaceAndPath(CrafterRecipeBook.MOD_ID, "style"), new Loader());
	}

	private static final class Loader extends SimpleReloadListener<JsonObject> {
		@Override
		protected JsonObject prepare(PreparableReloadListener.SharedState state) {
			var resource = state.resourceManager().getResource(FILE);
			if (resource.isEmpty()) return new JsonObject();
			try (Reader reader = resource.get().openAsReader()) {
				return JsonParser.parseReader(reader).getAsJsonObject();
			} catch (IOException | RuntimeException e) {
				CrafterRecipeBook.LOGGER.warn("Could not read {}, using the built-in look", FILE, e);
				return new JsonObject();
			}
		}

		@Override
		protected void apply(JsonObject json, PreparableReloadListener.SharedState state) {
			CrafterRecipeBookStyle.apply(json);
		}
	}
}
