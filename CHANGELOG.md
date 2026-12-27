# Changelog

所有日期以任务书记录日期为准；数值默认值变更必须在本文件登记。

## 0.3.0 — 明日方舟风格 3D 视效全面重制与客户端 VFX 配置

### 新增与重制

- **双层强反差 3D VFX 渲染管线（`TaRenderTypes` / `VfxPrimitives`）**：
  - 保留原有加色发光层（`additiveGlow`），新增标准 Alpha 透明暗底层（`translucentBase` / `solidTranslucent`），按「先全部暗墨/实色底层，后全部高光层」两阶段严格冲刷，大幅提升白天高光环境下的轮廓锐度与反差感；
  - 从 `VfxRenderer` 拆分出 `VfxPrimitives`，新增 **3D 立体源石八面体 (`drawOctahedron`)**、**3D 尖锐晶体光棘 (`drawCrystalSpike`)**、**程序化扫掠刀光弧带 (`drawArcRibbon`)**、**弧形六边形悬浮战术护板 (`drawCurvedPanel`)** 与快起慢收节奏曲线。
- **客户端本地碎屑子系统（`VfxDebris` / `VfxManager`）**：
  - 收到服务端 `VfxPayload` 时在客户端本地派生源石菱晶（`RHOMBUS`）、医疗 `+` 十字（`CROSS`）、刀气火花（`SPARK`）与上升余烬（`EMBER`），零额外网络带宽，池上限 384。
- **12 张原创方舟风 256×256 抗锯齿 VFX 贴图**：
  - 彻底替换西幻六芒星与柔光月牙：新增工业刻度外环 `tactical_circle_outer`、源石菱阵内环 `tactical_circle_inner`、暗墨刀影 `slash_shadow`、源石菱晶 `rhombus_crystal`、医疗 `+` 十字 `heal_cross`、技能就绪双菱标 `ready_diamond`，并重绘硬边飞白刀光 `slash_arc`、硬边冲击环 `shockwave_ring`、横向拉丝星芒 `flare_orb`、紧凑光束 `beam_glow` 与干练六边形蜂巢 `shield_hex`。
- **九大职阶 3D 特效全面升级**：
  - **解放者**：取消 4 根垂直光柱，改为头顶金色双菱就绪标、爆发贴地黑金/白金耀光弧形波、持续期绕身 3D 金色八面体，以及爆发挥击时的巨大白金横向弧形大剑气；
  - **剑豪**：改为「赤霄」风赤红/白金配色，升级为严格分时差（2~3 tick 错峰）两段暗墨+亮刃交错居合斩与交叉横向拉丝星芒；
  - **阵法术师**：潜行时为反向旋转工业刻度双环 + 4 枚公转 3D 蓝青八面体；爆发时铺开精准 AOE 源石阵列 + 7 根错落刺出的 3D 蓝白晶体光棘；
  - **秘术师**：拉弓头顶悬浮 1~3 枚真实 3D 旋转青蓝源石八面体；齐射展开垂直源石菱形光门，箭矢带暗蓝底+亮青白核尾迹；
  - **武者**：深黑墨影+绯红狂气双层升腾丝带、残血急促碎焰与吸血红黑斜斩回抽血丝；
  - **收割者**：黑紫暗影+猩红锐刃巨型扇形镰弧与魂丝回血微标；
  - **链术师**：3 层暗紫/亮紫青/白核电弧 + 1~2 条分叉支电弧 + 落点 3D 紫电八面体节点；新增 `CHAIN_SLOW_MARK` 为受减速目标套上旋转紫电停顿菱框；
  - **咒愈师**：保留翠绿金双螺旋连线，去掉六芒星和大光柱，改为医疗刻度地环 + 上升翠绿 `+` 十字；
  - **守护者**：新增 `GUARDIAN_BLOCK_WALL` 格挡瞬间盾前六边形金白能量盾壁与 8 格战术扫描脉冲；受盾状态由短暂全罩闪现优雅收束为脚下刻度环 + 3 块绕身公转的弧形六边形悬浮护板（不挡第一人称视野）。
- **客户端独立配置 `TaClientConfig`（`tactical_archetypes-client.toml`）**：
  - 提供 `vfx.enabled`（总开关）、`vfx.intensity`（0.2..1.5 亮度倍率）、`vfx.debrisEnabled`（本地碎屑开关）、`vfx.firstPersonSelfAlpha`（第一人称自身环绕透明度衰减，默认 0.55）、`vfx.shaderCompatMode`（光影渲染目标兼容模式）。
- 网络协议版本升至 `"2"`（新增 `CHAIN_SLOW_MARK` 与 `GUARDIAN_BLOCK_WALL`）；版本号升至 `0.3.0`。
- 新增客户端管线单测 `VfxClientSpecTest`，校验客户端配置默认值、全部 12 张 VFX 贴图 PNG 存在性、`VfxType` 往返映射及节奏缓动曲线。

### 验证

- JUnit 5：**116 / 116** 全部通过（含新增的 4 项 `VfxClientSpecTest`）；
- 专用服务端 GameTest：**15 / 15** 全部通过，确认客户端配置、双层渲染管线与碎屑子系统在专用服务端零类加载风险；
- 构建产物：`build/libs/tactical_archetypes-0.3.0.jar`。

## 0.2.1 — 附魔书进入创造模式物品栏与可选 JEI 兼容（预发布）

### 修复与新增

- 新增 `CreativeTabContributor`，在 `BuildCreativeModeTabContentsEvent` 中把九个职业分支的附魔书显式加入：
  - **Combat**（战斗）
  - **Tools & Utilities**（工具与实用物品）
  - **Ingredients**（原材料）
- 每本附魔书都使用原版 `EnchantedBookItem.createForEnchantment(...)` 生成，带正确的 `minecraft:stored_enchantments` 数据；不新增自定义物品。插入前检查父页签与搜索页签是否已有同 Stack，避免与 Ingredients 的原版自动生成重复。
- 新增可选 JEI 兼容 `TacticalArchetypesJeiPlugin`（`@JeiPlugin`，UID `tactical_archetypes:jei`）：
  - 对照 JEI `19.56.0.439` API 以 `compileOnly` 编译，不把 JEI 打进 jar，也不是强制依赖；
  - JEI 运行时可用后读取其现有物品原料，只补加缺少的职业分支附魔书，不重复添加已有条目；
  - `neoforge.mods.toml` 增加 `modId="jei" type="optional" side="CLIENT"` 依赖声明。
- `gradle.properties` 增加 `jei_version=19.56.0.439`，`build.gradle` 增加 BlameJared Maven 仓库与 `compileOnly` 依赖。
- 新增/扩展 GameTest `enchantedBooksArePresentInCreativeTabContents`：对 Combat、Tools & Utilities、Ingredients 三个标签页实际执行 `CreativeTab.createContents`，确认九个附魔书在父页和搜索页均存在；GameTest 总数由 12 增至 **13**，全部通过。
- 专用服务端在不安装 JEI 的情况下运行 13 个 GameTest 全部通过，确认可选插件不会在无 JEI 环境触发类加载错误。
- 版本号升至 `0.2.1`；README、上架文案、人工验收清单、验证报告同步更新。

### 说明与未验证项

- JEI 19.x 本身会读取创造标签页的附魔书并由内置 `EnchantedBookSubtypeInterpreter` 区分变体；本模组先确保九本书进入创造标签页，再以可选插件做一次幂等补缺。JEI 的客户端物品列表界面未在本环境启动图形客户端目检，需在真实客户端装 JEI 后确认。
- 其余实机项（双人联机、宠物、录屏、T14 压力）仍未执行；本机无 `git`。

## 0.2.0 — 职业分支命名与多语种补全（预发布）

### 变更

- 按项目所有者要求，九个附魔的玩家可见名称改为《明日方舟》职业分支划分，内部 id、配置分组、数据目录、命令与存档字段保持不变：
  - 中文：武者、解放者、秘术师、阵法术师、剑豪、收割者、链术师、咒愈师、守护者；
  - 英文：Soloblade、Liberator、Mystic Caster、Phalanx Caster、Swordmaster、Reaper、Chain Caster、Incantation Medic、Guardian。
- 0.1.0 的九个旧公开名称全部从语言文件与公开文档中移除；`LangParityTest` 增加旧名清理检查。
- 新增 19 个语言文件，连同原有 `en_us`、`zh_cn` 共 **21 个完整 locale**（每个 43 键）：
  `zh_tw`、`ja_jp`、`ko_kr`、`de_de`、`fr_fr`、`es_es`、`es_mx`、`pt_br`、`ru_ru`、`uk_ua`、`pl_pl`、`it_it`、`nl_nl`、`sv_se`、`tr_tr`、`id_id`、`vi_vn`、`th_th`、`ar_sa`。
- 所有 locale 均翻译：9 个职业分支名、全部 31 条效果 tooltip（含武者/收割者逐语言同步的禁疗说明）、禁用提示、动作栏格式、4 条死亡消息。
- `LangParityTest` 升级为多语种健壮性测试：逐 locale 检查键集合、非空、非原始键回退、占位符与字面 `%` 转义、动作栏/死亡消息占位符、名称存在性与旧名称清理。
- 版本号升至 `0.2.0`；README、上架文案、验证报告与人工验收清单同步更新。

### 命名与合规说明

- 当前名称来自第三方作品《明日方舟》的职业分支体系；本模组不是官方联动，也未使用官方 Logo、立绘、职业图标、语音、音乐或技能名。公开发布/商业分发前请项目所有者自行确认名称使用权限；私人使用与内部整合包不受本节限制。
- 0.1.0 的 Modrinth 旧名称查重记录已作废，不再适用于 0.2.0 名称；详见 `docs/naming-check.md`。
- 除英语、简体中文外，新增语言为本次工程编写的人工翻译，尚未经过母语者逐条审校，正式公开发布前建议复核。

### 验证

- JUnit 5：109 个测试全部通过（含升级后的多语种 `LangParityTest`）；
- 专用服务端 GameTest：12 个真实运行时测试全部通过（逻辑与内部 id 未变）；
- 发布 jar：`build/libs/tactical_archetypes-0.2.0.jar`，含 21 份语言文件。

### 仍未完成

- 完整客户端、双人联机、宠物实机录屏、T14 压力与 `/enchant`/附魔台/铁砧 GUI 人工验收仍未执行；
- 本机无 `git`，版本控制历史未生成。

## 0.1.0 — 首个可测试版本（预发布）

### 新增

- Minecraft 1.21.1 / NeoForge 21.1.x / Java 21 独立工程，mod id `tactical_archetypes`，包名 `com.tacticalarchetypes`，无强制额外依赖。
- 九个单等级数据驱动附魔：
  - 胸甲：Crimson Toll / 赤血偿（`musha`）、Shacklebreak / 裂枷（`liberator`）、Sigilward / 阵纹壁垒（`phalanx`）、Gravebloom / 墓华（`reaper`）、Succor Verse / 慰语（`incantation`）；
  - 剑：Twinsever / 回锋（`swordmaster`）；
  - 弓：Runerain / 符雨（`mystic`）；
  - 弓、弩：Arcskip / 弧跃（`chain`）；
  - 盾牌：Wardgift / 赐佑（`guardian`）。
- 胸甲五选一互斥组 `chest_archetype`、弓上 `ranged_caster` 互斥组；所有附魔非宝藏并加入 `#minecraft:non_treasure`，进入原版附魔台、村民交易、钓鱼与随机战利品池。
- 公共内核：真实伤害台账（扣除吸收与过量伤害）、独立二段伤害类型及 `bypasses_*` 标签、内部治疗通道、`LivingHealEvent` 禁疗拦截（食物/自然恢复永久禁用）、友方策略 `SMART / ALL_PLAYERS / TEAM_ONLY / PETS_ONLY`、原版宠物与通用主人接口识别、实体类型标签 `#tactical_archetypes:allies` 兜底。
- 玩家持久化状态：九字段 Attachment（裂枷层数/计时/剩余解放时间/锁定增伤、阵纹壁垒/弧跃/慰语/赐佑冷却、食物再生窗口）；死亡清空、重登保留、卸甲/禁用清理。
- 47 个 COMMON 配置键：总开关、九附魔独立开关、友方策略/半径/宠物开关、各附魔数值与冷却/半径/上限。
- 完整中英文语言文件（各 43 键，键集合与占位符严格一致）与物品 tooltip：九个附魔名、效果、代价/互斥说明；赤血偿与墓华明确写出无法接受外部治疗（含食物与自然恢复），只能靠攻击回复。
- 原版粒子/音效反馈：暗红残影、金红解放纹路、青蓝符雨符文与动作栏 `●●○`、蓝色潜行符文环与爆发冲击、回锋独立斩击、墓华暗红环与心形粒子、弧跃链状电光与小音量雷鸣、慰语绿金连线、赐佑金蓝光环。
- 109 个 JUnit 5 单元测试与 12 个专用服务端 GameTest，覆盖公式、状态机、分类器、友方矩阵、配置默认项、数据/标签/双语结构以及真实事件管线下的九附魔主要行为。
- 玩家向 `README.md`、验证报告、人工验收清单、上架文案草稿、命名查重记录与测试日志。

### 口径与修正记录

- **符雨每层所需秒数**：任务书 E03/T05 写 1 秒，§6 配置表写 2 秒。本版本按验收口径默认 `1.0` 秒（20 tick），配置键 `mystic.secondsPerStack` 可调；未静默采用 2 秒。
- **裂枷解放持续时间**：任务书“10 秒”，默认 `liberationSeconds = 10.0` → `round(10 × 20) = 200 tick`。方案草稿中“600 tick”为笔误，已修正并由测试锁定；若手动配置为 30 秒则自然为 600 tick。
- **友方共享半径**：`allies.radius` 默认 8.0，配置范围收紧为 1.0–8.0，遵守事件触发时扫描范围不超过 8 格。
- **赐佑发放时机**：在 `LivingShieldBlockEvent` 中只占冷却与排队，实际护盾在本次伤害结算后的 `ServerTickEvent.Post` 发放，防止新盾被本次格挡伤害先吃掉。
- **符雨额外箭**：由 `ArrowLooseEvent` 直接生成普通箭，不经过原版弹药消耗与附魔继承管线；伤害取“主箭基础伤害（含力量等无条件基础增伤）× 配置比例”，默认 50%，并复制满蓄力暴击标记；不继承无限、火矢、冲击、穿透、多重射击等。

### 构建环境说明

- 本工作区沙箱不能写用户目录，构建需设置 `GRADLE_USER_HOME` 指向工程内 `.gradle-user-home`（已在 `.gitignore` 中，不进入发布物）。
- ModDev 配置为 `disableRecompilation = true`，以绕过低完整性令牌下 NFRT `javac` 写入只读 ZipFS 的环境失败；使用原始 NeoForge 补丁编译类，属构建适配。
- 本机没有 `git`，因此“每个附魔至少一次提交”的版本控制项未完成。

### 尚未完成 / 未验证

- 完整客户端、专用服务器 + 双人联机 + 宠物实机的 `T14` 与任务书 §8.2 全部录屏/截图；
- `/enchant` 命令、附魔台/铁砧 GUI 的人工 T01/T02 操作记录；
- `externalHealingMultiplier > 0` 时自然恢复/食物/药水的实机精细分类确认；
- CurseForge 站内精确查重与中文社区查重需发布前人工复核；当前仅完成 Modrinth 搜索 API 的逐名精确查询（均 0 命中，见 `docs/naming-check.md`）；
- 最终许可证与上架渠道由项目所有者确认。
