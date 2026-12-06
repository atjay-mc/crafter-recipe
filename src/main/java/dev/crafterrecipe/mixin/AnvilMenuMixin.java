package dev.crafterrecipe.mixin;

import dev.crafterrecipe.CrafterRecipeBookData;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** An anvil can rename a recipe book but combines nothing into it, not even in creative: no enchanted books. */
@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin {
	@Inject(method = "createResult", at = @At("RETURN"))
	private void crafterRecipe$noCombining(CallbackInfo ci) {
		AnvilMenu menu = (AnvilMenu) (Object) this;
		if (CrafterRecipeBookData.isBook(menu.getSlot(AnvilMenu.INPUT_SLOT).getItem()) && menu.getSlot(AnvilMenu.ADDITIONAL_SLOT).hasItem()) menu.getSlot(AnvilMenu.RESULT_SLOT).set(ItemStack.EMPTY);
	}
}
