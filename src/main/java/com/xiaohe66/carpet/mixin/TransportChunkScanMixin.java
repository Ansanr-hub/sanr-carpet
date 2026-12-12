package com.xiaohe66.carpet.mixin;

import com.xiaohe66.carpet.SanrCarpetSettings;
import net.minecraft.world.entity.ai.behavior.TransportItemsBetweenContainers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 收紧搬运目标搜索时的区块扫描范围。
 *
 * 原版：
 *   ChunkPos.rangeClosed(所在区块, floorDiv(水平半径, 16) + 1)
 *   半径 16 → 2 → 5×5 = 25 个区块
 *   半径 32 → 3 → 7×7 = 49 个区块
 *
 * 实际只需要 ceil(半径 / 16)：
 *   半径 16 → 1 → 3×3 = 9 个区块
 *   半径 32 → 2 → 5×5 = 25 个区块
 *
 * 为什么多出来的那一圈一定是浪费：
 *   搜索包围盒是 blockPosition().inflate(半径)。傀儡站在区块最边缘时，
 *   半径 16 最多跨到相邻 1 个区块；外圈区块里的方块实体全部会被
 *   isTargetValidToPick 里的 AABB 判断丢掉。
 *   半径不是 16 的整数倍时（例如 8 / 12 / 24）两者结果相同，不受影响。
 */
@Mixin(TransportItemsBetweenContainers.class)
public abstract class TransportChunkScanMixin {

    @Redirect(
            method = "getTransportTarget",
            at = @At(
                    value = "INVOKE",
                    target = "Ljava/lang/Math;floorDiv(II)I"
            ),
            require = 1
    )
    private int sanr$tightChunkRadius(int horizontalRadius, int chunkSize) {
        if (!SanrCarpetSettings.sanrCopperGolemTightChunkScan) {
            return Math.floorDiv(horizontalRadius, chunkSize);
        }

        // 原版拿到返回值后还会 +1，所以这里先减 1，保证最终等于 ceil(半径 / 16)。
        // 半径 >= 1 时 floorDiv(半径 + 15, 16) >= 1，减 1 不会为负。
        int needed = Math.floorDiv(horizontalRadius + (chunkSize - 1), chunkSize);
        return Math.max(0, needed - 1);
    }
}
