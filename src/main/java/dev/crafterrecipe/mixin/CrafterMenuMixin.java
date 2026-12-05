package dev.crafterrecipe.mixin;

import dev.crafterrecipe.CrafterBookContainer;
import dev.crafterrecipe.CrafterBookHolder;
import dev.crafterrecipe.CrafterBookSlot;
import dev.crafterrecipe.CrafterRecipeBookData;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CrafterMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Adds the book slot as the last slot of the Crafter's menu (index 46: 9 crafting + 36 inventory + 1 result come first, so vanilla's numbers stay).
 * On the server the slot is backed by the book container of the block entity; on the client (which only has a transient crafting container) by a
 * plain one-slot container, which the normal slot sync keeps in step. Shift-click also knows the slot: a signed book from the inventory goes into it
 * when it is free, and the book in it goes back to the inventory (vanilla would push it into a crafting slot).
 * Step 5: a crafting slot the book leaves empty shows as disabled (crossed out, nothing can be placed), on both sides, because both read this.
 */
@Mixin(CrafterMenu.class)
public abstract class CrafterMenuMixin {
	/** Vanilla's menu: slots 9 to 44 are the player's inventory, 45 the result. */
	private static final int INVENTORY_START = 9, INVENTORY_END = 45;

	@Shadow
	@Final
	private CraftingContainer container;

	@Shadow
	@Final
	private Player player;

	@Inject(method = "addSlots", at = @At("TAIL"))
	private void crafterRecipe$addBookSlot(Inventory inventory, CallbackInfo ci) {
		// Make room for the book slot in the left margin: the 9 crafting slots (0 to 8) and the result slot (the last one so far) move right.
		// The client draws the matching background (CrafterScreenMixin). Slot positions only matter on the client; the server never reads them.
		CrafterMenu self = (CrafterMenu) (Object) this;
		for (int i = 0; i < CrafterRecipeBookData.SIZE; i++) self.slots.get(i).x += CrafterBookSlot.SHIFT;
		self.slots.getLast().x += CrafterBookSlot.SHIFT;

		CrafterBookContainer book = container instanceof CrafterBookHolder holder ? holder.crafterRecipe$bookContainer() : new CrafterBookContainer(() -> {});
		// addSlot is protected in AbstractContainerMenu; crafter_recipe.classtweaker makes it accessible (a @Shadow cannot reach an inherited method).
		self.addSlot(new CrafterBookSlot(book, container, player, () -> player.level().registryAccess()));
	}

	@Inject(method = "isSlotDisabled", at = @At("HEAD"), cancellable = true)
	private void crafterRecipe$virtualDisabled(int slot, CallbackInfoReturnable<Boolean> cir) {
		CrafterBookSlot book = CrafterBookSlot.of((CrafterMenu) (Object) this);
		// With a book, the book alone decides (a cell the recipe needs is open even if it was closed by hand before).
		if (book != null && book.hasBook() && slot >= 0 && slot < CrafterRecipeBookData.SIZE) cir.setReturnValue(book.cellDisabled(slot));
	}

	/** With a book in the Crafter the book decides which slots are closed: the server ignores a click that tries to open or close one (the client screen does not send it either). */
	@Inject(method = "setSlotState", at = @At("HEAD"), cancellable = true)
	private void crafterRecipe$noToggleWithBook(int slot, boolean enabled, CallbackInfo ci) {
		CrafterBookSlot book = CrafterBookSlot.of((CrafterMenu) (Object) this);
		if (book != null && book.hasBook()) ci.cancel();
	}

	/**
	 * The result slot is vanilla's preview of what the grid would craft right now. With a book it must follow the same rule as the crafting itself (CrafterBlockMixin):
	 * nothing is shown for a half-filled layout, so the in-between recipes of a bigger recipe never appear.
	 */
	@WrapOperation(
		method = "refreshRecipeResult",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/CrafterBlock;getPotentialResults(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/crafting/CraftingInput;)Ljava/util/Optional;")
	)
	private Optional<RecipeHolder<CraftingRecipe>> crafterRecipe$previewOnlyTheBooksRecipe(
			ServerLevel level, CraftingInput input, Operation<Optional<RecipeHolder<CraftingRecipe>>> original) {
		Optional<RecipeHolder<CraftingRecipe>> found = original.call(level, input);
		CrafterBookSlot book = CrafterBookSlot.of((CrafterMenu) (Object) this);
		if (found.isEmpty() || book == null) return found;
		return book.allowsResult(found.get().value().assemble(input)) ? found : Optional.empty();
	}

	@Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
	private void crafterRecipe$quickMoveBook(Player player, int index, CallbackInfoReturnable<ItemStack> cir) {
		CrafterMenu menu = (CrafterMenu) (Object) this;
		int bookIndex = menu.slots.size() - 1;
		Slot slot = menu.slots.get(index);
		if (!slot.hasItem()) return;
		ItemStack stack = slot.getItem();
		boolean toInventory = index == bookIndex;
		boolean toBookSlot = index < bookIndex && CrafterRecipeBookData.isSigned(stack) && !menu.slots.get(bookIndex).hasItem();
		if (!toInventory && !toBookSlot) return; // everything else is vanilla's

		ItemStack before = stack.copy();
		if (toBookSlot) {
			// Free the source slot first: putting the book in gives disallowed items back to the player, and one may land in that very slot, so it must not be cleared afterwards.
			slot.setByPlayer(ItemStack.EMPTY);
			menu.slots.get(bookIndex).setByPlayer(stack);
			cir.setReturnValue(before);
			return;
		}
		if (!menu.moveItemStackTo(stack, INVENTORY_START, INVENTORY_END, true)) {
			cir.setReturnValue(ItemStack.EMPTY);
			return;
		}
		if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
		else slot.setChanged();
		cir.setReturnValue(before);
	}
}
