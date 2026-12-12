package com.xiaohe66.carpet.mixin;

import com.xiaohe66.carpet.SanrCarpetSettings;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.behavior.TransportItemsBetweenContainers;
import net.minecraft.world.entity.ai.behavior.TransportItemsBetweenContainers.TransportItemTarget;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * 信任导航：路径在走就不跑 A* 校验。
 *
 * 原版 hasValidTravellingPath 内部调 navigation.createPath() 重新寻路，
 * 但 PathNavigation 自己就在维护路径（目标移动超过 2 格才重算）。
 * 这里在「路径非空且未走完」时直接返回 true，省掉这次寻路；
 * 路径走完或中断后仍走原版逻辑，保留目标失效的兜底。
 */
@Mixin(TransportItemsBetweenContainers.class)
public abstract class TransportTrustNavigationMixin {

    /** 连续信任的上限：超过就放行一次原版校验，避免被卡住时永久信任。 */
    private static final int MAX_CONSECUTIVE_TRUST = 200;
    private static final Map<PathfinderMob, int[]> TRUST_COUNT = new WeakHashMap<>();

    @Inject(method = "hasValidTravellingPath", at = @At("HEAD"), cancellable = true, require = 1)
    private void sanr$trustNavigation(Level level, TransportItemTarget target, PathfinderMob body,
                                      CallbackInfoReturnable<Boolean> cir) {
        if (!SanrCarpetSettings.sanrCopperGolemTrustNavigation || target == null) {
            return;
        }
        var nav = body.getNavigation();
        var path = nav.getPath();
        if (path == null || nav.isDone()) {
            TRUST_COUNT.remove(body);
            return;
        }
        // 关键：路径必须真的能走到目标。
        // 目标不可达时原版会返回一条"只有起点"的退化路径（done=false, canReach=false），
        // 若把它当成有效路径，傀儡会永远信任一条走不通的路，再也不换目标 → 卡死。
        if (!path.canReach()) {
            TRUST_COUNT.remove(body);
            return;
        }
        int[] counter = TRUST_COUNT.computeIfAbsent(body, k -> new int[1]);
        if (counter[0] >= MAX_CONSECUTIVE_TRUST) {
            // 长时间没走完 → 停止信任，交给原版判定（会标记不可达并进冷却）
            counter[0] = 0;
            return;
        }
        counter[0]++;
        cir.setReturnValue(true);
    }
}
