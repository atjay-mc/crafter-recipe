package dev.crafterrecipe.test;

import dev.crafterrecipe.CrafterBookHolder;
import dev.crafterrecipe.CrafterBookSlot;
import dev.crafterrecipe.LockedCrafter;
import dev.crafterrecipe.LockedCrafterRecipe;
import net.minecraft.world.item.component.BundleContents;
import dev.crafterrecipe.CrafterRecipeBookData;
import dev.crafterrecipe.CrafterRecipeBookLoot;
import dev.crafterrecipe.CrafterRecipeBookItems;
import com.google.gson.JsonObject;
import dev.crafterrecipe.CrafterRecipeBookMenu;
import dev.crafterrecipe.CrafterRecipeBookRules;
import dev.crafterrecipe.RecipeBookCloningRecipe;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CrafterMenu;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.CrafterBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.LecternBlockEntity;

/** Game tests for the Crafter Recipe mod. Each failure throws, which the game test framework reports as a failed test. */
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
		CustomData signed = book.get(DataComponents.CUSTOM_DATA);
		if (CrafterRecipeBookData.readAuthor(signed).isEmpty()) throw new IllegalStateException("a signed book should record who signed it");
		if (CrafterRecipeBookData.readGeneration(signed) != 0) throw new IllegalStateException("a freshly signed book is the original (generation 0)");

		CustomData data = book.get(DataComponents.CUSTOM_DATA);
		String[] cells = CrafterRecipeBookData.readCells(data);
		if (!"minecraft:oak_planks".equals(cells[1]) || !"minecraft:oak_planks".equals(cells[4]) || !cells[0].isEmpty()) throw new IllegalStateException("cells were not stored");
		if (!"minecraft:stick".equals(CrafterRecipeBookData.readResult(data))) throw new IllegalStateException("result was not stored");
		if (!menu.grid().isEmpty()) throw new IllegalStateException("signing should consume the grid items");
		if (CrafterRecipeBookData.readResultCount(data) != 4) throw new IllegalStateException("two planks make 4 sticks, the book stored " + CrafterRecipeBookData.readResultCount(data));
		helper.succeed();
	}

	/** rules.json: good values are used, bad values and missing keys give the defaults, and an empty object resets everything. */
	@GameTest
	public void rulesReadFromJson(GameTestHelper helper) {
		try {
			JsonObject json = new JsonObject();
			json.addProperty("max_title_length", 10);
			json.addProperty("max_copy_generation", 3);
			json.addProperty("allow_copying", false);
			json.addProperty("wipe_refunds_original", false);
			CrafterRecipeBookRules.apply(json);
			if (CrafterRecipeBookRules.maxTitleLength() != 10 || CrafterRecipeBookRules.maxCopyGeneration() != 3 || CrafterRecipeBookRules.allowCopying() || CrafterRecipeBookRules.wipeRefundsOriginal()) {
				throw new IllegalStateException("good values should be used");
			}
			if (new RecipeBookCloningRecipe().matches(grid(signedBook(0), new ItemStack(CrafterRecipeBookItems.CRAFTER_RECIPE_BOOK)), helper.getLevel())) {
				throw new IllegalStateException("copying should be off when allow_copying is false");
			}

			JsonObject bad = new JsonObject();
			bad.addProperty("max_title_length", 0);
			bad.addProperty("max_copy_generation", "many");
			bad.addProperty("allow_copying", "yes");
			bad.addProperty("wipe_refunds_original", 5);
			CrafterRecipeBookRules.apply(bad);
			if (CrafterRecipeBookRules.maxTitleLength() != 32 || CrafterRecipeBookRules.maxCopyGeneration() != 1 || !CrafterRecipeBookRules.allowCopying() || !CrafterRecipeBookRules.wipeRefundsOriginal()) {
				throw new IllegalStateException("bad values should give the defaults");
			}
		} finally {
			CrafterRecipeBookRules.apply(new JsonObject());
		}
		helper.succeed();
	}

	/** The forbidden-results tag ships empty, so every recipe can be signed by default. (Banning a result needs a datapack; the client checklist covers that.) */
	@GameTest
	public void forbiddenResultsTagIsEmptyByDefault(GameTestHelper helper) {
		if (new ItemStack(Items.STICK).is(CrafterRecipeBookData.FORBIDDEN_RESULTS)) throw new IllegalStateException("the forbidden results tag should be empty by default");
		Player player = survivalPlayer(helper);
		if (!menuWithSticks(player).sign(player, "")) throw new IllegalStateException("a valid recipe should be signable when nothing is banned");
		helper.succeed();
	}

	/** Step 4: the Crafter's menu gets one extra slot at the end (so vanilla's 46 slots keep their numbers) that takes only a signed book, and shift-click uses it. */
	@GameTest
	public void crafterMenuHasABookSlot(GameTestHelper helper) {
		Player player = survivalPlayer(helper);
		CrafterMenu menu = new CrafterMenu(1, player.getInventory());
		if (menu.slots.size() != 47) throw new IllegalStateException("a Crafter menu has 46 slots and the book slot makes 47, got " + menu.slots.size());
		Slot slot = menu.getSlot(46);
		if (!slot.mayPlace(signedBook(0))) throw new IllegalStateException("the book slot should take a signed book");
		if (slot.mayPlace(new ItemStack(CrafterRecipeBookItems.CRAFTER_RECIPE_BOOK))) throw new IllegalStateException("the book slot should refuse a blank book");
		if (slot.mayPlace(new ItemStack(Items.STICK))) throw new IllegalStateException("the book slot should refuse other items");

		player.getInventory().setItem(0, signedBook(0));
		menu.quickMoveStack(player, 36); // hotbar slot 0
		if (!CrafterRecipeBookData.isSigned(slot.getItem())) throw new IllegalStateException("shift-click should move a signed book into the book slot");
		if (!player.getInventory().getItem(0).isEmpty()) throw new IllegalStateException("the book should have left the hotbar slot");
		menu.quickMoveStack(player, 46);
		if (slot.hasItem()) throw new IllegalStateException("shift-click on the book slot should take the book back out");
		helper.succeed();
	}

	/** Step 6: putting a book in hands back what the Crafter already holds that the book does not allow: a wrong item, and anything in a slot the recipe leaves empty. */
	@GameTest
	public void insertingABookReturnsItemsItDoesNotAllow(GameTestHelper helper) {
		Player player = survivalPlayer(helper);
		CrafterMenu menu = new CrafterMenu(1, player.getInventory());
		menu.getSlot(1).set(new ItemStack(Items.OAK_PLANKS)); // allowed by the stick book (cells 1 and 4)
		menu.getSlot(4).set(new ItemStack(Items.COBBLESTONE)); // wrong item for a plank cell
		menu.getSlot(0).set(new ItemStack(Items.DIRT)); // a cell the recipe leaves empty
		menu.getSlot(46).set(signedBook(0));
		if (!menu.getSlot(1).getItem().is(Items.OAK_PLANKS)) throw new IllegalStateException("the plank in a plank cell should stay");
		if (menu.getSlot(4).hasItem() || menu.getSlot(0).hasItem()) throw new IllegalStateException("the cobblestone and the dirt should have left the Crafter");
		if (!player.getInventory().contains(new ItemStack(Items.COBBLESTONE)) || !player.getInventory().contains(new ItemStack(Items.DIRT))) {
			throw new IllegalStateException("the returned items should be in the player's inventory");
		}
		helper.succeed();
	}

	/** An item put into a slot the book opened (it was closed by hand) goes back to the player when the book is taken out, instead of hiding under the closed slot. */
	@GameTest
	public void removingTheBookReturnsItemsFromHandClosedSlots(GameTestHelper helper) {
		BlockPos pos = new BlockPos(1, 1, 1);
		helper.setBlock(pos, Blocks.CRAFTER);
		CrafterBlockEntity crafter = helper.getBlockEntity(pos, CrafterBlockEntity.class);
		Player player = survivalPlayer(helper);
		CrafterMenu menu = new CrafterMenu(1, player.getInventory(), crafter, new SimpleContainerData(10));
		crafter.setSlotState(1, false); // closed by hand
		CrafterBookSlot book = CrafterBookSlot.of(menu);
		book.set(signedBook(0)); // the stick book needs cell 1, so it opens it
		crafter.setItem(1, new ItemStack(Items.OAK_PLANKS));
		book.set(ItemStack.EMPTY); // the book comes out: cell 1 is closed again
		if (!crafter.getItem(1).isEmpty()) throw new IllegalStateException("the plank should have left the closed slot");
		if (!crafter.isSlotDisabled(1)) throw new IllegalStateException("returning the item must leave the slot closed");
		if (!player.getInventory().contains(new ItemStack(Items.OAK_PLANKS))) throw new IllegalStateException("the plank should be in the player's inventory");
		helper.succeed();
	}

	/** A slot closed by hand opens while a book needs it, and returns to closed when the book is taken out. */
	@GameTest
	public void bookOpensSlotsClosedByHand(GameTestHelper helper) {
		Player player = survivalPlayer(helper);
		CrafterMenu menu = new CrafterMenu(1, player.getInventory());
		menu.setSlotState(1, false); // closed by hand; the stick book needs cell 1
		menu.setSlotState(0, false); // closed by hand; the stick book leaves cell 0 empty
		if (!menu.isSlotDisabled(1)) throw new IllegalStateException("setup: slot 1 should be closed by hand");
		CrafterBookSlot book = CrafterBookSlot.of(menu);
		book.set(signedBook(0));
		if (menu.isSlotDisabled(1)) throw new IllegalStateException("the book needs slot 1, so it must be open");
		if (!menu.isSlotDisabled(0)) throw new IllegalStateException("the book leaves slot 0 empty, so it stays closed");
		menu.setSlotState(0, true);
		if (menu.isSlotDisabled(0)) throw new IllegalStateException("with the book in, an unused slot can still be toggled");
		book.set(ItemStack.EMPTY);
		if (!menu.isSlotDisabled(1)) throw new IllegalStateException("without the book the hand-closed state comes back");
		helper.succeed();
	}

	/**
	 * The result slot preview asks the book slot whether a result may show ({@code allowsResult}; the menu's refresh itself needs a real server menu and player).
	 * With the stick book in, one plank (vanilla's wooden button) is not allowed, the exact two planks give sticks, and a different result is refused.
	 */
	@GameTest
	public void resultPreviewSkipsInBetweenRecipes(GameTestHelper helper) {
		Player player = survivalPlayer(helper);
		CrafterMenu menu = new CrafterMenu(1, player.getInventory());
		CrafterBookSlot book = CrafterBookSlot.of(menu);
		ItemStack stick = new ItemStack(Items.STICK), button = new ItemStack(Items.OAK_BUTTON);
		if (!book.allowsResult(button)) throw new IllegalStateException("without a book the preview is vanilla's: anything shows");
		book.set(signedBook(0));
		menu.getSlot(1).set(new ItemStack(Items.OAK_PLANKS));
		if (book.allowsResult(button) || book.allowsResult(stick)) throw new IllegalStateException("one plank is an in-between step: no result may show");
		menu.getSlot(4).set(new ItemStack(Items.OAK_PLANKS));
		if (!book.allowsResult(stick)) throw new IllegalStateException("the exact layout should show sticks");
		if (book.allowsResult(button)) throw new IllegalStateException("a result that is not the book's must not show");
		helper.succeed();
	}

	/** Shift-clicking the book in gives a disallowed item back, which may land in the very slot the book left; it must survive there. */
	@GameTest
	public void shiftClickingABookInKeepsTheReturnedItem(GameTestHelper helper) {
		Player player = survivalPlayer(helper);
		CrafterMenu menu = new CrafterMenu(1, player.getInventory());
		menu.getSlot(0).set(new ItemStack(Items.DIRT)); // a cell the stick book leaves empty
		player.getInventory().setItem(0, signedBook(0));
		menu.quickMoveStack(player, 36); // hotbar slot 0
		if (!CrafterRecipeBookData.isSigned(CrafterBookSlot.of(menu).getItem())) throw new IllegalStateException("the book should be in the book slot");
		if (count(player, Items.DIRT) != 1) throw new IllegalStateException("the returned dirt should be in the inventory, got " + count(player, Items.DIRT));
		helper.succeed();
	}

	/** With a book, a hopper can fill a recipe cell that had been closed by hand, and does not wait for an empty cell that wants another item. */
	@GameTest
	public void hopperFollowsTheBookNotVanilla(GameTestHelper helper) {
		BlockPos pos = new BlockPos(1, 1, 1);
		helper.setBlock(pos, Blocks.CRAFTER);
		CrafterBlockEntity crafter = helper.getBlockEntity(pos, CrafterBlockEntity.class);
		crafter.setSlotState(1, false); // closed by hand
		ItemStack book = new ItemStack(CrafterRecipeBookItems.CRAFTER_RECIPE_BOOK);
		CrafterRecipeBookData.write(book, new String[] {"", "minecraft:oak_planks", "", "", "minecraft:stick", "", "", "", ""}, "minecraft:stick");
		((CrafterBookHolder) crafter).crafterRecipe$bookContainer().setItem(0, book);
		ItemStack plank = new ItemStack(Items.OAK_PLANKS);
		if (!crafter.canPlaceItem(1, plank)) throw new IllegalStateException("a hopper should fill a hand-closed cell the book needs");
		crafter.setItem(1, plank.copy());
		if (!crafter.canPlaceItem(1, plank)) throw new IllegalStateException("the empty stick cell must not stop more planks");
		helper.succeed();
	}

	/** A signed book offers a recipe preview for its tooltip; a blank one does not. */
	@GameTest
	public void onlySignedBooksHaveAPreview(GameTestHelper helper) {
		if (signedBook(0).getTooltipImage().isEmpty()) throw new IllegalStateException("a signed book should have a recipe preview");
		if (new ItemStack(CrafterRecipeBookItems.CRAFTER_RECIPE_BOOK).getTooltipImage().isPresent()) throw new IllegalStateException("a blank book has nothing to preview");
		helper.succeed();
	}

	/** Step 12: a Crafter and a signed book make a Locked Crafter; its data puts the book in, locked, and breaking it drops a normal book. */
	@GameTest
	public void lockedCrafterKeepsItsBook(GameTestHelper helper) {
		ItemStack locked = new LockedCrafterRecipe().assemble(grid(new ItemStack(Items.CRAFTER), signedBook(0)));
		if (!locked.is(Items.CRAFTER) || !CrafterRecipeBookData.isSigned(LockedCrafter.bookIn(locked))) throw new IllegalStateException("the recipe should give a Crafter carrying the book, got " + locked);
		if (locked.getTooltipImage().isEmpty() || new ItemStack(Items.CRAFTER).getTooltipImage().isPresent()) throw new IllegalStateException("only a Locked Crafter should preview a recipe");
		BlockPos pos = new BlockPos(1, 1, 1);
		helper.setBlock(pos, Blocks.CRAFTER);
		CrafterBlockEntity crafter = helper.getBlockEntity(pos, CrafterBlockEntity.class);
		locked.get(DataComponents.BLOCK_ENTITY_DATA).loadInto(crafter, helper.getLevel().registryAccess()); // what placing it does
		CrafterMenu menu = new CrafterMenu(1, survivalPlayer(helper).getInventory(), crafter, new SimpleContainerData(10));
		CrafterBookSlot slot = CrafterBookSlot.of(menu);
		if (!CrafterRecipeBookData.isSigned(slot.getItem()) || slot.mayPickup(survivalPlayer(helper))) throw new IllegalStateException("the placed Crafter should hold the book and keep it");
		helper.destroyBlock(pos);
		boolean dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(pos)).inflate(2.0))
				.stream().anyMatch(item -> CrafterRecipeBookData.isSigned(item.getItem()) && !CrafterRecipeBookData.isLocked(item.getItem()));
		if (!dropped) throw new IllegalStateException("a normal break should drop an unlocked book");
		helper.succeed();
	}

	/** Step 12: the grindstone takes a Locked Crafter apart into the Crafter and the book. */
	@GameTest
	public void grindstoneUnlocksALockedCrafter(GameTestHelper helper) {
		Player player = survivalPlayer(helper);
		GrindstoneMenu menu = new GrindstoneMenu(0, player.getInventory());
		player.containerMenu = menu;
		ItemStack locked = LockedCrafter.of(signedBook(0));
		locked.set(DataComponents.CUSTOM_NAME, Component.literal("Rail Line"));
		menu.getSlot(GrindstoneMenu.INPUT_SLOT).set(locked);
		if (!"Rail Line".equals(menu.getSlot(GrindstoneMenu.RESULT_SLOT).getItem().getHoverName().getString())) throw new IllegalStateException("the Crafter should keep its name");
		menu.quickMoveStack(player, GrindstoneMenu.RESULT_SLOT);
		if (count(player, Items.CRAFTER) != 1 || count(player, CrafterRecipeBookItems.CRAFTER_RECIPE_BOOK) != 1) throw new IllegalStateException("both the Crafter and the book should come back");
		helper.succeed();
	}

	/** A bundle counts a recipe book or a Locked Crafter as 1 of 64, so it holds many although they never stack. */
	@GameTest
	public void bundleHoldsManyBooksAndLockedCrafters(GameTestHelper helper) {
		var bundle = new BundleContents.Mutable();
		if (bundle.tryInsert(signedBook(0)) != 1 || bundle.tryInsert(signedBook(0)) != 1 || bundle.tryInsert(LockedCrafter.of(signedBook(0))) != 1) {
			throw new IllegalStateException("a bundle should take several books and a Locked Crafter, weight " + bundle.weight());
		}
		helper.succeed();
	}

	/** A book whose result item is gone counts as banned: no book slot takes it, and crafted with a Crafter it gives a banned Locked Crafter, still named "Crafter". */
	@GameTest
	public void bookWithAMissingResultIsBanned(GameTestHelper helper) {
		ItemStack book = signedBook(0);
		String[] cells = CrafterRecipeBookData.readCells(book.get(DataComponents.CUSTOM_DATA));
		cells[0] = "removed_mod:ingredient";
		ItemStack lost = signedBook(0);
		CrafterRecipeBookData.write(lost, cells, "minecraft:stick");
		if (!CrafterRecipeBookData.isBanned(lost.get(DataComponents.CUSTOM_DATA))) throw new IllegalStateException("a book with a missing ingredient should count as banned");
		CrafterRecipeBookData.write(book, CrafterRecipeBookData.readCells(book.get(DataComponents.CUSTOM_DATA)), "removed_mod:thing");
		if (!CrafterRecipeBookData.isBanned(book.get(DataComponents.CUSTOM_DATA))) throw new IllegalStateException("a book with a missing result should count as banned");
		ItemStack crafter = new LockedCrafterRecipe().assemble(grid(new ItemStack(Items.CRAFTER), book));
		if (!CrafterRecipeBookData.isBanned(LockedCrafter.bookIn(crafter).get(DataComponents.CUSTOM_DATA))) throw new IllegalStateException("it should make a banned Locked Crafter, got " + crafter);
		if (!crafter.getHoverName().getString().equals(new ItemStack(Items.CRAFTER).getHoverName().getString())) throw new IllegalStateException("a ban should not change the name, got " + crafter.getHoverName().getString());
		if (book.hasFoil() || crafter.hasFoil() || crafter.getHoverName().getStyle().getColor() == null) throw new IllegalStateException("banned items should show a red name and no glint");
		helper.succeed();
	}

	/** Step 4: a Crafter keeps its book through a save and load, saves nothing for an empty slot, and still has 9 container slots. */
	@GameTest
	public void crafterKeepsItsBookWhenSaved(GameTestHelper helper) {
		var registries = helper.getLevel().registryAccess();
		BlockState state = Blocks.CRAFTER.defaultBlockState();
		CrafterBlockEntity crafter = new CrafterBlockEntity(BlockPos.ZERO, state);
		if (crafter.getContainerSize() != 9) throw new IllegalStateException("the Crafter's container must stay at 9 slots");
		if (crafter.saveWithFullMetadata(registries).contains("crafter_recipe_book")) throw new IllegalStateException("an empty book slot should save nothing");

		((CrafterBookHolder) crafter).crafterRecipe$bookContainer().setItem(0, signedBook(0));
		CompoundTag saved = crafter.saveWithFullMetadata(registries);
		if (!(BlockEntity.loadStatic(BlockPos.ZERO, state, saved, registries) instanceof CrafterBlockEntity loaded)) throw new IllegalStateException("the Crafter should load again");
		ItemStack book = ((CrafterBookHolder) loaded).crafterRecipe$bookContainer().getItem(0);
		if (!CrafterRecipeBookData.isSigned(book) || !"minecraft:stick".equals(CrafterRecipeBookData.readResult(book.get(DataComponents.CUSTOM_DATA)))) {
			throw new IllegalStateException("the book should come back with its recipe, got " + book);
		}
		helper.succeed();
	}

	/** A slot closed by hand, opened by the book and holding an item, is still closed by hand after a save and load. */
	@GameTest
	public void handClosedSlotSurvivesASaveWithAnItem(GameTestHelper helper) {
		var registries = helper.getLevel().registryAccess();
		BlockPos pos = new BlockPos(1, 1, 1);
		helper.setBlock(pos, Blocks.CRAFTER);
		CrafterBlockEntity crafter = helper.getBlockEntity(pos, CrafterBlockEntity.class);
		crafter.setSlotState(1, false); // closed by hand; the stick book needs cell 1
		((CrafterBookHolder) crafter).crafterRecipe$bookContainer().setItem(0, signedBook(0));
		crafter.setItem(1, new ItemStack(Items.OAK_PLANKS));
		CompoundTag saved = crafter.saveWithFullMetadata(registries);
		if (!(BlockEntity.loadStatic(crafter.getBlockPos(), crafter.getBlockState(), saved, registries) instanceof CrafterBlockEntity loaded)) throw new IllegalStateException("the Crafter should load again");
		((CrafterBookHolder) loaded).crafterRecipe$bookContainer().getItems().set(0, ItemStack.EMPTY);
		if (!loaded.isSlotDisabled(1)) throw new IllegalStateException("the hand-closed state should survive the save");
		helper.succeed();
	}

	/** Step 4: breaking a Crafter drops its book. */
	@GameTest
	public void brokenCrafterDropsItsBook(GameTestHelper helper) {
		BlockPos pos = new BlockPos(1, 1, 1);
		helper.setBlock(pos, Blocks.CRAFTER);
		((CrafterBookHolder) helper.getBlockEntity(pos, CrafterBlockEntity.class)).crafterRecipe$bookContainer().setItem(0, signedBook(0));
		helper.destroyBlock(pos);
		BlockPos abs = helper.absolutePos(pos);
		boolean dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(2.0))
				.stream().anyMatch(item -> CrafterRecipeBookData.isSigned(item.getItem()));
		if (!dropped) throw new IllegalStateException("the book should drop when the Crafter is broken");
		helper.succeed();
	}

	private static int count(Player player, Item item) {
		int total = 0;
		for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
			ItemStack stack = player.getInventory().getItem(i);
			if (stack.is(item)) total += stack.getCount();
		}
		return total;
	}

	/** Step 5: with a book in, a Crafter slot takes only exactly the book's item, and a cell the book leaves empty takes nothing but stays open. Without a book it is vanilla. */
	@GameTest
	public void crafterTakesOnlyTheBooksItems(GameTestHelper helper) {
		BlockPos pos = new BlockPos(1, 1, 1);
		helper.setBlock(pos, Blocks.CRAFTER);
		CrafterBlockEntity crafter = helper.getBlockEntity(pos, CrafterBlockEntity.class);
		ItemStack plank = new ItemStack(Items.OAK_PLANKS);
		if (crafter.isSlotDisabled(0) || !crafter.canPlaceItem(0, plank)) throw new IllegalStateException("without a book the Crafter should be vanilla");

		var book = ((CrafterBookHolder) crafter).crafterRecipe$bookContainer();
		book.setItem(0, signedBook(0)); // planks in cells 1 and 4
		if (crafter.isSlotDisabled(0) || crafter.getRedstoneSignal() != 0) throw new IllegalStateException("putting a book in must not close slots or change the comparator signal");
		if (!crafter.canPlaceItem(1, plank)) throw new IllegalStateException("a hopper should be able to put the book's item in its cell");
		if (crafter.canPlaceItem(0, plank)) throw new IllegalStateException("a cell the book leaves empty takes nothing");
		if (crafter.canPlaceItem(1, new ItemStack(Items.STICK))) throw new IllegalStateException("another item does not fit the cell");
		if (crafter.canPlaceItem(1, specialPlank(helper.getLevel()))) throw new IllegalStateException("a named, enchanted plank is not the book's plain plank: the match is exact");

		crafter.setSlotState(1, false); // what the server does with a click packet: ignored for a recipe slot
		book.setItem(0, ItemStack.EMPTY);
		if (crafter.isSlotDisabled(1)) throw new IllegalStateException("a recipe slot cannot be closed while the book is in");
		if (crafter.isSlotDisabled(0) || !crafter.canPlaceItem(0, plank)) throw new IllegalStateException("taking the book out should give vanilla back");
		helper.succeed();
	}

	/** Place a Crafter with a stick book and the given items in cells 1 and 4, power it, and run {@code check} once it has had time to craft. */
	private void powerCrafter(GameTestHelper helper, BlockPos pos, ItemStack cell1, ItemStack cell4, Runnable check) {
		helper.setBlock(pos, Blocks.CRAFTER);
		CrafterBlockEntity crafter = helper.getBlockEntity(pos, CrafterBlockEntity.class);
		((CrafterBookHolder) crafter).crafterRecipe$bookContainer().setItem(0, signedBook(0));
		crafter.setItem(1, cell1);
		crafter.setItem(4, cell4);
		helper.setBlock(pos.above(), Blocks.REDSTONE_BLOCK);
		helper.runAfterDelay(12, check);
	}

	private static boolean droppedStick(GameTestHelper helper, BlockPos pos) {
		return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(pos)).inflate(3.0)).stream().anyMatch(item -> item.getItem().is(Items.STICK));
	}

	/** Step 5: a Crafter with the stick book crafts sticks from exactly its layout. */
	@GameTest
	public void crafterCraftsTheBooksRecipe(GameTestHelper helper) {
		BlockPos pos = new BlockPos(1, 1, 1);
		powerCrafter(helper, pos, new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS), () -> {
			if (!droppedStick(helper, pos)) throw new IllegalStateException("the Crafter should craft sticks from the book's layout");
			helper.succeed();
		});
	}

	/** Step 5: vanilla would craft sticks from a named plank too, but the book wants the plain plank: nothing is crafted and the items stay. */
	@GameTest
	public void crafterRefusesAnItemThatIsNotExactlyTheBooks(GameTestHelper helper) {
		BlockPos pos = new BlockPos(1, 1, 1);
		powerCrafter(helper, pos, new ItemStack(Items.OAK_PLANKS), specialPlank(helper.getLevel()), () -> {
			if (droppedStick(helper, pos)) throw new IllegalStateException("a named plank is not the book's plain plank, so nothing should be crafted");
			if (helper.getBlockEntity(pos, CrafterBlockEntity.class).getItem(4).isEmpty()) throw new IllegalStateException("the planks should still be in the Crafter");
			helper.succeed();
		});
	}

	/** Wiping an original gives back the items it was signed with; wiping a copy gives back nothing (the rule can be turned off). */
	@GameTest
	public void grindstoneReturnsItemsForOriginalsOnly(GameTestHelper helper) {
		Player original = survivalPlayer(helper);
		GrindstoneMenu menu = new GrindstoneMenu(0, original.getInventory());
		original.containerMenu = menu;
		menu.getSlot(GrindstoneMenu.INPUT_SLOT).set(signedBook(0)); // two planks
		menu.getSlot(GrindstoneMenu.RESULT_SLOT).onTake(original, menu.getSlot(GrindstoneMenu.RESULT_SLOT).getItem());
		if (count(original, Items.OAK_PLANKS) != 2) throw new IllegalStateException("wiping an original should return its 2 planks, got " + count(original, Items.OAK_PLANKS));

		Player copy = survivalPlayer(helper);
		GrindstoneMenu copyMenu = new GrindstoneMenu(0, copy.getInventory());
		copy.containerMenu = copyMenu;
		copyMenu.getSlot(GrindstoneMenu.INPUT_SLOT).set(signedBook(1));
		copyMenu.getSlot(GrindstoneMenu.RESULT_SLOT).onTake(copy, copyMenu.getSlot(GrindstoneMenu.RESULT_SLOT).getItem());
		if (count(copy, Items.OAK_PLANKS) != 0) throw new IllegalStateException("wiping a copy should return nothing");

		try {
			JsonObject off = new JsonObject();
			off.addProperty("wipe_refunds_original", false);
			CrafterRecipeBookRules.apply(off);
			Player again = survivalPlayer(helper);
			GrindstoneMenu offMenu = new GrindstoneMenu(0, again.getInventory());
			again.containerMenu = offMenu;
			offMenu.getSlot(GrindstoneMenu.INPUT_SLOT).set(signedBook(0));
			offMenu.getSlot(GrindstoneMenu.RESULT_SLOT).onTake(again, offMenu.getSlot(GrindstoneMenu.RESULT_SLOT).getItem());
			if (count(again, Items.OAK_PLANKS) != 0) throw new IllegalStateException("with wipe_refunds_original off nothing should come back");
		} finally {
			CrafterRecipeBookRules.apply(new JsonObject());
		}
		helper.succeed();
	}

	/** Shift-clicking the result out of a grindstone refunds an original too (vanilla hands onTake an already emptied stack then). */
	@GameTest
	public void grindstoneRefundsOnShiftClick(GameTestHelper helper) {
		Player player = survivalPlayer(helper);
		GrindstoneMenu menu = new GrindstoneMenu(0, player.getInventory());
		player.containerMenu = menu;
		menu.getSlot(GrindstoneMenu.INPUT_SLOT).set(signedBook(0)); // two planks
		menu.quickMoveStack(player, GrindstoneMenu.RESULT_SLOT);
		if (count(player, Items.OAK_PLANKS) != 2) throw new IllegalStateException("shift-clicking the wiped book should return its 2 planks, got " + count(player, Items.OAK_PLANKS));
		helper.succeed();
	}

	/** A signed book alone in a grindstone gives a blank book (no data, no name), and the grindstone slots accept the signed book but not a blank one. */
	@GameTest
	public void grindstoneWipesASignedBook(GameTestHelper helper) {
		Player player = survivalPlayer(helper);
		GrindstoneMenu menu = new GrindstoneMenu(0, player.getInventory());
		ItemStack blank = new ItemStack(CrafterRecipeBookItems.CRAFTER_RECIPE_BOOK);
		if (menu.getSlot(GrindstoneMenu.INPUT_SLOT).mayPlace(blank)) throw new IllegalStateException("a blank book has nothing to wipe");
		if (!menu.getSlot(GrindstoneMenu.INPUT_SLOT).mayPlace(signedBook(0)) || !menu.getSlot(GrindstoneMenu.ADDITIONAL_SLOT).mayPlace(signedBook(0))) {
			throw new IllegalStateException("both input slots should accept a signed book");
		}
		menu.getSlot(GrindstoneMenu.INPUT_SLOT).set(signedBook(0));
		ItemStack result = menu.getSlot(GrindstoneMenu.RESULT_SLOT).getItem();
		if (result.getItem() != CrafterRecipeBookItems.CRAFTER_RECIPE_BOOK) throw new IllegalStateException("the grindstone should give a recipe book, got " + result);
		if (!CrafterRecipeBookData.isBlank(result.get(DataComponents.CUSTOM_DATA)) || result.get(DataComponents.CUSTOM_DATA) != null) throw new IllegalStateException("the result should be a fresh blank book");
		helper.succeed();
	}

	/** Step 3: a blank title names the book "&lt;result item&gt; Recipe Book" (a translatable name, filled in with the result item's name). */
	@GameTest
	public void blankTitleUsesDefaultName(GameTestHelper helper) {
		Player player = survivalPlayer(helper);
		CrafterRecipeBookMenu menu = menuWithSticks(player);
		if (!menu.sign(player, "  ")) throw new IllegalStateException("signing with a blank title should succeed");
		Component name = player.getItemInHand(InteractionHand.MAIN_HAND).get(DataComponents.ITEM_NAME);
		if (name == null || !(name.getContents() instanceof TranslatableContents contents) || !"crafter_recipe.default_name".equals(contents.getKey())) {
			throw new IllegalStateException("a blank title should give the default name, got " + name);
		}
		helper.succeed();
	}

	/** The book can be put on a lectern and in a chiseled bookshelf: those accept only items in their tags (data/minecraft/tags/item). */
	@GameTest
	public void lecternAndBookshelfAcceptTheBook(GameTestHelper helper) {
		var holder = BuiltInRegistries.ITEM.wrapAsHolder(CrafterRecipeBookItems.CRAFTER_RECIPE_BOOK);
		if (!holder.is(ItemTags.LECTERN_BOOKS)) throw new IllegalStateException("the book should be in the lectern_books tag");
		if (!holder.is(ItemTags.BOOKSHELF_BOOKS)) throw new IllegalStateException("the book should be in the bookshelf_books tag");
		helper.succeed();
	}

	/**
	 * A lectern must count the book as its book, blank or signed: its menu closes itself when hasBook is false, which is what happened before the mixin
	 * (the screen opened and closed a tick later).
	 */
	@GameTest
	public void lecternCountsTheBookAsABook(GameTestHelper helper) {
		helper.setBlock(BlockPos.ZERO, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.HAS_BOOK, true));
		LecternBlockEntity lectern = helper.getBlockEntity(BlockPos.ZERO, LecternBlockEntity.class);
		ItemStack signed = new ItemStack(CrafterRecipeBookItems.CRAFTER_RECIPE_BOOK);
		CrafterRecipeBookData.write(signed, new String[] {"minecraft:stick", "", "", "", "", "", "", "", ""}, "minecraft:stick");
		for (ItemStack book : List.of(new ItemStack(CrafterRecipeBookItems.CRAFTER_RECIPE_BOOK), signed)) {
			lectern.setBook(book);
			if (!lectern.hasBook()) throw new IllegalStateException("the lectern should count the recipe book as a book");
		}
		lectern.setBook(ItemStack.EMPTY);
		if (lectern.hasBook()) throw new IllegalStateException("an empty lectern should have no book");
		helper.succeed();
	}

	/** An oak plank with a custom name and Sharpness 3: more than its id, so the book has to store it in full. */
	private static ItemStack specialPlank(ServerLevel level) {
		ItemStack plank = new ItemStack(Items.OAK_PLANKS);
		plank.set(DataComponents.CUSTOM_NAME, Component.literal("Special Plank"));
		Holder<Enchantment> sharpness = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS);
		plank.enchant(sharpness, 3);
		return plank;
	}

	/** Items with a name and enchantments are stored in full when signing, shown that way in a signed book's grid, and plain items stay plain. */
	@GameTest
	public void signingStoresNamesAndEnchantments(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Player player = survivalPlayer(helper);
		CrafterRecipeBookMenu menu = menuWithSticks(player);
		menu.grid().setItem(1, specialPlank(level));
		if (!menu.sign(player, "")) throw new IllegalStateException("signing should succeed with a named, enchanted item in the grid");

		CustomData data = player.getItemInHand(InteractionHand.MAIN_HAND).get(DataComponents.CUSTOM_DATA);
		ItemStack[] stacks = CrafterRecipeBookData.readStacks(data, level.registryAccess());
		Component name = stacks[1].get(DataComponents.CUSTOM_NAME);
		if (name == null || !"Special Plank".equals(name.getString())) throw new IllegalStateException("the custom name should be stored, got " + name);
		Holder<Enchantment> sharpness = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS);
		if (stacks[1].getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).getLevel(sharpness) != 3) throw new IllegalStateException("the enchantment should be stored");
		if (stacks[4].getItem() != Items.OAK_PLANKS || !stacks[4].getComponentsPatch().isEmpty()) throw new IllegalStateException("a plain item should stay plain");
		if (!stacks[0].isEmpty()) throw new IllegalStateException("an empty cell should stay empty");

		// Opening the signed book shows the same items in its grid.
		CrafterRecipeBookMenu view = new CrafterRecipeBookMenu(2, player.getInventory(), InteractionHand.MAIN_HAND.ordinal());
		if (view.grid().getItem(1).get(DataComponents.CUSTOM_NAME) == null) throw new IllegalStateException("the signed book's grid should show the stored name");
		helper.succeed();
	}

	/** A book signed with plain ids only (no stored stacks) still reads back as plain items. */
	@GameTest
	public void plainRecipesReadBackAsPlainItems(GameTestHelper helper) {
		ItemStack[] stacks = CrafterRecipeBookData.readStacks(signedBook(0).get(DataComponents.CUSTOM_DATA), helper.getLevel().registryAccess());
		if (stacks[1].getItem() != Items.OAK_PLANKS || stacks[4].getItem() != Items.OAK_PLANKS) throw new IllegalStateException("the planks should read back");
		if (!stacks[0].isEmpty() || !stacks[8].isEmpty()) throw new IllegalStateException("empty cells should read back empty");
		helper.succeed();
	}

	/** A signed book of the given generation, signed by "Alex", with a stick recipe (two oak planks). */
	private static ItemStack signedBook(int generation) {
		ItemStack book = new ItemStack(CrafterRecipeBookItems.CRAFTER_RECIPE_BOOK);
		CrafterRecipeBookData.write(book, new String[] {"", "minecraft:oak_planks", "", "", "minecraft:oak_planks", "", "", "", ""}, "minecraft:stick");
		CrafterRecipeBookData.writeSignature(book, "Alex", generation);
		return book;
	}

	private static CraftingInput grid(ItemStack... stacks) {
		List<ItemStack> cells = new ArrayList<>(Collections.nCopies(9, ItemStack.EMPTY));
		for (int i = 0; i < stacks.length; i++) cells.set(i, stacks[i]);
		return CraftingInput.of(3, 3, cells);
	}

	/** Copying: a signed book plus Writable Books gives that many copies one generation older, with the recipe and author kept, and the original stays. */
	@GameTest
	public void signedBookCanBeCopied(GameTestHelper helper) {
		RecipeBookCloningRecipe recipe = new RecipeBookCloningRecipe();
		CraftingInput input = grid(signedBook(0), new ItemStack(CrafterRecipeBookItems.CRAFTER_RECIPE_BOOK));
		if (!recipe.matches(input, helper.getLevel())) throw new IllegalStateException("a signed book and a blank recipe book should match");

		ItemStack copy = recipe.assemble(input);
		if (copy.getCount() != 1) throw new IllegalStateException("one craft gives one copy, got " + copy.getCount());
		CustomData data = copy.get(DataComponents.CUSTOM_DATA);
		if (CrafterRecipeBookData.readGeneration(data) != 1) throw new IllegalStateException("a copy of the original is generation 1");
		if (!"Alex".equals(CrafterRecipeBookData.readAuthor(data))) throw new IllegalStateException("the copy should keep the author");
		if (CrafterRecipeBookData.filledCells(data) != 2 || !"minecraft:stick".equals(CrafterRecipeBookData.readResult(data))) throw new IllegalStateException("the copy should keep the recipe");

		var remaining = recipe.getRemainingItems(input);
		if (remaining.get(0).getItem() != CrafterRecipeBookItems.CRAFTER_RECIPE_BOOK || remaining.get(0).getCount() != 1) throw new IllegalStateException("the original should stay");
		helper.succeed();
	}

	/**
	 * A copy of a copy cannot be copied, two blank books cannot be used at once (the book does not stack), a Writable Book is not the material,
	 * and nothing but the signed book and one blank recipe book may be in the grid.
	 */
	@GameTest
	public void onlyTheRightBooksCanBeCopied(GameTestHelper helper) {
		RecipeBookCloningRecipe recipe = new RecipeBookCloningRecipe();
		ItemStack blank = new ItemStack(CrafterRecipeBookItems.CRAFTER_RECIPE_BOOK);
		if (!recipe.matches(grid(signedBook(1), blank), helper.getLevel())) throw new IllegalStateException("a copy of the original can still be copied");
		if (recipe.matches(grid(signedBook(2), blank), helper.getLevel())) throw new IllegalStateException("a copy of a copy must not be copied");
		if (recipe.matches(grid(blank, blank.copy()), helper.getLevel())) throw new IllegalStateException("two blank books have nothing to copy");
		if (recipe.matches(grid(signedBook(0)), helper.getLevel())) throw new IllegalStateException("copying needs a blank recipe book");
		if (recipe.matches(grid(signedBook(0), new ItemStack(Items.WRITABLE_BOOK)), helper.getLevel())) throw new IllegalStateException("a writable book is not the material");
		if (recipe.matches(grid(signedBook(0), blank, blank.copy()), helper.getLevel())) throw new IllegalStateException("only one blank book per copy");
		if (recipe.matches(grid(signedBook(0), blank, new ItemStack(Items.STICK)), helper.getLevel())) throw new IllegalStateException("other items in the grid must not match");
		if (recipe.matches(grid(signedBook(0), signedBook(0), blank), helper.getLevel())) throw new IllegalStateException("two signed books must not match");
		helper.succeed();
	}

	/** The lectern's comparator signal is the number of filled recipe cells: 0 for a blank book, 1 to 9 for a signed one. */
	@GameTest
	public void lecternSignalCountsFilledCells(GameTestHelper helper) {
		helper.setBlock(BlockPos.ZERO, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.HAS_BOOK, true));
		LecternBlockEntity lectern = helper.getBlockEntity(BlockPos.ZERO, LecternBlockEntity.class);

		lectern.setBook(new ItemStack(CrafterRecipeBookItems.CRAFTER_RECIPE_BOOK));
		if (lectern.getRedstoneSignal() != 0) throw new IllegalStateException("a blank book should give 0, got " + lectern.getRedstoneSignal());

		ItemStack two = new ItemStack(CrafterRecipeBookItems.CRAFTER_RECIPE_BOOK);
		CrafterRecipeBookData.write(two, new String[] {"", "minecraft:oak_planks", "", "", "minecraft:oak_planks", "", "", "", ""}, "minecraft:stick");
		lectern.setBook(two);
		if (lectern.getRedstoneSignal() != 2) throw new IllegalStateException("two filled cells should give 2, got " + lectern.getRedstoneSignal());

		ItemStack nine = new ItemStack(CrafterRecipeBookItems.CRAFTER_RECIPE_BOOK);
		String[] all = new String[9];
		Arrays.fill(all, "minecraft:stick");
		CrafterRecipeBookData.write(nine, all, "minecraft:stick");
		lectern.setBook(nine);
		if (lectern.getRedstoneSignal() != 9) throw new IllegalStateException("nine filled cells should give 9, got " + lectern.getRedstoneSignal());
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

	/** Loot: a signed book is built from a crafting recipe's own layout (the hopper's chest sits in the middle cell), with no signer; or from an explicit layout. */
	@GameTest
	public void lootBookFollowsTheRecipe(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ItemStack book = CrafterRecipeBookLoot.bookFor(level, Identifier.withDefaultNamespace("hopper"), "", 1);
		var data = book.get(DataComponents.CUSTOM_DATA);
		if (!CrafterRecipeBookData.isSigned(book)) throw new IllegalStateException("the loot book should be signed");
		if (!"minecraft:hopper".equals(CrafterRecipeBookData.readResult(data))) throw new IllegalStateException("the book should make a hopper");
		if (CrafterRecipeBookData.readGeneration(data) != 1) throw new IllegalStateException("a found book is a copy, never an original");
		if (!CrafterRecipeBookData.readAuthor(data).isEmpty()) throw new IllegalStateException("a found book has no signer");
		if (!CrafterRecipeBookData.readStacks(data, level.registryAccess())[4].is(Items.CHEST)) throw new IllegalStateException("the hopper has its chest in the middle cell");
		if (!CrafterRecipeBookLoot.bookFor(level, Identifier.withDefaultNamespace("no_such_recipe"), "", 1).isEmpty()) throw new IllegalStateException("an unknown recipe gives no book");

		// A special recipe has no fixed layout, so its layout is given: three gunpowder and a paper make rockets, and wiping the original returns exactly those four items.
		ItemStack rocket = CrafterRecipeBookLoot.bookForCells(level, List.of("minecraft:gunpowder", "minecraft:paper", "minecraft:gunpowder", "", "minecraft:gunpowder", "", "", "", ""), "", 0);
		var rocketData = rocket.get(DataComponents.CUSTOM_DATA);
		if (!"minecraft:firework_rocket".equals(CrafterRecipeBookData.readResult(rocketData))) throw new IllegalStateException("the cells should make firework rockets");
		if (CrafterRecipeBookData.readResultCount(rocketData) != 3) throw new IllegalStateException("the rocket recipe makes 3");
		int items = 0;
		for (ItemStack stack : CrafterRecipeBookData.readStacks(rocketData, level.registryAccess())) if (!stack.isEmpty()) items++;
		if (items != 4) throw new IllegalStateException("the rocket book holds 3 gunpowder and a paper, got " + items + " items");
		if (!CrafterRecipeBookLoot.bookForCells(level, List.of("minecraft:stick", "", "", "", "", "", "", "", ""), "", 0).isEmpty()) throw new IllegalStateException("a layout no recipe matches gives no book");
		helper.succeed();
	}

	/** One roll of a loot table. Take the random source from one {@code RandomSource.create(...)} and reuse it: seeds 0, 1, 2... give correlated first values and would not spread over the table. */
	private static List<ItemStack> roll(ServerLevel level, ResourceKey<LootTable> key, RandomSource random, boolean chest) {
		LootParams.Builder params = new LootParams.Builder(level);
		if (chest) params.withParameter(LootContextParams.ORIGIN, Vec3.ZERO);
		return level.getServer().reloadableRegistries().getLootTable(key).getRandomItems(params.create(chest ? LootContextParamSets.CHEST : LootContextParamSets.EMPTY), random);
	}

	private static ResourceKey<LootTable> lootKey(String path) {
		return ResourceKey.create(Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath("crafter_recipe", path));
	}

	/** Loot: the list of found books gives every one of its 19 recipes (a wrong recipe id would be missing), always as signed originals without a signer. */
	@GameTest
	public void foundBooksTableGivesEveryRecipe(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		HashSet<String> results = new HashSet<>();
		RandomSource random = RandomSource.create(20261202L);
		for (int i = 0; i < 4000; i++) {
			for (ItemStack found : roll(level, lootKey("books/found"), random, false)) {
				var data = found.get(DataComponents.CUSTOM_DATA);
				if (!CrafterRecipeBookData.isSigned(found) || CrafterRecipeBookData.readGeneration(data) != 0 || !CrafterRecipeBookData.readAuthor(data).isEmpty()) {
					throw new IllegalStateException("a found book must be a signed original without a signer, got signed=" + CrafterRecipeBookData.isSigned(found) + " generation=" + CrafterRecipeBookData.readGeneration(data)
						+ " author=\"" + CrafterRecipeBookData.readAuthor(data) + "\" custom_data=" + data + " (roll " + i + ")");
				}
				results.add(CrafterRecipeBookData.readResult(data));
			}
		}
		if (results.size() != 19) throw new IllegalStateException("expected books for 19 different results, got " + results.size() + ": " + results);
		helper.succeed();
	}

	/** Loot: a mineshaft chest has a book about one time in twenty (the chance is in the loot table), and the vanilla mineshaft table now includes that pool. */
	@GameTest
	public void mineshaftLootHasRareBooks(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		int own = 0, vanilla = 0, rolls = 4000;
		RandomSource random = RandomSource.create(20261203L);
		for (int i = 0; i < rolls; i++) {
			if (roll(level, lootKey("chests/mineshaft_books"), random, true).stream().anyMatch(CrafterRecipeBookData::isSigned)) own++;
			if (roll(level, BuiltInLootTables.ABANDONED_MINESHAFT, random, true).stream().anyMatch(CrafterRecipeBookData::isSigned)) vanilla++;
		}
		if (own < rolls * 3 / 100 || own > rolls * 8 / 100) {
			throw new IllegalStateException("the books should show up about 5% of the time, got " + own + " of " + rolls + "; table items: " + roll(level, lootKey("books/found"), random, false));
		}
		if (vanilla == 0) throw new IllegalStateException("the vanilla mineshaft table should include our book pool");
		helper.succeed();
	}

	/** Loot: village house chests have a book about three times in a hundred, in the own table and in the vanilla tables of every house type. */
	@GameTest
	public void villageChestsHaveRareBooks(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		RandomSource random = RandomSource.create(20261204L);
		int own = 0, rolls = 4000;
		for (int i = 0; i < rolls; i++) {
			if (roll(level, lootKey("chests/village_books"), random, true).stream().anyMatch(CrafterRecipeBookData::isSigned)) own++;
		}
		if (own < rolls * 15 / 1000 || own > rolls * 5 / 100) {
			throw new IllegalStateException("the books should show up about 3% of the time, got " + own + " of " + rolls);
		}
		for (var key : java.util.List.of(BuiltInLootTables.VILLAGE_ARMORER, BuiltInLootTables.VILLAGE_TEMPLE, BuiltInLootTables.VILLAGE_PLAINS_HOUSE, BuiltInLootTables.VILLAGE_DESERT_HOUSE)) {
			int found = 0;
			for (int i = 0; i < rolls * 2; i++) {
				if (roll(level, key, random, true).stream().anyMatch(CrafterRecipeBookData::isSigned)) found++;
			}
			if (found == 0) throw new IllegalStateException("the vanilla table " + key.identifier() + " should include our book pool");
		}
		helper.succeed();
	}
}
