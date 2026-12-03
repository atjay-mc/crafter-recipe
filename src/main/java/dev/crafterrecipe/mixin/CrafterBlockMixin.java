package dev.crafterrecipe.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.crafterrecipe.CrafterBookHolder;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CrafterBlock;
import net.minecraft.world.level.block.entity.CrafterBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Step 5, the craft itself. With a book in the Crafter the rule is: craft only if vanilla's recipe is valid AND the layout is exactly the book's AND the
 * recipe gives the book's result item. Without a book it is vanilla. A banned book crafts nothing. A failed check gives the usual "no recipe" feedback.
 * 1. Layout: every recipe cell holds exactly its item and every other slot is empty, so vanilla cannot craft a smaller or bigger recipe from a half-filled
 *    or over-filled layout (a firework rocket with the wrong amount of gunpowder, for example).
 * 2. Result: the recipe that matched must make the book's result item.
 */
@Mixin(CrafterBlock.class)
public abstract class CrafterBlockMixin {
	@WrapOperation(
		method = "dispenseFrom",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/entity/CrafterBlockEntity;asCraftInput()Lnet/minecraft/world/item/crafting/CraftingInput;")
	)
	private CraftingInput crafterRecipe$exactLayout(CrafterBlockEntity crafter, Operation<CraftingInput> original) {
		Level level = crafter.getLevel();
		boolean ready = level == null || !(crafter instanceof CrafterBookHolder holder) || holder.crafterRecipe$bookContainer().ready(crafter, level.registryAccess());
		return ready ? original.call(crafter) : CraftingInput.EMPTY;
	}

	@WrapOperation(
		method = "dispenseFrom",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/CrafterBlock;getPotentialResults(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/crafting/CraftingInput;)Ljava/util/Optional;")
	)
	private Optional<RecipeHolder<CraftingRecipe>> crafterRecipe$rightResult(
			ServerLevel level, CraftingInput input, Operation<Optional<RecipeHolder<CraftingRecipe>>> original, @Local(argsOnly = true) BlockPos pos) {
		Optional<RecipeHolder<CraftingRecipe>> found = original.call(level, input);
		if (found.isEmpty() || !(level.getBlockEntity(pos) instanceof CrafterBookHolder holder)) return found;
		return holder.crafterRecipe$bookContainer().resultMatches(found.get().value().assemble(input)) ? found : Optional.empty();
	}
}
