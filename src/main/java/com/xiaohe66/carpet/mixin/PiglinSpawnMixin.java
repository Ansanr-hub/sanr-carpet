package com.xiaohe66.carpet.mixin;

import com.xiaohe66.carpet.SanrCarpetSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.PostSpawnProcessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 禁用幼年猪灵 / 幼年僵尸猪灵的自然生成。
 * 成年个体照常生成；刷怪蛋、/summon 等非自然原因不受影响。
 */
@Mixin(EntityType.class)
public abstract class PiglinSpawnMixin {

    @Inject(method = "spawn(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/EntitySpawnReason;)Lnet/minecraft/world/entity/Entity;",
            at = @At("RETURN"), cancellable = true, require = 0)
    private void sanr$noBaby(ServerLevel level, BlockPos pos, EntitySpawnReason reason,
                             CallbackInfoReturnable<Entity> cir) {
        if (sanr$blocked(reason, cir.getReturnValue())) {
            cir.setReturnValue(null);
        }
    }

    @Inject(method = "spawn(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/PostSpawnProcessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/EntitySpawnReason;ZZ)Lnet/minecraft/world/entity/Entity;",
            at = @At("RETURN"), cancellable = true, require = 0)
    private void sanr$noBabyFull(ServerLevel level, PostSpawnProcessor<?> processor, BlockPos pos,
                                 EntitySpawnReason reason, boolean a, boolean b,
                                 CallbackInfoReturnable<Entity> cir) {
        if (sanr$blocked(reason, cir.getReturnValue())) {
            cir.setReturnValue(null);
        }
    }

    private boolean sanr$blocked(EntitySpawnReason reason, Entity spawned) {
        if (!SanrCarpetSettings.sanrDisablePiglinSpawning) {
            return false;
        }
        if (reason != EntitySpawnReason.NATURAL
                && reason != EntitySpawnReason.CHUNK_GENERATION
                && reason != EntitySpawnReason.STRUCTURE) {
            return false;
        }
        if (!(spawned instanceof AgeableMob ageable) || !ageable.isBaby()) {
            return false;
        }
        EntityType<?> type = spawned.getType();
        if (type != EntityTypes.PIGLIN && type != EntityTypes.ZOMBIFIED_PIGLIN) {
            return false;
        }
        spawned.discard();
        return true;
    }
}
