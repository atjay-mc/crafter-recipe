package dev.crafterrecipe;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

public class CrafterRecipeBook implements ModInitializer {
	public static final String MOD_ID = "crafter_recipe";
	public static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		CrafterRecipeBookItems.init();
		CrafterRecipeBookMenus.init();
		CrafterRecipeBookRecipes.init();
		CrafterRecipeBookRules.init();
		CrafterRecipeBookLoot.init();
		LockedCrafter.init();

		PayloadTypeRegistry.serverboundPlay().register(SignBookPayload.TYPE, SignBookPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(SignBookPayload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			if (player.containerMenu instanceof CrafterRecipeBookMenu menu && menu.sign(player, payload.title())) player.closeContainer();
		});
		PayloadTypeRegistry.clientboundPlay().register(BundleRulePayload.TYPE, BundleRulePayload.CODEC);
		ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) -> ServerPlayNetworking.send(player, new BundleRulePayload(CrafterRecipeBookRules.booksPerBundle())));
		LOGGER.info("Crafter Recipe loaded");
	}
}
