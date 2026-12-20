# Tactical Archetypes · 战术职阶附魔

> 九个单等级职阶附魔：能打、能奶、能给队友和宠物套盾。

适用版本：**Minecraft 1.21.1 · NeoForge 21.1.x · Java 21**  
当前版本：**0.2.1（多语种与职业分支命名更新；实机验收状态见下文）**

本模组只新增九个附魔及其服务端逻辑：没有新方块、新物品、新生物、新维度、GUI、技能树、自定义贴图、自定义模型或自定义音效。表现反馈全部使用原版粒子和原版音效。除 NeoForge 与 Minecraft 本身外**没有强制依赖**。

---

## 1. 九个附魔

| 槽位 | 英文名 | 中文名 | 附魔 ID（用于命令/配置） | 默认效果 | 默认代价 / 限制 |
|---|---|---|---|---|---|
| 胸甲 | Soloblade | 武者 | `tactical_archetypes:musha` | 残血时攻速随已损失生命提高，最多 +40%；近战命中回复实际伤害的 8%（每次最多 4 HP） | **无法接受外部治疗（含食物与自然恢复），只能靠攻击回复**；与其余四种胸甲职阶附魔互斥 |
| 胸甲 | Liberator | 解放者 | `tactical_archetypes:liberator` | 未处于解放状态时每秒 +1 层，最多 20 层；下一次近战命中消耗全部层数，进入 10 秒解放：每层使近战伤害 +10%（最高 +200%） | 触发的那一击不享受加成，解放期间不叠层；与其余四种胸甲职阶附魔互斥 |
| 胸甲 | Phalanx Caster | 阵法术师 | `tactical_archetypes:phalanx` | 潜行时受到的伤害 ×0.60（减伤 40%）；潜行近战命中时以命中点为中心 3.5 格内敌人受 4 HP 爆发伤害 | 爆发冷却 3 秒，不伤玩家/宠物/友方/村民/中立动物；与其余四种胸甲职阶附魔互斥 |
| 胸甲 | Reaper | 收割者 | `tactical_archetypes:reaper` | 近战命中时对主目标 2.5 格内其他敌人造成实际伤害 50% 的溅射；每伤害 1 个敌人回复 1 HP，每次挥击最多计入 3 个敌人 | **无法接受外部治疗（含食物与自然恢复），只能靠攻击回复**；与其余四种胸甲职阶附魔互斥 |
| 胸甲 | Incantation Medic | 咒愈师 | `tactical_archetypes:incantation` | 近战命中时治疗 8 格内当前生命比例最低的受伤友方，回复实际伤害的 15%（最多 4 HP） | 永远不会治疗自己；无友方目标时不生效也不进冷却；冷却 0.3 秒；与其余四种胸甲职阶附魔互斥 |
| 剑 | Swordmaster | 剑豪 | `tactical_archetypes:swordmaster` | 主手持剑近战命中且目标仍存活时，追加一次实际伤害 50% 的斩击 | 仅剑生效，斧/空手/副手不触发；二段为独立标记伤害，不递归、不额外耗耐久、首段击杀不出二段 |
| 弓 | Mystic Caster | 秘术师 | `tactical_archetypes:mystic` | 拉弓每 1 秒 +1 层，最多 3 层；松弦时每层额外射出 1 支箭，每支造成主箭基础伤害的 50% | 仅弓，不支持弩；额外箭不耗弹药、不可拾取、不继承无限/火矢/冲击等附魔；拉弓中断或切物品清空层数 |
| 弓、弩 | Chain Caster | 链术师 | `tactical_archetypes:chain` | 箭矢/弩箭命中后向 4 格内最近的未命中敌人弹跳，最多额外 2 个目标；每次为前一跳实际伤害的 85%，并施加 10 tick 缓慢 I | 每名玩家 0.5 秒冷却；不伤玩家/宠物/友方/村民/非敌动物；近战不触发；在弓上与秘术师互斥 |
| 盾牌 | Guardian | 守护者 | `tactical_archetypes:guardian` | 盾牌成功格挡后，为自己和 8 格内友方（含驯服宠物与标签伙伴）添加 4 HP 伤害吸收，持续 6 秒 | 冷却 10 秒；同一附魔来源不叠加、不刷新；已有更高吸收不覆盖；只给吸收，不治疗 |

胸甲五选一互斥组为 `chest_archetype`（武者 / 解放者 / 阵法术师 / 收割者 / 咒愈师）；弓上秘术师与链术师互斥组为 `ranged_caster`。不同槽位（胸甲 + 剑/弓/弩 + 盾牌）可以同时生效，也可与原版附魔共存。

---

## 2. 如何获得

九个附魔都是**非宝藏附魔**，已加入原版 `#minecraft:non_treasure` 标签，因此会按原版机制进入：

- 附魔台（直接附魔对应装备，或给书附魔后使用铁砧）；
- 村民交易与流浪商人交易；
- 钓鱼与战利品随机附魔池；
- 生物生成时的随机装备附魔池。

不添加自定义宝箱、自定义村民交易或自定义战利品表。盾牌可用附魔书 + 铁砧附上守护者，也可直接用附魔台附魔盾牌。

### 创造模式物品栏与 JEI

- 九个职业分支的附魔书都已显式加入 **战斗（Combat）**、**工具与实用物品（Tools & Utilities）** 与 **原材料（Ingredients）** 三个创造模式标签页，并同时进入对应的搜索页签；每本都是原版 `minecraft:enchanted_book`，带对应的 `stored_enchantments` 数据，不新增自定义物品。
- 对原版已生成的条目会先查重再插入，避免与 Ingredients 的原版自动生成或其它模组重复。
- **JEI 是可选兼容，不是强制依赖**：工程以 `compileOnly` 方式对照 JEI 19.56.0.439 API 编译，`neoforge.mods.toml` 中 JEI 依赖类型为 `optional`。JEI 19.x 会读取创造标签页并自带附魔书子类型解释器；额外提供的 `TacticalArchetypesJeiPlugin` 会在 JEI 运行时检查缺少哪些职业分支附魔书，仅补缺、不重复添加。
- 不安装 JEI 时上述插件类不会被加载，模组与专用服务端正常运行。

管理员测试命令（需要权限等级 2）：

```mcfunction
/enchant @s tactical_archetypes:musha 1
/enchant @s tactical_archetypes:liberator 1
/enchant @s tactical_archetypes:phalanx 1
/enchant @s tactical_archetypes:reaper 1
/enchant @s tactical_archetypes:incantation 1
/enchant @s tactical_archetypes:swordmaster 1
/enchant @s tactical_archetypes:mystic 1
/enchant @s tactical_archetypes:chain 1
/enchant @s tactical_archetypes:guardian 1
```

以上命令还在等待完整客户端里的 `T01` 实机记录；自动化数据测试确认九个附魔定义、槽位、互斥标签与附魔台候选池均能加载。

---

## 3. 规则细节

### 3.1 “实际伤害”与二段伤害

- 所有附魔使用**实际扣除目标生命的值**：已排除被伤害吸收盾吃掉的部分，也排除过量伤害。
- 持续伤害（中毒、火焰、凋零等环境/效果伤害）不触发任何附魔。
- 剑豪的二段、阵法术师的爆发、收割者的溅射、链术师的弹跳都使用独立的 `tactical_archetypes:*` 伤害类型，并带有“不触发任何命中附魔”的标记；它们不会递归触发自身或其它 on-hit 附魔，也不会再次触发解放者增伤。
- 除剑豪仅主手剑外，近战触发类附魔**不限制手持武器**。

### 3.2 禁疗（武者、收割者）

- 默认 `externalHealingMultiplier = 0.0`：药水、再生效果、他人治疗、食物与自然恢复全部无法回复生命。
- **食物回血永久禁用**，即使把 `externalHealingMultiplier` 调到 0.5 或 1.0 也不会放宽：
  - 普通食物、模组食物的直接回血；
  - 金苹果 / 附魔金苹果 / 谜之炖菜等食物带来的瞬间治疗或再生；
  - 饱食度满后的自然恢复。
- 进食仍正常恢复饥饿值与饱和度；金苹果提供的**伤害吸收**不是治疗，仍然生效；守护者的护盾也仍然可以给禁疗目标。
- 武者与收割者自己的攻击回血走内部治疗通道，绕过自身禁疗。
- 咒愈师选人时会直接跳过禁疗目标；守护者的护盾仍可给禁疗目标。

### 3.3 友方判定

`allies.policy` 可选：

- `SMART`（默认）：同计分板队伍玩家 + 未加入任何队伍的玩家算友方；明确属于其他队伍的玩家不算。
- `ALL_PLAYERS`：除自己外所有玩家。
- `TEAM_ONLY`：仅同队玩家。
- `PETS_ONLY`：只对宠物/伙伴生效（守护者仍始终可以给自己）。

原版宠物：已驯服且主人是施法者的 `TamableAnimal`（狼、猫、鹦鹉等）以及归属为施法者的驯服马类。模组伙伴优先按通用 `OwnableEntity` 主人接口识别；无法通过接口识别时，整合包可把实体类型加入实体标签 `#tactical_archetypes:allies` 作为兜底。`allies.healPets` 默认 `true`，关闭后不把普通宠物算作友方（标签伙伴仍生效）。

默认不算友方：村民、铁傀儡、中立生物、普通动物（除非被标签加入）。咒愈师永远不会把自己列入候选；守护者总是包含有效的自己。

### 3.4 冷却与持久化

- 玩家状态通过 NeoForge `AttachmentType` 持久化：解放者层数/计时/剩余解放时间/锁定增伤、四个冷却剩余 tick、食物再生窗口。
- 登出重进保留；死亡清空（重置为全新状态）。秘术师的层数完全由当前拉弓物品与拉弓 tick 推导，切物品/松弦/登出即清零，不跨会话保存。
- 所有计时只在玩家在线时递减，离线冻结；重登不会重置冷却。
- 武者的攻速是临时 `ATTACK_SPEED` 修饰符（`ADD_MULTIPLIED_BASE`），只在实际加成变化时更新；卸甲、禁用、旁观、死亡、登出/换维度都会清除，不改基础属性。

### 3.5 守护者吸收的具体规则

- 格挡事件确认后**延迟到本 tick 结束的 `ServerTickEvent.Post`** 才发放，避免自己新获得的护盾被本次格挡伤害吃掉。
- 用临时 `MAX_ABSORPTION` 属性修饰符 + 记录表实现任意配置吸收量，因此可以精确配置为任意 HP，而不局限于原版吸收药水的 4 HP 倍数。
- 目标已有同一附魔来源的未过期护盾时跳过（不叠加、不刷新）；当前吸收量已达到或超过配置值时跳过；已有更高原版吸收效果（如吸收 II/III/IV）时跳过，不覆盖。
- 到期、死亡、登出、换维度、实体跨维度时都会清理瞬态修饰符并剥离我们的剩余份额；若期间目标获得了原版吸收效果，只移除我们的修饰符而不再扣减原版药水吸收。
- 只增加伤害吸收，不调用治疗，不触发禁疗拦截。

---

## 4. 配置

配置文件路径：`config/tactical_archetypes-common.toml`（NeoForge COMMON 配置）。

总开关 `enabled`（默认 `true`）关闭后九个附魔全部无效；每个附魔还有各自的 `<id>.enabled`。关闭效果后附魔定义与附魔书仍然存在，只是不生效；武者会移除攻速修饰符，解放者会清空状态，守护者不再发放新盾。

### 4.1 默认数值

| 分组 | 配置键（省略前缀） | 默认值 |
|---|---|---|
| 通用 | `enabled` | `true` |
| 友方 | `allies.policy` / `allies.healPets` / `allies.radius` | `SMART` / `true` / `8.0`（范围 1.0–8.0） |
| 武者 | `musha.attackSpeedCoefficient` / `attackSpeedCap` / `healRatio` / `healCap` / `externalHealingMultiplier` | `0.80` / `0.40` / `0.08` / `4.0` / `0.0` |
| 解放者 | `liberator.bonusPerStack` / `maxStacks` / `secondsPerStack` / `liberationSeconds` | `0.10` / `20` / `1.0` / `10.0` |
| 秘术师 | `mystic.secondsPerStack` / `maxStacks` / `extraArrowDamageRatio` / `extraArrowSpreadDegrees` | `1.0` / `3` / `0.50` / `2.5` |
| 阵法术师 | `phalanx.sneakDamageReduction` / `burstDamage` / `burstRadius` / `burstCooldownSeconds` | `0.40` / `4.0` / `3.5` / `3.0` |
| 剑豪 | `swordmaster.secondStrikeRatio` | `0.50` |
| 收割者 | `reaper.splashRadius` / `splashRatio` / `healPerEnemy` / `maxTargetsHealed` / `externalHealingMultiplier` | `2.5` / `0.50` / `1.0` / `3` / `0.0` |
| 链术师 | `chain.maxBounces` / `searchRadius` / `hopRatio` / `slowTicks` / `cooldownSeconds` | `2` / `4.0` / `0.85` / `10` / `0.5` |
| 咒愈师 | `incantation.healRatio` / `healCap` / `cooldownSeconds` | `0.15` / `4.0` / `0.3` |
| 守护者 | `guardian.absorption` / `durationSeconds` / `cooldownSeconds` | `4.0` / `6.0` / `10.0` |

每个附魔的 `<id>.enabled` 默认均为 `true`。完整的范围与注释由生成的 common 配置给出；所有默认值是首轮试玩起点，改动必须记录在 [CHANGELOG.md](CHANGELOG.md)。

> **任务书内部冲突记录**：任务书 E03/T05 写“秘术师每 1 秒叠 1 层”，§6 配置表却写“每层所需秒数 2”。本版本按 E03/T05 的验收口径取默认 **1.0 秒**（20 tick）；`mystic.secondsPerStack` 可改为 `2.0`。
>
> 解放者“解放持续 10 秒”默认为 `10.0` 秒 = **200 tick**；工程方案草稿中曾出现的“600 tick”是笔误，已按 200 tick 实现并用测试锁定。

---

## 5. 安装与构建

### 玩家安装

1. 准备 Minecraft 1.21.1、NeoForge 21.1.x 与 Java 21。
2. 把发布 jar（`build/libs/tactical_archetypes-0.2.1.jar`）放入服务端或客户端的 `mods/` 目录。
3. 单人游戏需要同时在客户端安装；专用服务器只需服务端安装，客户端加入不需要本模组（原版客户端仍可看到附魔名称的回退显示，建议两端都装以显示中文名与 tooltip）。
4. 不需要安装任何额外模组。

### 开发者构建

```powershell
cd D:\game\mod\rougemc\tactical-archetypes
.\gradlew.bat build --console=plain
.\gradlew.bat test --console=plain
```

本工作区沙箱不能写用户目录，因此在本机运行前需要：

```powershell
$env:GRADLE_USER_HOME='D:\game\mod\rougemc\tactical-archetypes\.gradle-user-home'
```

工程在 `build.gradle` 里用 ModDev 2.0.144 的 `enable { version = neo_version; disableRecompilation = true }`，直接使用 NeoForge 已打补丁的编译类，跳过 NFRT 在本沙箱低完整性令牌下失败的 `javac` 重编译步骤；这是构建环境适配，不改变模组行为。`.gradle-user-home/` 已在 `.gitignore` 中，不随源码交付；在普通开发机上删除该行或使用正常的 `neoForge { version = project.neo_version }` 即可按标准联网流程解析依赖。

服务端 GameTest：

```powershell
# 首次运行需在 run/eula.txt 中写 eula=true
.\gradlew.bat runGameTestServer --console=plain
```

真实客户端启动（当前环境未执行）：`.\gradlew.bat runClient --console=plain`。

### 发布物

- 发布 jar：`build/libs/tactical_archetypes-0.2.1.jar`（仅含主类、数据与 21 份完整语言文件，不含 JUnit、GameTest 类或测试结构模板）。
- 语言文件：`src/main/resources/assets/tactical_archetypes/lang/` 下 21 个完整 locale：
  `en_us`、`zh_cn`、`zh_tw`、`ja_jp`、`ko_kr`、`de_de`、`fr_fr`、`es_es`、`es_mx`、`pt_br`、`ru_ru`、`uk_ua`、`pl_pl`、`it_it`、`nl_nl`、`sv_se`、`tr_tr`、`id_id`、`vi_vn`、`th_th`、`ar_sa`。每个 locale 都有 43 个键，包含九个名称、全部 tooltip、动作栏、禁用提示和四条死亡消息。
- 验证记录：[docs/verification-report.md](docs/verification-report.md)、[docs/manual-test-checklist.md](docs/manual-test-checklist.md)。
- 上架文案：[docs/store-listing.md](docs/store-listing.md)。
- 命名说明：[docs/naming-check.md](docs/naming-check.md)（按要求改为九个职业分支名后的命名与发布合规说明）。

---

## 6. 自动化测试与验证状态

自动化已通过：

- **JUnit 5：109 个测试，0 失败 / 0 错误 / 0 跳过**。覆盖武者、解放者、秘术师、阵法术师、剑豪、收割者、链术师、咒愈师、守护者的纯公式/状态机、禁疗来源分类、友方策略矩阵、配置默认项、9 个附魔 JSON 与标签结构、21 个 locale 的键集合/占位符/未回退原始键检查、职业分支名检查、禁疗句同步检查与旧公开名称清理检查。
- **专用服务端 GameTest：13 个真实运行时测试全部通过**。覆盖九附魔数据/互斥/附魔台候选池，九个附魔书在战斗、工具与实用物品、原材料标签页的父页与搜索页均存在且不重复，武者攻速与回血/禁疗，秘术师副箭生成/不耗箭/不继承弓附魔，剑豪二段与首杀不出二段，收割者 5 敌只回 3 HP 与禁疗，咒愈师单人自保禁则/治疗驯服宠物，阵法术师潜行减伤与 3 秒爆发冷却，解放者 20 层/触发/增伤/200 tick 结束/重新蓄力，链术师 2 跳衰减/缓慢/冷却，守护者延迟发放/只给吸收不治疗/6 秒到期清理。
- 构建与日志原件：[docs/logs](docs/logs)。

**尚未验证（不得当作已通过）：**

- 本环境没有图形客户端与第二位真实玩家：`T14` 专用服务端 + 完整客户端双人/宠物实机全流程、断线重连与死亡界面、9 段 10–20 秒录屏/截图全部**未执行**。人工清单见 [docs/manual-test-checklist.md](docs/manual-test-checklist.md)。
- `/enchant` 命令与附魔台/铁砧 GUI 的实机逐项操作尚未人工录屏；GameTest 只验证了动态注册表、附魔台候选池、`canEnchant` 与互斥 API。
- 粒子、音效、跳字观感、动作栏显示、客户端 tooltip 排版需要实机目检。
- **JEI 客户端界面尚未实机打开验证**：已按 JEI 19.56.0.439 API 编译通过，并用 GameTest 验证创造标签页确实提供九本书；JEI 运行时补缺插件需在真实客户端安装 JEI 后目检一次。
- `externalHealingMultiplier > 0` 时，依靠调用栈区分自然恢复/食物/药水与“食物再生窗口”。默认倍率 `0.0` 时所有外部治疗直接取消，不依赖分类器；调高倍率后的精细区分尚未实机验证，极端 JIT 内联情况下可能把窗口内的再生药水也当作食物禁掉（保守方向，不会放行食物回血）。

---

## 7. 已知限制

1. **不能拦截绕过 NeoForge 事件的直接改血**：其他模组若直接 `setHealth` 或通过自定义网络/数据包改生命，本模组的 `LivingHealEvent` 禁疗无法保证覆盖。任务书 §2.2 已列为已知限制。
2. **原版伤害吸收是单一浮点池**：守护者的护盾与其他原版/模组吸收来源同时存在时可能互相钳制；若目标期间获得原版吸收效果，到期时只移除本模组的属性修饰符，剩余量归原版药水管理。默认单人/双人主流程不受影响。
3. **秘术师副箭**是普通箭，不继承弓附魔、不耗弹药、不可拾取；每支造成主箭基础伤害（含力量等无条件基础增伤）的 50%，并复制主箭的满蓄力暴击标记。箭矢命中同一目标时仍受原版受伤无敌帧/护甲结算影响，实际跳字可能因目标、取整与随机暴击略有差异。秘术师与链术师互斥，秘术师副箭 `getWeaponItem()==null` 因此不会触发链术师。
4. **链术师**只会搜寻实现了原版 `Enemy` 标记的敌对生物；不把中立生物、普通动物、村民、铁傀儡、玩家、宠物、标签伙伴当作弹跳目标。寻找最近目标使用实体包围盒扩张后的球半径近似，实际边缘可能受碰撞箱尺寸影响。
5. **伙伴识别**：首版不包含任何特定伙伴模组的反射/硬编码软兼容层；通用 `OwnableEntity` 主人接口与原版已驯服宠物直接支持，其他伙伴模组请把实体类型加入 `#tactical_archetypes:allies` 标签（数据包即可追加，无需改模组）。
6. **版本控制**：本机没有 `git` 可执行文件，任务书要求的“每完成一个附魔至少一次提交”未执行；交付目录是可构建源码，但提交历史未生成。
7. **版本号**：因为完整客户端、双人联机与实机录屏尚未完成，当前按预发布测试版 **0.2.1** 交付；人工验收全部通过后再决定是否升为 1.0.0。
8. **职业分支命名**：按项目所有者 0.2.0 的要求，九个附魔的玩家可见名称改为职业分支名（中文为武者 / 解放者 / 秘术师 / 阵法术师 / 剑豪 / 收割者 / 链术师 / 咒愈师 / 守护者；英文对应 Soloblade / Liberator / Mystic Caster / Phalanx Caster / Swordmaster / Reaper / Chain Caster / Incantation Medic / Guardian）。这些名称属于第三方作品《明日方舟》的职业分支称谓；如公开发布或商业分发，请先自行确认名称使用权限与必要的声明。模组代码、贴图和音效均未使用该作品的官方素材。

---

## 8. 许可

`All Rights Reserved`（模组元数据与工程设置）。发布前由项目所有者确认最终许可证与分发渠道。
