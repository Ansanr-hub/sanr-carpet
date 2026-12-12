package com.xiaohe66.carpet.mixin;

import com.xiaohe66.carpet.SanrCarpetSettings;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.piglin.PiglinBrute;
import net.minecraft.world.entity.monster.piglin.PiglinBruteAi;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 猪灵蛮兵走自己的 PiglinBruteAi.wasHurtBy，不在 PiglinAi 里。 */
@Mixin(PiglinBruteAi.class)
public abstract class PiglinBruteReinforceMixin {

    @Inject(method = "wasHurtBy", at = @At("HEAD"), cancellable = true, require = 0)
    private static void sanr$noBruteAnger(ServerLevel level, PiglinBrute brute, LivingEntity attacker,
                                         CallbackInfo ci) {
        if (SanrCarpetSettings.sanrDisablePiglinReinforcement) {
            ci.cancel();
        }
    }
}
