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
- [x] Quit and reload the world: the signed book still shows its name, glow and recipe.
- [x] Lectern: both a blank and a signed book can be placed on it. Right-clicking the lectern opens the book view-only for both: the recipe page (heading, grid with the stored items, arrow, result), no "Page 1 of 1" counter, no page arrows, and only the two vanilla buttons [Done] and [Take Book]. Nothing can be edited. [Take Book] gives the book back with its data. No error in the log.
- [x] Lectern comparator: with a comparator next to the lectern, a signed book gives a signal equal to its filled cells (a 2-plank stick recipe gives 2, a full 3×3 gives 9), a blank book gives 0, and an empty lectern gives 0. Swapping books updates the signal.
- [x] Chiseled bookshelf: both a blank and a signed book can be placed in it and taken back out with the data intact (name, glow, recipe). No error in the log.
- [x] Chiseled bookshelf comparator: it reads the last slot used, the same as with any book.

## Removal
- [x] Put the book in a chest, quit, remove the mod, load the world: it loads like vanilla, with a log warning about the unknown item only. The book is gone, and the chest and everything else in it are untouched.
- [x] Put the mod back: the lost book does not return (accepted; see docs/PLAN.md).
