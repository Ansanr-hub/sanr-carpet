package com.xiaohe66.carpet.mixin;

import com.xiaohe66.carpet.SanrCarpetSettings;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * 放宽攻击/交互距离。
 *
 * handleInteract 里两处硬编码 3.0 传给 isWithinEntityInteractionRange；
 * 该方法声明在 Player 上、调用点写的是 ServerPlayer，直接 @Redirect 匹配不到成员，
 * 所以改成替换常量，最稳。
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class SanrAttackReachMixin {

    @ModifyConstant(method = "handleInteract", require = 0,
            constant = @org.spongepowered.asm.mixin.injection.Constant(doubleValue = 3.0D))
    private double sanr$attackReach(double original) {
        return Math.max(original, SanrCarpetSettings.attackReach());
    }
}
