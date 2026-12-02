package dev.crafterrecipe.client;

import dev.crafterrecipe.CrafterRecipeBookData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * The recipe page of the book, drawn on the written-book background: a heading, the 3x3 grid, an arrow pointing down and the result box, all centred on one x.
 * Used by the book screen (which puts real slots on top) and by the lectern (which draws the stored recipe as plain items).
 * Offsets are from the top of the book art: heading y 28, grid frames y 44 to 98, arrow y 104 to 120, result frame y 126 to 152.
 */
public final class RecipePage {
	private static final Identifier CRAFTING_TABLE = Identifier.withDefaultNamespace("textures/gui/container/crafting_table.png");
	private static final int TEXT_COLOR = 0xFF000000, ARROW_COLOR = 0xFF8B8B8B, BANNED_COLOR = 0xFFAA0000;

	private RecipePage() {}

	/** The heading and the crafting table's own slot frames (copied from its texture: the 3x3 grid, and the larger result box) and the arrow, centred on {@code centreX}. */
	public static void drawFrames(GuiGraphicsExtractor g, Font font, int centreX, int top, Component heading) {
		g.text(font, heading, centreX - font.width(heading) / 2, top + 28, TEXT_COLOR, false);
		g.blit(RenderPipelines.GUI_TEXTURED, CRAFTING_TABLE, centreX - 27, top + 44, 29.0F, 16.0F, 54, 54, 256, 256);
		g.blit(RenderPipelines.GUI_TEXTURED, CRAFTING_TABLE, centreX - 13, top + 126, 119.0F, 30.0F, 26, 26, 256, 256);
		arrowDown(g, centreX, top + 104);
	}

	/** The stored recipe of {@code book} as plain items in the frames (for the lectern, where there are no slots). A blank book shows empty frames. */
	public static void drawItems(GuiGraphicsExtractor g, int centreX, int top, ItemStack book) {
		var data = book.get(DataComponents.CUSTOM_DATA);
		// The cells show the items as they were signed (names and enchantments included, which gives the glint).
		ItemStack[] stacks = CrafterRecipeBookData.readStacks(data, Minecraft.getInstance().level.registryAccess());
		for (int i = 0; i < CrafterRecipeBookData.SIZE; i++) {
			g.item(stacks[i], centreX - 26 + i % 3 * 18, top + 45 + i / 3 * 18);
		}
		g.item(CrafterRecipeBookData.stackOf(CrafterRecipeBookData.readResult(data)), centreX - 8, top + 131);
	}

	/** "Banned recipe" in red under the result box, centred on {@code centreX}. */
	public static void drawBanned(GuiGraphicsExtractor g, Font font, int centreX, int top) {
		Component text = Component.translatable("crafter_recipe.banned");
		g.text(font, text, centreX - font.width(text) / 2, top + 157, BANNED_COLOR, false);
	}

	/** The crafting table's arrow turned to point down, 15 wide and 16 tall, with its top centre at (centreX, y). */
	private static void arrowDown(GuiGraphicsExtractor g, int centreX, int y) {
		g.fill(centreX - 3, y, centreX + 3, y + 8, ARROW_COLOR);
		for (int i = 0; i < 8; i++) g.fill(centreX - 7 + i, y + 8 + i, centreX + 8 - i, y + 9 + i, ARROW_COLOR);
	}
}
