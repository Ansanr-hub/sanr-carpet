package com.xiaohe66.carpet.mixin;

import com.xiaohe66.carpet.SanrCarpetSettings;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.piglin.Piglin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 雕像模式的第二层精简：船上的猪人连整个 tick 都跳过。
 *
 * 载具会自己更新乘客坐标，所以猪人不需要 tick 就能被船带走；
 * 死亡掉落在 die() 里处理，与 tick 无关。
 * 没上船的猪人仍保留物理，避免水流/重力卡住。
 */
@Mixin(LivingEntity.class)
public abstract class PiglinBoatPassengerMixin {

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true, require = 0)
    private void sanr$skipBoatPiglin(CallbackInfo ci) {
        if (!SanrCarpetSettings.sanrPiglinStatueMode) {
            return;
        }
        LivingEntity self = (LivingEntity) (Object) this;
        if (self instanceof Piglin && self.getVehicle() != null) {
            ci.cancel();
        }
    }
}
