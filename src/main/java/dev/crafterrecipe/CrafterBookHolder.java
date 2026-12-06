package dev.crafterrecipe;

/**
 * Implemented (by a mixin) on the Crafter's block entity: it holds one extra item, the Crafter Recipe Book, next to its 9 crafting slots.
 * The book is not part of the Crafter's own container, so hoppers, comparators and the crafting itself never see it.
 */
public interface CrafterBookHolder {
	/** The key the book is saved under in the Crafter's block entity data. */
	String KEY = "crafter_recipe_book";

	/** A one-slot container holding the book (empty if there is none). Changing it marks the Crafter to be saved. */
	CrafterBookContainer crafterRecipe$bookContainer();
}
