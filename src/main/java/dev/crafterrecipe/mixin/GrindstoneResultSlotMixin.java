package dev.crafterrecipe.mixin;

import dev.crafterrecipe.CrafterRecipeBookData;
import dev.crafterrecipe.CrafterRecipeBookRules;
import dev.crafterrecipe.LockedCrafter;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Wiping an ORIGINAL signed book (generation 0) in a grindstone gives the player back the items that were signed into it, exactly as they were (names and
 * enchantments included). Signing took them, so the original is where they are; wiping returns them once and the book is blank. A copy (generation 1 or more)
 * holds only the recipe, never the items, so wiping a copy returns nothing: that is what stops anyone from getting the items twice. The rule can be switched
 * off with "wipe_refunds_original" in rules.json. The slot is GrindstoneMenu's anonymous result slot ($4); this runs when the player takes the result,
 * before vanilla clears the inputs, so the book is still in its slot.
 */
@Mixin(targets = "net.minecraft.world.inventory.GrindstoneMenu$4")
public abstract class GrindstoneResultSlotMixin {
	@Inject(method = "onTake", at = @At("HEAD"))
	private void crafterRecipe$refundOriginal(Player player, ItemStack taken, CallbackInfo ci) {
		// Only the inputs say what was wiped: on a shift-click the taken stack is already moved away and empty here.
		if (player.level().isClientSide() || !(player.containerMenu instanceof GrindstoneMenu menu)) return;
		ItemStack first = menu.getSlot(GrindstoneMenu.INPUT_SLOT).getItem(), second = menu.getSlot(GrindstoneMenu.ADDITIONAL_SLOT).getItem();
		ItemStack stored = LockedCrafter.loneBookIn(first, second);
		if (!stored.isEmpty()) player.getInventory().placeItemBackInInventory(stored, Prediction.SERVER_ONLY);
		if (!CrafterRecipeBookRules.wipeRefundsOriginal()) return;
		ItemStack book = CrafterRecipeBookData.loneSignedBook(first, second);
		var data = book.get(DataComponents.CUSTOM_DATA);
		if (book.isEmpty() || CrafterRecipeBookData.readGeneration(data) != 0) return;
		for (ItemStack item : CrafterRecipeBookData.readStacks(data, player.level().registryAccess())) {
			// Server only (the client was ruled out above), so the change is not predicted by the client: the server's inventory update tells it.
			if (!item.isEmpty()) player.getInventory().placeItemBackInInventory(item, Prediction.SERVER_ONLY);
		}
	}
}
