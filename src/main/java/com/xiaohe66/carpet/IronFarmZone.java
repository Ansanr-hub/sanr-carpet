package com.xiaohe66.carpet;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 刷铁机村民精简的「区块白名单」—— 与交易站的 VillagerZone 完全独立。
 *
 * 两套优化互斥是因为保留的 AI 不同：
 * - 交易站保留 WORK（补货）、砍 REST；
 * - 刷铁机保留 REST（睡觉→LAST_SLEPT 是刷铁硬条件）、砍 WORK。
 * 同一区块若同时进两个白名单会语义冲突，故分开存放、分开指令。
 *
 * 默认空集合：不开指令，一只村民都不精简。
 * key = 维度 ResourceKey id + chunk.pack()，避免主世界/地狱/末地 (0,0) 串台。
 */
public final class IronFarmZone {

    private record Key(String dim, long packed) {
    }

    private static final Set<Key> SELECTED = new LinkedHashSet<>();

    private IronFarmZone() {
    }

    private static Key keyOf(ResourceKey<Level> dim, ChunkPos chunk) {
        return new Key(dim.identifier().toString(), chunk.pack());
    }

    public static synchronized boolean contains(ResourceKey<Level> dim, ChunkPos chunk) {
        return SELECTED.contains(keyOf(dim, chunk));
    }

    /** 某村民当前是否处于被选中的刷铁区块。 */
    public static boolean contains(Villager villager) {
        return contains(villager.level().dimension(), villager.chunkPosition());
    }

    public static synchronized boolean add(ResourceKey<Level> dim, ChunkPos chunk) {
        return SELECTED.add(keyOf(dim, chunk));
    }

    public static synchronized boolean remove(ResourceKey<Level> dim, ChunkPos chunk) {
        return SELECTED.remove(keyOf(dim, chunk));
    }

    public static synchronized int clear() {
        int n = SELECTED.size();
        SELECTED.clear();
        return n;
    }

    public static synchronized java.util.List<String> list() {
        java.util.List<String> out = new java.util.ArrayList<>();
        for (Key k : SELECTED) {
            ChunkPos cp = ChunkPos.unpack(k.packed());
            out.add("§7- §f" + k.dim() + " §7区块 §f[" + cp.x() + ", " + cp.z() + "]"
                    + " §7中心 §f(" + cp.getMiddleBlockX() + ", " + cp.getMiddleBlockZ() + ")");
        }
        return out;
    }

    /** 重建指定区块内所有村民的 Brain（活动包在 Brain 构建时读取，选中后必须重建）。 */
    public static int refreshVillagersInChunk(ServerLevel level, ChunkPos chunk) {
        net.minecraft.world.phys.AABB box = new net.minecraft.world.phys.AABB(
                chunk.getMinBlockX(), level.getMinY(), chunk.getMinBlockZ(),
                chunk.getMaxBlockX() + 1, level.getMaxY() + 1, chunk.getMaxBlockZ() + 1);
        int n = 0;
        for (Entity entity : level.getEntities(
                net.minecraft.world.level.entity.EntityTypeTest.forClass(Villager.class),
                box, e -> true)) {
            ((Villager) entity).refreshBrain(level);
            n++;
        }
        return n;
    }
}
