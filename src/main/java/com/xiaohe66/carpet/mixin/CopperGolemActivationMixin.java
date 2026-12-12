package com.xiaohe66.carpet.mixin;

import com.xiaohe66.carpet.SanrCarpetSettings;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import net.minecraft.world.entity.animal.golem.CopperGolemState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 没玩家在附近时跳过整个实体 tick（实体激活范围）。
 *
 * 只在 IDLE 状态冻结：开箱/取放途中冻结会让箱子保持打开，
 * 其它傀儡的 shouldQueueForTarget 会一直看到"有人开着"，导致排队卡死。
 */
@Mixin(CopperGolem.class)
public abstract class CopperGolemActivationMixin {

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true, require = 1)
    private void sanr$activationRange(CallbackInfo ci) {
        int range = SanrCarpetSettings.sanrCopperGolemActivationRange;
        if (range <= 0) {
            return;
        }
        CopperGolem self = (CopperGolem) (Object) this;
        if (self.getState() != CopperGolemState.IDLE) {
            return;
        }
        // 未落地时不要冻结，否则傀儡会悬在半空
        if (!self.onGround()) {
            return;
        }
        if (self.level().getNearestPlayer(self, range) == null) {
            ci.cancel();
        }
    }
}
