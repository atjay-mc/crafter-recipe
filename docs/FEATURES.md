# Crafter Recipe: features

Everything the mod does, for players, server owners and pack authors. For the design and the reasons behind it see [PLAN.md](PLAN.md); for how to build and test see the README.

The mod adds one item, the **Crafter Recipe Book**. Write a 3x3 recipe into it and sign it. Put the signed book in a **Crafter** and the Crafter works only for that recipe: each slot takes only the item the recipe needs there, the recipe shows as faint items, and nothing else is crafted.

## The book

### Getting one

A book and quill, a crafting table and an amethyst shard (shapeless, any slots) give a blank Crafter Recipe Book. It sits in the creative tab Tools & Utilities, right after the book and quill. It does not stack.

### Writing a recipe

Use a blank book. A screen opens on a book page with a 3x3 grid, an arrow and a result box.

- Put items in the grid. The result box shows what the grid crafts, using the game's normal crafting recipes (also recipes from datapacks and other mods).
- **Sign** is available only when the grid makes something. A grid that matches no recipe, or a banned recipe, shows an empty result box and Sign stays greyed out.
- Sign opens a title page, as in a book and quill: type a title (up to 32 characters by default) and press **Sign and Close**, or **Cancel**. An empty title becomes "<item> RB", for example "Stick RB".
- Signing uses up the items in the grid. They are stored in the book, exactly as they were (a named or enchanted item stays named or enchanted).
- A signed book is final. It can't be edited.

### Reading a signed book

Using a signed book opens the same page, view-only: the recipe, the result and **Done**. Hover the book in the inventory for its tooltip:

- **By <player>** (not for a book found in the world, which has no signer) and **Recipe Book (Original)**, **(Copy)** or **(Copy of copy)**.
- **Makes N× item** (the count the recipe gave when signed).
- A short lore paragraph for some results, if a language file provides one.
- **Banned recipe** in red when the result is banned.

The book has its own icon, a dark teal recipe book; a signed one also has an enchantment glint. Two advancements go with it: **Written in Stone** (own a signed book) and **Recipe Duplicator** (own a copy).

### Copying

Put a signed book and one blank Crafter Recipe Book in a crafting table (any slots). You get one copy, one generation older. The original stays and the blank book is used up. A copy can be copied once more; a copy of a copy can't. A copy holds only the recipe, not the items. (Both limits, and copying itself, can be changed by a datapack.)

### Wiping with a grindstone

A signed book alone in a grindstone gives a fresh blank book.

- Wiping an **original** returns the items it was signed with, exactly as signed, into your inventory (dropped at your feet if it is full).
- Wiping a **copy** returns nothing, so the items can never be had twice.

### Lectern and bookshelf

The book can be put on a **lectern** (its recipe page shows, view-only, with Done and Take Book) and in a **chiseled bookshelf**. A lectern with a book gives a comparator signal equal to the number of filled recipe cells (1 to 9 for a signed book, 0 for a blank one).

## The Crafter

### The book slot

The Crafter's screen gains a slot for one signed book, in the left margin beside the fourth crafting slot. The crafting grid, the arrow and the result slot are moved 8 px to the right to make room. While the slot is empty it shows a faint Recipe Book as a hint.

- It takes only a signed book, one at a time. Shift-click moves a signed book in and out.
- The book is saved with the Crafter and dropped when the Crafter is broken.
- Hoppers and comparators don't see the book: the Crafter's container stays at 9 slots, so they behave as in vanilla.

### What the book does

- **Each recipe slot takes exactly the book's item**, by hand, shift-click or hopper: same item and same components (name, enchantments, other data). A renamed or differently enchanted item is refused.
- **Slots the recipe leaves empty take nothing.** While open they are filled faint red. Close or open them yourself, as in a plain Crafter.
- **Ghost items.** An empty recipe slot shows the item the recipe needs there, faint. Hovering it shows that item's tooltip, so you can read the exact name and enchantments.
- **Exact layout.** The Crafter crafts only when every recipe slot holds its item and all other slots are empty, and only if the recipe makes the book's result. A half-filled or over-filled grid never crafts a smaller or different recipe by accident (a firework with the wrong amount of gunpowder, one iron ingot becoming nuggets on the way to a pressure plate).
- **The result preview** follows the same rule: it shows a result only for the book's exact layout, so in-between recipes never appear.
- **Recipe slots can't be closed** while the book is in. One you had closed by hand opens, and goes back to closed when the book comes out.
- **Comparators** read the Crafter as in vanilla: items and closed slots count. Putting a book in changes nothing by itself (unless it reopens a slot you had closed).
- **A banned book** can't be put in. One that gets banned while inside takes no items and crafts nothing until you take it out.

### Putting a book in or taking it out

- When a book goes in (or is swapped), every item already in the Crafter that the book does not allow in its slot goes back to you (dropped at your feet if your inventory is full). Items that match stay.
- When the book is taken out, items sitting in slots that are closed again (those you had closed by hand) also go back to you, so nothing stays hidden under a crossed-out slot.

## Locked Crafter

A **Crafter and a signed book** (an original or a copy) in a crafting table, in any slots, give a **Locked Crafter**. A banned book gives a banned Locked Crafter, which takes no items and crafts nothing (a grindstone takes it apart); its tooltip says "Banned recipe". It is a Crafter named after the result ("Anvil Crafter"; plain "Crafter" if the result no longer exists), banned or not, until renamed in an anvil, with a glint; its tooltip shows "Redstone Blocks" in blue, as a Crafter does in creative search, and what it makes. Middle click on a placed one picks the Locked Crafter. Place it and the book is already in its slot.

- The book **can't be taken out** or swapped: a padlock (the cartography table's, as for a locked map) shows small on the bottom right of its slot, and its tooltip says so. Otherwise it behaves like a Crafter with a book.
- **Broken normally** it drops a plain Crafter and the book separately. **With Silk Touch** it drops the Locked Crafter intact, keeping a name given in an anvil. Its contents drop either way.
- In a **grindstone**, the Locked Crafter item alone gives back the Crafter (keeping a name given in an anvil) and the book.
- It is a normal Crafter underneath: without the mod it is just a Crafter.
- A datapack can turn the recipe off by filtering out `crafter_recipe:recipe/locked_crafter.json` (a `filter` entry in its `pack.mcmeta`).

## Bundles

Recipe books (blank or signed) and Locked Crafters don't stack, but in a **bundle** each takes only 1/64 of the space, like an item that stacks to 64. So one bundle carries many of them, mixed with other items.

## Books in the world

Signed books are generated into the world as loot:

- **Mineshafts:** about **5%** of the loot rolls of mineshaft chests and chest minecarts add one book.
- **Villages:** about **3%** of the loot rolls of the chests in village houses (armorer, toolsmith, temple, every house type and so on) add one book.

They are rare, like music discs. Every found book is an **Original** with no signer, and its recipe is picked, by weight, from a list of 19 recipes that are useful for mass production and made of valuable materials: hopper, dispenser, dropper, piston, sticky piston, observer, comparator, powered, activator and detector rails, TNT, a firework rocket (three gunpowder and a paper, the rockets that fly longest), blast furnace, anvil, enchanting table (diamonds), diamond pickaxe, daylight detector, brewing stand and shulker box.

A player who doesn't want a book's recipe can **wipe it in a grindstone**: as an Original it gives back the items it holds, exactly as listed (an anvil book gives iron blocks and ingots, an enchanting table book gives diamonds and obsidian). Copying the book first doesn't duplicate anything, because a copy refunds nothing.

**Datapack:** the chances and the recipes are loot tables, so a datapack changes them:
- `data/crafter_recipe/loot_table/books/found.json`: the weighted list. Each entry is a Crafter Recipe Book with the modifier `{"type": "crafter_recipe:set_recipe", ...}` (`"recipe"`: any crafting recipe id with a fixed layout, also from other mods; or `"cells"`: the nine items of the layout, `""` for an empty cell, which also works for special recipes such as the firework rocket; optional `"generation"` 0 (original, the default), 1 or 2; optional `"author"`).
- `chests/mineshaft_books.json` and `chests/village_books.json`: the chance (a `random_chance` `condition` on the pool) of a book in each place. Set a chance to 0 to turn a place off.
The book copies the recipe's own layout: a shaped recipe keeps its shape (centred in the grid), a shapeless one fills the cells in order, and each ingredient is the first item it accepts. A recipe id that does not exist, or a layout that matches no recipe, gives nothing and is logged (the entry's weight is still spent, so books appear a little less often). An ingredient that is a tag becomes the first item in the registry that fits (planks become oak planks): use `cells` to choose another.

## Server rules (datapack)

`data/crafter_recipe/rules.json` (a datapack replaces the file; it is read on every `/reload`):

| Key | Default | Meaning |
|---|---|---|
| `max_title_length` | 32 | Longest title a player can sign with (1 to 256) |
| `max_copy_generation` | 1 | A book can be copied while its generation is at most this (0 to 8) |
| `allow_copying` | true | Turns copying off completely |
| `wipe_refunds_original` | true | Whether wiping an original returns its items |
| `books_per_bundle` | 64 | How many recipe books or Locked Crafters fill a bundle (1 to 64; 1 is vanilla, one fills it) |

A bad value is logged and the default is used.

**Not enchantable:** a recipe book can't go into an enchanting table, and an anvil only renames it.

A book whose result or an ingredient no longer exists (its mod was removed) counts as banned.

A banned book turns **red** (icon `textures/item/recipe_book_banned.png`, chosen by the `crafter_recipe:banned` model condition) with a red name and no glint, as soon as the ban takes effect. A banned Locked Crafter shows a red name and no glint. A banned recipe's result box stays empty everywhere: the book page, the lectern and the hover preview (the ingredients still show).

**Banned recipes:** the item tag `crafter_recipe:forbidden_results` (empty by default). A recipe that crafts any item in the tag can't be signed and never generates in a chest, and an already signed book for it is marked "Banned recipe" and does nothing in a Crafter. A ban is by result item; it is only about books and does not stop the item being crafted normally.

## Looks (resource pack)

- `assets/crafter_recipe/style.json`: heading colour, bold and font, the ornament on or off and its colour, the colours of the "Banned recipe", "Makes" and lore lines, and the colour (`ghost_color`) and fade (`ghost_alpha`, 0 to 255, higher is fainter) of the ghost items and the empty book slot, and the fill of blocked slots (`blocked_color`, `blocked_alpha`, 0 to 255, higher is stronger).
- Language files: every text in the mod, and a lore paragraph per result item with the key `crafter_recipe.lore.<namespace>.<item>`.
- `assets/crafter_recipe/textures/item/recipe_book.png`: the book's icon. A pack can also replace the item definition (`items/recipe_book.json`), for example to give a signed book (it has `custom_data`) another icon.

The file is read on every resource reload (F3+T).

## Recipe preview

Hovering a signed book, or a Locked Crafter item, shows its recipe in the tooltip: the 3x3 grid, an arrow, and the result with how many it makes. Switch it off or on with **Recipe preview** at the top of the Mod Menu settings, or with `/crafterrecipe preview off` and `on`. A resource pack restyles it through vanilla's `container/slot` and `container/villager/trade_arrow` sprites.

## Per-player settings

An optional `config/crafter_recipe.json` overrides the colours for one player: `headingColor`, `ornamentColor`, `bannedColor`, `makesColor`, `loreColor`, `generationColor` (the "Original / Copy" line, blue by default; `generation_color` in a pack), `ghostColor`, `blockedColor` and the fade `ghostAlpha`. It wins over a resource pack. Edit it by hand, or use the settings screen in **Mod Menu** (optional: the mod works the same without it). The screen shows each setting with its current value in the box, a swatch and the hex code, and saves only what you changed from the default, so the file never freezes a pack's look.

## Compatibility

- Fabric, Minecraft 26.4 (snapshot 9), Fabric API. Mod Menu (22.0.0-alpha.7) is optional.
- Standalone: it needs no other mod. A link to Slot Control (shared ghost visuals) is planned, never required.
- The recipe lives in vanilla `custom_data`, no custom data component is registered, so removing the mod doesn't corrupt saves (the books are lost, the Crafters stay normal).
- Server-side rules and the Crafter's behaviour work on a dedicated server; players need the mod on the client for the screens, ghost items and tooltips.

## Not included (yet)

- A link to Slot Control (optional, planned).
- Hoppers or dispensers inserting a book, and filling a crafting table's grid from the inventory (not planned for the first version).
