# 贴图来源与工作素材

本目录记录 **Mekanism Powah** 贴图的来源、修改内容与可复用素材。**游戏实际加载的贴图都在 `src/main/resources/assets/mekanism_powah/textures/`**；本目录的 `reference/` 与 `drafts/` 不进入 jar。

## 当前使用的贴图

| 资源 | 位置（`src/main/resources/assets/mekanism_powah/`） | 来源与修改 |
|---|---|---|
| 充能工厂方块主体 6 张 16×16 | `textures/block/factory/body/factory_{front,front_active,side,top,back,bottom}.png` | 基于 **Mekanism（MIT）** 原版灌注工厂 `block/factory/infusing/...` 贴图修改：正面（待机/激活）叠加细窄黄色闪电，其余面保留原版占位；模型几何复制自 `mekanism:block/factory/infusing/base` |
| 充能合成工厂主体 6 张 | `textures/block/factory/body_crafting/`（同上 6 个文件名） | 上述 `body/` 6 张的逐像素水平镜像 |
| Universal（无等级）正面 LED | `textures/block/factory/led_white.png`；`models/block/factory/front_led/universal.json`、`active/universal.json` | 原版 Basic LED 的 6×1 花纹形状/透明度改为白色（自建模型，仅引用本模组贴图） |
| Basic..Ultimate LED | 引用 `mekanism:block/factory/front_led/**` 原生模型 | 不复制，直接使用 **Mekanism** 原生资源 |
| Absolute..Infinite LED | `textures/block/factory/extras_led.png`、`extras_cosmic_led.png`、`extras_infinite_led.png`（含 `.mcmeta`）；`models/block/factory/front_led/{absolute,supreme,cosmic,infinite}.json` 及 `active/` | **1.5.0 起**从 **Mekanism Extras（MIT）** 的 `front_led` 模型/贴图复制到本命名空间，使高级等级不依赖 Extras 资产；外观与 Extras 原生 LED 一致 |
| 节能 / 扩展容量升级图标 | `textures/item/upgrade_energy_saving.png`、`upgrade_capacity_expansion.png` | 基于 **Mekanism（MIT）** 原版速度升级图标（`drafts/upgrade_speed.png`），替换中间图案：绿色向下箭头 / 金色加号 |
| GUI | 无自定义 GUI 贴图 | 使用 Mekanism 原生槽位、控件与背景；自动平分按钮引用 `mekanism:gui/sorting.png` |

> 快速查看：`reference/overview.png`（8× 参考总览）、`drafts/front_charge_final_preview.png`（最终正面待机/激活 20× 预览）、`drafts/crafting_mirror_preview.png`（充能/合成镜像对比）、`drafts/upgrade_icons_preview.png`（升级图标对比）。

## 目录内容

```text
texture-work/
├─ reference/                         参考来源（不进入 jar；来自 MIT 许可的 Mekanism / Extras）
│  ├─ overview.png                    8× 放大总览参考
│  ├─ infusing_factory/               Mekanism 原版灌注工厂 6 张原始 PNG
│  ├─ led/                            原版 Mekanism / Extras LED 图集参考、白色 LED 参考
│  └─ components/                     ports / ports_led / factory_front_back 原版部件参考
└─ drafts/                            最终素材的源文件与预览
   ├─ front_charge.psd              正面·待机 PSD（原版图层 + 新图层 Front - Charging Core）
   ├─ front_charge_active.psd       正面·激活 PSD
   ├─ front_charge.png / front_charge_active.png   16×16 导出（与 body/factory_front*.png 对应）
   ├─ paint_charge_front_thin.jsx   最终闪电绘制脚本
   ├─ front_charge_final_preview.png / crafting_mirror_preview.png / upgrade_icons_preview.png
   └─ upgrade_speed.png / upgrade_clean_base.png / upgrade_energy.png   升级图标底图与参考
```

历史迭代稿（旧预览、候选方案、旧 JSX、PS 日志等）不随公开仓库发布。

## 修改贴图时

- 主体贴图为 **16×16 RGBA PNG**；`body/` 与 `body_crafting/` 必须保持逐像素水平镜像（6 张全部，包括激活正面），否则两种机器会不一致。镜像可用 Pillow 重新生成：

```python
from PIL import Image
from pathlib import Path
src = Path("src/main/resources/assets/mekanism_powah/textures/block/factory")
for p in (src / "body").glob("*.png"):
    Image.open(p).transpose(Image.Transpose.FLIP_LEFT_RIGHT).save(src / "body_crafting" / p.name)
```

- 不要修改 Mekanism / Mekanism Extras 原版 jar 内的贴图；本模组资源全部位于 `mekanism_powah` 命名空间。
- 不要改尺寸或文件名；`models/block/factory/body*.json` 的 UV/几何与贴图一一对应。
- `scripts/generate_data.py` 只生成模型、配方、战利品表与标签，**不会覆盖** `body/`、`body_crafting/` PNG、`front_led/` 模型或升级图标。
- 修改后运行 `pwsh -NoProfile -File scripts/build.ps1 -GameDir '<游戏目录>'` 重新构建，并用 `python scripts/validate_resources.py --mods-dir '<游戏 mods 目录>'` 检查贴图/模型接线（校验器不评价美术效果）。

## 许可与署名

- 本模组的代码与原创贴图改动以 **MIT** 发布；派生素材保留原项目的 MIT 署名：
  - **Mekanism** — MIT；灌注工厂贴图、速度升级图标、LED 形状参考。
  - **Mekanism Extras** — MIT；Absolute..Infinite 的 LED 模型/贴图副本。
- 参考素材仅用于说明来源，不参与运行时加载；`texture-work/` 目录随源码以 MIT 发布，第三方原始素材权利归各自作者。**Powah! Rearchitected（LGPLv3）** 的贴图未被复制或分发。
