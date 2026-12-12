package com.xiaohe66.carpet.mixin;

import com.xiaohe66.carpet.SanrCarpetSettings;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 跳过铜傀儡的全部传感器计算（需 SimpleAi）。
 *
 * 注意：真正的传感器逻辑在 Brain.tickSensors → Sensor.tick，
 * 而 Sensing.tick 只是清空两个 IntSet。早期的实现打在了 Sensing.tick 上，
 * 等于没优化，这里改正到 Brain.tickSensors。
 *
 * Sensor.tick 每次会做 updateTargetingConditionRanges（6 次属性读取 + 6 次 range()），
 * 铜傀儡有 NEAREST_LIVING_ENTITIES 和 HURT_BY 两个传感器；精简 AI 后两者都无消费者。
 */
@Mixin(Brain.class)
public abstract class CopperGolemSensingSkipMixin {

    @Inject(method = "tickSensors", at = @At("HEAD"), cancellable = true, require = 1)
    private void sanr$skipSensing(ServerLevel level, LivingEntity body, CallbackInfo ci) {
        if (SanrCarpetSettings.sanrCopperGolemSimpleAi
                && SanrCarpetSettings.sanrCopperGolemSkipSensing
                && body instanceof CopperGolem) {
            ci.cancel();
        }
    }
}
