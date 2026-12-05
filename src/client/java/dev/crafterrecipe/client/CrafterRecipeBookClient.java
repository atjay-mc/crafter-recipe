package dev.crafterrecipe.client;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.crafterrecipe.CrafterRecipeBookData;
import dev.crafterrecipe.CrafterRecipeBookItem;
import dev.crafterrecipe.CrafterRecipeBookMenus;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.component.DataComponents;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;

public class CrafterRecipeBookClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		// MenuScreens.register is made accessible by crafter_recipe.classtweaker (Fabric's own tweaker is not transitive).
		MenuScreens.register(CrafterRecipeBookMenus.BOOK, CrafterRecipeBookScreen::new);
		CrafterRecipeBookConfig.load();
		CrafterRecipeBookStyle.init();

		// The recipe preview under a signed book's tooltip, switched in Mod Menu or with /crafterrecipe preview on|off.
		CrafterRecipeBookItem.previewEnabled = CrafterRecipeBookConfig::preview;
		ClientTooltipComponentCallback.EVENT.register(data -> data instanceof CrafterRecipeBookItem.Preview preview ? new RecipePreviewTooltip(preview.book()) : null);
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> dispatcher.register(ClientCommands.literal("crafterrecipe")
				.then(ClientCommands.literal("preview").then(previewSwitch("on", true)).then(previewSwitch("off", false)))));

		// As a written book does: "By <player>" in grey, then "Original", "Copy of original" or "Copy of a copy" (blue by default). A blank book has neither line.
		// (Item.appendHoverText is deprecated in 26.3, and the build fails on warnings; this is the event Fabric offers instead.)
		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
			if (!CrafterRecipeBookData.isSigned(stack)) return;
			var data = stack.get(DataComponents.CUSTOM_DATA);
			// A book found in the world (loot) has no signer, so the "By" line is only there when a player signed it.
			String author = CrafterRecipeBookData.readAuthor(data);
			if (!author.isEmpty()) lines.add(Component.translatable("crafter_recipe.by_author", author).withStyle(ChatFormatting.GRAY));
			int generation = Math.min(CrafterRecipeBookData.readGeneration(data), 2);
			lines.add(Component.translatable("crafter_recipe.generation." + generation).withColor(CrafterRecipeBookStyle.Colour.GENERATION.rgb()));
			// A recipe whose result was banned (data/crafter_recipe/tags/item/forbidden_results.json) after signing: the book keeps it, but it does nothing.
			if (CrafterRecipeBookData.isBanned(data)) lines.add(Component.translatable("crafter_recipe.banned").withStyle(ChatFormatting.RED));
			// What the recipe makes, for example "Makes 4× Oak Planks" (books signed before the count was stored have none and show no line).
			int count = CrafterRecipeBookData.readResultCount(data);
			var result = CrafterRecipeBookData.stackOf(CrafterRecipeBookData.readResult(data));
			if (count > 0 && !result.isEmpty()) lines.add(Component.translatable("crafter_recipe.makes", count, result.getHoverName()).withColor(CrafterRecipeBookStyle.Colour.MAKES.rgb()));
			// A paragraph about the result item, if a language file has one under "crafter_recipe.lore.<namespace>.<item>" (for example crafter_recipe.lore.minecraft.stick).
			// Any resource pack or mod can add entries, so the lore is data, not code.
			String loreKey = "crafter_recipe.lore." + CrafterRecipeBookData.readResult(data).replace(':', '.');
			if (!result.isEmpty() && Language.getInstance().has(loreKey)) {
				lines.add(Component.translatable(loreKey).withColor(CrafterRecipeBookStyle.Colour.LORE.rgb()).withStyle(ChatFormatting.ITALIC));
			}
		});
	}

	private static LiteralArgumentBuilder<FabricClientCommandSource> previewSwitch(String word, boolean on) {
		return ClientCommands.literal(word).executes(command -> {
			CrafterRecipeBookConfig.setPreview(on);
			command.getSource().sendFeedback(Component.translatable("crafter_recipe.preview." + word));
			return 1;
		});
	}
}
