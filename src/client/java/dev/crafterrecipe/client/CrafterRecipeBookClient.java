package dev.crafterrecipe.client;

import dev.crafterrecipe.CrafterRecipeBookData;
import dev.crafterrecipe.CrafterRecipeBookItems;
import dev.crafterrecipe.CrafterRecipeBookMenus;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;

public class CrafterRecipeBookClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		// MenuScreens.register is made accessible by crafter_recipe.classtweaker (Fabric's own tweaker is not transitive).
		MenuScreens.register(CrafterRecipeBookMenus.BOOK, CrafterRecipeBookScreen::new);

		// As a written book does: "By <player>", then "Original", "Copy of original" or "Copy of a copy", in grey. A blank book has neither line.
		// (Item.appendHoverText is deprecated in 26.3, and the build fails on warnings; this is the event Fabric offers instead.)
		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
			if (stack.getItem() != CrafterRecipeBookItems.CRAFTER_RECIPE_BOOK) return;
			var data = stack.get(DataComponents.CUSTOM_DATA);
			String author = CrafterRecipeBookData.readAuthor(data);
			if (author.isEmpty()) return;
			lines.add(Component.translatable("crafter_recipe.by_author", author).withStyle(ChatFormatting.GRAY));
			int generation = Math.min(CrafterRecipeBookData.readGeneration(data), 2);
			lines.add(Component.translatable("crafter_recipe.generation." + generation).withStyle(ChatFormatting.GRAY));
		});
	}
}
