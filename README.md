# Crafter Recipe Book

A Fabric mod (Minecraft 26.3) that adds a **Crafter Recipe Book** item. Write a 3x3 recipe into the book and sign it. Put the signed book in a Crafter and the Crafter is locked to that recipe: each slot only accepts the item the recipe needs there, and only that recipe is crafted.

Status: early development (the book works: write a recipe, sign it, copy it, put it on a lectern, wipe a signed one in a grindstone (permanent: the items are not returned); the Crafter behaviour is not built yet). See [docs/PLAN.md](docs/PLAN.md) for the design and build order.

## Customizing

The core behaviour is fixed, and everything else is data, so packs and other mods can build on top of it.

- **Datapack (server):** `data/crafter_recipe/rules.json` (title length, copy limit, copying on or off) and the item tag `crafter_recipe:forbidden_results` (recipes that make these items cannot be signed).
- **Resource pack (looks):** `assets/crafter_recipe/style.json` (heading colour, boldness and font, the ornament, and the colours of the tooltip lines), the lang files (all text, and a lore paragraph per result item with `crafter_recipe.lore.<namespace>.<item>`), and the item model `assets/crafter_recipe/items/recipe_book.json` (the icons).
- **Per player:** an optional `config/crafter_recipe.json` with colour overrides (`headingColor`, `ornamentColor`, `bannedColor`, `makesColor`, `loreColor`). The mod never creates it.

## Development

```
npm run build        # ./gradlew build
npm test             # headless game tests
npm run client       # dev client
npm run lint         # static checks + strict compile
npm run release:dry  # show what CI would release
```

License: MIT
