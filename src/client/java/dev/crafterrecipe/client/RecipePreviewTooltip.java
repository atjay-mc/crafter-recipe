package dev.crafterrecipe.client;

import dev.crafterrecipe.CrafterRecipeBookData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** A signed book's recipe as pictures in its tooltip: the 3x3 grid and, to its right, the result with its count. The slots are vanilla's slot sprite, so a resource pack restyles them. */
public class RecipePreviewTooltip implements ClientTooltipComponent {
	private static final Identifier SLOT = Identifier.withDefaultNamespace("container/slot");
	/** Vanilla's villager trade arrow (10 x 9, transparent around it), drawn twice its size. */
	private static final Identifier ARROW = Identifier.withDefaultNamespace("container/villager/trade_arrow");
	private static final int CELL = 18, ARROW_W = 20, ARROW_H = 18, GAP = 7;
	private static final int ARROW_X = 3 * CELL + GAP, RESULT_X = ARROW_X + ARROW_W + GAP, WIDTH = RESULT_X + CELL, HEIGHT = 3 * CELL;

	private final ItemStack[] cells;
	private final ItemStack result;

	public RecipePreviewTooltip(ItemStack book) {
		var data = book.get(DataComponents.CUSTOM_DATA);
		cells = CrafterRecipeBookData.readStacks(data, Minecraft.getInstance().level.registryAccess());
		// A banned recipe shows no result, as on the book page.
		result = CrafterRecipeBookData.isBanned(data) ? ItemStack.EMPTY : CrafterRecipeBookData.stackOf(CrafterRecipeBookData.readResult(data));
		if (!result.isEmpty()) result.setCount(Math.max(1, CrafterRecipeBookData.readResultCount(data)));
	}

	@Override
	public int getHeight(Font font) {
		return HEIGHT + 2;
	}

	@Override
	public int getWidth(Font font) {
		return WIDTH;
	}

	@Override
	public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor g) {
		for (int i = 0; i < cells.length; i++) slot(g, font, cells[i], x + i % 3 * CELL, y + i / 3 * CELL);
		slot(g, font, result, x + RESULT_X, y + CELL);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, ARROW, x + ARROW_X, y + (HEIGHT - ARROW_H) / 2, ARROW_W, ARROW_H);
	}

	private static void slot(GuiGraphicsExtractor g, Font font, ItemStack stack, int x, int y) {
		g.blitSprite(RenderPipelines.GUI_TEXTURED, SLOT, x, y, CELL, CELL);
		g.item(stack, x + 1, y + 1);
		g.itemDecorations(font, stack, x + 1, y + 1);
	}
}
