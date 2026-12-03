package dev.crafterrecipe;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.inventory.MenuType;

/**
 * The mod's registered menu types. Vanilla's MenuType constructor is private, so the book menu uses Fabric's ExtendedMenuType,
 * which also sends the opening data (the hand holding the book) to the client.
 */
public final class CrafterRecipeBookMenus {
	public static final ExtendedMenuType<CrafterRecipeBookMenu, Integer> BOOK = register("recipe_book",
			new ExtendedMenuType<>(CrafterRecipeBookMenu::new, ByteBufCodecs.VAR_INT));

	private CrafterRecipeBookMenus() {}

	private static <T extends MenuType<?>> T register(String name, T type) {
		ResourceKey<MenuType<?>> key = ResourceKey.create(Registries.MENU, Identifier.fromNamespaceAndPath(CrafterRecipeBook.MOD_ID, name));
		return Registry.register(BuiltInRegistries.MENU, key, type);
	}

	/** Call once from the mod entrypoint: loads this class, which registers the menu type. */
	public static void init() {}
}
