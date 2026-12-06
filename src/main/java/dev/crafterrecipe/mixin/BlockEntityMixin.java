package dev.crafterrecipe.mixin;

import dev.crafterrecipe.CrafterBookHolder;
import dev.crafterrecipe.CrafterRecipeBookData;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Drops a Crafter's book when the Crafter is broken. Vanilla drops the contents of a block entity that is a Container in preRemoveSideEffects,
 * and that method exists only on BlockEntity (the Crafter does not override it), so this hook is here; it does nothing for any other block entity.
 */
@Mixin(BlockEntity.class)
public abstract class BlockEntityMixin {
	@Inject(method = "preRemoveSideEffects", at = @At("HEAD"))
	private void crafterRecipe$dropCrafterBook(BlockPos pos, BlockState state, CallbackInfo ci) {
		Object self = this;
		if (!(self instanceof CrafterBookHolder holder)) return;
		Level level = ((BlockEntity) self).getLevel();
		ItemStack book = holder.crafterRecipe$bookContainer().getItem(0);
		if (level == null || book.isEmpty()) return;
		if (CrafterRecipeBookData.isLocked(book)) CrafterRecipeBookData.setLocked(book, false); // out of its Locked Crafter it is a normal book again
		Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), book);
		holder.crafterRecipe$bookContainer().removeItemNoUpdate(0);
	}
}
