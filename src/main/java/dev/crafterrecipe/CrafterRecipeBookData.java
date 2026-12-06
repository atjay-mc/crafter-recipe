package dev.crafterrecipe;

import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.jspecify.annotations.Nullable;

/**
 * The book's recipe lives inside the vanilla minecraft:custom_data component under "crafter_recipe".
 * No custom data component type is registered, so removing the mod never makes vanilla drop or corrupt the item.
 * Each cell holds exactly one item id ("" = empty cell) at its position in the 3x3 layout; the result id is kept for the tooltip and preview.
 * A cell whose item carries more than its id (a custom name, enchantments, data from other mods) is also stored in full under "stacks", so the recipe can ask for exactly that item.
 * Every read copies the custom_data tag once, so call {@link #readCells} once per frame or tick, not once per cell.
 */
public final class CrafterRecipeBookData {
	private static final String KEY = "crafter_recipe";
	private static final String CELLS = "cells", STACKS = "stacks", RESULT = "result", COUNT = "count", AUTHOR = "author", GENERATION = "generation", BY_PLAYER = "by_player", LOCKED = "locked";
	/** A 3x3 recipe, row by row. */
	public static final int SIZE = 9;

	/** A recipe that crafts an item in this tag shows no result in the book, so it cannot be signed. Empty by default; a datapack or modpack fills it (data/crafter_recipe/tags/item/forbidden_results.json). */
	public static final TagKey<Item> FORBIDDEN_RESULTS = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(CrafterRecipeBook.MOD_ID, "forbidden_results"));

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

	/** True for a Crafter Recipe Book, blank or signed. */
	public static boolean isBook(ItemStack stack) {
		return stack.getItem() == CrafterRecipeBookItems.CRAFTER_RECIPE_BOOK;
	}

	/** True for a Crafter Recipe Book that holds a recipe (a signed one). */
	public static boolean isSigned(ItemStack stack) {
		return isBook(stack) && !isBlank(stack.get(DataComponents.CUSTOM_DATA));
	}

	/** The signed book a grindstone holds with nothing else in its two inputs, or an empty stack. */
	public static ItemStack loneSignedBook(ItemStack first, ItemStack second) {
		ItemStack book = first.isEmpty() ? second : first;
		return (first.isEmpty() || second.isEmpty()) && isSigned(book) ? book : ItemStack.EMPTY;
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

	/**
	 * True if the book's result item is in the {@code forbidden_results} tag, or the result or an ingredient no longer exists (its mod was removed): the recipe is banned. Item tags are synced to clients, so this works on both sides.
	 * A book keeps its recipe when its result gets banned later; this is how the tooltip, the pages and the Crafter tell.
	 */
	public static boolean isBanned(@Nullable CustomData data) {
		CompoundTag book = bookTag(data);
		String id = book.getStringOr(RESULT, "");
		if (id.isEmpty()) return false;
		for (String cell : cellsOf(book)) if (!cell.isEmpty() && stackOf(cell).isEmpty()) return true;
		ItemStack result = stackOf(id);
		return result.isEmpty() || result.is(FORBIDDEN_RESULTS);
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

	/**
	 * Store the full item (name, enchantments, any other data, also from other mods) of each cell that has more than its plain id, under "stacks" next to the plain ids.
	 * The book must already hold its recipe ({@link #write}), which clears the old stacks. Plain items add nothing here: their id in the cells is enough.
	 * @param grid the nine cell items, in cell order (empty stacks for empty cells)
	 * @param registries needed to encode components that refer to registries, such as enchantments
	 */
	private static void writeStacks(ItemStack book, ItemStack[] grid, HolderLookup.Provider registries) {
		if (grid.length != SIZE) throw new IllegalArgumentException("a recipe has " + SIZE + " cells, got " + grid.length);
		RegistryOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
		CompoundTag stacks = new CompoundTag();
		for (int i = 0; i < SIZE; i++) {
			ItemStack stack = grid[i];
			if (stack.isEmpty() || stack.getComponentsPatch().isEmpty()) continue;
			String cell = Integer.toString(i);
			ItemStack.CODEC.encodeStart(ops, stack.copyWithCount(1)).result().ifPresent(tag -> stacks.put(cell, tag));
		}
		if (!stacks.isEmpty()) edit(book, entry -> entry.put(STACKS, stacks));
	}

	/** Change the book's entry of the stack's custom_data, which must already hold a recipe, keeping everything else. */
	private static void edit(ItemStack stack, Consumer<CompoundTag> change) {
		CompoundTag root = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
		CompoundTag entry = root.getCompoundOrEmpty(KEY);
		change.accept(entry);
		root.put(KEY, entry);
		stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
	}

	/**
	 * The item of each cell as it was when signed: the full stored item (with its name, enchantments and other data) where there is one, else the plain item from its id.
	 * Empty stacks for empty cells and for items that no longer exist. Always {@link #SIZE} long.
	 */
	public static ItemStack[] readStacks(@Nullable CustomData data, HolderLookup.Provider registries) {
		CompoundTag book = bookTag(data);
		String[] cells = cellsOf(book);
		CompoundTag stacks = book.getCompoundOrEmpty(STACKS);
		RegistryOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
		ItemStack[] result = new ItemStack[SIZE];
		for (int i = 0; i < SIZE; i++) {
			Tag stored = stacks.get(Integer.toString(i));
			ItemStack plain = stackOf(cells[i]);
			result[i] = stored == null ? plain : ItemStack.CODEC.parse(ops, stored).result().orElse(plain);
		}
		return result;
	}

	/** How many items the recipe makes (4 for planks), 0 if the book does not say (a blank book). Used for the tooltip. */
	public static int readResultCount(@Nullable CustomData data) {
		return bookTag(data).getIntOr(COUNT, 0);
	}

	/**
	 * Turn {@code book} into a signed book for a recipe: store the layout (the exact items) and the result, name it ({@code title}, or "&lt;result&gt; RB" when blank),
	 * give it the enchanted glow and record who signed it and its generation. The one place that signs, used by the book screen and by loot.
	 * {@code stacks} are the nine cells (empty stacks for empty cells); {@code result} is what the recipe crafts.
	 */
	public static void sign(ItemStack book, ItemStack[] stacks, ItemStack result, String title, String author, int generation, HolderLookup.Provider registries) {
		String[] cells = new String[SIZE];
		for (int i = 0; i < SIZE; i++) cells[i] = stacks[i].isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(stacks[i].getItem()).toString();
		write(book, cells, BuiltInRegistries.ITEM.getKey(result.getItem()).toString());
		// Items with a name, enchantments or other data are stored in full, so the recipe asks for exactly those items.
		writeStacks(book, stacks, registries);
		book.set(DataComponents.ITEM_NAME, title.isEmpty() ? Component.translatable("crafter_recipe.default_name", result.getHoverName()) : Component.literal(title));
		book.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		writeSignature(book, author, generation);
		edit(book, entry -> entry.putInt(COUNT, result.getCount()));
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
		edit(stack, entry -> {
			entry.putString(AUTHOR, author);
			entry.putInt(GENERATION, generation);
			// A found book has no signer. The "Written in Stone" advancement asks for this flag, so owning a found book does not count as signing one.
			if (!author.isEmpty()) entry.putBoolean(BY_PLAYER, true);
		});
	}

	/** True for the book inside a Locked Crafter: it cannot be taken out. */
	public static boolean isLocked(ItemStack stack) {
		return bookTag(stack.get(DataComponents.CUSTOM_DATA)).getBooleanOr(LOCKED, false);
	}

	/** Mark or unmark a signed book as locked in its Crafter. */
	public static void setLocked(ItemStack book, boolean locked) {
		edit(book, entry -> {
			if (locked) entry.putBoolean(LOCKED, true);
			else entry.remove(LOCKED);
		});
	}

	/** Write the recipe into the stack's custom_data, keeping any other custom_data. */
	public static void write(ItemStack stack, String[] cells, String result) {
		CustomData merged = with(stack.get(DataComponents.CUSTOM_DATA), cells, result);
		if (merged == null) stack.remove(DataComponents.CUSTOM_DATA);
		else stack.set(DataComponents.CUSTOM_DATA, merged);
	}
}
