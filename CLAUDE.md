# Crafter Recipe

Fabric mod (`dev.crafterrecipe`, mod id `crafter_recipe`, item id `crafter_recipe:recipe_book`, GitHub `atjay-mc/crafter-recipe`; the local folder is still `recipe_box` until the author renames it) for Minecraft 26.4. Adds a **Crafter Recipe Book** item holding one signed 3x3 recipe; put in a Crafter, it locks each slot to the item the recipe needs there, shows ghost items, and the Crafter only crafts that recipe.

**Status: early.** Steps 1 to 7 are done and committed: the book (item, recipe, book screen with signing, copying, grindstone wipe, lectern and bookshelf support), the Crafter's own book slot with exact filtering, the exact-layout craft check and result preview, items returned on insert and removal, the faint ghost items, the Mod Menu settings screen and the mod icon. Step 10 (rare pre-signed books in mineshaft and village chest loot, as loot tables with the `set_recipe` function) is done and committed. Step 8 (Slot Control integration) is optional and not built. Every feature is described in [docs/FEATURES.md](docs/FEATURES.md); the design, decisions, behaviour spec, build order and open questions are in [docs/PLAN.md](docs/PLAN.md). Read PLAN.md before working, and don't re-decide anything it already settles. Update it when a decision changes or a build step is done.

## Where things are

- `src/main/java/dev/crafterrecipe/CrafterRecipeBook.java`: entrypoint (`CrafterRecipeBookItems` registers the item, `CrafterRecipeBookData` stores the recipe in `custom_data`; `JsonSettings` reads the rules and style JSON files). `src/client/java/dev/crafterrecipe/client/CrafterRecipeBookClient.java`: client entrypoint (`CrafterRecipeBookModMenu` and `CrafterRecipeBookConfigScreen`: the optional Mod Menu settings screen for the per-player config; Mod Menu 22.0.0-rc.1 is the 26.4 release).
- `RecipeBookCloningRecipe` (registered by `CrafterRecipeBookRecipes`, type `crafter_recipe:recipe_book_cloning` in `data/crafter_recipe/recipe/`): copying a signed book with one blank recipe book.
- `src/main/resources/crafter_recipe.mixins.json`: common mixin config in `dev.crafterrecipe.mixin` (`LecternBlockEntityMixin`: a lectern counts the book as a book, or its menu closes at once; the grindstone mixins wipe a signed book; `CrafterBlockEntityMixin` (the book field, via `CrafterBookHolder`, its NBT save and load), `CrafterMenuMixin` (the extra slot, `CrafterBookSlot`, index 46, and its shift-click) and `BlockEntityMixin` (drops the book when the Crafter is broken) are step 4). `src/client/resources/crafter_recipe.client.mixins.json`: client mixins in `dev.crafterrecipe.client.mixin` (`BookAccessMixin`, `BookViewScreenMixin`: they make a lectern show the book's recipe page; `CrafterScreenMixin` draws the book slot's frame; `SlotWidgetMixin` and `CrafterSlotWidgetMixin` draw the ghost items and their tooltip, since Minecraft 26.4 draws every slot as a widget).
- `src/gametest/java/dev/crafterrecipe/test/CrafterRecipeBookGameTests.java`: game tests.
- `scripts/`, `.github/workflows/`, `package.json`, `CHANGELOG.md`: copied from the `slot_control` template. They behave the same way, except `scripts/release.mjs`: the first release waits for the first feat/fix/perf/revert commit, so the scaffold `chore:` commit releases nothing.
- Reference code for Crafter mixins: `../slot_control/src/main/java/dev/slotcontrol/mixin/` (`CrafterLockMixin`, `CrafterReferenceMixin`). Read them before writing new ones, and don't edit slot_control from here.

## Rules for changes

- **Standalone mod.** Slot Control is an optional integration only (shared ghost visuals), never a hard dependency.
- **Data-driven, with the core in code (author's rule, 2026-12-02).** Every setting and look must be changeable without code, so other people (and the author later) can build on top of the mod: server rules and bans through datapacks (`data/crafter_recipe/rules.json`, the `forbidden_results` tag), looks through resource packs (`assets/crafter_recipe/style.json`, lang files, item models, fonts), and the player's `config/crafter_recipe.json` as an optional colour override. The core mechanics (signing, the crafter's exact-layout check, the 9-slot container) stay fixed in code. New features follow this: put numbers, colours, text and switches in data, not constants. Details in [docs/PLAN.md](docs/PLAN.md), "Data-driven".
- **Virtual reference items.** Nothing is placed in the crafter for the recipe. The crafter's container stays at 9 slots so hoppers and comparators behave as vanilla.
- **Follow the build order in `docs/PLAN.md`.** Say which step a change belongs to. If a request skips a step or contradicts a decision, say so and ask.
- **Minecraft version and branch:** read `gradle.properties` and the memory notes for the current target. Don't move it to another Minecraft version or branch unless asked.
- **Tests:** add or update a game test for new logic. Client behaviour goes in a `docs/CLIENT_CHECKLIST.md` (create it when there is something to check, in the same format as slot_control's); never tick items. Tests are not run by Claude (see workspace rules).
- **Docs:** the README is a short overview; every feature and rule is described in [docs/FEATURES.md](docs/FEATURES.md), which you update with every change to behaviour, rules or customizing. Add `docs/DEVELOPMENT.md` (copy slot_control's, edited) when the mod has real behaviour.

## Style

- Tabs for indentation. Javadoc `/** ... */` on classes and non-obvious methods, explaining why. Match the other mods.
- No new compiler lint warnings (`-Xlint:all`, strict in `npm run lint` and CI).

## Releases

- Releases come from the `mc-<version>` branches (one per Minecraft version), never from `main`, which only follows the newest version. A push to an `mc-*` branch releases that version and uploads it to Modrinth. Details in [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md).
- CI plans releases from commit messages (conventional commits): `feat!:` major, `feat:` minor, `fix:`/`perf:`/`revert:` patch. `docs:`, `chore:`, `ci:`, `test:`, `refactor:`, `style:` and `build:` alone make no release.
- Never edit `CHANGELOG.md`, the version in `gradle.properties`, or tags by hand. `release.yml` does it.
- Commit messages carry no co-author line.

See `../.claude/CLAUDE.md` for the workspace rules (no commands, no self-verifying, ask before commits).

<!-- code-review-graph MCP tools -->
## MCP Tools: code-review-graph

**IMPORTANT: This project has a knowledge graph. ALWAYS use the
code-review-graph MCP tools BEFORE using Grep/Glob/Read to explore
the codebase.** The graph is faster, cheaper (fewer tokens), and gives
you structural context (callers, dependents, test coverage) that file
scanning cannot.

### When to use graph tools FIRST

- **Exploring code**: `semantic_search_nodes` or `query_graph` instead of Grep
- **Understanding impact**: `get_impact_radius` instead of manually tracing imports
- **Code review**: `detect_changes` + `get_review_context` instead of reading entire files
- **Finding relationships**: `query_graph` with callers_of/callees_of/imports_of/tests_for
- **Architecture questions**: `get_architecture_overview` + `list_communities`

Fall back to Grep/Glob/Read **only** when the graph doesn't cover what you need.

### Key Tools

| Tool | Use when |
|------|----------|
| `detect_changes` | Reviewing code changes — gives risk-scored analysis |
| `get_review_context` | Need source snippets for review — token-efficient |
| `get_impact_radius` | Understanding blast radius of a change |
| `get_affected_flows` | Finding which execution paths are impacted |
| `query_graph` | Tracing callers, callees, imports, tests, dependencies |
| `semantic_search_nodes` | Finding functions/classes by name or keyword |
| `get_architecture_overview` | Understanding high-level codebase structure |
| `refactor_tool` | Planning renames, finding dead code |

### Workflow

1. The graph auto-updates on file changes (via hooks).
2. Use `detect_changes` for code review.
3. Use `get_affected_flows` to understand impact.
4. Use `query_graph` pattern="tests_for" to check coverage.
