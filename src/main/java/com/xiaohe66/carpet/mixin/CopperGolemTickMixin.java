package com.xiaohe66.carpet.mixin;

import com.xiaohe66.carpet.SanrCarpetSettings;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 铜傀儡的氧化 / 石化推进。
 *
 * 分类机里的铜傀儡一旦完全氧化就会随机石化成雕像，分拣永久停止。
 * sanrCopperGolemNoWeathering 打开时不推进氧化计时、不石化。
 */
@Mixin(CopperGolem.class)
public abstract class CopperGolemTickMixin {

    @Inject(method = "updateWeathering", at = @At("HEAD"), cancellable = true, require = 1)
    private void sanr$noWeathering(ServerLevel level, RandomSource random, long gameTime, CallbackInfo ci) {
        if (SanrCarpetSettings.sanrCopperGolemNoWeathering) {
            ci.cancel();
        }
    }
}
