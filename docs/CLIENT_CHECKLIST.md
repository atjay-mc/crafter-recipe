# Crafter Recipe Book: manual client checklist

What the headless tests (`npm test`) cannot see. Run `npm run client`, make a creative world and `/give` yourself writable books, crafting tables and amethyst shards. Nothing here has been ticked yet. Minecraft 26.3, branch `mc-26.3`.

This list covers the item, its recipe and its advancement. Add sections as later steps land (the book screen, signing, the Crafter slot, filtering, ghost items).

## Item
- [x] Creative inventory > Tools & Utilities: one Crafter Recipe Book sits right after the book and quill. No error in the log about the creative tab.
- [x] The name reads "Crafter Recipe Book" (no raw `item.recipe_box...` key).
- [x] `/give @s crafter_recipe_book:crafter_recipe_book 64` gives one item, not a stack (stack size 1).
- [x] It renders as the vanilla recipe book (the green knowledge book) in the inventory, the hand and as a dropped item. No missing-texture cube and no model error in the log.

## Crafting
- [x] A book and quill + a crafting table + an amethyst shard (shapeless, any slots) gives a Crafter Recipe Book.
- [x] A normal (written) book instead of the book and quill, a chest instead of the table, or no amethyst shard, crafts nothing.

## Recipe book (survival, fresh world)
- [x] Before picking up a book and quill, the recipe is not in the recipe book.
- [x] After picking up a book and quill (`/give` counts), the recipe appears in the crafting table's recipe book, and clicking it fills the grid when you have all three items.
- [x] No data-loading error or warning mentioning `crafter_recipe_book` in the log at startup or when the advancement triggers.

## Removal
- [x] Put the book in a chest, quit, remove the mod, load the world: it loads like vanilla, with a log warning about the unknown item only. The book is gone, and the chest and everything else in it are untouched.
- [x] Put the mod back: the lost book does not return (accepted; see docs/PLAN.md).
