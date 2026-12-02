package dev.crafterrecipe;

import java.util.Optional;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;

/**
 * The book's screen on the server. A blank book: a 3x3 grid of one-item slots and a read-only preview of what the grid crafts on a written-book page,
 * with the book's button row and then the player's inventory in a chest-style panel below it. Closing returns the grid items, like a crafting table. Signing ({@link #sign}) writes the recipe into the book, names it,
 * gives it the enchanted glow and consumes the items (survival only: a creative player keeps them and gets them back on close).
 * A signed book opens the same menu read-only: the grid shows the stored recipe and nothing can be moved.
 * Slot order: 0 = preview, 1..9 = grid (row by row), 10..45 = player inventory.
 * The slot positions match what the client screen draws behind them (a 192x192 page, buttons at y 194, the inventory panel from y 220).
 */
public class CrafterRecipeBookMenu extends AbstractContainerMenu {
	public static final int PREVIEW_SLOT = 0, GRID_START = 1, GRID_END = 10, INVENTORY_END = 46;
	/** Longest title a player can sign with (the same limit as a written book). */
	public static final int MAX_TITLE = 32;

	private final Player player;
	private final InteractionHand hand;
	/** True when the book is already signed: the grid is a view of the stored recipe. */
	private final boolean readOnly;
	/** Client only: true while the screen shows the title page, so the slots are hidden and cannot be clicked. */
	public boolean signingPage;
	private final TransientCraftingContainer grid = new TransientCraftingContainer(this, 3, 3);
	private final ResultContainer preview = new ResultContainer();
	/** True while the constructor fills the grid of a signed book. */
	private boolean loading;

	/** Both sides build the menu; the client gets the hand over the network (see {@link CrafterRecipeBookMenus}) and reads the book from its own inventory. */
	public CrafterRecipeBookMenu(int containerId, Inventory inventory, int handOrdinal) {
		super(CrafterRecipeBookMenus.BOOK, containerId);
		this.player = inventory.player;
		this.hand = InteractionHand.values()[handOrdinal];
		var bookData = player.getItemInHand(hand).get(DataComponents.CUSTOM_DATA);
		this.readOnly = !CrafterRecipeBookData.isBlank(bookData);

		// The book page is 192x192, drawn so its middle is x 96. The heading is at y 28; under it the recipe is laid out vertically and centred on the paper: the grid (frames 44 to 98), a 6 px gap, the arrow (104 to 120), a 6 px gap, the result box (frame 126 to 152).
		addSlot(new PreviewSlot(preview, 0, 88, 131));
		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 3; col++) addSlot(new CellSlot(grid, col + row * 3, 70 + col * 18, 45 + row * 18));
		}
		// Below the book come its button row (y 194 to 214), then the inventory in a chest-style panel (176 wide, from y 220): main rows first, then the hotbar (the vanilla order).
		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 9; col++) addSlot(new BookSlot(inventory, 9 + col + row * 9, 16 + col * 18, 238 + row * 18));
		}
		for (int col = 0; col < 9; col++) addSlot(new BookSlot(inventory, col, 16 + col * 18, 296));

		if (readOnly) {
			// getItems() is an immutable view, so fill through setItem; "loading" keeps slotsChanged from broadcasting before the menu has a synchronizer.
			loading = true;
			String[] cells = CrafterRecipeBookData.readCells(bookData);
			for (int i = 0; i < CrafterRecipeBookData.SIZE; i++) grid.setItem(i, stackOf(cells[i]));
			loading = false;
			if (player.level() instanceof ServerLevel level) preview.setItem(0, craftResult(level, grid.asCraftInput()));
		}
	}

	public InteractionHand hand() {
		return hand;
	}

	public boolean isReadOnly() {
		return readOnly;
	}

	/** Grid cells, row by row. */
	public Container grid() {
		return grid;
	}

	/** True if the preview shows a crafted item (the grid matches a recipe). The client sees this because the preview slot is synced. */
	public boolean hasPreview() {
		return !preview.getItem(0).isEmpty();
	}

	/** The item for an id stored in a cell, or an empty stack for "" or an unknown id (an item from a removed mod). */
	private static ItemStack stackOf(String id) {
		if (id.isEmpty()) return ItemStack.EMPTY;
		Identifier key = Identifier.tryParse(id);
		Optional<Item> item = key == null ? Optional.empty() : BuiltInRegistries.ITEM.getOptional(key);
		return item.map(ItemStack::new).orElse(ItemStack.EMPTY);
	}

	/** What the grid crafts right now, or empty. Server only: recipes are not known to the client. */
	public static ItemStack craftResult(ServerLevel level, CraftingInput input) {
		Optional<RecipeHolder<CraftingRecipe>> recipe = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level);
		return recipe.map(r -> r.value().assemble(input)).orElse(ItemStack.EMPTY);
	}

	@Override
	public void slotsChanged(Container changed) {
		if (!loading && changed == grid && player.level() instanceof ServerLevel level) {
			preview.setItem(0, craftResult(level, grid.asCraftInput()));
			broadcastChanges();
		}
	}

	/**
	 * Sign the book: store the grid and the result, name it (the title, or the result item's name if the title is blank), give it the enchanted glow
	 * and consume the items (not in creative). Refused for a signed book or a grid that crafts nothing. The caller closes the menu.
	 * Separate from the network handler so tests can sign without a connection.
	 */
	public boolean sign(Player who, String title) {
		if (readOnly || !(who.level() instanceof ServerLevel level)) return false;
		ItemStack book = who.getItemInHand(hand);
		if (book.getItem() != CrafterRecipeBookItems.CRAFTER_RECIPE_BOOK || !CrafterRecipeBookData.isBlank(book.get(DataComponents.CUSTOM_DATA))) return false;
		ItemStack result = craftResult(level, grid.asCraftInput());
		if (result.isEmpty()) return false;

		String[] cells = new String[CrafterRecipeBookData.SIZE];
		for (int i = 0; i < cells.length; i++) {
			ItemStack stack = grid.getItem(i);
			cells[i] = stack.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
		}
		CrafterRecipeBookData.write(book, cells, BuiltInRegistries.ITEM.getKey(result.getItem()).toString());

		String name = title.strip();
		if (name.length() > MAX_TITLE) name = name.substring(0, MAX_TITLE);
		book.set(DataComponents.ITEM_NAME, name.isEmpty() ? result.getHoverName() : Component.literal(name));
		book.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		if (!who.isCreative()) grid.clearContent();
		return true;
	}

	@Override
	public void removed(Player who) {
		super.removed(who);
		// A signed book's grid is only a view: nothing real is in it to give back.
		if (!readOnly && !who.level().isClientSide()) clearContainer(who, grid);
	}

	@Override
	public boolean stillValid(Player who) {
		return who.getItemInHand(hand).getItem() == CrafterRecipeBookItems.CRAFTER_RECIPE_BOOK;
	}

	/** Shift-click: grid to inventory, inventory to the first free grid cell. The preview slot does nothing, and a signed book moves nothing. */
	@Override
	public ItemStack quickMoveStack(Player who, int index) {
		if (readOnly || index == PREVIEW_SLOT) return ItemStack.EMPTY;
		Slot slot = slots.get(index);
		if (!slot.hasItem()) return ItemStack.EMPTY;
		ItemStack stack = slot.getItem();
		ItemStack before = stack.copy();
		boolean moved = index < GRID_END
				? moveItemStackTo(stack, GRID_END, INVENTORY_END, true)
				: moveItemStackTo(stack, GRID_START, GRID_END, false);
		if (!moved) return ItemStack.EMPTY;
		if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
		else slot.setChanged();
		return before;
	}

	/** A slot of this menu. It is switched off (hidden, not clickable) while the screen shows the title page. */
	private class BookSlot extends Slot {
		BookSlot(Container container, int index, int x, int y) {
			super(container, index, x, y);
		}

		@Override
		public boolean isActive() {
			return !signingPage;
		}
	}

	/** A grid cell holds at most one item (the recipe stores one item per cell), and none can be moved in a signed book. */
	private class CellSlot extends BookSlot {
		CellSlot(Container container, int index, int x, int y) {
			super(container, index, x, y);
		}

		@Override
		public int getMaxStackSize() {
			return 1;
		}

		@Override
		public int getMaxStackSize(ItemStack stack) {
			return 1;
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return !readOnly;
		}

		@Override
		public boolean mayPickup(Player who) {
			return !readOnly;
		}
	}

	/** Shows the crafted item; nothing can be put in or taken out. */
	private class PreviewSlot extends BookSlot {
		PreviewSlot(Container container, int index, int x, int y) {
			super(container, index, x, y);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return false;
		}

		@Override
		public boolean mayPickup(Player who) {
			return false;
		}
	}
}
