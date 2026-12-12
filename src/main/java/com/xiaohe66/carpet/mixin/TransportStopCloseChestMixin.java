package com.xiaohe66.carpet.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.behavior.TransportItemsBetweenContainers;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 行为停止时一定把开着的箱子关掉（根治残留占用）。
 *
 * 原版只有交互回调走到第 60 tick 才 stopOpen；如果行为中途被停掉
 * （目标失效、进入冷却、AI 被跳过等），箱子会永远留在 openUsers 里，
 * 导致所有傀儡的 isAnotherMobInteractingWithTarget 恒为 true → 排队死锁。
 *
 * 这里在 stop() 里兜底关闭，属于纯修复，不需要规则开关。
 */
@Mixin(TransportItemsBetweenContainers.class)
public abstract class TransportStopCloseChestMixin {

    @Inject(method = "stop", at = @At("HEAD"), require = 1)
    private void sanr$closeChestOnStop(ServerLevel level, PathfinderMob body, long gameTime, CallbackInfo ci) {
        if (!(body instanceof CopperGolem golem)) {
            return;
        }
        BlockPos opened = ((CopperGolemChestAccess) golem).sanr$getOpenedChestPos();
        if (opened == null) {
            return;
        }
        if (level.getBlockEntity(opened) instanceof Container container
                && container.getEntitiesWithContainerOpen().contains(golem)) {
            container.stopOpen(golem);
        }
        golem.clearOpenedChestPos();
    }
}
