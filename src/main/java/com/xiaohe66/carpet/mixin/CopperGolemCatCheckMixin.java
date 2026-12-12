package com.xiaohe66.carpet.mixin;

import com.xiaohe66.carpet.SanrCarpetSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.behavior.TransportItemsBetweenContainers;
import net.minecraft.world.entity.ai.behavior.TransportItemsBetweenContainers.TransportItemTarget;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 只跳过「铜傀儡搬运目标检查」里的猫查询 —— 不碰全局 ChestBlock。
 *
 * hasValidTarget() 每 tick 调 isTargetBlocked() → ChestBlock.isChestBlockedAt()
 *   = isBlockedChestByBlock（读上方方块，便宜）
 *   + isCatSittingOnChest（getEntitiesOfClass(Cat.class, AABB)，完整实体查询）
 *
 * 规则开启时自己只做上半部分（上方方块遮挡），把猫查询省掉。
 * 玩家开箱、漏斗、其它 mod 的 ChestBlock.isChestBlockedAt 完全不受影响。
 *
 * （之前注入 ChestBlock.isCatSittingOnChest 是错的：那是全局方法，
 *   会让所有箱子的猫检查都失效，与「只优化铜傀儡」不符。）
 */
@Mixin(TransportItemsBetweenContainers.class)
public abstract class CopperGolemCatCheckMixin {

    @Inject(method = "isTargetBlocked", at = @At("HEAD"), cancellable = true, require = 1)
    private void sanr$targetBlockedWithoutCatQuery(Level level, TransportItemTarget target,
                                                   CallbackInfoReturnable<Boolean> cir) {
        if (!SanrCarpetSettings.sanrCopperGolemSkipCatCheck) {
            return;
        }

        BlockPos above = target.pos().above();
        boolean blockedByBlock = level.getBlockState(above).isRedstoneConductor(level, above);
        cir.setReturnValue(blockedByBlock);
    }
}
