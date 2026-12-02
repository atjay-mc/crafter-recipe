package dev.crafterrecipe.mixin;

import dev.crafterrecipe.CrafterRecipeBookData;
import dev.crafterrecipe.CrafterRecipeBookItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A lectern only counts an item as its book if it has the written or writable book content component. The Crafter Recipe Book has neither, so
 * the lectern's menu thought the book was gone (LecternMenu.stillValid asks hasBook) and the server closed the screen a tick after opening it.
 * This makes the lectern count our book as a book.
 */
@Mixin(LecternBlockEntity.class)
public abstract class LecternBlockEntityMixin {
	@Inject(method = "hasBook", at = @At("HEAD"), cancellable = true)
	private void crafterRecipe$countsAsBook(CallbackInfoReturnable<Boolean> cir) {
		if (((LecternBlockEntity) (Object) this).getBook().getItem() == CrafterRecipeBookItems.CRAFTER_RECIPE_BOOK) cir.setReturnValue(true);
	}

	/**
	 * The comparator reads how many of the recipe's 9 cells are filled: 1 to 9 for a signed book, 0 for a blank book. Vanilla reads page progress,
	 * which means nothing for a one-page recipe. (A lectern with no book is 0 already: LecternBlock only asks while a book is on it.)
	 */
	@Inject(method = "getRedstoneSignal", at = @At("HEAD"), cancellable = true)
	private void crafterRecipe$filledCells(CallbackInfoReturnable<Integer> cir) {
		ItemStack book = ((LecternBlockEntity) (Object) this).getBook();
		if (book.getItem() == CrafterRecipeBookItems.CRAFTER_RECIPE_BOOK) cir.setReturnValue(CrafterRecipeBookData.filledCells(book.get(DataComponents.CUSTOM_DATA)));
	}
}
