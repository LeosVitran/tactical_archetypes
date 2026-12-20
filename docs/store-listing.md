# CurseForge / Modrinth 上架文案草稿 — Tactical Archetypes 0.2.1

> 状态：**草稿，待人工实机验收与发布前复核**。当前未上传任何平台；截图/GIF 尚未录制，不得把计划中的素材当成已有素材。

## 1. 基本信息

| 项 | 内容 |
|---|---|
| 项目名 | Tactical Archetypes |
| 中文副标题 | 战术职阶附魔 |
| 版本 | 0.2.1（预发布测试版） |
| 支持版本 | Minecraft 1.21.1 |
| 加载器 | NeoForge 21.1.x |
| Java | 21 |
| 强制依赖 | 仅 NeoForge / Minecraft；无其他强制依赖 |
| 客户端/服务端 | 两端都可安装；逻辑在服务端，联机时建议客户端也安装以显示完整 name/tooltip |
| 语言 | 21 个完整 locale：简中、繁中、英语、日语、韩语、德语、法语、西班牙语（西班牙/墨西哥）、葡萄牙语（巴西）、俄语、乌克兰语、波兰语、意大利语、荷兰语、瑞典语、土耳其语、印尼语、越南语、泰语、阿拉伯语 |
| 许可证 | All Rights Reserved（待项目所有者确认） |
| 标签/关键词 | class enchantments, co-op enchantments, support enchanter, healer, shield, berserker, charge attack, volley, pet friendly, NeoForge, 1.21.1 |

## 2. 中文上架文案

### 2.1 一句话

九个职阶附魔：能打、能奶、能给队友和驯服的宠物套盾。

### 2.2 三段痛点

1. 原版附魔大多是数值叠加，缺少“我选了这个流派，就要承担相应代价”的构筑感。
2. 联机时想玩辅助，往往只能丢药水；宠物和伙伴也很难成为真正的支援对象。
3. 想要有职业特色、又不想装一堆前置库、新方块、新 GUI 或自定义客户端渲染。

### 2.3 功能列表

- **武者 Soloblade**（胸甲）：残血攻速最高 +40%，近战命中回复实际伤害 8%（每次最多 4 HP）；代价是无法接受任何外部治疗，包括食物、再生食物与自然恢复，只能靠攻击回复。
- **解放者 Liberator**（胸甲）：每秒蓄 1 层、最多 20 层；下一次近战命中消耗全部层数，进入 10 秒解放，每层使近战伤害 +10%（最高 +200%）；期间不再蓄层。
- **阵法术师 Phalanx Caster**（胸甲）：潜行减伤 40%；潜行近战命中触发 3.5 格范围 4 HP 爆发，冷却 3 秒，不伤玩家、宠物、友方与村民。
- **收割者 Reaper**（胸甲）：近战命中对 2.5 格内其他敌人造成实际伤害 50% 的溅射；每个受伤敌人回 1 HP，每次挥击最多计 3 个；同样无法接受任何外部治疗（含食物与自然恢复）。
- **咒愈师 Incantation Medic**（胸甲）：近战命中治疗 8 格内生命比例最低的受伤友方，回复实际伤害 15%、最多 4 HP；永不治疗自己，无友方不生效也不进冷却。
- **剑豪 Swordmaster**（剑）：剑近战命中且目标存活时追加实际伤害 50% 的第二段斩击；独立标记伤害、不递归、不额外耗耐久，首段击杀不出二段。
- **秘术师 Mystic Caster**（弓）：拉弓每 1 秒叠 1 层、最多 3 层；松弦每层额外射 1 支箭，造成主箭基础伤害 50%，不耗箭、不继承无限/火矢/冲击等附魔；与链术师在弓上互斥。
- **链术师 Chain Caster**（弓、弩）：远程命中后最多额外弹跳 2 个敌人，每跳为前一跳实际伤害的 85%，附加短暂缓慢 I；0.5 秒内部冷却。
- **守护者 Guardian**（盾牌）：成功格挡后为自己和 8 格内友方（含驯服宠物和标签伙伴）提供 4 HP 伤害吸收，持续 6 秒，冷却 10 秒；只给吸收不治疗，已有更高吸收不覆盖。

### 2.4 其他特性

- 全部单等级（`max_level = 1`）、非宝藏；通过原版附魔台（含附魔书 + 铁砧）、村民交易、钓鱼与随机战利品池获取；不添加自定义宝箱/交易/战利品表。
- 胸甲五种职阶附魔五选一互斥；弓上秘术师与链术师互斥；胸甲 + 剑/弓/弩 + 盾牌可跨槽位叠加，也可与原版附魔共存。
- 联机支援：`SMART`（同队/无队）、`ALL_PLAYERS`、`TEAM_ONLY`、`PETS_ONLY` 四种友方策略；支持原版已驯服宠物、通用主人接口，以及整合包通过 `#tactical_archetypes:allies` 实体标签加入的伙伴。
- 所有数值都在 `config/tactical_archetypes-common.toml` 可调，总开关与九个独立开关；关闭后附魔仍存在但不生效。
- 21 个完整语言文件：九个职业分支名、全部 tooltip、动作栏、禁用提示与死亡消息均逐语言翻译，不再只提供中英文。
- 九个职业分支的附魔书已放入创造模式物品栏的战斗、工具与实用物品、原材料标签页；JEI 为可选兼容，没有 JEI 也能正常运行。
- 冷却与蓄力状态按玩家持久化，重登保留、死亡清空；所有判定服务端权威。
- 无新方块/物品/生物/维度/GUI/技能树/自定义渲染/自定义贴图/自定义音效，零额外强制依赖，适合轻量整合包。

### 2.5 要求

- Minecraft 1.21.1
- NeoForge 21.1.x
- Java 21
- 客户端与服务端都放入本模组 jar（服务端权威；单人必须客户端安装）

### 2.6 已知限制（发布时必须保留）

- 不能拦截其他模组绕过 NeoForge 事件直接改血的治疗；`LivingHealEvent` 禁疗不承诺覆盖所有旁路。
- 默认 `externalHealingMultiplier=0` 下所有外部治疗直接取消；若调高倍率，食物/自然恢复/药水的精细分类依赖调用栈与食物再生窗口，尚未完整实机验证，极端情况下会保守地把窗口内再生药水也禁掉。
- 原版伤害吸收是单一浮点池，多个吸收来源并发时可能互相钳制；已有更高原版吸收时守护者不覆盖。
- 秘术师副箭不继承弓附魔且为近似/期望 50% 基础伤害；实际跳字受原版护甲、取整、暴击随机与无敌帧影响。
- 链术师只对实现原版敌对标记的生物弹跳，不把中立生物/动物/村民/玩家/宠物当作目标。
- 首版不含针对特定伙伴模组的反射兼容层；请用 `#tactical_archetypes:allies` 标签接入。
- **0.2.1 的完整客户端、双人联机、宠物实机录屏与 T14 稳定性验收尚未完成**；本版本定位为预发布测试版。

## 3. English Listing

### 3.1 Tagline

Nine single-level class enchantments: fight, heal, and shield your friends — including your tamed pets.

### 3.2 Pain points

1. Vanilla enchantments mostly stack stats; few ask you to choose a role with a real trade-off.
2. Playing support in co-op often means throwing potions, and pets rarely feel like real support targets.
3. You want role-defining enchantments without extra libraries, blocks, GUIs, or custom client rendering.

### 3.3 Features

- **Soloblade** (chest): up to +40% attack speed while injured; melee hits heal 8% of actual damage (max 4 HP). Cannot receive external healing, including food and natural regeneration; only attacking restores health.
- **Liberator** (chest): gain 1 stack per second up to 20. Your next melee hit consumes all stacks and enters a 10-second liberation state: +10% melee damage per stack (up to +200%). The triggering hit is not boosted and no stacks build during liberation.
- **Phalanx Caster** (chest): 40% damage reduction while sneaking; sneaking melee hits release a 3.5-block burst for 4 HP with a 3-second cooldown. It never hurts players, pets, allies, villagers or neutral animals.
- **Reaper** (chest): melee hits splash other enemies within 2.5 blocks for 50% of actual damage; restore 1 HP per enemy damaged, counting at most 3 enemies per swing. Also blocks all external healing, including food and natural regeneration.
- **Incantation Medic** (chest): melee hits heal the most wounded ally within 8 blocks for 15% of actual damage (max 4 HP). Never heals the wearer; no cooldown is consumed when no ally needs healing. Cooldown 0.3s.
- **Swordmaster** (sword): sword melee hits that leave the target alive trigger a second strike for 50% of actual damage. The follow-up is independently tagged, cannot recurse, costs no extra durability, and does not occur if the first hit kills.
- **Mystic Caster** (bow): drawing a bow gains 1 stack per second up to 3. Releasing fires one extra arrow per stack for 50% of the main arrow's base damage. Extra arrows consume no ammo, cannot be picked up, and do not inherit Infinity, Flame, Punch and similar enchantments. Exclusive with Chain Caster on bows.
- **Chain Caster** (bow, crossbow): ranged hits bounce to up to 2 additional enemies within 4 blocks, each hop dealing 85% of the previous hit's actual damage plus a 10-tick Slow I. Per-player cooldown 0.5s.
- **Guardian** (shield): a successful block grants 4 HP of damage absorption for 6 seconds to you and allies within 8 blocks, including tamed pets and tagged partners. Cooldown 10s; absorption only, no healing; stronger existing absorption is not overwritten.

### 3.4 More

- All nine are single-level, non-treasure enchantments added to the vanilla `#minecraft:non_treasure` pool (enchanting table and enchanted books, villagers, fishing, random loot).
- Five chest archetypes are mutually exclusive (`chest_archetype`); Mystic Caster and Chain Caster are mutually exclusive on bows (`ranged_caster`). Cross-slot combinations and vanilla enchantments work normally.
- Allied-player policies: `SMART`, `ALL_PLAYERS`, `TEAM_ONLY`, `PETS_ONLY`; tamed vanilla pets and generic `OwnableEntity` owners are supported, with `#tactical_archetypes:allies` as a datapack fallback.
- Every value, cooldown, radius and per-enchantment toggle lives in `config/tactical_archetypes-common.toml`. Cooldowns and charge states persist across logout and clear on death.
- 21 complete locale files: names, every tooltip line, the action bar, the disabled notice and all four death messages are localized.
- All nine archetype enchanted books are listed in the Combat, Tools & Utilities and Ingredients creative tabs; JEI is supported optionally and is not required.
- Server-authoritative logic, vanilla particles and sounds only; no blocks, items, mobs, dimensions, GUI, skill tree, custom models, textures or audio, and no required dependencies besides NeoForge/Minecraft.

### 3.5 Requirements

- Minecraft 1.21.1, NeoForge 21.1.x, Java 21. Install on both client and server (single-player needs the client mod).

### 3.6 Known limitations

- Direct health writes from other mods that bypass NeoForge heal events cannot be intercepted.
- With `externalHealingMultiplier > 0`, separating food/natural regeneration from potion healing relies on call-stack inspection and a food-regeneration window; this advanced path has not been fully validated in a live client and may conservatively block regeneration potions inside the window.
- Vanilla absorption is a single float pool; concurrent absorption sources may clamp each other. Guardian never overwrites stronger existing absorption.
- Mystic Caster extra arrows are normal arrows with no weapon enchantment inheritance; their 50% ratio is based on the main arrow's base damage and actual displayed damage can vary with armor, rounding, critical rolls and invulnerability frames.
- Chain Caster only bounces to hostile entities carrying the vanilla `Enemy` marker.
- **Version 0.2.1 is a pre-release test build: full client verification, two-player testing, pet gameplay recordings and T14 stability acceptance are still pending.**

## 4. 截图 / GIF 素材计划（尚未录制）

| 素材编号 | 内容 | 用途 |
|---|---|---|
| S01 | 中文 tooltip 展示武者与收割者的固定禁疗句 | 主图/说明“代价明确” |
| S02 | 解放者 5/20 层微光与解放金红纹路对比 | GIF 首选 |
| S03 | 秘术师拉弓动作栏 `●●○` 与 3 支副箭齐射 | GIF |
| S04 | 阵法术师蓝色潜行符文环与爆发冲击 | GIF |
| S05 | 剑豪两次伤害跳字同屏 | GIF |
| S06 | 收割者暗红环形斩击与多目标回血心形粒子 | GIF |
| S07 | 链术师从主目标到两个弹跳目标的链状电光 | GIF |
| S08 | 双人：一人攻击、另一人获咒愈师治疗（绿金连线） | 联机卖点 |
| S09 | 单人+宠物：咒愈师治疗驯服狼；守护者给主人与宠物同时套盾 | 宠物友好卖点 |
| S10 | 配置界面/common toml 与九个 enabled 开关 | 可配置性证明 |

建议 0.2.1 发布时至少提供 S01–S09；在完成 `docs/manual-test-checklist.md` 的实机验证前不得上传带“verified in-game”字样的宣传文案。

## 5. 版本说明

见 [CHANGELOG.md](../CHANGELOG.md)。0.2.1 为预发布测试版，许可证与最终发布渠道待项目所有者确认。
