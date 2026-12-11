package dev.crafterrecipe.client;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.crafterrecipe.BundleRulePayload;
import dev.crafterrecipe.CrafterRecipeBookData;
import dev.crafterrecipe.CrafterRecipeBookItem;
import dev.crafterrecipe.CrafterRecipeBookMenu;
import dev.crafterrecipe.CrafterRecipeBookMenus;
import dev.crafterrecipe.CrafterRecipeBookRules;
import dev.crafterrecipe.LockedCrafter;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public class CrafterRecipeBookClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		// Screens are in a client registry, keyed like the menu types (MenuScreens.register itself is private).
		MenuScreens.ScreenConstructor<CrafterRecipeBookMenu, CrafterRecipeBookScreen> screen = CrafterRecipeBookScreen::new;
		Registry.register(BuiltInClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(CrafterRecipeBookMenus.BOOK), screen);
		CrafterRecipeBookConfig.load();
		CrafterRecipeBookStyle.init();
		BannedBookProperty.init();
		ClientPlayNetworking.registerGlobalReceiver(BundleRulePayload.TYPE, (payload, context) -> CrafterRecipeBookRules.setBooksPerBundle(payload.booksPerBundle()));

		// The recipe preview under a signed book's tooltip, switched in Mod Menu or with /crafterrecipe preview on|off.
		CrafterRecipeBookItem.previewEnabled = CrafterRecipeBookConfig::preview;
		ClientTooltipComponentCallback.EVENT.register(data -> data instanceof CrafterRecipeBookItem.Preview preview ? new RecipePreviewTooltip(preview.book()) : null);
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> dispatcher.register(ClientCommands.literal("crafterrecipe")
				.then(ClientCommands.literal("preview").then(previewSwitch("on", true)).then(previewSwitch("off", false)))));

		// As a written book does: "By <player>" in grey, then "Original", "Copy of original" or "Copy of a copy" (blue by default). A blank book has neither line.
		// (Item.appendHoverText is deprecated, and the build fails on warnings; this is the event Fabric offers instead.)
		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
			if (!CrafterRecipeBookData.isSigned(stack)) {
				// A Locked Crafter item says what it makes, as its book would.
				ItemStack carried = LockedCrafter.bookIn(stack);
				if (!carried.isEmpty()) {
					// The blue tab name a plain Crafter shows in creative search, which vanilla does not add to a Crafter with data of its own.
					lines.add(1, Component.translatable("crafter_recipe.locked_category").withStyle(ChatFormatting.BLUE));
					addRecipe(lines, carried.get(DataComponents.CUSTOM_DATA));
				}
				return;
			}
			var data = stack.get(DataComponents.CUSTOM_DATA);
			// A book found in the world (loot) has no signer, so the "By" line is only there when a player signed it.
			String author = CrafterRecipeBookData.readAuthor(data);
			if (!author.isEmpty()) lines.add(Component.translatable("crafter_recipe.by_author", author).withStyle(ChatFormatting.GRAY));
			int generation = Math.min(CrafterRecipeBookData.readGeneration(data), 2);
			lines.add(Component.translatable("crafter_recipe.generation." + generation).withColor(CrafterRecipeBookStyle.Colour.GENERATION.rgb()));
			if (CrafterRecipeBookData.isLocked(stack)) lines.add(Component.translatable("crafter_recipe.locked").withStyle(ChatFormatting.GRAY));
			addRecipe(lines, data);
			var result = CrafterRecipeBookData.stackOf(CrafterRecipeBookData.readResult(data));
			// A paragraph about the result item, if a language file has one under "crafter_recipe.lore.<namespace>.<item>" (for example crafter_recipe.lore.minecraft.stick).
			// Any resource pack or mod can add entries, so the lore is data, not code.
			String loreKey = "crafter_recipe.lore." + CrafterRecipeBookData.readResult(data).replace(':', '.');
			if (!result.isEmpty() && Language.getInstance().has(loreKey)) {
				lines.add(Component.translatable(loreKey).withColor(CrafterRecipeBookStyle.Colour.LORE.rgb()).withStyle(ChatFormatting.ITALIC));
			}
		});
	}

	/**
	 * "Banned recipe" if it is (banned after signing: the book keeps the recipe, but it does nothing), then what it makes, for example
	 * "Makes 4× Oak Planks" (books signed before the count was stored have none and show no line).
	 */
	private static void addRecipe(List<Component> lines, CustomData data) {
		if (CrafterRecipeBookData.isBanned(data)) lines.add(Component.translatable("crafter_recipe.banned").withColor(CrafterRecipeBookStyle.Colour.BANNED.rgb()));
		int count = CrafterRecipeBookData.readResultCount(data);
		ItemStack result = CrafterRecipeBookData.stackOf(CrafterRecipeBookData.readResult(data));
		if (count > 0 && !result.isEmpty()) lines.add(Component.translatable("crafter_recipe.makes", count, result.getHoverName()).withColor(CrafterRecipeBookStyle.Colour.MAKES.rgb()));
	}

	private static LiteralArgumentBuilder<FabricClientCommandSource> previewSwitch(String word, boolean on) {
		return ClientCommands.literal(word).executes(command -> {
			CrafterRecipeBookConfig.setPreview(on);
			command.getSource().sendFeedback(Component.translatable("crafter_recipe.preview." + word));
			return 1;
		});
	}
}
