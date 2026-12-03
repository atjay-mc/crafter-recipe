package dev.crafterrecipe.mixin;

import dev.crafterrecipe.CrafterBookSlot;
import net.minecraft.world.inventory.CrafterMenu;
import net.minecraft.world.inventory.CrafterSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Step 5, for players: a Crafter slot with a book in the Crafter takes only exactly the item the book has for that cell (same item, name, enchantments and other
 * data). Without a book it is vanilla. A cell the book leaves empty is already closed through the menu's isSlotDisabled. Hoppers are handled in CrafterBlockEntityMixin.
 */
@Mixin(CrafterSlot.class)
public abstract class CrafterSlotMixin {
	@Shadow
	@Final
	private CrafterMenu menu;

	@Inject(method = "mayPlace", at = @At("HEAD"), cancellable = true)
	private void crafterRecipe$exactItem(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
		CrafterBookSlot book = CrafterBookSlot.of(menu);
		if (book != null && !book.accepts(((Slot) (Object) this).index, stack)) cir.setReturnValue(false);
	}
}
