package com.xiaohe66.carpet.mixin;

import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.behavior.TransportItemsBetweenContainers;
import net.minecraft.world.entity.ai.behavior.TransportItemsBetweenContainers.TransportItemTarget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** 暴露 startOnReachedTargetInteraction，供卡死兜底强制进入交互。 */
@Mixin(TransportItemsBetweenContainers.class)
public interface TransportInteractionInvoker {

    @Invoker("startOnReachedTargetInteraction")
    void sanr$startInteraction(TransportItemTarget target, PathfinderMob body);
}
