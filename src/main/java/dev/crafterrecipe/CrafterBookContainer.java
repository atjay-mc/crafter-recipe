package dev.crafterrecipe;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

/**
 * The one-slot container behind a Crafter's book slot: holds a single signed recipe book, tells its owner (the block entity) when it changes, and answers
 * what the book means for the Crafter (step 5): which cells are closed, which item a cell takes, and whether the layout is exactly the recipe.
 * A cell takes only the item the book has for it, <b>exactly</b>: same item and same components (name, enchantments, other data). A cell the book leaves empty is closed.
 */
public class CrafterBookContainer extends SimpleContainer {
	/** What the Crafter does with the book in it. */
	public enum State {
		/** No book (or not a signed one): the Crafter is plain vanilla. */
		NONE,
		/** A signed book: the Crafter follows its recipe. */
		ACTIVE,
		/** A signed book whose result is banned (the forbidden_results tag): every slot is closed and nothing is crafted. */
		BANNED
	}

	private final Runnable onChanged;
	/** The decoded cells of {@link #cachedBook}, so hoppers asking every tick do not decode the book again. */
	private ItemStack cachedBook = ItemStack.EMPTY;
	private ItemStack[] cachedCells;

	public CrafterBookContainer(Runnable onChanged) {
		super(1);
		this.onChanged = onChanged;
	}

	@Override
	public void setChanged() {
		super.setChanged();
		cachedCells = null;
		onChanged.run();
	}

	@Override
	public int getMaxStackSize() {
		return 1;
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return CrafterRecipeBookData.isSigned(stack);
	}

	public State state() {
		ItemStack book = getItem(0);
		if (!CrafterRecipeBookData.isSigned(book)) return State.NONE;
		return CrafterRecipeBookData.isBanned(book.get(DataComponents.CUSTOM_DATA)) ? State.BANNED : State.ACTIVE;
	}

	/** The nine cells of the book's recipe (empty stacks for empty cells). Only meaningful for an {@link State#ACTIVE} book. */
	private ItemStack[] cells(HolderLookup.Provider registries) {
		ItemStack book = getItem(0);
		if (cachedCells == null || cachedBook != book) {
			cachedCells = CrafterRecipeBookData.readStacks(book.get(DataComponents.CUSTOM_DATA), registries);
			cachedBook = book;
		}
		return cachedCells;
	}

	/** The item the book wants in this crafting slot, exactly as signed (name and enchantments included), for the faint placeholder; empty if the cell is empty or there is no usable book. */
	public ItemStack ghost(int cell, HolderLookup.Provider registries) {
		return state() == State.ACTIVE ? cells(registries)[cell] : ItemStack.EMPTY;
	}

	/** True if the book closes this crafting slot (a cell the recipe leaves empty, or every cell for a banned book). */
	public boolean cellDisabled(int cell, HolderLookup.Provider registries) {
		return switch (state()) {
			case NONE -> false;
			case BANNED -> true;
			case ACTIVE -> cells(registries)[cell].isEmpty();
		};
	}

	/** True if {@code stack} may go into this crafting slot: always without a book, never for a banned book, else only exactly the item the cell has. */
	public boolean accepts(int cell, ItemStack stack, HolderLookup.Provider registries) {
		return switch (state()) {
			case NONE -> true;
			case BANNED -> false;
			case ACTIVE -> {
				ItemStack wanted = cells(registries)[cell];
				yield !wanted.isEmpty() && ItemStack.isSameItemSameComponents(wanted, stack);
			}
		};
	}

	/**
	 * Whether a hopper may put {@code stack} into {@code slot} of a Crafter with a book. This replaces vanilla's check, which reads the saved (hand-closed) states
	 * and waits for later empty cells even when the book will not let this item into them. Items are still spread evenly over the cells that want the same item.
	 */
	public boolean hopperAccepts(Container crafter, int slot, ItemStack stack, HolderLookup.Provider registries) {
		if (!accepts(slot, stack, registries)) return false;
		ItemStack have = crafter.getItem(slot);
		if (have.isEmpty()) return true;
		if (have.getCount() >= have.getMaxStackSize()) return false;
		for (int cell = slot + 1; cell < CrafterRecipeBookData.SIZE; cell++) {
			if (accepts(cell, stack, registries) && crafter.getItem(cell).getCount() < have.getCount()) return false;
		}
		return true;
	}

	/**
	 * True if the crafter may craft now: always without a book, never for a banned book, else only when every recipe cell holds exactly its item and every
	 * other slot is empty. This is what stops vanilla from crafting something else from a half-filled or over-filled layout.
	 */
	public boolean ready(Container crafter, HolderLookup.Provider registries) {
		switch (state()) {
			case NONE:
				return true;
			case BANNED:
				return false;
			default:
				ItemStack[] cells = cells(registries);
				for (int i = 0; i < CrafterRecipeBookData.SIZE; i++) {
					ItemStack have = crafter.getItem(i);
					if (cells[i].isEmpty() ? !have.isEmpty() : have.isEmpty() || !ItemStack.isSameItemSameComponents(cells[i], have)) return false;
				}
				return true;
		}
	}

	/** True if a crafted item is the book's result item (always without a book, never for a banned book). */
	public boolean resultMatches(ItemStack crafted) {
		return switch (state()) {
			case NONE -> true;
			case BANNED -> false;
			case ACTIVE -> BuiltInRegistries.ITEM.getKey(crafted.getItem()).toString().equals(CrafterRecipeBookData.readResult(getItem(0).get(DataComponents.CUSTOM_DATA)));
		};
	}
}
