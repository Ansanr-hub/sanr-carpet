package com.xiaohe66.carpet.mixin;

import com.xiaohe66.carpet.IronFarmZone;
import com.xiaohe66.carpet.SanrCarpetSettings;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.sensing.NearestItemSensor;
import net.minecraft.world.entity.npc.villager.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 刷铁机精简：跳过 NearestItemSensor（捡起地面物品）——刷铁机无意义。
 *
 * 单独成文件是因为 NearestItemSensor.doTick 的签名是 (ServerLevel, Mob)V，
 * 与 PlayerSensor/VillagerBabiesSensor 的 (ServerLevel, LivingEntity)V 不同，
 * 多目标 mixin 混在一起会导致 Invalid descriptor（0.22.0 的崩溃根因）。
 *
 * 只作用于 IronFarmZone 白名单区块内的村民，与交易站白名单隔离。
 */
@Mixin(NearestItemSensor.class)
public abstract class VillagerIronFarmItemSensorMixin {

    @Inject(method = "doTick", at = @At("HEAD"), cancellable = true, require = 1)
    private void sanr$skipIronFarmItemSensor(ServerLevel level, Mob body, CallbackInfo ci) {
        if (body instanceof Villager villager
                && SanrCarpetSettings.sanrVillagerIronFarmAi
                && IronFarmZone.contains(villager)) {
            ci.cancel();
        }
    }
}
