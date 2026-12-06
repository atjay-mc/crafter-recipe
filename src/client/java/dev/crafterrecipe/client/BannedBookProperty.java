package dev.crafterrecipe.client;

import com.mojang.serialization.MapCodec;
import dev.crafterrecipe.CrafterRecipeBook;
import dev.crafterrecipe.CrafterRecipeBookData;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperties;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** The item model condition {@code crafter_recipe:banned}: true while the book's result is banned, so the icon turns red as soon as a ban takes effect. */
public record BannedBookProperty() implements ConditionalItemModelProperty {
	private static final MapCodec<BannedBookProperty> CODEC = MapCodec.unit(new BannedBookProperty());

	@Override
	public boolean get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner, int seed, ItemDisplayContext context) {
		return CrafterRecipeBookData.isBanned(stack.get(DataComponents.CUSTOM_DATA));
	}

	@Override
	public MapCodec<BannedBookProperty> type() {
		return CODEC;
	}

	/** Call once from the client entrypoint; the id mapper is opened by crafter_recipe.classtweaker. */
	public static void init() {
		ConditionalItemModelProperties.ID_MAPPER.put(Identifier.fromNamespaceAndPath(CrafterRecipeBook.MOD_ID, "banned"), CODEC);
	}
}
