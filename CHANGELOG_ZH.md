# 更新日志 — Mekanism Powah

[English changelog](CHANGELOG.md) · [README](README.md)

## 1.6.1 — 修复 Mekanism Extras 1.4.2 放置崩溃（2026-12-28）

- **修复放置崩溃**：Mekanism Extras 1.4.2 将 `IMixinMachineEnergyContainer` 的 Mixin 辅助方法由 `mekanism_Extras$extraRecalculateUpgrades(Upgrade)` 重命名为 `mekextras$extraRecalculateUpgrades(Upgrade)`，导致 1.6.0 在安装 Extras 1.4.2 的整合包中放置任意充能工厂或充能合成工厂时，在 `TileEntityMekanism.applyImplicitComponents` → `ChargingFactoryTile.recalculateUpgrades` 触发 `NoSuchMethodError` 崩溃。
- `ExtrasCompat` 改为通过 `MethodHandle` 在运行时动态解析 Extras 的 `extraRecalculateUpgrades(Upgrade)` 方法，**同时兼容 Mekanism Extras 1.4.1、1.4.2 及后续可能的前缀变更**，并在方法不可用时提供 Mekanism 公共能量容器 API 回退。
- 顺带加固创造升级边界：已安装创造升级时，增删原版能量升级不再把容量从 `Long.MAX_VALUE` 缩小回有限值。
- 玩法数值、配方、贴图与存档格式不变。
- 验证（专用 NeoForge 21.1.262 服务端）：
  - **Extras 1.4.2 + Mekanism 10.7.20.86（ALLALLALL 依赖）**：全部 18 台机器放置 + `applyComponentsFromItemStack` + 全升级 `recalculateUpgrades`、`MethodHandle` 命中、创造升级安装/增删能量升级/瞬间批量合成/拆除、节能升级倍率、充能/合成工厂正常加工——**49 PASS / 0 FAIL**；最终包冒烟 3279 配方 `Done (0.851s)`，退出码 0。
  - **Extras 1.4.1 + Mekanism 10.7.19.85 + Empowered（Factory Age 依赖）**：同样全项回归——**49 PASS / 0 FAIL**；最终包冒烟 3289 配方 `Done (0.992s)`，退出码 0。
  - **仅 Powah + Mekanism 10.7.20.86（最小依赖）**：10 台基础机器放置与组件应用、节能升级与正常加工——**23 PASS / 0 FAIL**；最终包冒烟 3086 配方 `Done (0.927s)`，退出码 0。
  - jar：209,891 字节，SHA-256 `685F13F5A7EC15F5933F7E2BAB41C2BA5008C2A05800AA59660DE92DC9D5872E`，45 个 class；资源校验（两套 mods 目录）131 JSON / 30 外部引用 PASS。

## 1.6.0 — 充能合成工厂按等级并行（2026-12-26）

充能合成工厂现在每周期按等级并行处理多次合成，数值与充能工厂产线数一致：

| 等级 | 无（Universal） | 基础 | 高级 | 精英 | 终极 | 绝对 | 至尊 | 寰宇支配 | 悖论无限 |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 每周期操作数 | 1 | 3 | 5 | 7 | 9 | 11 | 13 | 15 | 17 |

- 等级值是基础并行批大小；Mekanism Extras 的 Stack 升级继续按 `2^等级` 倍乘（例如基础 + Stack 1 = 6 次/周期，Stack 2 = 12 次）。实际批次仍受可用原料与当前解锁的输出空间限制。
- 批次总工作量与耗能随操作数同比例缩放，**单件总耗能不变**；更高等级用同样基础时间完成配方，但一次处理更多物品；创造升级瞬间完成当前等级规模的批次。
- 通用级保留 1 次/周期；基础..终极为 3/5/7/9；安装 Extras 后，绝对..悖论无限为 11/13/15/17。存档格式不变：升级前已开始的批次按原保存大小正常完成，下一批使用新等级容量。
- 元数据：版本 1.6.0；`issueTrackerURL` / `displayURL` 已指向 https://github.com/Kuatiko145/Mekanism-Powah ；credits 同步更新。
- 验证（专用 NeoForge 21.1.262 服务端）：
  - 完整环境（Powah+Mekanism+Extras+Empowered）：9 个等级真实首批产出依次为 2/6/10/14/18/22/26/30/34 个强化钢（1/3/5/7/9/11/13/15/17 次 × 2 个），并通过基础多批、原料不足、输出不足、Stack×2、创造升级、充能工厂回归等检查——**27 PASS / 0 FAIL**。
  - 仅 Powah+Mekanism 环境：Universal..Ultimate 首批 2/6/10/14/18 及边界检查——**15 PASS / 0 FAIL**。
  - 最终 jar 冒烟：完整 3289 配方 `Done (9.499s)`、最小 3086 配方 `Done (9.113s)`，退出码 0。
  - jar：208,551 字节，SHA-256 `385EF30F1CF77ECE433B65B67A5BCB8778C6034A90442E21D718A2916D6BF57D`，45 个 class；资源校验 131 JSON / 30 外部引用 PASS。

## 1.5.0 — 可选依赖与联动重构（2026-12-19）

**必需前置只剩 Powah! Rearchitected 与 Mekanism**；Mekanism Extras、Mekanism: Empowered Unleashed、JEI 改为可选联动，缺失任一都能正常加载运行。已有玩法数值不变。

- `neoforge.mods.toml`：`mekanism_extras` / `mekanism_empowered_unleashed` / `jei` 为 `optional`；`mekanism` / `powah` 保持 `required`。
- 新增可选兼容层 `ExtrasCompat` / `EmpoweredCompat`（仅当对应 mod 存在时才类加载）；`ModUpgrades` 按需解析 Extras 的 Stack/Creative 常量。主类与 tile 不再直接引用可选 mod 类型，缺少 jar 不会 `NoClassDefFoundError`。
- **不装 Extras**：只注册 Universal..Ultimate 5 级（10 台）；Absolute..Infinite 不注册，其 8 条配方与 8 张战利品表加 `neoforge:mod_loaded: mekanism_extras` 条件，pickaxe 标签为 `required:false` 可选条目；Stack/Creative 升级与 Extras 等级安装器不存在；升级回退为 Speed/Energy/Muffling + 自定义（充能 4 / 合成 5 项）。
- **不装 Empowered Unleashed**：其 6 个升级与 Auto Inserter 侧配置不存在；仅 Extras 时支持升级 6 / 7 项。
- **完整环境（Extras+Empowered）**：18 台、20 条本模组配方、支持升级 12 / 13 项，自定义升级序号仍为 **16/17**（与 1.4.x 存档一致）。
- Absolute..Infinite 的 LED 模型/贴图从 MIT 许可的 Mekanism Extras 复制进本命名空间并署名，资源自包含（外部模型/贴图引用仅剩必需 Mekanism 的 30 个）。
- **旧存档提醒**：完整环境存档移除 Extras/Empowered 会丢失 Absolute..Infinite 机器；自定义升级 NBT 序号 16/17 → 10/11（仅 Extras）→ 7/8（仅必需），旧档里的 Energy-Saving/Capacity Expansion 可能丢失。移除可选 mod 前请备份并清出相关机器/升级。
- 验证：资源校验 131 JSON / 30 外部引用 PASS；三环境最终 jar 冒烟：完整 3289 配方 `Done (5.191s)`、仅 Extras 3279 `Done (4.941s)`、仅必需 3086 `Done (4.128s)`，退出码 0；临时机制测试 24 / 22 / 19 PASS。
- 编译说明：Extras/Empowered 运行时可选，但编译仍需其 jar 在 javac classpath（被禁用时用 `-ModsDir` 指向副本）。

## 1.4.3 — 发布准备（2026-12-19）

- 与 1.4.2 玩法/性能相同；更新 `mods.toml` 描述、版本、`logoFile="icon.png"`、`credits`；新增 256×256 `icon.png` 与 `docs/release/` 图标/横幅；`LICENSE` 版权人更名；修正贴图/图标来源及 Powah 仅依赖的署名；新增 README_EN、CHANGELOG、发布文档与图标生成脚本；`.gitignore` 增加 `dist/`、`.tools/`、日志等。
- 资源校验 123 JSON / 35 引用；服务端冒烟 3289 配方、`Done (4.496s)`。后被 1.5.0 取代（保留元数据与图标）。

## 1.4.2 — 性能优化（2026-12-19）

玩法数值、配方、耗能、批大小、升级等级与存档格式均不变。

- 新增共享 `EnergizingRecipeCache`（每个 `RecipeManager` 构建一次）：预计算结果、规模耗能、ID 映射与单原料物品索引（自定义原料 fallback）。
- 充能工厂：每条产线每 tick 只解析一次配方并复用；移除全表扫描与 stream 分配；复用缓冲；同批大小能量单价只算一次；空闲失败扫描缓存指纹。
- 合成工厂：无输入/输出全满快速路径；失败扫描指纹缓存；输出槽摘要；整批原料→候选槽矩阵；取消每 craft 计数克隆；批次开始计划复用（输入变化安全回退，不丢物品）；产物整批一次插入。
- 基准（最小依赖服务端、14 条 energizing 配方、3 轮最小值）：空闲合成 −65.5% ~ −96.7%、活跃 Stack 8 合成 −52.6%、空闲充能 −88.3% / −88.8%、活跃 17 线充能 −50.2%。
- 优化行为回归 11 / 11 PASS；资源校验 123 JSON / 35 引用；服务端冒烟 3289 配方、`Done (4.464s)`。

## 1.4.1 — 升级同步与额外输出列（2026-12-19）

- 修复安装/拆除扩展容量升级后 GUI 必须点一次“升级”标签才刷新：菜单增加两个常驻 `SyncableInt`（扩展/节能等级），GUI、JEI 箭头区域与显示 FE/t 立即同步。
- 用精确机器 NBT（Stack 8、Capacity 4、Energy-Saving 4、Speed/Energy 32、Empowered 附加升级、2×10¹⁷ FE）复核额外输出列：空输出 3 tick 依次写入 512 / 1024 / 1536 件（24 格全满）；清一格后恢复填充；卸载输出格可返还两种自定义升级（含 Shift 一次 4 个）。
- 热修复测试 21 / 21 PASS；资源未改；服务端冒烟 3289 配方、`Done (7.913s)`。

## 1.4.0 — 创造升级修复、可扩展布局与两个新升级（2026-12-19）

- **创造升级读档修复**：Mekanism 读取升级组件后读入旧的有限 `stored` 值覆盖满能量，导致无限容量下持续吸电；现在在所有容器读取完成后重新应用 Creative，并在服务端每 tick 校正容量与存量为 `Long.MAX_VALUE`。
- **合成工厂布局**：默认 4×4 输入 + 4×2 输出；扩展容量升级每级 +2 输入列、+1 输出列，最高 4×12（48）输入 + 4×6（24）输出，GUI 宽 200 → 254 → 308 → 362 → 416。
- **节能升级**（上限 4，两种机器）：每级耗电 ÷10（4 级 ÷10000，最低 1 FE）；实际抽取与显示 FE/t 同步。
- **扩展容量升级**（上限 4，仅合成工厂）：每级 +2 输入列/+1 输出列；锁定列拒绝插入，拆除时内容物掉落。
- 自定义 `Upgrade` 枚举值追加在 Extras 之后（Extras 13 STACK / 14 IONIC / 15 CREATIVE 不变；新 16 ENERGY_SAVING / 17 CAPACITY_EXPANSION），保留旧存档序号；新增升级物品、图标、模型、翻译、两条配方与 `glass_any_color` 标签。
- 新配方：节能升级 = 任意颜色玻璃×2 + 原子合金×2 + 锇粉；扩展容量升级 = 玻璃×2 + 原子合金×2 + 金粉。
- 运行期测试 22 / 22 PASS；资源校验 123 JSON / 35 引用；服务端冒烟 3289 配方。

## 1.3.0 — 镜像贴图与充能工厂堆叠批处理（2026-12-19）

- 充能合成工厂使用独立镜像贴图集 `body_crafting/` 与模型 `factory/crafting/**`；充能工厂贴图不变。
- 修复充能工厂 Stack Upgrade：每条产线每周期处理 `min(2^等级, 输入数量, 输出空间)` 个物品，批次进度、耗电、产出同倍率缩放（每件总耗能不变）；批次大小写入 NBT；等待输出时不重复耗电。
- 堆叠升级测试 5 / 5 PASS；服务端冒烟 3287 配方。

## 1.2.1 — JEI 信息页文案（2026-12-18）

- JEI 信息页改为指定简述：“充能工厂：完成powah单个物品的充能操作。” / “充能合成工厂：完成powah多个物品的充能合成操作。”；英文同步。
- 无玩法、贴图或配方变更。

## 1.2.0 — 更名 Mekanism Powah / 命名空间迁移（2026-12-18）

- 显示名 **Mekanism Powah**；modId、资源/数据命名空间与全部注册 ID 从 `powah_charging_factory` 迁移为 **`mekanism_powah`**。
- jar 命名改为 `Mekanism_Powah-NeoForge-1.21.1-<版本>.jar`。
- 旧 `powah_charging_factory:*` 存档/物品不兼容，无自动迁移；贴图、模型、配方与数值未改。

## 1.1.0 – 1.1.9 — 早期迭代（2026-12-18）

- 1.1.0：新增无等级 Universal 级（共 9 级、18 台机器）、单原料充能工厂（3–17 线、自动平分）、多原料充能合成工厂（重复原料同格）；核心逻辑 47 / 47。
- 1.1.1：等级名称颜色/描述、自动平分标签点击区、JEI 点击区；外观探针 8 / 8。
- 1.1.2：合成工厂能量条 x 位置微调。
- 1.1.3–1.1.9：自定义灌注工厂风格方块贴图（正面“充电核心”、保留原版警示条、细窄黄色闪电）、白色 Universal LED；参考/草稿素材保留在 `texture-work/`。

## 1.0.x — 早期私有构建

- 两种机器与原生等级安装器原型；逐级能量缓存/速率/产线数；后被 1.1+ 系列取代。
