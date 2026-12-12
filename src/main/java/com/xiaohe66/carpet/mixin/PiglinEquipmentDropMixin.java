package com.xiaohe66.carpet.mixin;

import com.xiaohe66.carpet.SanrCarpetSettings;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.monster.zombie.ZombifiedPiglin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 猪灵 / 僵尸猪灵死亡时不掉装备（手持武器、盔甲等）。 */
@Mixin(LivingEntity.class)
public abstract class PiglinEquipmentDropMixin {

    @Inject(method = "dropEquipment", at = @At("HEAD"), cancellable = true, require = 0)
    private void sanr$noEquipment(ServerLevel level, CallbackInfo ci) {
        if (!SanrCarpetSettings.sanrDisablePiglinEquipmentDrops) {
            return;
        }
        LivingEntity self = (LivingEntity) (Object) this;
        if (self instanceof AbstractPiglin || self instanceof ZombifiedPiglin) {
            ci.cancel();
        }
    }
}
