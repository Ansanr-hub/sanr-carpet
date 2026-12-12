package com.xiaohe66.carpet.mixin;

import com.xiaohe66.carpet.SanrCarpetSettings;
import net.minecraft.world.entity.monster.piglin.Piglin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * 幼年猪灵：把 finalizeSpawn 里的 0.2f 幼年概率改成 0。
 * 不改生成流程、不删实体，只是不再生成幼年个体。
 */
@Mixin(Piglin.class)
public abstract class PiglinBabySpawnMixin {

    @ModifyConstant(method = "finalizeSpawn", require = 0,
            constant = @org.spongepowered.asm.mixin.injection.Constant(floatValue = 0.2F))
    private float sanr$noBaby(float original) {
        return SanrCarpetSettings.sanrDisablePiglinSpawning ? 0.0F : original;
    }
}
