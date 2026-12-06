# Crafter Recipe

A Fabric mod (Minecraft 26.4 snapshot 9) that locks a **Crafter** to one recipe. Write a 3x3 recipe into a **Crafter Recipe Book** and sign it. Put the signed book in a Crafter and each slot takes only the item the recipe needs there, the recipe shows as faint ghost items, and only that recipe is crafted. No more jammed hopper-fed Crafters.

Status: early development. The book, copying, grindstone wipe, lectern and bookshelf support, the Crafter's book slot with exact filtering and ghost items, and the Mod Menu settings screen all work. Rare pre-signed books also generate in mineshaft chests and minecart chests.

## Highlights

- A signed book holds one recipe, with the exact items (names and enchantments too), the author and a generation (original or copy).
- The Crafter gets its own book slot. Recipe slots take exactly the book's item and the others take nothing (you decide which of those to close), and the result is crafted only for the exact layout.
- Copy a book in a crafting table; wipe it in a grindstone (an original returns its items). Rare found books (valuable, mass-production recipes) appear in mineshaft and village chests, and can be wiped for their materials.
- Everything that can be data is data: server rules and bans in a datapack, looks in a resource pack, colours per player in a config file or the Mod Menu screen.
- Standalone and server-safe: no other mod is needed, and the recipe is stored in vanilla item data.

## Documentation

- [docs/FEATURES.md](docs/FEATURES.md): every feature, the rules, and how to customize them.
- [docs/PLAN.md](docs/PLAN.md): the design, decisions and build order.
- [docs/CLIENT_CHECKLIST.md](docs/CLIENT_CHECKLIST.md): what to check by hand in the game.

## Development

```
npm run build        # ./gradlew build
npm test             # headless game tests
npm run client       # dev client, keeps your dev worlds
npm run client:fresh # dev client with no worlds (the old ones move to run/saves-backup/)
npm run client:new-world            # copy the latest dev world for this Minecraft version, then start
npm run client:new-world -- <world> # the same, copying the named folder in run/saves
npm run lint         # static checks + strict compile
npm run release:dry  # show what CI would release
```

License: MIT
