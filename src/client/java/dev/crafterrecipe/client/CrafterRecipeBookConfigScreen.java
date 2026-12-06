package dev.crafterrecipe.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

/**
 * The settings screen (opened from Mod Menu), laid out like the other mods' config screens: a title header, a scrolling list in the middle (one section per
 * group, each setting on a single row: its name, an input box, a colour swatch and the colour's hex code, with its description in grey text under the row) and a Reset all / Done footer, on the
 * vanilla list background with its separators. The boxes edit the player's {@code config/crafter_recipe.json} and start filled with the value in use (the saved
 * one, else the resource pack's, else the built-in default). Done (or Esc) saves and applies at once, writing only the values that differ from that default,
 * so the file never freezes the pack's look. Server rules (title length, copying, banned recipes) are a datapack's, not a player's, so they are not here.
 */
public class CrafterRecipeBookConfigScreen extends Screen {
	private static final Identifier LIST_BACKGROUND = Identifier.withDefaultNamespace("textures/gui/menu_list_background.png");
	private static final Identifier INWORLD_LIST_BACKGROUND = Identifier.withDefaultNamespace("textures/gui/inworld_menu_list_background.png");
	private static final Identifier HEADER_SEPARATOR = Identifier.withDefaultNamespace("textures/gui/header_separator.png");
	private static final Identifier FOOTER_SEPARATOR = Identifier.withDefaultNamespace("textures/gui/footer_separator.png");
	private static final Identifier INWORLD_HEADER_SEPARATOR = Identifier.withDefaultNamespace("textures/gui/inworld_header_separator.png");
	private static final Identifier INWORLD_FOOTER_SEPARATOR = Identifier.withDefaultNamespace("textures/gui/inworld_footer_separator.png");
	private static final int LABEL = 0xFFFFFFFF, DETAIL = 0xFFB0B0B0, GOOD = 0xFF55FF55, BAD = 0xFFFF5555, SECTION = 0xFFFFD060;
	private static final int LINE = 10, HEADER = 32, FOOTER = 36, BUTTON_H = 20, SWATCH = 20, SECTION_H = 18, ROW_GAP = 10, SCROLL_STEP = 14;
	/** Settings that are colours come first; the last one is the ghost fade (a number). The Crafter section starts at the blocked slot colour. */
	private static final int GHOST_SECTION_START = CrafterRecipeBookStyle.Colour.BLOCKED.ordinal();

	private final Screen parent;
	/** One box per config key: the colours first, then the ghost fade. The boxes in the middle scroll, so we draw them, clipped to the band between header and footer. */
	private final EditBox[] boxes = new EditBox[CrafterRecipeBookStyle.Colour.values().length + 1];
	private final String[] typed = new String[boxes.length]; // kept across window resizes
	private final int[] rowY = new int[boxes.length]; // top of each setting, in content coordinates (scroll 0)
	/** The default of each setting (the pack's value, else the built-in one), as RGB or the fade number. */
	private final int[] defaults = new int[boxes.length];
	private int previewY, colourHeadY, ghostHeadY, boxX, x, w;
	private Button done, reset;
	private CycleButton<Boolean> previewButton;
	private boolean preview = CrafterRecipeBookConfig.preview();

	private double scroll;
	private int maxScroll;

	public CrafterRecipeBookConfigScreen(Screen parent) {
		super(Component.translatable("crafter_recipe.config.title"));
		this.parent = parent;
	}

	private String keyOf(int i) {
		return isAlpha(i) ? CrafterRecipeBookConfig.ALPHA_KEY : CrafterRecipeBookStyle.Colour.values()[i].configKey;
	}

	private boolean isAlpha(int i) {
		return i == boxes.length - 1;
	}

	@Override
	protected void init() {
		w = Math.min(width - 32, 440);
		x = (width - w) / 2;
		boxX = x + Math.min(190, w / 2); // the box column: names on the left, input, swatch and value on the right of the same row
		JsonObject saved = CrafterRecipeBookConfig.overrides();

		int y = HEADER + 10;
		previewY = y;
		previewButton = addWidget(CycleButton.onOffBuilder(preview).displayOnlyValue().create(boxX, y, 100, BUTTON_H, Component.translatable("crafter_recipe.config.preview"), (b, on) -> preview = on));
		y += BUTTON_H + 2 + font.split(Component.translatable("crafter_recipe.config.preview.desc"), w).size() * LINE + ROW_GAP;
		colourHeadY = y;
		y += SECTION_H;
		for (int i = 0; i < boxes.length; i++) {
			if (i == GHOST_SECTION_START) {
				y += 4;
				ghostHeadY = y;
				y += SECTION_H;
			}
			if (boxes[i] != null) typed[i] = boxes[i].getValue(); // init() runs again on a resize: keep what was typed
			JsonElement element = saved.get(keyOf(i));
			defaults[i] = CrafterRecipeBookStyle.defaultFor(keyOf(i));
			String initial = typed[i] != null ? typed[i] : element != null && element.isJsonPrimitive() ? element.getAsString() : text(i, defaults[i]);
			rowY[i] = y;
			EditBox box = new EditBox(font, boxX, y, 100, BUTTON_H, Component.translatable("crafter_recipe.config." + keyOf(i)));
			box.setMaxLength(16);
			box.setValue(initial);
			boxes[i] = addWidget(box); // gets input from Screen, but is drawn by us
			y += BUTTON_H + 2 + font.split(Component.translatable("crafter_recipe.config." + keyOf(i) + ".desc"), w).size() * LINE + ROW_GAP;
		}
		y += 4;

		maxScroll = Math.max(0, y - (height - FOOTER));
		scroll = Math.min(scroll, maxScroll);
		applyScroll();

		int footerY = height - FOOTER + (FOOTER - BUTTON_H) / 2;
		reset = addRenderableWidget(Button.builder(Component.translatable("crafter_recipe.config.reset"), b -> {
			for (int i = 0; i < boxes.length; i++) boxes[i].setValue(text(i, defaults[i]));
			previewButton.setValue(preview = true);
		}).bounds(width / 2 - 102, footerY, 100, BUTTON_H).build());
		done = addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose()).bounds(width / 2 + 2, footerY, 100, BUTTON_H).build());
	}

	private void applyScroll() {
		previewButton.setY(sy(previewY));
		for (int i = 0; i < boxes.length; i++) boxes[i].setY(sy(rowY[i]));
	}

	private int sy(int contentY) {
		return contentY - (int) scroll;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (maxScroll <= 0) return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
		scroll = Math.max(0, Math.min(maxScroll, scroll - scrollY * SCROLL_STEP));
		applyScroll();
		return true;
	}

	/** Clicks over the header and the footer must not reach boxes scrolled underneath them. */
	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.y() < HEADER || event.y() > height - FOOTER) return done.mouseClicked(event, doubleClick) || reset.mouseClicked(event, doubleClick);
		return super.mouseClicked(event, doubleClick);
	}

	/** The value typed in box {@code i}: a colour (hex or a name such as "gold") as RGB, or the fade (0 to 255); null if it is neither. */
	private @Nullable Integer parse(int i, String text) {
		if (!isAlpha(i)) return TextColor.parseColor(text).result().map(TextColor::getValue).orElse(null);
		try {
			int value = Integer.parseInt(text);
			return value >= 0 && value <= 255 ? value : null;
		} catch (NumberFormatException e) {
			return null;
		}
	}

	/** The text a box shows for {@code value}: a hex code for the colours, the number for the fade. */
	private String text(int i, int value) {
		return isAlpha(i) ? String.valueOf(value) : String.format("#%06X", value & 0xFFFFFF);
	}

	/** Draws word-wrapped text inside the column. */
	private void wrapped(GuiGraphicsExtractor g, Component text, int tx, int ty, int maxWidth, int color) {
		for (FormattedCharSequence line : font.split(text, maxWidth)) {
			g.text(font, line, tx, ty, color);
			ty += LINE;
		}
	}

	/** Section title with a thin rule under it. */
	private void section(GuiGraphicsExtractor g, String key, int contentY) {
		int y = sy(contentY);
		g.text(font, Component.translatable("crafter_recipe.config.section." + key), x, y, SECTION);
		g.fill(x, y + 11, x + w, y + 12, 0x60FFFFFF);
	}

	/** Same look as the Controls screen: the darker tiled list texture between the header and the footer, with the vanilla separators. */
	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		super.extractBackground(g, mouseX, mouseY, partialTick);
		boolean menu = minecraft.level == null;
		int top = HEADER, bottom = height - FOOTER;
		g.blit(RenderPipelines.GUI_TEXTURED, menu ? LIST_BACKGROUND : INWORLD_LIST_BACKGROUND, 0, top, 0.0F, 0.0F, width, bottom - top, 32, 32);
		g.blit(RenderPipelines.GUI_TEXTURED, menu ? HEADER_SEPARATOR : INWORLD_HEADER_SEPARATOR, 0, top - 2, 0.0F, 0.0F, width, 2, 32, 2);
		g.blit(RenderPipelines.GUI_TEXTURED, menu ? FOOTER_SEPARATOR : INWORLD_FOOTER_SEPARATOR, 0, bottom, 0.0F, 0.0F, width, 2, 32, 2);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(g, mouseX, mouseY, partialTick); // background, the Reset and Done buttons

		// The scrolling middle, clipped to the band between the header and the footer.
		g.enableScissor(0, HEADER, width, height - FOOTER);
		g.text(font, Component.translatable("crafter_recipe.config.preview"), x, sy(previewY) + 6, LABEL);
		wrapped(g, Component.translatable("crafter_recipe.config.preview.desc"), x, sy(previewY) + BUTTON_H + 2, w, DETAIL);
		previewButton.extractRenderState(g, mouseX, mouseY, partialTick);
		section(g, "colours", colourHeadY);
		section(g, "ghost", ghostHeadY);
		for (int i = 0; i < boxes.length; i++) {
			int y = sy(rowY[i]);
			g.text(font, Component.translatable("crafter_recipe.config." + keyOf(i)), x, y + 6, LABEL);
			wrapped(g, Component.translatable("crafter_recipe.config." + keyOf(i) + ".desc"), x, y + BUTTON_H + 2, w, DETAIL);

			// Beside the box: a swatch (colours only), the code of the colour (or the number) and whether the typed text is valid.
			EditBox box = boxes[i];
			String text = box.getValue().trim();
			boolean alpha = isAlpha(i);
			Integer parsed = text.isEmpty() ? Integer.valueOf(defaults[i]) : parse(i, text);
			boolean invalid = parsed == null;
			int tx = box.getX() + box.getWidth() + 8;
			if (!alpha) {
				g.fill(tx, box.getY(), tx + SWATCH, box.getY() + SWATCH, 0xFF000000);
				g.fill(tx + 1, box.getY() + 1, tx + SWATCH - 1, box.getY() + SWATCH - 1, 0xFF000000 | (invalid ? 0 : parsed));
				tx += SWATCH + 8;
			}
			// The value in use (grey when it is the default, green when changed), or "Not valid".
			Component state = invalid ? Component.translatable("crafter_recipe.config.invalid") : Component.literal(text(i, parsed));
			g.text(font, state, tx, box.getY() + 6, invalid ? BAD : parsed == defaults[i] ? DETAIL : GOOD);
		}

		for (EditBox box : boxes) box.extractRenderState(g, mouseX, mouseY, partialTick);

		if (maxScroll > 0) { // scrollbar
			int track = height - FOOTER - HEADER;
			int bar = Math.max(16, track * track / (track + maxScroll));
			int barY = HEADER + (int) ((track - bar) * (scroll / maxScroll));
			g.fill(width - 6, HEADER, width - 3, height - FOOTER, 0x40000000);
			g.fill(width - 6, barY, width - 3, barY + bar, 0xFF909090);
		}
		g.disableScissor();

		g.centeredText(font, title, width / 2, (HEADER - 8) / 2, LABEL);
	}

	@Override
	public void onClose() {
		minecraft.setScreenAndShow(parent);
	}

	/** Saved on Done or Esc: only boxes holding a valid value count; an empty or invalid box means no override for that key. */
	@Override
	public void removed() {
		JsonObject values = new JsonObject();
		for (int i = 0; i < boxes.length; i++) {
			String text = boxes[i].getValue().trim();
			Integer value = parse(i, text);
			if (value == null || value == defaults[i]) continue; // empty, not valid, or just the default: no override
			if (isAlpha(i)) values.addProperty(keyOf(i), value);
			else values.addProperty(keyOf(i), text);
		}
		if (!preview) values.addProperty(CrafterRecipeBookConfig.PREVIEW_KEY, false);
		CrafterRecipeBookConfig.save(values);
		CrafterRecipeBookStyle.reapply();
	}
}
