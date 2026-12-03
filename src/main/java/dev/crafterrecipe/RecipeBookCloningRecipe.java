package dev.crafterrecipe;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Copying a signed Crafter Recipe Book: put the signed book and one blank Crafter Recipe Book in a crafting table (any slots) and take the copy.
 * The original stays behind and the blank book is used up. A copy is one generation older ("Copy of original", then "Copy of a copy"), and a copy of a copy
 * cannot be copied again. The copy keeps the name, glow, recipe and author. No extra block or item is needed.
 * One copy at a time: the book does not stack, so a craft cannot give two.
 */
public class RecipeBookCloningRecipe extends CustomRecipe {
	public static final RecipeSerializer<RecipeBookCloningRecipe> SERIALIZER =
			new RecipeSerializer<>(MapCodec.unit(RecipeBookCloningRecipe::new), StreamCodec.unit(new RecipeBookCloningRecipe()));

	private static boolean isBook(ItemStack stack) {
		return stack.getItem() == CrafterRecipeBookItems.CRAFTER_RECIPE_BOOK;
	}

	/** A blank (unsigned) recipe book, the material of the copy. */
	private static boolean isBlankBook(ItemStack stack) {
		return isBook(stack) && CrafterRecipeBookData.isBlank(stack.get(DataComponents.CUSTOM_DATA));
	}

	/** The signed book that can be copied: signed, and not yet a copy of a copy. */
	private static boolean isCopyable(ItemStack stack) {
		if (!isBook(stack)) return false;
		var data = stack.get(DataComponents.CUSTOM_DATA);
		return !CrafterRecipeBookData.isBlank(data) && CrafterRecipeBookData.readGeneration(data) <= CrafterRecipeBookRules.maxCopyGeneration();
	}

	/** The slot of the copyable book, or -1 unless the grid holds exactly that book and one blank recipe book, and nothing else. */
	private static int sourceSlot(CraftingInput input) {
		int source = -1, blanks = 0;
		for (int i = 0; i < input.size(); i++) {
			ItemStack stack = input.getItem(i);
			if (stack.isEmpty()) continue;
			if (isBlankBook(stack)) blanks++;
			else if (source == -1 && isCopyable(stack)) source = i;
			else return -1;
		}
		return blanks == 1 ? source : -1;
	}

	@Override
	public boolean matches(CraftingInput input, Level level) {
		return CrafterRecipeBookRules.allowCopying() && sourceSlot(input) != -1;
	}

	@Override
	public ItemStack assemble(CraftingInput input) {
		int slot = sourceSlot(input);
		if (slot == -1) return ItemStack.EMPTY;
		ItemStack source = input.getItem(slot);
		ItemStack result = source.copyWithCount(1);
		var data = source.get(DataComponents.CUSTOM_DATA);
		CrafterRecipeBookData.writeSignature(result, CrafterRecipeBookData.readAuthor(data), CrafterRecipeBookData.readGeneration(data) + 1);
		return result;
	}

	/** The original stays in its slot; the blank book is used up. */
	@Override
	public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
		NonNullList<ItemStack> remaining = NonNullList.withSize(input.size(), ItemStack.EMPTY);
		int slot = sourceSlot(input);
		if (slot != -1) remaining.set(slot, input.getItem(slot).copyWithCount(1));
		return remaining;
	}

	@Override
	public RecipeSerializer<RecipeBookCloningRecipe> getSerializer() {
		return SERIALIZER;
	}
}
