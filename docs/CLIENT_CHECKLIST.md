# Crafter Recipe Book: manual client checklist

What the headless tests (`npm test`) cannot see. Run `npm run client`, make a creative world and `/give` yourself writable books, crafting tables and amethyst shards. Only the author ticks items. Minecraft 26.3, branch `mc-26.3`.

This list covers the item, its recipe, its advancement and the book menu (step 3a). Add sections as later steps land (the book screen, signing, the Crafter slot, filtering, ghost items). Before a client check, `npm run lint` and `npm test` must pass.

## Item
- [x] Creative inventory > Tools & Utilities: one Crafter Recipe Book sits right after the book and quill. No error in the log about the creative tab.
- [x] The name reads "Crafter Recipe Book" (no raw `item.recipe_box...` key).
- [x] `/give @s crafter_recipe:recipe_book 64` gives one item, not a stack (stack size 1).
- [x] It renders as the vanilla recipe book (the green knowledge book) in the inventory, the hand and as a dropped item. No missing-texture cube and no model error in the log.

## Crafting
- [x] A book and quill + a crafting table + an amethyst shard (shapeless, any slots) gives a Crafter Recipe Book.
- [x] A normal (written) book instead of the book and quill, a chest instead of the table, or no amethyst shard, crafts nothing.

## Recipe book (survival, fresh world)
- [x] Before picking up a book and quill, the recipe is not in the recipe book.
- [x] After picking up a book and quill (`/give` counts), the recipe appears in the crafting table's recipe book, and clicking it fills the grid when you have all three items.
- [x] No data-loading error or warning mentioning `crafter_recipe` in the log at startup or when the advancement triggers.

## Book screen (step 3)
- [x] Right-click a blank book: a written-book page opens on top with the recipe drawn vertically (3×3 grid, arrow pointing down, result box) on the off-white page, then the [Sign] [Done] button row under the book, then your inventory in the chest-style panel with rounded corners. Text on the page is the normal book font (black, no shadow). No error in the log. (The screen is about 320 px tall: use GUI scale 2.)
- [x] Each grid cell takes one item only (a stack of 64 puts one in). Shift-click moves items between inventory and grid.
- [x] Put in a real recipe (for example 2 planks in a column): the result box shows the item and Sign becomes active. With an invalid layout the box is empty and Sign is greyed out. The result box cannot be clicked or taken.
- [x] Close the screen without signing (Escape): the grid items come back to your inventory.
- [x] [Sign] flips the page to "Enter Book Title:" with the title typed as plain page text, the warning, and [Sign and Close] [Cancel] in the same button row, like signing a book and quill. [Done] closes the screen and returns the grid items. Typing `e` in the title does not close the screen. Cancel and Escape go back to the recipe page with the grid intact.
- [x] On the title page "Enter Book Title:", the title you type and "By <your name>" are centred on the page, the cursor blinks after the title, and the warning is below. Backspace, arrow keys and paste work in the title.
- [x] A signed book's tooltip shows "By <your name>" in grey, as a written book does. (Changed: the tooltip is now built from the book's data, and also shows "Original". Recheck.)
- [x] A signed book's tooltip shows "By <your name>" and "Original" in grey. A blank book's tooltip shows neither.
- [x] Copying: a signed book plus one blank recipe book (any slots in a crafting table) gives one copy. The original stays in the grid and the blank book is used up. The copy's tooltip says "Copy of original", and has the same name, glow, recipe and author, and a copy opens read-only with the same recipe.
- [x] A copy of a copy ("Copy of a copy") cannot be copied: the crafting table shows no result. Nothing is crafted with two blank books, with a Writable Book instead of a blank recipe book, with two signed books, or with other items in the grid.
- [x] Typing in the title box works: letters, backspace, arrow keys. An empty title gives the default "<item> Recipe Book" name; a typed title becomes the name.
- [x] A signed book can be renamed in an anvil, like any item: the typed name replaces the title or the default name. The glow, the "By <name>" line and the recipe stay.
- [x] Survival: "Sign and Close" consumes the grid items and closes the screen. The book is named with the title you typed, or "&lt;item&gt; Recipe Book" (for example "Stick Recipe Book") if the title was blank, and has the enchanted glow.
- [x] Creative: signing also consumes the grid items, the same as in survival.
- [x] Right-click the signed book: the recipe page shows the stored recipe, has no Sign button, and nothing can be moved or taken. Closing gives nothing back.
- [x] Sign a recipe that has an item with a custom name (renamed in an anvil) or an enchantment in one cell: the signed book's grid shows that item with its name and glint (hover for the name and enchantments), plain items stay plain, and the lectern view shows the glint too.
- [x] A copy of that book keeps the same stored items.
- [x] On the title page nothing under the page reacts: no item tooltips, clicks or dropping the carried item (the hidden slots are fully inert), and going back to the recipe page restores them.
- [x] Quit and reload the world: the signed book still shows its name, glow and recipe.
- [x] Lectern: both a blank and a signed book can be placed on it. Right-clicking the lectern opens the book view-only for both: the recipe page (heading, grid with the stored items, arrow, result), no "Page 1 of 1" counter, no page arrows, and only the two vanilla buttons [Done] and [Take Book]. Nothing can be edited. [Take Book] gives the book back with its data. No error in the log.
- [x] Lectern comparator: with a comparator next to the lectern, a signed book gives a signal equal to its filled cells (a 2-plank stick recipe gives 2, a full 3×3 gives 9), a blank book gives 0, and an empty lectern gives 0. Swapping books updates the signal.
- [x] Chiseled bookshelf: both a blank and a signed book can be placed in it and taken back out with the data intact (name, glow, recipe). No error in the log.
- [x] Chiseled bookshelf comparator: it reads the last slot used, the same as with any book.

## Polish and grindstone (2026-12-02)
- [x] Tooltip generation lines now read "Recipe Book (Original)", "Recipe Book (Copy)" and "Recipe Book (Copy of copy)" (the older checklist lines above that say "Original" or "Copy of original" mean these). An empty title now gives "<item> RB" (for example "Stick RB") instead of "<item> Recipe Book".
- [x] A signed book's tooltip adds "Makes 4× Oak Planks" style line in grey (for a 2-plank stick recipe: "Makes 4× Stick"). A blank book has no such line.
- [x] The "Makes ..." line is now gold, not grey (recheck the line above for the colour).
- [x] Data-driven look and rules (supersedes the old config-file check: the mod no longer creates `config/crafter_recipe.json`).
  - [x] Config override: a `run/config/crafter_recipe.json` with `{"makesColor": "aqua"}` makes only the "Makes" line aqua after a restart. `{"makesColor": "banana"}` logs a warning and keeps gold.
  - [x] Resource pack: a pack with `assets/crafter_recipe/style.json` (for example `{"heading_color": "#2255AA", "ornament": false, "makes_color": "#55FF55"}`) is picked up with F3+T, no restart: blue heading, no ornaments, green "Makes" line. A key the pack leaves out keeps the built-in value. The config's `makesColor` still wins over the pack.
  - [x] Resource pack font: `"heading_font": "minecraft:uniform"` (or a font the pack adds) changes the heading font; a bad id logs a warning and keeps the normal font.
  - [x] Datapack rules: a datapack with `data/crafter_recipe/rules.json` of `{"max_title_length": 8, "max_copy_generation": 0, "allow_copying": true}` and `/reload`: the title box stops at 8 characters (also if the book is already open), a copy of an original works but a copy of a copy does not. `{"allow_copying": false}`: nothing can be copied. Removing the pack and reloading restores 32, 1 and copying.
  - [x] A bad rules value (for example `"max_title_length": "long"`) logs a warning and keeps the default.
- [x] Lore: a signed book whose result is a stick, torch, crafting table, oak planks or iron nugget shows an italic purple paragraph under "Makes ...". Other results show none. `loreColor` in `config/crafter_recipe.json` changes its colour (restart). A resource pack adding `crafter_recipe.lore.minecraft.<item>` to its lang file adds lore for that item.
- [x] Banned recipes: add a datapack file `data/crafter_recipe/tags/item/forbidden_results.json` with `{"values": ["minecraft:stick"]}` and `/reload`. Any item can still be placed in the grid, but the 2-plank stick recipe shows an empty result box and Sign is greyed out; other recipes (for example planks from a log) still show a result and can be signed. Removing the file and reloading allows it again.
- [x] Ornamental heading: the page heading "Recipe Book" (not "Crafter Recipe Book": the item's name already says that) is bold, readable, dark gold-brown (the rune font was tried and dropped: unreadable), with a thin gold rule and a small diamond in the middle both above and under it, on the book screen (blank and signed) and on the lectern page. It is centred, does not touch the grid frames below, and fits the page width.
- [x] Banned notice: with the `forbid_sticks` pack enabled, a 2-plank grid in a blank book shows a red "Banned recipe" under the empty result box, and it disappears when the layout changes or the pack is disabled. A stick book signed before the pack was enabled shows "Banned recipe" in red as the last tooltip line, on its opened page, and on the lectern page; disable the pack and all three go away.
- [x] The page-turn sound plays only when the page flips ([Sign] to the title page, [Cancel] or Escape back), as in a vanilla book. Opening the book and signing it make no sound.
- [x] A blank book shows the green knowledge-book icon; a signed book (and a copy) shows the written-book icon, in the inventory, the hand and as a dropped item.
- [x] Signing your first book unlocks the advancement "Written in Stone" (toast and chat); owning a copy unlocks "Recipe Duplicator". No advancement error in the log.
- [x] Grindstone: a signed book goes into either input slot (also with shift-click) and the output is a blank recipe book. A blank book does not go in. Taking it leaves a blank book with no name, glow, signature or recipe, and the grid items from the old recipe are not returned.
- [x] Grindstone: a signed book together with another item gives no output. Vanilla grindstone use (enchanted or damaged items) still works.

## Removal
- [x] Put the book in a chest, quit, remove the mod, load the world: it loads like vanilla, with a log warning about the unknown item only. The book is gone, and the chest and everything else in it are untouched.
- [x] Put the mod back: the lost book does not return (accepted; see docs/PLAN.md).
