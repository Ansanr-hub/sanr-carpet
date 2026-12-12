package com.xiaohe66.carpet.mixin;

import com.xiaohe66.carpet.SanrCarpetSettings;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.monster.zombie.ZombifiedPiglin;
import net.minecraft.world.entity.SpawnGroupData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 僵尸猪灵幼崽：Zombie.finalizeSpawn 里幼崽标记来自 ZombieGroupData，
 * 不是 Piglin 那种固定 0.2f 常量。生成结束时温和地转成成年，不删实体。
 */
@Mixin(Zombie.class)
public abstract class ZombifiedBabyMixin {

    @Inject(method = "finalizeSpawn", at = @At("RETURN"), require = 0)
    private void sanr$noZombieBaby(CallbackInfoReturnable<SpawnGroupData> cir) {
        if (!SanrCarpetSettings.sanrDisablePiglinSpawning) {
            return;
        }
        Zombie self = (Zombie) (Object) this;
        if (self instanceof ZombifiedPiglin && self.isBaby()) {
            self.setBaby(false);
        }
    }
}
