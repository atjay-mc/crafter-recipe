package dev.crafterrecipe.client;

import dev.crafterrecipe.CrafterRecipeBookMenu;
import dev.crafterrecipe.SignBookPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * The book's screen, laid out like a writable book. Top: the book page with the crafting recipe drawn vertically (3x3 grid, arrow pointing down, result box).
 * Under the book: its button row ([Sign] [Done], like the book and quill), then the player's inventory in vanilla's chest panel.
 * Sign flips to the title page of a book and quill ("Enter Book Title:", [Sign and Close] [Cancel]); the inventory and slots are hidden there.
 * A signed book opens on the recipe page with only [Done]. All slot positions are set in {@link CrafterRecipeBookMenu}.
 */
public class CrafterRecipeBookScreen extends AbstractContainerScreen<CrafterRecipeBookMenu> {
	private static final Identifier CRAFTING_TABLE = Identifier.withDefaultNamespace("textures/gui/container/crafting_table.png");
	/** The chest screen's texture: its top 4 rows (v 0: the border with the rounded corners; the rest of the chest's 17 px title strip is empty space we do not want) and its lower part (v 126, 96 high: the inventory). */
	private static final Identifier CHEST = Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");
	private static final int BOOK_SIZE = 192, BOOK_SHIFT = 3, PAGE_LEFT = 36 + BOOK_SHIFT, BUTTON_ROW = 194, PANEL_TOP = 220;
	private static final int PANEL_WIDTH = 176, PANEL_STRIP = 4, PANEL_BODY = 96, PANEL_BODY_V = 126;
	private static final int TEXT_COLOR = 0xFF000000, LABEL_COLOR = 0xFF404040, ARROW_COLOR = 0xFF8B8B8B;
	private static final int ESCAPE = 256, ENTER = 257, KEYPAD_ENTER = 335;

	private Button sign, done, confirm, cancel;
	private EditBox titleBox;

	public CrafterRecipeBookScreen(CrafterRecipeBookMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, BOOK_SIZE, PANEL_TOP + PANEL_STRIP + PANEL_BODY);
	}

	@Override
	protected void init() {
		super.init();
		// The book's button row: two 98-wide buttons side by side under the page, as in the vanilla book screen.
		int left = leftPos - 4, right = leftPos + 98, y = topPos + BUTTON_ROW;
		boolean signed = menu.isReadOnly();
		sign = addRenderableWidget(Button.builder(Component.translatable("crafter_recipe.sign"), b -> showTitlePage(true)).bounds(left, y, 98, 20).build());
		done = addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose()).bounds(signed ? left : right, y, signed ? 200 : 98, 20).build());
		confirm = addRenderableWidget(Button.builder(Component.translatable("crafter_recipe.sign_and_close"), b -> signBook()).bounds(left, y, 98, 20).build());
		cancel = addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> showTitlePage(false)).bounds(right, y, 98, 20).build());

		// The title is typed as plain page text, like in the book: no box, black, no shadow.
		titleBox = addRenderableWidget(new EditBox(font, leftPos + PAGE_LEFT, topPos + 52, 114, 12, Component.translatable("crafter_recipe.title")));
		titleBox.setBordered(false);
		titleBox.setTextColor(TEXT_COLOR);
		titleBox.setTextShadow(false);
		titleBox.setMaxLength(CrafterRecipeBookMenu.MAX_TITLE);
		showTitlePage(menu.signingPage);
	}

	/** Switch between the recipe page and the title page. */
	private void showTitlePage(boolean title) {
		menu.signingPage = title;
		sign.visible = !title && !menu.isReadOnly();
		done.visible = !title;
		confirm.visible = title;
		cancel.visible = title;
		titleBox.visible = title;
		if (title) setFocused(titleBox);
	}

	private void signBook() {
		ClientPlayNetworking.send(new SignBookPayload(titleBox.getValue()));
	}

	@Override
	protected void containerTick() {
		sign.active = menu.hasPreview();
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (!menu.signingPage) return super.keyPressed(event);
		// On the title page every key goes to the title box: the inventory key must not close the screen while typing.
		if (event.key() == ESCAPE) showTitlePage(false);
		else if (event.key() == ENTER || event.key() == KEYPAD_ENTER) signBook();
		else titleBox.keyPressed(event);
		return true;
	}

	/** The slots are hidden on the title page. */
	@Override
	protected void extractSlots(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		if (!menu.signingPage) super.extractSlots(g, mouseX, mouseY);
	}

	/** No default labels: the page and the panel draw their own. */
	@Override
	protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {}

	@Override
	public void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		// The book art spans x 20 to 165 of its image (centre 92.5), so it is drawn BOOK_SHIFT to the right to put its centre on the screen's centre (96), where the buttons and the inventory panel are.
		g.blit(RenderPipelines.GUI_TEXTURED, BookViewScreen.BOOK_LOCATION, leftPos + BOOK_SHIFT, topPos, 0.0F, 0.0F, BOOK_SIZE, BOOK_SIZE, 256, 256);
		if (menu.signingPage) {
			// Vanilla's page text starts 36 px into the image; with the shift that is PAGE_LEFT.
			g.text(font, Component.translatable("crafter_recipe.title"), leftPos + PAGE_LEFT, topPos + 36, TEXT_COLOR, false);
			g.textWithWordWrap(font, Component.translatable("crafter_recipe.warning"), leftPos + PAGE_LEFT, topPos + 76, 114, TEXT_COLOR, false);
		} else {
			// The heading is page text: black, no shadow, centred on the page. The paper runs from y 8 to 171, so the heading, grid, arrow and result box
			// (y 28 to 152) have equal space above and below.
			g.text(font, title, leftPos + (BOOK_SIZE - font.width(title)) / 2, topPos + 28, TEXT_COLOR, false);
			// Grid 44 to 98, arrow 104 to 120, result box 126 to 152, all centred on x 96.
			// The frames are the crafting table's own, copied from its texture: the 3x3 grid, and the larger result box.
			g.blit(RenderPipelines.GUI_TEXTURED, CRAFTING_TABLE, leftPos + 69, topPos + 44, 29.0F, 16.0F, 54, 54, 256, 256);
			g.blit(RenderPipelines.GUI_TEXTURED, CRAFTING_TABLE, leftPos + 83, topPos + 126, 119.0F, 30.0F, 26, 26, 256, 256);
			arrowDown(g, leftPos + BOOK_SIZE / 2, topPos + 104);

			int panelLeft = leftPos + (BOOK_SIZE - PANEL_WIDTH) / 2, panelTop = topPos + PANEL_TOP;
			g.blit(RenderPipelines.GUI_TEXTURED, CHEST, panelLeft, panelTop, 0.0F, 0.0F, PANEL_WIDTH, PANEL_STRIP, 256, 256);
			g.blit(RenderPipelines.GUI_TEXTURED, CHEST, panelLeft, panelTop + PANEL_STRIP, 0.0F, (float) PANEL_BODY_V, PANEL_WIDTH, PANEL_BODY, 256, 256);
			g.text(font, playerInventoryTitle, panelLeft + 8, panelTop + PANEL_STRIP + 3, LABEL_COLOR, false);
		}
		super.extractContents(g, mouseX, mouseY, partialTick);
	}

	/** The crafting table's arrow turned to point down, 15 wide and 16 tall, with its top centre at (centreX, y). */
	private static void arrowDown(GuiGraphicsExtractor g, int centreX, int y) {
		g.fill(centreX - 3, y, centreX + 3, y + 8, ARROW_COLOR);
		for (int i = 0; i < 8; i++) g.fill(centreX - 7 + i, y + 8 + i, centreX + 8 - i, y + 9 + i, ARROW_COLOR);
	}
}
