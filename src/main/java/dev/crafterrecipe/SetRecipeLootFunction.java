package dev.crafterrecipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/**
 * The loot modifier (function) {@code crafter_recipe:set_recipe}: turns a Crafter Recipe Book in a loot table into a signed book for one crafting recipe, so a datapack
 * chooses which recipes appear where, and how often, with no code. Either name a recipe, or give the layout:
 * <pre>
 * "modifier": { "type": "crafter_recipe:set_recipe", "recipe": "minecraft:hopper" }
 * "modifier": { "type": "crafter_recipe:set_recipe", "cells": ["minecraft:gunpowder", "minecraft:paper", "", ...nine items, "" for empty] }
 * </pre>
 * {@code recipe} is the id of any crafting recipe (also from datapacks and other mods) that has a fixed layout (see {@link CrafterRecipeBookLoot#bookFor}). {@code cells} is
 * the layout itself, row by row, and works for special recipes too (see {@link CrafterRecipeBookLoot#bookForCells}). {@code generation} is 0 original (the default), 1 copy,
 * 2 copy of a copy: an original returns the items it holds when wiped in a grindstone, which is what makes a found book worth taking apart. {@code author} is an optional
 * "By ..." name; a book found in the world has none, so the default is empty and the tooltip shows no "By" line. If the recipe does not exist or does not fit the entry
 * gives nothing (and the log says why).
 */
public class SetRecipeLootFunction extends LootItemConditionalFunction {
	public static final MapCodec<SetRecipeLootFunction> CODEC = RecordCodecBuilder.mapCodec(instance -> commonFields(instance).and(instance.group(
			Identifier.CODEC.optionalFieldOf("recipe").forGetter(f -> f.recipe),
			Codec.STRING.listOf().optionalFieldOf("cells").forGetter(f -> f.cells),
			Codec.STRING.optionalFieldOf("author", "").forGetter(f -> f.author),
			Codec.intRange(0, 2).optionalFieldOf("generation", 0).forGetter(f -> f.generation)
	)).apply(instance, SetRecipeLootFunction::new));

	private final Optional<Identifier> recipe;
	private final Optional<List<String>> cells;
	private final String author;
	private final int generation;

	private SetRecipeLootFunction(Optional<Holder<LootItemCondition>> condition, Optional<Identifier> recipe, Optional<List<String>> cells, String author, int generation) {
		super(condition);
		this.recipe = recipe;
		this.cells = cells;
		this.author = author;
		this.generation = generation;
	}

	@Override
	public MapCodec<SetRecipeLootFunction> codec() {
		return CODEC;
	}

	/** Nothing to check at load time: the recipe and the cells are looked up when the loot rolls, and a bad one is logged then. */
	@Override
	protected void validateCustom(ValidationContext context) {}

	@Override
	protected ItemStack run(ItemStack stack, LootContext context) {
		if (stack.getItem() != CrafterRecipeBookItems.CRAFTER_RECIPE_BOOK) return stack;
		if (cells.isPresent() && recipe.isPresent()) CrafterRecipeBook.LOGGER.warn("set_recipe has both \"recipe\" and \"cells\"; \"cells\" is used and \"recipe\" is ignored");
		if (cells.isPresent()) return CrafterRecipeBookLoot.bookForCells(context.getLevel(), cells.get(), author, generation);
		if (recipe.isPresent()) return CrafterRecipeBookLoot.bookFor(context.getLevel(), recipe.get(), author, generation);
		CrafterRecipeBook.LOGGER.warn("set_recipe needs a \"recipe\" or \"cells\", so that loot entry gives nothing");
		return ItemStack.EMPTY;
	}
}
