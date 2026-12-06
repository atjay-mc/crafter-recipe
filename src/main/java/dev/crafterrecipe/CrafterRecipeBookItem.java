package dev.crafterrecipe;

import java.util.Optional;
import java.util.function.BooleanSupplier;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** The Crafter Recipe Book. Using it opens its menu: editable when blank, a read-only view once signed. (Its tooltip lines are added on the client, in CrafterRecipeBookClient.) */
public class CrafterRecipeBookItem extends Item {
	/** Whether hovering a signed book shows its recipe. The player's setting: the client replaces this, and a server never asks. */
	public static BooleanSupplier previewEnabled = () -> true;

	/** The recipe picture under a signed book's tooltip; drawn by the client. */
	public record Preview(ItemStack book) implements TooltipComponent {}

	public CrafterRecipeBookItem(Properties properties) {
		super(properties);
	}

	@Override
	public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
		return previewEnabled.getAsBoolean() && CrafterRecipeBookData.isSigned(stack) ? Optional.of(new Preview(stack)) : Optional.empty();
	}

	/** A book is only locked inside its Locked Crafter: a copy that reaches a player (creative middle click) is a normal book. */
	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
		if (CrafterRecipeBookData.isLocked(stack)) CrafterRecipeBookData.setLocked(stack, false);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (player instanceof ServerPlayer serverPlayer) serverPlayer.openMenu(new Provider(hand));
		return InteractionResult.SUCCESS;
	}

	private record Provider(InteractionHand hand) implements ExtendedMenuProvider<Integer> {
		@Override
		public Component getDisplayName() {
			return Component.translatable("item.crafter_recipe.recipe_book");
		}

		@Override
		public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
			return new CrafterRecipeBookMenu(containerId, inventory, hand.ordinal());
		}

		@Override
		public Integer getScreenOpeningData(ServerPlayer player) {
			return hand.ordinal();
		}
	}
}
