package com.xiaohe66.carpet.mixin;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.mojang.datafixers.util.Pair;
import com.xiaohe66.carpet.SanrCarpetSettings;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.ActivityData;
import net.minecraft.world.entity.ai.behavior.CountDownCooldownTicks;
import net.minecraft.world.entity.ai.behavior.MoveToTargetSink;
import net.minecraft.world.entity.ai.behavior.TransportItemsBetweenContainers;
import net.minecraft.world.entity.ai.behavior.TransportItemsBetweenContainers.ContainerInteractionState;
import net.minecraft.world.entity.ai.behavior.TransportItemsBetweenContainers.OnTargetReachedInteraction;
import net.minecraft.world.entity.ai.behavior.TransportItemsBetweenContainers.TransportItemTarget;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import net.minecraft.world.entity.animal.golem.CopperGolemState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * 精简铜傀儡的 IDLE / CORE 行为表。
 *
 * 关键：不能把 MoveToTargetSink、InteractWithDoor、TransportItemsBetweenContainers
 * 和 TRANSPORT_ITEMS_COOLDOWN_TICKS 一起删掉 —— 那四项是分类机正常工作的最低要求。
 * 这里只删除与搬运无关的行为：受惊乱跑、盯着玩家看、闲逛。
 *
 * 另外把 TransportItemsBetweenContainers 的水平/垂直搜索半径改成可配置，
 * 默认 16×4（原版 32×8），只要箱子在这个范围内，分类机照常工作。
 */
@Mixin(net.minecraft.world.entity.animal.golem.CopperGolemAi.class)
public abstract class CopperGolemAiMixin {

    /**
     * 精简 AI 下活动表固定为 CORE + IDLE。
     * 稳态下每 tick 的 setActiveActivityToFirstValid(IDLE) 可以跳过，
     * 但必须先确认当前已在 IDLE，否则会把傀儡永久冻结在 CORE。
     */
    @Inject(method = "updateActivity", at = @At("HEAD"), cancellable = true, require = 1)
    private static void sanr$skipActivityUpdate(CopperGolem body, CallbackInfo ci) {
        // 必须依赖 SimpleAi：用户关掉精简 AI、用回原版完整活动表时，
        // 不能擅自取消活动切换（万一原版/其它 mod 加了 schedule，会卡住）。
        // 只有当前已经在 IDLE 时才能跳过：
        // 原版 updateActivity 的唯一作用就是 setActiveActivityToFirstValid([IDLE])，
        // 它同时负责把刚生成/受惊后处于 CORE 的傀儡切回 IDLE。
        // 无条件 cancel 会让傀儡永远停在 CORE（搬运行为只在 IDLE 里）→ 站着不动。
        if (SanrCarpetSettings.sanrCopperGolemSimpleAi
                && SanrCarpetSettings.sanrCopperGolemSkipActivityUpdate
                && body.getBrain().getActiveNonCoreActivity().orElse(null) == Activity.IDLE) {
            ci.cancel();
        }
    }

    @Inject(method = "initCoreActivity", at = @At("HEAD"), cancellable = true, require = 1)
    private static void sanr$simpleCore(CallbackInfoReturnable<ActivityData<CopperGolem>> cir) {
        if (!SanrCarpetSettings.sanrCopperGolemSimpleAi) {
            return;
        }

        // 保留：走向目标、搬运物品、搬运冷却计时。
        // 按用户要求去掉 InteractWithDoor —— 铜傀儡不再开门（分类室需保持通道畅通）。
        cir.setReturnValue(ActivityData.<CopperGolem>create(
                net.minecraft.world.entity.schedule.Activity.CORE,
                0,
                ImmutableList.of(
                        new MoveToTargetSink(),
                        new CountDownCooldownTicks(MemoryModuleType.TRANSPORT_ITEMS_COOLDOWN_TICKS)
                )
        ));
    }

    @Inject(method = "initIdleActivity", at = @At("HEAD"), cancellable = true, require = 1)
    private static void sanr$simpleIdle(CallbackInfoReturnable<ActivityData<CopperGolem>> cir) {
        if (!SanrCarpetSettings.sanrCopperGolemSimpleAi) {
            return;
        }

        int horizontal = SanrCarpetSettings.horizontalRadius();
        int vertical = SanrCarpetSettings.verticalRadius();

        Predicate<BlockState> source = block -> block.is(BlockTags.COPPER_CHESTS);
        Predicate<BlockState> destination = block -> block.is(Blocks.CHEST) || block.is(Blocks.TRAPPED_CHEST);

        TransportItemsBetweenContainers transport = new TransportItemsBetweenContainers(
                1.0F,
                source,
                destination,
                horizontal,
                vertical,
                sanr$targetReachedInteractions(),
                sanr$onTravelling(),
                sanr$shouldQueueForTarget()
        );

        // IDLE 只留搬运这一项。原版的看玩家、闲逛、发呆全部移除。
        cir.setReturnValue(ActivityData.<CopperGolem>create(
                net.minecraft.world.entity.schedule.Activity.IDLE,
                ImmutableList.of(Pair.of(0, transport))
        ));
    }

    private static Map<ContainerInteractionState, OnTargetReachedInteraction> sanr$targetReachedInteractions() {
        return ImmutableMap.of(
                ContainerInteractionState.PICKUP_ITEM,
                sanr$onReached(CopperGolemState.GETTING_ITEM, SoundEvents.COPPER_GOLEM_ITEM_GET),
                ContainerInteractionState.PICKUP_NO_ITEM,
                sanr$onReached(CopperGolemState.GETTING_NO_ITEM, SoundEvents.COPPER_GOLEM_ITEM_NO_GET),
                ContainerInteractionState.PLACE_ITEM,
                sanr$onReached(CopperGolemState.DROPPING_ITEM, SoundEvents.COPPER_GOLEM_ITEM_DROP),
                ContainerInteractionState.PLACE_NO_ITEM,
                sanr$onReached(CopperGolemState.DROPPING_NO_ITEM, SoundEvents.COPPER_GOLEM_ITEM_NO_DROP)
        );
    }

    private static OnTargetReachedInteraction sanr$onReached(CopperGolemState state, SoundEvent sound) {
        return (body, target, ticksSinceReachingTarget) -> {
            if (!(body instanceof CopperGolem golem)) {
                return;
            }

            Container container = target.container();
            if (ticksSinceReachingTarget == 1) {
                container.startOpen(golem);
                golem.setOpenedChestPos(target.pos());
                golem.setState(state);
            }

            if (ticksSinceReachingTarget == 9 && sound != null) {
                golem.playSound(sound);
            }

            if (ticksSinceReachingTarget == 60) {
                if (container.getEntitiesWithContainerOpen().contains(body)) {
                    container.stopOpen(golem);
                }
                golem.clearOpenedChestPos();
            }
        };
    }

    private static Consumer<PathfinderMob> sanr$onTravelling() {
        return body -> {
            if (body instanceof CopperGolem golem) {
                golem.clearOpenedChestPos();
                golem.setState(CopperGolemState.IDLE);
            }
        };
    }

    private static Predicate<TransportItemTarget> sanr$shouldQueueForTarget() {
        return target -> target.blockEntity() instanceof ChestBlockEntity chest
                && !chest.getEntitiesWithContainerOpen().isEmpty();
    }
}
