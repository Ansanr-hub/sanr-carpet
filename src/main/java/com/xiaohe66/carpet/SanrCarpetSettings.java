package com.xiaohe66.carpet;

import carpet.api.settings.Rule;

/**
 * Sanr Carpet 规则。
 *
 * 规则名统一带 sanr 前缀，避免和已装的 Carpet 附属撞名。
 */
public final class SanrCarpetSettings {

    public static final String CATEGORY = "Sanr";

    /**
     * 只保留搬运相关的 AI：
     * - 移除 AnimalPanic（受惊乱跑）
     * - 移除 LookAtTargetSink / SetEntityLookTargetSometimes（盯着玩家看）
     * - 移除 RandomStroll / DoNothing（闲逛）
     * - 保留 MoveToTargetSink、TransportItemsBetweenContainers
     *   以及 TRANSPORT_ITEMS_COOLDOWN_TICKS —— 这三项是铜傀儡分类机正常工作的必要条件。
     * - 开门（InteractWithDoor）也一并去掉，分类室需要保持通道畅通。
     */
    @Rule(categories = {CATEGORY, "feature", "optimization"})
    public static boolean sanrCopperGolemSimpleAi = false;

    /**
     * 关掉铜傀儡的实体传感器。
     * NearestLivingEntitySensor 每 20 tick 扫描 FOLLOW_RANGE 内所有生物并排序；
     * 精简 AI 后 NEAREST_LIVING_ENTITIES / NEAREST_VISIBLE_LIVING_ENTITIES
     * 没有任何消费者，纯属浪费。HURT_BY 不受影响。
     */
    @Rule(categories = {CATEGORY, "feature", "optimization"})
    public static boolean sanrCopperGolemSkipSensors = false;

    /**
     * 没玩家在附近时完全跳过实体 tick。
     * 220 只分格傀儡即使空闲，物理/移动/碰撞仍在每 tick 跑。
     * 设 N>0：最近的玩家超过 N 格时，IDLE 状态的傀儡整个 tick 都不执行（0 = 关闭）。
     * 只在 IDLE 冻结，避免开箱途中被冻住导致箱子一直处于打开、其它傀儡排队卡死。
     * 代价：玩家离开后分拣停止，回来才恢复（物品会堆在源箱里）。
     */
    @Rule(categories = {CATEGORY, "feature", "optimization"}, options = {"0", "32", "64", "96", "128"})
    public static int sanrCopperGolemActivationRange = 0;

    /**
     * 没东西可搬时完全停算（需 SimpleAi）。
     * 原版找不到可搬目标后会进入 140 tick 冷却，但冷却期间 Brain.tick 仍每 tick 跑。
     * 开启后：冷却期间直接跳过整个 customServerAiStep（AI 开销为 0），
     * 跳过期间按原速手动递减冷却计时（140 tick），所以恢复时间与原版一致。
     * 注意：实体物理（重力/碰撞）仍会 tick，那部分无法跳过，否则会卡在半空。
     */
    @Rule(categories = {CATEGORY, "feature", "optimization"})
    public static boolean sanrCopperGolemSleepWhenIdle = false;

    /**
     * 卡死自救：连续 40 tick 走不到目标就把它标记为不可达并换目标。
     * 原版在"目标不可达但路径未完成"的退化状态下可能反复重试同一个箱子，
     * 表现为傀儡贴着箱子站着不动。默认开启（纯兜底，正常情况不触发）。
     */
    @Rule(categories = {CATEGORY, "feature", "optimization"})
    public static boolean sanrCopperGolemUnstickStalled = true;

    /**
     * 信任导航：路径还在走就不再跑 A* 校验。
     * 原版 hasValidTravellingPath 会 navigation.createPath() 重新寻路，
     * 而 PathNavigation 本身就在维护路径有效性（目标移动超过 2 格才重算）。
     * 开启后：只要当前路径非空且未走完，直接判定目标有效，跳过这次 A*。
     * 路径走完/中断时仍走原版校验，所以不会失去"目标失效"的兜底。
     * 代价：目标中途被堵时，傀儡会先顶着走一小段，等路径结束才重新判定。
     */
    @Rule(categories = {CATEGORY, "feature", "optimization"})
    public static boolean sanrCopperGolemTrustNavigation = false;

    /**
     * 空闲/赶路时隔 tick 运行 Brain（需 SimpleAi）。
     * 傀儡大部分时间处于 IDLE（赶路或等待），此时 Brain.tick 里的交互计时并不在跑，
     * 隔一 tick 跳过不会改变开箱时序（1/9/60 tick 都发生在非 IDLE 状态）。
     * 用实体 id 做奇偶错峰，避免 220 只同 tick 一起算。
     */
    @Rule(categories = {CATEGORY, "feature", "optimization"})
    public static boolean sanrCopperGolemSkipIdleBrainTick = false;

    /**
     * 完全跳过铜傀儡的 Sensing.tick（需 SimpleAi）。
     * Sensing.tick 每 tick 对每个传感器调 updateTargetingConditionRanges：
     * 各 6 次属性读取 + 6 次 TargetingConditions.range()，铜傀儡共 2 个传感器。
     * 精简 AI 后 NEAREST_LIVING_ENTITIES 与 HURT_BY 都没有消费者，
     * 整个 Sensing.tick 可以直接跳过。
     */
    @Rule(categories = {CATEGORY, "feature", "optimization"})
    public static boolean sanrCopperGolemSkipSensing = false;

    /**
     * 已在 IDLE 时跳过每 tick 的 updateActivity（CORE→IDLE 的切换仍放行）。
     * 只在 SimpleAi 开启时生效，避免把傀儡卡在 CORE 不动。
     */
    @Rule(categories = {CATEGORY, "feature", "optimization"})
    public static boolean sanrCopperGolemSkipActivityUpdate = false;

    /**
     * 关掉氧化 / 石化。
     * 分类机里的铜傀儡如果氧化成雕像，分拣就永久停了；
     * 这条规则让它保持当前氧化状态，不推进、不石化。
     */
    @Rule(categories = {CATEGORY, "feature", "survival"})
    public static boolean sanrCopperGolemNoWeathering = false;

    /**
     * 收紧区块扫描范围。
     * 原版用 floorDiv(半径,16)+1，比实际需要多扫一整圈：
     * 半径 16 时 25 个区块 → 实际只需 9 个。搜索结果完全一致。
     */
    @Rule(categories = {CATEGORY, "feature", "optimization"})
    public static boolean sanrCopperGolemTightChunkScan = false;

    /**
     * 跳过「箱子上有没有猫」的实体查询。
     * 铜傀儡每 tick 校验目标箱子都会走一次 getEntitiesOfClass(Cat.class)，
     * 即使世界里没有猫也要查。跳过上方方块遮挡检查不受影响。
     * 代价：猫坐在箱子上时铜傀儡会无视它。
     */
    @Rule(categories = {CATEGORY, "feature", "optimization"})
    public static boolean sanrCopperGolemSkipCatCheck = false;

    /**
     * 目标校验限频（核心优化）。
     * 原版每 tick 都会在 hasValidTarget 里调 hasValidTravellingPath，
     * 后者内部会 navigation.createPath(pos, 1) —— 每只傀儡每 tick 一次 A* 寻路。
     * 傀儡一多，这就是最大的 CPU 开销。
     * 设为 N 表示每 N tick 才校验一次；1 = 原版行为（关闭）。
     * 代价：目标箱子被拆/被堵后最多 N tick 才发现（NPC 会朝空处走一小段）。
     */
    @Rule(categories = {CATEGORY, "feature", "optimization"}, options = {"1", "2", "3", "4", "5", "10"})
    public static int sanrCopperGolemTargetCheckInterval = 1;

    /**
     * 自定义搜索半径的总开关。
     * 关闭时铜傀儡用原版半径 32×8，下面两个数值不生效。
     * 开启后才用 sanrCopperGolemHorizontalRadius / VerticalRadius。
     */
    @Rule(categories = {CATEGORY, "feature", "optimization"})
    public static boolean sanrCopperGolemCustomRadius = false;

    /** 水平搜索半径（默认 16，原版 32）。仅在 CustomRadius 开启时生效。 */
    @Rule(categories = {CATEGORY, "feature", "optimization"}, options = {"8", "12", "16", "24", "32"})
    public static int sanrCopperGolemHorizontalRadius = 16;

    /** 垂直搜索半径（默认 4，原版 8）。仅在 CustomRadius 开启时生效。 */
    @Rule(categories = {CATEGORY, "feature", "optimization"}, options = {"2", "3", "4", "6", "8"})
    public static int sanrCopperGolemVerticalRadius = 4;

    /**
     * 村民 AI 精简（单规则，传感器精简已并入）：只保留交易 + 被僵尸打有反应的活动包。
     *
     * 关键：默认全服不生效！必须先用 /sanrcarpet villagerzone here 把玩家脚下
     * 区块加入白名单，只有白名单区块内的村民才套用精简（见 VillagerZone）。
     *
     * 保留的活动包：
     * - CORE  ：看向/跟随交易玩家、移动、游泳、VillagerPanicTrigger（恐慌触发）
     * - WORK  ：WorkAtPoi 工位工作 → 触发补货 shouldRestock
     * - PANIC ：被僵尸/敌对攻击时逃离（VillagerCalmDown + SetWalkTargetAwayFrom NEAREST_HOSTILE/HURT_BY_ENTITY）
     * 砍掉的活动包：PLAY 玩乐、REST 睡觉、MEET 集会、IDLE 闲逛、
     *              PRE_RAID/RAID 袭击、HIDE 躲藏 —— 与交易无关，全是开销。
     *
     * 同时跳过与这些活动无关、且已无消费者的传感器：
     * NearestLivingEntitySensor / VillagerBabiesSensor / GolemSensor。
     * 保留 PlayerSensor（看向玩家）、SecondaryPoiSensor（工位补货）、
     * HurtBySensor（受击）、VillagerHostilesSensor（僵尸恐慌）—— 后两者是被僵尸打能反应的前提。
     *
     * 村民坐矿车是 passenger/vehicle 物理逻辑，与此无关，不受影响。
     */
    @Rule(categories = {CATEGORY, "feature", "optimization"})
    public static boolean sanrVillagerTradeOnlyAi = false;

    /**
     * 静止村民隔 tick 跑 Brain（需 sanrVillagerTradeOnlyAi + 白名单区块）。
     * Brain.tick = forgetOutdatedMemories + tickSensors + 行为遍历，每 tick 全跑；
     * 交易站村民绝大多数时间静止站着，隔 tick 可省一半 AI 开销。
     * 保底兜底：一旦在交易/受击/有敌对/恐慌/补货中，立刻恢复每 tick，反应零延迟。
     * 用 (tickCount + id) 奇偶错峰，避免整群村民同 tick 一起跳过。
     */
    @Rule(categories = {CATEGORY, "feature", "optimization"})
    public static boolean sanrVillagerIdleBrainTick = false;

    /**
     * 附近没玩家时完全跳过村民整个 tick（需 sanrVillagerTradeOnlyAi + 白名单区块）。
     * 0 = 关闭；N>0 表示 N 格内没玩家就整只村民不 tick（AI + 物理全停，开销归零）。
     * 安全兜底：正在交易 / 坐矿车 / 恐慌中 / 未落地时不冻结。
     * 注意：冻结期间村民不补货、不响应；玩家走近即恢复。
     */
    @Rule(categories = {CATEGORY, "feature", "optimization"},
            options = {"0", "16", "24", "32", "48", "64"})
    public static int sanrVillagerActivationRange = 0;

    /**
     * 刷铁机村民 AI 精简（单规则，独立区块白名单 IronFarmZone）。
     *
     * 刷铁机制：定时检查 wantsToSpawnGolem = LAST_SLEPT 记忆（睡过觉）
     * && 无 GOLEM_DETECTED_RECENTLY（附近没铁傀儡，GolemSensor 写）。与交易/恐慌无关。
     *
     * 默认全服不生效！先用 /sanrcarpet ironfarmzone here 把刷铁机所在区块加入白名单，
     * 只有该区块内村民才精简。与交易站白名单 VillagerZone 完全独立、互不干扰。
     *
     * 保留的活动包：CORE（恐慌触发+移动 sink）、REST（SleepInBed→LAST_SLEPT，刷铁硬条件）、
     *              PANIC（被敌对恐吓的反应，安全项）。
     * 砍掉：WORK、PLAY、MEET、IDLE、PRE_RAID、RAID、HIDE。
     * 跳过传感器：NEAREST_PLAYERS、NEAREST_ITEMS、VILLAGER_BABIES。
     * 保留：GOLEM_DETECTED、NEAREST_LIVING_ENTITIES（GolemSensor 依赖）、NEAREST_BED、
     *      VILLAGER_HOSTILES、HURT_BY、SECONDARY_POIS —— 缺任意一项刷铁都会失效。
     *
     * 适合「村民挤在格子里 + 掠夺者/僵尸恐吓」的刷铁塔：砍掉无效寻路/社交/捡物，
     * 保留睡觉与刷铁判定链路。
     */
    @Rule(categories = {CATEGORY, "feature", "optimization"})
    public static boolean sanrVillagerIronFarmAi = false;

    private SanrCarpetSettings() {
    }


    /**
     * 攻击距离上限（格）。
     * 原版服务端校验 ServerPlayer#isWithinEntityInteractionRange(box, 3.0)，
     * 超出直接丢弃攻击包（表现为打不到、无伤害）。
     * 这里把传入的 3.0 改成配置值。选项为字符串，避免 Carpet 对 double 的处理差异。
     */
    @Rule(categories = {CATEGORY, "feature", "creative"}, options = {"3.0", "4.0", "5.0", "6.0", "8.0"})
    public static String sanrAttackReach = "3.0";

    /**
     * 放宽放置命中点校验。
     * 原版会拒绝命中点偏离目标方块超过 1 格的 UseItemOnPacket
     * （日志：Location ... too far away from hit block），
     * 投影打印机在高延迟下命中点算偏就会触发，表现为"放了又消失"。
     * 开启后用方块中心重建命中点再执行。
     */
    @Rule(categories = {CATEGORY, "feature", "creative"})
    public static boolean sanrRelaxPlaceReach = false;

    /** 攻击距离的 double 形式。 */
    public static double attackReach() {
        try {
            double value = Double.parseDouble(sanrAttackReach);
            return Math.max(3.0D, Math.min(16.0D, value));
        } catch (NumberFormatException ignored) {
            return 3.0D;
        }
    }


    /**
     * 禁用猪人增援。
     * 原版里打一只猪人，PiglinAi 会把愤怒广播给附近（broadcastAngerTarget），
     * 若开启 universalAnger 还会广播整个维度（broadcastUniversalAnger）；
     * 开箱/挖箱子也会触发 angerNearbyPiglins。
     * 开启后只让被打的猪人自己愤怒，其他猪人不参与。
     */
    @Rule(categories = {CATEGORY, "feature"})
    public static boolean sanrDisablePiglinReinforcement = false;


    /**
     * 禁用幼年猪灵 / 幼年僵尸猪灵的自然生成。
     * 成年猪灵照常刷新；刷怪蛋和 /summon 也不受影响。
     */
    @Rule(categories = {CATEGORY, "feature"})
    public static boolean sanrDisablePiglinSpawning = false;


    /**
     * 猪灵 / 僵尸猪灵不掉腐肉。
     * 只拦腐肉这一项，金粒、金锭等其它掉落物保留。
     */
    @Rule(categories = {CATEGORY, "feature"})
    public static boolean sanrDisablePiglinRottenFlesh = false;


    /**
     * 猪灵 / 僵尸猪灵死亡时不掉装备（剑、矛、弩、盔甲等）。
     * 不影响腐肉、金粒等普通战利品。
     */
    @Rule(categories = {CATEGORY, "feature"})
    public static boolean sanrDisablePiglinEquipmentDrops = false;


    /**
     * 猪人塔 tick 精简：附近没玩家时跳过猪人 tick。
     * 0 = 关闭；N > 0 表示 N 格内没玩家就冻结落地且未战斗的猪人。
     * 战斗/掉落中的猪人不冻结，避免卡住塔内流程。
     */
    @Rule(categories = {CATEGORY, "feature", "optimization"},
            options = {"0", "16", "24", "32", "48", "64", "96"})
    public static int sanrPiglinActivationRange = 0;


    /**
     * 猪人 AI 轮询配额：每 N tick 才让一只猪人完整跑一次 AI。
     * 只跳 AI（aiStep），物理与船/水流照常，适合猪人贴脸、全在激活范围内的紧凑塔。
     * 0 = 关闭；2~32 = 每 N 只分摊。战斗/下落中的猪人不参与轮询。
     */
    @Rule(categories = {CATEGORY, "feature", "optimization"},
            options = {"0", "2", "4", "8", "16", "32"})
    public static int sanrPiglinAiBudget = 0;


    /**
     * 猪人雕像模式：完全跳过猪人 AI，只保留物理（船/水流/重力）和死亡掉落。
     * 猪人不会感知、寻路、攻击、捡东西；被打死照样掉战利品。
     * 优先级高于 sanrPiglinAiBudget。
     */
    @Rule(categories = {CATEGORY, "feature", "optimization"})
    public static boolean sanrPiglinStatueMode = false;

    /**
     * 去掉僵尸猪灵的"高血量"：地区难度首领血量加成。
     * 原版 Zombie.handleAttributes 有 5%*地区难度 的概率给僵尸加一个
     * random*3+1 倍（1~4 倍）MAX_HEALTH 永久修正（LEADER_ZOMBIE_BONUS_ID）。
     * 僵尸猪灵继承 Zombie，基础触发率 5%×地区难度特殊倍率（老服可达 20%），
     * 中招的猪人血量翻几倍，一击秒不掉、活着堆积、实体 tick 爆炸。
     * 开启后对僵尸猪灵把难度系数置 0：首领血量加成永不触发，血量恒为基础值。
     * 副作用：同时去掉难度带来的 FOLLOW_RANGE 跟踪范围加成（对猪人塔反而更省 CPU）。
     * 只影响僵尸猪灵生成，不改普通猪灵/蛮兵/其它僵尸，也不改基础血量。
     */
    @Rule(categories = {CATEGORY, "feature", "optimization"})
    public static boolean sanrPiglinNoHealthBonus = false;

    /** 实际生效的水平半径：CustomRadius 关闭时返回原版 32。 */
    public static int horizontalRadius() {
        if (!sanrCopperGolemCustomRadius) {
            return 32;
        }
        int value = sanrCopperGolemHorizontalRadius;
        return value < 1 ? 8 : Math.min(32, value);
    }

    /** 实际生效的垂直半径：CustomRadius 关闭时返回原版 8。 */
    public static int verticalRadius() {
        if (!sanrCopperGolemCustomRadius) {
            return 8;
        }
        int value = sanrCopperGolemVerticalRadius;
        return value < 1 ? 2 : Math.min(8, value);
    }
}
