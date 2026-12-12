package com.xiaohe66.carpet.mixin;

import com.xiaohe66.carpet.SanrCarpetSettings;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.monster.zombie.ZombifiedPiglin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * 去掉僵尸猪灵的"高血量"：地区难度首领血量加成。
 *
 * 原版 Zombie.handleAttributes(difficulty, reason) 里有：
 *   if (random.nextFloat() < difficulty * 0.05F) {
 *       MAX_HEALTH += AttributeModifier(random*3+1, ADD_MULTIPLIED_TOTAL)  // 1~4 倍血量
 *       setHealth(getMaxHealth());
 *   }
 * 僵尸猪灵继承 Zombie。老服务器地区难度高（4+）时约 20% 的猪人血量翻几倍，
 * 一击秒不掉、活着堆积、实体 tick 爆炸导致卡顿。
 *
 * 开启规则后：对僵尸猪灵把传入的地区难度系数改成 0，首领血量加成概率归零，
 * 血量恒为基础值 20。只影响僵尸猪灵的生成，不改普通猪灵/蛮兵/其它僵尸，
 * 也不改已生成的个体（已有高血量猪人需自然淘汰或用 /kill 清理）。
 */
@Mixin(Zombie.class)
public abstract class PiglinHealthBonusMixin {

    @ModifyVariable(
            method = "handleAttributes(FLnet/minecraft/world/entity/EntitySpawnReason;)V",
            at = @At("HEAD"),
            argsOnly = true,
            index = 0,
            require = 1
    )
    private float sanr$noHealthBonus(float difficulty, EntitySpawnReason reason) {
        if (SanrCarpetSettings.sanrPiglinNoHealthBonus && (Object) this instanceof ZombifiedPiglin) {
            return 0.0F;
        }
        return difficulty;
    }
}
