package com.xiaohe66.carpet.mixin;

import com.xiaohe66.carpet.SanrCarpetSettings;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 禁用猪人"增援"：拦掉愤怒广播，只保留被攻击者自己的愤怒。
 */
@Mixin(PiglinAi.class)
public abstract class PiglinReinforcementMixin {



    /** 所有广播都先取附近成年猪人列表；返回空表就没有"增援目标"，但被打的猪人自己仍会愤怒。 */
    @Inject(method = "getAdultPiglins", at = @At("RETURN"), cancellable = true, require = 0)
    private static void sanr$noTargets(net.minecraft.world.entity.monster.piglin.AbstractPiglin piglin,
                                       CallbackInfoReturnable<java.util.List<net.minecraft.world.entity.monster.piglin.AbstractPiglin>> cir) {
        if (SanrCarpetSettings.sanrDisablePiglinReinforcement) {
            cir.setReturnValue(java.util.List.of());
        }
    }

    /** 最早的一层：被打的猪人不再走愤怒/广播链路。 */
    @Inject(method = "wasHurtBy", at = @At("HEAD"), cancellable = true, require = 0)
    private static void sanr$noRetaliation(net.minecraft.server.level.ServerLevel level,
                                           net.minecraft.world.entity.monster.piglin.Piglin piglin,
                                           net.minecraft.world.entity.LivingEntity attacker,
                                           CallbackInfo ci) {
        if (SanrCarpetSettings.sanrDisablePiglinReinforcement) {
            ci.cancel();
        }
    }

    /** 附近猪人一起打你。 */
    @Inject(method = "broadcastAngerTarget", at = @At("HEAD"), cancellable = true, require = 0)
    private static void sanr$noBroadcast(ServerLevel level, AbstractPiglin piglin,
                                          LivingEntity target, CallbackInfo ci) {
        if (SanrCarpetSettings.sanrDisablePiglinReinforcement) {
            ci.cancel();
        }
    }

    /** universalAnger 规则开启时全维度广播。 */
    @Inject(method = "broadcastUniversalAnger", at = @At("HEAD"), cancellable = true, require = 0)
    private static void sanr$noUniversal(ServerLevel level, AbstractPiglin piglin, CallbackInfo ci) {
        if (SanrCarpetSettings.sanrDisablePiglinReinforcement) {
            ci.cancel();
        }
    }

    /** 开箱/挖箱子导致附近猪人集体愤怒。 */
    @Inject(method = "angerNearbyPiglins", at = @At("HEAD"), cancellable = true, require = 0)
    private static void sanr$noChestAnger(ServerLevel level, Player player,
                                          boolean angry, CallbackInfo ci) {
        if (SanrCarpetSettings.sanrDisablePiglinReinforcement) {
            ci.cancel();
        }
    }
}
