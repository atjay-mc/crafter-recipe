package dev.crafterrecipe.test;

import dev.crafterrecipe.CrafterRecipeBookData;
import dev.crafterrecipe.CrafterRecipeBookItems;
import dev.crafterrecipe.CrafterRecipeBookMenu;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.GameType;

/** Game tests for the Crafter Recipe Book. Each failure throws, which the game test framework reports as a failed test. */
public class CrafterRecipeBookGameTests {
	@GameTest
	public void modLoads(GameTestHelper helper) {
		helper.succeed();
	}

	/** Step 2: the book is a registered item that never stacks. */
	@GameTest
	public void bookItemDoesNotStack(GameTestHelper helper) {
		int max = new ItemStack(CrafterRecipeBookItems.CRAFTER_RECIPE_BOOK).getMaxStackSize();
		if (max != 1) throw new IllegalStateException("the book should have stack size 1, got " + max);
		helper.succeed();
	}

	/** Step 2: a recipe written to the book reads back unchanged, and a fresh book is blank. */
	@GameTest
	public void recipeRoundTrips(GameTestHelper helper) {
		ItemStack book = new ItemStack(CrafterRecipeBookItems.CRAFTER_RECIPE_BOOK);
		if (!CrafterRecipeBookData.isBlank(book.get(DataComponents.CUSTOM_DATA))) throw new IllegalStateException("a new book should be blank");

		String[] cells = {"", "minecraft:oak_planks", "", "", "minecraft:stick", "", "", "minecraft:stick", ""};
		CrafterRecipeBookData.write(book, cells, "minecraft:wooden_pickaxe");

		CustomData data = book.get(DataComponents.CUSTOM_DATA);
		if (CrafterRecipeBookData.isBlank(data)) throw new IllegalStateException("the book should hold a recipe after writing");
		String[] back = CrafterRecipeBookData.readCells(data);
		for (int i = 0; i < CrafterRecipeBookData.SIZE; i++) {
			if (!cells[i].equals(back[i])) throw new IllegalStateException("cell " + i + " read back as '" + back[i] + "', expected '" + cells[i] + "'");
		}
		if (!"minecraft:wooden_pickaxe".equals(CrafterRecipeBookData.readResult(data))) throw new IllegalStateException("result did not read back");
		helper.succeed();
	}

	/** Step 2: clearing the recipe removes it from custom_data, so no empty entry is left behind. */
	@GameTest
	public void clearingRecipeRemovesData(GameTestHelper helper) {
		ItemStack book = new ItemStack(CrafterRecipeBookItems.CRAFTER_RECIPE_BOOK);
		CrafterRecipeBookData.write(book, new String[] {"minecraft:stick", "", "", "", "", "", "", "", ""}, "minecraft:stick");
		String[] empty = new String[CrafterRecipeBookData.SIZE];
		Arrays.fill(empty, "");
		CrafterRecipeBookData.write(book, empty, "");
		if (book.get(DataComponents.CUSTOM_DATA) != null) throw new IllegalStateException("custom_data should be gone after clearing");
		helper.succeed();
	}

	/** A cell array of the wrong length is refused instead of failing halfway through. */
	@GameTest
	public void wrongSizedRecipeIsRefused(GameTestHelper helper) {
		try {
			CrafterRecipeBookData.with(null, new String[] {"minecraft:stick"}, "");
		} catch (IllegalArgumentException expected) {
			helper.succeed();
			return;
		}
		throw new IllegalStateException("a recipe with fewer than 9 cells should be refused");
	}

	/**
	 * A mock survival player. Not a ServerPlayer on purpose: those have no network connection in a game test, so closing a container would crash.
	 * That also means "closing returns the grid items" is not tested here (vanilla only hands items back to a ServerPlayer); the client checklist covers it.
	 */
	private static Player survivalPlayer(GameTestHelper helper) {
		return helper.makeMockPlayer(GameType.SURVIVAL);
	}

	/** A player holding a blank book and a menu opened on it, with two oak planks (a stick recipe) in the grid cells 1 and 4. */
	private static CrafterRecipeBookMenu menuWithSticks(Player player) {
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(CrafterRecipeBookItems.CRAFTER_RECIPE_BOOK));
		CrafterRecipeBookMenu menu = new CrafterRecipeBookMenu(1, player.getInventory(), InteractionHand.MAIN_HAND.ordinal());
		menu.grid().setItem(1, new ItemStack(Items.OAK_PLANKS));
		menu.grid().setItem(4, new ItemStack(Items.OAK_PLANKS));
		return menu;
	}

	/** Step 3: the grid is matched against the recipes: two planks in a column craft sticks, a lone stick crafts nothing. */
	@GameTest
	public void gridCraftsLikeACraftingTable(GameTestHelper helper) {
		List<ItemStack> cells = new ArrayList<>(Collections.nCopies(9, ItemStack.EMPTY));
		cells.set(1, new ItemStack(Items.STICK));
		if (!CrafterRecipeBookMenu.craftResult(helper.getLevel(), CraftingInput.of(3, 3, cells)).isEmpty()) throw new IllegalStateException("one stick should craft nothing");
		cells.set(1, new ItemStack(Items.OAK_PLANKS));
		cells.set(4, new ItemStack(Items.OAK_PLANKS));
		ItemStack result = CrafterRecipeBookMenu.craftResult(helper.getLevel(), CraftingInput.of(3, 3, cells));
		if (result.getItem() != Items.STICK) throw new IllegalStateException("two planks in a column should craft sticks, got " + result);
		helper.succeed();
	}

	/** Step 3: signing stores the cells and the result, names the book from the title, makes it glow and consumes the grid items. */
	@GameTest
	public void signingStoresRecipeAndConsumesItems(GameTestHelper helper) {
		Player player = survivalPlayer(helper);
		CrafterRecipeBookMenu menu = menuWithSticks(player);
		if (!menu.sign(player, "My Sticks")) throw new IllegalStateException("signing a valid recipe should succeed");

		ItemStack book = player.getItemInHand(InteractionHand.MAIN_HAND);
		Component name = book.get(DataComponents.ITEM_NAME);
		if (name == null || !"My Sticks".equals(name.getString())) throw new IllegalStateException("the book should be named by the title, got " + name);
		if (!Boolean.TRUE.equals(book.get(DataComponents.ENCHANTMENT_GLINT_OVERRIDE))) throw new IllegalStateException("a signed book should glow");

		CustomData data = book.get(DataComponents.CUSTOM_DATA);
		String[] cells = CrafterRecipeBookData.readCells(data);
		if (!"minecraft:oak_planks".equals(cells[1]) || !"minecraft:oak_planks".equals(cells[4]) || !cells[0].isEmpty()) throw new IllegalStateException("cells were not stored");
		if (!"minecraft:stick".equals(CrafterRecipeBookData.readResult(data))) throw new IllegalStateException("result was not stored");
		if (!menu.grid().isEmpty()) throw new IllegalStateException("signing should consume the grid items");
		helper.succeed();
	}

	/** Step 3: a grid that crafts nothing cannot be signed, and the book stays blank. */
	@GameTest
	public void signingNeedsAValidRecipe(GameTestHelper helper) {
		Player player = survivalPlayer(helper);
		CrafterRecipeBookMenu menu = menuWithSticks(player);
		menu.grid().setItem(1, new ItemStack(Items.STICK));
		menu.grid().setItem(4, ItemStack.EMPTY);
		if (menu.sign(player, "")) throw new IllegalStateException("a lone stick should not be signable");
		if (!CrafterRecipeBookData.isBlank(player.getItemInHand(InteractionHand.MAIN_HAND).get(DataComponents.CUSTOM_DATA))) throw new IllegalStateException("the book should stay blank");
		helper.succeed();
	}

	/** Step 3: a signed book opens read-only: the grid shows the recipe, nothing can be taken, and closing gives nothing back. */
	@GameTest
	public void signedBookIsReadOnly(GameTestHelper helper) {
		Player player = survivalPlayer(helper);
		ItemStack book = new ItemStack(CrafterRecipeBookItems.CRAFTER_RECIPE_BOOK);
		String[] cells = {"", "minecraft:oak_planks", "", "", "minecraft:oak_planks", "", "", "", ""};
		CrafterRecipeBookData.write(book, cells, "minecraft:stick");
		player.setItemInHand(InteractionHand.MAIN_HAND, book);

		CrafterRecipeBookMenu menu = new CrafterRecipeBookMenu(1, player.getInventory(), InteractionHand.MAIN_HAND.ordinal());
		if (!menu.isReadOnly()) throw new IllegalStateException("a signed book should open read-only");
		if (menu.grid().getItem(1).getItem() != Items.OAK_PLANKS) throw new IllegalStateException("the grid should show the stored recipe");
		if (menu.getSlot(CrafterRecipeBookMenu.GRID_START + 1).mayPickup(player)) throw new IllegalStateException("grid items must not be takeable");
		if (menu.sign(player, "")) throw new IllegalStateException("a signed book cannot be signed again");
		menu.removed(player);
		if (player.getInventory().countItem(Items.OAK_PLANKS) != 0) throw new IllegalStateException("closing a signed book must not give items");
		helper.succeed();
	}
}
