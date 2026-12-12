package com.xiaohe66.carpet.mixin;

import com.xiaohe66.carpet.SanrCarpetSettings;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.sensing.NearestLivingEntitySensor;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 精确跳过铜傀儡的「附近生物」传感器工作。
 *
 * 注意：Sensor.tick() 自带节流（默认 scanRate=20），doTick 实际是每 20 tick
 * 才跑一次，不是每 tick。这里省的是那一次 getEntitiesOfClass + 排序。
 *
 * 之前注入 Brain.tickSensors 是错的：
 *   1. Brain 是所有生物共用的类，会让全世界每个实体每 tick 都多走一次 mixin 判断；
 *   2. 直接 cancel tickSensors 会连 HurtBySensor 一起停掉，
 *      而 HurtBySensor 负责擦除 HURT_BY 记忆，可能影响 isPanicking() 判定。
 *
 * 现在只注入 NearestLivingEntitySensor.doTick，且仅当 body 是 CopperGolem
 * 时取消，HurtBySensor 与其它生物完全不受影响。
 */
@Mixin(NearestLivingEntitySensor.class)
public abstract class CopperGolemSensorMixin {

    @Inject(method = "doTick", at = @At("HEAD"), cancellable = true, require = 1)
    private void sanr$skipCopperGolemEntityScan(ServerLevel level, LivingEntity body, CallbackInfo ci) {
        if (SanrCarpetSettings.sanrCopperGolemSimpleAi
                && SanrCarpetSettings.sanrCopperGolemSkipSensors
                && body instanceof CopperGolem) {
            ci.cancel();
        }
    }
}
