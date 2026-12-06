package dev.crafterrecipe.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.crafterrecipe.CrafterBookSlot;
import dev.crafterrecipe.CrafterRecipeBookData;
import dev.crafterrecipe.CrafterRecipeBookItems;
import dev.crafterrecipe.client.CrafterRecipeBookStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CrafterScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.CrafterMenu;
import net.minecraft.world.inventory.CrafterSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The look of the Crafter with a book slot. The screen keeps vanilla's size (176 x 166); the crafting grid, the arrow area and the result slot move
 * {@link CrafterBookSlot#SHIFT} px to the right to leave room for the book slot in the left margin (the slots themselves are moved in CrafterMenuMixin).
 * Vanilla paints the slot frames into its background texture, so the background is redrawn here: the plain margin of the texture is tiled over the painted
 * area to cover the old frames, then the painted area is drawn again, shifted. Then the book slot's frame is drawn, with vanilla's slot sprite. The screen's position (leftPos, topPos) is declared in AbstractContainerScreen,
 * which a @Shadow cannot reach, so crafter_recipe.classtweaker makes those two fields accessible.
 */
@Mixin(CrafterScreen.class)
public abstract class CrafterScreenMixin {
	private static final Identifier TEXTURE = Identifier.withDefaultNamespace("textures/gui/container/crafter.png");
	private static final Identifier SLOT = Identifier.withDefaultNamespace("container/slot");
	private static final Identifier LOCK =Identifier.withDefaultNamespace("container/cartography_table/locked");
	/** The painted area that moves: x 25 to 169 (from the 4th slot's frame to the panel's right edge), y 7 to 83 (above the inventory's frames). The margin x 7 to 25 is plain. */
	private static final int AREA_LEFT = 25, AREA_RIGHT = 169, AREA_TOP = 7, AREA_BOTTOM = 83, MARGIN_LEFT = 7, TILE = 18;

	@Inject(method = "extractBackground", at = @At("TAIL"))
	private void crafterRecipe$layout(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
		CrafterScreen screen = (CrafterScreen) (Object) this;
		int height = AREA_BOTTOM - AREA_TOP;
		// 1. Cover the painted frames with the texture's own plain margin (x 7 to 25), tiled across the painted area.
		for (int x = AREA_LEFT; x < AREA_RIGHT; x += TILE) {
			g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, screen.leftPos + x, screen.topPos + AREA_TOP, (float) MARGIN_LEFT, (float) AREA_TOP, TILE, height, 256, 256);
		}
		// 2. Draw the painted area again, shifted right. Its last SHIFT px are plain, so nothing is cut off.
		g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, screen.leftPos + AREA_LEFT + CrafterBookSlot.SHIFT, screen.topPos + AREA_TOP, (float) AREA_LEFT, (float) AREA_TOP,
				AREA_RIGHT - AREA_LEFT - CrafterBookSlot.SHIFT, height, 256, 256);
		// 3. The book slot's frame.
		g.blitSprite(RenderPipelines.GUI_TEXTURED, SLOT, screen.leftPos + CrafterBookSlot.X - 1, screen.topPos + CrafterBookSlot.Y - 1, 18, 18);
	}

	/** A Locked Crafter's book cannot be taken out: the cartography table's padlock (a locked map's), at half size on the slot's bottom right corner, says so. */
	@Inject(method = "extractSlot", at = @At("RETURN"))
	private void crafterRecipe$padlock(GuiGraphicsExtractor g, Slot slot, int mouseX, int mouseY, CallbackInfo ci) {
		if (slot instanceof CrafterBookSlot && CrafterRecipeBookData.isLocked(slot.getItem())) g.blitSprite(RenderPipelines.GUI_TEXTURED, LOCK, slot.x + 11, slot.y + 9, 5, 7);
	}

	/**
	 * The faint placeholder (step 7): an empty crafting slot of a Crafter with a signed book shows the item the book wants there, exactly as signed, washed out by a
	 * translucent overlay (the way vanilla draws its recipe-book ghosts: the item, then an overlay). The colour and strength come from style.json. A slot that holds
	 * an item, a closed slot and a Crafter without a book show nothing extra. The position is the slot's own (the pose is already moved to the screen's corner).
	 */
	@Inject(method = "extractSlot", at = @At("HEAD"))
	private void crafterRecipe$ghost(GuiGraphicsExtractor g, Slot slot, int mouseX, int mouseY, CallbackInfo ci) {
		// An open slot the recipe leaves empty takes nothing: a faint fill says so (a closed one already shows as crossed out).
		CrafterMenu menu = ((CrafterScreen) (Object) this).getMenu();
		CrafterBookSlot bookSlot = CrafterBookSlot.of(menu);
		if (slot instanceof CrafterSlot && bookSlot != null && bookSlot.leavesEmpty(slot.index) && !menu.isSlotDisabled(slot.index)) {
			g.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, CrafterRecipeBookStyle.blockedOverlay());
		}
		// An empty book slot shows the Recipe Book itself, faint in the same way (a hint of what goes there, like the brewing stand's icons).
		ItemStack ghost = slot instanceof CrafterBookSlot && !slot.hasItem() ? new ItemStack(CrafterRecipeBookItems.CRAFTER_RECIPE_BOOK) : crafterRecipe$ghostOf(slot);
		if (ghost.isEmpty()) return;
		g.fakeItem(ghost, slot.x, slot.y);
		g.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, CrafterRecipeBookStyle.ghostOverlay());
	}

	/** Hovering a placeholder shows the item's tooltip, so its exact name and enchantments can be read. */
	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void crafterRecipe$ghostTooltip(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
		CrafterScreen screen = (CrafterScreen) (Object) this;
		if (screen.hoveredSlot == null || !screen.getMenu().getCarried().isEmpty()) return;
		ItemStack ghost = crafterRecipe$ghostOf(screen.hoveredSlot);
		if (ghost.isEmpty()) return;
		Minecraft minecraft = Minecraft.getInstance();
		g.setComponentTooltipForNextFrame(minecraft.font, Screen.getTooltipFromItem(minecraft, ghost), mouseX, mouseY);
	}

	/** The placeholder item for {@code slot}: only for an empty crafting slot, empty if there is none to show. */
	private ItemStack crafterRecipe$ghostOf(Slot slot) {
		if (!(slot instanceof CrafterSlot) || slot.hasItem()) return ItemStack.EMPTY;
		CrafterBookSlot book = CrafterBookSlot.of(((CrafterScreen) (Object) this).getMenu());
		return book == null ? ItemStack.EMPTY : book.ghost(slot.index);
	}

	/** Clicking an empty slot the recipe needs does not close it (no click sound, no packet). */
	@Inject(method = "disableSlot", at = @At("HEAD"), cancellable = true)
	private void crafterRecipe$noDisable(int slot, CallbackInfo ci) {
		if (crafterRecipe$needs(slot)) ci.cancel();
	}

	/** Nor does its hover show vanilla's hint that a click closes it. */
	@WrapOperation(
		method = "extractRenderState",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;II)V")
	)
	private void crafterRecipe$noToggleHint(GuiGraphicsExtractor g, Font font, Component text, int x, int y, Operation<Void> original) {
		Slot hovered = ((CrafterScreen) (Object) this).hoveredSlot;
		if (hovered == null || !crafterRecipe$needs(hovered.index)) original.call(g, font, text, x, y);
	}

	private boolean crafterRecipe$needs(int cell) {
		CrafterBookSlot book = CrafterBookSlot.of(((CrafterScreen) (Object) this).getMenu());
		return book != null && book.needs(cell);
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
