package dev.crafterrecipe;

import java.util.Optional;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.jspecify.annotations.Nullable;

/**
 * The book's recipe lives inside the vanilla minecraft:custom_data component under "crafter_recipe".
 * No custom data component type is registered, so removing the mod never makes vanilla drop or corrupt the item.
 * Each cell holds exactly one item id ("" = empty cell) at its position in the 3x3 layout; the result id is kept for the tooltip and preview.
 * Every read copies the custom_data tag once, so call {@link #readCells} once per frame or tick, not once per cell.
 */
public final class CrafterRecipeBookData {
	private static final String KEY = "crafter_recipe";
	private static final String CELLS = "cells", RESULT = "result", AUTHOR = "author", GENERATION = "generation";
	/** A 3x3 recipe, row by row. */
	public static final int SIZE = 9;
	/** A book can be copied while its generation is at most this: the original (0) and a copy of it (1), as with written books. A copy of a copy (2) cannot. */
	public static final int MAX_COPYABLE_GENERATION = 1;

	private CrafterRecipeBookData() {}

	/** The book's entry of the custom_data (a fresh copy, empty if there is none). */
	private static CompoundTag bookTag(@Nullable CustomData data) {
		return data == null ? new CompoundTag() : data.copyTag().getCompoundOrEmpty(KEY);
	}

	private static String[] cellsOf(CompoundTag book) {
		String[] cells = new String[SIZE];
		CompoundTag c = book.getCompoundOrEmpty(CELLS);
		for (int i = 0; i < SIZE; i++) cells[i] = c.getStringOr(Integer.toString(i), "");
		return cells;
	}

	/** The item for an id stored in a cell or as the result, or an empty stack for "" or an unknown id (an item from a removed mod). */
	public static ItemStack stackOf(String id) {
		if (id.isEmpty()) return ItemStack.EMPTY;
		Identifier key = Identifier.tryParse(id);
		Optional<Item> item = key == null ? Optional.empty() : BuiltInRegistries.ITEM.getOptional(key);
		return item.map(ItemStack::new).orElse(ItemStack.EMPTY);
	}

	/** The item id of each cell, row by row; "" for an empty cell. Always {@link #SIZE} long. */
	public static String[] readCells(@Nullable CustomData data) {
		return cellsOf(bookTag(data));
	}

	/** How many of the 9 cells hold an item: 0 for a blank book, 1 to 9 for a signed one. Used for the lectern's comparator signal. */
	public static int filledCells(@Nullable CustomData data) {
		int filled = 0;
		for (String cell : readCells(data)) if (!cell.isEmpty()) filled++;
		return filled;
	}

	/** The result item id, or "" if the book holds no recipe. */
	public static String readResult(@Nullable CustomData data) {
		return bookTag(data).getStringOr(RESULT, "");
	}

	/** True if the custom_data holds no recipe (no result and no cell set). */
	public static boolean isBlank(@Nullable CustomData data) {
		CompoundTag book = bookTag(data);
		if (!book.getStringOr(RESULT, "").isEmpty()) return false;
		for (String cell : cellsOf(book)) if (!cell.isEmpty()) return false;
		return true;
	}

	/**
	 * {@code base} with the recipe written, or with the book's entry removed if the recipe is blank (no cell and no result).
	 * Returns null if the whole custom_data ends up empty, so the caller can drop the component.
	 * @param cells exactly {@link #SIZE} item ids, "" for an empty cell
	 */
	public static @Nullable CustomData with(@Nullable CustomData base, String[] cells, String result) {
		if (cells.length != SIZE) throw new IllegalArgumentException("a recipe has " + SIZE + " cells, got " + cells.length);
		CompoundTag root = base == null ? new CompoundTag() : base.copyTag();
		CompoundTag old = root.getCompoundOrEmpty(KEY);
		CompoundTag c = new CompoundTag();
		for (int i = 0; i < SIZE; i++) if (!cells[i].isEmpty()) c.putString(Integer.toString(i), cells[i]);
		if (c.isEmpty() && result.isEmpty()) {
			root.remove(KEY);
		} else {
			CompoundTag t = new CompoundTag();
			t.put(CELLS, c);
			t.putString(RESULT, result);
			// Rewriting the recipe keeps who signed the book and which generation it is.
			if (old.contains(AUTHOR)) t.putString(AUTHOR, old.getStringOr(AUTHOR, ""));
			if (old.contains(GENERATION)) t.putInt(GENERATION, old.getIntOr(GENERATION, 0));
			root.put(KEY, t);
		}
		return root.isEmpty() ? null : CustomData.of(root);
	}

	/** The name of the player who signed the book, or "" for a blank book. */
	public static String readAuthor(@Nullable CustomData data) {
		return bookTag(data).getStringOr(AUTHOR, "");
	}

	/** 0 for the original, 1 for a copy of the original, 2 for a copy of a copy (a book signed before copying existed reads as 0). */
	public static int readGeneration(@Nullable CustomData data) {
		return bookTag(data).getIntOr(GENERATION, 0);
	}

	/** Write who signed the book and its generation into the book's entry, which must already hold a recipe. */
	public static void writeSignature(ItemStack stack, String author, int generation) {
		CompoundTag root = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
		CompoundTag t = root.getCompoundOrEmpty(KEY);
		t.putString(AUTHOR, author);
		t.putInt(GENERATION, generation);
		root.put(KEY, t);
		stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
	}

	/** Write the recipe into the stack's custom_data, keeping any other custom_data. */
	public static void write(ItemStack stack, String[] cells, String result) {
		CustomData merged = with(stack.get(DataComponents.CUSTOM_DATA), cells, result);
		if (merged == null) stack.remove(DataComponents.CUSTOM_DATA);
		else stack.set(DataComponents.CUSTOM_DATA, merged);
	}
}
