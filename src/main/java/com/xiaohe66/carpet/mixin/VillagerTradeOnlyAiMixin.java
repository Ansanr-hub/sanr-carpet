package com.xiaohe66.carpet.mixin;

import com.xiaohe66.carpet.SanrCarpetSettings;
import com.xiaohe66.carpet.VillagerZone;
import net.minecraft.world.entity.ai.ActivityData;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.schedule.Activity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

/**
 * 村民 AI 精简（单规则 + 区块白名单）。
 *
 * 注入点选择 —— 这是本次的关键：
 * 旧实现注入 VillagerGoalPackages.getXxxPackage(float)（静态方法），
 * 拿不到「是哪一只村民」，所以只能全局开/关，无法按区块生效。
 *
 * 新实现注入 Brain 装配的 createActivities lambda：
 *   Villager.lambda$static$0(Villager)：参数就是具体村民，
 *   在 RETURN 处拿到已装配好的 List<ActivityData>，
 *   按 villager.chunkPosition() 是否在白名单里决定是否过滤。
 *   —— 这是能拿到村民实例的更深层注入点，是按区块生效的前提。
 *
 * 过滤策略：保留 CORE / WORK / PANIC，砍掉其余 7 个活动包。
 * - CORE  ：看向/跟随交易玩家、移动、VillagerPanicTrigger
 * - WORK  ：WorkAtPoi 工位补货
 * - PANIC ：被僵尸打时的逃离反应（用户要求保留）
 * 砍掉：PLAY REST MEET IDLE PRE_RAID RAID HIDE。
 *
 * 注意：不能返回空列表让整个 brain 没活动 —— CORE 必须在，否则
 * LookAndFollowTradingPlayerSink / MoveToTargetSink 丢失，交易和矿车都不正常。
 * 用 ArrayList 重建 List（返回类型擦除为 java.util.List，元素为 ActivityData）。
 */
@Mixin(Villager.class)
public abstract class VillagerTradeOnlyAiMixin {

    private static boolean sanr$shouldSimplify(Villager villager) {
        if (!SanrCarpetSettings.sanrVillagerTradeOnlyAi || !VillagerZone.contains(villager)) {
            return false;
        }
        // 让路：交易站精简会砍 REST（刷铁必需）。若同一区块也开了刷铁，
        // 这里必须放行，避免覆盖刷铁的 CORE/REST/PANIC 保留集。
        return !(SanrCarpetSettings.sanrVillagerIronFarmAi
                && com.xiaohe66.carpet.IronFarmZone.contains(villager));
    }

    @Inject(method = "lambda$static$0", at = @At("RETURN"), cancellable = true, require = 1)
    private static void sanr$filterActivities(Villager villager,
                                              CallbackInfoReturnable<List<ActivityData<Villager>>> cir) {
        if (!sanr$shouldSimplify(villager)) {
            return;
        }
        List<ActivityData<Villager>> original = cir.getReturnValue();
        if (original == null || original.isEmpty()) {
            return;
        }
        List<ActivityData<Villager>> kept = new ArrayList<>(original.size());
        for (ActivityData<Villager> data : original) {
            if (data == null) {
                continue;
            }
            Activity type = data.activityType();
            // 只留交易 + 补货 + 被僵尸打的反应
            if (type == Activity.CORE || type == Activity.WORK || type == Activity.PANIC) {
                kept.add(data);
            }
        }
        cir.setReturnValue(kept);
    }
}
