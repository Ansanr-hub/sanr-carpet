package com.xiaohe66.carpet.mixin;

import com.xiaohe66.carpet.SanrCarpetSettings;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.piglin.Piglin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 猪人塔 tick 精简：附近没玩家时，落地且未战斗的猪人整个 tick 跳过。
 *
 * Piglin 不声明 tick，实现在 Mob 上，所以挂在 Mob.tick 再按类型过滤。
 */
@Mixin(Mob.class)
public abstract class PiglinActivationMixin {

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true, require = 0)
    private void sanr$piglinActivation(CallbackInfo ci) {
        int range = SanrCarpetSettings.sanrPiglinActivationRange;
        if (range <= 0) {
            return;
        }
        Mob self = (Mob) (Object) this;
        if (!(self instanceof Piglin piglin)) {
            return;
        }
        // 空中/下落中的不冻结，否则会悬空
        if (!piglin.onGround()) {
            return;
        }
        // 战斗中或已有目标的不冻结，避免塔内卡猪
        if (piglin.isAggressive() || piglin.getTarget() != null) {
            return;
        }
        if (piglin.level().getNearestPlayer(piglin, range) == null) {
            ci.cancel();
        }
    }
}
