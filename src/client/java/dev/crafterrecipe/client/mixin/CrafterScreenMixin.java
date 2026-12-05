package dev.crafterrecipe.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.crafterrecipe.CrafterBookSlot;
import dev.crafterrecipe.client.CrafterGhosts;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.CrafterScreen;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The look of the Crafter with a book slot. The screen keeps vanilla's size (176 x 166); the crafting grid, the arrow area and the result slot move
 * {@link CrafterBookSlot#SHIFT} px to the right to leave room for the book slot in the left margin (the slots themselves are moved in CrafterMenuMixin).
 * Vanilla paints the slot frames into its background texture, so the background is redrawn here: the plain margin of the texture is tiled over the painted
 * area to cover the old frames, then the painted area is drawn again, shifted. Then the book slot's frame is drawn, in the colours of vanilla's slot frames
 * (dark top and left edge, light bottom and right edge, grey inside). The screen's position (leftPos, topPos) is declared in AbstractContainerScreen,
 * which a @Shadow cannot reach, so crafter_recipe.classtweaker makes those two fields accessible.
 * The ghost items and their tooltip are drawn by the slot widgets: see {@link SlotWidgetMixin} and {@link CrafterSlotWidgetMixin}.
 */
@Mixin(CrafterScreen.class)
public abstract class CrafterScreenMixin {
	private static final Identifier TEXTURE = Identifier.withDefaultNamespace("textures/gui/container/crafter.png");
	/** The painted area that moves: x 25 to 169 (from the 4th slot's frame to the panel's right edge), y 7 to 83 (above the inventory's frames). The margin x 7 to 25 is plain. */
	private static final int AREA_LEFT = 25, AREA_RIGHT = 169, AREA_TOP = 7, AREA_BOTTOM = 83, MARGIN_LEFT = 7, TILE = 18;

	@Inject(method = "extractBackground", at = @At("TAIL"))
	private void crafterRecipe$layout(GuiGraphicsExtractor g, CallbackInfo ci) {
		CrafterScreen screen = (CrafterScreen) (Object) this;
		int height = AREA_BOTTOM - AREA_TOP;
		// 1. Cover the painted frames with the texture's own plain margin (x 7 to 25), tiled across the painted area.
		for (int x = AREA_LEFT; x < AREA_RIGHT; x += TILE) {
			g.blit(GuiPipeline.TEXTURED, TEXTURE, screen.leftPos + x, screen.topPos + AREA_TOP, (float) MARGIN_LEFT, (float) AREA_TOP, TILE, height, 256, 256);
		}
		// 2. Draw the painted area again, shifted right. Its last SHIFT px are plain, so nothing is cut off.
		g.blit(GuiPipeline.TEXTURED, TEXTURE, screen.leftPos + AREA_LEFT + CrafterBookSlot.SHIFT, screen.topPos + AREA_TOP, (float) AREA_LEFT, (float) AREA_TOP,
				AREA_RIGHT - AREA_LEFT - CrafterBookSlot.SHIFT, height, 256, 256);
		// 3. The book slot's frame.
		int x = screen.leftPos + CrafterBookSlot.X - 1, y = screen.topPos + CrafterBookSlot.Y - 1;
		g.fill(x, y, x + 18, y + 18, 0xFF373737);
		g.fill(x + 1, y + 1, x + 18, y + 18, 0xFFFFFFFF);
		g.fill(x + 1, y + 1, x + 17, y + 17, 0xFF8B8B8B);
	}

	/** With a book in the Crafter, clicking an empty slot no longer closes or opens it (no click sound, no packet): the book decides. */
	@Inject(method = "enableSlot", at = @At("HEAD"), cancellable = true)
	private void crafterRecipe$noEnable(int slot, CallbackInfo ci) {
		if (CrafterGhosts.hasBook()) ci.cancel();
	}

	@Inject(method = "disableSlot", at = @At("HEAD"), cancellable = true)
	private void crafterRecipe$noDisable(int slot, CallbackInfo ci) {
		if (CrafterGhosts.hasBook()) ci.cancel();
	}

	/** The redstone icon (powered or not) is placed by vanilla with its own formula; move it with the grid. */
	@WrapOperation(
		method = "extractRenderState",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/CrafterScreen;extractRedstone(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V")
	)
	private void crafterRecipe$shiftRedstone(CrafterScreen screen, GuiGraphicsExtractor g, Operation<Void> original) {
		g.pose().pushMatrix();
		g.pose().translate((float) CrafterBookSlot.SHIFT, 0.0F);
		original.call(screen, g);
		g.pose().popMatrix();
	}
}
