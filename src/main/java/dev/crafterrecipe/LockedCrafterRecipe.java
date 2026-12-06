package dev.crafterrecipe;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * A plain Crafter and a signed book (any generation, not enchanted), in any slots, make a {@link LockedCrafter}. Both are used up; a name given to the Crafter stays.
 * A banned book makes a banned Locked Crafter: nothing goes in and nothing is crafted.
 */
public class LockedCrafterRecipe extends CustomRecipe {
	public static final RecipeSerializer<LockedCrafterRecipe> SERIALIZER =
			new RecipeSerializer<>(MapCodec.unit(LockedCrafterRecipe::new), StreamCodec.unit(new LockedCrafterRecipe()));

	/** The signed book, if the grid holds exactly it and one Crafter without data of its own; else empty. */
	private static ItemStack book(CraftingInput input) {
		ItemStack book = ItemStack.EMPTY;
		int crafters = 0;
		for (int i = 0; i < input.size(); i++) {
			ItemStack stack = input.getItem(i);
			if (stack.isEmpty()) continue;
			if (stack.is(Items.CRAFTER) && !stack.has(DataComponents.BLOCK_ENTITY_DATA)) crafters++;
			// An enchanted book (forced on with commands) cannot be carried in the item's data.
			else if (book.isEmpty() && CrafterRecipeBookData.isSigned(stack) && !stack.isEnchanted()) book = stack;
			else return ItemStack.EMPTY;
		}
		return crafters == 1 ? book : ItemStack.EMPTY;
	}

	@Override
	public boolean matches(CraftingInput input, Level level) {
		return !book(input).isEmpty();
	}

	@Override
	public ItemStack assemble(CraftingInput input) {
		ItemStack book = book(input);
		if (book.isEmpty()) return ItemStack.EMPTY;
		ItemStack locked = LockedCrafter.of(book);
		for (int i = 0; i < input.size(); i++) {
			var name = input.getItem(i).get(DataComponents.CUSTOM_NAME);
			if (input.getItem(i).is(Items.CRAFTER) && name != null) locked.set(DataComponents.CUSTOM_NAME, name);
		}
		return locked;
	}

	@Override
	public RecipeSerializer<LockedCrafterRecipe> getSerializer() {
		return SERIALIZER;
	}
}
