package dev.crafterrecipe.mixin;

import dev.crafterrecipe.CrafterRecipeBookData;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

/** A recipe book does not belong in the enchanting table: its item slot (EnchantmentMenu's first anonymous slot after the container) refuses it. */
@Mixin(targets = "net.minecraft.world.inventory.EnchantmentMenu$2")
public abstract class EnchantingSlotMixin extends Slot {
	private EnchantingSlotMixin(Container container, int index, int x, int y, Slot.Section section) {
		super(container, index, x, y, section);
	}

	@Override
	public boolean mayPlace(ItemStack stack) {
		return !CrafterRecipeBookData.isBook(stack) && super.mayPlace(stack);
	}
}
