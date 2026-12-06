package dev.crafterrecipe;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.RecipeSerializer;

/** The mod's recipe serializers. These recipes have no ingredients to list: their files in data/crafter_recipe/recipe/ only name the type, and removing a file turns one off. */
public final class CrafterRecipeBookRecipes {
	private CrafterRecipeBookRecipes() {}

	/** Call once from the mod entrypoint. */
	public static void init() {
		register("recipe_book_cloning", RecipeBookCloningRecipe.SERIALIZER);
		register("locked_crafter", LockedCrafterRecipe.SERIALIZER);
	}

	private static void register(String name, RecipeSerializer<?> serializer) {
		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, Identifier.fromNamespaceAndPath(CrafterRecipeBook.MOD_ID, name), serializer);
	}
}
