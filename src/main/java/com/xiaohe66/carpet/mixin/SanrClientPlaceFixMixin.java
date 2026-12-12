package com.xiaohe66.carpet.mixin;

import com.xiaohe66.carpet.SanrCarpetSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;

/**
 * 客户端修正：发包前把偏离方块的命中点夹回方块表面。
 *
 * 投影打印机在高延迟下会把"玩家眼睛坐标"当成命中点发出去，
 * 服务端因此判定 too far away 并丢弃（表现为放了又消失/状态不对）。
 * 这里用客户端自己精确的视线位置重建命中点，服务端收到的就是合法包，
 * 效果等同于局域网。
 */
@Mixin(ClientPacketListener.class)
public abstract class SanrClientPlaceFixMixin {

    @Unique
    private static final java.util.Set<Integer> SANR_SENDING = java.util.concurrent.ConcurrentHashMap.newKeySet();

    @Inject(method = "send", at = @At("HEAD"), cancellable = true, require = 0)
    private void sanr$fixPlacePacket(Packet<?> packet, CallbackInfo ci) {
        if (!SanrCarpetSettings.sanrRelaxPlaceReach || !(packet instanceof ServerboundUseItemOnPacket use)) {
            return;
        }
        if (SANR_SENDING.contains(use.getSequence())) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        BlockHitResult hit = use.getHitResult();
        BlockPos pos = hit.getBlockPos();
        Vec3 location = hit.getLocation();
        double dx = location.x - pos.getX();
        double dy = location.y - pos.getY();
        double dz = location.z - pos.getZ();
        boolean within = dx >= -1.0D && dx <= 2.0D && dy >= -1.0D && dy <= 2.0D && dz >= -1.0D && dz <= 2.0D;
        if (within) {
            return;
        }

        Vec3 point = sanr$clip(player, pos);
        BlockHitResult fixed = new BlockHitResult(point, hit.getDirection(), pos, hit.isInside());
        SANR_SENDING.add(use.getSequence());
        try {
            player.connection.send(new ServerboundUseItemOnPacket(use.getHand(), fixed, use.getSequence()));
        } finally {
            SANR_SENDING.remove(use.getSequence());
        }
        ci.cancel();
    }

    @Unique
    private static Vec3 sanr$clip(LocalPlayer player, BlockPos pos) {
        AABB box = new AABB(pos).inflate(0.002D);
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1.0F).normalize();
        Optional<Vec3> hit = box.clip(eye, eye.add(look.scale(64.0D)));
        if (hit.isPresent()) {
            return hit.get();
        }
        if (box.contains(eye)) {
            return eye;
        }
        return Vec3.atCenterOf(pos);
    }
}
