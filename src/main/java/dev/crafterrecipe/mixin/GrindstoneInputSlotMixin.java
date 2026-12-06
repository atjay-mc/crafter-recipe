package dev.crafterrecipe.mixin;

import dev.crafterrecipe.CrafterRecipeBookData;
import dev.crafterrecipe.LockedCrafter;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The grindstone's two input slots only accept damageable or enchanted items. This lets a signed Crafter Recipe Book in too
 * (see {@link GrindstoneMenuMixin}). The slots are anonymous classes of GrindstoneMenu: $2 is the top slot, $3 the bottom one.
 */
@Mixin(targets = { "net.minecraft.world.inventory.GrindstoneMenu$2", "net.minecraft.world.inventory.GrindstoneMenu$3" })
public abstract class GrindstoneInputSlotMixin {
	@Inject(method = "mayPlace", at = @At("HEAD"), cancellable = true)
	private void crafterRecipe$acceptSignedBook(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
		if (CrafterRecipeBookData.isSigned(stack) || !LockedCrafter.bookIn(stack).isEmpty()) cir.setReturnValue(true);
	}
}
