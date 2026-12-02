package dev.crafterrecipe.client.mixin;

import dev.crafterrecipe.CrafterRecipeBookData;
import dev.crafterrecipe.CrafterRecipeBookItems;
import dev.crafterrecipe.client.RecipePage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.client.gui.screens.inventory.LecternScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * On a lectern holding a Crafter Recipe Book, draws the book's recipe page over the (empty) page text and hides the page counter: the vanilla lectern
 * screen keeps its own [Done] and [Take Book] buttons, and the book can only be viewed, never edited. A blank book shows empty frames.
 * The page text area is 114 wide from x 36, so its centre is 93 px into the book art (the book screen draws the art 3 px right so that centre is 96).
 */
@Mixin(BookViewScreen.class)
public abstract class BookViewScreenMixin {
	@Shadow
	protected abstract int backgroundLeft();

	@Shadow
	protected abstract int backgroundTop();

	/** The lectern's book (ours) when this screen is a lectern screen showing a Crafter Recipe Book, else an empty stack. */
	@Unique
	private ItemStack crafterRecipe$recipeBook() {
		if (!((Object) this instanceof LecternScreen lectern)) return ItemStack.EMPTY;
		ItemStack book = lectern.getMenu().getBook();
		return book.getItem() == CrafterRecipeBookItems.CRAFTER_RECIPE_BOOK ? book : ItemStack.EMPTY;
	}

	/** No "Page 1 of 1": a recipe book has a single page, so a page counter means nothing. */
	@Inject(method = "getPageNumberMessage", at = @At("HEAD"), cancellable = true)
	private void crafterRecipe$noPageCounter(CallbackInfoReturnable<Component> cir) {
		if (!crafterRecipe$recipeBook().isEmpty()) cir.setReturnValue(CommonComponents.EMPTY);
	}

	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void crafterRecipe$recipePage(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
		ItemStack book = crafterRecipe$recipeBook();
		if (book.isEmpty()) return;
		int centre = backgroundLeft() + 93, top = backgroundTop();
		RecipePage.drawFrames(g, Minecraft.getInstance().font, centre, top, Component.translatable("item.crafter_recipe.recipe_book"));
		RecipePage.drawItems(g, centre, top, book);
		if (CrafterRecipeBookData.isBanned(book.get(DataComponents.CUSTOM_DATA))) RecipePage.drawBanned(g, Minecraft.getInstance().font, centre, top);
	}
}
