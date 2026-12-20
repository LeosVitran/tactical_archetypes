# 验证报告 — Tactical Archetypes 0.2.1

> 结论先行：**构建成功；109 个 JUnit 5 测试与 13 个专用服务端 GameTest 全部通过**。完整客户端、双人联机、宠物实机录屏、JEI 客户端界面与人工 T01–T14 验收**尚未执行**，本报告不把它们计为通过。

## 1. 环境与命令

| 项 | 值 |
|---|---|
| Minecraft | 1.21.1 |
| NeoForge | 21.1.249 |
| Java | 21（本机 `21.0.8`） |
| ModDev Gradle 插件 | 2.0.144 |
| Gradle wrapper | 9.2.1 |
| 构建方式 | `.\gradlew.bat build --console=plain` |
| GameTest | `.\gradlew.bat runGameTestServer --console=plain`（`run/eula.txt` 已设 `eula=true`） |
| 本机 `GRADLE_USER_HOME` | `D:\game\mod\rougemc\tactical-archetypes\.gradle-user-home` |

最终干净构建与测试的原始日志位于 [docs/logs/unit-build.log](logs/unit-build.log)、[docs/logs/junit-summary.txt](logs/junit-summary.txt)；GameTest 服务端原始日志与摘要位于 [docs/logs/gametest-server.log](logs/gametest-server.log)、[docs/logs/gametest-summary.txt](logs/gametest-summary.txt)。

## 2. JUnit 结果

`.\gradlew.bat build`：**BUILD SUCCESSFUL**。  
`build/test-results/test/TEST-*.xml` 汇总：**12 个测试套件，109 个测试，0 failures，0 errors，0 skipped**。

| 测试类 | 用例数 | 覆盖 |
|---|---:|---|
| `SmokeTest` | 2 | mod id/版本/@Mod 注解 |
| `ConfigSpecTest` | 2 | 47 个配置键存在、默认值 |
| `ArchetypeMathTest` | 12 | 武者攻速/回血公式、秘术师层数、阵纹倍率、收割者计数、链术师衰减、秒→tick 等 |
| `LiberatorClockTest` | 14 | 20 层蓄力、触发、默认 200 tick、显式 600 tick 通用路径、期间不涨层、结束清零重蓄、0 层命中只重置计时 |
| `HealSourceClassifierTest` | 13 | 自然恢复/食物/再生效果/其他模组治疗分类；倍率 0 与 0.5；食物永久 0 |
| `AllyRulesTest` | 14 | 四种策略 × 同队/他队/无队/自己、宠物/标签/村民/创造/旁观/死亡/受伤/禁疗 |
| `EnchantmentDataFilesTest` | 7 | 9 个附魔 JSON 字段、权重、槽位、互斥、物品标签、4 个伤害类型、6 个伤害类型标签、非宝藏池 |
| `LangParityTest` | 7 | 21 个 locale 各 43 键完全一致、无空白/原始键回退、占位符与字面 % 一致、职业分支名检查、旧公开名清理、武者/收割者禁疗句逐语言同步 |
| `SecondSliceMathTest` | 10 | 秘术师层数阈值/每层可配 1.0 或 2.0 秒、阵纹减伤/爆发、收割者回血与溅射等 |
| `ChainRulesTest` | 8 | 弹跳选择、距离并列、未命中排除、0.85 衰减、最多额外 2 跳 |
| `IncantationRulesTest` | 9 | 最低生命比例、距离/ID 并列、治疗上限、0.3s 冷却、排除自己/禁疗/满血 |
| `GuardianRulesTest` | 11 | 不叠加、不覆盖更高吸收、granted 份额、到期/移除/占位记录 |

> 用例数来自最终 `TEST-*.xml` 汇总；`ArchetypeMathTest` 在第二切片追加过断言，总计以 109 为准。

## 3. 专用服务端 GameTest 结果

运行日志关键行：

```text
========= 13 GAME TESTS COMPLETE IN ... ms ======================
All 13 required tests passed :)
```

测试类：`com.tacticalarchetypes.gametest.ArchetypeGameTests`，使用真实 `ServerLevel`、动态附魔注册表、数据包标签与原版事件管线（`LivingEntity#hurt`），不是纯函数模拟。GameTest 类与测试结构模板仅用于开发运行，已从发布 jar 排除。

| GameTest | 实际断言 | 对应验收 |
|---|---|---|
| `enchantmentsLoadWithCorrectSchemaAndPools` | 9 个附魔可由动态注册表取得、全部单等级、权重正确；五胸甲两两不兼容；弓上秘术师/链术师不兼容；跨槽位兼容；槽位支持/排除；9 个都在附魔台候选池且 30 级附魔书结果中可得 | T01、T02 |
| `enchantedBooksArePresentInCreativeTabContents` | 实际重建 Combat、Tools & Utilities、Ingredients 三个创造标签页：九个职业分支附魔书在每个标签页的父页与搜索页均存在（共 3×2 套可见性断言），且构建过程没有重复条目异常 | 创造物品栏 / JEI 前置 |
| `mushaAttackSpeedHealsOnHitAndBlocksExternalHealing` | 10/20 HP 时临时攻速为 +40%（基础×1.4）；对 0 护甲僵尸造成 10 实际伤害回 0.8 HP；外部 `heal(2)` 被取消 | T03 |
| `mysticReleaseSpawnsExtraArrowsWithoutAmmoCost` | 19 tick 松弦不出副箭；60 tick 松弦出 3 支标记副箭；每支基础伤害 1.0（原版 2.0 的 50%）；`getWeaponItem()==null`；不可拾取；背包箭数仍为 10 | T05（事件级） |
| `phalanxSneakReductionAndBurstCooldown` | 潜行时护甲后的 10 HP 伤害经处理器变为 6 HP；潜行近战触发爆发：主目标（存活）再受 4 HP、邻近僵尸受 4 HP；冷却期内第二次命中不再爆发 | T06 |
| `swordmasterFollowUpOnlyWithEnchantedSwordAndNotOnKill` | 附魔钻石剑命中 10 实际伤害后目标再掉 5 HP；钻石斧只掉 10；5 HP 目标被首段击杀后无二段 | T07 |
| `reaperSplashesFiveEnemiesButHealsAtMostThreeTimes` | 主目标 10 伤害，4 个邻近僵尸各受 5 HP 溅射（实际伤害 50%）；共 5 个敌人但只回 3 HP（10→13）；带禁疗且外部 `heal(2)` 无效 | T08 |
| `incantationNeverHealsSelfWithoutAllies` | 无友方时攻击敌人：自己仍 10 HP；不进入冷却 | T10 |
| `incantationHealsWoundedOwnedPetButNotSelf` | 已驯服且受伤的狼（主人=施法者）获 1.5 HP 治疗；施法者自己仍 10 HP；冷却开始 | T10、T12（宠物归属路径） |
| `liberatorChargesTriggersAndBoostsFollowingHits` | 400 tick 后 20 层；触发击（10 伤害）不加成、目标 40→30；解放剩余 200 tick、bonus 2.0；下一击 5 伤害变 15；200 tick 后结束、层数归零；再 20 tick 恢复 1 层 | T04 |
| `chainBouncesTwiceWithDecaySlowAndCooldown` | 真实 `AbstractArrow` 命中 10：主目标 30→20；第一跳 30→21.5（8.5 = 85%）；第二跳 30→22.775（7.225 = 85%×85%）；两目标均带缓慢；冷却 >0 | T09 |
| `guardianBlockGrantsAbsorptionWithoutHealing` | 真实 `LivingShieldBlockEvent`（原始格挡=true）触发后冷却=200 tick、排程 pending=1、事件内吸收仍为 0；2 tick 后吸收=4、生命仍 20、无原版 ABSORPTION 效果 | T11 |
| `guardianAbsorptionExpiresAfterSixSeconds` | 发放后吸收=4；约 6 秒（120 tick）后吸收=0 且 `MAX_ABSORPTION` 瞬态修饰符已移除 | T11 |

未被上述 GameTest 直接覆盖、仅由 JUnit/静态测试覆盖的部分，在下一节明确列出，避免把自动化结果外推为实机通过。

**JEI 兼容验证边界**：工程以 `compileOnly` 对照 JEI 19.56.0.439 API 编译通过；JEI 依赖在 `neoforge.mods.toml` 中为 `optional`。专用服务端在未安装 JEI 的情况下 13 个 GameTest 全绿，说明无 JEI 环境不会误加载插件类。JEI 客户端物品列表与补缺插件效果未在图形客户端目检，列为未验证。

## 4. T01–T14 对照

| 编号 | 自动化证据 | 状态 / 尚缺人工项 |
|---|---|---|
| T01 数据加载 | 数据 JSON/标签/语言静态测试；GameTest 动态注册表与附魔台候选池 | **自动化通过**；`/enchant` 命令、附魔台 GUI 点选与铁砧 GUI 操作 **未人工验证** |
| T02 互斥/槽位 | 数据测试 + GameTest 兼容性/槽位/原版共存 API | **自动化通过**；GUI 内五选一/弓互斥/铁砧实际拒绝 **未人工验证** |
| T03 武者 | JUnit 分类器/公式 + GameTest 攻速、回血、外部治疗取消 | **核心自动化通过**；真实进食（普通食物/金苹果/谜之炖菜）仍回饥饿不回血、饱食自然恢复、倍率 0.5 时药水 vs 金苹果分类 **未实机验证** |
| T04 解放者 | `LiberatorClockTest` + GameTest 触发/增伤/结束/重蓄 | **核心自动化通过**；退出重进保留剩余时间、死亡清空与粒子等级 **未实机验证** |
| T05 秘术师 | 层数阈值单测 + GameTest 松弦生成副箭/不耗箭/无附魔继承 | **事件级自动化通过**；真实拉弓、动作栏、切物品取消、力量/无限/火矢共存与副箭实际伤害分布 **未实机验证** |
| T06 阵法术师 | 公式单测 + GameTest 减伤/范围爆发/冷却 | **核心自动化通过**；潜行在真实护甲、吸收盾、其他模组减伤叠加下的数值与粒子 **未实机验证** |
| T07 剑豪 | 比例单测 + GameTest 二段/斧不触发/首杀不出二段 | **核心自动化通过**；真实玩家攻击链路、耐久不变、两次跳字 **未实机验证** |
| T08 收割者 | 计数/比例单测 + GameTest 多目标溅射/回血上限/禁疗 | **核心自动化通过**；真实食物/再生食物/自然恢复的固定禁疗 **未实机验证** |
| T09 链术师 | `ChainRulesTest` + GameTest 两跳衰减/缓慢/冷却 | **核心自动化通过**；真实弓与弩射击、0.5 秒 CD 时间流逝、不伤友方/村民/宠物的实机场景 **未实机验证** |
| T10 咒愈师 | `IncantationRulesTest` + GameTest 无友方不自奶、驯服宠物获治疗 | **核心自动化通过**；双人血量比例最低选择、同队友/不同队/创造/旁观、连线粒子与 0.3 秒 CD **未实机验证** |
| T11 守护者 | `GuardianRulesTest` + GameTest 延迟发放/仅吸收/到期移除 | **核心自动化通过**；真实举盾格挡（含方向、穿透、部分格挡）、宠物/队友/禁疗者获盾、10 秒 CD 内不刷新、已有更高吸收不覆盖 **未实机验证** |
| T12 友方策略 | `AllyRulesTest` 全矩阵 | **纯策略矩阵通过**；四种策略在真实计分板队伍/双人/宠物/allies 数据包下的运行时行为 **未实机验证**；GameTest 覆盖了驯服宠物主人匹配 |
| T13 持久化 | `LiberatorClockTest`、状态/配置/字段单测 | **状态机与数据形状通过**；实际退出重进/死亡重生/换维度后冷却、层数、解放剩余时间与临时修饰符清理 **未实机验证** |
| T14 稳定性 | 构建、109 JUnit、13 GameTest 通过 | **完整专用服务端 + 双人客户端 + 宠物实机未执行**；JEI 界面未目检；10 人 + 50 宠压力/无刷屏日志 **未执行** |

## 5. 任务书 §8.2 人工验收状态

| 项 | 状态 |
|---|---|
| 完整客户端实机；9 个附魔各录 10–20 秒片段 | **未执行，待录制**（清单见 `docs/manual-test-checklist.md`） |
| 双人联机：一人攻击/举盾、另一人获治疗/护盾；断线重连冷却正确 | **未执行** |
| 单人带宠物：咒愈师奶宠物不自奶；守护者给自己和宠物盾 | **未执行完整客户端**；GameTest 已验证咒愈师对已驯服狼的 1.5 HP 治疗与守护者给自己的吸收；守护者对宠物的运行时实机未做 |
| 可选伙伴模组识别 / 实体标签兜底 | **未装该伙伴模组**；标签兜底路径由代码与单测覆盖，真实数据包追加待人工验证 |
| 九场景录屏/截图、上架素材 | **未录制**，仅有截图/GIF 计划草案 |

## 6. 日志索引

- `docs/logs/unit-build.log`：最终 `clean build --console=plain` 的 Gradle 输出。
- `docs/logs/junit-summary.txt`：由 `build/test-results/test/TEST-*.xml` 汇总的套件/用例/失败数。
- `docs/logs/gametest-server.log`：专用 GameTest 服务端完整日志（由 `run/logs/latest.log` 复制）。
- `docs/logs/gametest-summary.txt`：GameTest 关键结果行。

> 日志中的 `Couldn't open current thread, error = 5`、WMI COM 警告与 netty epoll 排除是本机 Windows 沙箱/Gradle 文件监视器噪声，不影响 `BUILD SUCCESSFUL` 与测试退出码。
