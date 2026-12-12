package com.xiaohe66.carpet.mixin;

import com.xiaohe66.carpet.SanrCarpetSettings;
import com.xiaohe66.carpet.VillagerZone;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.sensing.GolemSensor;
import net.minecraft.world.entity.ai.sensing.NearestLivingEntitySensor;
import net.minecraft.world.entity.ai.sensing.VillagerBabiesSensor;
import net.minecraft.world.entity.npc.villager.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 村民 AI 精简时，跳过与交易/僵尸反应无关的传感器（并入单规则 sanrVillagerTradeOnlyAi）。
 *
 * 只作用于「处于白名单区块内的村民」：这里 doTick 的 body 就是具体村民，
 * 所以用 VillagerZone.contains(body) 判断区块 —— 与活动包 mixin 的生效范围一致。
 *
 * 这三个传感器的 doTick 擦除后签名都是 (ServerLevel, LivingEntity)，
 * 且结果在精简后的活动包里没有消费者：
 * - NearestLivingEntitySensor：附近生物（恐慌/攻击用）—— PANIC 用的是
 *   VillagerHostilesSensor（NEAREST_HOSTILE）和 HurtBySensor（HURT_BY_ENTITY），
 *   都不是这个传感器，所以砍掉不影响「被僵尸打有反应」。
 * - VillagerBabiesSensor     ：附近幼崽（繁殖用，PLAY 已砍）
 * - GolemSensor              ：铁傀儡探测（村庄防御用，已砍）
 *
 * 保留的传感器（本 mixin 不碰，全都是精简后仍需要的）：
 * - PlayerSensor           看向/跟随交易玩家
 * - SecondaryPoiSensor     工位扫描（WorkAtPoi 补货需要）
 * - HurtBySensor           受击（PANIC 逃离需要）
 * - VillagerHostilesSensor 敌对探测（被僵尸打时恐慌逃跑需要）
 */
@Mixin({NearestLivingEntitySensor.class, VillagerBabiesSensor.class, GolemSensor.class})
public abstract class VillagerTradeSensorMixin {

    @Inject(method = "doTick", at = @At("HEAD"), cancellable = true, require = 1)
    private void sanr$skipVillagerUnusedSensor(ServerLevel level, LivingEntity body, CallbackInfo ci) {
        if (body instanceof Villager villager
                && SanrCarpetSettings.sanrVillagerTradeOnlyAi
                && VillagerZone.contains(villager)
                // 让路：GolemSensor / NearestLivingEntitySensor 是刷铁硬条件。
                // 万一用户把刷铁区块也加进了交易白名单，这里必须放行，否则刷铁失效。
                && !(SanrCarpetSettings.sanrVillagerIronFarmAi
                        && com.xiaohe66.carpet.IronFarmZone.contains(villager))) {
            ci.cancel();
        }
    }
}
