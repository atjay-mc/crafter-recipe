package dev.crafterrecipe.client;

import dev.crafterrecipe.CrafterBookSlot;
import dev.crafterrecipe.CrafterRecipeBookItems;
import net.minecraft.client.Minecraft;
import net.minecraft.world.inventory.CrafterSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** What the slot widgets of the open Crafter draw for a slot: the faint placeholder (the item its book wants there) and the fill of a slot the recipe leaves empty. */
public final class CrafterGhosts {
	private CrafterGhosts() {}

	/** The placeholder for an empty crafting slot of a Crafter with a signed book, or the Recipe Book itself for an empty book slot; empty if there is none to show. */
	public static ItemStack of(Slot slot) {
		if (slot.hasItem()) return ItemStack.EMPTY;
		if (slot instanceof CrafterBookSlot) return new ItemStack(CrafterRecipeBookItems.CRAFTER_RECIPE_BOOK);
		CrafterBookSlot book = bookOf(slot);
		return book == null ? ItemStack.EMPTY : book.ghost(slot.index);
	}

	/** True for an open crafting slot that the book's recipe leaves empty: nothing goes in it, which a faint fill says. */
	public static boolean blocked(Slot slot) {
		CrafterBookSlot book = bookOf(slot);
		return book != null && book.leavesEmpty(slot.index) && !((CrafterSlot) slot).isDisabled();
	}

	/** The book slot of the open Crafter, if {@code slot} is one of its crafting slots. */
	private static @Nullable CrafterBookSlot bookOf(Slot slot) {
		var player = Minecraft.getInstance().player;
		return slot instanceof CrafterSlot && player != null ? CrafterBookSlot.of(player.containerMenu) : null;
	}
}
