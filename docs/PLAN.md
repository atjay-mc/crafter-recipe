# Recipe Box — Plan

Working name: **Recipe Box** (alternatives: Crafter Blueprints, Blueprint Crafter). Target: Minecraft **26.3** first, port later.

## Project status

- Repo: `adjay-mc/recipe-box` (GitHub), MIT license, author 1atharvad. Local folder: `minecraft_mods/recipe_box` (git initialized; Gradle build, scripts, CI workflows, entrypoints, an empty mixin config and a game test file are in place; no mod features yet).
- Sibling mods in this workspace: `slot_control`, `bundle_references`. The root `package.json` runs build/test/release scripts across them, and `recipe_box` is already wired in there. `slot_control` was the template (Gradle wrapper, `scripts/`, `docs/`, `CHANGELOG.md`).
- Done: build-order step 1 (skeleton for 26.3, wired into the root `package.json`).
- Next step: build-order step 2 (Recipe Box item, data component, recipe).

## One-line summary

A new item, the **Recipe Box**, stores one 3×3 crafting recipe. Insert it into a **Crafter** (via a new dedicated slot) and the crafter is locked to that recipe: each of its 9 slots only accepts the item the recipe needs, the recipe is shown as ghost items, and it only crafts that recipe.

## Why

- Hopper-fed crafters jam when the wrong item lands in the wrong slot, or when a partial grid matches a smaller recipe.
- Slot Control's locked slots try to solve this with real reference items, which breaks for unstackable items (a locked slot needs 2 items: the reference plus one to use).
- The Recipe Box does it virtually: it holds no items in the crafter, so there is no stack-size limit.

## Decisions made

| Topic | Decision |
|---|---|
| Separate mod? | Yes. Standalone; Slot Control is an optional integration only (matching ghost visuals). |
| Reference items | **Virtual.** Nothing is placed in the crafter. The box defines filters + ghost display. |
| Redstone | The box is not one of the 9 slots, so the comparator reads only real contents (vanilla behavior). It acts only as a blueprint. |
| Unstackables | Work: one item per slot is a complete, valid input. |
| Box contents | Max one item per cell, 3×3 layout, stored as a ghost layout in a data component (not real inventory). |
| Box recipe | Crafted from shulker shell(s). Stack size 1. Exact recipe TBD. |
| Crafting bench | Out of scope for v1 (a crafting table has no inventory). Possible v2: auto-fill the grid from the player's inventory. |

## Behavior spec

### The box
- Holds a 3×3 pattern plus the recipe result (for tooltip and preview).
- Written by **imprinting** or by **hand-filling** (open question below).

### In the crafter (box inserted)
1. **Per-slot filter:** `canPlaceItem(slot, stack)` accepts only the item the box has for that cell. Cells the box leaves empty accept nothing.
2. **Ghost display:** the client draws a faint reference item in each empty recipe slot.
3. **Recipe lock:** the crafter only crafts when every non-empty recipe cell holds its item. Vanilla then consumes one item per slot as normal.
   - *Ready check:* wrap the crafter's input read; return an empty input unless all recipe cells are filled (stops a partial grid matching a smaller recipe).
   - *Recipe check:* the matched recipe must be the box's recipe (or produce the same result).
4. **Removing the box:** just drops the filters. Real items stay in the crafter. No cleanup needed.
5. **Breaking the crafter:** drop the box with it. No fake items exist, so there is nothing to strip.

### Inserting a box into a crafter with leftover items
- Slots whose items match their cell: fine, they stay.
- Any mismatch (wrong item, or an item in a cell the recipe leaves empty): **refuse the insert** with an actionbar message ("empty the crafter first").
- Optional: sneak-click dumps the mismatched items, then inserts.

### Structure
- The crafter's container stays at **9 slots** so hoppers and comparators behave as vanilla.
- The box lives in an extra block-entity field with its own NBT save.
- `CrafterMenu` gets one extra slot (client/server sync needed).
- Automated box insertion (hoppers, dispensers) is not in v1: players only.

## Build order

1. Project skeleton for 26.3 (Fabric, mod id, build config), copied from the `slot_control` layout; wire into the root `package.json`.
2. Recipe Box item, data component, recipe (shulker shell).
3. Box GUI: imprint / fill the 3×3 pattern, result preview, validation.
4. Crafter: extra box slot in block entity + menu, NBT save, drop on break.
5. Filtering (`canPlaceItem` per cell) and the ready/recipe checks.
6. Insert/remove rules for leftover items, with messages.
7. Client ghost rendering of the recipe in the crafter screen.
8. Optional: Slot Control integration (shared ghost visuals).
9. Tests (gametests): filtering, ready check, unstackable recipe, comparator unchanged, break/drop, box swap.

## Open questions

1. **Imprint vs hand-fill:** blank box imprinted from a crafting grid (validated, with result preview), or fill the 9 cells by hand (simpler, but invalid layouts just never craft)?
2. **Tags / flexible ingredients:** store the exact item, or the ingredient so any tag member is accepted (better for "any planks" and datapack recipes)?
3. **Leftover items on insert:** refuse only, or also support sneak-dump?
4. **Insert method:** players only for v1 (current plan), or hoppers/dispensers later?
5. **Exact box recipe** and name.

## Notes

- Slot Control's current locked-crafter logic (CrafterReferenceMixin, CrafterLockMixin) has the unstackable limitation; it could later move to the same virtual model.
- Reference code for crafter mixins: `slot_control/src/main/java/dev/slotcontrol/mixin/`.
