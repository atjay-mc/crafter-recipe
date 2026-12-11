package dev.crafterrecipe;

import java.util.function.Supplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Prediction;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.CrafterBlockEntity;
import org.jspecify.annotations.Nullable;

/**
 * The Crafter's own book slot, added as the last slot of its menu (index 46, so vanilla's slot numbers and shift-click ranges stay the same).
 * It takes only a signed Crafter Recipe Book, one at a time. Its place is beside the 4th crafting slot, in the left margin;
 * the client draws its frame ({@code CrafterScreenMixin}). The menu's other slots ask it what the book means for them ({@link #of}).
 */
public class CrafterBookSlot extends Slot {
	/**
	 * Position inside the Crafter screen (176 x 166): in the left margin, in the row of the 4th crafting slot (vanilla puts it at (26, 35)).
	 * The 9 crafting slots, the arrow area and the result slot are moved {@link #SHIFT} px to the right to make a gap, so the 4th slot is at (34, 35)
	 * and the book slot's frame (x 7 to 25) has 8 px of space before the grid's frame.
	 */
	public static final int X = 8, Y = 35;

	/** How far the crafting grid, the redstone icon and the result slot are moved to the right (see {@code CrafterMenuMixin} and {@code CrafterScreenMixin}). */
	public static final int SHIFT = 8;

	private final CrafterBookContainer book;
	private final Supplier<HolderLookup.Provider> registries;

	private final Container crafter;
	private final Player player;

	/**
	 * @param crafter the Crafter's nine crafting slots, whose leftovers go back to {@code player} when a book is put in or swapped
	 * @param registries where to read the registries from when decoding the book's items (the player's level; known only after the menu exists)
	 */
	public CrafterBookSlot(CrafterBookContainer book, Container crafter, Player player, Supplier<HolderLookup.Provider> registries) {
		super(book, 0, X, Y, Slot.Section.CONTAINER);
		this.book = book;
		this.crafter = crafter;
		this.player = player;
		this.registries = registries;
	}

	/**
	 * Step 6: when a book is put in (or swapped), every item already in the Crafter that the book does not allow in its slot (a different item, or any item in a slot
	 * the recipe leaves empty) goes back to the player's inventory (dropped at their feet if it is full), so nothing ends up hidden under a closed slot.
	 * Server only: the client's menu has a transient container and learns the result through the normal slot sync.
	 */
	@Override
	public void setChanged() {
		super.setChanged();
		if (player.level().isClientSide()) return;
		boolean withBook = book.state() != CrafterBookContainer.State.NONE;
		for (int cell = 0; cell < CrafterRecipeBookData.SIZE; cell++) {
			ItemStack have = crafter.getItem(cell);
			if (have.isEmpty()) continue;
			// With a book: the item must be one it allows. Without one (the book was just taken out): the slot's own closed state is back, so an item
			// that was put in while the book had opened that slot must leave too, or it would sit under a crossed-out slot.
			boolean stays = withBook ? accepts(cell, have) : !(crafter instanceof CrafterBlockEntity block && block.isSlotDisabled(cell));
			if (stays) continue;
			// Not setItem: vanilla's reopens a closed slot before writing to it, which would lose the player's closed state.
			crafter.removeItemNoUpdate(cell);
			crafter.setChanged();
			player.getInventory().placeItemBackInInventory(have, Prediction.SERVER_ONLY);
		}
	}

	/** The book slot of a Crafter menu, or null if {@code menu} has none (not built yet, or not a Crafter's). */
	public static @Nullable CrafterBookSlot of(AbstractContainerMenu menu) {
		return !menu.slots.isEmpty() && menu.slots.getLast() instanceof CrafterBookSlot slot ? slot : null;
	}

	/** True if the recipe uses crafting slot {@code cell}, so it is open and cannot be toggled. */
	public boolean needs(int cell) {
		return book.needs(cell, registries.get());
	}

	/** True if the recipe leaves crafting slot {@code cell} (0 to 8) empty, so nothing goes into it. */
	public boolean leavesEmpty(int cell) {
		return book.state() == CrafterBookContainer.State.ACTIVE && !needs(cell);
	}

	/**
	 * True if the result slot may show {@code crafted} now: always without a book; with one, only when the layout is exactly the book's and the recipe makes the
	 * book's result. So the half-filled steps of a bigger recipe never show another recipe's result (1 iron ingot would show nuggets while a pressure plate is being filled).
	 */
	public boolean allowsResult(ItemStack crafted) {
		return book.ready(crafter, registries.get()) && book.resultMatches(crafted);
	}

	/** The item the book wants in crafting slot {@code cell}, for the faint placeholder (empty if none). */
	public ItemStack ghost(int cell) {
		return book.ghost(cell, registries.get());
	}

	/** True if {@code stack} may go into crafting slot {@code cell}: any item without a book, else exactly the book's item for it. */
	public boolean accepts(int cell, ItemStack stack) {
		return book.accepts(cell, stack, registries.get());
	}

	@Override
	public boolean mayPlace(ItemStack stack) {
		// A locked copy (a creative middle click on a Locked Crafter's book) is refused until it unlocks in the player's inventory.
		return CrafterRecipeBookData.isSigned(stack) && !CrafterRecipeBookData.isLocked(stack) && !CrafterRecipeBookData.isBanned(stack.get(DataComponents.CUSTOM_DATA));
	}

	/** The book of a Locked Crafter stays in. */
	@Override
	public boolean mayPickup(Player who) {
		return !CrafterRecipeBookData.isLocked(getItem());
	}
}
