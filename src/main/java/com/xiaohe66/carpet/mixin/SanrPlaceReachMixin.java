package com.xiaohe66.carpet.mixin;

import com.xiaohe66.carpet.SanrCarpetSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundBlockChangedAckPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;

/**
 * 放宽放置命中点校验。
 *
 * 原版会拒绝命中点偏离目标方块超过 1 格的 UseItemOnPacket（高延迟下投影打印机常见）。
 * 这里不丢弃，而是用**玩家视线与该方块的交点**重建命中点：
 *  - 保留原始 face（朝向由 face + 玩家 yaw 决定）
 *  - 落点保留在方块表面，台阶/活板门这类依赖点击位置的方块状态才对
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class SanrPlaceReachMixin {

    @Shadow public ServerPlayer player;

    @Inject(method = "handleUseItemOn", at = @At("HEAD"), cancellable = true)
    private void sanr$relaxPlace(ServerboundUseItemOnPacket packet, CallbackInfo ci) {
        if (!SanrCarpetSettings.sanrRelaxPlaceReach) {
            return;
        }
        BlockHitResult hit = packet.getHitResult();
        BlockPos pos = hit.getBlockPos();
        Vec3 location = hit.getLocation();
        double dx = location.x - pos.getX();
        double dy = location.y - pos.getY();
        double dz = location.z - pos.getZ();
        boolean within = dx >= -1.0D && dx <= 2.0D && dy >= -1.0D && dy <= 2.0D && dz >= -1.0D && dz <= 2.0D;
        if (within) {
            return;
        }

        BlockHitResult fixed = new BlockHitResult(clipToBlock(pos), hit.getDirection(), pos, hit.isInside());
        ItemStack stack = this.player.getItemInHand(packet.getHand());
        this.player.gameMode.useItemOn(this.player, this.player.level(), stack, packet.getHand(), fixed);
        this.player.connection.send(new ClientboundBlockChangedAckPacket(packet.getSequence()));
        ci.cancel();
    }

    /** 玩家视线与目标方块的交点；打不到就退化到方块中心。 */
    private Vec3 clipToBlock(BlockPos pos) {
        AABB box = new AABB(pos).inflate(0.002D);
        Vec3 eye = this.player.getEyePosition();
        Vec3 look = this.player.getViewVector(1.0F).normalize();
        Vec3 end = eye.add(look.scale(64.0D));
        Optional<Vec3> hit = box.clip(eye, end);
        if (hit.isPresent()) {
            return hit.get();
        }
        if (box.contains(eye)) {
            return eye;
        }
        return Vec3.atCenterOf(pos);
    }
}
