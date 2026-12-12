package com.xiaohe66.carpet.mixin;

import com.xiaohe66.carpet.IronFarmZone;
import com.xiaohe66.carpet.SanrCarpetSettings;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.villager.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 刷铁机精简：村民挤在格子里走不动，跳过移动 sink 的执行（并入单规则 sanrVillagerIronFarmAi）。
 *
 * MoveToTargetSink.tick 是消费 WALK_TARGET 记忆、驱动 navigation 逐 tick 移动的主体，
 * 是所有生物共用的类。这里只在「刷铁白名单区块内的村民」上 cancel，
 * 其它实体、其它村民一律照常。
 *
 * 为什么砍它安全：
 * - 刷铁硬条件 LAST_SLEPT 由 SleepInBed.start 直接写入，且要求村民已在床 2 格内
 *   （刷铁机里村民就挤在床边），不需要移动过去。
 * - 刷铁另一条件 GOLEM_DETECTED_RECENTLY 由 GolemSensor 写，与移动无关。
 * - 村民挤在格子里，本来就被方块挡着走不动，移动执行纯属白费 CPU。
 *
 * 代价：精简村民不会走向目标（包括恐慌逃离、去床边）。适合固定式刷铁塔；
 * 若村民初始不在床边、需要自己走过去睡觉，就不要开这条规则。
 */
@Mixin(net.minecraft.world.entity.ai.behavior.MoveToTargetSink.class)
public abstract class VillagerIronFarmNoMoveMixin {

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true, require = 1)
    private void sanr$ironFarmNoMove(ServerLevel level, Mob body, long gameTime, CallbackInfo ci) {
        if (body instanceof Villager villager
                && SanrCarpetSettings.sanrVillagerIronFarmAi
                && IronFarmZone.contains(villager)) {
            ci.cancel();
        }
    }
}
