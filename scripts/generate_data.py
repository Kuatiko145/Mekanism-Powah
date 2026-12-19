"""Generate models, block states, recipes, loot tables and tags for Mekanism Powah (modId mekanism_powah).

Run from the project root:
    python scripts/generate_data.py

The generated JSON files are checked into src/main/resources, so this script is
only needed when changing registry names, tiers or recipe materials.
"""

from __future__ import annotations

import json
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "src" / "main" / "resources"
ASSETS = RES / "assets" / "mekanism_powah"
DATA = RES / "data"
NS = "mekanism_powah"

TIERS = [
    # key, assembly tier, block suffix, charge FE/t per line, synthesis FE/t, charging lines
    # UNIVERSAL is untiered and uses Mekanism's "basic" front LED overlay as well;
    # BASIC is the first real Mekanism tier. BASIC..INFINITE keep the original
    # 1.0.0 energy/rate numbers; the new untiered tier is half of BASIC.
    ("universal", "basic", "basic", 250, 500, 1),
    ("basic", "basic", "basic", 500, 1_000, 3),
    ("advanced", "advanced", "advanced", 2_000, 4_000, 5),
    ("elite", "elite", "elite", 5_000, 10_000, 7),
    ("ultimate", "ultimate", "ultimate", 20_000, 40_000, 9),
    ("absolute", "absolute", "absolute", 50_000, 100_000, 11),
    ("supreme", "supreme", "supreme", 200_000, 400_000, 13),
    ("cosmic", "cosmic", "cosmic", 1_000_000, 2_000_000, 15),
    ("infinite", "infinite", "infinite", 10_000_000, 20_000_000, 17),
]

KINDS = {
    "charging_factory": "charging",
    "charging_crafting_factory": "crafting",
}

# Tiers that come from Mekanism Extras. Their blocks/recipes are only active
# when Mekanism Extras is installed; the JSON is still shipped with a
# `neoforge:mod_loaded` condition so the mod stays valid without Extras.
EXTRA_TIERS = {"absolute", "supreme", "cosmic", "infinite"}

# Condition attached to every Extras-tier recipe and loot table.
EXTRAS_CONDITION = [{"type": "neoforge:mod_loaded", "modid": "mekanism_extras"}]

# LED overlay parents per tier. BASIC..ULTIMATE use Mekanism's native tier LEDs.
# UNIVERSAL (untiered) uses our own white LED models. ABSOLUTE..INFINITE use
# copies of Extras' LED models/textures vendored in our namespace (Extras is
# MIT-licensed, credited in the READMEs), so the assets never depend on Extras
# being installed and the optional registration has no missing-model warnings.
LED_MODEL_PARENTS = {
    "universal": (f"{NS}:block/factory/front_led/universal",
                  f"{NS}:block/factory/front_led/active/universal"),
    "basic": ("mekanism:block/factory/front_led/basic",
              "mekanism:block/factory/front_led/active/basic"),
    "advanced": ("mekanism:block/factory/front_led/advanced",
                 "mekanism:block/factory/front_led/active/advanced"),
    "elite": ("mekanism:block/factory/front_led/elite",
              "mekanism:block/factory/front_led/active/elite"),
    "ultimate": ("mekanism:block/factory/front_led/ultimate",
                 "mekanism:block/factory/front_led/active/ultimate"),
    "absolute": (f"{NS}:block/factory/front_led/absolute",
                 f"{NS}:block/factory/front_led/active/absolute"),
    "supreme": (f"{NS}:block/factory/front_led/supreme",
                f"{NS}:block/factory/front_led/active/supreme"),
    "cosmic": (f"{NS}:block/factory/front_led/cosmic",
               f"{NS}:block/factory/front_led/active/cosmic"),
    "infinite": (f"{NS}:block/factory/front_led/infinite",
                 f"{NS}:block/factory/front_led/active/infinite"),
}

# Materials mirror Mekanism's and Mekanism Extras' own factory upgrade recipes.
UPGRADE_MATERIALS = {
    "basic": {"alloy": "mekanism:alloys/infused", "circuit": "c:circuits/basic", "ingot": "c:ingots/osmium"},
    "advanced": {"alloy": "mekanism:alloys/infused", "circuit": "c:circuits/advanced", "ingot": "c:ingots/osmium"},
    "elite": {"alloy": "mekanism:alloys/reinforced", "circuit": "c:circuits/elite", "ingot": "c:ingots/gold"},
    "ultimate": {"alloy": "mekanism:alloys/atomic", "circuit": "c:circuits/ultimate", "ingot": "c:gems/diamond"},
    "absolute": {"alloy": "mekanism_extras:alloys/radiance", "circuit": "c:circuits/absolute", "ingot": "c:gems/emerald"},
    "supreme": {"alloy": "mekanism_extras:alloys/thermonuclear", "circuit": "c:circuits/supreme", "ingot": "c:ingots/netherite"},
    "cosmic": {"alloy": "mekanism_extras:alloys/shining", "circuit": "c:circuits/cosmic", "ingot": "c:ingots/refined_obsidian"},
    "infinite": {"alloy": "mekanism_extras:alloys/spectrum", "circuit": "c:circuits/infinite", "ingot": "c:pellets/plutonium", "extra": "c:pellets/polonium"},
}


def write_json(path: Path, data: dict) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def block_id(kind_key: str, tier_key: str) -> str:
    return f"{tier_key}_{kind_key}"


def item_id(kind_key: str, tier_key: str) -> str:
    return f"{NS}:{block_id(kind_key, tier_key)}"


# ---------------------------------------------------------------------------
# Models and block states
# ---------------------------------------------------------------------------

def generate_models() -> None:
    # Shared body geometry/textures live in models/block/factory/body.json
    # (+ body_active.json) and are hand-maintained; edit the six PNGs under
    # textures/block/factory/body/ to reskin every charging factory tier at once.
    # The charging crafting factory uses its own shared body
    # (body_crafting.json / body_crafting_active.json) whose six textures under
    # textures/block/factory/body_crafting/ are an exact horizontal mirror of
    # the charging factory set. Tier models below only add the per-tier LED
    # overlay for the appropriate body.
    for tier_key, *_ in TIERS:
        led_path, active_led_path = LED_MODEL_PARENTS[tier_key]
        for kind_key in KINDS:
            # Charging factory keeps the normal body; charging crafting factory
            # is mirrored horizontally via its own texture set + body model.
            mirrored = kind_key == "charging_crafting_factory"
            body_dir = "body_crafting" if mirrored else "body"
            body_parent = f"{NS}:block/factory/{body_dir}"
            active_body_parent = f"{NS}:block/factory/{body_dir}_active"
            model_prefix = f"{NS}:block/factory/{'crafting/' if mirrored else ''}"
            normal_model_path = f"{model_prefix}{tier_key}"
            active_model_path = f"{model_prefix}active/{tier_key}"
            normal = {
                "loader": "neoforge:composite",
                "parent": "block/block",
                "textures": {"particle": f"{NS}:block/factory/{body_dir}/factory_front"},
                "children": {
                    "base": {"parent": body_parent},
                    "front_led": {"parent": led_path},
                },
            }
            active = {
                "loader": "neoforge:composite",
                "parent": "block/block",
                "textures": {"particle": f"{NS}:block/factory/{body_dir}/factory_front_active"},
                "children": {
                    "base": {"parent": active_body_parent},
                    "front_led": {"parent": active_led_path},
                },
            }
            write_json(ASSETS / "models" / "block" / "factory" / ("crafting/" if mirrored else "") / f"{tier_key}.json", normal)
            write_json(ASSETS / "models" / "block" / "factory" / ("crafting/" if mirrored else "") / "active" / f"{tier_key}.json", active)

            bid = block_id(kind_key, tier_key)
            variants = {}
            for facing, y_rot in (("north", 0), ("south", 180), ("east", 90), ("west", -90)):
                for is_active in (False, True):
                    model_name = active_model_path if is_active else normal_model_path
                    variant = {"model": model_name}
                    if y_rot:
                        variant["y"] = y_rot
                    variants[f"facing={facing},active={str(is_active).lower()}"] = variant
            write_json(ASSETS / "blockstates" / f"{bid}.json", {"variants": variants})
            write_json(ASSETS / "models" / "item" / f"{bid}.json",
                       {"parent": normal_model_path})


# ---------------------------------------------------------------------------
# Recipes
# ---------------------------------------------------------------------------

def generate_recipes() -> None:
    for kind_key in KINDS:
        # Base machines: exact grids from the user's recipe file.
        if kind_key == "charging_factory":
            # rod  casing        rod
            # circuit energizing_orb circuit
            # rod  infused_alloy rod
            base_pattern = ["ABA", "CDC", "AEA"]
            base_keys = {
                "A": {"tag": "powah:energizing_rods"},
                "B": {"item": "mekanism:steel_casing"},
                "C": {"item": "mekanism:basic_control_circuit"},
                "D": {"item": "powah:energizing_orb"},
                "E": {"item": "mekanism:alloy_infused"},
            }
        else:
            # rod     energizing_orb rod
            # circuit steel_casing   circuit
            # rod     energizing_orb rod
            base_pattern = ["ABA", "CDC", "ABA"]
            base_keys = {
                "A": {"tag": "powah:energizing_rods"},
                "B": {"item": "powah:energizing_orb"},
                "C": {"item": "mekanism:basic_control_circuit"},
                "D": {"item": "mekanism:steel_casing"},
            }
        base_id = item_id(kind_key, "universal")
        write_json(
            DATA / NS / "recipe" / kind_key / "universal.json",
            {
                "type": "minecraft:crafting_shaped",
                "category": "misc",
                "group": NS,
                "key": base_keys,
                "pattern": base_pattern,
                "result": {"count": 1, "id": base_id},
            },
        )

        previous_tier = "universal"
        for tier_key, *_ in TIERS[1:]:
            mats = UPGRADE_MATERIALS[tier_key]
            keys = {
                "A": {"tag": mats["alloy"]},
                "C": {"tag": mats["circuit"]},
                "I": {"tag": mats["ingot"]},
                "P": {"item": item_id(kind_key, previous_tier)},
            }
            if "extra" in mats:
                keys["J"] = {"tag": mats["extra"]}
                pattern = ["ACA", "IPJ", "ACA"]
            else:
                pattern = ["ACA", "IPI", "ACA"]
            recipe = {
                "type": "minecraft:crafting_shaped",
                "category": "misc",
                "group": NS,
                "key": keys,
                "pattern": pattern,
                "result": {"count": 1, "id": item_id(kind_key, tier_key)},
            }
            if tier_key in EXTRA_TIERS:
                # Extras-tier recipes use Extras tags/items and are only loaded
                # when Mekanism Extras is installed.
                recipe["neoforge:conditions"] = EXTRAS_CONDITION
            write_json(DATA / NS / "recipe" / kind_key / f"{tier_key}.json", recipe)
            previous_tier = tier_key


# ---------------------------------------------------------------------------
# Loot tables and tags
# ---------------------------------------------------------------------------

def generate_loot_and_tags() -> None:
    # Same component list as Mekanism's factory loot tables: breaking a machine
    # keeps its upgrades, inventory, energy, side config and redstone settings.
    copied_components = [
        "mekanism:ejector",
        "mekanism:owner",
        "mekanism:redstone_control",
        "mekanism:security",
        "mekanism:side_config",
        "mekanism:sorting",
        "mekanism:upgrades",
        "mekanism:energy",
        "mekanism:items",
    ]
    pickaxe = []
    for kind_key in KINDS:
        for tier_key, *_ in TIERS:
            bid = block_id(kind_key, tier_key)
            loot_table = {
                "type": "minecraft:block",
                "pools": [
                    {
                        "bonus_rolls": 0.0,
                        "entries": [
                            {
                                "type": "minecraft:item",
                                "functions": [
                                    {"function": "minecraft:copy_name", "source": "block_entity"},
                                    {
                                        "function": "minecraft:copy_components",
                                        "include": copied_components,
                                        "source": "block_entity",
                                    },
                                ],
                                "name": f"{NS}:{bid}",
                            }
                        ],
                        "name": "main",
                        "rolls": 1.0,
                    }
                ],
                "random_sequence": f"{NS}:blocks/{bid}",
            }
            if tier_key in EXTRA_TIERS:
                loot_table["neoforge:conditions"] = EXTRAS_CONDITION
            write_json(DATA / NS / "loot_table" / "blocks" / f"{bid}.json", loot_table)
            if tier_key in EXTRA_TIERS:
                # Optional tag entry: silently ignored when the block is not
                # registered because Extras is absent.
                pickaxe.append({"id": f"{NS}:{bid}", "required": False})
            else:
                pickaxe.append(f"{NS}:{bid}")

    write_json(
        DATA / "minecraft" / "tags" / "block" / "mineable" / "pickaxe.json",
        {"replace": False, "values": pickaxe},
    )


def generate_upgrade_resources() -> None:
    """Plugin upgrade recipes and the "any colour glass" ingredient tag."""
    glass = ["minecraft:glass"] + [
        f"minecraft:{color}_stained_glass"
        for color in ("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
                      "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black")
    ] + ["minecraft:tinted_glass"]
    write_json(
        DATA / NS / "tags" / "item" / "glass_any_color.json",
        {"replace": False, "values": glass},
    )
    # Updated 工作台内合成配方.txt:
    #   节能升级:     glass / atomic alloy + osmium dust + atomic alloy / glass
    #   扩展容量升级: glass / atomic alloy + gold dust  + atomic alloy / glass
    for name, dust in (("energy_saving", "c:dusts/osmium"), ("capacity_expansion", "c:dusts/gold")):
        write_json(
            DATA / NS / "recipe" / "upgrade" / f"{name}.json",
            {
                "type": "minecraft:crafting_shaped",
                "category": "misc",
                "group": "mekanism_powah",
                "key": {
                    "A": {"tag": f"{NS}:glass_any_color"},
                    "B": {"tag": "mekanism:alloys/atomic"},
                    "C": {"tag": dust},
                },
                "pattern": [" A ", "BCB", " A "],
                "result": {"count": 1, "id": f"{NS}:{name}_upgrade"},
            },
        )


if __name__ == "__main__":
    generate_models()
    generate_recipes()
    generate_loot_and_tags()
    generate_upgrade_resources()
    print("Generated assets, recipes, loot tables and tags.")
