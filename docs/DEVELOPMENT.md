# Crafter Recipe: development

Notes for people who build, test or change the mod. What the mod does is in [FEATURES.md](FEATURES.md); the design and decisions are in [PLAN.md](PLAN.md).

## Requirements
- Java 25. Set `JAVA_HOME` to a JDK 25, or put `org.gradle.java.home=/path/to/jdk-25` in your own `~/.gradle/gradle.properties` (the repo contains no personal paths).
- Node 22+ (only for the npm scripts, lint and the release planner; no npm packages are installed).
- No Minecraft account is needed: Loom runs the dev client offline.

## Scripts (`npm run ...`)
| Script | What it does |
|---|---|
| `build` | `./gradlew build`: compiles, runs the game tests, writes `build/libs/*.jar` (ignore the `-sources` jar) |
| `test` | `./gradlew runGameTest`: headless game tests in `src/gametest` |
| `lint` | `node scripts/lint.mjs` (JSON, metadata, every translation key used is in `en_us.json`) plus a strict Java compile (`-PlintStrict`) |
| `lint:fast` | only the JSON / metadata checks |
| `client` | `./gradlew runClient` (Mod Menu is loaded; the shared dev-only `../dev_util` mod, if present, sets GUI scale 5 and freezes noon) |
| `client:fresh` | the same, with no worlds: `run/saves` is moved to `run/saves-backup/<time>`, never deleted |
| `client:new-world` | the same, after copying a dev world to `run/saves/cr_<minecraft_version>`; `-- <world>` picks which one |
| `server` | `./gradlew runServer` |
| `release:dry` | shows the version CI would release next |

What the game tests cannot see (screens, ghosts, tooltips, input) is in [CLIENT_CHECKLIST.md](CLIENT_CHECKLIST.md).

## Commits and releases
CI decides the version from the commit messages and publishes the release. No co-author lines.
- `release.yml` runs on every push to `main`: `feat!:` is a major release, `feat:` minor, `fix:` / `perf:` / `revert:` patch; other types alone release nothing. The first release waits for the first of those.
- A release bumps `gradle.properties`, writes `CHANGELOG.md`, tags and publishes the jar. Never edit those by hand.
- Stable releases are also uploaded to Modrinth (Fabric, the `minecraft_version` of the branch, Fabric API required, Mod Menu optional) once the repo variable `MODRINTH_ID` (the Modrinth project ID) and the secret `MODRINTH_TOKEN` are set; with no `MODRINTH_ID` the step is skipped. Alpha and beta builds and `npm run deploy` stay on GitHub only.
- `ci.yml` runs lint, tests and build on pull requests and other branches; `prerelease.yml` builds an alpha or beta from a non-main branch by hand.
- Without GitHub Actions, release from your machine with the GitHub CLI signed in: `npm run deploy` on `main`, or `npm run deploy -- alpha` (or `beta`) on any other branch. It does the same steps, **pushes** and publishes the release. `BUMP` and `BASE` work as environment variables. Add `--dry` (`npm run deploy -- --dry`) to run the checks and tests without committing, tagging, pushing or publishing.
