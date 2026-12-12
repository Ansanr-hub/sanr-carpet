package com.xiaohe66.carpet.mixin;

import com.xiaohe66.carpet.IronFarmZone;
import com.xiaohe66.carpet.SanrCarpetSettings;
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
 * 刷铁机村民 AI 精简（单规则 sanrVillagerIronFarmAi + 独立区块白名单 IronFarmZone）。
 *
 * 刷铁机制（26.2 反编译确认）：
 * 定时检查 spawnGolemIfNeeded → wantsToSpawnGolem →
 *   golemSpawnConditionsMet = LAST_SLEPT 记忆存在（村民睡过觉）
 *   && 无 GOLEM_DETECTED_RECENTLY 记忆（附近没铁傀儡，由 GolemSensor 写）。
 * 注意：刷铁与 PANIC 无关，但保留 PANIC 作为安全项（僵尸/掠夺者来时不至于呆住）。
 *
 * 因此刷铁真正需要的活动包只有三个：
 * - CORE ：VillagerPanicTrigger（恐慌触发）、看向/移动 sink、WakeUp
 * - REST ：SleepInBed → 写 LAST_SLEPT（刷铁硬条件，绝不能砍）
 * - PANIC：VillagerCalmDown + SetWalkTargetAwayFrom（被敌对恐吓时的反应，安全项）
 * 砍掉：WORK（补货，刷铁不需要交易）、PLAY、MEET、IDLE、PRE_RAID、RAID、HIDE。
 *
 * 注入点同交易站：Villager.lambda$static$0(Villager) 是 Brain 装配的
 * createActivities，参数就是具体村民，能按 IronFarmZone 判断区块。
 * 与交易站 mixin 并存但互不干扰：两者只在各自白名单区块生效，
 * 且同一 Activity 的过滤都只是「删包不新增」，重叠区块也不会破坏对方保留项
 * （交易站保 WORK 砍 REST，刷铁保 REST 砍 WORK —— 故白名单刻意分开）。
 */
@Mixin(Villager.class)
public abstract class VillagerIronFarmAiMixin {

    // 方法名必须唯一：两个 mixin 都注入 Villager.class，
    // 若与 VillagerTradeOnlyAiMixin 用同名私有方法会被 Mixin 当作覆盖而跳过。
    private static boolean sanr$ironFarmShouldSimplify(Villager villager) {
        return SanrCarpetSettings.sanrVillagerIronFarmAi && IronFarmZone.contains(villager);
    }

    @Inject(method = "lambda$static$0", at = @At("RETURN"), cancellable = true, require = 1)
    private static void sanr$ironFarmFilterActivities(Villager villager,
                                                      CallbackInfoReturnable<List<ActivityData<Villager>>> cir) {
        if (!sanr$ironFarmShouldSimplify(villager)) {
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
            if (type == Activity.CORE || type == Activity.REST || type == Activity.PANIC) {
                kept.add(data);
            }
        }
        cir.setReturnValue(kept);
    }
}
