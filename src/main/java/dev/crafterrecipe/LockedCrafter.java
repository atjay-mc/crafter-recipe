package dev.crafterrecipe;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.PlayerPickItemEvents;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Nameable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.gamerules.GameRules;

/**
 * A Locked Crafter (step 12): a normal Crafter item that carries a signed book in its block entity data, so vanilla places it with the book already in.
 * The book is marked locked and cannot be taken out. Broken normally, the Crafter and the (unlocked) book drop separately; with Silk Touch the Locked Crafter
 * drops intact. No new block or item: without the mod it is a plain Crafter.
 */
public final class LockedCrafter {
	/** The carried book has only built-in components (custom data, name, glint), so the built-in registries are enough to read and write it. */
	private static final HolderLookup.Provider BUILT_IN = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

	private LockedCrafter() {}

	private static RegistryOps<Tag> ops() {
		return BUILT_IN.createSerializationContext(NbtOps.INSTANCE);
	}

	/** The Locked Crafter for a signed book. */
	public static ItemStack of(ItemStack book) {
		ItemStack locked = book.copyWithCount(1);
		CrafterRecipeBookData.setLocked(locked, true);
		CompoundTag tag = new CompoundTag();
		tag.put(CrafterBookHolder.KEY, ItemStack.CODEC.encodeStart(ops(), locked).getOrThrow());
		ItemStack crafter = new ItemStack(Items.CRAFTER);
		crafter.set(DataComponents.BLOCK_ENTITY_DATA, TypedEntityData.of(BlockEntityTypes.CRAFTER, tag));
		// Named after the result, banned or not (a ban shows in the tooltip and the name's color). A result that no longer exists leaves it "Crafter".
		ItemStack result = CrafterRecipeBookData.stackOf(CrafterRecipeBookData.readResult(book.get(DataComponents.CUSTOM_DATA)));
		if (!result.isEmpty()) crafter.set(DataComponents.ITEM_NAME, Component.translatable("crafter_recipe.locked_name", result.getHoverName()));
		crafter.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		crafter.set(DataComponents.MAX_STACK_SIZE, 1);
		return crafter;
	}

	/** The book a Locked Crafter item carries, unlocked again; empty for anything else (also a Crafter copied with an ordinary book inside, which may stack). */
	public static ItemStack bookIn(ItemStack stack) {
		var data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
		if (!stack.is(Items.CRAFTER) || data == null) return ItemStack.EMPTY;
		Tag tag = data.copyTagWithoutId().get(CrafterBookHolder.KEY);
		ItemStack book = tag == null ? ItemStack.EMPTY : ItemStack.CODEC.parse(ops(), tag).result().orElse(ItemStack.EMPTY);
		if (book.isEmpty() || !CrafterRecipeBookData.isLocked(book)) return ItemStack.EMPTY;
		CrafterRecipeBookData.setLocked(book, false);
		return book;
	}

	/** The book of a Locked Crafter that sits alone in a grindstone's two inputs, or empty. */
	public static ItemStack loneBookIn(ItemStack first, ItemStack second) {
		return first.isEmpty() ? bookIn(second) : second.isEmpty() ? bookIn(first) : ItemStack.EMPTY;
	}

	/** Silk Touch keeps a Locked Crafter whole; every other break is vanilla's, plus the book dropping (see BlockEntityMixin). Call once from the mod entrypoint. */
	public static void init() {
		// In a phase after the default one, so claim and protection mods can forbid the break first: this listener breaks the block itself.
		Identifier late = Identifier.fromNamespaceAndPath(CrafterRecipeBook.MOD_ID, "locked_crafter");
		PlayerBlockBreakEvents.BEFORE.addPhaseOrdering(Event.DEFAULT_PHASE, late);
		PlayerBlockBreakEvents.BEFORE.register(late, (level, player, pos, state, entity) -> {
			if (!(entity instanceof CrafterBookHolder holder) || player.isCreative()) return true;
			// With block drops off nothing could be dropped whole: leave the break to vanilla, which still gives the book back.
			if (level instanceof ServerLevel server && !server.getGameRules().get(GameRules.BLOCK_DROPS)) return true;
			CrafterBookContainer container = holder.crafterRecipe$bookContainer();
			ItemStack book = container.getItem(0);
			var silkTouch = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH);
			if (!CrafterRecipeBookData.isLocked(book) || EnchantmentHelper.getItemEnchantmentLevel(silkTouch, player.getMainHandItem()) == 0) return true;
			container.removeItemNoUpdate(0);
			level.destroyBlock(pos, false, player); // the Crafter's contents still drop
			Block.popResource(level, pos, of(entity, book));
			player.getMainHandItem().mineBlock(level, state, pos, player);
			return false;
		});
		// Middle click on a placed Locked Crafter picks that Locked Crafter, not a plain one.
		PlayerPickItemEvents.BLOCK.register((player, pos, state, includeData) -> {
			BlockEntity entity = player.level().getBlockEntity(pos);
			if (!(entity instanceof CrafterBookHolder holder)) return null;
			ItemStack book = holder.crafterRecipe$bookContainer().getItem(0);
			return CrafterRecipeBookData.isLocked(book) ? of(entity, book) : null;
		});
	}

	/** The item of a placed Locked Crafter, keeping a name given in an anvil. */
	private static ItemStack of(BlockEntity placed, ItemStack book) {
		ItemStack locked = of(book);
		if (placed instanceof Nameable named && named.getCustomName() != null) locked.set(DataComponents.CUSTOM_NAME, named.getCustomName());
		return locked;
	}
}
