# Crafter Recipe Book

A Fabric mod (Minecraft 26.3) that adds a **Crafter Recipe Book** item. Write a 3x3 recipe into the book and sign it. Put the signed book in a Crafter and the Crafter is locked to that recipe: each slot only accepts the item the recipe needs there, and only that recipe is crafted.

Status: early development (the book works: write a recipe, sign it, copy it, put it on a lectern, wipe a signed one in a grindstone (permanent: the items are not returned); the Crafter behaviour is not built yet). See [docs/PLAN.md](docs/PLAN.md) for the design and build order.

## Development

```
npm run build        # ./gradlew build
npm test             # headless game tests
npm run client       # dev client
npm run lint         # static checks + strict compile
npm run release:dry  # show what CI would release
```

License: MIT
