package com.xiaohe66.carpet.mixin;

import com.xiaohe66.carpet.SanrCarpetSettings;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import net.minecraft.world.entity.animal.golem.CopperGolemState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 空闲/赶路时隔 tick 跳过 Brain.tick。
 *
 * CopperGolem.customServerAiStep = Brain.tick + updateActivity + super（空实现）。
 * 傀儡处于 IDLE（赶路中或等待）时没有任何交互计时在推进，
 * 隔一 tick 跳过不影响 1/9/60 tick 的开箱/取放时序（那些只在非 IDLE 状态发生）。
 */
@Mixin(CopperGolem.class)
public abstract class CopperGolemIdleBrainMixin {

    @Inject(method = "customServerAiStep", at = @At("HEAD"), cancellable = true, require = 1)
    private void sanr$skipIdleBrain(ServerLevel level, CallbackInfo ci) {
        if (!SanrCarpetSettings.sanrCopperGolemSimpleAi
                || !SanrCarpetSettings.sanrCopperGolemSkipIdleBrainTick) {
            return;
        }
        CopperGolem self = (CopperGolem) (Object) this;
        // 冷却期由 SleepWhenIdle 全权处理（它要手动走计时器），这里让路避免重复 cancel
        if (SanrCarpetSettings.sanrCopperGolemSleepWhenIdle
                && self.getBrain().hasMemoryValue(net.minecraft.world.entity.ai.memory.MemoryModuleType.TRANSPORT_ITEMS_COOLDOWN_TICKS)) {
            return;
        }
        if (self.getState() == CopperGolemState.IDLE
                && ((self.tickCount + self.getId()) & 1) == 1) {
            ci.cancel();
        }
    }
}
