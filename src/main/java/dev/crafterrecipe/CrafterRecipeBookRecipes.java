package dev.crafterrecipe;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.RecipeSerializer;

/** The mod's recipe serializers. The copy recipe has no ingredients to list: data/crafter_recipe/recipe/recipe_book_cloning.json only names its type. */
public final class CrafterRecipeBookRecipes {
	private CrafterRecipeBookRecipes() {}

	/** Call once from the mod entrypoint. */
	public static void init() {
		ResourceKey<RecipeSerializer<?>> key = ResourceKey.create(Registries.RECIPE_SERIALIZER, Identifier.fromNamespaceAndPath(CrafterRecipeBook.MOD_ID, "recipe_book_cloning"));
		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, key, RecipeBookCloningRecipe.SERIALIZER);
	}
}
