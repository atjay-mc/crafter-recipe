package dev.crafterrecipe.mixin;

import com.mojang.serialization.DataResult;
import dev.crafterrecipe.CrafterBookHolder;
import dev.crafterrecipe.CrafterRecipeBookItems;
import dev.crafterrecipe.CrafterRecipeBookRules;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.component.BundleContents;
import org.apache.commons.lang3.math.Fraction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Recipe books and Locked Crafters do not stack, so a bundle would give each its whole space. They take 1/64 instead (the "books_per_bundle" rule),
 * like an item that stacks to 64: a bundle carries many of them while they still never stack.
 */
@Mixin(BundleContents.class)
public abstract class BundleContentsMixin {
	@Inject(method = "getWeight", at = @At("HEAD"), cancellable = true)
	private static void crafterRecipe$lightBooks(ItemInstance item, CallbackInfoReturnable<DataResult<Fraction>> cir) {
		var data = item.get(DataComponents.BLOCK_ENTITY_DATA);
		if (item.is(CrafterRecipeBookItems.CRAFTER_RECIPE_BOOK) || data != null && data.contains(CrafterBookHolder.KEY)) cir.setReturnValue(DataResult.success(Fraction.getFraction(1, CrafterRecipeBookRules.booksPerBundle())));
	}
}
