# Recipe Box

A Fabric mod (Minecraft 26.3) that adds a **Recipe Box** item. Insert it into a Crafter and the Crafter is locked to that recipe: each slot only accepts the item the recipe needs, the recipe shows as ghost items, and only that recipe is crafted.

Status: scaffold only. See [docs/PLAN.md](docs/PLAN.md) for the design and build order.

## Development

```
npm run build        # ./gradlew build
npm test             # headless game tests
npm run client       # dev client
npm run lint         # static checks + strict compile
npm run release:dry  # show what CI would release
```

License: MIT
