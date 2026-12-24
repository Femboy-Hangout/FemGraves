# AGENTS.md — FemboyMC Fork Guidelines for FemGraves

This repository (`Femboy-Hangout/FemGraves`, default branch `fork`) is the **FemboyMC** fork of GravesX (`Legoman99573/GravesX`). Keep fork-specific changes cleanly organized so upstream syncs stay manageable.

## 1. Scoreboards & Tablist — Use bTAB (`TAB` / `TAB-Bridge`) Only
- **NEVER** add custom Bukkit/Paper player sidebar scoreboards (`Bukkit.getScoreboardManager().newScoreboard`, `player.setScoreboard(...)`, `DisplaySlot.SIDEBAR` / `BELOW_NAME` / `PLAYER_LIST`), custom tablist headers/footers (`player.sendPlayerListHeaderAndFooter(...)`), custom player tablist names (`player.playerListName(...)`), or custom player nametag teams.
- FemboyMC uses **bTAB** (NEZNAMY's `TAB` + `VelocityScoreboardAPI` on Velocity with `TAB-Bridge` + `PlaceholderAPI` on backend servers) as the single source of truth for all scoreboards and tablist formatting.
- Any grave status or player stats intended for a scoreboard or tablist **MUST** be exposed via **PlaceholderAPI** placeholders (or optional `me.neznamy.tab.api.TabAPI`, never shaded) so bTAB renders them centrally.
- *(Vanilla entity `scoreboardTags` on grave armor stands / item frames do not affect player scoreboards or tablists and remain unaffected.)*

## 2. Build, Crossplay & Releases
- **Local Libraries:** Run `build-libs.sh` (or `build-libs.bat` on Windows) before building on a fresh machine to install bundled `lib/` and `server/libs/` JARs into `~/.m2`.
- **Build & Test:** `mvn -B -Prelease clean verify` on JDK 25 produces the universal JAR at `dist/target/GravesX-<revision>.jar`.
- **Crossplay:** Keep optional ViaVersion, Geyser, Floodgate, and Cumulus hooks strictly classloader-isolated (`<scope>provided</scope>`, `softdepend`, never shaded), and provide Bedrock Cumulus forms for chest GUIs and large text blocks.
- **Releases:** Bump `<build.revision>` in root `pom.xml` on `fork`; `.github/workflows/release.yml` automatically builds, tests, and publishes `FemGraves-<revision>.jar` to GitHub Releases.
