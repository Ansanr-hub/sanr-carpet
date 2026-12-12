package com.xiaohe66.carpet.mixin;

import com.xiaohe66.carpet.SanrCarpetSettings;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.piglin.Piglin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 猪人塔 AI 轮询：把 N 只猪人的 AI 分摊到 N 个 tick。
 *
 * 只拦 aiStep（感知 / Brain / 寻路），不拦 tick 的物理部分，
 * 所以船、水流、重力照常，猪人不会被"冻在空中"。
 */
@Mixin(Mob.class)
public abstract class PiglinAiBudgetMixin {

    @Inject(method = "aiStep", at = @At("HEAD"), cancellable = true, require = 0)
    private void sanr$piglinAiBudget(CallbackInfo ci) {
        Mob self = (Mob) (Object) this;
        if (!(self instanceof Piglin)) {
            return;
        }
        int budget = SanrCarpetSettings.sanrPiglinAiBudget;
        if (budget <= 1) {
            return;
        }
        Piglin piglin = (Piglin) self;
        // 战斗 / 下落中的猪人每 tick 都跑 AI
        if (!piglin.onGround() || piglin.isAggressive() || piglin.getTarget() != null) {
            return;
        }
        long slot = Math.floorMod(piglin.getId(), budget);
        long now = Math.floorMod(piglin.level().getGameTime(), budget);
        if (slot != now) {
            ci.cancel();
        }
    }
}
