package com.xiaohe66.carpet.mixin;

import com.xiaohe66.carpet.IronFarmZone;
import com.xiaohe66.carpet.SanrCarpetSettings;
import com.xiaohe66.carpet.VillagerZone;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.schedule.Activity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 静止村民隔 tick 跑 Brain（独立规则 sanrVillagerIdleBrainTick，默认关）。
 *
 * ★ 为什么注入 Brain.tick 方法体，而不是 redirect 它的调用点（历史崩溃修复）：
 * 0.21.0 曾用 @Redirect 拦 Villager.customServerAiStep 里的 Brain.tick 调用，
 * 与 carpet-fga-addition 的 VillagerTradeOnlyMixin（同样 @Redirect 这个调用点、
 * priority 都是 1000）冲突：Mixin 只能留一个，fga 的被跳过 → 该 mod require 检查失败 → 启动崩溃。
 * 改为直接注入 Brain.tick 方法体 HEAD：注入点不同，两者不再冲突，功能保留。
 * 代价：Brain.tick 是所有实体共用的，每次多一次 instanceof Villager（开销极小）。
 *
 * Brain.tick = forgetOutdatedMemories + tickSensors + 行为遍历，每 tick 全跑；
 * 交易站村民绝大多数时间静止站着，隔 tick 可省一半 AI 开销。
 *
 * 保底兜底（任一命中就恢复每 tick，反应零延迟）：
 * - 正在交易 isTrading
 * - 受击 HURT_BY / HURT_BY_ENTITY
 * - 有敌对 NEAREST_HOSTILE（僵尸在附近）
 * - 恐慌 ACTIVE(PANIC)
 * - 补货/工作 ACTIVE(WORK)
 * 错峰：(tickCount + id) & 1 == 1 才跳过，避免整群村民同 tick 一起停。
 *
 * 生效范围：sanrVillagerTradeOnlyAi 开 + 该村民在交易白名单 + 不在刷铁白名单。
 */
@Mixin(Brain.class)
public abstract class VillagerIdleBrainMixin {

    private static boolean sanr$active(Villager self) {
        if (self.isTrading()) {
            return true;
        }
        Brain<Villager> brain = self.getBrain();
        if (brain.hasMemoryValue(MemoryModuleType.HURT_BY)
                || brain.hasMemoryValue(MemoryModuleType.HURT_BY_ENTITY)
                || brain.hasMemoryValue(MemoryModuleType.NEAREST_HOSTILE)) {
            return true;
        }
        return brain.isActive(Activity.PANIC) || brain.isActive(Activity.WORK);
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true, require = 1)
    private void sanr$maybeSkipBrainTick(ServerLevel level, LivingEntity entity, CallbackInfo ci) {
        if (!(entity instanceof Villager self)) {
            return;
        }
        if (SanrCarpetSettings.sanrVillagerTradeOnlyAi
                && SanrCarpetSettings.sanrVillagerIdleBrainTick
                && VillagerZone.contains(self)
                // 刷铁村民让路：隔 tick 会拖慢睡眠/刷铁判定
                && !(SanrCarpetSettings.sanrVillagerIronFarmAi
                        && IronFarmZone.contains(self))
                && !sanr$active(self)
                && ((self.tickCount + self.getId()) & 1) == 1) {
            ci.cancel();
        }
    }
}
