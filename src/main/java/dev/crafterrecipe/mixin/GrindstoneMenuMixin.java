package dev.crafterrecipe.mixin;

import dev.crafterrecipe.CrafterRecipeBookData;
import dev.crafterrecipe.CrafterRecipeBookItems;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A grindstone wipes a signed Crafter Recipe Book back to a blank one. A signed book alone in either input slot gives a fresh blank book
 * (no recipe, no name, no signature). Wiping an original returns the items it was signed with; a copy returns nothing (see {@link GrindstoneResultSlotMixin}).
 * Vanilla only does the work in {@code computeResult}; the input slots' {@code mayPlace} is handled by {@link GrindstoneInputSlotMixin}.
 */
@Mixin(GrindstoneMenu.class)
public abstract class GrindstoneMenuMixin {
	@Inject(method = "computeResult", at = @At("HEAD"), cancellable = true)
	private void crafterRecipe$wipeSignedBook(ItemStack first, ItemStack second, CallbackInfoReturnable<ItemStack> cir) {
		ItemStack book = first.isEmpty() ? second : first;
		boolean alone = first.isEmpty() || second.isEmpty();
		if (!alone || !CrafterRecipeBookData.isSigned(book)) return;
		cir.setReturnValue(new ItemStack(CrafterRecipeBookItems.CRAFTER_RECIPE_BOOK));
	}
}
