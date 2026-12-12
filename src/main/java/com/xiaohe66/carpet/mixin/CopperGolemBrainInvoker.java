package com.xiaohe66.carpet.mixin;

import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** 暴露 CopperGolem.makeBrain，供重建活动表。 */
@Mixin(CopperGolem.class)
public interface CopperGolemBrainInvoker {

    @Invoker("makeBrain")
    Brain<CopperGolem> sanr$makeBrain(Brain.Packed packed);
}
