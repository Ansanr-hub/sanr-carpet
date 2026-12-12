package com.xiaohe66.carpet.mixin;

import com.xiaohe66.carpet.SanrCarpetSettings;
import com.xiaohe66.carpet.VillagerZone;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.schedule.Activity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 附近没玩家时完全跳过村民整个 tick（独立规则 sanrVillagerActivationRange，默认 0）。
 * 复用铜傀儡 ActivationRange 已验证的写法：tick HEAD cancel，N 格内无玩家即冻结。
 *
 * 生效范围：sanrVillagerTradeOnlyAi 开 + range>0 + 该村民在白名单区块内。
 *
 * 安全兜底（任一命中就不冻结）：
 * - 正在交易 isTrading —— 冻结会让交易界面卡住
 * - 坐矿车 isPassenger —— 用户明确要求村民能被矿车运，冻结会卡住运输
 * - 恐慌 ACTIVE(PANIC) —— 被僵尸打时要能立刻逃
 * - 未落地 !onGround —— 冻结会悬在半空
 *
 * 代价：冻结期间不补货、不响应；玩家走近 range 内立即恢复。
 */
@Mixin(Villager.class)
public abstract class VillagerActivationMixin {

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true, require = 1)
    private void sanr$activationRange(CallbackInfo ci) {
        int range = SanrCarpetSettings.sanrVillagerActivationRange;
        if (range <= 0
                || !SanrCarpetSettings.sanrVillagerTradeOnlyAi) {
            return;
        }
        Villager self = (Villager) (Object) this;
        if (!VillagerZone.contains(self)) {
            return;
        }
        // 刷铁村民让路：冻结会停掉刷铁判定
        if (SanrCarpetSettings.sanrVillagerIronFarmAi
                && com.xiaohe66.carpet.IronFarmZone.contains(self)) {
            return;
        }
        if (self.isTrading()
                || self.isPassenger()
                || !self.onGround()
                || self.getBrain().isActive(Activity.PANIC)) {
            return;
        }
        if (self.level().getNearestPlayer(self, range) == null) {
            ci.cancel();
        }
    }
}
