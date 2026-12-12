package com.xiaohe66.carpet.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 读取 CopperGolem.openedChestPos，供 reloadai 安全收尾。 */
@Mixin(CopperGolem.class)
public interface CopperGolemChestAccess {

    @Accessor("openedChestPos")
    BlockPos sanr$getOpenedChestPos();
}
