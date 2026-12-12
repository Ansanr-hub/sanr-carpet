package com.xiaohe66.carpet.mixin;

import com.xiaohe66.carpet.SanrDebug;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.behavior.TransportItemsBetweenContainers;
import net.minecraft.world.entity.ai.behavior.TransportItemsBetweenContainers.TransportItemState;
import net.minecraft.world.entity.ai.behavior.TransportItemsBetweenContainers.TransportItemTarget;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 只对被 trace 的那只傀儡输出搬运行为的内部状态。 */
@Mixin(TransportItemsBetweenContainers.class)
public abstract class TransportTraceMixin {

    @Shadow private TransportItemState state;
    @Shadow private TransportItemTarget target;
    @Shadow private int ticksSinceReachingTarget;

    @Inject(method = "tick", at = @At("HEAD"), require = 1)
    private void sanr$traceTick(ServerLevel level, PathfinderMob body, long gameTime, CallbackInfo ci) {
        if (!SanrDebug.shouldLog(body)) {
            return;
        }
        var nav = body.getNavigation();
        var path = nav.getPath();
        String pathInfo = path == null ? "null"
                : ("nodes=" + path.getNodeCount() + " next=" + path.getNextNodeIndex()
                   + " done=" + path.isDone() + " canReach=" + path.canReach());
        String golemState = body instanceof CopperGolem g ? g.getState().toString() : "?";
        SanrDebug.log("tick state=" + this.state
                + " target=" + (this.target == null ? "null" : this.target.pos().toShortString())
                + " ticks=" + this.ticksSinceReachingTarget
                + " path=" + pathInfo
                + " navDone=" + nav.isDone() + " inProg=" + nav.isInProgress()
                + " pos=" + body.blockPosition().toShortString()
                + " golemState=" + golemState
                + " speed=" + String.format("%.3f", body.getDeltaMovement().length()));
    }

    @Inject(method = "onReachedTarget", at = @At("HEAD"), require = 1)
    private void sanr$traceReached(TransportItemTarget t, Level level, PathfinderMob body, CallbackInfo ci) {
        if (SanrDebug.shouldLog(body)) {
            SanrDebug.log("onReachedTarget ticks=" + this.ticksSinceReachingTarget
                    + " target=" + t.pos().toShortString());
        }
    }

    @Inject(method = "startQueuing", at = @At("HEAD"), require = 1)
    private void sanr$traceQueue(PathfinderMob body, CallbackInfo ci) {
        if (SanrDebug.shouldLog(body)) {
            SanrDebug.log("startQueuing target=" + (this.target == null ? "null" : this.target.pos().toShortString()));
        }
    }

    @Inject(method = "startOnReachedTargetInteraction", at = @At("HEAD"), require = 1)
    private void sanr$traceInteract(TransportItemTarget t, PathfinderMob body, CallbackInfo ci) {
        if (SanrDebug.shouldLog(body)) {
            SanrDebug.log("startInteraction target=" + t.pos().toShortString());
        }
    }

    @Inject(method = "stop", at = @At("HEAD"), require = 1)
    private void sanr$traceStop(ServerLevel level, PathfinderMob body, long gameTime, CallbackInfo ci) {
        if (SanrDebug.shouldLog(body)) {
            SanrDebug.log("STOP behavior  state=" + this.state
                    + " target=" + (this.target == null ? "null" : this.target.pos().toShortString()));
        }
    }
}
