# Tactical Archetypes — 工程方案（PLAN.md）

> **0.2.0 所有者变更（覆盖下文历史方案）**：玩家可见名称已按要求改回《明日方舟》九个职业分支名——中文：武者、解放者、秘术师、阵法术师、剑豪、收割者、链术师、咒愈师、守护者；英文：Soloblade、Liberator、Mystic Caster、Phalanx Caster、Swordmaster、Reaper、Chain Caster、Incantation Medic、Guardian。内部 id、逻辑、配置键不变。语言文件由 2 份扩展为 21 份完整 locale。下文 §3、§16 中关于 0.1.0 原创对外名与双语范围的表述属于历史记录，不再代表当前发布口径；最新口径见 `CHANGELOG.md`、`README.md`、`docs/naming-check.md`。

> 阶段：A（方案）。本文件是唯一产出物，位于新目录 `D:\game\mod\rougemc\tactical-archetypes\`。
> 根目录 `D:\game\mod\rougemc` 是无关旧项目 Hex Augments（`mod_id=hexaugments`），**未修改、不得修改**；新项目一切文件只写在本目录。
> 依据：任务书 `D:\work\deepseek\战术职阶附魔Mod-任务书-v1.5.md`；本地 NeoForge 21.1.249 源码 `D:\game\mod\rougemc\build\moddev\artifacts\neoforge-21.1.249-sources.jar`（下称「sources jar」）；原版数据 `neoforge-21.1.249-client-extra-aka-minecraft-resources.jar`；FML 签名用 `javap` 读自 Gradle 缓存里的 `loader-4.0.44.jar` / `bus-8.0.5.jar`。文中行号均指 sources jar 内文件行号。

---

## 1. 结论摘要

| 项 | 决定 |
|---|---|
| 工程位置 | `D:\game\mod\rougemc\tactical-archetypes`（独立 Gradle 工程，不触碰根目录） |
| 平台 | MC 1.21.1 · NeoForge 21.1.249 · Java 21 · ModDev Gradle 插件 2.0.144 · Gradle wrapper 9.2.1 |
| mod id / 包名 | `tactical_archetypes` / `com.tacticalarchetypes` |
| 附魔 | 9 个单等级（`max_level: 1`）数据驱动附魔，`data/tactical_archetypes/enchantment/<id>.json`，无 `effects`（纯事件代码）；内部 id 固定 `musha, liberator, mystic, phalanx, swordmaster, reaper, chain, incantation, guardian` |
| 范围 | 无方块/物品/生物/维度/GUI/自定义贴图音频/客户端渲染/网络包/mixin；仅 Java 代码 + 数据 JSON + 两份 lang |
| 玩家状态 | NeoForge `AttachmentType`（Codec 序列化），默认「死亡不复制、活着克隆/回主世界复制」；冷却按剩余 tick 递减并持久化 |
| 实际伤害口径 | `LivingDamageEvent.Pre` 记录扣血前生命 `h0`；`Post` 取 `actual = max(0, min(h0, Post.getNewDamage()))`（Post 的 newDamage 已扣吸收盾，再用 `h0` 截掉过量伤害） |
| 二段/法术伤害 | 4 个自定义伤害类型 + 原版伤害类型标签（`bypasses_cooldown` 等）；`directEntity`/`causingEntity` 都是玩家但类型不是 `minecraft:player_attack`，天然不触发任何 on-hit 附魔 |
| 禁疗 | `LivingHealEvent` 拦截全部 `heal()` 路径；自身回血走 `InternalHealing` 线程内通道；食物/自然恢复用 `HealSourceClassifier` 固定为 0，不吃 `externalHealingMultiplier` |
| 自动化测试 | JUnit 5 + ModDev `unitTest`（已验证本机可跑）；GameTest 模板需结构 NBT，首版不默认启用，列为可选 |
| 本机限制 | PATH 与常见目录均无 `git`，任务书「每附魔一次提交」当前无法执行（需安装/指定 git，或记录为未完成项）；真实客户端/双人/宠物实机验收无法在本阶段完成 |

---

## 2. 构建与测试配置（复用根目录已验证配置）

根目录文件只读参考：`build.gradle`、`gradle.properties`、`settings.gradle`、`gradlew`、`gradlew.bat`、`gradle/wrapper/*`（Gradle 9.2.1）。新工程复制后**删除 hexaugments 专属内容**：

| 文件 | 新内容要点 |
|---|---|
| `gradlew` / `gradlew.bat` / `gradle/wrapper/gradle-wrapper.jar` / `gradle-wrapper.properties` | 原样复制（distributionUrl `gradle-9.2.1-bin.zip`） |
| `settings.gradle` | `pluginManagement { repositories { gradlePluginPortal(); maven { url = 'https://maven.neoforged.net/releases' } } }`；`plugins { id 'org.gradle.toolchains.foojay-resolver-convention' version '1.0.0' }`；`rootProject.name = 'tactical-archetypes'` |
| `gradle.properties` | `org.gradle.jvmargs=-Xmx3G`；`org.gradle.parallel=true`；`minecraft_version=1.21.1`；`neo_version=21.1.249`；`minecraft_version_range=[1.21.1]`；`neo_version_range=[21.1,)`；`junit_version=5.10.2`；`mod_id=tactical_archetypes`；`mod_name=Tactical Archetypes`；`mod_version=0.1.0`；`mod_group_id=com.tacticalarchetypes`；`mod_authors=...`；`mod_license=All Rights Reserved`（待项目所有者确认）；`mod_description=...`（原创英文简介，不含任何参考作品专名） |
| `build.gradle` | `java-library` + `net.neoforged.moddev` 2.0.144 + `idea`；`java.toolchain.languageVersion = 21`；`neoForge { version = project.neo_version; runs { client{} server{ programArgument '--nogui' } data{} gameTestServer{ type='gameTestServer'; systemProperty 'neoforge.enabledGameTestNamespaces', mod_id } }; mods { "${mod_id}" { sourceSet sourceSets.main } } }`；`neoForge.unitTest { enable(); testedMod = neoForge.mods.getByName(mod_id) }`；Windows 上 `configurations.configureEach { exclude group: 'io.netty', module: 'netty-transport-native-epoll' }`；`dependencies { testImplementation "org.junit.jupiter:junit-jupiter:${junit_version}"; testRuntimeOnly 'org.junit.platform:junit-platform-launcher' }`；`processResources` 只对 `META-INF/neoforge.mods.toml` 展开占位符；`JavaCompile` UTF-8 + `release = 21`；`test { useJUnitPlatform(); testLogging { events 'failed'; exceptionFormat 'full' } }`；`jar` manifest 用 `tactical_archetypes` 元数据。**删除** `verifySampleAddon`、`releaseExamples`、`hexaugments.projectDir` 系统属性、旧 `archivesName`。 |
| `.gitignore` | `.gradle/`、`build/`、`run/`、`run-*/`、`.idea/`、`*.iml` |
| `src/main/resources/META-INF/neoforge.mods.toml` | 沿用根目录模板：`modLoader="javafml"`、`loaderVersion="[1,)"`、`license="${mod_license}"`、`[[mods]] modId="${mod_id}" version="${mod_version}" displayName="${mod_name}" ...`；两条 required 依赖：`neoforge` versionRange `${neo_version_range}`、`minecraft` versionRange `${minecraft_version_range}`；**不加**任何其他依赖；无 `[[mixins]]` |
| `src/main/resources/pack.mcmeta` | `description` 改为本模组；`pack_format: 34`，`supported_formats { min_inclusive: 34, max_inclusive: 48 }`（沿用根目录写法） |

环境事实：`JAVA_HOME=D:\app\Java`，`java -version` = 21.0.8；根目录已成功用该配置产出 `build/libs`、`build/test-results`（JUnit 报告 tests>0, failures=0）。新工程依赖可复用本机 Gradle 缓存。命令（pwsh，工作目录必须是新目录）：

```powershell
Set-Location D:\game\mod\rougemc\tactical-archetypes
.\gradlew.bat build            # 编译 + 资源处理 + 单元测试 + jar
.\gradlew.bat test             # JUnit 5（unitTest 已启用）
.\gradlew.bat runClient        # 首次会生成 run/ 并可能下载资源
.\gradlew.bat runServer        # 专用服务端冒烟（需自行在 run/eula.txt 同意 EULA）
.\gradlew.bat runGameTestServer # 仅在提供了 GameTest 结构模板后可用
```

版本控制：当前 shell 无 `git`（PATH、`C:\Program Files\Git`、`%LOCALAPPDATA%\Programs\Git` 均无）。B 阶段先写 `.gitignore`；若 lead 能提供 git 路径则 `git init` 并按阶段提交，否则在交付说明中如实标记「版本控制未执行」。

---

## 3. 对外名称（暂定，发布前复核）

内部 id 永不变；对外名称只出现在 `lang` 与 `description.translate`。以下为原创组合词，不含任何干员名/技能名。已用 Modrinth 搜索 API（`https://api.modrinth.com/v2/search?query=%22<name>%22&limit=5`）逐个精确短语查询，**9 个全部 `total_hits: 0`**（本会话实测）。曾考虑的 `Aftercut`、`Voltaic Ricochet`、`Runesurge` 检索到同名 MC 附加包/附魔或他游物品，已弃用。CurseForge 站内搜索与中文名 MC 百科查重尚未做，发布前补；本查重不构成法律 clearance。

| id | 英文对外名 | 中文对外名 | Modrinth 精确查询 |
|---|---|---|---|
| musha | Crimson Toll | 赤血偿 | `https://api.modrinth.com/v2/search?query=%22Crimson%20Toll%22&limit=5` → 0 |
| liberator | Shacklebreak | 裂枷 | `...query=%22Shacklebreak%22` → 0 |
| mystic | Runerain | 符雨 | `...query=%22Runerain%22` → 0 |
| phalanx | Sigilward | 阵纹壁垒 | `...query=%22Sigilward%22` → 0 |
| swordmaster | Twinsever | 回锋 | `...query=%22Twinsever%22` → 0 |
| reaper | Gravebloom | 墓华 | `...query=%22Gravebloom%22` → 0 |
| chain | Arcskip | 弧跃 | `...query=%22Arcskip%22` → 0 |
| incantation | Succor Verse | 慰语 | `...query=%22Succor%20Verse%22` → 0 |
| guardian | Wardgift | 赐佑 | `...query=%22Wardgift%22` → 0 |

玩家可见文本（tooltip、动作栏、死亡消息、README）一律用对外名，不出现「武者/秘术/咒愈师」等工作名，也不出现任务书里给出的参考作品专名。

---

## 4. 数据层（1.21.1 精确 schema）

### 4.1 附魔定义 JSON

已查证 `Enchantment` 是 record：`Enchantment(Component description, EnchantmentDefinition definition, HolderSet<Enchantment> exclusiveSet, DataComponentMap effects)`（sources jar `net/minecraft/world/item/enchantment/Enchantment.java:62-72`）。`DIRECT_CODEC` 字段：`description`（必填，`ComponentSerialization.CODEC`）、`definition` 内联展开：`supported_items`（必填，item tag 或 id 列表）、`primary_items`（可选）、`weight`（必填，1..1024）、`max_level`（必填，1..255）、`min_cost`/`max_cost`（必填，`{"base": int, "per_level_above_first": int}`，无默认值）、`anvil_cost`（必填，非负 int）、`slots`（必填，`EquipmentSlotGroup` 名称列表）；`exclusive_set` 可选（默认空）；`effects` 可选（默认 `DataComponentMap.EMPTY`）。`EnchantmentDefinition.CODEC` 见 `Enchantment.java:638-665`，`Cost.CODEC` 见同文件 `Cost` record。`EquipmentSlotGroup` 合法名称：`any, mainhand, offhand, hand, feet, legs, chest, head, armor, body`（`EquipmentSlotGroup.java`）。

原版样例（`data/minecraft/enchantment/sharpness.json`、`protection.json`、`multishot.json`）确认了字段拼写与 `"exclusive_set": "#minecraft:exclusive_set/damage"` 的 tag 引用写法。示例（musha）：

```json
{
  "anvil_cost": 4,
  "description": { "translate": "enchantment.tactical_archetypes.musha" },
  "exclusive_set": "#tactical_archetypes:exclusive_set/chest_archetype",
  "max_cost": { "base": 50, "per_level_above_first": 0 },
  "max_level": 1,
  "min_cost": { "base": 1, "per_level_above_first": 0 },
  "primary_items": "#minecraft:enchantable/chest_armor",
  "slots": ["chest"],
  "supported_items": "#minecraft:enchantable/chest_armor",
  "weight": 4
}
```

9 个文件字段表（`min_cost {1,0}`、`max_cost {50,0}`、`max_level 1` 对所有附魔相同；`anvil_cost` 与 weight 为试玩起点）：

| id | weight | anvil_cost | supported_items = primary_items | slots | exclusive_set |
|---|---|---|---|---|---|
| musha | 4 | 4 | `#minecraft:enchantable/chest_armor` | `["chest"]` | `#tactical_archetypes:exclusive_set/chest_archetype` |
| liberator | 2 | 8 | `#minecraft:enchantable/chest_armor` | `["chest"]` | `#tactical_archetypes:exclusive_set/chest_archetype` |
| mystic | 6 | 4 | `#minecraft:enchantable/bow` | `["mainhand"]` | `#tactical_archetypes:exclusive_set/ranged_caster` |
| phalanx | 3 | 6 | `#minecraft:enchantable/chest_armor` | `["chest"]` | `#tactical_archetypes:exclusive_set/chest_archetype` |
| swordmaster | 10 | 4 | `#minecraft:enchantable/sword` | `["mainhand"]` | 无（省略） |
| reaper | 3 | 8 | `#minecraft:enchantable/chest_armor` | `["chest"]` | `#tactical_archetypes:exclusive_set/chest_archetype` |
| chain | 2 | 4 | `#tactical_archetypes:enchantable/chain` | `["hand"]` | `#tactical_archetypes:exclusive_set/ranged_caster` |
| incantation | 4 | 4 | `#minecraft:enchantable/chest_armor` | `["chest"]` | `#tactical_archetypes:exclusive_set/chest_archetype` |
| guardian | 4 | 6 | `#tactical_archetypes:shield_enchantable` | `["hand"]` | 无（省略） |

说明：
- 不写 `effects` 键（`optionalFieldOf("effects", DataComponentMap.EMPTY)`），逻辑全部在事件代码里；保留空 `effects:{}` 也合法但无必要。
- `weight` 初始值与任务书 §4.4 一致（剑豪 10、秘术师 6、武者/咒愈师/守护者 4、阵法/收割者 3、链术师/解放者 2）。
- `min_cost {1,0}` / `max_cost {50,0}`：附魔台对书的三档 power 约 1..30（`EnchantmentMenu` 用 `EnchantmentHelper.selectEnchantment`，候选条件 `power >= getMinCost(1) && power <= getMaxCost(1)`，见 `EnchantmentHelper.java:603-620`），该区间保证任何一档都落入，9 个池内权重即可出现；`anvil_cost` 只影响铁砧花费。
- 原版物品标签实测（client-extra jar）：`#minecraft:enchantable/chest_armor`→`#minecraft:chest_armor`；`#minecraft:enchantable/bow`=[`minecraft:bow`]；`#minecraft:enchantable/crossbow`=[`minecraft:crossbow`]；`#minecraft:enchantable/sword`→`#minecraft:swords`（含 6 种原版剑）；`#minecraft:enchantable/durability` 虽含 `minecraft:shield` 但过于宽泛（所有耐久物），守护者必须用自有标签。`c:shields` 在该 1.21.1 资源里不存在。

### 4.2 标签文件（全部为数据 JSON，不是新资源类型）

| 文件 | 内容 |
|---|---|
| `data/tactical_archetypes/tags/enchantment/exclusive_set/chest_archetype.json` | `{"values": ["tactical_archetypes:musha","tactical_archetypes:liberator","tactical_archetypes:phalanx","tactical_archetypes:reaper","tactical_archetypes:incantation"]}` |
| `data/tactical_archetypes/tags/enchantment/exclusive_set/ranged_caster.json` | `{"values": ["tactical_archetypes:mystic","tactical_archetypes:chain"]}` |
| `data/tactical_archetypes/tags/item/shield_enchantable.json` | `{"values": ["minecraft:shield"]}` |
| `data/tactical_archetypes/tags/item/enchantable/chain.json` | `{"values": ["#minecraft:enchantable/bow", "#minecraft:enchantable/crossbow"]}` |
| `data/tactical_archetypes/tags/entity_type/allies.json` | `{"values": []}`（空标签，供整合包追加；`AllyResolver` 用 `entity.getType().is(TagKey.create(Registries.ENTITY_TYPE, ...))`） |
| `data/minecraft/tags/enchantment/non_treasure.json` | `{"replace": false, "values": [全部 9 个 "tactical_archetypes:<id>"]}` |

互斥语义已查证：`Enchantment.areCompatible(a,b)` 双向检查 `exclusiveSet.contains`（`Enchantment.java` `areCompatible`）；附魔台 `selectEnchantment` 用 `filterCompatibleEnchantments`，铁砧走 `isEnchantmentCompatible`。`enchantment.tags` 目录在原版资源里是**单数** `tags/enchantment/`（`data/minecraft/tags/enchantment/exclusive_set/bow.json` 等）。

### 4.3 附魔台/生存可获得性（关键查证）

- `EnchantmentMenu.getEnchantmentList` 的候选池**只取**附魔注册表的标签 `EnchantmentTags.IN_ENCHANTING_TABLE`（原版 `data/minecraft/tags/enchantment/in_enchanting_table.json` = `{"values":["#minecraft:non_treasure"]}`）。原版 `non_treasure.json` 只列原版 9 个非宝藏之外的 34 个；不入标签的模组附魔**不会**出现在附魔台。
- 因此把 9 个 id 追加进 `minecraft:non_treasure`（`replace:false` 合并）。原版 `tradeable`、`on_random_loot`、`on_traded_equipment`、`on_mob_spawn_equipment` 都引用 `#minecraft:non_treasure`，于是同时进入附魔台、村民交易、战利品随机附魔、生物装备随机附魔；不需要自定义战利品注入。不做宝藏限定：不加 `treasure`。
- 书是任意附魔的 primary item：`IItemExtension#isPrimaryItemFor`（sources jar `IItemExtension.java:440-460`）对 `Items.BOOK` 直接返回 true；`supportEnchantment` 对 `enchanted_book` 也返回 true。所以「附魔台给书 → 铁砧附到胸甲/盾牌/弓/弩/剑」可行，包括原版不能直接附魔的盾牌。
- 实测验证（未做，属于 T01）：需要真实服务端/客户端 `/enchant @s tactical_archetypes:musha`、附魔台给书、铁砧应用；单元测试只能验 JSON 形状，不能证明游戏内已加载。

### 4.4 附魔效果查询（1.21.1 真实 API）

- `net.minecraft.world.item.enchantment.ItemEnchantments`（注意不是 `ItemEnchants`）；组件 `DataComponents.ENCHANTMENTS`（装备）/ `DataComponents.STORED_ENCHANTMENTS`（附魔书）。
- 推荐：`ItemStack#getEnchantmentLevel(Holder<Enchantment>)`（`IItemStackExtension` 默认方法，内部调用物品覆写并触发 `EventHooks.getEnchantmentLevelSpecific`）；`IItemExtension#getEnchantmentLevel` 默认读 `stack.getTagEnchantments()`。
- `EnchantmentHelper.getItemEnchantmentLevel(Holder,ItemStack)` 在 Neo 已 `@Deprecated` 并转发到 `getEnchantmentLevel`；`EnchantmentHelper.getEnchantmentLevel(Holder<Enchantment>, LivingEntity)` 返回该附魔在其 `slots` 匹配的装备槽中的最高等级（`EnchantmentHelper.java:286-298`）。
- `Holder<Enchantment>` 获取：**附魔注册表是数据包动态注册表，不是 BuiltInRegistries**。`DeferredHolder.bind` 只查 `BuiltInRegistries.REGISTRY`（`DeferredHolder.java:118-135`），不能用于附魔。统一走 `ServerLevel#registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(ResourceKey<Enchantment>)`（`Registry#getHolderOrThrow(ResourceKey)` 已查证）；`ResourceKey` 常量用 `ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.fromNamespaceAndPath(MODID, id))`。每次事件解析一次即可（map 查找），tick 循环每 tick 解析一次复用。
- 设计约定：胸甲类读 `player.getItemBySlot(EquipmentSlot.CHEST)`；剑豪/秘术师/链术师/守护者读**实际触发物品**（事件里的武器栈、`AbstractArrow#getWeaponItem()`、`LivingShieldBlockEvent` 时 `blocker.getUseItem()`），不要仅凭「玩家当前主手」推断（射箭后可能已切物品）。

### 4.5 自定义伤害类型（数据驱动，1.21.1）

`DamageType` record：`(String msgId, DamageScaling scaling, float exhaustion, DamageEffects effects, DeathMessageType deathMessageType)`，`DIRECT_CODEC` 见 `DamageType.java`；`message_id`、`scaling`、`exhaustion` 必填，`effects`、`death_message_type` 可选。`DamageScaling` 序列化名：`never`、`when_caused_by_living_non_player`、`always`。路径 `data/<ns>/damage_type/<name>.json`（原版 `data/minecraft/damage_type/arrow.json` 等确认）。

| 类型 id | 用于 | JSON |
|---|---|---|
| `tactical_archetypes:secondary_slash` | 剑豪二段 | `{"exhaustion": 0.0, "message_id": "tactical_archetypes.secondary_slash", "scaling": "never"}` |
| `tactical_archetypes:phalanx_burst` | 阵法爆发 | 同上，`message_id: tactical_archetypes.phalanx_burst` |
| `tactical_archetypes:reaper_splash` | 收割者溅射 | 同上，`message_id: tactical_archetypes.reaper_splash` |
| `tactical_archetypes:chain_bounce` | 链术师弹跳 | 同上，`message_id: tactical_archetypes.chain_bounce` |

标签（`data/minecraft/tags/damage_type/<tag>.json`，对原版已有标签加 `"replace": false`）：4 个类型全部加入
`bypasses_armor`、`bypasses_cooldown`、`bypasses_enchantments`、`bypasses_resistance`、`bypasses_shield`、`no_knockback`。
- **`bypasses_cooldown` 必须**：`LivingEntity.hurt` 在 `invulnerableTime > 10 && !source.is(BYPASSES_COOLDOWN)` 时，若本次伤害 ≤ `lastHurt` 直接 `return false`（`LivingEntity.java:1162-1168`）；主命中后立刻追加的二段否则会被无敌帧吃掉。该标签常量存在（`DamageTypeTags.java`）但原版未提供同名 JSON（client-extra 无此文件），我们自己创建 `data/minecraft/tags/damage_type/bypasses_cooldown.json` 即可。
- `bypasses_armor` 同时跳过 `hurtArmor`（不额外掉耐久）与护甲减伤（`LivingEntity.java:1685-1695`）；`bypasses_resistance` / `bypasses_enchantments` 跳过抗性提升与保护类附魔（`getDamageAfterMagicAbsorb`，`LivingEntity.java:1696-1737`；`bypasses_effects` 会连同两者一起跳过，二选一，这里用两个细粒度标签）；`bypasses_shield` 让二次伤害不被盾挡（`isDamageSourceBlocked`，`LivingEntity.java:1331-1348`）；`no_knockback` 避免溅射把目标打散影响后续弹跳。
- **不加** `bypasses_invulnerability`（创造/旁观仍无效）、**不加** `is_player_attack`（否则会被误当近战命中）。
- 造成伤害：`target.hurt(level.damageSources().source(TaDamageTypes.XXX, player), amount)`（`DamageSources#source(ResourceKey<DamageType>, @Nullable Entity)` 已查证；直接/造成实体均为玩家，击杀归属玩家、会激怒）；死亡消息键 `death.attack.tactical_archetypes.<name>` 写进两份 lang。吸收盾仍会先吃伤害（`actuallyHurt` 里 Absorption 在 Pre 之后扣），这是原版机制，不另绕过。

---

## 5. 配置规范（NeoForge `ModConfigSpec`，COMMON）

- 注册：`@Mod` 构造器注入 `(IEventBus modBus, ModContainer container)`；`container.registerConfig(ModConfig.Type.COMMON, TaConfig.SPEC, "tactical_archetypes-common.toml")`（`ModContainer#registerConfig(Type, IConfigSpec, String)` 已用 javap 验证）。`TaConfig.SPEC = new ModConfigSpec.Builder()...build()`。`define`/`defineInRange(String,double,min,max)`/`defineInRange(String,int,min,max)`/`defineEnum(String, V)`/`comment`/`push`/`pop` 均已在 `ModConfigSpec.java` 查证；取值 `BooleanValue#get()`、`IntValue#get()`、`DoubleValue#get()`、`EnumValue#get()`。
- 所有效果读取处先判 `TaConfig.MASTER_ENABLED.get()` 与对应 `*.enabled.get()`；关闭后附魔定义仍在、附魔书仍在、只是无效果（并清理已生效的临时状态：武者攻速修饰符、解放者状态冻结/清空、守护者不再新给盾）。
- 默认值 = 任务书 v1.5 数值（首轮试玩起点，改动必须写 changelog）。

| 配置键（点号=push 层级） | 类型/范围 | 默认 | 说明 |
|---|---|---|---|
| `enabled` | bool | true | 总开关 |
| `musha.enabled` … `guardian.enabled`（9 个） | bool | true | 逐附魔关闭 |
| `allies.policy` | enum `SMART, ALL_PLAYERS, TEAM_ONLY, PETS_ONLY` | SMART | 4.2 策略 |
| `allies.healPets` | bool | true | 是否把自有所属宠物算作友方 |
| `allies.radius` | double 0.5..32 | 8.0 | 咒愈师/守护者共用的 `allyRadius`（§6 两者半径均为 8） |
| `musha.attackSpeedCoefficient` | double 0..2 | 0.80 | 残血攻速系数 |
| `musha.attackSpeedCap` | double 0..1 | 0.40 | 攻速加成上限（比例） |
| `musha.healRatio` | double 0..1 | 0.08 | 实际伤害回血比例 |
| `musha.healCap` | double 0..100 | 4.0 | 单次回血上限 HP |
| `musha.externalHealingMultiplier` | double 0..1 | 0.0 | 外部治疗倍率；食物回血无放宽项 |
| `liberator.bonusPerStack` | double 0..1 | 0.10 | 每层增伤比例 |
| `liberator.maxStacks` | int 1..200 | 20 | 最大层数 |
| `liberator.secondsPerStack` | double 0.05..60 | 1.0 | 每层所需秒数 |
| `liberator.liberationSeconds` | double 0.5..120 | 10.0 | 解放持续秒数 |
| `mystic.secondsPerStack` | double 0.05..60 | **1.0** | 见 §12 冲突说明：按 §5/§8/§12 取 1 秒（20 tick）；§6 写 2 需 owner 确认 |
| `mystic.maxStacks` | int 1..10 | 3 | 最大层数 |
| `mystic.extraArrowDamageRatio` | double 0..2 | 0.50 | 副箭伤害比例 |
| `mystic.extraArrowSpreadDegrees` | double 0..15 | 2.5 | 副箭小散布半角（新增可调项） |
| `phalanx.sneakDamageReduction` | double 0..0.95 | 0.40 | 潜行减伤比例（倍率=1-该值=0.60） |
| `phalanx.burstDamage` | double 0..100 | 4.0 | 爆发固定伤害 HP |
| `phalanx.burstRadius` | double 0..16 | 3.5 | 爆发半径 |
| `phalanx.burstCooldownSeconds` | double 0..120 | 3.0 | 冷却 |
| `swordmaster.secondStrikeRatio` | double 0..1 | 0.50 | 二段比例 |
| `reaper.splashRadius` | double 0..16 | 2.5 | 溅射半径 |
| `reaper.splashRatio` | double 0..1 | 0.50 | 溅射比例 |
| `reaper.healPerEnemy` | double 0..20 | 1.0 | 每个受伤敌人回血 HP |
| `reaper.maxTargetsHealed` | int 1..16 | 3 | 每次挥击回血计入的敌人上限（含主目标） |
| `reaper.externalHealingMultiplier` | double 0..1 | 0.0 | 外部治疗倍率；食物无放宽项 |
| `chain.maxBounces` | int 0..10 | 2 | 额外弹跳次数 |
| `chain.searchRadius` | double 0.5..16 | 4.0 | 每跳搜索半径 |
| `chain.hopRatio` | double 0..1 | 0.85 | 每跳相对前一跳实际伤害 |
| `chain.slowTicks` | int 0..200 | 10 | 缓慢 I 时长 tick |
| `chain.cooldownSeconds` | double 0..60 | 0.5 | 每玩家内部冷却 |
| `incantation.healRatio` | double 0..1 | 0.15 | 治疗比例 |
| `incantation.healCap` | double 0..100 | 4.0 | 单次治疗上限 HP |
| `incantation.cooldownSeconds` | double 0..60 | 0.3 | 冷却 |
| `guardian.absorption` | double 0..40 | 4.0 | 吸收盾 HP |
| `guardian.durationSeconds` | double 0.5..120 | 6.0 | 持续秒数 |
| `guardian.cooldownSeconds` | double 0..300 | 10.0 | 冷却 |

说明：`Cooldown` 用 `ceil(seconds*20)` 或 `round` 统一为 `secondsToTicks`；`modify` 类操作在运行时对配置值做 `clamp`（例如 `maxStacks` 调小后旧存档层数截断）。common 配置在客户端也会加载，tooltip 里展示的数值用配置读取（首次加载前已就绪；如需热改后刷新，重启或 NeoForge 对 COMMON 的 reload 行为实测后再写）。

---

## 6. 玩家状态与持久化

### 6.1 方案：AttachmentType（Codec）

已查证 `net.neoforged.neoforge.attachment.AttachmentType`：类级 javadoc 明确「Serializable entity attachments are not copied on death by default (but they are copied when returning from the end)」；`Builder.serialize(Codec<T>)` 用 `NbtOps` 读写；`AttachmentType.builder(Supplier<T>).serialize(CODEC).build()`；注册表 `NeoForgeRegistries.ATTACHMENT_TYPES`（`NeoForgeRegistries.Keys.ATTACHMENT_TYPES`）。不调用 `copyOnDeath()`。

- 注册：`DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, MODID)`；`PLAYER_STATE = ATTACHMENTS.register("player_state", () -> AttachmentType.builder(PlayerArchetypeState::new).serialize(PlayerArchetypeState.CODEC).build())`；在 `@Mod` 构造器 `ATTACHMENTS.register(modBus)`。
- 读取：`PlayerArchetypeState s = player.getData(TaAttachments.PLAYER_STATE.get())`（`AttachmentHolder#getData/ setData` 为 public；`Player` 经 `Entity` 实现 `IAttachmentHolder`）。只在服务端读写（无同步需求；不设置 `.sync`）。
- 存档语义：登出/重进 = 实体 NBT 存取，保留；下界/末地传送 = 同一 `ServerPlayer` 实例，保留；死亡重生 = 默认不复制 → 全新默认状态（清空冷却、层数、解放状态、禁疗窗口）；末地返回存活克隆 = 默认复制 → 保留。为显式与稳妥，另注册 `PlayerEvent.Clone`：若 `event.isWasDeath()` 则对新玩家 `setData(PLAYER_STATE, new PlayerArchetypeState())`，否则保留复制结果。
- 备选（不采用）：`player.getPersistentData()`（`Entity#getPersistentData()` 存在）也能存 CompoundTag，但需手写 tag 名、无类型/编解码约束；Attachment 更干净。

### 6.2 字段（全部 int / double，Codec 用 optionalFieldOf 给默认值以兼容旧档）

| 字段 | 默认 | 递减/增长时机 | 说明 |
|---|---|---|---|
| `liberatorStacks` | 0 | `PlayerTickEvent.Post` | 当前蓄力层数 0..maxStacks |
| `liberatorChargeTicks` | 0 | 同上 | 距下一层的累计 tick（只在未处于解放时增长） |
| `liberatorRemainingTicks` | 0 | 同上每 tick -1（>0 时） | 「解放」剩余 tick |
| `liberatorBonus` | 0.0 | 触发时锁定 | 本次解放的增伤比例（消耗层数 × bonusPerStack，触发时按当时配置锁定） |
| `phalanxCooldownTicks` | 0 | 每 tick -1 | 阵法爆发冷却 |
| `chainCooldownTicks` | 0 | 每 tick -1 | 链术师内部冷却 |
| `incantationCooldownTicks` | 0 | 每 tick -1 | 咒愈师冷却 |
| `guardianCooldownTicks` | 0 | 每 tick -1 | 守护者冷却 |
| `foodRegenTicksRemaining` | 0 | 每 tick -1 | 最近一次食用含再生效果食物所授予的再生窗口（供禁疗分类器用） |

- 秘术师层数/计时**不持久化**：它完全由 `player.isUsingItem()` 与 `player.getTicksUsingItem()` 推导（见 E03），登出/切物品即松开弓、天然清零；不存在跨会话保留的拉弓状态。冷却与解放者状态持久化。所有倒计时按「在线 tick」递减，离线冻结 → 重登不重置/不偷跑。
- 状态清理：死亡经 Clone 清空；登出不主动清（存档保留）；`/reload` 不影响；附魔被卸下/关闭时由各自 tick 对账清理（§8）。

### 6.3 服务端内存状态（不持久化）

- `DamageLedger`：`IdentityHashMap<LivingEntity, ArrayDeque<Float>>`，Pre push 生命、Post pop 计算实际伤害；嵌套伤害（同实体如剑豪二段）靠栈保持配对。`ServerStoppingEvent` 清空。
- `GuardianShieldManager`：`IdentityHashMap<LivingEntity, ShieldRecord{ServerLevel level, long expiresAtGameTime, double grantedAmount}>`，仅服务端主线程访问；`ServerTickEvent.Post` 只遍历活跃记录（上限 = 当前受盾者数，≤ 在线玩家人数 + 宠物数），到点或失效清理。注销/死亡/跨维度/实体移除时清理（§8 E09）。
- `InternalHealing`：`ThreadLocal<Integer>` 重入深度，`try/finally` 配对；服务端主线程使用。

---

## 7. 公共子系统（已查证的语义）

### 7.1 实际伤害台账 `DamageLedger`

- 监听 `LivingDamageEvent.Pre`（`net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Pre`，可改 `getNewDamage()/setNewDamage(float)`，字段来自 `DamageContainer`）：push `entity.getHealth()`。该事件在护甲/魔抗/附魔保护之后、吸收盾之前触发（`Player.actuallyHurt`/`LivingEntity.actuallyHurt`：`setReduction ARMOR` → `getDamageAfterMagicAbsorb` → `onLivingDamagePre` → `setReduction ABSORPTION` → `setHealth` → `onLivingDamagePost`）。
- 监听 `LivingDamageEvent.Post`（只读 `getNewDamage()`、`getSource()`、`getOriginalDamage()`、`getBlockedDamage()`）：pop `h0`，`actual = max(0f, min(h0, event.getNewDamage()))`。理由：`Post.getNewDamage()` 是 `DamageContainer.getNewDamage()` 在减去 `Reduction.ABSORPTION` 之后的值（被盾吃掉的部分已排除），但 `setHealth` 把生命 clamp 到 [0, max]（`LivingEntity.java:1105-1107`），过量伤害仍留在 newDamage 里，用 `h0` 截断即得真正扣除的生命。`Post` 在 `actuallyHurt` 末尾无条件触发（即使 newDamage==0）；`hurt` 因无敌帧/免疫提前返回时 Pre/Post 都不触发。
- `Post` 交给 `MeleeHitDispatcher`（同一 LOWEST 监听器里按固定顺序调用）仅当：`source.is(DamageTypes.PLAYER_ATTACK)` 且 `source.getDirectEntity() == source.getEntity()` 且它是 `ServerPlayer` 且 `actual > 0`。`thorns`（`DamageTypes.THORNS`）、箭（`ARROW`）、魔法、我们自己的 4 个自定义类型都不满足；原版横扫之刃的溅射也是 `playerAttack` 且直接实体为玩家，按「近战命中」计入（见 §12 决策）。
- 嵌套安全：我们的二段/溅射在 `Post` 回调内调用 `target.hurt(...)` 会同步触发新的 Pre/Post 与 `MeleeHitDispatcher`；新伤害类型非 `player_attack` → 分发器忽略，不会递归触发任何 on-hit 附魔。

### 7.2 命中判定 `CombatFilters`

- `isDirectMelee(DamageSource src, Player p)`：`src.is(DamageTypes.PLAYER_ATTACK) && src.getDirectEntity() == p && src.getEntity() == p`（`DamageTypes.PLAYER_ATTACK` 已查证）。
- `isArrowHit(DamageSource src)`：`src.getDirectEntity() instanceof AbstractArrow arrow && src.is(DamageTypes.ARROW)`；射手 `arrow.getOwner() instanceof ServerPlayer`。
- 二段/法术一律 `TaDamageTypes.isSecondary(src)` 先行排除（双保险）。

### 7.3 内部治疗通道 `InternalHealing`

`InternalHealing.run(() -> player.heal(amount))`；`ExternalHealingGuard` 首行 `if (InternalHealing.isActive()) return;`。武者/收割者的攻击回血只能走这里；不允许直接 `setHealth`（那样虽绕过事件但会绕过其他模组的治疗监听，且不可测）。

### 7.4 禁疗 `ExternalHealingGuard`（武者/收割者）

- 查证：`LivingEntity.heal(float)` 先 `EventHooks.onLivingHeal(this, amount)`（= 可取消的 `LivingHealEvent`，可 `setAmount`），随后 `if (<=0) return; setHealth(health+amount)`（`LivingEntity.java:1092-1099`）。原版所有回血最终都进 `heal()`：食物赋予的瞬间治疗/再生走 `MobEffect`→`heal`；再生效果 `RegenerationMobEffect.applyEffectTick` 每 50>>amp tick `heal(1.0F)`；瞬间治疗 `HealOrHarmMobEffect` `heal(4<<amp)`；饱食度自然恢复 `FoodData.tick` 饱和再生 `heal(min(saturation,6)/6)` 每 10 tick、慢速再生 `heal(1.0F)` 每 80 tick（`FoodData.java:44-65`）。1.21.1 的 `FoodProperties` 没有直接回血字段（只有 nutrition/saturation/canAlwaysEat/eatSeconds/usingConvertsTo/effects），所以**取消 `LivingHealEvent` 默认（倍率 0）就覆盖全部原版食物/自然恢复/药水路径**。
- 判定「禁疗玩家」：`ServerPlayer` 且存活、当前胸甲在 `TaConfig.enabled()` 且 `musha.enabled`/`reaper.enabled` 打开时带有对应附魔（互斥保证至多一个）；倍率取对应附魔的 `externalHealingMultiplier`。
- 拦截规则（`event.setAmount(0); event.cancel();`）：
  1. `InternalHealing.isActive()` → 放行（不缩放）。
  2. 分类为 `NATURAL_REGEN` 或 `FOOD` → **恒为 0**（不看倍率）。
  3. 分类为 `EXTERNAL` → `a = a * multiplier`；`<=0` 取消，否则 `setAmount(a)`。
- `HealSourceClassifier`（纯函数 `classify(frames, eatingFood, foodRegenWindowActive, internal)`，可单测）：用 `StackWalker` 取调用栈方法签名。`net.minecraft.world.food.FoodData.tick` → NATURAL_REGEN；`net.minecraft.world.effect.RegenerationMobEffect.applyEffectTick` → 若 `foodRegenTicksRemaining > 0` 则 FOOD，否则 EXTERNAL；`HealOrHarmMobEffect.applyInstantenousEffect/applyEffectTick` → 若 `player.isUsingItem() && player.getUseItem().getFoodProperties(player) != null` 则 FOOD，否则 EXTERNAL；栈中出现 `LivingEntity.eat` / `Player.eat` / `Item.finishUsingItem` → FOOD；其余 → EXTERNAL。
- 食物再生窗口：`Player.eat(Level, ItemStack, FoodProperties)`（`Player.java:2108`）先 `foodData.eat` 再 `super.eat`（`LivingEntity.eat` 在 `addEatEffect` 里 `addEffect` 各 PossibleEffect，`LivingEntity.java:3466-3490`）；`LivingEntity.completeUsingItem` 在 `finishUsingItem` 之后才 `stopUsingItem`，所以进食瞬间 `isUsingItem()` 仍为真、`getUseItem()` 仍是该食物。监听 `LivingEntityUseItemEvent.Finish`（`EventHooks.onItemUseFinish` 在 `finishUsingItem` 之后触发）：取 `event.getItem().getFoodProperties(player)`，遍历 `effects()`（`FoodProperties.PossibleEffect(effectSupplier(), probability())`），对 `effectSupplier().get().getEffect().is(MobEffects.REGENERATION)` 的项把 `foodRegenTicksRemaining = max(旧值, 该实例 getDuration())`。每 tick 递减。金苹果/附魔金苹果/谜之炖菜的再生、模组食物的再生都由此识破；金苹果的吸收效果不是治疗，照常生效。
- 风险与兜底：`StackWalker` 对可能被 JIT 内联的小方法是否保留帧需实机验证（用倍率 0.5 测试：金苹果再生应 0、治疗药水应 50%）。若不可靠：把 `REGEN_EFFECT` 一律归 FOOD（宁可连再生药水一起挡，也绝不放行食物再生）；自然恢复帧若也丢失，则对 `FoodData` 的 `heal` 调用改用 Mixin `@Redirect`（v1.1，需要 `mixins.json`，默认不做）。倍率 0.0（默认）下规则 2/3 全部取消，正确性与分类器无关。
- 明确不拦：伤害吸收（`setAbsorptionAmount`/吸收效果，不是治疗）、`setHealth` 直改（图腾的 `setHealth(1.0F)`、其他模组直改血量——任务书 §2.2 已列为已知限制）、生命上限提升效果（`Attributes.MAX_HEALTH` 改变不改变当前生命）。

### 7.5 友方判定 `AllyResolver`（4.2）

- `enum AllyPolicy { SMART, ALL_PLAYERS, TEAM_ONLY, PETS_ONLY }`。
- 玩家：`SMART` → 其他玩家 `other.getTeam() == null` 算友方；否则仅当 `caster.getTeam() != null && other.getTeam() == caster.getTeam()`（`Entity#getTeam()` 返回 `PlayerTeam`，`Entity.java:2329`）；`ALL_PLAYERS` → 全部其他玩家；`TEAM_ONLY` → 仅同队（caster 无队则无）；`PETS_ONLY` → 无玩家友方。**自己永不由玩家规则返回**；咒愈师调用方显式排除自己；守护者显式把自己加入。
- 宠物/伙伴：`allies.healPets` 为真时，`entity instanceof OwnableEntity ownable && caster.getUUID().equals(ownable.getOwnerUUID())` 且（`entity instanceof TamableAnimal t && t.isTame()` 或 `entity instanceof AbstractHorse` 且 owner UUID 非空）。`TamableAnimal` 包名 `net.minecraft.world.entity.TamableAnimal`，实现 `OwnableEntity`（`isTame()`、`getOwnerUUID()`、`getOwner()`）；`AbstractHorse` 也实现 `OwnableEntity`（`getOwnerUUID()`，驯服时 `setOwnerUUID`）。模组伙伴走通用 `OwnableEntity`；不走通用接口的车万女仆等由 `#tactical_archetypes:allies` 实体类型标签兜底（标签命中的实体始终算伙伴，不受 `allies.healPets` 影响；`PETS_ONLY` 下只保留宠物/伙伴）。v1.0 不写任何反射/硬依赖软兼容类。
- 有效目标：`isAlive() && !isDeadOrDying() && !isSpectator() && !isInvulnerable()`；玩家额外排除创造（`!isCreative()`）。标签/宠物规则对所有人（含队友）按「主人 UUID == 施法者」判定，**不含队友的宠物**（按 4.2.2 字面）；整合包可用 allies 标签补。
- 纯逻辑抽成 `AllyRules`（入参为 `AllyFacts{uuid, teamKey, policy, healPets}` 之类的小 record）做 JUnit。

### 7.6 敌人判定 `TargetFilters.isEnemy(caster, candidate)`

`candidate instanceof LivingEntity le && le.isAlive() && !le.isDeadOrDying() && !(le instanceof Player) && le != caster && le instanceof Enemy && !(le instanceof Villager)` 且不属于己方（不会命中：已驯服宠物、allies 标签实体）。`Enemy` 是 `net.minecraft.world.entity.monster.Enemy`（原版敌对标记：僵尸/骷髅/苦力怕/蜘蛛等）。中立生物、村民、铁傀儡、玩家、宠物都不算。未实现 `Enemy` 的模组敌对生物不在首版范围（记录限制；v1.1 可加可选 `#tactical_archetypes:enemies` 标签）。

### 7.7 粒子与音效工具 `Fx`

- 粒子：`ServerLevel#sendParticles(T type, double x, double y, double z, int count, double dx, double dy, double dz, double speed)` 或定向重载 `(ServerPlayer player, T type, boolean longDistance, double x, y, z, int count, double dx, dy, dz, double speed)`（`ServerLevel.java:1240-1270` 已查证）。`DustParticleOptions(Vector3f rgb, float scale)` 配合 `ParticleTypes.DUST` 做暗红/青蓝/金红/蓝/绿色粒子；原版 SimpleParticleType 可用：`HEART, ENCHANT, CRIT, ELECTRIC_SPARK, FLAME, SOUL_FIRE_FLAME, LAVA, END_ROD, GLOW, SWEEP_ATTACK, TOTEM_OF_UNDYING, CLOUD, SMOKE` 等（`ParticleTypes.java` 已查证）。连线：两点间插值 N 点放 DUST/ENCHANT 粒子。
- 音效：`level.playSound(@Nullable Player except, double x, double y, double z, SoundEvent sound, SoundSource source, float volume, float pitch)`（`Level.java:452-458`，`except` 传 null 或施法者）。只引用 `SoundEvents` 常量，已确认存在：`ARROW_SHOOT, SHIELD_BLOCK, ANVIL_LAND, BEACON_ACTIVATE, TOTEM_USE, PLAYER_ATTACK_CRIT, PLAYER_ATTACK_STRONG, PLAYER_ATTACK_SWEEP, EXPERIENCE_ORB_PICKUP, ENCHANTMENT_TABLE_USE, RESPAWN_ANCHOR_CHARGE, AMETHYST_BLOCK_CHIME, EVOKER_CAST_SPELL, CONDUIT_ACTIVATE, WARDEN_SONIC_BOOM, BLAZE_HURT, FIREWORK_ROCKET_TWINKLE, LIGHTNING_BOLT_IMPACT, LIGHTNING_BOLT_THUNDER, GLASS_BREAK`；`TRIDENT_THUNDER`、`TRIDENT_THROW` 是 `Holder<SoundEvent>`，用 `.value()`。不使用任何自定义音效/贴图文件。

---

## 8. 九个附魔的服务端实现

通用：以下 handler 都在服务端主线程、先判 `TaConfig` 开关；`actual` 均来自 §7.1 台账；`MeleeHitDispatcher` 只对 `actual > 0` 的有效近战命中触发，顺序固定：Liberator（触发）→ Musha → Reaper → Phalanx → Swordmaster → Incantation（同一命中可叠多个跨槽位效果）。

### E01 musha 武者（胸甲）— `MushaHandler`

- 触发：任意 `player_attack` 直接近战命中且 `actual > 0`（不限手持）。
- 回血：`amount = min(healCap, actual * healRatio)`（默认 `min(4, actual*0.08)`，actual=10 → 0.8 HP）。`InternalHealing.run(() -> player.heal(amount))`。过量不转吸收。
- 残血攻速：`PlayerTickEvent.Post` 对每个 `ServerPlayer` 对账。资格 = 总开关 && `musha.enabled` && 存活 && 非旁观 && 胸甲 `getEnchantmentLevel(MUSHA) > 0`。期望加成 `d = min(cap, coefficient * (1 - health/maxHealth))`（比例，clamp 0..cap）。`AttributeInstance inst = player.getAttribute(Attributes.ATTACK_SPEED)`；仅当 `|d - lastApplied| > 1e-4` 时 `inst.removeModifier(id)` 再 `addTransientModifier(new AttributeModifier(id, d, AttributeModifier.Operation.ADD_MULTIPLIED_BASE))`；从有到无/数值为 0 时只 remove。`id = ResourceLocation.fromNamespaceAndPath(MODID, "musha_attack_speed")`。`AttributeModifier(ResourceLocation, double, Operation)` 为 record；`AttributeInstance#addTransientModifier/removeModifier(ResourceLocation)/getModifier(ResourceLocation)` 已查证。不改基础值、不写永久修饰符。半血：d = min(0.4, 0.8*0.5)=0.4 → 玩家基础攻速 4.0 额外 +1.6 = +40%。
- 清理：不合格时（卸甲/禁用/死亡/进旁观）每 tick 对账自动 remove；`PlayerLoggedOutEvent`、`PlayerChangedDimensionEvent` 额外立即 remove（新实例/重登后对账会按当前状态重新加）；`PlayerEvent.Clone` 新玩家默认无此修饰符。用 `player.getPersistentData()` 不够——修饰符本身是瞬态，靠对账保证不残留。
- 禁疗：见 §7.4（musha 激活即禁疗，倍率读 `musha.externalHealingMultiplier`）。
- 反馈：低于 50% 生命时每 10 tick 在身体周围发暗红 DUST + `ParticleTypes.SMOKE`（表现「残影」）；回血时发 `ParticleTypes.HEART` 少量；无新贴图/音频。

### E02 liberator 解放者（胸甲）— `LiberatorHandler`

- 状态字段见 §6.2。资格同上（胸甲带 LIBERATOR、开关开、存活、非旁观）。资格丢失（卸甲/禁用/死亡）→ 立即清空 stacks/chargeTicks/remaining/bonus（防换甲保存层数；任务书未规定卸甲，作为记录在案的决策）。
- tick（`PlayerTickEvent.Post`）：`remaining > 0` → `remaining--`；减到 0 时 `bonus=0; stacks=0; chargeTicks=0`。否则（未解放）：若 `stacks < maxStacks` 则 `chargeTicks++`，当 `chargeTicks >= ticksPerStack`（`round(secondsPerStack*20)`，至少 1）时 `chargeTicks -= ticksPerStack; stacks++`；达到 maxStacks 后 `chargeTicks=0` 且不再增长。层数 5 / 达到 maxStacks（20）时在身体周围发升级粒子；满层每 20 tick 微光（`ParticleTypes.END_ROD`/金色 DUST，少量）。
- `LivingDamageEvent.Pre`（晚于其他模组的 Pre，LOW 优先级）对满足 `isDirectMelee` 的伤害：若资格成立且 `remaining > 0` → `setNewDamage(getNewDamage() * (1 + bonus))`。即增伤作用于护甲/保护后的伤害，最终 HP 损失正好是原来的 `(1+bonus)` 倍；**触发的那一击不加成**（此时 remaining 仍为 0）。不接触触发后的自定义二段（非 playerAttack）。
- `Post`（经分发器）：有效命中 `actual > 0` 且资格成立：
  - `remaining == 0 && stacks > 0` → 触发「解放」：`bonus = min(stacks, maxStacks) * bonusPerStack`（默认 20×0.10=+200%）；`remaining = round(liberationSeconds*20)`（600）；`stacks=0; chargeTicks=0`；爆发粒子（`FLAME`+`ELECTRIC_SPARK`+金红 DUST 环）+ 音效（`SoundEvents.BEACON_ACTIVATE` 音量 0.8 音高 1.0 叠加 `SoundEvents.ANVIL_LAND` 低音量）。
  - `remaining == 0 && stacks == 0` → 无触发，仅 `chargeTicks = 0`（「距离上一次造成伤害的近战命中」重新计时）。
  - `remaining > 0` → 不叠层不重置计时（tick 已在倒计时）。
- 行为验证：静止 20 秒（= 20 层）后第一击触发（第一击本身不加成），随后 10 秒内每次近战命中 ×3.0；10 秒内不涨层；结束后从 0 层重新计。移动/受伤/用物品不影响。登出保留剩余 tick/层数（Attachment 存档；倒计时只在线递减）。
- 反馈：解放期间每 5 tick 沿身体轮廓发金红 DUST 环（`ParticleTypes.DUST` 颜色金/暗红交替 + `FLAME` 少量），持续 10 秒。

### E03 mystic 秘术师（弓）— `MysticHandler`

- 槽位：仅 `BowItem`；弩无效（`CrossbowItem` 不是 `BowItem` 子类，二者都继承 `ProjectileWeaponItem`/`RangedWeaponItem`；用 `stack.getItem() instanceof BowItem` 判定）。
- 叠层（不落盘，按 `getTicksUsingItem()` 实时推导）：`PlayerTickEvent.Post`，若玩家 `isUsingItem()` 且 `getUseItem().getItem() instanceof BowItem` 且该弓 `getEnchantmentLevel(MYSTIC) > 0` 且开关开：`ticks = player.getTicksUsingItem()`（= useDuration - remaining，从开始拉弓起算；满蓄力后继续按住仍增长，已查证 `LivingEntity.getTicksUsingItem`）；`stacks = min(maxStacks, ticks / ticksPerStack)`（整数除；默认 20 tick/层）。stacks 改变时更新动作栏与粒子：`ServerPlayer#displayClientMessage(Component, true)`（`Player.java:1478`）；文本键 `actionbar.tactical_archetypes.mystic.charge` 带参数 `●●○`（实心 = 当前层，空心 = 剩余至 maxStacks）；头顶发青蓝 DUST/`ENCHANT` 符文粒子（每 5 tick 少量）。非拉弓状态 → 无需动作；不拉弓不长层。
- 释放：监听 `ArrowLooseEvent`（`net.neoforged.neoforge.event.entity.player.ArrowLooseEvent`，可取消；`getEntity()` 为 Player、`getBow()`、`getCharge()`、`hasAmmo()`）。**EventPriority.LOWEST**（最后执行，先看 `event.isCanceled()`）。仅当：服务端、`event.getEntity() instanceof ServerPlayer`、`event.getBow().getItem() instanceof BowItem`、弓上有 MYSTIC 且启用、`stacks > 0`、`event.hasAmmo()`、且 `BowItem.getPowerForTime(event.getCharge()) >= 0.1F`（与 `BowItem.releaseUsing` 实际开火门限一致，避免轻点不发主箭却出副箭）。已查证 `BowItem.releaseUsing` 先 `EventHooks.onArrowLoose(...)`、`i<0` 取消则 return，再 `shoot(...)`（`BowItem.java:26-52`）；`ArrowLooseEvent#getCharge` 为拉弦 tick。弩也会触发该事件（`CrossbowItem.performShooting` 里 charge=1、`EventHooks.onArrowLoose`，`CrossbowItem.java:180-187`），但 `instanceof BowItem` 直接排除。
- 副箭生成（不调用 `shoot`/`draw`/`useAmmo`，因此不消耗箭矢、不过无限/多重射击等弹药附魔管线）：在事件回调里直接 `serverLevel.addFreshEntity(arrow)` `stacks` 次。每支：
  - `ItemStack projectile = player.getProjectile(bow)` 的 `copyWithCount(1)` 仅作 `pickupItemStack`（不 shrink 玩家背包）。
  - `AbstractArrow extra = (AbstractArrow) ((ArrowItem) projectile.getItem()).createArrow(serverLevel, projectile, player, null)`（或对非 ArrowItem 弹药物品回退 `new Arrow(...)`；`AbstractArrow` 构造函数的 `weapon` 参数传 **null**，`firedFromWeapon = null`，不继承主箭的 Power/Flame/Punch/Piercing/Infinity 等任何弓附魔；`firedFromWeapon` 与 `getWeaponItem()` 已查证 `AbstractArrow.java:73,102,487-489`）。
  - `extra.pickup = AbstractArrow.Pickup.DISALLOWED`（public 字段，`AbstractArrow.java:62`；构造器 `setOwner(player)` 会设成 ALLOWED，所以之后覆写）。
  - 伤害：`float mainBase = EnchantmentHelper.modifyDamage(serverLevel, bow, player, serverLevel.damageSources().playerAttack(player), 2.0F)`（Power 等无条件伤害附魔作用后的主箭基础值；探测上下文用玩家自身，仅用于无目标条件的附魔）；`extra.setBaseDamage(mainBase * extraArrowDamageRatio)`（默认 2.0→1.0）。不设暴击（`setCritArrow(false)` 默认）。
  - 方向速度：`float f = BowItem.getPowerForTime(event.getCharge())`；`extra.shootFromRotation(player, player.getXRot(), player.getYRot() + yawJitter, 0.0F, f * 3.0F, 1.0F)`，`yawJitter`/俯仰小抖动取 ±`extraArrowSpreadDegrees`（默认 2.5°，随机）；位置由构造器置于眼高（同主箭）。先副箭后主箭（回调先于原版 shoot）。`markTaExtra(extra)`：`extra.getPersistentData().putBoolean("ta_mystic_extra", true)` 仅调试。
  - 主箭仍由原版 `BowItem.shoot` 正常生成、正常消耗 1 支弹药、正常吃无限；副箭不计入该次消耗。副箭击中时走原版箭伤（`getWeaponItem()==null` → 无弓附魔加成）；`LivingIncomingDamageEvent` 不介入。
- 清零：射出后（无论 stacks 是否 0，只要事件被处理且弓为 MYSTIC 弓）无需持久化状态；下一次询问 `getTicksUsingItem()` 自然从 0 起。切物品/中断：`isUsingItem()` 变 false → 推导层数立即为 0，动作栏无需清除（可发一条空动作栏覆盖，可选）。不继承旧层。轻点未达 0.1 门限：不发副箭，tick 自然归零。
- 反馈：齐射时 `SoundEvents.ARROW_SHOOT` 音高 1.4 叠 `SoundEvents.ENCHANTMENT_TABLE_USE` 音量 0.4，前方扇形青蓝 DUST 粒子；拉弓叠层时头顶符文粒子 + 动作栏。

### E04 phalanx 阵法术师（胸甲）— `PhalanxHandler`

- 常驻潜行减伤：`LivingDamageEvent.Pre`（LOW 优先级）若 `entity instanceof ServerPlayer p`、资格成立（胸甲带 PHALANX、启用）且 `p.isShiftKeyDown()`（`Entity.java:2247`）→ `setNewDamage(getNewDamage() * (1 - sneakDamageReduction))`（默认 ×0.60）。放在 Pre（护甲/保护之后、吸收之前）使最终 HP 损失正好是平时同一次伤害的 60%（「潜行受伤 −40%」可测）。`isShiftKeyDown` 是服务端同步的潜行键状态，不用 `isCrouching`（游泳等姿态不等价）。
- 出阵爆发：分发器中 `actual>0` 的有效近战命中且命中时 p 仍 `isShiftKeyDown()`、资格成立、`phalanxCooldownTicks == 0`：
  - 置 `phalanxCooldownTicks = round(burstCooldownSeconds*20)`（60）。
  - 中心 = 被命中实体位置（`victim.position()` 或 bounding box 中心，取 `victim.getBoundingBox().getCenter()` 统一；半径按候选 `candidate.distanceToSqr(center)` 的实体位置/包围盒中心判定，`<= radius^2`）。
  - 候选：`serverLevel.getEntitiesOfClass(LivingEntity.class, victim.getBoundingBox().inflate(burstRadius), e -> TargetFilters.isEnemy(p, e))`，排除受害实体自身无需（它已是非玩家敌对生物？主目标也是 Enemy，但「范围内的敌方生物」是否含主目标？爆发以命中点为中心理应也会再次波及主目标；主目标是敌人，文本未排除主目标（收割者明确写「其他」）；因此**包含主目标**会再受 4 HP 法术伤害。为免歧义：把主目标也计入范围伤害（它就是 0 距离的敌方生物）。给每个候选 `candidate.hurt(level.damageSources().source(TaDamageTypes.PHALANX_BURST, p), (float) burstDamage)`。伤害类型 bypass 护甲/保护/抗性/冷却/盾/击退 → 实际 4 HP（除非吸收盾）。
  - 反馈：爆发点地面蓝色 DUST 冲击环（半径展开的 DUST + `ParticleTypes.ENCHANT`/`CLOUD` 少量）+ 音效 `SoundEvents.AMETHYST_BLOCK_CHIME`（音量 1.0 音高 0.8）叠 `SoundEvents.EVOKER_CAST_SPELL`（音量 0.6，均为已查证存在常量）。潜行时脚下每 10 tick 蓝色 DUST 符文环（围绕玩家）。
- 冷却持久化：`phalanxCooldownTicks` 每 tick 递减；3 秒内只爆一次。

### E05 swordmaster 剑豪（剑）— `SwordmasterHandler`

- 触发：分发器中有效近战命中且命中那一刻 `p.getMainHandItem().is(ItemTags.SWORDS)`（`ItemTags.SWORDS` 已查证，含 6 种原版剑；模组剑入此标签即支持）。**必须主手剑**；斧/空手/副手物品不触发；远程不触发。
- 效果：主伤害 Post 完成后，若 `victim.isAlive() && !victim.isDeadOrDying()`：`float second = actual * secondStrikeRatio`（默认 0.5×实际伤害）；`victim.hurt(level.damageSources().source(TaDamageTypes.SECONDARY_SLASH, p), second)`。该伤害类型 bypass 护甲/保护/抗性/冷却/盾/击退、不触发 hurtArmor → 实际损失 = `second`（吸收盾仍先吃）。`actual` 已排除首段被吸收/过量部分，所以首段击杀（isAlive false）不出二段、首段被完全吸收（actual=0）不分发。
- 不递归：类型非 `player_attack` → 分发器忽略；`hurt` 不会再触发 on-hit 类附魔（原版火焰附加/击退等由 `Player.attack` 的 `doPostAttackEffects` 驱动，不在 `hurt` 内）；不回复/不叠层/不额外耗耐久。
- 反馈：第二段位置 `victim.level().sendParticles(ParticleTypes.SWEEP_ATTACK, x, y, z, 1, 0, 0, 0, 0)` + `ParticleTypes.CRIT` 若干 + 音效 `SoundEvents.PLAYER_ATTACK_CRIT`（音量 0.6 音高 1.2）。两次伤害跳字由服务端两次 `hurt`/血量同步天然产生（是否能显示两个数字需实机确认）。

### E06 reaper 收割者（胸甲）— `ReaperHandler`

- 触发：分发器中 `actual>0` 的有效近战命中且资格成立（胸甲带 REAPER、启用）。
- 群攻：`center = victim.getBoundingBox().getCenter()`；候选 = `getEntitiesOfClass(LivingEntity.class, victim.getBoundingBox().inflate(splashRadius), e -> e != victim && TargetFilters.isEnemy(p, e))`；每个 `candidate.hurt(level.damageSources().source(TaDamageTypes.REAPER_SPLASH, p), actual * splashRatio)`（默认 50% 实际伤害；bypass 组 → 实际=amount）。主目标不参与溅射（「其他敌方生物」）。溅射目标数不设上限；以 `before=hp; boolean ok=candidate.hurt(...); dealt=before-candidate.getHealth()`（同步读取，兜住吸收/过量）判断是否「受到伤害」。
- 回血：`damagedEnemies = 1（主目标实际>0）+ count(溅射目标 dealt>0)`；`healedCount = min(damagedEnemies, maxTargetsHealed)`（默认 3）；`healAmount = healedCount * healPerEnemy`（默认每敌 1 HP）；`InternalHealing.run(() -> p.heal(healAmount))`。打 1 个回 1；打 3 个回 3；范围内 5 个都受伤仍只回 3 HP。未命中（actual==0）不分发、不回血。
- 禁疗：同武者，倍率读 `reaper.externalHealingMultiplier`。
- 反馈：以主目标为中心在水平面画暗红 DUST 环 + `ParticleTypes.CRIT`/`SWEEP_ATTACK`；回血时按 `healedCount` 发 `ParticleTypes.HEART`（每个 1 颗）；主目标处音效 `SoundEvents.PLAYER_ATTACK_SWEEP`（音量 0.8 音高 0.7）。

### E07 chain 链术师（弓、弩）— `ChainHandler`

- 触发：`Post` 中 `CombatFilters.isArrowHit(src)`，`src.getDirectEntity()` 为 `AbstractArrow arrow`，`arrow.getOwner() instanceof ServerPlayer shooter`，`weapon = arrow.getWeaponItem()` 非空且 `weapon.getEnchantmentLevel(CHAIN) > 0` 且启用；`shooter` 的 `chainCooldownTicks == 0`；`actual > 0`。近战不触发；弓、弩都因 `firedFromWeapon` 在开火时复制了武器栈而统一识别（`ProjectileWeaponItem.createProjectile` 把 `weaponStack` 传给 `ArrowItem.createArrow` → `AbstractArrow` 构造器 `firedFromWeapon = weapon.copy()`，并随箭存档/读档，`AbstractArrow.java:102,108,530,565`）。多重射击的三支弩箭各自携带同一弩副本，冷却只允许第一支命中触发链。
- 冷却：命中时置 `chainCooldownTicks = round(cooldownSeconds*20)`（默认 10 tick）。
- 弹跳：`List<LivingEntity> hit = [victim]; prevActual = actual; from = victim`。循环 `i = 1..maxBounces`（默认 2）：
  - 在 `from` 周围 `searchRadius`（4.0）内找最近的 `LivingEntity`：`TargetFilters.isEnemy(shooter, e)` 且 `!hit.contains(e)`（同一目标同链只受一次）且 `e != shooter`；距离用 `e.distanceToSqr(from)`（`Entity.java:1476`），并列取实体 id 小者以确定性。
  - 无候选 → 停。`float dmg = prevActual * hopRatio`（默认 ×0.85）；`before = t.getHealth(); boolean ok = t.hurt(level.damageSources().source(TaDamageTypes.CHAIN_BOUNCE, shooter), dmg); float dealt = before - t.getHealth()`；`dealt > 0` 才算命中：`hit.add(t)`，`prevActual = dealt`，`from = t`；`t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, slowTicks, 0), shooter)`（缓慢 I 10 tick；`MobEffectInstance(Holder<MobEffect>, int duration, int amplifier)` 已查证；`addEffect(instance, @Nullable Entity source)` 已查证）。若 `dealt <= 0` → 该目标不加入 hit 并停止整条链（不跳过它找下一个，避免不确定；记录为决策）。命中成功才继续下一跳。
  - 数值：主箭按原版正常结算（含其自身护甲减伤，实际伤害记为 a0）；第 1 跳 = 0.85×a0；第 2 跳 = 0.85×第 1 跳实际 = 0.7225×a0（由于 bypass 组，落地即精确比值，除非吸收盾/免疫）。
- 反馈：每跳在上一个目标与下一个目标位置之间画链状电光（插值 DUST 浅蓝紫 + `ParticleTypes.ELECTRIC_SPARK` 若干）；落点 `level.playSound(null, x,y,z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.35F, 1.4F)` 与 `SoundEvents.TRIDENT_THUNDER.value()` 音量 0.25 音高 1.6（小音量雷鸣）。

### E08 incantation 咒愈师（胸甲）— `IncantationHandler`

- 触发：分发器中 `actual>0` 的有效近战命中（不限手持），资格成立（胸甲带 INCANTATION、启用），`incantationCooldownTicks == 0`。
- 选人：中心 = 施法者 `p`（`p.position()` / bounding box 中心）；候选 = `getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(allyRadius), e -> AllyResolver.isHealableAlly(p, e))`：友方规则（§7.5）、**排除 p 自身**、存活/非旁观/非无敌、非创造玩家、`health < maxHealth`（受伤）、**非禁疗目标**（`isFasting(e)` 即带启用中的 musha/reaper 胸甲；直接跳过）、非旁观。在候选中取 `health/maxHealth` 最小者；比例差 `< 1e-6` 视为并列，取 `distanceToSqr(p)` 更小者；再并列取 id 小者。
- 治疗：`amount = min(healCap, actual * healRatio)`（默认 `min(4, actual*0.15)`）；`target.heal(amount)` 作为外部治疗（目标非禁疗，正常生效；目标血量只到上限，有效治疗可能小于 amount）。置 `incantationCooldownTicks = max(1, round(cooldownSeconds*20))`（0.3s→6 tick）。**无候选：不治疗任何人、不回血给自己、不进入冷却**（「不产生任何效果」）。
- 自己永远不在候选（即使加 allies 标签或自己是宠物主人）；单人无宠无队友 → 永远无候选。
- 反馈：从 `victim` 眼部到 `target` 眼部插值 12 点绿色/金色 DUST 连线 + `ParticleTypes.ENCHANT` 少量；`target` 头顶 `ParticleTypes.HEART` 2 颗；音效 `SoundEvents.EXPERIENCE_ORB_PICKUP` 音量 0.6 音高 1.6。

### E09 guardian 守护者（盾牌）— `GuardianHandler` + `GuardianShieldManager`

- 触发：监听 `LivingShieldBlockEvent`（`net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent`；**不存在** Forge 旧名 `ShieldBlockEvent`）。该事件在 `LivingEntity.hurt` 内、`LivingIncomingDamageEvent` 之后、`actuallyHurt` 之前触发；无论是否举盾都会触发，`getBlocked()` 表示是否真的格挡（原版由 `isDamageSourceBlocked` 决定，其他模组可改）。用 **EventPriority.LOWEST** 读最终状态：`!event.isCanceled() && event.getBlocked() && event.getBlockedDamage() > 0`；`blocker instanceof ServerPlayer p`；`ItemStack use = p.getUseItem()` 是盾牌（`use.getItem() instanceof ShieldItem`，即 `Items.SHIELD`）且 `use.getEnchantmentLevel(GUARDIAN) > 0` 且启用；`guardianCooldownTicks == 0`。触发在 `actuallyHurt` 之前，此时伤害尚未扣除但格挡已确认；护盾给到其他人不影响本次伤害流程（自己的吸收盾要等本次伤害之后才存在？注意：事件发生在 `actuallyHurt` 之前，我们此时给 blocker 自己加的吸收盾会参与本次伤害结算、先吃掉本次伤害！）。
  - **重要陷阱**：若在 `LivingShieldBlockEvent` 里立刻给 blocker 自己 `setAbsorptionAmount(4)`，紧随其后的 `actuallyHurt` 会立刻用这 4 点吸收去扣本次伤害（而本次伤害本应被盾完全挡下，newDamage 通常已被 `setBlockedDamage` 减为 0；若部分格挡/穿透，则我们的盾会被误消耗）。因此防护盾的**发放延迟到本次伤害结算之后**：在事件里仅做资格检查并设置冷却/记录待发放（`PendingGrant{p UUID, expiresAtGameTime+1 tick?}` 或直接在同一 tick 的 `ServerTickEvent.Post` 处理），即 `ServerTickEvent.Post` 时（伤害已结算完）再给 blocker 与友方发盾。这样自己/他人的吸收都不会被这次格挡伤害吃掉。冷却在触发确认时立即占用（即使随后死亡也不退）。
  - 简化实现：事件里调用 `GuardianShieldManager.scheduleGrant(p)`，管理器在下一次 `ServerTickEvent.Post` 执行实际发放（1 tick 延迟，玩家不可感知）。
- 发放（`applyShield(ServerPlayer caster, LivingEntity target)`）：
  - 目标集合：`caster` 自己（总是，若有效且非旁观/非死亡；创造模式玩家？守护者包含自己：排除旁观/死亡/无敌，创造玩家 `isInvulnerable()` 为真按无效目标跳过）+ `getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().inflate(allyRadius), e -> e != caster && AllyResolver.isHealableAlly(caster, e))`，但守护者不要求目标受伤（满血也能给盾）：用 `isShieldableAlly` = 友方规则 + 排除自己重复 + 存活/非旁观/非无敌/非创造；**不去除禁疗目标**（禁疗也能吃盾）。
  - 条件：`!target.isDeadOrDying() && target.isAlive() && !target.isSpectator() && !target.isInvulnerable()`；若 `target instanceof Player pl && pl.isCreative()` 跳过。
  - 不叠加/不覆盖更高：若管理器里该目标已有**未过期**记录 → 跳过（同一附魔来源不叠加、不刷新）。若 `target.getAbsorptionAmount() >= absorption`（默认 4）→ 跳过（已有更高或相等的原版吸收，不覆盖）。否则：`AttributeInstance maxAbs = target.getAttribute(Attributes.MAX_ABSORPTION)`；加瞬态修饰符 `AttributeModifier(id, +absorption, ADD_VALUE)`（id `tactical_archetypes:guardian_shield`）；`prior = target.getAbsorptionAmount()`；`granted = absorption - prior`；`target.setAbsorptionAmount(absorption)`（`setAbsorptionAmount` clamp 到 `getMaxAbsorption()`，所以必须先加 MAX_ABSORPTION 修饰符——已查证默认最大吸收为 0，否则设不进去，`LivingEntity.java:3033-3035`，`MobEffects.ABSORPTION` 的 `AbsorptionMobEffect#onEffectStarted` 同样靠 `Math.max(current, 4*(1+amp))` + MAX_ABSORPTION 属性）；记录 `{level, expiresAt = level.getGameTime() + round(durationSeconds*20), granted}`。当目标已有较低的原版吸收（如 2）时，这相当于把总吸收「顶到 4」而不是叠加到 6。
  - 到期（`ServerTickEvent.Post`，`level.getGameTime() >= expiresAt`）：若目标仍有效且 `!target.hasEffect(MobEffects.ABSORPTION)`：先 `maxAbs.removeModifier(id)`（若没有其他 MAX_ABSORPTION 来源会 clamp 到 0），再 `target.setAbsorptionAmount(Math.max(0, target.getAbsorptionAmount() - granted))`；若目标此时正有原版 `ABSORPTION` 效果：只 `removeModifier(id)`（属性 clamp 到原版上限），不再额外扣减，避免啃掉药水吸收。删除记录。若目标已死/移除/换维度：只删除记录（不碰新实体）。若目标受到伤害提前耗尽吸收：到期时按剩余量 `max(0, current - granted)`，不会变负。
  - 清理触发点：`LivingDeathEvent`（目标死亡 → 删记录，不复活式回补吸收）；`PlayerEvent.PlayerLoggedOutEvent` / `PlayerChangedDimensionEvent`（目标是玩家 → 立即按到期流程剥离剩余 shield 并删记录）；`EntityTravelToDimensionEvent`（目标是生物且被记录 → 先剥离剩余再删记录）；`ServerStoppingEvent` 清空管理器；每 tick 到期循环里检查 `target.isRemoved()` 或 `target.level() != record.level` 直接删记录。
  - 冷却：`guardianCooldownTicks = round(cooldownSeconds*20)`（200 tick = 10 秒），每 tick 递减并持久化；10 秒内再次格挡不进入触发（不刷新任何人的盾）。
  - 只加吸收，不是治疗：不触发 LivingHealEvent，不走禁疗；禁疗目标照常给盾（吸收是 `Reduction.ABSORPTION`，不是 heal）。
- 反馈：格挡音效由原版本体播放（`SoundEvents.SHIELD_BLOCK`）；发放时每个受盾者周围金/蓝 DUST 光环（`ParticleTypes.DUST` 金 + 蓝，`END_ROD`/`GLOW` 少量）并播放 `SoundEvents.SHIELD_BLOCK`（音量 0.5 音高 1.3）+ `SoundEvents.AMETHYST_BLOCK_CHIME`（音量 0.4）。
- 已知边界（记录进 README 限制）：吸收量是原版单一浮点，vanilla 没有「按来源记账」，因此 (a) 目标在我们盾存续期间喝下吸收药水：药水按自身规则 `max(current, 4*(1+amp))`，我们的到期流程检测到 ABSORPTION 效果时只移除属性、不额外扣，剩余量归药水管；(b) 有其他模组也直接操作 MAX_ABSORPTION/吸收量时可能互相 clamp；(c) 药水效果自然到期会把 MAX_ABSORPTION 降回，属性 clamp 可能连带清掉我们的残余盾（先到期者先清）。这些不影响默认单人/双人主流程验收。

---

## 9. 事件真实性与阶段语义台账（全部来自 sources jar）

| 名称（1.21.1 实际） | 是否存在 | 触发点/阶段（已查证） | 本项目用法 |
|---|---|---|---|
| `net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent` | 是，可取消，`setAmount`、`addReductionModifier` | `LivingEntity.hurt` 无敌检查后、护盾格挡/护甲/魔抗之前；`getAmount` 为可改伤害 | 不直接使用（仅知语义；若要从源头缩放原始伤害才用它） |
| `…living.LivingShieldBlockEvent` | 是，可取消，`getBlocked/setBlocked/getBlockedDamage/setBlockedDamage/getOriginalBlock/getDamageContainer` | `hurt` 内、`Incoming` 之后、`actuallyHurt` 之前；不举盾也触发，`getBlocked()` 才是结果 | 守护者触发（LOWEST，读最终状态；实际发盾延后 1 tick 防自盾被本次伤害吃掉） |
| `…living.LivingDamageEvent.Pre` | 是（内部类），`getContainer/getNewDamage/setNewDamage/getSource/getOriginalDamage` | `actuallyHurt` 内：护甲、魔抗/保护之后，吸收盾之前 | 记录 Pre 生命；解放者增伤、阵法潜行减伤 |
| `…living.LivingDamageEvent.Post` | 是（内部类），`getNewDamage/getBlockedDamage/getShieldDamage/getReduction/getPostAttackInvulnerabilityTicks` | `actuallyHurt` 末尾，扣除吸收与实际血量之后（newDamage=0 也触发；`hurt` 提前 return 则不触发） | 计算 actual、分发命中、链术师箭触发、剑豪二段等 |
| `…living.LivingHealEvent` | 是，可取消，`getAmount/setAmount` | `LivingEntity.heal(float)` 开头；`heal<=0` 直接 return | 武者/收割者禁疗 |
| `…living.LivingDeathEvent` | 是，可取消，`getSource()` | `LivingEntity.die` 内、掉落等之前 | 清理守护者记录（被取消时盾提前清，可接受） |
| `…living.LivingEntityUseItemEvent`（`Tick/Stop/Finish/Start`） | 是；`Finish` 在 `finishUsingItem` 之后、`EventHooks.onItemUseFinish` 内触发 | 食物效果已应用完毕 | Finish 里登记食物再生窗口 |
| `net.neoforged.neoforge.event.entity.player.ArrowLooseEvent` | 是，可取消，`getBow/getLevel/getEntity/getCharge/setCharge/hasAmmo` | 弓：`BowItem.releaseUsing` 中，只在有弹药且尚未检查 0.1 蓄力门限；弩：`CrossbowItem.performShooting` 中 charge=1；取消/charge<0 则不发射 | 秘术师释放副箭（仅 `BowItem`，LOWEST） |
| `…player.ArrowNockEvent` | 是，可取消，`getBow/getHand/getLevel/getAction/setAction` | `BowItem.use` 内；只表示开始拉弓；会被其他模组改写/取消 | 不使用（叠层靠 tick 的 `getTicksUsingItem()`） |
| `…player.PlayerInteractEvent`（`RightClickItem/RightClickBlock/…`） | 是 | 右键交互，客户端与服务端都会触发，早于物品使用结果；不提供「蓄力完成/切栏取消」的可靠信号 | 不使用 |
| `…player.ItemTooltipEvent` | 是，`getItemStack/getToolTip/getEntity/getFlags/getContext` | 客户端收集物品 tooltip 时 | 追加 9 个附魔的自定义说明行 |
| `net.neoforged.neoforge.event.tick.PlayerTickEvent`（`Pre/Post`） | 是；**旧 `TickEvent.PlayerTickEvent` 不存在**（jar 内无 `TickEvent` 类） | 每 tick 对每个 `Player`（客户端抽象玩家与服务端玩家都会触发）→ 必须 `instanceof ServerPlayer` | 武者属性对账、解放者/冷却/食物窗口倒计时、秘术师动作栏 |
| `…tick.ServerTickEvent`（`Pre/Post`） | 是，`getServer/hasTime` | 服务端每 tick | 守护者到期/延迟发放/记录清理 |
| `net.neoforged.neoforge.event.entity.player.PlayerEvent`（`Clone/PlayerLoggedInEvent/PlayerLoggedOutEvent/PlayerRespawnEvent/PlayerChangedDimensionEvent`） | 是；`Clone#getOriginal()/isWasDeath()` | Clone 在重生/回主世界克隆时 | Clone 兜底清死亡状态；登出/换维度剥离瞬态修改与守护者记录 |
| `…entity.EntityJoinLevelEvent` | 是，可取消，`getEntity/getLevel/loadedFromDisk` | 实体加入世界（含读档） | 不使用（链术师靠箭自带的 `firedFromWeapon`） |
| `…entity.EntityTravelToDimensionEvent` / `…EntityLeaveLevelEvent` | 是 | 跨维度前 / 离开世界 | 清理非玩家守护者目标的吸收盾残余 |
| `…server.ServerStoppingEvent` | 是 | 服务端停止 | 清空 DamageLedger 与 GuardianShieldManager |

其他已查证签名：`LivingEvent#getEntity()` 返回 `LivingEntity`；`PlayerEvent#getEntity()` 返回 `Player`；`Player#displayClientMessage(Component, boolean)`；`ServerLevel#playSound` 继承自 `Level`；`MobEffectInstance(Holder<MobEffect>, int, int)`；`LivingEntity#addEffect(MobEffectInstance, @Nullable Entity)`；`LivingEntity#hasEffect(Holder<MobEffect>)`；`OwnableEntity#getOwnerUUID()`；`Entity#distanceToSqr(Entity)`、`getId()`、`getUUID()`、`isShiftKeyDown()`、`isSpectator()`、`isInvulnerable()`。以上均在本机 sources jar 里逐条 grep 到，不凭记忆。

---

## 10. 文案、Tooltip 与 lang

- 文件：`src/main/resources/assets/tactical_archetypes/lang/en_us.json` 与 `zh_cn.json`，**键集合与占位符必须完全一致**（JUnit 校验）。
- 键：
  - `enchantment.tactical_archetypes.<id>`（9 个）：英文/中文对外名。`Enchantment.getFullname` 直接复制 `description`，故附魔台列表、铁砧、物品悬浮名都走这里。
  - `tooltip.tactical_archetypes.<id>.1` … `.N`（每个附魔 2–4 行，共约 28 行）：效果摘要 + 代价，数值用 `%s` 占位由配置实时填入（`Component.translatable(key, args)`）。musha 与 reaper 必须含固定句：en `"Cannot receive external healing (including food and natural regeneration); only attacking restores health."` / zh `"无法接受外部治疗（含食物与自然恢复），只能靠攻击回复。"`。带互斥/槽位说明（如 mystic：弓专用，不与 Arcskip 共存；守护者：只加伤害吸收、不治疗）。
  - `actionbar.tactical_archetypes.mystic.charge`：en `"%s  %s"`（名称 + `●●○`）/ zh 同名格式；实际字符串在代码里拼 `●`.repeat(stacks) + `○`.repeat(max-stacks)。
  - `death.attack.tactical_archetypes.secondary_slash`、`.phalanx_burst`、`.reaper_splash`、`.chain_bounce`：en `"%1$s was cut down by %2$s"` 等四条 + zh 四条。
- `EnchantTooltipHandler.onTooltip(ItemTooltipEvent)`：`ItemStack stack = event.getItemStack()`；遍历 `stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).keySet()` 与 `stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY).keySet()`，对 `holder.getKey()` 命中的 9 个 id，按配置 `enabled` 追加对应 `tooltip.*` 行（`event.getToolTip().add(Component.translatable(...).withStyle(ChatFormatting.GRAY))`；被禁用的附魔附一行 `(disabled)`/`（已禁用）` 可选）。此路径不需要注册表，客户端安全；不引用任何 client-only 类。`ItemEnchantments#keySet()` 返回 `Set<Holder<Enchantment>>`（1.21.1）。若 `ItemEnchantments` 方法名与预期不符，B 阶段以 `javap`/源码再确认后实现。
- 无其他资源：不新增贴图/模型/音效/图标（项目图标与宣传截图属发布物料，不在 `src/main/resources`）。

---

## 11. 测试与验收策略

### 11.1 可自动化的部分（JUnit 5，`.\gradlew.bat test`）

| 测试类 | 覆盖 |
|---|---|
| `math/CombatMathTest` | 武者攻速（半血=0.4、满血=0、上限截断）、回血 `min(cap, actual*ratio)`、解放者 `stacks*perStack`、秘术师 `ticks/ticksPerStack` 截断、阵法倍率、收割者回血计数 `min(受损敌人数,3)`、链跳 `0.85→0.7225`、咒愈师 `min(cap, actual*ratio)`、秒→tick 取整 |
| `state/LiberatorClockTest` | 纯状态转移：20 秒蓄满 → 命中触发（消耗 20、bonus=2.0、remaining=600）→ 600 tick 内不涨层 → 结束归零→重新计时；0 层命中只重置 chargeTicks；卸甲清空 |
| `combat/HealSourceClassifierTest` | 合成帧列表：FoodData.tick→NATURAL、RegenerationMobEffect→按窗口 FOOD/EXTERNAL、HealOrHarm+eating→FOOD、OtherMod.heal→EXTERNAL、Internal→放行；倍率 0 时一律取消；分类为 FOOD 时即使倍率 1 也取消 |
| `ally/AllyRulesTest` | 四种 policy ×（同队/他队/无队/自己）× 宠物/标签/村民/创造/旁观/死亡/满血/禁疗；咒愈师排除自己；守护者含自己；最低血量比例与并列取近 |
| `data/EnchantmentDataFilesTest` | 逐个读取 9 个资源 JSON（`src/main/resources` 相对路径，`gradle test` 工作目录为工程根，或读 classpath）：id 齐全、`max_level==1`、`weight`/`anvil_cost` 与表一致、`supported_items`/`primary_items`/`slots`/`exclusive_set` 与表一致、无 `effects`；读 `non_treasure.json` 确认 9 个都在且 `replace:false`；读两个互斥标签成员正确；读 4 个 damage_type JSON 字段齐全；读 6 个 damage type 标签都含 4 个自定义类型 |
| `data/LangParityTest` | en_us 与 zh_cn 键集合相等；每个 `tooltip.*` 的 `%s`/`%1$s` 占位符数量一致；9 个 `enchantment.tactical_archetypes.<id>` 存在；musha/reaper tooltip 含固定禁疗句关键子串；公开文案不出现禁用词（AI/参考作品名）的黑名单检查 |
| `config/ConfigDefaultsTest`（可选） | 反射/源码断言不易；改为读取生成的默认 common toml（首次加载后）或跳过，人工核对 §5 表 |

说明：ModDev `unitTest` 已在本机根项目跑通（`build/test-results` 有 12 个测试类的 XML、failures=0），测试可直接引用 `ResourceLocation` 等 MC 类；我们的逻辑测试尽量只依赖纯 Java record/函数，避免在单测里启动游戏。

### 11.2 GameTest 可行性

- 框架存在：`net.neoforged.neoforge.gametest.GameTestHolder`（类注解，value=命名空间）、`net.minecraft.gametest.framework.GameTest`（方法注解 `template/timeoutTicks/batch/required...`）、`GameTestHelper`；`GameTestHooks.registerGametests` 扫描 `@GameTestHolder` 类并读 `neoforge.enabledGameTestNamespaces`（`runGameTestServer` 配置已设）。`@GameTest(template="...")` 的模板需要结构 NBT（`data/<ns>/structure/...` 或 gameteststructures），三个本地 artifact jar 里**没有任何**内置/空 `.nbt` 模板。
- 结论：首版不把 GameTest 作为门槛（要先生成并维护结构 NBT，收益低于成本）。若 D5 有余力：做一个 1×1×1 空模板，写 `TaGameTests` 覆盖「玩家穿甲 → 放置僵尸 → `hurt` 实际伤害比值」「创造模式 `/give` 附魔书 → 读取 `getEnchantmentLevel`」这类不依赖客户端的断言。未做之前不得在交付里声称 GameTest 通过。

### 11.3 任务书 T01–T14 对应与自动化判定

| 编号 | 自动化（JUnit/静态） | 必须实机/专用服务端手工验证（当前环境未做） |
|---|---|---|
| T01 数据加载 | JSON/标签/语言静态测试通过只证明文件形状 | 启动服务端看日志无 datapack 解析错误；`/enchant @s tactical_archetypes:<id>` 9 个均可；附魔台给书、铁砧上胸甲/盾/剑/弓/弩；`/reload` 后仍在 |
| T02 互斥/槽位 | 标签成员与 `exclusive_set` 引用静态断言；`Enchantment.areCompatible` 逻辑由原版保证 | 附魔台/铁砧实测五胸甲两两不能共存；弓上 mystic 与 chain 不能共存；弩可附 chain 不可附 mystic；原版附魔（锋利/保护/耐久/经验修补）仍可共存 |
| T03 武者 | 攻速/回血公式测试、分类器测试 | 半血攻速 +40%（属性面板/攻击冷却）；一刀 10 伤害回 0.8 HP；队友治疗、治疗药水、金苹果/附魔金苹果、谜之炖菜再生、再生药水、饱食自然恢复全为 0；进食仍回饥饿/饱和度；开关关闭后无禁疗无加成；倍率 0.5 时金苹果仍 0、治疗药水 50% |
| T04 解放者 | 状态机测试 | 静止 20 秒后命中：该击不加成、随后 10 秒内每次近战命中 ×3；期间不涨层；10 秒后重新蓄力；重登保留剩余 tick/层数；死亡清零；粒子分级与爆发音效 |
| T05 秘术师 | 层数公式测试 | 拉弓 <1s 无副箭、1s 1 支、3s 3 支，各约主箭 50%（含力量附魔时按总基础 50% 验证）；射出后清零；切物品取消清零；弩无效；不耗箭；动作栏 `●●○` 与粒子；与无限/多重射击/火矢/冲击并存的实机表现 |
| T06 阵法 | 倍率/回血/冷却公式测试 | 潜行受伤最终 -40%（有/无护甲各测）；潜行近战命中触发范围 4 HP；不伤玩家/宠物/村民/动物；3 秒内只爆一次；非潜行不触发；粒子音效 |
| T07 剑豪 | 比例公式测试 | 剑命中两次跳字、第二段为第一段实际 50%；斧/空手/副手不触发；首段击杀无二段；无无限连锁；不额外掉耐久；目标穿甲时二段仍为 50% |
| T08 收割者 | 回血计数与倍率公式测试 | 1/3/5 敌分别回 1/3/3 HP；溅射 50%；不伤友方/宠物/村民；禁疗含食物全 0；多目标 HEART 粒子 |
| T09 链术师 | 跳数/衰减公式测试 | 弓与弩远程命中均触发；最多 +2 跳；实际伤害 100/85/72.25%；每跳缓慢 I 10 tick；0.5 秒 CD；近战/未附魔弓不触发；不伤友方；粒子音效 |
| T10 咒愈师 | 选人规则/公式测试 | 单人无宠不回血；有伤宠能奶宠；双人奶比例最低队友；禁疗队友被跳过；永不自奶；无目标不进冷却；0.3 秒 CD；连线/心形粒子 |
| T11 守护者 | 吸收/不叠加/不覆盖规则的状态逻辑（管理器部分需 MC 类，移实机） | 举盾格挡后自己+8 格队友/宠物出现 2 颗吸收心，6 秒后消失；10 秒 CD 内不刷新；已有 8 吸收不覆盖；只加吸收不回血、能覆盖禁疗者；不误给敌人/村民；吸收盾存在时再次格挡自己不被本次伤害吃掉盾 |
| T12 友方策略 | `AllyRulesTest` 全矩阵 | 双人不同队/同队/无队切换 policy 实测；宠物归属；allies 标签数据包添加后生效 |
| T13 持久化 | 状态机/Codec 单测（如做 Codec round-trip） | 断线重连冷却不重置、解放者剩余时间保留；死亡清空全部；换维度清理武者修饰符与守护者残余盾；`/reload` 安全 |
| T14 稳定性 | `.\gradlew.bat build` 全绿 | 专用服务端 + 完整客户端双人 + 宠物跑一轮，无崩溃/无刷屏日志；10 人 + 50 宠压力（本方案 tick 路径 O(在线玩家数)，无全服扫描） |

**明确不能在本阶段自动完成、也不得假称完成的**：T01/T02 的游戏内实测、T03–T11 的实机行为与画面/跳字/粒子/音效确认、T12 联机、T13 重连持久化、T14 专用服务端+客户端竞速；任务书 §8.2 的 9 段 10–20 秒实机录屏、双人联机、带宠物、车万女仆识别（标签兜底路径）全部属人工验收。当前只写了方案，没有运行过任何构建或测试。

---

## 12. 风险、决策与待确认事项

1. **数值冲突（需 owner 确认，不阻塞实现）**：任务书 §5 E03 / §8 T05 / §12 v1.2 均写秘术师「每 1 秒（20 tick）+1 层」，但 §6 配置表写「每层所需秒数 2」。本方案默认取 **1.0 秒/层**（与验收 T05 和 E03 一致），配置键 `mystic.secondsPerStack` 可改为 2.0。若 owner 确认 2 秒，只需改默认值并同步 T05 文案。
2. **StackWalker 识别自然恢复/再生**：JIT 内联可能丢帧；默认倍率 0 不受影响；倍率 >0 的精确语义需实机验证，失败则按 §7.4 保守兜底（再生一律算食物）或 v1.1 引入最小 Mixin。
3. **`LivingShieldBlockEvent` 内发吸收盾会被本次伤害吃掉**：必须延后到 `ServerTickEvent.Post` 发放（§8 E09），这是本方案识别出的最容易写错的坑之一。
4. **自定义二次伤害必须带 `bypasses_cooldown`**：否则 20 tick 无敌帧使剑豪二段/链跳/收割溅射全部失效（§4.5）。`bypasses_cooldown` 原版没有资源文件，需要自建标签 JSON。
5. **互斥与五选一**：五胸甲全部引用同一个 `chest_archetype` 标签；弓上 mystic 与 chain 引用 `ranged_caster`；chain 的 `supported_items` 是 bow ∪ crossbow 自定义标签。任何遗漏都会在 `Enchantment.areCompatible` 层面露出（原版保证双向检查）。
6. **附魔台可用性完全取决于 `non_treasure` 标签**（`in_enchanting_table` 只引用它）；漏掉该文件则 9 个附魔只能 `/enchant`，附魔台永远刷不出。
7. **动态注册表不是 BuiltInRegistries**：不能用 `DeferredHolder` 解析附魔，必须 `registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(key)`。
8. **双击/多段数值口径**：二段与法术伤害统一定义为 bypass 护甲/保护/抗性/冷却/盾/击退，因此数值精确等于「首段实际×比例」；代价是它们不吃目标护甲（这正是「相当于该次实际伤害的 50%」的字面要求）。吸收盾仍会优先吸收这些伤害（原版 `actuallyHurt` 固定顺序），验收时用无吸收目标测精确数字。若 owner 希望二段再吃一次护甲，则第二跳标称值会小于 50%，与 T07/T09 的数值验收冲突——按现方案不变。
9. **横扫之刃波及是否算「近战命中」**：现方案算（同为 `player_attack`、直接实体为玩家）。影响：武者横扫每目标各自回血（受各自 actual 计算）、解放者横扫也吃增伤、咒愈师每次命中触发受 0.3s 冷却限制、收割者以被扫到的目标为主目标触发。若认为过强，可将 `CombatFilters.isDirectMelee` 加「非横扫」判定，但 1.21.1 无独立横扫伤害类型标记，需按 `SweepAttackEvent` 协调，首版不做。
10. **英雄/模组武器**：只认 `player_attack` 类型且直接实体为玩家；模组武器若用自定义伤害类型不会触发任何附魔（记录限制）。剑豪只认 `ItemTags.SWORDS`（模组剑需加入标签）。敌人只认 `Enemy` 接口；模组伙伴只认 `OwnableEntity` 或 allies 标签；车万女仆实际是否能识别需装模组实测，不能识别时用标签兜底（任务书允许）。
11. **吸收盾来源记账**：原版只有单一 `absorptionAmount`，守护者到期/叠加/与药水交互存在 §8 E09 列出的边界，需在 README「已知限制」写明。
12. **状态在卸甲/禁用时的处理**：解放者清空层数与解放状态、武者每 tick 移除修饰符、守护者不再新给盾（已有记录自然到期）；冷却保留（不因卸甲重置 CD）。关闭附魔后书仍在但无效果。
13. **配置热改**：COMMON 配置保存后是否即时生效需实机确认（NeoForge 可能在加载/重启时读取）；文档建议改配置后重启或测试确认。tooltip 数值读取当前加载值。
14. **本机无 git**（§2）：交付物「每附魔一次提交」目前受阻，需 lead 决定安装/提供 git 或接受该项未完成；不得伪造提交记录。
15. **命名**：当前 9 个为暂定原创名，仅做了 Modrinth 精确短语查询；CurseForge 与中文查重未做。lead 已指示名称可由后续阶段定，不阻塞编码；`lang` 与 `description.translate` 是唯一改名点。
16. **构建环境**：新工程首次解析 ModDev 插件依赖可能需网络（本机缓存已有根项目的 NeoForge 21.1.249 artifact 与 FML jar）；若离线解析失败，需复用在根目录已下载的 Gradle 缓存（不改根目录构建文件）。
17. **性能**：tick 路径只有在线玩家循环（每玩家 O(1) 算术/少量属性操作，粒子只在事件/里程碑发送）；范围扫描只在命中或格挡事件发生时用 `getEntitiesOfClass` 做，半径 ≤8，10 人+50 宠无压力。
18. **数据包未完成项**：GameTest 模板、实机验收、CurseForge/Modrinth 页面、图标与宣传素材均不在本阶段。

---

## 13. 文件清单（B/C 阶段产出目标；`src/main/java/com/tacticalarchetypes/` 下省略前缀）

### Java 主代码（约 28 个文件，估算 2,300–2,900 行）

| 文件 | 职责（关键 API 已在 §7/§8 查证） | 估算 |
|---|---|---|
| `TacticalArchetypes.java` | `@Mod(MODID)`；构造器 `(IEventBus modBus, ModContainer container)`；`TaAttachments.ATTACHMENTS.register(modBus)`；`container.registerConfig(ModConfig.Type.COMMON, TaConfig.SPEC, "tactical_archetypes-common.toml")`；`TaEvents.register()` | 60 |
| `TaEvents.java` | 唯一事件登记处：`NeoForge.EVENT_BUS.addListener(...)` 绑定全部监听器，控制优先级（DamageLedger HIGHEST、增伤/减伤 Pre LOW、分发 Post LOWEST、ShieldBlock LOWEST、ArrowLoose LOWEST） | 90 |
| `TaConfig.java` | `ModConfigSpec SPEC` + 全部键（§5 表）+ 枚举 `AllyPolicy`（或放 ally 包）；无副作用 getter | 280 |
| `enchant/TaEnchantments.java` | 9 个 `ResourceKey<Enchantment>` 常量；`holder(RegistryAccess, key)`；`level(stack, key, registryAccess)`；`isActive(player, key, registry)` 判定开关+胸甲/手持 | 90 |
| `enchant/TaDamageTypes.java` | 4 个 `ResourceKey<DamageType>` 常量；`source(ServerLevel, key, player)`；`isSecondary(DamageSource)` | 40 |
| `math/CombatMath.java` | 纯函数：攻速加成、回血/治疗、层数、解放者增伤、跳伤、tick 换算、clamp | 80 |
| `math/LiberatorClock.java` | 解放者纯状态机（或用 `PlayerArchetypeState` 上的方法） | 80 |
| `state/PlayerArchetypeState.java` | 9 个可持久化字段 + `CODEC`（RecordCodecBuilder，optionalFieldOf 默认值）+ reset/clamp 方法 | 140 |
| `state/TaAttachments.java` | `DeferredRegister<AttachmentType<?>>` + `PLAYER_STATE` | 30 |
| `combat/DamageLedger.java` | Pre push 生命 / Post pop 计算 actual / DealtHit 分发回调；`ServerStoppingEvent` 清理 | 120 |
| `combat/CombatFilters.java` | `isDirectMelee`、`isArrowHit` | 40 |
| `combat/InternalHealing.java` | ThreadLocal 深度 + `run(Runnable)` | 30 |
| `combat/HealSourceClassifier.java` | 帧签名枚举分类纯函数 + `StackWalker` 适配 | 110 |
| `combat/ExternalHealingGuard.java` | `LivingHealEvent` 处理、禁疗判定、倍率；`LivingEntityUseItemEvent.Finish` 记录食物再生窗口 | 130 |
| `ally/AllyPolicy.java` | 枚举 | 10 |
| `ally/AllyRules.java` | 纯规则（给定队伍/归属/策略/有效状态返回是否友方） | 90 |
| `ally/AllyResolver.java` | MC 适配：玩家/宠物/标签/有效性；`isHealableAlly`、`isShieldableAlly`、`isFasting` | 140 |
| `ally/TargetFilters.java` | `isEnemy(caster, candidate)` | 40 |
| `handler/MeleeHitDispatcher.java` | 由 DamageLedger 调用，固定顺序调用 6 个近战/胸甲 handler；统一开关判定 | 80 |
| `handler/MushaHandler.java` | 回血 + tick 攻速修饰符对账 + 清理 | 140 |
| `handler/LiberatorHandler.java` | tick 蓄力/倒计时、Pre 增伤、Post 触发、粒子里程碑 | 190 |
| `handler/MysticHandler.java` | tick 动作栏/粒子、ArrowLoose 副箭生成 | 200 |
| `handler/PhalanxHandler.java` | Pre 潜行减伤、Post 爆发 AoE、潜行符文环 | 110 |
| `handler/SwordmasterHandler.java` | Post 二段伤害 + 粒子音效 | 70 |
| `handler/ReaperHandler.java` | Post 溅射 + 回血计数 + 反馈 | 100 |
| `handler/ChainHandler.java` | Post 箭矢识别、冷却、弹跳搜索/伤害/缓慢/粒子音效 | 160 |
| `handler/IncantationHandler.java` | Post 选人、治疗、冷却、连线粒子 | 100 |
| `handler/GuardianHandler.java` | ShieldBlock 资格与排程、冷却、发放调用 | 90 |
| `handler/GuardianShieldManager.java` | 活跃记录、延迟发放、到期剥离、注销/死亡/换维度清理 | 190 |
| `handler/PlayerStateTicker.java` | `PlayerTickEvent.Post`：冷却递减、食物窗口递减、Liberator/Musha/Phalanx 的 tick 逻辑入口、`ServerPlayer` 守卫；登出/换维度清理 | 120 |
| `fx/Fx.java` | `dustLine`、`ring`、`burst`、`sound` 小工具（DustParticleOptions/原版粒子/音效常量） | 140 |
| `tooltip/EnchantTooltipHandler.java` | `ItemTooltipEvent` 追加说明行（DataComponents.ENCHANTMENTS/STORED_ENCHANTMENTS） | 80 |

（实际可合并 2–3 个小类，如 `AllyPolicy` 进 `AllyResolver`、`LiberatorClock` 进 state；上表为职责边界，不要求逐文件照搬。）

### Java 测试（`src/test/java/com/tacticalarchetypes/`，约 7 个文件，600–800 行）

`math/CombatMathTest.java`、`state/LiberatorClockTest.java`、`combat/HealSourceClassifierTest.java`、`ally/AllyRulesTest.java`、`data/EnchantmentDataFilesTest.java`、`data/LangParityTest.java`、`data/DamageTypeDataTest.java`。

### 资源（`src/main/resources/`）

- `META-INF/neoforge.mods.toml`、`pack.mcmeta`（2）
- `data/tactical_archetypes/enchantment/{musha,liberator,mystic,phalanx,swordmaster,reaper,chain,incantation,guardian}.json`（9）
- `data/tactical_archetypes/tags/enchantment/exclusive_set/{chest_archetype,ranged_caster}.json`（2）
- `data/tactical_archetypes/tags/item/{shield_enchantable,enchantable/chain}.json`（2）
- `data/tactical_archetypes/tags/entity_type/allies.json`（1）
- `data/minecraft/tags/enchantment/non_treasure.json`（1）
- `data/tactical_archetypes/damage_type/{secondary_slash,phalanx_burst,reaper_splash,chain_bounce}.json`（4）
- `data/minecraft/tags/damage_type/{bypasses_armor,bypasses_cooldown,bypasses_enchantments,bypasses_resistance,bypasses_shield,no_knockback}.json`（6；除 bypasses_cooldown 外原版已有，全部 `replace:false` 追加 4 个类型）
- `assets/tactical_archetypes/lang/{en_us,zh_cn}.json`（2）
- 合计约 **29 个资源文件**（不含构建脚本与 wrapper）。不新增任何模型/贴图/音效/图标。

### 工程根（构建/元文件）

`settings.gradle`、`build.gradle`、`gradle.properties`、`gradlew`、`gradlew.bat`、`gradle/wrapper/gradle-wrapper.jar`、`gradle/wrapper/gradle-wrapper.properties`、`.gitignore`。

---

## 14. 实施阶段与验证命令（B→C→D）

| 阶段 | 内容 | 完成判定 / 命令 |
|---|---|---|
| P0 骨架（B） | 复制 wrapper 与构建配置并按 §2 去 hexaugments 化；`neoforge.mods.toml`、`pack.mcmeta`；`TacticalArchetypes`、空 `TaConfig`、`TaAttachments`；一个基础 JUnit（断言 modid 常量） | `.\gradlew.bat build` 成功；`.\gradlew.bat test` 报告 tests>0, failures=0 |
| P1 数据与文案（C） | 9 附魔 JSON、5 个标签 + `non_treasure`、4 damage type JSON + 6 个 damage-type 标签、两份 lang、tooltip handler、静态测试 | `.\gradlew.bat build`；`EnchantmentDataFilesTest`/`LangParityTest` 全绿；可选 `.\gradlew.bat runServer` 看注册表加载日志（EULA/手动） |
| P2 公共内核（C） | `PlayerArchetypeState`+Codec、`DamageLedger`、`CombatFilters`、`InternalHealing`、`HealSourceClassifier`、`ExternalHealingGuard`、`AllyRules/Resolver`、`TargetFilters`、`CombatMath`、`Fx`、`PlayerStateTicker`、`TaEvents` 接线 | `.\gradlew.bat test`；`HealSourceClassifierTest`/`AllyRulesTest`/`CombatMathTest` 绿 |
| P3 武者 + 解放者 + 剑豪（C） | Musha/Liberator/Swordmaster handler + `LiberatorClockTest` | `.\gradlew.bat build`；如实机可用，按 T03/T04/T07 手工 smoke；有 git 则每个附魔一次提交 |
| P4 秘术师 + 阵法 + 收割者（C） | Mystic/Phalanx/Reaper handler | `.\gradlew.bat build`；T05/T06/T08 smoke |
| P5 链术师 + 咒愈师 + 守护者（C） | Chain/Incantation/Guardian + `GuardianShieldManager` | `.\gradlew.bat build`；T09/T10/T11 smoke |
| P6 收口（C/D） | 持久化清理路径、tooltip 完善、配置注释、边界测试、审查日志无刷屏、权重/花费复核 | `.\gradlew.bat build` 全绿；`.\gradlew.bat test` 全绿；D 报告 |
| P7 实机验收（人工，不属 B/C/D 自动化） | 专用服务端 + 客户端；9 段录屏、双人、宠物、断线重连、压力；可选车万女仆 | T01–T14 人工记录；未做项写入交付「未验证」 |

构建失败排查顺序：先 `.\gradlew.bat compileJava --stacktrace`，再查 sources jar 里的实际包名/方法（本文件 §9 表）；不要凭记忆改签名。D 只允许修小错误，涉及算法/数值口径的改动退回 C 并更新本文件。

---

## 15. 查证出处速查（sources jar 行号）

- `Enchantment.java:62-72` DIRECT_CODEC 字段；`638-665` EnchantmentDefinition；`Cost` record（`base`/`per_level_above_first`）；`areCompatible`。
- `EnchantmentHelper.java:54-65` getItemEnchantmentLevel（已弃用→getEnchantmentLevel）/getTagEnchantmentLevel；`286-298` getEnchantmentLevel(Holder, LivingEntity)；`603-620` 附魔台候选与书 primary；`onProjectileSpawned/modifyDamage`。
- `EnchantmentMenu.java:204-220` 候选池 `EnchantmentTags.IN_ENCHANTING_TABLE`、书多附魔去一；`getEnchantmentList` 之前 `enchantSlots` 条件。
- `IItemExtension.java:440-490` isPrimaryItemFor（BOOK 特判）/supportsEnchantment；`IItemStackExtension.java:148-177` getEnchantmentLevel/getAllEnchantments。
- `DeferredHolder.java:41-62,118-135` create 仅绑定 BuiltInRegistries；`Registry.java:147` getHolderOrThrow；`RegistryAccess.java:26` registryOrThrow。
- `DamageContainer.java` 类 javadoc 伤害顺序与 `Reduction` 枚举；`LivingDamageEvent.java` Pre/Post 访问器；`LivingIncomingDamageEvent.java`；`LivingHealEvent.java`；`LivingShieldBlockEvent.java`；`CommonHooks.java:295-338`。
- `LivingEntity.java:1092-1099` heal；`1105-1107` setHealth clamp；`1114-1322` hurt（`1162` bypasses_cooldown）；`1685-1737` armor/magic absorb；`1739-1766` actuallyHurt；`3033-3035` setAbsorptionAmount clamp；`3195-3215` completeUsingItem；`3466-3490` eat/addEatEffect。`Player.java:989-1012` actuallyHurt；`1478` displayClientMessage；`2108` eat；`Player.java:1736` causeFoodExhaustion。
- `FoodData.java:44-65` 自然恢复 heal；`RegenerationMobEffect.java`；`HealOrHarmMobEffect.java`；`AbsorptionMobEffect.java`（onEffectStarted `setAbsorptionAmount(Math.max(current, 4*(1+amp)))`）；`MobEffects.java` ABSORPTION/REGENERATION/HEAL/MOVEMENT_SLOWDOWN。
- `BowItem.java:26-52` releaseUsing/ArrowLoose/0.1 门限；`84-95` use/ArrowNock；`ProjectileWeaponItem.java:78-110` shoot/createProjectile；`CrossbowItem.java:180-187` performShooting 触发 onArrowLoose；`AbstractArrow.java:62,73,102,108,346-348,487-489,530,565` pickup/firedFromWeapon/getWeaponItem/存档。
- `AttachmentType.java` 类 javadoc 与 `serialize(Codec)`/`copyOnDeath`；`NeoForgeRegistries.java` `ATTACHMENT_TYPES`/`Keys.ATTACHMENT_TYPES`；`DeferredRegister.java:97-129,214-225`。
- `AttributeModifier.java:22,63-66` record 与 Operation；`AttributeInstance.java:65,91,111,115` getModifier/addTransientModifier/removeModifier。
- `ServerLevel.java:1240-1270` sendParticles；`Level.java:452-458` playSound；`ParticleTypes.java`/`DustParticleOptions.java:28`；`SoundEvents.java` 已列常量；`MobEffectInstance.java:53-73` 构造器；`LivingEntity.java:937-950,1004,1013` hasEffect/getEffect/addEffect/removeEffect。
- `Entity.java:2329` getTeam；`TamableAnimal.java:30,129,164-186` isTame/getOwnerUUID/isOwnedBy；`AbstractHorse.java:82,201-205` OwnableEntity/getOwnerUUID；`OwnableEntity.java:7-15`。
- 其余事件类（PlayerTickEvent、ServerTickEvent、ArrowLooseEvent、ArrowNockEvent、PlayerEvent 内部类、ItemTooltipEvent、LivingEntityUseItemEvent、EntityTravelToDimensionEvent、EntityLeaveLevelEvent、ServerStoppingEvent）均已打开源码确认类名、包名、访问器与可取消性（§9）。
- FML：`loader-4.0.44.jar` `javap` 确认 `ModContainer#registerConfig(ModConfig.Type, IConfigSpec, String)`、`ModConfig.Type.COMMON`、`EventBusSubscriber.Bus`；`bus-8.0.5.jar` `IEventBus#register/addListener`。
- 原版资源（client-extra jar）：`data/minecraft/enchantment/{sharpness,protection,mending,multishot,soul_speed}.json`；`data/minecraft/tags/enchantment/{in_enchanting_table,non_treasure,treasure,tradeable,on_random_loot,on_traded_equipment,on_mob_spawn_equipment,exclusive_set/bow,tooltip_order}.json`；`data/minecraft/tags/item/enchantable/*`、`tags/item/swords.json`；`data/minecraft/damage_type/{arrow,player_attack,magic,indirect_magic,thorns}.json`；`data/minecraft/tags/damage_type/*`（`bypasses_cooldown.json` 不存在）。

---

## 16. Owner 复核与实施口径（C/D 阶段必须遵守）

1. **对外名称定稿**：采用 §3 表中九个名称（英文 / 中文）：Crimson Toll / 赤血偿、Shacklebreak / 裂枷、Runerain / 符雨、Sigilward / 阵纹壁垒、Twinsever / 回锋、Gravebloom / 墓华、Arcskip / 弧跃、Succor Verse / 慰语、Wardgift / 赐佑。内部 id 不变；公开文案不再出现工作名或参考作品专名。
2. **秘术师默认值冲突裁定**：以 E03 / T05 / v1.2 验收口径为准，`mystic.secondsPerStack` 默认 **1.0** 秒（20 tick，100% 可配置）。任务书 §6 的 2 秒与验收冲突，在 README/CHANGELOG 中记录。
3. **扫描半径**：`allies.radius` 即任务的 `allyRadius`，默认 8.0，配置范围收紧为 1.0–8.0（性能红线 ≤8 格）。其它攻击半径默认值按任务书，仍只在事件触发时扫描。
4. **实际伤害**：按 §7.1 台账 `actual = max(0, min(h0, Post.getNewDamage()))`；同一实体嵌套伤害用栈。
5. **内部回血**：采用 `InternalHealing.run(() -> player.heal(amount))`，`ExternalHealingGuard` 对内部通道放行；不要直接 `setHealth` 实现攻击回血。
6. **守护者**：按 §8 E09 延迟到 `ServerTickEvent.Post` 发放；用 MAX_ABSORPTION 瞬态属性修饰符 + 记录表实现任意配置吸收量、不叠加、到期剥离、已有更高吸收不覆盖。需处理离线/换维度/死亡清理，并在 README 写明原版吸收为单一池的边界。
7. **测试**：C 阶段至少完成 CombatMath/LiberatorClock/HealSourceClassifier/AllyRules/EnchantmentDataFiles/LangParity 等 JUnit；可另加 GameTest（若做，GameTest 类与模板不得打进发布 jar，build.gradle 中排除）。D 阶段必须 `.\gradlew.bat build` 全绿后才可交付。
8. **本机构建环境（B 已实测）**：本工作区沙箱不能写用户目录，构建前必须设 `$env:GRADLE_USER_HOME='D:\game\mod\rougemc\tactical-archetypes\.gradle-user-home'`；工程已用 ModDev 的 `enable { version = neo_version; disableRecompilation = true }` 绕过低完整性令牌下 NFRT javac 写只读 ZipFS 失败。这是环境适配，不改变 mod 行为。`.gradle-user-home/` 已在 .gitignore，不随源码交付；首次在别的机器构建时用正常 `neoForge { version = project.neo_version }` 或联网重新解析依赖即可。
9. **状态实现**：可用 Codec 或等价的 `IAttachmentSerializer<CompoundTag,...>`，但必须逐字段持久化：解放者 stacks/chargeTicks/remainingTicks/bonus、四个冷却剩余 tick、食物再生窗口；死亡清空、重登保留、卸甲/禁用清理临时效果。秘术师层数由正在使用物品的 tick 推导，不跨会话。
10. **交付诚实性**：本机没有 git 可执行文件，任务书的「每附魔一次提交」无法执行；最终说明中如实写为未完成项。没有完整客户端/双人实机录屏，README 与验证报告必须把 T14 / §8.2 人工项标为「未验证」，不得把 JUnit 结果说成实机通过。

— 完 —
