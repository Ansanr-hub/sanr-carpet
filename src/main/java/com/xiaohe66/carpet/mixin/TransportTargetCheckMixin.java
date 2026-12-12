package com.xiaohe66.carpet.mixin;

import com.xiaohe66.carpet.SanrCarpetSettings;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.behavior.TransportItemsBetweenContainers;
import net.minecraft.world.entity.ai.behavior.TransportItemsBetweenContainers.TransportItemTarget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 目标校验限频。
 *
 * 原版 TransportItemsBetweenContainers.tick 每 tick 调 updateInvalidTarget →
 * hasValidTarget → hasValidTravellingPath → navigation.createPath()。
 * 每只傀儡每 tick 一次 A*，集群时开销极大。
 *
 * 这里只在「已有目标」时按间隔跳过校验（返回 false = 目标仍有效，继续走），
 * 没有目标时照常执行，避免拖慢找新箱子的响应。
 */
@Mixin(TransportItemsBetweenContainers.class)
public abstract class TransportTargetCheckMixin {

    @Shadow private TransportItemTarget target;

    @Inject(method = "updateInvalidTarget", at = @At("HEAD"), cancellable = true, require = 1)
    private void sanr$throttleTargetCheck(ServerLevel level, PathfinderMob body,
                                          CallbackInfoReturnable<Boolean> cir) {
        int interval = SanrCarpetSettings.sanrCopperGolemTargetCheckInterval;
        if (interval <= 1) {
            return;
        }
        // 只在已有目标时限频；无目标时必须走原版去找新箱子
        // 用实体 id 做偏移，避免所有傀儡挤在同一 tick 一起寻路
        if (this.target != null && (body.tickCount + body.getId()) % interval != 0) {
            cir.setReturnValue(false);
        }
    }
}
