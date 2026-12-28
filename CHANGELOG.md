# Changelog — Mekanism Powah

All notable changes to **Mekanism Powah** (`mekanism_powah`).
Format loosely follows Keep a Changelog; dates are release dates.

[中文更新日志](CHANGELOG_ZH.md) · [README](README.md) · [English README](README_EN.md)

## 1.6.1 — Fix crash on placement with Mekanism Extras 1.4.2 (2026-12-28)

- **Fix placement crash:** Mekanism Extras 1.4.2 renamed its
  `IMixinMachineEnergyContainer` helper method from
  `mekanism_Extras$extraRecalculateUpgrades(Upgrade)` to
  `mekextras$extraRecalculateUpgrades(Upgrade)`, causing a `NoSuchMethodError`
  when placing any Charging Factory or Charging Crafting Factory (via
  `TileEntityMekanism.applyImplicitComponents` →
  `ChargingFactoryTile.recalculateUpgrades`).
- `ExtrasCompat` now resolves the Extras helper dynamically via a cached
  `MethodHandle` (supporting **Mekanism Extras 1.4.1, 1.4.2, and future prefix
  renames**), with a direct Mekanism public `MachineEnergyContainer` API
  fallback if the mixin helper is absent.
- Hardened Creative upgrade recalculation so adding or removing a standard
  Energy upgrade while Creative is installed keeps infinite capacity and stored
  energy (`Long.MAX_VALUE`) intact.
- Gameplay values, recipes, textures and save format are unchanged.
- Verification (dedicated NeoForge 21.1.262 server):
  - **Extras 1.4.2 + Mekanism 10.7.20.86:** all 18 machines placed with
    `applyComponentsFromItemStack` and full `recalculateUpgrades`, dynamic
    `MethodHandle` verified, Creative install / Energy add+remove / instant
    batch / removal, Energy-Saving scaling, normal charging & crafting —
    **49 PASS / 0 FAIL**; final jar smoke 3279 recipes `Done (0.851s)`, exit 0.
  - **Extras 1.4.1 + Mekanism 10.7.19.85 + Empowered:** same full regression —
    **49 PASS / 0 FAIL**; final jar smoke 3289 recipes `Done (0.992s)`, exit 0.
  - **Powah + Mekanism 10.7.20.86 only (minimal):** 10 base machines placement,
    Energy-Saving, and normal runs — **23 PASS / 0 FAIL**; final jar smoke 3086
    recipes `Done (0.927s)`, exit 0.
  - Jar: 209,891 bytes, SHA-256
    `685F13F5A7EC15F5933F7E2BAB41C2BA5008C2A05800AA59660DE92DC9D5872E`,
    45 class entries; resource validation 131 JSON / 30 external refs PASS.

## 1.6.0 — Tier-based parallelism for Charging Crafting Factories (2026-12-26)

Charging Crafting Factories now process multiple parallel operations per cycle
according to their tier — the same ladder as Charging Factory lanes:

| Tier | Universal | Basic | Advanced | Elite | Ultimate | Absolute | Supreme | Cosmic | Infinite |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| Operations per cycle | 1 | 3 | 5 | 7 | 9 | 11 | 13 | 15 | 17 |

- The tier value is the base batch size; Mekanism Extras' Stack Upgrade still
  multiplies it by 2^level (e.g. Basic + Stack 1 = 6 ops/cycle, Stack 2 = 12).
  The actual batch is clamped by available inputs and unlocked output room,
  exactly like the previous single-operation batches.
- Batch work (`workRequired`) and energy cost scale with the number of planned
  operations, so per-item energy cost is unchanged; higher tiers finish the
  same recipe in the same base time but process more items together. Creative
  Upgrade instantly completes the tier-sized batch.
- Universal crafting factories keep 1 operation/cycle; Basic..Ultimate use
  3/5/7/9; Absolute..Infinite use 11/13/15/17 when Mekanism Extras is installed.
  The existing save format is unchanged: an in-progress batch keeps its saved
  size and finishes normally; the next batch uses the new tier capacity.
- Metadata: version 1.6.0; `issueTrackerURL` / `displayURL` now point to
  https://github.com/Kuatiko145/Mekanism-Powah ; credits updated.
- Verification (dedicated NeoForge 21.1.262 server):
  - Full environment (Powah+Mekanism+Extras+Empowered): every registered tier's
    real first batch produced 2/6/10/14/18/22/26/30/34 energized steel
    (1/3/5/7/9/11/13/15/17 operations × 2 output), plus Basic multi-batch,
    input-limited, output-limited, Stack×2, Creative, and Charging Factory
    regression checks — **27 PASS / 0 FAIL**.
  - Powah+Mekanism-only environment: Universal..Ultimate first batches
    (2/6/10/14/18) and all boundary checks — **15 PASS / 0 FAIL**.
  - Final jar smokes: full 3289 recipes `Done (9.499s)`, minimal 3086 recipes
    `Done (9.113s)`, exit 0.
  - Jar: 208,551 bytes, SHA-256
    `385EF30F1CF77ECE433B65B67A5BCB8778C6034A90442E21D718A2916D6BF57D`,
    45 class entries; resource validation 131 JSON / 30 external refs PASS.

## 1.5.0 — Optional dependencies and integrations (2026-12-19)

**Only Powah! Rearchitected and Mekanism are required now.** Mekanism Extras,
Mekanism: Empowered Unleashed and JEI are optional integrations; the mod loads
and runs without any of them. Existing gameplay values are unchanged.

- **Dependency metadata:** `mekanism_extras`, `mekanism_empowered_unleashed`
  and `jei` are `type="optional"`; `mekanism` and `powah` remain `required`.
- **New optional compat layer:** `ExtrasCompat` / `EmpoweredCompat` are only
  class-loaded when the respective mod is present; `ModUpgrades` resolves Extras'
  Stack/Creative constants optionally. Main tile/registry classes no longer
  import Extras/Empowered types, so missing jars cannot cause
  `NoClassDefFoundError`.
- **Without Mekanism Extras:** only the five base tiers (Universal, Basic,
  Advanced, Elite, Ultimate) are registered — **10 machines** instead of 18
  (Absolute..Infinite are not registered); their 8 recipes and 8 loot tables are
  gated with `neoforge:mod_loaded`, and pickaxe tag entries are optional.
  Stack/Creative upgrades and Extras tier installers are absent. Upgrade set
  falls back to vanilla Speed/Energy/Muffling + Energy-Saving (+ Capacity
  Expansion on crafting factories): **4 charging / 5 crafting** upgrades.
- **Without Empowered Unleashed:** its six upgrades and Auto Inserter side
  configuration are absent; supported set is **6 charging / 7 crafting** with
  Extras only. With Extras + Empowered the set is **12 / 13**, identical to
  1.4.x; custom upgrade ordinals stay **16/17** there.
- **Self-contained assets:** Absolute..Infinite LED models/textures are copied
  from Mekanism Extras (MIT, credited) into our namespace; the remaining
  external model/texture references are Mekanism-only (30).
- **Save compatibility warning:** removing Extras/Empowered from an existing
  full-environment world loses Absolute..Infinite blocks; custom upgrade NBT
  ordinals shift (16/17 → 10/11 with Extras only → 7/8 without either), so
  Energy-Saving/Capacity Expansion on old items may be lost. Back up and clear
  those machines/upgrades before removing optional mods.
- **Verification:** resource validation 131 JSON / 30 external refs PASS;
  1.5.0 server smoke passes in three configurations:
  full (18 machines / 20 our recipes / 3289 total, `Done (5.191s)`),
  Extras-only (18 / 20 / 3279, `Done (4.941s)`), and
  Powah+Mekanism-only (10 / 12 / 3086, `Done (4.128s)`), all exit 0.
- Temporary `DevOptionalTest`: **24 PASS / 0 FAIL** full, **22 PASS / 0 FAIL**
  Extras-only, **19 PASS / 0 FAIL** Powah+Mekanism-only. Covers registration,
  recipe gating, supported-upgrade sets, custom upgrades, real crafting/charging
  ticks without Extras, Extras tiers/Stack/Creative, and Empowered Auto Inserter
  defaults. Client rendering/JEI not re-tested.
- Build note: Extras and Empowered jars are still needed on the javac classpath
  (use `-ModsDir` if they are disabled in the mods folder).

## 1.4.3 — Release preparation (2026-12-19)

No gameplay or performance changes from 1.4.2; this build is the first public
release candidate and only updates release metadata and documentation
(superseded by 1.5.0, which keeps the same metadata and adds optional deps).

- Updated `neoforge.mods.toml` description to match 1.4.2 (4×4/4×2 default
  crafting layout, Capacity Expansion, Energy-Saving Upgrade, performance notes).
- Added a mod logo (`icon.png`, 256×256) and project icon/banner assets.
- Added English README, changelog, platform descriptions, release checklist and
  a reproducible icon/banner generator (`scripts/make_release_assets.py`).
- Corrected licence attribution for derivative textures: block textures and
  upgrade icons are modified from Mekanism's MIT-licensed assets and are
  credited; Powah (LGPLv3) remains a runtime dependency only and is not bundled.
- `LICENSE` copyright holder renamed to "Mekanism Powah contributors".
- `.gitignore` now excludes `dist/`, `.tools/`, logs and OS junk.

## 1.4.2 — Performance optimisation (2026-12-19)

Gameplay values, recipes, energy numbers, batch sizes, upgrade levels and save
format are unchanged.

- Added a shared `EnergizingRecipeCache` (built once per `RecipeManager`):
  precomputed results, scaled energy, ID maps and an input-item index for
  single-ingredient recipes (with a fallback for custom ingredients).
- Charging Factory: resolve each lane's recipe once per tick and reuse it;
  replaced full recipe scans and stream allocations with indexed lookups;
  reusable per-tick buffers; compute energy multiplier once per batch size;
  fingerprint-cached idle scans while no recipe can start.
- Charging Crafting Factory:
  - fast idle paths (no inputs / all active outputs full);
  - fingerprint-cached failed recipe searches;
  - output-slot summary instead of per-recipe 24-slot limit loops;
  - batch-wide ingredient→slot candidate matrix, no per-craft count clones;
  - start-plan reuse when inputs/expansion are unchanged, with safe fallback
    and no item loss when inputs change mid-batch;
  - whole-batch output insertion instead of up to 256 per-item insert calls.
- Benchmark (minimal dedicated server, 14 `powah:energizing` recipes, 3 rounds,
  minimum ns/tick): idle crafting −65% to −97%, active Stack-8 crafting −52.6%,
  idle charging −88%, active 17-lane charging −50.2%.
- 11/11 optimization behaviour checks passed; resource validation 123 JSON /
  35 references; server smoke test: 3289 recipes, `Done (4.464s)`.

## 1.4.1 — Upgrade sync and output-slot fixes (2026-12-19)

- Fixed the machine UI requiring a click on the "Upgrades" tab after installing
  Capacity Expansion. Mekanism only synced the upgrade component while the
  upgrade window was open; the machine menu now always tracks the expansion and
  energy-saving levels, so the GUI, JEI arrow area and displayed FE/t update
  immediately after install/remove/load.
- Verified extra output columns with the exact saved machine NBT from a report
  (Stack 8, Capacity 4, Energy-Saving 4, Speed/Energy 32, Empowered additional
  upgrades, 2×10¹⁷ FE): empty outputs fill 512 → 1024 → 1536 items over three
  ticks (all 24 slots); clearing a full output resumes filling.
- Confirmed the upgrade window's uninstall output slot returns both custom
  upgrades correctly (including Shift-uninstall of four at once).
- 21/21 hotfix checks; server smoke test 3289 recipes, `Done (7.913s)`.

## 1.4.0 — Creative fix, expandable layout, two new upgrades (2026-12-19)

- **Creative Upgrade fix**: Mekanism loaded upgrade components (Extras set
  infinite capacity + full energy) before reading the energy NBT, so an old
  finite `stored` value overwrote the creative full state and the machine kept
  absorbing power. Creative is now re-applied after all containers load and is
  re-asserted each server tick; existing worlds self-heal on first tick.
- **Charging Crafting Factory layout**: default 4×4 inputs + 4×2 outputs
  (16/8 slots), expandable with Capacity Expansion; full inventory is 48 inputs
  + 24 outputs and only the unlocked prefix is shown/usable.
- **Energy-Saving Upgrade** (max 4, Charging Factory and Charging Crafting
  Factory): each level divides charging energy cost by 10 (4 levels = ÷10000,
  minimum 1 FE); applies to actual extraction and displayed FE/t.
- **Capacity Expansion Upgrade** (max 4, Charging Crafting Factory only): each
  level adds 2 input columns and 1 output column (up to 4×12 inputs and 4×6
  outputs; GUI width 200 → 254 → 308 → 362 → 416). The GUI relocates slots,
  player inventory and the JEI arrow area; locked columns reject insertion and
  drop their contents if the upgrade is removed.
- Added new custom `Upgrade` enum values via Mixin, appended after Mekanism
  Extras (Extras 13 STACK / 14 IONIC / 15 CREATIVE unchanged; new 16
  ENERGY_SAVING / 17 CAPACITY_EXPANSION), preserving old save ordinals.
- Added upgrade items, textures based on Mekanism's Speed Upgrade icon, item
  models, translations, recipes and the `mekanism_powah:glass_any_color` tag.
- New recipes (pattern `" A " / "BCB" / " A "`, A = any-colour glass tag,
  B = atomic alloy, C = osmium dust / gold dust):
  - Energy-Saving Upgrade: glass ×2, atomic alloy ×2, osmium dust.
  - Capacity Expansion Upgrade: glass ×2, atomic alloy ×2, gold dust.
- Existing Universal Charging Factory and Universal Charging Crafting Factory
  recipes were checked against the supplied recipe list and left unchanged.
- 22/22 runtime checks (22 PASS / 0 FAIL); resource validation 123 JSON /
  35 references; server smoke: 3289 recipes (baseline 3269, +20).

## 1.3.0 — Mirrored crafting textures and Stack batch fix (2026-12-19)

- Charging Crafting Factory now uses its own pixel-exact horizontally mirrored
  texture set (`body_crafting/`) and models (`factory/crafting/**`); the
  Charging Factory set is unchanged.
- Fixed the Charging Factory Stack Upgrade: each line now processes
  `min(2^level, input count, output room)` items per cycle instead of only
  multiplying speed (batch progress, energy and output scale together; total
  FE per item unchanged; batch size persists in NBT).
- 5/5 stack-upgrade runtime checks; server smoke 3287 recipes.

## 1.2.1 — JEI info text (2026-12-18)

- Updated JEI info pages: "Charging Factory: completes single-item Powah
  charging operations." / "Charging Crafting Factory: completes multi-item
  Powah charging crafting operations." (Chinese texts updated to match).
- No gameplay, texture or recipe changes.

## 1.2.0 — Renamed to Mekanism Powah / namespace migration (2026-12-18)

- Display name **Mekanism Powah**; mod ID, asset/data namespace and all
  registry IDs migrated from `powah_charging_factory` to **`mekanism_powah`**.
- Jar name changed to `Mekanism_Powah-NeoForge-1.21.1-<version>.jar`.
- Old `powah_charging_factory:*` worlds/items are not compatible; no automatic
  world migration is provided. Textures, models, recipes and gameplay values
  were unchanged.

## 1.1.0 – 1.1.9 — Early iteration (2026-12-18)

- 1.1.0: nine tiers (added an untiered Universal tier before Basic), 18 machines,
  single-input Charging Factory with 3–17 lines and auto-split; multi-input
  Charging Crafting Factory with stacked duplicate ingredients; compact custom
  layout; 47/47 core logic checks.
- 1.1.1: tooltip/tier colours and descriptions, auto-split tab hit area,
  JEI recipe-transfer hit areas; 8/8 appearance probes.
- 1.1.2: adjusted the charging bar x position.
- 1.1.3–1.1.9: custom infusing-factory-based block textures (charging-core front,
  original hazard stripe preserved, final slim yellow lightning bolt), white
  Universal LED; source/reference textures kept inside `texture-work/`.

## 1.0.x — Initial private builds

- Two machine families and native-tier upgrading proof of concept; tier steppers,
  per-tier energy buffers/rates and line counts; replaced by the 1.1+ series.
