# Mekanism Powah

**Powah! Rearchitected × Mekanism** addon for **Minecraft 1.21.1 / NeoForge**.
It brings Powah energizing into Mekanism-style factories: Charging Factories and expandable Charging Crafting Factories, tiered machines, upgrades and native-style GUIs.

![Mekanism Powah](docs/release/banner-1280x720.png)

[中文 README](README.md) · [Changelog](CHANGELOG.md) · [中文更新日志](CHANGELOG_ZH.md) · [Download (GitHub Releases)](../../releases/latest) · [Texture provenance](texture-work/README.md)

> **Current release: 1.6.1** — Fixes a placement crash with Mekanism Extras 1.4.2 (compatible with both 1.4.1 and 1.4.2+); Charging Crafting Factories process **1/3/5/7/9/11/13/15/17 parallel operations per cycle by tier**. Only **Powah! Rearchitected + Mekanism** are required; Mekanism Extras, Mekanism: Empowered Unleashed and JEI are optional integrations.

## Features

- **Two machine families × up to nine tiers**
  - **Charging Factory** — runs single-input Powah energizing recipes. Universal keeps a Crusher-style single line; Basic..Ultimate have 3/5/7/9 processing lines; with Mekanism Extras, Absolute..Infinite add 11/13/15/17 lines. Stackable inputs, Auto-sort (auto-split) and Stack batch processing. It does **not** charge batteries/tools with FE.
  - **Charging Crafting Factory** — runs multi-input Powah energizing recipes (2–12 ingredients, including KubeJS/datapack recipes); duplicate ingredients can share one stack. Default **4×4 inputs + 4×2 outputs**; Capacity Expansion adds 2 input columns + 1 output column per level, up to **4×12 inputs + 4×6 outputs**. Processes **1 / 3 / 5 / 7 / 9 / 11 / 13 / 15 / 17 operations per cycle by tier** (Universal..Infinite, matching the Charging Factory line counts); the optional Extras Stack Upgrade further multiplies the batch by 2^level. Actual batches are still limited by available inputs and unlocked output room.
- **Custom upgrades**
  - **Energy-Saving Upgrade** (max 4, both kinds) — each level divides charging energy cost by 10 (4 levels = ÷10000, min 1 FE); applies to actual draw and displayed FE/t.
  - **Capacity Expansion Upgrade** (max 4, crafting factory only) — +2 input columns and +1 output column per level; locked columns reject insertion and drop contents when removed.
- **Integrations** — native Mekanism/Mekanism Extras tier installers (shift + right-click, one tier at a time); JEI with two recipe categories, `+` transfer and info pages; standard Mekanism Speed/Energy/Muffling upgrades.

## Dependencies

| | Mods | What they add |
|---|---|---|
| **Required** | **Powah! Rearchitected** 6.2.10+, **Mekanism** 10.7.19+ | Core content: 5 base tiers (10 machines), single- and multi-input energizing, Energy-Saving, Capacity Expansion, vanilla upgrades. Their own dependencies (Cloth Config, GuideME, …) are also needed |
| Optional integration | **Mekanism Extras** 1.4.1+ | Absolute / Supreme / Cosmic / Infinite tiers (18 machines total), Extras Stack/Creative upgrades, Extras tier installers |
| Optional integration | **Mekanism: Empowered Unleashed** 21.1-1.0.2+ | Its six upgrades (Empowered Speed/Energy, Fast Item Insert/Eject, IO Capacity, Auto Inserter) and Auto Inserter side configuration |
| Optional integration | **JEI** 19.53.0+ (client) | Two recipe categories, `+` transfer, info pages and recipe lookup |

**The mod loads and runs without any optional mod.** Without Extras, only Universal..Ultimate are registered (10 machines; no empty advanced machines), and Extras-tier recipes are gated by `neoforge:mod_loaded`; the supported set falls back to Speed/Energy/Muffling + the two custom upgrades. Without Empowered, only its six upgrades/Auto Inserter are absent. Without JEI, only recipe viewing is absent. Any combination works.

**Environment:** Minecraft 1.21.1 · NeoForge 21.1.190+ (tested 21.1.262) · Java 21 · required on both client and server.

## Installation

1. Install Minecraft 1.21.1, NeoForge 21.1.190+ and Java 21.
2. Install **Powah! Rearchitected** and **Mekanism** (required); optionally install Mekanism Extras, Empowered Unleashed and JEI.
3. Download `Mekanism_Powah-NeoForge-1.21.1-1.6.1.jar` from [GitHub Releases](../../releases/latest) (or CurseForge / Modrinth) into `mods/` on client and server.
4. Remove any older Mekanism Powah jar.

## Performance

A 1.4.2 optimization pass reworked the hot paths without changing gameplay values: shared recipe cache, item-indexed single-ingredient lookup, cached idle scans, batch candidate matrices, start-plan reuse and whole-batch output insertion. Dedicated-server microbenchmark (minimal dependency set, 14 energizing recipes, 3 rounds, min ns/tick, 1.4.1 → 1.4.2): idle crafting −65.5% to −96.7%, active Stack-8 crafting −52.6%, idle charging −88.3%/−88.8%, active 17-lane charging −50.2%. These are server-thread microbenchmarks, not full-modpack TPS or client rendering. 1.5.0 only added cached availability checks on those paths; 1.6.0 changes batch sizes via tier parallelism (up to 1..17 × Stack, still clamped by inputs and outputs) and was not re-benchmarked. See [CHANGELOG.md](CHANGELOG.md) for details.

## Building from source

Standalone PowerShell build (not Gradle). Requires JDK 21, a local Minecraft 1.21.1 / NeoForge 21.1.262 installation (libraries + versions), and reference mod jars on the javac classpath. **Mekanism Extras and Empowered Unleashed are optional at runtime but still required to compile** `ExtrasCompat`/`EmpoweredCompat`; if they are disabled in `mods/`, copy their jars to a separate folder and pass `-ModsDir`.

```powershell
# -GameDir is the folder containing libraries\ and versions\ (script default: D:\存放)
pwsh -NoProfile -File scripts/build.ps1 -GameDir 'D:\path\to\game'
# If Extras/Empowered jars are disabled in the mods folder:
pwsh -NoProfile -File scripts/build.ps1 -GameDir 'D:\path\to\game' -ModsDir 'D:\path\to\compile-mods'
# Only when changing generated resource rules:
python scripts/generate_data.py
python scripts/validate_resources.py --mods-dir 'D:\path\to\game\versions\Factory Age\mods'
```

The jar is written to `build/libs/`. Release icons/banner can be regenerated with `python scripts/make_release_assets.py` (Pillow + Windows fonts).

## Repository layout

```text
src/main/java/...          Java sources (machines, recipe cache, optional-mod compat, mixins, JEI plugin)
src/main/resources/        models/textures/lang/recipes/loot/mixin config, mods.toml and mod icon
scripts/                   offline build, data generation, resource validation, release icon generation
texture-work/              texture provenance, reference assets, PSDs and previews (not shipped in the jar)
docs/release/              project icon and banner
CHANGELOG.md               version history (English)
CHANGELOG_ZH.md            version history (Chinese)
LICENSE                    MIT
```

## Credits and licence

- **Code, original asset edits, documentation:** MIT — see [LICENSE](LICENSE).
- Block body textures are modified from **Mekanism's** MIT-licensed infusing factory textures; the two upgrade icons are modified from Mekanism's MIT-licensed Speed Upgrade icon; Absolute..Infinite LED models/textures are copies of **Mekanism Extras'** MIT-licensed assets kept in our namespace. Provenance, PSDs and references are in [texture-work/README.md](texture-work/README.md).
- **Powah! Rearchitected** is LGPLv3; it is a required dependency and the energizing recipe-data source. No Powah code or assets are bundled. Mekanism Extras, Mekanism: Empowered Unleashed and JEI are optional integrations; their code is not bundled.
- Thanks to the authors of Mekanism, Mekanism Extras, Mekanism: Empowered Unleashed, Powah! Rearchitected and JEI.

> Not affiliated with or endorsed by the authors of Powah, Mekanism, Mekanism Extras, Mekanism: Empowered Unleashed, JEI.
