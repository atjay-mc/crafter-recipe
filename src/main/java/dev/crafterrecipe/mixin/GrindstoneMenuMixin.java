package dev.crafterrecipe.mixin;

import dev.crafterrecipe.CrafterRecipeBookData;
import dev.crafterrecipe.CrafterRecipeBookItems;
import dev.crafterrecipe.LockedCrafter;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
		if (!CrafterRecipeBookData.loneSignedBook(first, second).isEmpty()) cir.setReturnValue(new ItemStack(CrafterRecipeBookItems.CRAFTER_RECIPE_BOOK));
		// A Locked Crafter comes apart: the result is the Crafter, and taking it hands back the book (GrindstoneResultSlotMixin).
		else if (!LockedCrafter.loneBookIn(first, second).isEmpty()) {
			ItemStack crafter = new ItemStack(Items.CRAFTER);
			crafter.set(DataComponents.CUSTOM_NAME, (first.isEmpty() ? second : first).get(DataComponents.CUSTOM_NAME));
			cir.setReturnValue(crafter);
		}
	}
}
