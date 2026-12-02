# Crafter Recipe Book — Plan

Target: Minecraft **26.3** first, port later. All development happens on branch `mc-26.3`.

## Project status

- Repo: `atjay-mc/crafter-recipe` (GitHub), MIT license, author 1atharvad. Local folder: `minecraft_mods/recipe_box` (the author renames it at the end of a session; the root `package.json` wires the folder in, so update it then). Mod id `crafter_recipe`, item id `crafter_recipe:recipe_book`, package `dev.crafterrecipe` (renamed from `crafter_recipe_book` on 2026-12-01; class names keep `CrafterRecipeBook`).
- Sibling mods in this workspace: `slot_control`, `bundle_references`. `slot_control` was the template (Gradle wrapper, `scripts/`, `docs/`, `CHANGELOG.md`).
- **Done: step 1** (skeleton for 26.3, wired into the root `package.json`).
- **Done: step 2** (item `crafter_recipe:recipe_book` in `CrafterRecipeBookItems`, the `custom_data` helper `CrafterRecipeBookData`, shapeless recipe, advancement, lang, item model, 5 game tests). Lint, game tests and the client checklist (item, crafting, recipe book, mod removal) passed after the rename (2026-12-01). Committed on `mc-26.3`; not pushed yet (the git remote still needs to point at `atjay-mc/crafter-recipe`). The id rename to `crafter_recipe` / `crafter_recipe:recipe_book` is made but not yet re-tested.
- Next: build-order step 3 (the book screen).

### How the item looks and where it is
- Item model: vanilla's `minecraft:item/knowledge_book` (the green recipe-book icon) until the author draws a texture (grid pattern like the Crafter and crafting table). Not yet seen in the client.
- Creative tab: Tools and Utilities, right after the book and quill, using `net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents.modifyOutputEvent` and `insertAfter` (the old `itemgroup.v1` package does not exist in Fabric API 0.166.2+26.3). Not yet checked in the client.
- Recipe: shapeless, book and quill + crafting table + amethyst shard (the shard makes it a mid-game craft).
- Recipe book unlock: the advancement `data/crafter_recipe/advancement/recipes/misc/recipe_book.json` unlocks the recipe when the player picks up a book and quill. The vanilla `minecraft:recipe_unlocked` criterion is left out on purpose: on 26.3 its key is `recipes`, not `recipe`, and the value format is unconfirmed (it made registry loading fail).

## One-line summary

A new item, the **Crafter Recipe Book**, stores one signed 3×3 crafting recipe. Put it in a **Crafter** (via a new dedicated slot) and the Crafter is locked to that recipe: each of its 9 slots only accepts the item the recipe needs there, the recipe is shown as ghost items, and it only crafts that recipe.

## Why

- Hopper-fed crafters jam when the wrong item lands in the wrong slot, or when a partial grid matches a smaller recipe, or when a second signal crafts a smaller valid recipe from leftovers.
- Slot Control's locked slots try to solve this with real reference items, which breaks for unstackable items (a locked slot needs 2 items: the reference plus one to use).
- The book does it with a stored layout: nothing is placed in the Crafter for it, so there is no stack-size limit.

## Decisions made

| Topic | Decision |
|---|---|
| Separate mod? | Yes. Standalone; Slot Control is an optional integration only (matching ghost visuals). |
| Name | **Crafter Recipe Book** (mod id `crafter_recipe`). One item, no colours. |
| Item | A real registered item, stack size 1, signed or not. It is an ordinary item used like a book, not a block: it cannot be placed. It can be stored wherever a normal book can (chests, shulker boxes, hoppers, barrels; chiseled bookshelves need the item in the `minecraft:bookshelf_books` tag, lecterns in `minecraft:lectern_books`; both tags are added in `data/minecraft/tags/item/`. A lectern opens the book view-only, blank or signed, with the vanilla [Done] and [Take Book] buttons: the recipe page is drawn by `BookViewScreenMixin`, and `BookAccessMixin` gives the lectern one empty page to read; `LecternBlockEntityMixin` makes `hasBook()` true for our book, because the lectern menu closes itself when that is false). |
| Recipe | Shapeless: book and quill + crafting table + amethyst shard. |
| Data storage | **No custom data component is registered.** The recipe lives in vanilla `minecraft:custom_data` under a `crafter_recipe` key, with a helper like slot_control's `PinItemData` (`../slot_control/src/main/java/dev/slotcontrol/PinItemData.java`). Reason: removing the mod must never corrupt saves. |
| Mod removed | The book and the recipe stored in it are lost (unknown item ids are dropped; accepted). Crafters stay normal: vanilla ignores the unknown book slot data, real items stay, hoppers and comparators are unaffected. Not yet checked on 26.3. |
| Cells | Max one item per cell, 3×3 layout, each item stored with its position (cell index 0 to 8). Exact items, no tags. **Names and other data are stored too** (decided 2026-12-01): an item with a custom name, enchantments or any other component (also from other mods) is stored in full under `stacks` next to its plain id in `cells`, so a recipe can ask for exactly that item; a plain item stores only its id. A signed book's grid and the lectern show the stored items with their names and glint. |
| Signature and copies | A signed book records who signed it and its generation in its `custom_data` (`author`, `generation`). Its tooltip (added on the client with Fabric's `ItemTooltipCallback`, because `Item.appendHoverText` is deprecated in 26.3) shows "By <player>" and "Recipe Book (Original)" / "Recipe Book (Copy)" / "Recipe Book (Copy of copy)" in grey. It is copied like a written book, in a crafting table with no extra block (`RecipeBookCloningRecipe`): a signed book plus one **blank Crafter Recipe Book** gives one copy (one at a time: the book does not stack). The original stays, the blank book is used up, a book of generation 0 or 1 can be copied, a copy of a copy cannot. |
| Wiping (grindstone) | A signed book alone in a grindstone (either input slot) gives a **fresh blank book**: no recipe, name or signature. **Permanent**: the items it was signed with were consumed by signing and never come back, however rare they were (decided 2026-12-02). No XP. Done with `GrindstoneMenuMixin` (the result) and `GrindstoneInputSlotMixin` (the input slots accept a signed book). A blank book does not go in. |
| Small polish | Done 2026-12-02: the tooltip adds "Makes N× item" in gold (the count is stored as `count`; books signed before it show no line; the count is the one at signing and is left as is if a datapack later changes the recipe's yield, decided 2026-12-02 (the Crafter uses the live recipe and compares only the result item, so such a book still works; one whose result item changes or whose recipe is removed goes inert); the colour is `makesColor` in `config/crafter_recipe.json`, read at startup by `CrafterRecipeBookConfig`, no Mod Menu screen yet); page-turn sound when the screen flips between the recipe page and the title page (not on open or sign, as in a vanilla book); a signed book uses the written-book icon, a blank one the knowledge-book icon (an item model condition on `custom_data`; placeholders until the author draws textures); advancements "Written in Stone" (own a signed book) and "Recipe Duplicator" (own a copy), both via `inventory_changed` with a `custom_data` predicate. |
| Data-driven (2026-12-02) | (1) **Item tag `crafter_recipe:forbidden_results`** (empty by default, `data/crafter_recipe/tags/item/`): a recipe that crafts an item in it is banned. The grid still takes any item, but a banned recipe shows no result, so Sign stays greyed out and signing is refused, exactly like an invalid layout. A tag holds items, not recipe ids, so a ban is by result: every recipe making that item is banned. (First built as a ban on ingredients, changed the same day: bans belong on recipes.) Already signed books keep their recipe but are marked: if their result is banned later, the preview shows no result and says **"Banned recipe"** in red (on the book page, on the lectern page, and in the tooltip). While writing, the screen says the same under the empty result box when the grid matches a banned recipe (a synced menu flag; the client reads the tag itself for signed books and the lectern, because item tags are synced). **The Crafter must treat such a book as having no valid recipe** (step 5: refuse to craft when the book's result is banned, same check as `CrafterRecipeBookData.isBanned`). (2) **Lore per result item** from the language files: key `crafter_recipe.lore.<namespace>.<item>` (for example `crafter_recipe.lore.minecraft.stick`); when a key exists the tooltip shows it in italics, in `loreColor` of `config/crafter_recipe.json`. Any resource pack or mod can add keys; a few vanilla items ship as examples. (3) **Server rules** in `data/crafter_recipe/rules.json` (a datapack replaces the file; read on every data reload by `CrafterRecipeBookRules`): `max_title_length` (default 32, synced to the client's title box), `max_copy_generation` (default 1), `allow_copying` (default true); bad values are logged and give the default. (4) **Looks** in `assets/crafter_recipe/style.json` (a resource pack replaces it; read on every resource reload by `CrafterRecipeBookStyle`): heading colour, boldness and font, the ornament on or off and its colour, and the colours of the "Banned recipe", "Makes" and lore lines. (5) **The player's `config/crafter_recipe.json`** is an optional colour override that wins over the pack (`headingColor`, `ornamentColor`, `bannedColor`, `makesColor`, `loreColor`); it is never created by the mod. (6) Item icons and models, and every text, are resource pack assets already (`assets/crafter_recipe/items/recipe_book.json`, the lang files). **Principle (author, 2026-12-02): every setting and look is data; the core mechanics stay in code; the mod is built to be built on.** Not data-driven on purpose: the 3×3 layout, the storage format, the grindstone wipe and the page layout. |
| Page heading | Decided 2026-12-02: the recipe page heading reads "Recipe Book" (lang key `crafter_recipe.heading`; the item's own name already says "Crafter") and is bold and readable in dark gold-brown (vanilla's rune font `minecraft:alt` was tried 2026-12-02 and dropped: unreadable; a custom readable TTF can come later through the style file) with an ornamental rule and diamond above and under it, drawn with fills in `RecipePage.drawFrames` (no textures), so the book looks special. Shared by the book screen and the lectern view. |
| Redstone | **Almost none.** The Crafter's normal redstone pulse is vanilla, and the book has no redstone behaviour of its own. One exception (decided 2026-12-01): **a book on a lectern gives a comparator signal equal to the number of filled recipe cells** (1 to 9 for a signed book, 0 for a blank one), instead of vanilla's page-progress reading, which means nothing for a one-page recipe. A lectern with no book is 0. A chiseled bookshelf behaves as with any book (its comparator reads the last slot used). |
| Crafting bench | Out of scope for v1 (a crafting table has no inventory). Possible v2: auto-fill the grid from the player's inventory. |

## Behaviour spec

### The book screen
- Using the book opens a screen with the same 3×3 layout as the Crafter, a down arrow to a result slot that shows what the layout crafts, and the player's inventory open below, so single items can be added to the grid.
- **Real slots, one item per slot.** Items move from the player's inventory into the grid. Closing without signing returns them (copy the vanilla crafting table's close handling, which also covers disconnects and death).
- **Signing consumes the items.** Saving is signing: the items are stored in the book (one per used cell) and removed from the player. Signing needs a layout that matches a real recipe (the result slot shows it first).
- **A signed book is not editable**, like a signed written book. Using a signed book opens a read-only view of its recipe.
- The name is set when signing, like a normal book's title, and defaults to "&lt;result item&gt; RB" (for example "Stick RB"; RB = Recipe Book, changed 2026-12-02 because the tooltip already says "Recipe Book"). The anvil still works later.

### In the Crafter (signed book inserted)
The rule: **craft only if vanilla's recipe is valid AND (no book, or the layout matches the book exactly and gives the book's result).** Without a book the Crafter is plain vanilla. Signals are not touched: every active pulse is checked the same way, and repeated crafts of the same recipe from stacks are fine.
1. **Per-slot filter:** `canPlaceItem(slot, stack)` accepts only the item the book has for that cell. **Cells the book leaves empty are disabled slots**, shown crossed out like the Crafter's own disabled slots, and nothing can be put in them (decided 2026-12-01). The disabling is virtual: the Crafter reports those slots as disabled while the book is in it, but its stored disabled slots are not changed, so taking the book out restores what the player had set. The book is the guide for where each item goes, which makes hopper feeding safe.
2. **Ghost display:** the client draws a faint reference item in each empty recipe slot.
3. **No intermediate recipes:** the Crafter produces nothing unless every non-empty cell holds its item. Example: a book for a duration-2 firework rocket. Remove one gunpowder and vanilla would craft duration 1; add one more and vanilla would craft duration 3. With the book neither happens.
   - *Ready check:* wrap `asCraftInput()` in `CrafterBlock.dispenseFrom` and return `CraftingInput.EMPTY` unless the layout matches exactly (same mechanism as slot_control's `CrafterReferenceMixin`).
   - *Recipe check:* the matched recipe must give the book's result.
4. **Removing the book:** just drops the filters. Real items stay in the Crafter.
5. **Breaking the Crafter:** drop the book with it.

### Inserting a book into a Crafter with leftover items
- Slots whose items match their cell: fine, they stay.
- Any mismatch (wrong item, or an item in a cell the recipe leaves empty, which is about to become disabled): **refuse the insert** with an actionbar message ("empty the crafter first").
- Optional: sneak-click dumps the mismatched items, then inserts.

### Structure
- The Crafter's container stays at **9 slots** so hoppers and comparators behave as vanilla.
- The book lives in an extra block-entity field with its own NBT save.
- `CrafterMenu` gets one extra slot (client/server sync needed).
- Automated book insertion (hoppers, dispensers) is not in v1: players only.
- Reference mixins: `slot_control/src/main/java/dev/slotcontrol/mixin/` (`CrafterReferenceMixin` for the input wrap, `CrafterLockMixin` for `canPlaceItem`). Names confirmed to exist on 26.3: `dispenseFrom`, `asCraftInput`, `canPlaceItem`, `getContainerSize`.

## Build order

1. Project skeleton for 26.3 (Fabric, mod id, build config), copied from the `slot_control` layout; wire into the root `package.json`. **Done.**
2. Item, `custom_data` helper, recipe, advancement. **Done.**
3. **Written 2026-12-01, awaiting lint, game tests and the client check.** `CrafterRecipeBookMenu` (grid, preview, Sign via `clickMenuButton`, read-only view of a signed book), `CrafterRecipeBookMenus` (Fabric `ExtendedMenuType`), `CrafterRecipeBookItem` (`use` opens the menu), client `CrafterRecipeBookScreen` (page 1: a written-book page with the recipe laid out vertically (3x3 grid and result box with the crafting table's slot frames, an arrow pointing down), the book's [Sign] [Done] button row under it, then the inventory in the chest screen's panel; page 2: the book and quill title page with the title as plain page text and [Sign and Close] [Cancel]; the title goes to the server in `SignBookPayload`; a signed book is named by its title and gets the enchanted glow), `crafter_recipe.classtweaker` (makes `MenuScreens.register` accessible), 4 new game tests (grid lookup, sign stores and consumes, invalid recipe refused, signed book read-only; "close returns items" is checked in the client because game tests have no player connection). Book screen: a custom menu with the 3×3 real one-item slots, the result slot, a title field and a Sign button gated on a valid recipe; consume on signing, return on close; read-only view for signed books.
4. Crafter: extra book slot in the block entity + menu, NBT save, drop on break.
5. Filtering (`canPlaceItem` per cell) and the exact-layout craft check.
6. Insert/remove rules for leftover items, with messages.
7. Client ghost rendering of the recipe in the Crafter screen.
8. Optional: Slot Control integration (shared ghost visuals).
9. Tests (game tests): filtering, craft check, unstackable recipe, break/drop, book swap.

## Open questions

1. **Leftover items on insert:** refuse only, or also support sneak-dump?
2. **Insert method:** players only for v1 (current plan), or hoppers/dispensers later?
3. ~~Creative mode~~ Settled 2026-12-01: signing consumes the items in every game mode, creative included.
4. ~~Registry id~~ Settled 2026-12-01: `crafter_recipe:recipe_book`.
5. **What the Crafter compares per cell (step 5):** only the item id, or the id plus the stored name and data? The book now stores both. Not decided: the author's note on this ("for filtering only ...") was unclear and needs to be confirmed.

## Notes

- 26.3 API names confirmed from slot_control's `PinItemData`: `CustomData.copyTag()` / `CustomData.of(tag)`, `DataComponents.CUSTOM_DATA`, `CompoundTag.getCompoundOrEmpty` / `getLongOr`, `net.minecraft.world.item.ItemStack`, `org.jspecify.annotations.Nullable`. Confirmed by a build: `Identifier`, `Item.Properties.setId`, `getStringOr` / `putString`.
- The first design was a shulker-box-style item in 17 colours, placed on a surface with a comparator signal. It was replaced by this book design on 2026-11-19 and that code is gone.
- Slot Control's current locked-crafter logic (`CrafterReferenceMixin`, `CrafterLockMixin`) has the unstackable limitation; it could later move to the same stored-layout model.
