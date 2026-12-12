package com.xiaohe66.carpet.mixin;

import com.xiaohe66.carpet.SanrCarpetSettings;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 僵尸猪灵"增援"：Zombie.hurtServer 不走 EntityType.spawn，
 * 而是 EntityType.create(REINFORCEMENT) 后直接 addFreshEntityWithPassengers。
 * 拦 create 返回 null，原版紧接着 if (entity == null) return true，整段增援跳过。
 */
@Mixin(Zombie.class)
public abstract class ZombieReinforceMixin {

    @Redirect(method = "hurtServer",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/EntityType;create(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/EntitySpawnReason;)Lnet/minecraft/world/entity/Entity;"))
    private Entity sanr$noReinforcement(EntityType<?> type, Level level, EntitySpawnReason reason) {
        if (SanrCarpetSettings.sanrDisablePiglinReinforcement
                && reason == EntitySpawnReason.REINFORCEMENT
                && type == EntityTypes.ZOMBIFIED_PIGLIN) {
            return null;
        }
        return type.create(level, reason);
    }
}
