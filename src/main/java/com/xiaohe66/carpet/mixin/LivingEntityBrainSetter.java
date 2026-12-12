package com.xiaohe66.carpet.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 暴露 LivingEntity.brain，供 /sanrcarpet reloadai 重建 AI。 */
@Mixin(LivingEntity.class)
public interface LivingEntityBrainSetter {

    @Accessor("brain")
    void sanr$setBrain(Brain<?> brain);
}
