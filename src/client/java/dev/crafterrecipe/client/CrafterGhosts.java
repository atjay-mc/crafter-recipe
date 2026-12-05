package dev.crafterrecipe.client;

import dev.crafterrecipe.CrafterBookSlot;
import dev.crafterrecipe.CrafterRecipeBookItems;
import net.minecraft.client.Minecraft;
import net.minecraft.world.inventory.CrafterSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Which faint placeholder item a slot of the open Crafter shows (the item its book wants there). Shared by the slot widget mixins. */
public final class CrafterGhosts {
	private CrafterGhosts() {}

	/** The placeholder for an empty crafting slot of a Crafter with a signed book, or the Recipe Book itself for an empty book slot; empty if there is none to show. */
	public static ItemStack of(Slot slot) {
		if (slot.hasItem()) return ItemStack.EMPTY;
		if (slot instanceof CrafterBookSlot) return new ItemStack(CrafterRecipeBookItems.CRAFTER_RECIPE_BOOK);
		if (!(slot instanceof CrafterSlot) || Minecraft.getInstance().player == null) return ItemStack.EMPTY;
		CrafterBookSlot book = CrafterBookSlot.of(Minecraft.getInstance().player.containerMenu);
		return book == null ? ItemStack.EMPTY : book.ghost(slot.index);
	}

	/** True if the open Crafter holds a book, so its slots are not toggled by hand. */
	public static boolean hasBook() {
		if (Minecraft.getInstance().player == null) return false;
		CrafterBookSlot book = CrafterBookSlot.of(Minecraft.getInstance().player.containerMenu);
		return book != null && book.hasBook();
	}
}
