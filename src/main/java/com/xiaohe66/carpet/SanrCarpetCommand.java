package com.xiaohe66.carpet;

import com.xiaohe66.carpet.mixin.CopperGolemBrainInvoker;
import com.xiaohe66.carpet.mixin.CopperGolemChestAccess;
import com.xiaohe66.carpet.mixin.LivingEntityBrainSetter;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import net.minecraft.world.entity.animal.golem.CopperGolemState;

/**
 * /sanrcarpet reloadai
 *
 * 部分规则（SimpleAi / CustomRadius / 两个半径）在 Brain 构建时读取，
 * 已经生成的傀儡不会自动套用。这个命令强制重建已加载铜傀儡的 Brain，
 * 省得走远让区块卸载再回来。
 */
public final class SanrCarpetCommand {

    private SanrCarpetCommand() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("sanrcarpet")
                        .then(Commands.literal("ironfarmzone")
                                .requires(source -> source.permissions().hasPermission(
                                        new Permission.HasCommandLevel(PermissionLevel.GAMEMASTERS)))
                                // /sanrcarpet ironfarmzone here —— 选中/取消玩家脚下区块
                                .then(Commands.literal("here").executes(ctx -> {
                                    if (!SanrCarpetSettings.sanrVillagerIronFarmAi) {
                                        ctx.getSource().sendFailure(Component.literal(
                                                "[SanrCarpet] 请先开启规则 sanrVillagerIronFarmAi true"));
                                        return 0;
                                    }
                                    ServerLevel level = ctx.getSource().getLevel();
                                    var cp = net.minecraft.world.level.ChunkPos.containing(
                                            BlockPos.containing(ctx.getSource().getPosition()));
                                    boolean selected;
                                    if (IronFarmZone.contains(level.dimension(), cp)) {
                                        IronFarmZone.remove(level.dimension(), cp);
                                        selected = false;
                                    } else {
                                        IronFarmZone.add(level.dimension(), cp);
                                        selected = true;
                                    }
                                    int refreshed = IronFarmZone.refreshVillagersInChunk(level, cp);
                                    final int n = refreshed;
                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                            "[SanrCarpet] 区块 [" + cp.x() + ", " + cp.z() + "] 已"
                                                    + (selected ? "§a加入" : "§c移出")
                                                    + "§f刷铁精简白名单，立即重建了 " + n + " 只村民的 AI"
                                                    + (selected ? "" : "（该区块村民已恢复原版 AI）")), false);
                                    return selected ? 1 : 0;
                                }))
                                // /sanrcarpet ironfarmzone list
                                .then(Commands.literal("list").executes(ctx -> {
                                    java.util.List<String> lines = IronFarmZone.list();
                                    if (lines.isEmpty()) {
                                        ctx.getSource().sendSuccess(() -> Component.literal(
                                                "[SanrCarpet] 刷铁白名单为空 —— 当前没有村民套用刷铁精简"), false);
                                        return 0;
                                    }
                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                            "[SanrCarpet] 已选 " + lines.size() + " 个刷铁区块："), false);
                                    for (String line : lines) {
                                        ctx.getSource().sendSuccess(() -> Component.literal(line), false);
                                    }
                                    return lines.size();
                                }))
                                // /sanrcarpet ironfarmzone clear
                                .then(Commands.literal("clear").executes(ctx -> {
                                    int cleared = IronFarmZone.clear();
                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                            "[SanrCarpet] 已清空 " + cleared + " 个刷铁区块，全服村民恢复原版 AI"
                                                    + "（已加载村民需 /sanrcarpet ironfarmzone refresh 重建）"), false);
                                    return cleared;
                                }))
                                // /sanrcarpet ironfarmzone refresh
                                .then(Commands.literal("refresh").executes(ctx -> {
                                    ServerLevel level = ctx.getSource().getLevel();
                                    var cp = net.minecraft.world.level.ChunkPos.containing(
                                            BlockPos.containing(ctx.getSource().getPosition()));
                                    int n = IronFarmZone.refreshVillagersInChunk(level, cp);
                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                            "[SanrCarpet] 已重建刷铁区块 [" + cp.x() + ", " + cp.z()
                                                    + "] 内 " + n + " 只村民的 AI"), false);
                                    return n;
                                })))
                        .then(Commands.literal("villagerzone")
                                .requires(source -> source.permissions().hasPermission(
                                        new Permission.HasCommandLevel(PermissionLevel.GAMEMASTERS)))
                                // /sanrcarpet villagerzone here —— 选中/取消玩家脚下区块
                                .then(Commands.literal("here").executes(ctx -> {
                                    if (!SanrCarpetSettings.sanrVillagerTradeOnlyAi) {
                                        ctx.getSource().sendFailure(Component.literal(
                                                "[SanrCarpet] 请先开启规则 sanrVillagerTradeOnlyAi true"));
                                        return 0;
                                    }
                                    ServerLevel level = ctx.getSource().getLevel();
                                    var cp = net.minecraft.world.level.ChunkPos.containing(
                                            BlockPos.containing(ctx.getSource().getPosition()));
                                    boolean selected;
                                    if (VillagerZone.contains(level.dimension(), cp)) {
                                        VillagerZone.remove(level.dimension(), cp);
                                        selected = false;
                                    } else {
                                        VillagerZone.add(level.dimension(), cp);
                                        selected = true;
                                    }
                                    int refreshed = VillagerZone.refreshVillagersInChunk(level, cp);
                                    final int n = refreshed;
                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                            "[SanrCarpet] 区块 [" + cp.x() + ", " + cp.z() + "] 已"
                                                    + (selected ? "§a加入" : "§c移出")
                                                    + "§f村民精简白名单，立即重建了 " + n + " 只村民的 AI"
                                                    + (selected ? "" : "（该区块村民已恢复原版 AI）")), false);
                                    return selected ? 1 : 0;
                                }))
                                // /sanrcarpet villagerzone list —— 列出已选区块
                                .then(Commands.literal("list").executes(ctx -> {
                                    java.util.List<String> lines = VillagerZone.list();
                                    if (lines.isEmpty()) {
                                        ctx.getSource().sendSuccess(() -> Component.literal(
                                                "[SanrCarpet] 白名单为空 —— 当前所有村民都不精简"), false);
                                        return 0;
                                    }
                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                            "[SanrCarpet] 已选 " + lines.size() + " 个村民精简区块："), false);
                                    for (String line : lines) {
                                        ctx.getSource().sendSuccess(() -> Component.literal(line), false);
                                    }
                                    return lines.size();
                                }))
                                // /sanrcarpet villagerzone clear —— 清空（恢复全服）
                                .then(Commands.literal("clear").executes(ctx -> {
                                    int cleared = VillagerZone.clear();
                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                            "[SanrCarpet] 已清空 " + cleared + " 个区块，全服村民恢复原版 AI"
                                                    + "（已加载村民需 /sanrcarpet villagerzone refresh 重建）"), false);
                                    return cleared;
                                }))
                                // /sanrcarpet villagerzone refresh —— 重建玩家所在区块村民 brain
                                .then(Commands.literal("refresh").executes(ctx -> {
                                    ServerLevel level = ctx.getSource().getLevel();
                                    var cp = net.minecraft.world.level.ChunkPos.containing(
                                            BlockPos.containing(ctx.getSource().getPosition()));
                                    int n = VillagerZone.refreshVillagersInChunk(level, cp);
                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                            "[SanrCarpet] 已重建区块 [" + cp.x() + ", " + cp.z()
                                                    + "] 内 " + n + " 只村民的 AI"), false);
                                    return n;
                                })))
                        .then(Commands.literal("reloadai")
                                .requires(source -> source.permissions().hasPermission(
                                        new Permission.HasCommandLevel(PermissionLevel.GAMEMASTERS)))
                                .executes(ctx -> {
                                    int count = 0;
                                    for (ServerLevel level : ctx.getSource().getServer().getAllLevels()) {
                                        for (Entity entity : level.getAllEntities()) {
                                            if (entity instanceof CopperGolem golem) {
                                                rebuild(golem, level);
                                                count++;
                                            }
                                        }
                                    }
                                    final int total = count;
                                    ctx.getSource().sendSuccess(
                                            () -> Component.literal("[SanrCarpet] 已重建 " + total + " 只铜傀儡的 AI"),
                                            false);
                                    return total;
                                }))
                        .then(Commands.literal("clearmemory")
                                .requires(source -> source.permissions().hasPermission(
                                        new Permission.HasCommandLevel(PermissionLevel.GAMEMASTERS)))
                                .executes(ctx -> {
                                    ServerLevel level = ctx.getSource().getLevel();
                                    int n = 0;
                                    for (Entity entity : level.getAllEntities()) {
                                        if (entity instanceof CopperGolem golem) {
                                            var brain = golem.getBrain();
                                            brain.eraseMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.VISITED_BLOCK_POSITIONS);
                                            brain.eraseMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.UNREACHABLE_TRANSPORT_BLOCK_POSITIONS);
                                            brain.eraseMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.TRANSPORT_ITEMS_COOLDOWN_TICKS);
                                            brain.eraseMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
                                            brain.eraseMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.WALK_TARGET);
                                            golem.setState(net.minecraft.world.entity.animal.golem.CopperGolemState.IDLE);
                                            golem.getNavigation().stop();
                                            n++;
                                        }
                                    }
                                    final int total = n;
                                    ctx.getSource().sendSuccess(
                                            () -> Component.literal("[SanrCarpet] 已清空 " + total + " 只铜傀儡的访问/不可达/冷却记忆"), false);
                                    return total;
                                }))
                        .then(Commands.literal("fixopen")
                                .requires(source -> source.permissions().hasPermission(
                                        new Permission.HasCommandLevel(PermissionLevel.GAMEMASTERS)))
                                .executes(ctx -> {
                                    ServerLevel level = ctx.getSource().getLevel();
                                    int fixed = 0;
                                    for (Entity entity : level.getAllEntities()) {
                                        if (!(entity instanceof CopperGolem golem)) {
                                            continue;
                                        }
                                        BlockPos opened = ((CopperGolemChestAccess) golem).sanr$getOpenedChestPos();
                                        if (opened != null) {
                                            if (level.getBlockEntity(opened) instanceof Container c
                                                    && c.getEntitiesWithContainerOpen().contains(golem)) {
                                                c.stopOpen(golem);
                                                fixed++;
                                            }
                                            golem.clearOpenedChestPos();
                                        }
                                        // 兜底：IDLE 但被记在某个箱子的占用列表里 → 释放
                                        var wt = golem.getBrain().getMemory(
                                                net.minecraft.world.entity.ai.memory.MemoryModuleType.WALK_TARGET);
                                        if (wt.isPresent()
                                                && level.getBlockEntity(wt.get().getTarget().currentBlockPosition()) instanceof Container c2
                                                && c2.getEntitiesWithContainerOpen().contains(golem)) {
                                            c2.stopOpen(golem);
                                            fixed++;
                                        }
                                    }
                                    final int n = fixed;
                                    ctx.getSource().sendSuccess(
                                            () -> Component.literal("[SanrCarpet] 已释放 " + n + " 处残留箱子占用"), false);
                                    return fixed;
                                }))
                        .then(Commands.literal("trace")
                                .executes(ctx -> {
                                    CopperGolem golem = nearestGolem(ctx.getSource().getLevel(),
                                            ctx.getSource().getPosition());
                                    if (golem == null) {
                                        ctx.getSource().sendFailure(Component.literal("[SanrCarpet] 16 格内没有铜傀儡"));
                                        return 0;
                                    }
                                    com.xiaohe66.carpet.SanrDebug.trace(golem);
                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                            "[SanrCarpet] 开始追踪 实体#" + golem.getId()
                                                    + " @" + golem.blockPosition().toShortString()
                                                    + "，每 tick 输出到日志；用 /sanrcarpet trace off 停止"), false);
                                    return 1;
                                })
                                .then(Commands.literal("off")
                                        .executes(ctx -> {
                                            com.xiaohe66.carpet.SanrDebug.clear();
                                            ctx.getSource().sendSuccess(
                                                    () -> Component.literal("[SanrCarpet] 已停止追踪"), false);
                                            return 1;
                                        })))
                        .then(Commands.literal("dump")
                                .executes(ctx -> {
                                    ServerLevel level = ctx.getSource().getLevel();
                                    CopperGolem golem = nearestGolem(level, ctx.getSource().getPosition());
                                    if (golem == null) {
                                        ctx.getSource().sendFailure(Component.literal("[SanrCarpet] 16 格内没有铜傀儡"));
                                        return 0;
                                    }
                                    for (String line : dump(level, golem)) {
                                        ctx.getSource().sendSuccess(() -> Component.literal(line), false);
                                    }
                                    return 1;
                                }))
                        .then(Commands.literal("debug")
                                .executes(ctx -> {
                                    ServerLevel level = ctx.getSource().getLevel();
                                    CopperGolem golem = nearestGolem(level, ctx.getSource().getPosition());
                                    if (golem == null) {
                                        ctx.getSource().sendFailure(Component.literal("[SanrCarpet] 16 格内没有铜傀儡"));
                                        return 0;
                                    }
                                    for (String line : diagnose(level, golem)) {
                                        ctx.getSource().sendSuccess(() -> Component.literal(line), false);
                                    }
                                    return 1;
                                }))));
    }

    private static CopperGolem nearestGolem(ServerLevel level, net.minecraft.world.phys.Vec3 from) {
        CopperGolem best = null;
        double bestDist = 16.0 * 16.0;
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof CopperGolem golem) {
                double d = entity.position().distanceToSqr(from);
                if (d < bestDist) {
                    bestDist = d;
                    best = golem;
                }
            }
        }
        return best;
    }

    private static java.util.List<String> diagnose(ServerLevel level, CopperGolem golem) {
        java.util.List<String> out = new java.util.ArrayList<>();
        var brain = golem.getBrain();
        out.add("§b[诊断] §f坐标 " + golem.blockPosition().toShortString()
                + " §7state=§f" + golem.getState()
                + " §7手持=§f" + (golem.getMainHandItem().isEmpty() ? "空" : golem.getMainHandItem().getItem())
                + " §7开箱=§f" + ((CopperGolemChestAccess) golem).sanr$getOpenedChestPos());
        out.add("§7活动=§f" + brain.getActiveActivities()
                + " §7非核心=§f" + brain.getActiveNonCoreActivity().orElse(null));
        var cooldown = brain.getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.TRANSPORT_ITEMS_COOLDOWN_TICKS);
        out.add("§7冷却记忆=§f" + cooldown.orElse(null)
                + " §7WALK_TARGET=§f" + brain.hasMemoryValue(net.minecraft.world.entity.ai.memory.MemoryModuleType.WALK_TARGET)
                + " §7路径=§f" + (golem.getNavigation().getPath() == null ? "无" : (golem.getNavigation().isDone() ? "已走完" : "进行中"))
                + " §7寻路完成=§f" + golem.getNavigation().isDone());
        var nav2 = golem.getNavigation();
        var path = nav2.getPath();
        String pathInfo = "无";
        if (path != null) {
            pathInfo = "节点=" + path.getNodeCount()
                    + " 下一个=" + path.getNextNodeIndex()
                    + " 终点=" + path.getEndNode().asBlockPos().toShortString()
                    + " canReach=" + path.canReach();
        }
        out.add("§7路径细节=§f" + pathInfo
                + " §7isInProgress=§f" + nav2.isInProgress()
                + " §7isNoAi=§f" + golem.isNoAi()
                + " §7onGround=§f" + golem.onGround());
        out.add("§7速度=§f" + String.format("%.3f", golem.getDeltaMovement().length())
                + " §7moveCtrl速度=§f" + golem.getMoveControl().getSpeedModifier()
                + " §7Leashed=§f" + golem.isLeashed()
                + " §7Passenger=§f" + golem.isPassenger());

        var walk = brain.getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.WALK_TARGET);
        if (walk.isPresent()) {
            var tp = walk.get().getTarget().currentBlockPosition();
            out.add("§7WALK_TARGET 指向=§f" + tp.toShortString()
                    + " §7距离=§f" + String.format("%.1f", Math.sqrt(tp.distSqr(golem.blockPosition())))
                    + " §7closeEnough=§f" + walk.get().getCloseEnoughDist());
        }
        out.add("§7CANT_REACH_SINCE=§f" + brain.getMemory(
                net.minecraft.world.entity.ai.memory.MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE).orElse(null));
        int visitedSize = brain.getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.VISITED_BLOCK_POSITIONS)
                .map(java.util.Set::size).orElse(0);
        int unreachableSize = brain.getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.UNREACHABLE_TRANSPORT_BLOCK_POSITIONS)
                .map(java.util.Set::size).orElse(0);
        out.add("§7VISITED=§f" + visitedSize + " §7UNREACHABLE=§f" + unreachableSize);

        if (walk.isPresent()) {
            BlockPos tp = walk.get().getTarget().currentBlockPosition();
            if (level.getBlockEntity(tp) instanceof Container c) {
                var users = c.getEntitiesWithContainerOpen();
                out.add("§e目标箱子正在被使用人数=§f" + users.size()
                        + (users.contains(golem) ? " §c(包含自己！)" : ""));
                if (!users.isEmpty()) {
                    out.add("§c→ 有人占用该箱子，傀儡在排队等待；若这些傀儡其实没在交互，就是残留占用");
                }
            }
        }
        int h = SanrCarpetSettings.horizontalRadius();
        int v = SanrCarpetSettings.verticalRadius();
        net.minecraft.world.phys.AABB box = new net.minecraft.world.phys.AABB(golem.blockPosition()).inflate(h, v, h);
        int src = 0, dst = 0, total = 0;
        var cp = net.minecraft.world.level.ChunkPos.containing(golem.blockPosition());
        int r = (int) Math.ceil(h / 16.0);
        for (var c : net.minecraft.world.level.ChunkPos.rangeClosed(cp, r).toList()) {
            var chunk = level.getChunkSource().getChunkNow(c.x(), c.z());
            if (chunk == null) {
                continue;
            }
            for (var be : chunk.getBlockEntities().values()) {
                var bp = be.getBlockPos();
                if (!box.contains(bp.getX() + 0.5, bp.getY() + 0.5, bp.getZ() + 0.5)) {
                    continue;
                }
                total++;
                var st = level.getBlockState(bp);
                if (st.is(net.minecraft.tags.BlockTags.COPPER_CHESTS)) {
                    src++;
                }
                if (st.is(net.minecraft.world.level.block.Blocks.CHEST)
                        || st.is(net.minecraft.world.level.block.Blocks.TRAPPED_CHEST)) {
                    dst++;
                }
            }
        }
        out.add("§7半径=§f" + h + "×" + v
                + " §7范围内容器=§f" + total
                + " §7铜箱(可取)=§f" + src
                + " §7普通箱(可送)=§f" + dst);
        if (src == 0 && dst == 0) {
            out.add("§c→ 范围内找不到任何目标，傀儡会一直进冷却（半径太小或箱子不在范围内）");
        } else if (golem.getMainHandItem().isEmpty() && src == 0) {
            out.add("§c→ 手上没东西但范围内没有铜箱：无处可取");
        } else if (!golem.getMainHandItem().isEmpty() && dst == 0) {
            out.add("§c→ 手上有东西但范围内没有普通箱：无处可送");
        }
        return out;
    }

    private static java.util.List<String> dump(ServerLevel level, CopperGolem golem) {
        java.util.List<String> out = new java.util.ArrayList<>();
        var brain = golem.getBrain();
        var nav = golem.getNavigation();
        var path = nav.getPath();
        out.add("§b[DUMP] §f实体#" + golem.getId() + " tickCount=" + golem.tickCount
                + " 坐标=" + golem.blockPosition().toShortString());
        out.add("§7state=§f" + golem.getState()
                + " §7手持=§f" + (golem.getMainHandItem().isEmpty() ? "空" : golem.getMainHandItem().getItem())
                + " §7开箱=§f" + ((CopperGolemChestAccess) golem).sanr$getOpenedChestPos()
                + " §7noAi=§f" + golem.isNoAi() + " §7onGround=§f" + golem.onGround()
                + " §7leashed=§f" + golem.isLeashed() + " §7passenger=§f" + golem.isPassenger());
        out.add("§7活动=§f" + brain.getActiveActivities());
        StringBuilder running = new StringBuilder();
        for (var b : brain.getRunningBehaviors()) {
            running.append(b.getClass().getSimpleName()).append(' ');
        }
        out.add("§7运行中的行为=§f" + (running.length() == 0 ? "无" : running.toString().trim()));
        out.add("§7路径=§f" + (path == null ? "null"
                : ("nodes=" + path.getNodeCount() + " next=" + path.getNextNodeIndex()
                   + " done=" + path.isDone() + " canReach=" + path.canReach()
                   + " end=" + path.getEndNode().asBlockPos().toShortString()))
                + " §7navDone=§f" + nav.isDone() + " §7inProg=§f" + nav.isInProgress());
        out.add("§7速度=§f" + String.format("%.3f", golem.getDeltaMovement().length())
                + " §7moveCtrl=§f" + golem.getMoveControl().getSpeedModifier());
        var walk = brain.getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.WALK_TARGET);
        out.add("§7WALK_TARGET=§f" + walk.map(w -> w.getTarget().currentBlockPosition().toShortString()
                        + " closeEnough=" + w.getCloseEnoughDist() + " speed=" + w.getSpeedModifier())
                .orElse("无"));
        out.add("§7冷却=§f" + brain.getMemory(
                        net.minecraft.world.entity.ai.memory.MemoryModuleType.TRANSPORT_ITEMS_COOLDOWN_TICKS).orElse(null)
                + " §7CANT_REACH=§f" + brain.getMemory(
                        net.minecraft.world.entity.ai.memory.MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE).orElse(null)
                + " §7VISITED=§f" + brain.getMemory(
                        net.minecraft.world.entity.ai.memory.MemoryModuleType.VISITED_BLOCK_POSITIONS)
                        .map(java.util.Set::size).orElse(0)
                + " §7UNREACHABLE=§f" + brain.getMemory(
                        net.minecraft.world.entity.ai.memory.MemoryModuleType.UNREACHABLE_TRANSPORT_BLOCK_POSITIONS)
                        .map(java.util.Set::size).orElse(0));
        return out;
    }

    private static void rebuild(CopperGolem golem, ServerLevel level) {
        // 先安全收尾：如果正开着箱子，必须 close（否则 openCount 永远 > 0，
        // 别的傀儡 shouldQueueForTarget 会一直看到"有人在用"，永久排队）
        BlockPos opened = ((CopperGolemChestAccess) golem).sanr$getOpenedChestPos();
        if (opened != null && level.getBlockEntity(opened) instanceof Container container) {
            if (container.getEntitiesWithContainerOpen().contains(golem)) {
                container.stopOpen(golem);
            }
        }
        golem.clearOpenedChestPos();
        golem.setState(CopperGolemState.IDLE);

        Brain<CopperGolem> brain = ((CopperGolemBrainInvoker) golem).sanr$makeBrain(Brain.Packed.EMPTY);
        ((LivingEntityBrainSetter) golem).sanr$setBrain(brain);
    }
}
