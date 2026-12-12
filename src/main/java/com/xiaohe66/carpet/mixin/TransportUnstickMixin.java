package com.xiaohe66.carpet.mixin;

import com.xiaohe66.carpet.SanrCarpetSettings;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.behavior.TransportItemsBetweenContainers;
import net.minecraft.world.entity.ai.behavior.TransportItemsBetweenContainers.TransportItemTarget;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashSet;
import java.util.Set;

/**
 * 卡死兜底（三级）：
 *  1) 贴着目标（<=1.5 格）却 40 tick 没进入交互 → 强制开始交互（直接干活）
 *  2) 目标不可达 canReach=false 持续 40 tick → 目标写 UNREACHABLE + 冷却，换下一个箱子
 *  3) 有目标但完全没有路径持续 40 tick → 清 WALK_TARGET + 冷却，重新寻路
 */
@Mixin(TransportItemsBetweenContainers.class)
public abstract class TransportUnstickMixin {

    @Shadow private TransportItemTarget target;

    @Unique private int sanr$stuck;

    @Inject(method = "tick", at = @At("HEAD"), require = 1)
    private void sanr$unstick(ServerLevel level, PathfinderMob body, long gameTime, CallbackInfo ci) {
        if (!SanrCarpetSettings.sanrCopperGolemUnstickStalled || this.target == null) {
            this.sanr$stuck = 0;
            return;
        }
        var path = body.getNavigation().getPath();
        boolean unreachable = path != null && !path.canReach();
        boolean noPath = path == null && !body.getNavigation().isInProgress();

        if (!unreachable && !noPath) {
            this.sanr$stuck = 0;
            return;
        }
        if (++this.sanr$stuck < 40) {
            return;
        }
        this.sanr$stuck = 0;

        // 就在旁边（2 格内）→ 直接强制进入交互，不再等寻路结果
        if (body.blockPosition().distSqr(this.target.pos()) <= 4) {
            body.getNavigation().stop();
            ((TransportInteractionInvoker) (Object) this).sanr$startInteraction(this.target, body);
            return;
        }

        var brain = body.getBrain();
        var unreachableSet = new HashSet<>(brain.getMemory(
                MemoryModuleType.UNREACHABLE_TRANSPORT_BLOCK_POSITIONS).orElse(Set.of()));
        unreachableSet.add(GlobalPos.of(level.dimension(), this.target.pos()));
        brain.setMemory(MemoryModuleType.UNREACHABLE_TRANSPORT_BLOCK_POSITIONS, unreachableSet);
        brain.eraseMemory(MemoryModuleType.WALK_TARGET);
        brain.setMemory(MemoryModuleType.TRANSPORT_ITEMS_COOLDOWN_TICKS, 20);
        body.getNavigation().stop();
    }
}
