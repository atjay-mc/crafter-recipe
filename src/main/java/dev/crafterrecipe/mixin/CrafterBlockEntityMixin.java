package dev.crafterrecipe.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.crafterrecipe.CrafterBookContainer;
import dev.crafterrecipe.CrafterBookHolder;
import dev.crafterrecipe.CrafterRecipeBookData;
import net.minecraft.core.BlockPos;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.CrafterBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Gives the Crafter one extra item: the Crafter Recipe Book (step 4). It lives in its own one-slot container, outside the Crafter's 9-slot container,
 * so hoppers, comparators and the crafting itself behave as in vanilla. It is saved under "crafter_recipe_book" (vanilla ignores that key, so removing
 * the mod only loses the book) and dropped when the Crafter is broken (see {@link BlockEntityMixin}).
 * Step 5: while a book is in, a slot the recipe leaves empty reports as disabled (so a comparator counts it as full, as it does a disabled slot, and hoppers
 * cannot fill it) and a hopper can only put in exactly the item of that cell. The disabling is virtual: it is never saved, so taking the book out gives back
 * the slots as the player had set them.
 */
@Mixin(CrafterBlockEntity.class)
public abstract class CrafterBlockEntityMixin implements CrafterBookHolder {
	@Unique
	private static final String BOOK_KEY = "crafter_recipe_book";

	@Shadow
	@Final
	protected ContainerData containerData;

	@Unique
	private CrafterBookContainer crafterRecipe$book;

	/** True while the real (saved) disabled slots are being read, so the virtual ones from the book do not get saved. */
	@Unique
	private boolean crafterRecipe$realStates;

	@Inject(method = "<init>", at = @At("TAIL"))
	private void crafterRecipe$createBook(BlockPos pos, BlockState state, CallbackInfo ci) {
		crafterRecipe$book = new CrafterBookContainer(((CrafterBlockEntity) (Object) this)::setChanged);
	}

	@Override
	public CrafterBookContainer crafterRecipe$bookContainer() {
		return crafterRecipe$book;
	}

	@Inject(method = "loadAdditional", at = @At("TAIL"))
	private void crafterRecipe$loadBook(ValueInput input, CallbackInfo ci) {
		// Written straight into the list: setItem would mark the block entity changed while it is still being loaded.
		crafterRecipe$book.getItems().set(0, input.read(BOOK_KEY, ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
		if (crafterRecipe$book.getItem(0).isEmpty()) return;
		// Vanilla restores a closed slot only if it is empty. With a book, a slot closed by hand may hold an item (the book opened it), and its state must survive.
		input.getIntArray("disabled_slots").ifPresent(closed -> {
			for (int slot : closed) if (slot >= 0 && slot < CrafterRecipeBookData.SIZE) containerData.set(slot, 1);
		});
	}

	@Inject(method = "saveAdditional", at = @At("TAIL"))
	private void crafterRecipe$saveBook(ValueOutput output, CallbackInfo ci) {
		ItemStack book = crafterRecipe$book.getItem(0);
		if (!book.isEmpty()) output.store(BOOK_KEY, ItemStack.OPTIONAL_CODEC, book);
	}

	@Inject(method = "isSlotDisabled", at = @At("HEAD"), cancellable = true)
	private void crafterRecipe$virtualDisabled(int slot, CallbackInfoReturnable<Boolean> cir) {
		if (crafterRecipe$realStates || slot < 0 || slot >= CrafterRecipeBookData.SIZE) return;
		Level level = ((CrafterBlockEntity) (Object) this).getLevel();
		// With a book, the book alone decides: a cell the recipe needs is open even if it was closed by hand before (that old state is kept and comes back when the book is taken out).
		if (level != null && crafterRecipe$book.state() != CrafterBookContainer.State.NONE) cir.setReturnValue(crafterRecipe$book.cellDisabled(slot, level.registryAccess()));
	}

	/** Saving writes the disabled slots by asking isSlotDisabled; ask for the real states there, so the book's virtual ones are not saved. */
	@WrapOperation(method = "addDisabledSlots", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/entity/CrafterBlockEntity;isSlotDisabled(I)Z"))
	private boolean crafterRecipe$saveRealStates(CrafterBlockEntity self, int slot, Operation<Boolean> original) {
		crafterRecipe$realStates = true;
		try {
			return original.call(self, slot);
		} finally {
			crafterRecipe$realStates = false;
		}
	}

	@Inject(method = "canPlaceItem", at = @At("HEAD"), cancellable = true)
	private void crafterRecipe$exactItem(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
		CrafterBlockEntity self = (CrafterBlockEntity) (Object) this;
		Level level = self.getLevel();
		if (level == null || slot < 0 || slot >= CrafterRecipeBookData.SIZE || crafterRecipe$book.state() == CrafterBookContainer.State.NONE) return;
		cir.setReturnValue(crafterRecipe$book.hopperAccepts(self, slot, stack, level.registryAccess()));
	}
}
