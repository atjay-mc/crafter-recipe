package dev.crafterrecipe.mixin;

import dev.crafterrecipe.CrafterRecipeBookData;
import dev.crafterrecipe.CrafterRecipeBookItem;
import dev.crafterrecipe.LockedCrafter;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A Locked Crafter is a vanilla Crafter item, so its recipe preview (the book's, with the same setting) is added to the stack here.
 * A banned book or banned Locked Crafter shows a red name and no glint, from the moment the ban takes effect.
 */
@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
	@Unique
	private boolean crafterRecipe$banned() {
		ItemStack self = (ItemStack) (Object) this;
		ItemStack book = CrafterRecipeBookData.isBook(self) ? self : LockedCrafter.bookIn(self);
		return !book.isEmpty() && CrafterRecipeBookData.isBanned(book.get(DataComponents.CUSTOM_DATA));
	}

	@Inject(method = "getHoverName", at = @At("RETURN"), cancellable = true)
	private void crafterRecipe$redName(CallbackInfoReturnable<Component> cir) {
		if (crafterRecipe$banned()) cir.setReturnValue(cir.getReturnValue().copy().withStyle(ChatFormatting.RED));
	}

	@Inject(method = "hasFoil", at = @At("HEAD"), cancellable = true)
	private void crafterRecipe$noGlint(CallbackInfoReturnable<Boolean> cir) {
		if (crafterRecipe$banned()) cir.setReturnValue(false);
	}

	@Inject(method = "getTooltipImage", at = @At("HEAD"), cancellable = true)
	private void crafterRecipe$lockedCrafterPreview(CallbackInfoReturnable<Optional<TooltipComponent>> cir) {
		if (!CrafterRecipeBookItem.previewEnabled.getAsBoolean()) return;
		ItemStack book = LockedCrafter.bookIn((ItemStack) (Object) this);
		if (!book.isEmpty()) cir.setReturnValue(Optional.of(new CrafterRecipeBookItem.Preview(book)));
	}
}
