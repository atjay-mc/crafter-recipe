package dev.crafterrecipe.client.mixin;

import dev.crafterrecipe.CrafterRecipeBookItems;
import java.util.List;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A lectern reads its book through BookAccess.fromItem, which only knows written and writable books and gives a book with no pages for anything else.
 * For the Crafter Recipe Book it returns one empty page instead, so the lectern has a page to show and no page arrows; the recipe itself is drawn over
 * that page, and the page counter is hidden, by {@link BookViewScreenMixin}.
 */
@Mixin(BookViewScreen.BookAccess.class)
public abstract class BookAccessMixin {
	@Inject(method = "fromItem", at = @At("HEAD"), cancellable = true)
	private static void crafterRecipe$onePage(ItemStack stack, CallbackInfoReturnable<BookViewScreen.BookAccess> cir) {
		if (stack.getItem() == CrafterRecipeBookItems.CRAFTER_RECIPE_BOOK) cir.setReturnValue(new BookViewScreen.BookAccess(List.of(CommonComponents.EMPTY)));
	}
}
