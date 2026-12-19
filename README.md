# Mekanism Powah

**Powah! Rearchitected × Mekanism** 附属模组 — 面向 **Minecraft 1.21.1 / NeoForge**。把 Powah 的充能配方接入 Mekanism 风格的工厂：充能工厂与充能合成工厂、九级体系、升级与原生风格界面。

![Mekanism Powah](docs/release/banner-1280x720.png)

[English README](README_EN.md) · [Changelog (English)](CHANGELOG.md) · [中文更新日志](CHANGELOG_ZH.md) · [下载（GitHub Releases）](../../releases/latest) · [贴图来源与说明](texture-work/README.md)

> **当前版本：1.5.0** — 必需前置只有 **Powah! Rearchitected + Mekanism**；Mekanism Extras、Mekanism: Empowered Unleashed、JEI 为可选联动。

## 内容一览

- **两种机器 × 最多九个等级**
  - **充能工厂（Charging Factory）**：运行单原料 Powah 充能配方。Universal 为粉碎机式单线；Basic..Ultimate 为 3/5/7/9 条产线；安装 Mekanism Extras 后增加 Absolute / Supreme / Cosmic / Infinite（11/13/15/17 条）。支持输入堆叠、自动平分（Auto-sort）与堆叠批处理；**不**给电池/工具充 FE。
  - **充能合成工厂（Charging Crafting Factory）**：运行 2–12 原料的 Powah 充能合成配方（含 KubeJS/数据包配方）；重复原料可堆叠在一格。默认 **4×4 输入 + 4×2 输出**；扩展容量升级每级 +2 输入列/+1 输出列，最高 **4×12 输入 + 4×6 输出**。
- **自定义升级**
  - **节能升级 Energy-Saving Upgrade**（上限 4，两种机器）：每级充能耗电 ÷10（4 级 ÷10000，最低 1 FE）；实际抽能与显示 FE/t 同步。
  - **扩展容量升级 Capacity Expansion Upgrade**（上限 4，仅合成工厂）：每级 +2 输入列、+1 输出列；锁定的列不可放入，拆除升级时多余物品掉落。
- **原生风格联动**：Mekanism / Mekanism Extras 等级安装器（Shift+右键逐级升级）；JEI 两个配方分类与信息页；Mekanism 原生 Speed/Energy/Muffling 升级。
- **合成配方**：玻璃（任意颜色）×2 + 原子合金×2 + 锇粉 = 节能升级；+ 金粉 = 扩展容量升级。通用充能工厂/通用充能合成工厂的原有配方未改。

## 依赖

| | 模组 | 作用 |
|---|---|---|
| **必需** | **Powah! Rearchitected** 6.2.10+、**Mekanism** 10.7.19+ | 基础内容：5 级（10 台机器）、单/多原料充能、Energy-Saving、Capacity Expansion、原版升级。另需它们自身的前置（Cloth Config、GuideME 等） |
| 可选联动 | **Mekanism Extras** 1.4.1+ | Absolute / Supreme / Cosmic / Infinite 4 级（共 18 台）、Extras Stack/Creative 升级、Extras 等级安装器 |
| 可选联动 | **Mekanism: Empowered Unleashed** 21.1-1.0.2+ | 其 6 个升级（Empowered Speed/Energy、Fast Item Insert/Eject、IO Capacity、Auto Inserter）与 Auto Inserter 侧配置 |
| 可选联动 | **JEI** 19.53.0+（客户端） | 配方分类、`+` 转移、信息页与配方查看 |

**缺少任一可选联动都能正常启动**：不装 Extras 时只注册 Universal..Ultimate 5 个等级（10 台；不出现空壳高级机器），不提供 Extras 升级；不装 Empowered 时少其 6 个升级；不装 JEI 时少配方查看。三者可任意组合。

**环境**：Minecraft 1.21.1 · NeoForge 21.1.190+（实测 21.1.262）· Java 21 · 客户端与服务端都需要。

## 安装

1. 安装 Minecraft 1.21.1、NeoForge 21.1.190+ 与 Java 21。
2. 安装必需前置 **Powah! Rearchitected** 与 **Mekanism**（以及它们自身的前置）；按需安装 Mekanism Extras、Empowered Unleashed、JEI。
3. 从 [GitHub Releases](../../releases/latest)（或 CurseForge / Modrinth）下载 `Mekanism_Powah-NeoForge-1.21.1-1.5.0.jar`，放入客户端与服务端的 `mods/`。
4. 删除所有旧版 Mekanism Powah jar。

## 兼容性与重要提醒

- **旧 `powah_charging_factory` 存档/物品不兼容**：1.2.0 起 modId 与命名空间为 `mekanism_powah`，未实现自动迁移。
- **从 1.3.0 或更早升级充能合成工厂到 1.4+**：先取出机器里的全部物品与升级（输入/输出槽位从 12/4 变为 48/24 实现）；充能工厂不受影响。
- **1.4.1+**：安装/拆除升级后，GUI 布局、JEI 箭头区域与显示 FE/t 会立即同步；额外的输出列是真实可用的。Stack 8 单批 512 件会先填满前 8 格，随后几 tick 继续填充额外列。
- **旧存档移除可选联动（重要）**：在 Extras+Empowered 完整环境创建的存档，移除它们后 Absolute..Infinite 机器会消失；自定义升级的 NBT 序号在完整环境为 **16/17**、仅 Extras 为 **10/11**、两者皆无为 **7/8**，旧档里的 Energy-Saving / Capacity Expansion 可能无法识别。**移除可选 mod 前请备份存档并先取出相关机器与升级**；要继续旧档完整内容请保留 Extras+Empowered。
- 本模组附带 Mixin（Upgrade 枚举扩展、UpgradeUtils 映射、能量容器 FE/t、可变槽位坐标）；已在完整、仅 Extras、仅必需三种服务端环境实测。图形客户端界面与 JEI 实机交互仍建议反馈前确认版本与 `latest.log`。

## 性能

1.4.2 起对热路径做了重构（共享配方缓存、单原料物品索引、空闲扫描缓存、批次候选矩阵、起始计划复用、整批输出插入等），**不改变玩法数值**。最小依赖专用服务端微基准（14 条 energizing 配方，3 轮取最小 ns/tick，1.4.1 → 1.4.2）：

| 场景 | 1.4.1 | 1.4.2 | 降幅 |
|---|---:|---:|---:|
| 合成空闲：输出全满 | 910.1 | 314.2 | −65.5% |
| 合成空闲：无输入 | 1,436.6 | 484.9 | −66.2% |
| 合成空闲：输入全铁（不匹配） | 12,337.9 | 401.3 | −96.7% |
| 合成活跃：Stack 8 + Creative（256 次/512 件每 tick） | 40,585.6 | 19,218.9 | −52.6% |
| 充能空闲：17 线泥土（无配方） | 2,516.2 | 293.2 | −88.3% |
| 充能空闲：17 线产物已满 | 2,754.2 | 309.3 | −88.8% |
| 充能活跃：17 线钻石 + Creative | 7,131.5 | 3,552.0 | −50.2% |

以上为服务端线程微基准，不等同于完整整合包 TPS 或客户端渲染性能；完整环境配方更多时索引收益通常更明显。1.5.0 仅在热路径增加启动时缓存的布尔/空值判断，未重新基准。详细版本记录见 [CHANGELOG.md](CHANGELOG.md) / [CHANGELOG_ZH.md](CHANGELOG_ZH.md)。

## 从源码构建

离线 PowerShell 构建（非 Gradle）。需要 JDK 21、本地 Minecraft 1.21.1 / NeoForge 21.1.262 安装（`libraries/` 与 `versions/`），以及参考 mod jar 在 javac classpath 上。**Mekanism Extras 与 Empowered Unleashed 运行时可选，但编译 `ExtrasCompat`/`EmpoweredCompat` 仍需要它们的 jar**；若它们在 `mods/` 中被禁用（如 `.jar.disabled`），把它们复制到单独目录并传 `-ModsDir`。

```powershell
# -GameDir 为包含 libraries\ 与 versions\ 的目录；按实际路径替换（脚本默认 D:\存放）
pwsh -NoProfile -File scripts/build.ps1 -GameDir 'D:\path\to\game'
# Extras/Empowered 被禁用时：先把完整 jar 复制到 <compile-mods>，再：
pwsh -NoProfile -File scripts/build.ps1 -GameDir 'D:\path\to\game' -ModsDir 'D:\path\to\compile-mods'
# 仅修改贴图/模型生成规则时才需要重新生成资源：
python scripts/generate_data.py
python scripts/validate_resources.py --mods-dir 'D:\path\to\game\versions\Factory Age\mods'
```

产物位于 `build/libs/Mekanism_Powah-NeoForge-1.21.1-<version>.jar`。发布图标/横幅可用 `python scripts/make_release_assets.py` 重新生成（需要 Pillow 与 Windows 字体）。

## 仓库结构

```text
src/main/java/...          Java 源码（机器、配方缓存、选项/升级集成、Mixin、JEI 客户端插件）
src/main/resources/        模型/贴图/语言/配方/战利品表/Mixin 配置、mods.toml 与模组图标
scripts/                   离线构建、数据生成、资源校验、发布图标生成脚本
texture-work/              贴图来源、参考素材、PSD 与预览（不进入 jar）
docs/release/              项目图标与发布横幅
CHANGELOG.md               版本历史（English）
CHANGELOG_ZH.md            版本历史（中文）
LICENSE                    MIT
```

## 致谢与许可

- **代码、原创素材改动与文档**：MIT，见 [LICENSE](LICENSE)。
- 方块主体贴图基于 **Mekanism（MIT）** 原版灌注工厂贴图修改；两种升级图标基于 **Mekanism（MIT）** 原版速度升级图标修改；Absolute..Infinite 的 LED 模型/贴图复制自 **Mekanism Extras（MIT）** 并在本模组命名空间内自包含。来源、PSD 与参考素材见 [texture-work/README.md](texture-work/README.md)。
- **Powah! Rearchitected（LGPLv3）** 是必需依赖与充能配方数据来源；本 jar 不包含其代码或贴图。Mekanism Extras、Mekanism: Empowered Unleashed、JEI 为可选联动，不包含其代码。
- 感谢 Mekanism、Mekanism Extras、Mekanism: Empowered Unleashed、Powah! Rearchitected、JEI 的开发者，以及 Factory Age 整合包与 Mekanical Create。

> 本模组与 Powah、Mekanism、Mekanism Extras、Mekanism: Empowered Unleashed、JEI 或 Factory Age 的作者无隶属或背书关系。
