package com.xiaohe66.carpet.mixin;

import com.xiaohe66.carpet.SanrCarpetSettings;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import net.minecraft.world.entity.animal.golem.CopperGolemState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;

/**
 * 没东西可搬时完全跳过 AI。
 *
 * 原版在找不到目标后 setMemory(TRANSPORT_ITEMS_COOLDOWN_TICKS, 140)（无过期时间），
 * 冷却靠 CORE 活动里的 CountDownCooldownTicks 每 tick 递减、到 0 时 stop() 里 erase。
 *
 * 所以跳过 AI 时必须自己把这个计时器走完，否则冷却永远清不掉，傀儡会永久睡着。
 * 这里逐 tick 复刻：>1 递减；==1 erase（等价于 CountDownCooldownTicks.stop）。
 * 恢复时间与原版一致（140 tick / 7 秒）。
 */
@Mixin(CopperGolem.class)
public abstract class CopperGolemSleepMixin {

    @Inject(method = "customServerAiStep", at = @At("HEAD"), cancellable = true, require = 1)
    private void sanr$sleepWhenIdle(ServerLevel level, CallbackInfo ci) {
        if (!SanrCarpetSettings.sanrCopperGolemSimpleAi
                || !SanrCarpetSettings.sanrCopperGolemSleepWhenIdle) {
            return;
        }
        CopperGolem self = (CopperGolem) (Object) this;
        // 只在 IDLE 且没有开着箱子时睡眠：
        // tick() 每 tick 都会跑 updateInvalidTarget，交互途中也可能进入冷却；
        // 此时若冻住 AI，交互回调走不到第 60 tick，箱子会一直开着，别的傀儡永久排队。
        if (self.getState() != CopperGolemState.IDLE) {
            return;
        }
        var brain = self.getBrain();
        Optional<Integer> cooldown = brain.getMemory(MemoryModuleType.TRANSPORT_ITEMS_COOLDOWN_TICKS);
        if (cooldown.isEmpty()) {
            return;
        }
        int ticks = cooldown.get();
        if (ticks > 1) {
            brain.setMemory(MemoryModuleType.TRANSPORT_ITEMS_COOLDOWN_TICKS, ticks - 1);
        } else {
            brain.eraseMemory(MemoryModuleType.TRANSPORT_ITEMS_COOLDOWN_TICKS);
        }
        ci.cancel();
    }
}
