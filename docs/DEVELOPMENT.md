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
- **One branch per Minecraft version.** `mc-26.3`, `mc-26.4`, `mc-27.1` and so on are the release lines: each has its own `minecraft_version`, version number, tags and `CHANGELOG.md`. `main` only follows the newest version (fast-forward it to the newest `mc-*` branch) and never releases or builds. Keep `main` up to date anyway: GitHub only lets `workflow_dispatch` start a workflow (`modrinth.yml`, and `release.yml` by hand) whose file is on the default branch, so `release.yml` cannot start the Modrinth upload while `main` lacks `modrinth.yml`. To fix an older version, commit to its branch; to carry the fix to a newer one, cherry-pick or merge it there yourself, and that branch releases on its own. Name a branch for a Minecraft snapshot something else (for example `snap-27.1`) so it does not match `mc-*` and never publishes a stable release.
- `release.yml` runs on every push to an `mc-*` branch: `feat!:` is a major release, `feat:` minor, `fix:` / `perf:` / `revert:` patch; other types alone release nothing. The first release waits for the first of those.
- A release bumps `gradle.properties`, writes `CHANGELOG.md`, commits and pushes to that same branch, tags it with the plain version (`v1.1.0`; the jar keeps `+26.3` in its name, and a version number any branch already used is skipped, so tags never collide) and publishes the jar (not marked "Latest": several branches release in parallel). Never edit those by hand.
- `modrinth.yml` uploads a GitHub release to Modrinth (Fabric, Fabric API required, Mod Menu optional). It takes the release's jar and notes and reads the Minecraft version from the jar's name, so it builds and pushes nothing and works for a release from any branch. `release.yml` starts it after every stable release. To upload any existing release by hand (for example `v1.0.0` from `mc-26.3`), run **Modrinth** from the Actions tab and give the tag. It needs the repo variable `MODRINTH_ID` (the Modrinth project ID) and the secret `MODRINTH_TOKEN`, and is skipped while `MODRINTH_ID` is empty. Alpha and beta builds and `npm run deploy` stay on GitHub only: after a manual stable release, upload the jar to Modrinth on the website (or run **Modrinth** if Actions is back).
- `ci.yml` runs lint, tests and build on pull requests and on branches other than `main` and `mc-*` (those are handled by `release.yml`); `prerelease.yml` builds an alpha or beta from a non-main branch by hand (tag `v2.2.0-alpha.1+26.4`).
- Without GitHub Actions, release from your machine with the GitHub CLI signed in: `npm run deploy` on an `mc-*` branch, or `npm run deploy -- alpha` (or `beta`) on any branch except `main`. It does the same steps, **pushes** and publishes the release. `BUMP` and `BASE` work as environment variables. Add `--dry` (`npm run deploy -- --dry`) to run the checks and tests without committing, tagging, pushing or publishing.
