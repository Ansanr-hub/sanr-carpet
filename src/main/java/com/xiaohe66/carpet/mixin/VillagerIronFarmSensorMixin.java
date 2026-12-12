package com.xiaohe66.carpet.mixin;

import com.xiaohe66.carpet.IronFarmZone;
import com.xiaohe66.carpet.SanrCarpetSettings;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.sensing.PlayerSensor;
import net.minecraft.world.entity.ai.sensing.VillagerBabiesSensor;
import net.minecraft.world.entity.npc.villager.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 刷铁机精简时跳过与刷铁无关的传感器（并入单规则 sanrVillagerIronFarmAi）。
 * 只作用于 IronFarmZone 白名单区块内的村民，与交易站白名单隔离。
 *
 * 这两个 doTick 签名是 (ServerLevel, LivingEntity)V：
 * - PlayerSensor        看向/跟随交易玩家 —— 刷铁机无交易
 * - VillagerBabiesSensor 附近幼崽（繁殖用）—— MEET/PLAY 已砍
 *
 * NearestItemSensor 的 doTick 签名是 (ServerLevel, Mob)V，与上面不同，
 * 不能放同一个多目标 mixin（会 Invalid descriptor），单独放在
 * VillagerIronFarmItemSensorMixin。
 *
 * 必须保留的传感器（本 mixin 不碰）：
 * - GolemSensor          写 GOLEM_DETECTED_RECENTLY（刷铁硬条件）
 * - NearestLivingEntitySensor 写 NEAREST_LIVING_ENTITIES（GolemSensor 依赖，缺了刷铁失效）
 * - NearestBedSensor     REST 睡觉定位床（LAST_SLEPT 来源）
 * - VillagerHostilesSensor 敌对探测（恐慌触发）
 * - HurtBySensor         受击
 * - SecondaryPoiSensor   工位/床 POI
 */
@Mixin({PlayerSensor.class, VillagerBabiesSensor.class})
public abstract class VillagerIronFarmSensorMixin {

    @Inject(method = "doTick", at = @At("HEAD"), cancellable = true, require = 1)
    private void sanr$skipIronFarmUnusedSensor(ServerLevel level, LivingEntity body, CallbackInfo ci) {
        if (body instanceof Villager villager
                && SanrCarpetSettings.sanrVillagerIronFarmAi
                && IronFarmZone.contains(villager)) {
            ci.cancel();
        }
    }
}
