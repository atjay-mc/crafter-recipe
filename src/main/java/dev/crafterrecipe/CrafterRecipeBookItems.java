package dev.crafterrecipe;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * The mod's registered items. The Crafter Recipe Book is one real item (stack size 1, shown as a book); its recipe is stored by {@link CrafterRecipeBookData}.
 * The item registers when this class loads (the static field); {@link #init()} forces that and adds the creative tab entry.
 */
public final class CrafterRecipeBookItems {
	public static final Item CRAFTER_RECIPE_BOOK = register("recipe_book");

	private CrafterRecipeBookItems() {}

	private static Item register(String name) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(CrafterRecipeBook.MOD_ID, name));
		return Registry.register(BuiltInRegistries.ITEM, key, new CrafterRecipeBookItem(new Item.Properties().setId(key).stacksTo(1)));
	}

	/** Call once from the mod entrypoint: loads this class (which registers the item) and lists it in the Tools and Utilities tab, after the book and quill. */
	public static void init() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(output -> output.insertAfter(Items.WRITABLE_BOOK, CRAFTER_RECIPE_BOOK));
	}
}
