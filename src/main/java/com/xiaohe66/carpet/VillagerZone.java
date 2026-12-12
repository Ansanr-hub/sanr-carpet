package com.xiaohe66.carpet;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 村民 AI 精简的「区块白名单」。
 *
 * 设计要点：
 * - 默认不生效：集合为空时，即使规则打开，也没有任何村民被精简。
 * - 必须用指令 /sanrcarpet villagerzone here 把玩家脚下的区块加进来，
 *   该区块内的村民才会套用精简 AI。
 * - 用「维度 + 区块打包坐标」做 key，避免主世界/地狱/末地的 (0,0) 区块串台。
 * - 区块坐标在游戏中固定，村民不会跨区块漂移身份；村民走动到别的区块后，
 *   按它当前所在区块重新判断（每 tick 查一次 Set，O(1)）。
 *
 * 线程安全：主线程（服务端 tick）读写，指令也在主线程，用 synchronized 集合即可。
 */
public final class VillagerZone {

    /** 维度 ResourceKey 的 id + 区块 pack() 值，拼成一个字符串 key。 */
    private record Key(String dim, long packed) {
    }

    /** 已选中的区块（默认空 = 全部村民不生效）。 */
    private static final Set<Key> SELECTED = new LinkedHashSet<>();

    private VillagerZone() {
    }

    private static Key keyOf(ResourceKey<Level> dim, ChunkPos chunk) {
        return new Key(dim.identifier().toString(), chunk.pack());
    }

    /** 该维度 + 区块是否被选中。 */
    public static synchronized boolean contains(ResourceKey<Level> dim, ChunkPos chunk) {
        return SELECTED.contains(keyOf(dim, chunk));
    }

    /** 某村民当前是否处于被选中区块。 */
    public static boolean contains(Villager villager) {
        return contains(villager.level().dimension(), villager.chunkPosition());
    }

    /** 加入脚下区块，返回是否是新加入（false = 本来就在）。 */
    public static synchronized boolean add(ResourceKey<Level> dim, ChunkPos chunk) {
        return SELECTED.add(keyOf(dim, chunk));
    }

    /** 移除区块，返回是否确实移除了。 */
    public static synchronized boolean remove(ResourceKey<Level> dim, ChunkPos chunk) {
        return SELECTED.remove(keyOf(dim, chunk));
    }

    /** 清空全部选中区块，返回清空前数量。 */
    public static synchronized int clear() {
        int n = SELECTED.size();
        SELECTED.clear();
        return n;
    }

    /** 已选中区块数量。 */
    public static synchronized int size() {
        return SELECTED.size();
    }

    /** 列出所有选中区块（维度和区块坐标），供指令回显。 */
    public static synchronized java.util.List<String> list() {
        java.util.List<String> out = new java.util.ArrayList<>();
        for (Key k : SELECTED) {
            ChunkPos cp = ChunkPos.unpack(k.packed());
            out.add("§7- §f" + k.dim() + " §7区块 §f[" + cp.x() + ", " + cp.z() + "]"
                    + " §7中心 §f(" + cp.getMiddleBlockX() + ", " + cp.getMiddleBlockZ() + ")");
        }
        return out;
    }

    /**
     * 重建指定区块内所有村民的 Brain。
     * Brain 只在构建时读一次规则/区块集合，所以选中/取消区块后必须重建，
     * 否则已存在的村民不会立刻套用（和铜傀儡 reloadai 同理）。
     *
     * @return 重建的村民数量
     */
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
