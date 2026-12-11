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
 * An empty slot that the book's recipe needs shows no vanilla hint that a click closes it (a click does nothing there). Hovering its placeholder shows that
 * item's tooltip instead, so its exact name and enchantments can be read. Every other slot keeps vanilla's tooltip.
 */
@Mixin(CrafterSlotWidget.class)
public abstract class CrafterSlotWidgetMixin {
	@Inject(method = "extractTooltipForNextRenderPass", at = @At("HEAD"), cancellable = true)
	private void crafterRecipe$tooltip(GuiGraphicsExtractor g, CallbackInfo ci) {
		CrafterSlotWidget widget = (CrafterSlotWidget) (Object) this;
		ItemStack ghost = CrafterGhosts.of(widget.slot());
		if (ghost.isEmpty()) return;
		ci.cancel();
		Minecraft minecraft = Minecraft.getInstance();
		if (widget.isHovered() && minecraft.player.containerMenu.getCarried().isEmpty()) g.setComponentTooltipForNextFrame(minecraft.font, Screen.getTooltipFromItem(minecraft, ghost), g.mouseX(), g.mouseY());
	}
}
