# Crafter Recipe

**Lock a Crafter to one recipe.** Write a 3x3 recipe into a book, sign it, and put it in a Crafter. Each slot then takes only the item the recipe needs, and only that recipe is crafted. **No more jammed hopper-fed Crafters.**

<!-- After uploading screenshots to the gallery, paste their image URLs here, for example:
![A Crafter with ghost items showing the recipe](IMAGE_URL)
-->

---

## How it works

1. **Get a Crafter Recipe Book.** Craft it from a book and quill, a crafting table and an amethyst shard.
2. **Write a recipe.** Open the book and put items in the 3x3 grid. The result box shows what the grid crafts, using the game's normal recipes, including those from datapacks and other mods.
3. **Sign it.** The items you used are stored in the book, exactly as they were.
4. **Put the book in a Crafter.** It has its own slot beside the crafting grid.

From then on, the Crafter only works for that recipe.

---

## What the book does

- **Exact items only.** Each recipe slot takes exactly the item the book lists: same item, same name, same enchantments. By hand, by shift-click or by hopper. Anything else is refused.
- **Ghost items.** Empty recipe slots show faint items for what goes where. Hover one for the full tooltip.
- **Exact layout.** The Crafter crafts only when every recipe slot holds its item and all the others are empty. A half-filled grid never crafts a smaller or different recipe by accident.
- **Slots you don't need stay shut.** Slots the recipe leaves empty take nothing, so a hopper can't jam them.
- **Hoppers and comparators behave as in vanilla.** The Crafter's container is still 9 slots.

---

## More to play with

### Locked Crafter
Put a Crafter and a signed book in a crafting table to get a **Locked Crafter**. The book is already inside and can't be taken out. Break it with **Silk Touch** to move it whole. It's a normal Crafter underneath, so without the mod it's just a Crafter.

### Copy and reuse
- **Copy** a signed book in a crafting table with one blank book. A copy can be copied once more.
- **Wipe** a signed book in a grindstone to get a blank one back. Wiping an *original* gives back the items it was signed with. A copy refunds nothing, so nothing can be duplicated.

### Treasure to find
Rare signed books turn up in **mineshaft** and **village** chests. They hold valuable, mass-production recipes: hoppers, pistons, observers, comparators, rails, TNT, firework rockets, anvils, enchanting tables and more.

### Easy to carry
Recipe books and Locked Crafters fill only 1/64 of a **bundle** each, so one bundle holds a whole library.

### Recipe preview
Hover a signed book to see its recipe right in the tooltip: the grid, an arrow and the result.

### Lectern and bookshelf
The book works on a **lectern** and in a **chiseled bookshelf**. A lectern gives a comparator signal equal to the number of filled recipe cells.

---

## Make it yours

Everything is data-driven, so server owners and pack makers can change it without code:

| What | How |
|---|---|
| **Server rules** (title length, copy limits, wipe refunds, bundle size) | Datapack: `data/crafter_recipe/rules.json` |
| **Ban a recipe** | Datapack: the item tag `crafter_recipe:forbidden_results` |
| **Chest loot and chances** | Datapack: loot tables for mineshafts and villages |
| **Looks** (colours, ghost fade, heading style) | Resource pack: `style.json` and language files |
| **Your own colours** | `config/crafter_recipe.json`, or the settings screen in **Mod Menu** |

All the details are in the [features guide](https://github.com/atjay-mc/crafter-recipe/blob/main/docs/FEATURES.md).

---

## Requirements

- **A matching Minecraft version.** There is a separate file for each Minecraft version, and a file only works on the version it was built for. In the **Versions** tab, filter by your game version and download that one.
- **Fabric Loader** and **Fabric API**
- **Java 25**
- **Mod Menu** is optional, for the colour settings screen. The mod works the same without it.

**On a server:** the Crafter's rules and behaviour work on a dedicated server. Players need the mod on their client for the book screens, ghost items and tooltips.

**Safe to remove:** recipes are stored in vanilla item data, so removing the mod doesn't corrupt your world. The books are lost, and the Crafters stay normal.

---

## Early version

Crafter Recipe is young. If you find a bug or have an idea, please open an issue.

- **Source and issues:** [github.com/atjay-mc/crafter-recipe](https://github.com/atjay-mc/crafter-recipe)
- Licensed under the **MIT License**.
