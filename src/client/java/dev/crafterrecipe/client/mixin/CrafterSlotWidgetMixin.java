package dev.crafterrecipe.client.mixin;

import dev.crafterrecipe.client.CrafterGhosts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.CrafterSlotWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * With a book in the Crafter the slot's own hover text (the hint that a click closes or opens the slot) is not shown, since a click does nothing then.
 * Hovering a placeholder shows that item's tooltip instead, so its exact name and enchantments can be read.
 */
@Mixin(CrafterSlotWidget.class)
public abstract class CrafterSlotWidgetMixin {
	@Inject(method = "extractTooltipForNextRenderPass", at = @At("HEAD"), cancellable = true)
	private void crafterRecipe$tooltip(GuiGraphicsExtractor g, CallbackInfo ci) {
		CrafterSlotWidget widget = (CrafterSlotWidget) (Object) this;
		// A slot holding an item keeps vanilla's item tooltip.
		if (!CrafterGhosts.hasBook() || widget.slot().hasItem()) return;
		ci.cancel();
		Minecraft minecraft = Minecraft.getInstance();
		if (!widget.isHovered() || !minecraft.player.containerMenu.getCarried().isEmpty()) return;
		ItemStack ghost = CrafterGhosts.of(widget.slot());
		if (!ghost.isEmpty()) g.setComponentTooltipForNextFrame(minecraft.font, Screen.getTooltipFromItem(minecraft, ghost), g.mouseX(), g.mouseY());
	}
}
