package com.xiaohe66.carpet.mixin;

import com.xiaohe66.carpet.SanrCarpetSettings;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.monster.zombie.ZombifiedPiglin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 在"物品落地"这个最终入口过滤猪人掉落。
 * 战利品表和装备掉落最终都会走 spawnAtLocation，挂在 drop()/dropEquipment() 上拦不到。
 */
@Mixin(Entity.class)
public abstract class PiglinDropFilterMixin {

    @Inject(method = "spawnAtLocation(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/entity/item/ItemEntity;",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void sanr$filter2(ServerLevel level, ItemStack stack,
                              CallbackInfoReturnable<ItemEntity> cir) {
        if (sanr$blocked(stack)) {
            cir.setReturnValue(null);
        }
    }

    @Inject(method = "spawnAtLocation(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;F)Lnet/minecraft/world/entity/item/ItemEntity;",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void sanr$filter3(ServerLevel level, ItemStack stack, float y,
                              CallbackInfoReturnable<ItemEntity> cir) {
        if (sanr$blocked(stack)) {
            cir.setReturnValue(null);
        }
    }

    private boolean sanr$blocked(ItemStack stack) {
        Entity self = (Entity) (Object) this;
        if (!(self instanceof AbstractPiglin || self instanceof ZombifiedPiglin)) {
            return false;
        }
        if (SanrCarpetSettings.sanrDisablePiglinRottenFlesh && stack.is(Items.ROTTEN_FLESH)) {
            return true;
        }
        // 剑、矛、斧、盔甲：isDamageableItem 能覆盖，金粒/金锭不是耐久物品，保留
        return SanrCarpetSettings.sanrDisablePiglinEquipmentDrops && stack.isDamageableItem();
    }
}
