"""Static validation of Mekanism Powah's generated resources (modId/resource namespace: mekanism_powah).

Usage:
    python scripts/validate_resources.py
    python scripts/validate_resources.py --mods-dir "D:/存放/versions/Factory Age/mods"

The optional --mods-dir check verifies that model parents and textures borrowed
from Mekanism / Mekanism Extras exist in the installed reference jars.
"""

from __future__ import annotations

import argparse
import json
import re
import struct
import sys
import zipfile
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "src" / "main" / "resources"
ASSETS = RES / "assets" / "mekanism_powah"
DATA = RES / "data"
NS = "mekanism_powah"

TIERS = ["universal", "basic", "advanced", "elite", "ultimate", "absolute", "supreme", "cosmic", "infinite"]
EXTRA_TIERS = {"absolute", "supreme", "cosmic", "infinite"}
EXTRAS_CONDITIONS = [{"type": "neoforge:mod_loaded", "modid": "mekanism_extras"}]
KINDS = ["charging_factory", "charging_crafting_factory"]


def load_json(path: Path):
    return json.loads(path.read_text(encoding="utf-8"))


def load_rgba_png(path: Path):
    """Minimal stdlib decoder for this project's 16x16, 8-bit RGBA, non-interlaced PNGs."""
    data = path.read_bytes()
    if data[:8] != b"\x89PNG\r\n\x1a\n":
        raise ValueError("not a PNG")
    pos = 8
    idat = bytearray()
    width = height = None
    while pos < len(data):
        length = struct.unpack(">I", data[pos:pos + 4])[0]
        kind = data[pos + 4:pos + 8]
        chunk = data[pos + 8:pos + 8 + length]
        pos += 12 + length
        if kind == b"IHDR":
            width, height, depth, color, comp, filt, interlace = struct.unpack(">IIBBBBB", chunk)
            if (depth, color, comp, filt, interlace) != (8, 6, 0, 0, 0):
                raise ValueError(f"unsupported PNG format {(depth, color, comp, filt, interlace)}")
        elif kind == b"IDAT":
            idat.extend(chunk)
        elif kind == b"IEND":
            break
    if width is None or height is None:
        raise ValueError("missing IHDR")
    raw = zlib.decompress(bytes(idat))
    bpp = 4
    stride = width * bpp
    prev = bytearray(stride)
    rows = []
    offset = 0
    for _ in range(height):
        filter_type = raw[offset]
        offset += 1
        cur = bytearray(raw[offset:offset + stride])
        offset += stride
        for i in range(stride):
            a = cur[i - bpp] if i >= bpp else 0
            b = prev[i]
            c = prev[i - bpp] if i >= bpp else 0
            if filter_type == 1:
                cur[i] = (cur[i] + a) & 0xFF
            elif filter_type == 2:
                cur[i] = (cur[i] + b) & 0xFF
            elif filter_type == 3:
                cur[i] = (cur[i] + ((a + b) // 2)) & 0xFF
            elif filter_type == 4:
                p = a + b - c
                pa, pb, pc = abs(p - a), abs(p - b), abs(p - c)
                pred = a if pa <= pb and pa <= pc else (b if pb <= pc else c)
                cur[i] = (cur[i] + pred) & 0xFF
            elif filter_type != 0:
                raise ValueError(f"unsupported PNG filter {filter_type}")
        rows.append([tuple(cur[i:i + 4]) for i in range(0, stride, 4)])
        prev = cur
    return width, height, rows


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--mods-dir", type=Path)
    args = parser.parse_args()
    errors: list[str] = []

    # 1. Every resource JSON must parse.
    json_files = sorted(RES.rglob("*.json"))
    for path in json_files:
        try:
            load_json(path)
        except Exception as exc:  # noqa: BLE001
            errors.append(f"invalid JSON: {path.relative_to(ROOT)}: {exc}")
    if (RES / "pack.mcmeta").exists():
        try:
            load_json(RES / "pack.mcmeta")
        except Exception as exc:  # noqa: BLE001
            errors.append(f"invalid pack.mcmeta: {exc}")

    # 2. Language files must have identical keys and all machine names.
    langs = {}
    for lang in ("zh_cn", "en_us"):
        langs[lang] = load_json(ASSETS / "lang" / f"{lang}.json")
    if set(langs["zh_cn"]) != set(langs["en_us"]):
        errors.append("zh_cn/en_us language keys differ")
    for tier in TIERS:
        for kind in KINDS:
            bid = f"{tier}_{kind}"
            if f"block.{NS}.{bid}" not in langs["zh_cn"]:
                errors.append(f"missing zh_cn block name for {bid}")
            if f"block.{NS}.{bid}" not in langs["en_us"]:
                errors.append(f"missing en_us block name for {bid}")
            # TileEntityMekanism#getDisplayName resolves container.<modid>.<block_id>,
            # which is what our screens render as their title.
            if f"container.{NS}.{bid}" not in langs["zh_cn"]:
                errors.append(f"missing zh_cn container title for {bid}")
            if f"container.{NS}.{bid}" not in langs["en_us"]:
                errors.append(f"missing en_us container title for {bid}")
    required_lang = [
        "jei.mekanism_powah.charging_category",
        "jei.mekanism_powah.crafting_category",
    ]
    for key in required_lang:
        if key not in langs["zh_cn"] or key not in langs["en_us"]:
            errors.append(f"missing translation key {key}")
    expected_zh_descriptions = {
        "description.mekanism_powah.charging_universal": "一台用来执行powah充能操作的机器。",
        "description.mekanism_powah.charging_upgraded": "一台经过工业化升级的机器，能够一次同时处理多个原料。",
        "description.mekanism_powah.crafting_universal": "一台用来执行powah多原料充能操作的机器。",
        "description.mekanism_powah.crafting_upgraded": "一台经过工业化升级，用来执行powah多原料充能合成操作的机器。",
    }
    for key, expected in expected_zh_descriptions.items():
        if langs["zh_cn"].get(key) != expected:
            errors.append(f"zh_cn description mismatch for {key}: {langs['zh_cn'].get(key)!r} != {expected!r}")
    expected_jei_info = {
        "jei.mekanism_powah.info.charging": {
            "zh_cn": "充能工厂：完成powah单个物品的充能操作。",
            "en_us": "Charging Factory: completes single-item Powah charging operations.",
        },
        "jei.mekanism_powah.info.crafting": {
            "zh_cn": "充能合成工厂：完成powah多个物品的充能合成操作。",
            "en_us": "Charging Crafting Factory: completes multi-item Powah charging crafting operations.",
        },
    }
    for key, values in expected_jei_info.items():
        for lang, expected in values.items():
            if langs[lang].get(key) != expected:
                errors.append(f"{lang} JEI info mismatch for {key}: {langs[lang].get(key)!r} != {expected!r}")

    # 3. Blockstates and item models for all 18 machines.
    for tier in TIERS:
        for kind in KINDS:
            bid = f"{tier}_{kind}"
            mirrored = kind == "charging_crafting_factory"
            model_prefix = f"{NS}:block/factory/{'crafting/' if mirrored else ''}"
            state_path = ASSETS / "blockstates" / f"{bid}.json"
            if not state_path.exists():
                errors.append(f"missing blockstate {bid}")
                continue
            variants = load_json(state_path).get("variants", {})
            expected_variants = {f"facing={f},active={a}" for f in ("north", "south", "east", "west") for a in ("false", "true")}
            if set(variants) != expected_variants:
                errors.append(f"blockstate variants mismatch for {bid}")
            for key, variant in variants.items():
                model = variant["model"]
                expected_model = f"{model_prefix}{'active/' if 'active=true' in key else ''}{tier}"
                if model != expected_model:
                    errors.append(f"blockstate {bid} {key} uses {model}, expected {expected_model}")
                ns, path = model.split(":", 1)
                candidate = RES / "assets" / ns / "models" / f"{path}.json"
                if ns == NS and not candidate.exists():
                    errors.append(f"missing model {model} referenced by {bid}")
            item_model = ASSETS / "models" / "item" / f"{bid}.json"
            if not item_model.exists():
                errors.append(f"missing item model for {bid}")
            elif load_json(item_model).get("parent") != f"{model_prefix}{tier}":
                errors.append(f"unexpected item model parent for {bid}")

    # 4. Recipe coverage: one untiered base + eight upgrade recipes per kind.
    # Shared block body textures and LED overlay wiring (1.1.3 texture scaffold).
    body_tex = ASSETS / "textures" / "block" / "factory" / "body"
    crafting_tex = ASSETS / "textures" / "block" / "factory" / "body_crafting"
    body_names = ("factory_front.png", "factory_front_active.png", "factory_side.png",
                  "factory_top.png", "factory_back.png", "factory_bottom.png")
    for name in body_names:
        if not (body_tex / name).exists():
            errors.append(f"missing shared body texture {name}")
        if not (crafting_tex / name).exists():
            errors.append(f"missing mirrored crafting body texture {name}")
        elif (body_tex / name).exists():
            try:
                w, h, normal_rows = load_rgba_png(body_tex / name)
                mw, mh, mirrored_rows = load_rgba_png(crafting_tex / name)
                if (w, h) != (16, 16) or (mw, mh) != (16, 16):
                    errors.append(f"body texture {name} / mirrored copy is not 16x16")
                elif any(mirrored_rows[y][x] != normal_rows[y][w - 1 - x] for y in range(h) for x in range(w)):
                    errors.append(f"body_crafting/{name} is not an exact horizontal mirror of body/{name}")
            except Exception as exc:  # noqa: BLE001 - validation should report, not crash
                errors.append(f"could not verify horizontal mirror of {name}: {exc}")
    if not (ASSETS / "textures" / "block" / "factory" / "led_white.png").exists():
        errors.append("missing untiered white LED texture led_white.png")
    for tier in TIERS:
        for kind in KINDS:
            mirrored = kind == "charging_crafting_factory"
            subdir = "crafting/" if mirrored else ""
            body_dir = "body_crafting" if mirrored else "body"
            for active, body_parent in ((False, f"{NS}:block/factory/{body_dir}"),
                                        (True, f"{NS}:block/factory/{body_dir}_active")):
                model_path = ASSETS / "models" / "block" / "factory" / subdir / ("active" if active else "") / f"{tier}.json"
                if not model_path.exists():
                    errors.append(f"missing tier model {model_path.relative_to(ROOT)}")
                    continue
                model = load_json(model_path)
                children = model.get("children", {})
                if children.get("base", {}).get("parent") != body_parent:
                    errors.append(f"{tier} {kind} model does not use shared body {body_parent}")
                led_parent = children.get("front_led", {}).get("parent", "")
                if tier in ("basic", "advanced", "elite", "ultimate"):
                    expected_led = f"mekanism:block/factory/front_led/{'active/' if active else ''}{tier}"
                else:
                    # Universal (own white LED) + Extras tiers (vendored copies of
                    # Extras' MIT-licensed LED models/textures) live in our namespace.
                    expected_led = f"{NS}:block/factory/front_led/{'active/' if active else ''}{tier}"
                if led_parent != expected_led:
                    errors.append(f"{tier} {kind} model LED parent {led_parent} != {expected_led}")

    # Vendored Extras LED models/textures (so optional Extras absence has no
    # missing-model references; MIT-licensed, credited).
    for tier in ("absolute", "supreme", "cosmic", "infinite"):
        for active in (False, True):
            led_path = ASSETS / "models" / "block" / "factory" / "front_led" / ("active/" if active else "") / f"{tier}.json"
            if not led_path.exists():
                errors.append(f"missing vendored Extras LED model {led_path.relative_to(ROOT)}")
                continue
            led_model = load_json(led_path)
            for texture in led_model.get("textures", {}).values():
                if not isinstance(texture, str) or not texture.startswith(NS + ":"):
                    errors.append(f"vendored LED model {led_path.name} must reference our namespace, got {texture}")
                elif not (RES / "assets" / texture.split(":", 1)[0] / "textures" / (texture.split(":", 1)[1] + ".png")).exists():
                    errors.append(f"vendored LED texture missing: {texture}")

    for kind in KINDS:
        for tier in TIERS:
            path = DATA / NS / "recipe" / kind / f"{tier}.json"
            if not path.exists():
                errors.append(f"missing recipe {kind}/{tier}")
                continue
            recipe = load_json(path)
            expected_result = f"{NS}:{tier}_{kind}"
            if recipe.get("result", {}).get("id") != expected_result:
                errors.append(f"recipe {kind}/{tier} result {recipe.get('result')} != {expected_result}")
            if recipe.get("type") != "minecraft:crafting_shaped":
                errors.append(f"recipe {kind}/{tier} is not a vanilla/Create-compatible shaped recipe")
            valid_patterns = {
                ("ABA", "CDC", "AEA"),
                ("ABA", "CDC", "ABA"),
                ("ACA", "IPI", "ACA"),
                ("ACA", "IPJ", "ACA"),
            }
            if tuple(recipe.get("pattern", [])) not in valid_patterns:
                errors.append(f"recipe {kind}/{tier} has an unexpected pattern {recipe.get('pattern')}")
            conditions = recipe.get("neoforge:conditions")
            if tier in EXTRA_TIERS and conditions != EXTRAS_CONDITIONS:
                errors.append(f"recipe {kind}/{tier} must be gated by the mekanism_extras mod_loaded condition")
            if tier not in EXTRA_TIERS and conditions is not None:
                errors.append(f"base recipe {kind}/{tier} must not be gated by mod_loaded conditions")

    # Explicit base grids from the user's 工作台内合成配方.txt.
    charging = load_json(DATA / NS / "recipe" / "charging_factory" / "universal.json")
    if charging["pattern"] != ["ABA", "CDC", "AEA"]:
        errors.append("universal charging factory pattern does not match the requested grid")
    if charging["key"]["A"] != {"tag": "powah:energizing_rods"} or charging["key"]["D"] != {"item": "powah:energizing_orb"}:
        errors.append("universal charging factory ingredients do not match the requested grid")
    crafting = load_json(DATA / NS / "recipe" / "charging_crafting_factory" / "universal.json")
    if crafting["pattern"] != ["ABA", "CDC", "ABA"]:
        errors.append("universal charging crafting factory pattern does not match the requested grid")
    if crafting["key"]["B"] != {"item": "powah:energizing_orb"} or crafting["key"]["D"] != {"item": "mekanism:steel_casing"}:
        errors.append("universal charging crafting factory ingredients do not match the requested grid")

    # 1.0.2 removed the Expansion Input Upgrade completely (item, model, recipe,
    # config, Mixins and Upgrade enum extension).
    for removed in (
        DATA / NS / "recipe" / "expansion_input_upgrade.json",
        ASSETS / "models" / "item" / "expansion_input_upgrade.json",
    ):
        if removed.exists():
            errors.append(f"obsolete Expansion Input Upgrade resource still present: {removed.relative_to(ROOT)}")
    if list((RES / "META-INF" / "services").glob("*")) if (RES / "META-INF" / "services").exists() else False:
        errors.append("obsolete ServiceLoader registrations still present")

    # 4b. Custom plugin upgrades: items, models, textures, translations, recipes and tag.
    upgrade_dir = ASSETS / "models" / "item"
    upgrade_textures = ASSETS / "textures" / "item"
    upgrade_items = {
        "energy_saving_upgrade": "Energy-Saving Upgrade",
        "capacity_expansion_upgrade": "Capacity Expansion Upgrade",
    }
    for item_id, _english in upgrade_items.items():
        item_model_path = upgrade_dir / f"{item_id}.json"
        if not item_model_path.exists():
            errors.append(f"missing custom upgrade item model {item_id}")
        else:
            model = load_json(item_model_path)
            if model.get("parent") != "minecraft:item/generated":
                errors.append(f"custom upgrade model {item_id} parent is not minecraft:item/generated")
            layer0 = model.get("textures", {}).get("layer0", "")
            if layer0 != f"{NS}:item/{'upgrade_' + item_id.replace('_upgrade', '')}":
                errors.append(f"custom upgrade model {item_id} layer0 unexpected: {layer0}")
            else:
                icon_path = ASSETS / "textures" / "item" / (layer0.split(":", 1)[1].split("/", 1)[1] + ".png")
                if not icon_path.exists():
                    errors.append(f"missing custom upgrade icon {icon_path.name}")
                else:
                    try:
                        w, h, rows = load_rgba_png(icon_path)
                        if (w, h) != (16, 16):
                            errors.append(f"custom upgrade icon {icon_path.name} is not 16x16")
                    except Exception as exc:  # noqa: BLE001
                        errors.append(f"could not read custom upgrade icon {icon_path.name}: {exc}")
        for lang in ("zh_cn", "en_us"):
            key = f"item.{NS}.{item_id}"
            if key not in langs[lang]:
                errors.append(f"missing custom upgrade item translation {lang}:{key}")
    expected_upgrade_translations = {
        "zh_cn": {
            f"upgrade.{NS}.energy_saving": "节能升级",
            f"upgrade.{NS}.energy_saving.description": "每安装一个，充能物品消耗的电量除以 10（最多安装 4 个）。",
            f"upgrade.{NS}.capacity_expansion": "扩展容量升级",
            f"upgrade.{NS}.capacity_expansion.description": "每安装一个，增加 2 列输入格和 1 列输出格（最多安装 4 个，仅充能合成工厂）。",
        },
        "en_us": {
            f"upgrade.{NS}.energy_saving": "Energy-Saving Upgrade",
            f"upgrade.{NS}.energy_saving.description": "Each installed upgrade divides the energy consumed by charging operations by 10 (up to 4).",
            f"upgrade.{NS}.capacity_expansion": "Capacity Expansion Upgrade",
            f"upgrade.{NS}.capacity_expansion.description": "Each installed upgrade adds 2 input columns and 1 output column (up to 4; Charging Crafting Factory only).",
        },
    }
    for lang, expected in expected_upgrade_translations.items():
        for key, value in expected.items():
            actual = langs[lang].get(key)
            if actual != value:
                errors.append(f"{lang} custom upgrade translation mismatch for {key}: {actual!r} != {value!r}")
    expected_upgrade_recipes = {
        "energy_saving": "c:dusts/osmium",
        "capacity_expansion": "c:dusts/gold",
    }
    for name, dust in expected_upgrade_recipes.items():
        recipe_path = DATA / NS / "recipe" / "upgrade" / f"{name}.json"
        if not recipe_path.exists():
            errors.append(f"missing custom upgrade recipe {name}")
            continue
        recipe = load_json(recipe_path)
        if recipe.get("pattern") != [" A ", "BCB", " A "]:
            errors.append(f"custom upgrade recipe {name} has unexpected pattern {recipe.get('pattern')}")
        key = recipe.get("key", {})
        if key.get("A", {}).get("tag") != f"{NS}:glass_any_color":
            errors.append(f"custom upgrade recipe {name} must use any-colour glass tag for A")
        if key.get("B", {}).get("tag") != "mekanism:alloys/atomic":
            errors.append(f"custom upgrade recipe {name} must use atomic alloy for B")
        if key.get("C", {}).get("tag") != dust:
            errors.append(f"custom upgrade recipe {name} must use {dust} for C")
        if recipe.get("result", {}).get("id") != f"{NS}:{name}_upgrade":
            errors.append(f"custom upgrade recipe {name} has wrong result {recipe.get('result')}")
    glass_tag_path = DATA / NS / "tags" / "item" / "glass_any_color.json"
    if not glass_tag_path.exists():
        errors.append("missing glass_any_color item tag")
    else:
        glass_values = load_json(glass_tag_path).get("values", [])
        required_glass = ["minecraft:glass"] + [
            f"minecraft:{color}_stained_glass"
            for color in ("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
                          "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black")
        ] + ["minecraft:tinted_glass"]
        missing_glass = [item for item in required_glass if item not in glass_values]
        if missing_glass:
            errors.append(f"glass_any_color tag missing {missing_glass}")

    mixin_config_path = RES / "mekanism_powah.mixins.json"
    if not mixin_config_path.exists():
        errors.append("missing mekanism_powah.mixins.json")
    else:
        mixin_config = load_json(mixin_config_path)
        mixins = set(mixin_config.get("mixins", []))
        for needed in ("UpgradeMixin", "UpgradeUtilsMixin", "MachineEnergyContainerMixin", "SlotMixin"):
            if needed not in mixins:
                errors.append(f"mixin config is missing {needed}")

    # 5. Loot tables + tag coverage.
    pickaxe_tag = load_json(DATA / "minecraft" / "tags" / "block" / "mineable" / "pickaxe.json")
    pickaxe_values = {}
    for value in pickaxe_tag.get("values", []):
        if isinstance(value, str):
            pickaxe_values[value] = True
        elif isinstance(value, dict) and "id" in value:
            pickaxe_values[value["id"]] = value.get("required", True)
    for tier in TIERS:
        for kind in KINDS:
            bid = f"{tier}_{kind}"
            loot_path = DATA / NS / "loot_table" / "blocks" / f"{bid}.json"
            if not loot_path.exists():
                errors.append(f"missing loot table {bid}")
                continue
            loot = load_json(loot_path)
            entry = loot["pools"][0]["entries"][0]
            functions = {f["function"] for f in entry.get("functions", [])}
            if entry.get("name") != f"{NS}:{bid}":
                errors.append(f"loot table {bid} drops {entry.get('name')}")
            if "minecraft:copy_components" not in functions:
                errors.append(f"loot table {bid} does not copy block entity components")
            if tier in EXTRA_TIERS and loot.get("neoforge:conditions") != EXTRAS_CONDITIONS:
                errors.append(f"loot table {bid} must be gated by the mekanism_extras mod_loaded condition")
            if f"{NS}:{bid}" not in pickaxe_values:
                errors.append(f"{bid} missing from mineable/pickaxe tag")
            elif tier in EXTRA_TIERS and pickaxe_values[f"{NS}:{bid}"] is not False:
                errors.append(f"Extras-tier block {bid} must be an optional (required:false) pickaxe tag entry")

    # 6. Optional external model/texture verification.
    external_refs: set[tuple[str, str]] = set()
    for path in (ASSETS / "models").rglob("*.json"):
        model = load_json(path)
        refs = []
        if "parent" in model:
            refs.append(model["parent"])
        for child in model.get("children", {}).values():
            if "parent" in child:
                refs.append(child["parent"])
        for texture in model.get("textures", {}).values():
            if isinstance(texture, str) and ":" in texture and not texture.startswith("#"):
                external_refs.add(("texture", texture))
        for ref in refs:
            if ":" in ref and not ref.startswith(NS + ":"):
                external_refs.add(("model", ref))

    if args.mods_dir:
        external_files: dict[str, set[str]] = {}
        for jar in args.mods_dir.glob("*.jar"):
            with zipfile.ZipFile(jar) as zf:
                names = zf.namelist()
                for ns in ("mekanism", "mekanism_extras"):
                    for name in names:
                        if name.startswith(f"assets/{ns}/") and name.endswith(".json"):
                            external_files.setdefault(ns, set()).add(name)
                    for name in names:
                        if name.startswith(f"assets/{ns}/textures/") and name.endswith(".png"):
                            external_files.setdefault(ns, set()).add(name)
        for kind, ref in sorted(external_refs):
            ns, path = ref.split(":", 1)
            if ns not in ("mekanism", "mekanism_extras"):
                continue
            if kind == "model":
                expected = {f"assets/{ns}/models/{path}.json", f"assets/{ns}/models/{path.replace('block/', 'block/', 1)}.json"}
            else:
                expected = {f"assets/{ns}/textures/{path}.png"}
            if not (expected & external_files.get(ns, set())):
                errors.append(f"external {kind} not found in installed jars: {ref}")

    # 7. Mod metadata.
    toml = (RES / "META-INF" / "neoforge.mods.toml").read_text(encoding="utf-8")
    version_match = re.search(r'(?m)^version="([^"]+)"', toml.split("[[mods]]", 1)[-1])
    if version_match is None:
        errors.append("neoforge.mods.toml missing mod version")
    for needle in ('modId="mekanism_powah"', 'modId="mekanism"', 'modId="mekanism_extras"',
                   'modId="mekanism_empowered_unleashed"', 'modId="powah"', 'modId="jei"'):
        if needle not in toml:
            errors.append(f"neoforge.mods.toml missing {needle}")
    if 'displayName="Mekanism Powah"' not in toml:
        errors.append('neoforge.mods.toml displayName is not "Mekanism Powah"')
    if "[[mixins]]" not in toml or 'config="mekanism_powah.mixins.json"' not in toml:
        errors.append("neoforge.mods.toml must declare [[mixins]] config=\"mekanism_powah.mixins.json\"")

    # Dependencies: only Powah + Mekanism (plus NeoForge/Minecraft) are required;
    # Extras, Empowered Unleashed and JEI are optional integrations.
    dep_types = {}
    for block in re.findall(r"\[\[dependencies\.mekanism_powah\]\](.*?)(?=\n\[\[|\Z)", toml, re.S):
        mod_match = re.search(r'modId\s*=\s*"([^"]+)"', block)
        type_match = re.search(r'type\s*=\s*"([^"]+)"', block)
        if mod_match and type_match:
            dep_types[mod_match.group(1)] = type_match.group(1)
    expected_deps = {
        "neoforge": "required", "minecraft": "required", "mekanism": "required", "powah": "required",
        "mekanism_extras": "optional", "mekanism_empowered_unleashed": "optional", "jei": "optional",
    }
    for mod_id, expected_type in expected_deps.items():
        if dep_types.get(mod_id) != expected_type:
            errors.append(f"neoforge.mods.toml dependency {mod_id} should be {expected_type}, got {dep_types.get(mod_id)}")

    print(f"Validated {len(json_files)} JSON resource files.")
    if external_refs and args.mods_dir:
        print(f"Validated {len(external_refs)} external model/texture references against {args.mods_dir}.")
    if errors:
        print(f"FAILED with {len(errors)} issue(s):")
        for error in errors:
            print("  -", error)
        return 1
    print("RESOURCE VALIDATION: PASS")
    return 0


if __name__ == "__main__":
    sys.exit(main())
