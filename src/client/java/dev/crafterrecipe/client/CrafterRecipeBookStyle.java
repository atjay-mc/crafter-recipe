package dev.crafterrecipe.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.crafterrecipe.CrafterRecipeBook;
import dev.crafterrecipe.JsonSettings;
import java.util.Arrays;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import org.jspecify.annotations.Nullable;

/**
 * How the book looks, read from {@code assets/crafter_recipe/style.json} on every resource reload (F3+T), so a resource pack restyles the book by
 * replacing that file. The built-in file is the default; the player's {@link CrafterRecipeBookConfig} wins over the pack for the colours.
 * <pre>
 * { "heading_color": "#7A4A0A", "heading_bold": true, "heading_font": "minecraft:default", "ornament": true,
 *   "ornament_color": "#B07A1E", "banned_color": "#AA0000", "makes_color": "#FFAA00", "lore_color": "#AA00AA",
 *   "generation_color": "#5555FF", "ghost_color": "#8B8B8B", "ghost_alpha": 128, "blocked_color": "#8B2A2A", "blocked_alpha": 40 }
 * </pre>
 * Colours are "#RRGGBB" or a name such as "gold". "heading_font" is the id of any font (a pack can add its own in assets/&lt;namespace&gt;/font/).
 * A missing key or a bad value (logged) keeps the built-in value. Only looks live here: the layout and the behaviour stay in code.
 */
public final class CrafterRecipeBookStyle {
	private static final Identifier FILE = Identifier.fromNamespaceAndPath(CrafterRecipeBook.MOD_ID, "style.json");
	/** Colours are stored as RGB; this makes one opaque for drawing. */
	public static final int OPAQUE = 0xFF000000;
	private static final int GHOST_ALPHA = 128, BLOCKED_ALPHA = 40;
	/** How the player's config file is named in the log. */
	private static final String CONFIG_SOURCE = "config/crafter_recipe.json";

	/** Every colour: its key in style.json, its key in the player's config and the built-in value. The settings screen lists them in this order. */
	public enum Colour {
		HEADING("heading_color", "headingColor", 0x7A4A0A),
		ORNAMENT("ornament_color", "ornamentColor", 0xB07A1E),
		BANNED("banned_color", "bannedColor", 0xAA0000),
		MAKES("makes_color", "makesColor", 0xFFAA00),
		LORE("lore_color", "loreColor", 0xAA00AA),
		/** The "Recipe Book (Original / Copy)" line in the tooltip: vanilla's blue. */
		GENERATION("generation_color", "generationColor", 0x5555FF),
		/** The fill of an open slot the recipe leaves empty. */
		BLOCKED("blocked_color", "blockedColor", 0x8B2A2A),
		/** The overlay drawn over the faint placeholder items in the Crafter. Last, so its fade box follows it in the settings screen. */
		GHOST("ghost_color", "ghostColor", 0x8B8B8B);

		private final String packKey;
		public final String configKey;
		private final int builtIn;
		private volatile int value;

		Colour(String packKey, String configKey, int builtIn) {
			this.packKey = packKey;
			this.configKey = configKey;
			this.builtIn = builtIn;
			this.value = builtIn;
		}

		/** The colour in use, as RGB. */
		public int rgb() {
			return value;
		}

		/** The pack's value, else the built-in one. */
		private int fromPack(JsonObject pack) {
			Integer parsed = parseColor(pack, packKey, FILE.toString());
			return parsed != null ? parsed : builtIn;
		}
	}

	/** The strength (0 to 255) of the overlay over a ghost item. */
	private static volatile int ghostAlpha = GHOST_ALPHA;
	/** The strength (0 to 255) of the fill over a blocked slot. */
	private static volatile int blockedAlpha = BLOCKED_ALPHA;
	/** The last style.json read, kept so the settings screen can apply a changed config without a resource reload. */
	private static volatile JsonObject lastPack = new JsonObject();
	private static volatile boolean headingBold = true, ornament = true;
	private static volatile @Nullable FontDescription headingFont;

	private CrafterRecipeBookStyle() {}

	/** The overlay drawn over a ghost item, as ARGB: the higher the alpha, the fainter the item. */
	public static int ghostOverlay() {
		return ghostAlpha << 24 | Colour.GHOST.rgb();
	}

	/** The fill of a blocked slot, as ARGB. */
	public static int blockedOverlay() {
		return blockedAlpha << 24 | Colour.BLOCKED.rgb();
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
		lastPack = pack;
		JsonObject config = CrafterRecipeBookConfig.overrides();
		for (Colour colour : Colour.values()) {
			Integer own = parseColor(config, colour.configKey, CONFIG_SOURCE);
			colour.value = own != null ? own : colour.fromPack(pack);
		}
		ghostAlpha = JsonSettings.intIn(config, CrafterRecipeBookConfig.ALPHA_KEY, packAlpha(pack), 0, 255, CONFIG_SOURCE);
		blockedAlpha = JsonSettings.intIn(pack, "blocked_alpha", BLOCKED_ALPHA, 0, 255, FILE);
		headingBold = JsonSettings.boolIn(pack, "heading_bold", true, FILE);
		ornament = JsonSettings.boolIn(pack, "ornament", true, FILE);
		headingFont = font(pack, "heading_font");
	}

	private static int packAlpha(JsonObject pack) {
		return JsonSettings.intIn(pack, "ghost_alpha", GHOST_ALPHA, 0, 255, FILE);
	}

	/**
	 * The value of a config key without the player's config: the pack's style.json value, else the built-in one (a colour as RGB, or the ghost fade). The settings
	 * screen shows it in the box and saves a key only when the player typed something else. Logs a bad pack value, so call it once per screen, not per frame.
	 */
	public static int defaultFor(String configKey) {
		if (configKey.equals(CrafterRecipeBookConfig.ALPHA_KEY)) return packAlpha(lastPack);
		return Arrays.stream(Colour.values()).filter(colour -> colour.configKey.equals(configKey)).findFirst().orElseThrow().fromPack(lastPack);
	}

	/** Apply the current config (after the settings screen saved it) on top of the pack's style.json that was last read. */
	public static void reapply() {
		apply(lastPack);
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
		JsonSettings.onReload(PackType.CLIENT_RESOURCES, "style", FILE, CrafterRecipeBookStyle::apply);
	}
}
