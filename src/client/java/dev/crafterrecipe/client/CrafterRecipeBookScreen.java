package dev.crafterrecipe.client;

import dev.crafterrecipe.CrafterRecipeBookMenu;
import dev.crafterrecipe.SignBookPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;

/**
 * The book's screen, laid out like a writable book. Top: the book page with the crafting recipe drawn vertically (3x3 grid, arrow pointing down, result box).
 * Under the book: its button row ([Sign] [Done], like the book and quill), then the player's inventory in vanilla's chest panel.
 * Sign flips to the title page of a book and quill ("Enter Book Title:", [Sign and Close] [Cancel]); the inventory and slots are hidden there.
 * A signed book opens on the recipe page with only [Done]. All slot positions are set in {@link CrafterRecipeBookMenu}.
 */
public class CrafterRecipeBookScreen extends AbstractContainerScreen<CrafterRecipeBookMenu> {
	/** The chest screen's texture: its top 4 rows (v 0: the border with the rounded corners; the rest of the chest's 17 px title strip is empty space we do not want) and its lower part (v 126, 96 high: the inventory). */
	private static final Identifier CHEST = Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");
	private static final int BOOK_SIZE = 192, BOOK_SHIFT = 3, PAGE_LEFT = 36 + BOOK_SHIFT, BUTTON_ROW = 194, PANEL_TOP = 220;
	private static final int PANEL_WIDTH = 176, PANEL_STRIP = 4, PANEL_BODY = 96, PANEL_BODY_V = 126;
	private static final int TEXT_COLOR = 0xFF000000, LABEL_COLOR = 0xFF404040, AUTHOR_COLOR = 0xFF555555;
	private static final int ESCAPE = 256, ENTER = 257, KEYPAD_ENTER = 335;

	private Button sign, done, confirm, cancel;
	private EditBox titleBox;
	/** True while the title page is shown instead of the recipe page. Kept here, not in the menu: it is only about what the screen draws. */
	private boolean titlePage;

	public CrafterRecipeBookScreen(CrafterRecipeBookMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, BOOK_SIZE, PANEL_TOP + PANEL_STRIP + PANEL_BODY);
	}

	@Override
	protected void init() {
		super.init();
		// init runs again when the window is resized or the GUI scale changes: keep what was typed in the title.
		String typed = titleBox == null ? "" : titleBox.getValue();
		// The book's button row: two 98-wide buttons side by side under the page, as in the vanilla book screen.
		int left = leftPos - 4, right = leftPos + 98, y = topPos + BUTTON_ROW;
		boolean signed = menu.isReadOnly();
		sign = addRenderableWidget(Button.builder(Component.translatable("crafter_recipe.sign"), b -> flipTo(true)).bounds(left, y, 98, 20).build());
		done = addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose()).bounds(signed ? left : right, y, signed ? 200 : 98, 20).build());
		confirm = addRenderableWidget(Button.builder(Component.translatable("crafter_recipe.sign_and_close"), b -> signBook()).bounds(left, y, 98, 20).build());
		cancel = addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> flipTo(false)).bounds(right, y, 98, 20).build());

		// The title is typed like in the book: centred page text with a blinking cursor. The EditBox only handles the typing (cursor keys, delete, paste);
		// it sits far off screen and the text is drawn centred in extractContents, because an EditBox can only draw left aligned.
		titleBox = addRenderableWidget(new EditBox(font, -1000, -1000, 114, 12, Component.translatable("crafter_recipe.title")));
		titleBox.setMaxLength(menu.maxTitleLength());
		titleBox.setValue(typed);
		showTitlePage(titlePage);
	}

	/** Flip to the other page with the page-turn sound, as a vanilla book does (it makes that sound only when a page is turned). */
	private void flipTo(boolean title) {
		minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
		showTitlePage(title);
	}

	/** Switch between the recipe page and the title page. */
	private void showTitlePage(boolean title) {
		titlePage = title;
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
		// The server's title limit arrives a moment after the screen opens (a synced menu value), so keep the box in step with it.
		titleBox.setMaxLength(menu.maxTitleLength());
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (!titlePage) return super.keyPressed(event);
		// On the title page every key goes to the title box: the inventory key must not close the screen while typing.
		if (event.key() == ESCAPE) flipTo(false);
		else if (event.key() == ENTER || event.key() == KEYPAD_ENTER) signBook();
		else {
			titleBox.setFocused(true);
			titleBox.keyPressed(event);
		}
		return true;
	}

	/**
	 * Typed characters go straight to the title box on the title page. Relying on the screen's focus does not work: clicking [Sign] gives the focus to
	 * that button after its click handler has run, so the title box would never be the focused widget and would ignore the typing.
	 */
	@Override
	public boolean charTyped(CharacterEvent event) {
		if (!titlePage) return super.charTyped(event);
		titleBox.setFocused(true);
		return titleBox.charTyped(event);
	}

	/** The slots are hidden on the title page. */
	@Override
	protected void extractSlots(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		if (!titlePage) super.extractSlots(g, mouseX, mouseY);
	}

	/** ...and they cannot be clicked there (this also covers dropping the carried item by clicking outside). */
	@Override
	protected void slotClicked(Slot slot, int slotId, int button, ContainerInput input) {
		if (!titlePage) super.slotClicked(slot, slotId, button, input);
	}

	/** ...and show no item tooltip there. */
	@Override
	protected void extractTooltip(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		if (!titlePage) super.extractTooltip(g, mouseX, mouseY);
	}

	/** No default labels: the page and the panel draw their own. */
	@Override
	protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {}

	@Override
	public void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		// The book art spans x 20 to 165 of its image (centre 92.5), so it is drawn BOOK_SHIFT to the right to put its centre on the screen's centre (96), where the buttons and the inventory panel are.
		g.blit(RenderPipelines.GUI_TEXTURED, BookViewScreen.BOOK_LOCATION, leftPos + BOOK_SHIFT, topPos, 0.0F, 0.0F, BOOK_SIZE, BOOK_SIZE, 256, 256);
		if (titlePage) {
			// The title page, as in a book and quill: the label, the typed title and "By <player>" centred on the page, then the warning (left aligned, wrapped).
			// Vanilla's page text starts 36 px into the image; with the shift that is PAGE_LEFT.
			int centre = leftPos + BOOK_SIZE / 2;
			centred(g, Component.translatable("crafter_recipe.title"), centre, topPos + 36, TEXT_COLOR);
			String typed = titleBox.getValue();
			int typedWidth = font.width(typed);
			g.text(font, typed, centre - typedWidth / 2, topPos + 52, TEXT_COLOR, false);
			if (System.currentTimeMillis() / 300 % 2 == 0) g.text(font, "_", centre - typedWidth / 2 + typedWidth, topPos + 52, TEXT_COLOR, false);
			centred(g, Component.translatable("crafter_recipe.by_author", minecraft.player.getName()), centre, topPos + 64, AUTHOR_COLOR);
			g.textWithWordWrap(font, Component.translatable("crafter_recipe.warning"), leftPos + PAGE_LEFT, topPos + 82, 114, TEXT_COLOR, false);
		} else {
			// The heading, grid frames, arrow and result frame (shared with the lectern view), centred on x 96. The paper runs from y 8 to 171,
			// so the page content (y 28 to 152) has equal space above and below.
			RecipePage.drawFrames(g, font, leftPos + BOOK_SIZE / 2, topPos, Component.translatable("crafter_recipe.heading"));
			// The grid matches a recipe, but its result is banned: say why the result box is empty and Sign is greyed out.
			if (menu.isBanned()) RecipePage.drawBanned(g, font, leftPos + BOOK_SIZE / 2, topPos);

			int panelLeft = leftPos + (BOOK_SIZE - PANEL_WIDTH) / 2, panelTop = topPos + PANEL_TOP;
			g.blit(RenderPipelines.GUI_TEXTURED, CHEST, panelLeft, panelTop, 0.0F, 0.0F, PANEL_WIDTH, PANEL_STRIP, 256, 256);
			g.blit(RenderPipelines.GUI_TEXTURED, CHEST, panelLeft, panelTop + PANEL_STRIP, 0.0F, (float) PANEL_BODY_V, PANEL_WIDTH, PANEL_BODY, 256, 256);
			g.text(font, playerInventoryTitle, panelLeft + 8, panelTop + PANEL_STRIP + 3, LABEL_COLOR, false);
		}
		super.extractContents(g, mouseX, mouseY, partialTick);
	}

	/** Page text centred on {@code centreX}, no shadow. */
	private void centred(GuiGraphicsExtractor g, Component text, int centreX, int y, int color) {
		g.text(font, text, centreX - font.width(text) / 2, y, color, false);
	}
}
