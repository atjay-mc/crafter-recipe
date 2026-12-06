package dev.crafterrecipe;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.NestedLootTable;

/**
 * Pre-signed books in the world. Which recipes, how often and under which name are loot tables (data), so a datapack changes them; only the plumbing is code:
 * <ul>
 * <li>{@code crafter_recipe:chests/mineshaft_books} is added as an extra pool to {@code minecraft:chests/abandoned_mineshaft}, the table of mineshaft chests
 * and of the chest minecarts in them. Its pool has the chance (a {@code random_chance} condition) and points at {@code crafter_recipe:books/found}, the weighted
 * list of recipes ({@link SetRecipeLootFunction} entries).</li>
 * <li>{@code crafter_recipe:chests/village_books} is added the same way to every village house chest ({@code minecraft:chests/village/*}), with a lower chance.</li>
 * </ul>
 * Found books are originals (generation 0): wiping one in a grindstone gives back the items it holds, so a player who does not want that recipe can take its materials
 * (copies refund nothing, so copying an original first cannot duplicate them).
 */
public final class CrafterRecipeBookLoot {
	public static final ResourceKey<LootTable> MINESHAFT_BOOKS = table("chests/mineshaft_books");
	public static final ResourceKey<LootTable> VILLAGE_BOOKS = table("chests/village_books");

	private CrafterRecipeBookLoot() {}

	private static ResourceKey<LootTable> table(String path) {
		return ResourceKey.create(Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath(CrafterRecipeBook.MOD_ID, path));
	}

	/** Call once from the mod entrypoint. */
	public static void init() {
		Registry.register(BuiltInRegistries.LOOT_FUNCTION_TYPE, Identifier.fromNamespaceAndPath(CrafterRecipeBook.MOD_ID, "set_recipe"), SetRecipeLootFunction.CODEC);

		// Add our pool to the mineshaft table and to every village house chest. A datapack that removes our table just leaves the vanilla loot as it was.
		LootTableEvents.MODIFY.register((key, builder, source, registries) -> {
			ResourceKey<LootTable> ours = key.equals(BuiltInLootTables.ABANDONED_MINESHAFT) ? MINESHAFT_BOOKS : isVillageChest(key) ? VILLAGE_BOOKS : null;
			if (ours == null) return;
			Optional<Holder.Reference<LootTable>> table = registries.lookupOrThrow(Registries.LOOT_TABLE).get(ours);
			table.ifPresent(t -> builder.withPool(LootPool.lootPool().add(NestedLootTable.lootTableReference(t))));
		});
	}

	/** The vanilla chests of village houses (armorer, temple, plains house and so on: all under chests/village/). */
	private static boolean isVillageChest(ResourceKey<LootTable> key) {
		return key.identifier().getNamespace().equals("minecraft") && key.identifier().getPath().startsWith("chests/village/");
	}

	/**
	 * A signed book for the crafting recipe {@code recipeId}: its layout is the recipe's own (a shaped recipe keeps its shape, centred in the grid; a shapeless one
	 * takes the cells in order), each ingredient is the first item it accepts, and the result is what the recipe crafts. Empty if there is no such crafting recipe
	 * or it has no fixed layout, as the special recipes (a firework rocket, dyeing) have none: for those give the cells ({@link #bookForCells}). The log says which.
	 */
	public static ItemStack bookFor(ServerLevel level, Identifier recipeId, String author, int generation) {
		var holder = level.getServer().getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, recipeId));
		if (holder.isEmpty() || !(holder.get().value() instanceof CraftingRecipe recipe)) {
			CrafterRecipeBook.LOGGER.warn("set_recipe: {} is not a crafting recipe, so that loot entry gives nothing", recipeId);
			return ItemStack.EMPTY;
		}
		ItemStack[] cells = layout(recipe);
		ItemStack result = cells == null ? ItemStack.EMPTY : recipe.assemble(CraftingInput.of(3, 3, List.of(cells)));
		if (result.isEmpty()) {
			CrafterRecipeBook.LOGGER.warn("set_recipe: {} has no fixed 3x3 layout (give \"cells\" instead), so that loot entry gives nothing", recipeId);
			return ItemStack.EMPTY;
		}
		// The Crafter crafts whatever the game makes of the layout, so it must be this recipe's result, or the book would never craft.
		if (!ItemStack.isSameItem(result, craft(level, cells))) {
			CrafterRecipeBook.LOGGER.warn("set_recipe: the layout of {} crafts something else (give \"cells\" instead), so that loot entry gives nothing", recipeId);
			return ItemStack.EMPTY;
		}
		return build(level, cells, result, author, generation);
	}

	/**
	 * A signed book for an explicit layout: {@code cellIds} are the nine item ids, row by row ("" for an empty cell). The result is whatever the game's crafting
	 * recipes make of that layout, found the way a Crafter would, so also special recipes work (three gunpowder and a paper make rockets that fly longest).
	 * Empty if the list is not nine known items or no recipe matches (the log says which).
	 */
	public static ItemStack bookForCells(ServerLevel level, List<String> cellIds, String author, int generation) {
		ItemStack[] cells = new ItemStack[CrafterRecipeBookData.SIZE];
		if (cellIds.size() != cells.length) {
			CrafterRecipeBook.LOGGER.warn("set_recipe: \"cells\" must list {} items (\"\" for an empty cell), got {}, so that loot entry gives nothing", cells.length, cellIds.size());
			return ItemStack.EMPTY;
		}
		for (int i = 0; i < cells.length; i++) {
			cells[i] = cellIds.get(i).isEmpty() ? ItemStack.EMPTY : CrafterRecipeBookData.stackOf(cellIds.get(i));
			if (cells[i].isEmpty() && !cellIds.get(i).isEmpty()) {
				CrafterRecipeBook.LOGGER.warn("set_recipe: unknown item \"{}\" in \"cells\", so that loot entry gives nothing", cellIds.get(i));
				return ItemStack.EMPTY;
			}
		}
		ItemStack result = craft(level, cells);
		if (result.isEmpty()) {
			CrafterRecipeBook.LOGGER.warn("set_recipe: no crafting recipe matches the \"cells\" {}, so that loot entry gives nothing", cellIds);
			return ItemStack.EMPTY;
		}
		return build(level, cells, result, author, generation);
	}

	/** What the game's crafting recipes make of a layout, found the way a Crafter would; empty if nothing. */
	private static ItemStack craft(ServerLevel level, ItemStack[] cells) {
		CraftingInput input = CraftingInput.of(3, 3, List.of(cells));
		return level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level).map(match -> match.value().assemble(input)).orElse(ItemStack.EMPTY);
	}

	private static ItemStack build(ServerLevel level, ItemStack[] cells, ItemStack result, String author, int generation) {
		// A banned recipe is not signed here either, or chests would hold books that do nothing but refund their materials.
		if (result.is(CrafterRecipeBookData.FORBIDDEN_RESULTS)) {
			CrafterRecipeBook.LOGGER.warn("set_recipe: {} is a banned result, so that loot entry gives nothing", result.getItem());
			return ItemStack.EMPTY;
		}
		ItemStack book = new ItemStack(CrafterRecipeBookItems.CRAFTER_RECIPE_BOOK);
		CrafterRecipeBookData.sign(book, cells, result, "", author, generation, level.registryAccess());
		return book;
	}

	/** The nine cells of a crafting recipe, or null if it cannot be laid out (a special recipe, or one with an empty ingredient). */
	private static ItemStack[] layout(CraftingRecipe recipe) {
		ItemStack[] cells = new ItemStack[CrafterRecipeBookData.SIZE];
		Arrays.fill(cells, ItemStack.EMPTY);
		if (recipe instanceof ShapedRecipe shaped) {
			int width = shaped.getWidth(), height = shaped.getHeight();
			if (width > 3 || height > 3) return null;
			int offsetX = (3 - width) / 2, offsetY = (3 - height) / 2;
			List<Optional<Ingredient>> ingredients = shaped.getIngredients();
			for (int y = 0; y < height; y++) {
				for (int x = 0; x < width; x++) {
					Optional<Ingredient> ingredient = ingredients.get(y * width + x);
					if (ingredient.isPresent() && (cells[(y + offsetY) * 3 + x + offsetX] = firstItem(ingredient.get())).isEmpty()) return null;
				}
			}
			return cells;
		}
		List<Ingredient> ingredients = recipe.placementInfo().ingredients();
		if (ingredients.isEmpty() || ingredients.size() > cells.length) return null;
		for (int i = 0; i < ingredients.size(); i++) {
			if ((cells[i] = firstItem(ingredients.get(i))).isEmpty()) return null;
		}
		return cells;
	}

	/** One of the items an ingredient accepts (the first in the item registry), as a stack of one; empty if it accepts none. */
	private static ItemStack firstItem(Ingredient ingredient) {
		return BuiltInRegistries.ITEM.listElements().filter(ingredient::acceptsItem).findFirst().map(holder -> new ItemStack(holder.value())).orElse(ItemStack.EMPTY);
	}

}
