# Crafter Recipe: manual client checklist

What the headless tests (`npm test`) cannot see. Run `npm run client`, make a creative world and `/give` yourself writable books, crafting tables and amethyst shards. Only the author ticks items. Minecraft 26.4 snapshot 9, branch `mc-26.4`.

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
- [x] A blank book, a signed book and a copy show the dark teal icon (signed ones with a glint) in the inventory, the hand, as a dropped item and as the faint icon in the empty book slot. No missing-texture cube.
- [x] Signing your first book unlocks the advancement "Written in Stone" (toast and chat); owning a copy unlocks "Recipe Duplicator". No advancement error in the log.
- [x] Grindstone: a signed book goes into either input slot (also with shift-click) and the output is a blank recipe book. A blank book does not go in. Taking it leaves a blank book with no name, glow, signature or recipe. (Changed 2026-12-02: an original gives its items back, see "Crafter filtering" below; a copy still gives nothing.)
- [x] Grindstone: a signed book together with another item gives no output. Vanilla grindstone use (enchanted or damaged items) still works.

## Crafter book slot (step 4)
- [x] Book slot place: a new slot with a grey frame sits left of the 4th crafting slot (the left slot of the middle row), in the left margin of the screen.
- [x] Book slot frame: its frame is not cut off by the screen's border, and it does not cover the title "Crafter" at the top left.
- [x] Gap: the crafting grid, the arrow/redstone icon and the result slot are moved 8 px to the right, leaving a gap of about 8 px between the book slot and the grid.
- [x] Crafting slots line up: each of the 9 crafting slots sits exactly inside its painted frame (items drawn in a slot are centred in the frame).
- [x] Result slot lines up: the result slot sits in its larger frame, and the frame is not cut off at the right border.
- [x] No leftovers: there are no old frames, double borders or stray lines at the old positions of the grid and the result.
- [x] Redstone icon: the icon (powered and unpowered) sits where the arrow is, between the grid and the result.
- [x] Inventory: the player's inventory and hotbar below are unchanged and still line up with their frames.
- [x] Hover and clicks: the hover highlight, the item tooltips and clicks happen on the slot you point at (try every crafting slot and the result).
- [x] Disabled slots (no book in the Crafter): click-toggled disabled slots show their crossed-out icon on the right slots, and the disabled-slot tooltip appears on them. With a book in, the slots cannot be toggled (see "Crafter filtering").
- [x] While the book slot is empty it shows the Recipe Book item faint, washed out the same way as the ghost items in the grid (same `ghost_color` and `ghost_alpha`), and the faint book disappears when a book is in the slot. A resource pack can change the look through the item model and `style.json`.
- [x] A signed book can be put in the slot (click, and shift-click from the inventory). A blank book, a stick or any other item cannot. Only one fits.
- [x] Shift-click on the book in the slot puts it back in the inventory, not into a crafting slot. Shift-click on a signed book when the slot is already full behaves as vanilla (it goes into a crafting slot).
- [x] The Crafter still crafts as vanilla with a book in the slot (steps 5 to 7 are not built): put planks in a column and a pulse crafts sticks as before. The slot has no effect on the crafting grid, the disabled slots or the result.
- [x] With a book in the Crafter, hoppers above, below and beside it never move the book (they only move items in and out of the 9 crafting slots, as in vanilla), and a comparator reads the same as without a book (the book is not counted).
- [x] Close and reopen the Crafter, and quit and reload the world: the book is still in the slot, with its name and glow.
- [x] Break the Crafter: the book drops with the items (in survival and creative). Break a Crafter with an empty book slot: nothing extra drops.
- [x] With a second player (or after relogging) the slot shows the same book; changing it updates for both while the screen is open.
- [x] No error in the log when opening, filling or emptying the slot, and a normal Crafter without a book is unchanged.

## Crafter filtering (step 5) and the grindstone refund
Set up: a signed book for a recipe you can test, for example 2 oak planks in a column (sticks). Also sign one with a named or enchanted item, for example the vanilla dispenser: 7 cobblestone, 1 redstone and an enchanted bow (`/give @s bow[enchantments={power:3}]`).
- [x] With the stick book in the Crafter's book slot, the 7 cells the recipe leaves empty are crossed out like vanilla's disabled slots, the 2 plank cells are open, and nothing can be put in a crossed-out cell (click or shift-click).
- [x] A plank goes into a plank cell. A stick, a different plank type or a renamed plank does not. Taking the book out removes the cross-outs and gives back exactly the slots you had set before.
- [x] With a book in the Crafter, clicking an empty crafting slot with an empty hand does not cross it out or open it (no click sound), neither a crossed-out slot nor an open one. Hovering a crossed-out slot shows no "click to enable" hint with a book in. Without a book, clicking toggles slots and the hint shows, as in vanilla.
- [x] Close a slot by hand first (click it with no book in), one the stick recipe needs (cell 2 or 5) and one it does not. Put the stick book in: the needed slot is open again and takes a plank, the unneeded one stays crossed out. Take the book out: your hand-closed slots are closed again as before.
- [x] Fill a Crafter with a mix first (a plank, a cobblestone, some dirt in slots the stick recipe leaves empty), then put the stick book in: the plank in a plank cell stays, everything else goes back to your inventory, so nothing hides under a crossed-out slot.
- [x] Hand-closed slot, then the book: close a slot the stick recipe needs by hand, put the stick book in (it opens), put a plank in it, then take the book out. The slot is closed again and the plank goes back to your inventory (or drops at your feet), not left under the crossed-out slot.
- [x] Swap one signed book for a different one while the Crafter holds items: the items the new book does not allow come back to you, the others stay. With a full inventory, the returned items drop at your feet.
- [x] Put a banned book in a loaded Crafter: every item comes back to you.
- [x] In-between recipes stay hidden: with a book for a recipe that passes through a smaller one (for example iron ingots side by side for a heavy weighted pressure plate: 1 iron ingot alone is nuggets in vanilla), filling the grid one item at a time never shows the smaller recipe's result in the result slot. Only the full layout shows the book's result. Also try the stick book: 1 plank alone (a button in vanilla) shows nothing.
- [x] Break the rule on purpose: put a named plank into a plain plank cell, by hand or with a hopper. It is refused both ways.
- [x] Power the Crafter with the right 2 planks: it crafts sticks as usual. With a plank missing, it crafts nothing (no stick, the usual failed-craft click and smoke). With the right planks plus a stray item in a closed cell (put it in before the book), it crafts nothing.
- [x] The vanilla firework case: a book for a rocket with 2 gunpowder crafts only with exactly that, not with 1 or 3.
- [x] A book signed with an enchanted bow only accepts a bow with exactly the same enchantments: another bow, an unenchanted bow or a bow with Power II is refused, and the enchanted dispenser crafts with the right one.
- [x] A comparator on the Crafter with the stick book in reads 9 when both planks are in, and less with fewer (closed cells count as full, as with disabled slots). With no book it reads as vanilla.
- [x] A hopper above the Crafter fills only the plank cells with planks and ignores the closed cells. A hopper with a mix of items puts in only the right ones.
- [x] Banned recipe: with the `forbid_sticks` pack enabled, a Crafter holding the stick book has every slot crossed out and crafts nothing. Disabling the pack brings it back.
- [x] Quit and reload the world with the book in a Crafter: the book, the cross-outs and the filters are back, and the Crafter's own disabled slots are the ones you set (not the book's).
- [x] Two players: one sees the other's book go in and out, with the cross-outs updating while both have it open.
- [x] Grindstone refund: wipe an ORIGINAL book (a freshly signed one): taking the blank book gives you back the signed items exactly (a named plank keeps its name, an enchanted bow its enchantments), also with shift-click. Nothing is duplicated: the book is blank and the items come back once.
- [x] Grindstone, copy: wipe a COPY: you get the blank book and nothing else. The original, if you kept it, is untouched.
- [x] Grindstone, full inventory: with a full inventory the returned items drop at your feet.
- [x] With `"wipe_refunds_original": false` in a datapack's `rules.json` and `/reload`, wiping an original returns nothing.

## The Crafter keeps vanilla behaviour (revised step 5)
These replace the items above about slots the book closes.
- [x] With the stick book in, the 7 slots the recipe leaves empty are open with a faint red fill and take nothing (click, shift-click, hopper). Clicking one closes it (crossed out, no red) and clicking again opens it.
- [x] The 2 plank slots cannot be closed by clicking and show no "click to disable" hint.
- [x] A comparator reads the same before and after putting the book in; closing an unused slot or adding a plank raises it, as in vanilla.
- [x] Close a plank slot by hand, put the book in (it opens), put a plank in, reload the world, take the book out: the slot is closed again and the plank comes back to you.
- [x] A banned book cannot be put in the book slot (click or shift-click).
- [x] Mod Menu: "Blocked slot color" changes the red fill; `blocked_alpha` in a resource pack changes its strength.

## Ghost items (step 7)
Set up: a Crafter with the stick book (2 planks in a column) in the book slot, and later the enchanted dispenser book.
- [x] Empty recipe cells: the 2 plank cells each show a faint plank (washed out, clearly different from a real item). The 7 closed cells show only the crossed-out icon, no ghost.
- [x] A real item hides its ghost: put a plank in a cell and the ghost goes, the real plank looks normal. Take it out and the ghost comes back.
- [x] The ghost is faint enough to tell apart: put a real plank in one cell and compare it with the ghost in the other.
- [x] Hover: hovering a ghost shows the item's tooltip (for the enchanted dispenser book: the bow with its enchantments; for a named plank, its name). Hovering with an item in the cursor shows no ghost tooltip.
- [x] Exact items: a book signed with a named or enchanted item shows that item as the ghost, with its glint.
- [x] No book, a blank book never goes in, and a banned book (with the `forbid_sticks` pack) shows no ghosts.
- [x] Taking the book out removes all ghosts at once; putting it back brings them back.
- [x] Style: a resource pack with `"ghost_alpha": 40` makes the ghosts stronger, `"ghost_alpha": 220` makes them fainter, and `"ghost_color": "#FF5555"` tints them (F3+T to reload). The config's `ghostColor` wins over the pack.
- [x] Items in the book slot and in the result slot never get a ghost, and the ghosts line up with the shifted grid.

## Recipe preview on hover
- [x] Hovering a signed book (inventory, Crafter slot, creative) shows the 3x3 recipe, an arrow and the result with its count; a named or enchanted ingredient looks so. A blank book shows no picture.
- [x] `/crafterrecipe preview off` hides it at once and says so; `on` brings it back; the choice survives a restart.
- [x] Mod Menu: the "Recipe preview" row at the top switches it, matches what the command set, and Reset all turns it on.

## Locked Crafter
- [x] A Crafter plus a signed book in a crafting table gives "<result> Crafter" with a glint; a blank or banned book gives nothing.
- [x] Placed, the book is already in its slot, the recipe guides show, and the book cannot be clicked, shift-clicked or swapped out. It crafts when powered.
- [x] Broken with a normal tool: a plain Crafter, a normal signed book (removable from another Crafter) and the contents drop.
- [x] Broken with Silk Touch: the Locked Crafter drops intact (with the contents beside it), places again with the book, and the pickaxe wears.
- [x] Grindstone: the Locked Crafter alone gives a plain Crafter and the book back.
- [x] Quit and reload: a placed Locked Crafter is still locked.

- [x] A Locked Crafter shows a small padlock on the bottom right of the book slot, drawn over the book, and hovering the book says "Locked in this Crafter". A normal Crafter with a book shows neither.

- [x] Hovering a Locked Crafter item shows a gold "Makes N× item" line and its recipe like a signed book does; `/crafterrecipe preview off` hides it too. A plain Crafter shows no picture.

- [x] Rename a Locked Crafter in an anvil, place it and break it with Silk Touch: it drops with the new name, still locked. It never stacks with another Crafter.

- [x] The Locked Crafter's tooltip shows "Redstone Blocks" in blue under its name, once (also in creative search).
- [x] Middle click on a placed Locked Crafter: creative gives that Locked Crafter (renamed ones keep the name); survival selects it if you carry the same one. On a plain Crafter it is vanilla.

- [x] A bundle takes several recipe books and Locked Crafters, its fill bar moving 1/64 for each; they come out unchanged. A plain Crafter still weighs as in vanilla.

- [x] With sticks banned (`forbid_sticks`), a Crafter plus a stick book gives a "Stick Crafter" in red (red "Banned recipe" line in the tooltip, nothing about the ban in the name; lift the ban and the red goes); placed, nothing goes in and it crafts nothing; the grindstone takes it apart.
- [x] A recipe book cannot be put in an enchanting table (click or shift-click), and an anvil gives nothing for book plus enchanted book (also in creative); renaming still works.
- [x] Creative: middle click the padlocked book: the copy is a normal book (removable from another Crafter) once in your inventory.
- [x] With `doTileDrops` off (`/gamerule block_drops false`), a Silk Touch break loses nothing you would not lose in vanilla, and creates no copy.
- [x] A datapack with `"books_per_bundle": 1` and `/reload`: one book fills a bundle again, on the client too.

- [x] Enable `forbid_sticks` while holding a stick book and a stick Locked Crafter: the book icon turns red, both names turn red and the glint goes; disable the pack and they return to normal. No missing-texture or model error in the log.

- [x] A banned book's hover preview, its page on a lectern and a Banned Crafter's preview show the ingredients but an empty result box.
- [ ] After the review fixes: the Crafter's book slot frame looks like the other slots; Silk Touch still drops a Locked Crafter whole.
- [ ] A renamed Locked Crafter taken apart in a grindstone gives a Crafter with that name.
- [ ] Set `bannedColor` in the settings screen: the "Banned recipe" tooltip line (book and banned Locked Crafter) takes that color.

## Removal
- [x] Put the book in a chest, quit, remove the mod, load the world: it loads like vanilla, with a log warning about the unknown item only. The book is gone, and the chest and everything else in it are untouched.
- [x] Put the mod back: the lost book does not return (accepted; see docs/PLAN.md).

## Settings screen (Mod Menu)
Mod Menu 22.0.0-alpha.7 (the 26.4 release) loads in the dev client.
- [x] Without Mod Menu installed the mod loads and works as before (no error about a missing class).
- [ ] With Mod Menu, the mod shows its icon (a closed dark teal hardcover book, drawn in 3D with its spine and page edges, with a gold frame and an empty 3x3 grid on the cover) and has a settings button that opens the screen: a header with the title, a scrolling list in two sections (Book colors, Crafter slots) on the vanilla list background, and Reset all and Done in the footer. Each setting sits on a single row (name on the left; input box, swatch and value on the right), its description is grey text right under the row (no hover needed), and the list scrolls on small windows or large GUI scales.
- [x] Every box starts filled with the value in use: the saved one, else the resource pack's, else the built-in default (for example `#7A4A0A` for the heading, `128` for the fade). A swatch and the hex show beside each colour; a value equal to the default is grey, a changed one is green; typing a colour (`#FF5555` or `gold`) updates the swatch live; text that is not a colour shows "Not valid".
- [x] The ghost fade box takes 0 to 255; other text shows "Not valid".
- [x] Done saves only what differs from the default: `config/crafter_recipe.json` appears with just the keys you changed, and the new colours show at once (tooltips, the book page, the ghost items) without F3+T. Change a value back to its default and it disappears from the file, so the file never freezes the pack's look.
- [x] Reset all puts every box back to its default; Done then leaves an empty `{}` file and the pack's look is back.
- [x] The saved file wins over a resource pack's `style.json`, and a hand-written file is read into the boxes when the screen opens.
- [x] Resizing the window keeps what was typed.

## Books in the world (loot)
Needs a new world (or newly generated chunks). Handy: `/locate structure minecraft:mineshaft`, `/locate structure minecraft:village_plains`, `/give @s crafter_recipe:recipe_book`. To see books quickly, set the chances to 1.0 in a datapack (`chests/mineshaft_books.json` and `chests/village_books.json`, `"chance": 1.0`) and generate new chunks.
- [x] With the chance at 1.0, mineshaft chests and chest minecarts hold a book now and then (open several). With the default chances (5% and 3%) books are rare, like music discs.
- [x] With the chance at 1.0 in `chests/village_books.json`, the chests in village houses (armorer, temple, a plain house) hold a book now and then; with the default 3% they are rare.
- [x] A found book's tooltip shows "Recipe Book (Original)" and "Makes N× item" but no "By" line; it works in a Crafter like any signed book.
- [x] Wiping a found book in a grindstone gives a blank book and the items it holds (for example a hopper book gives 5 iron ingots and a chest; the rocket book gives 3 gunpowder and a paper). A copy made from it first refunds nothing, and the original still refunds once.
- [x] The rocket book, in a Crafter with the three gunpowder and the paper in their cells, crafts 3 firework rockets that fly longest (flight duration 3).
- [x] Reloading the world does not add more books.
- [x] Turn a place off with `"chance": 0.0` in a datapack and `/reload`: new chests there get no books.
- [x] Change one entry's `"recipe"` in `books/found.json` to another crafting recipe id (or a bad one): the new recipe appears, a bad id gives nothing and the log says why.

