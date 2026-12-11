package dev.crafterrecipe.client.mixin;

import dev.crafterrecipe.CrafterBookSlot;
import dev.crafterrecipe.CrafterRecipeBookData;
import dev.crafterrecipe.client.CrafterGhosts;
import dev.crafterrecipe.client.CrafterRecipeBookStyle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The faint placeholder: an empty crafting slot of a Crafter with a signed book shows the item the book wants there, exactly as signed, washed out by a
 * translucent overlay (the way vanilla draws its recipe-book ghosts: the item, then an overlay). The colour and strength come from style.json. An empty book
 * slot shows the Recipe Book itself in the same way. An open slot the recipe leaves empty gets a faint fill (it takes nothing). A Locked Crafter's book slot
 * gets the cartography table's padlock, at half size on its bottom right corner. A slot that holds an item, a closed slot and a Crafter without a book show nothing extra.
 * In 26.4 every slot is a widget whose item is drawn 1 px inside its 18 x 18 frame.
 */
@Mixin(SlotWidget.class)
public abstract class SlotWidgetMixin {
	private static final Identifier LOCK = Identifier.withDefaultNamespace("container/cartography_table/locked");

	@Inject(method = "extractWidgetRenderState", at = @At("HEAD"))
	private void crafterRecipe$ghost(GuiGraphicsExtractor g, CallbackInfo ci) {
		SlotWidget widget = (SlotWidget) (Object) this;
		int x = widget.getX() + 1, y = widget.getY() + 1;
		if (CrafterGhosts.blocked(widget.slot())) g.fill(x, y, x + 16, y + 16, CrafterRecipeBookStyle.blockedOverlay());
		ItemStack ghost = CrafterGhosts.of(widget.slot());
		if (ghost.isEmpty()) return;
		g.fakeItem(ghost, x, y);
		g.fill(x, y, x + 16, y + 16, CrafterRecipeBookStyle.ghostOverlay());
	}

	@Inject(method = "extractWidgetRenderState", at = @At("RETURN"))
	private void crafterRecipe$padlock(GuiGraphicsExtractor g, CallbackInfo ci) {
		SlotWidget widget = (SlotWidget) (Object) this;
		Slot slot = widget.slot();
		if (slot instanceof CrafterBookSlot && CrafterRecipeBookData.isLocked(slot.getItem())) g.blitSprite(GuiPipeline.TEXTURED, LOCK, widget.getX() + 12, widget.getY() + 10, 5, 7);
	}
}
