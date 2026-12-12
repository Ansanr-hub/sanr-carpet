package com.xiaohe66.carpet.mixin;

import com.xiaohe66.carpet.SanrCarpetSettings;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.monster.zombie.ZombifiedPiglin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 猪灵 / 僵尸猪灵不掉落腐肉，其它掉落保留。 */
@Mixin(LivingEntity.class)
public abstract class PiglinRottenFleshMixin {

    @Inject(method = "drop(Lnet/minecraft/world/item/ItemStack;ZZ)Lnet/minecraft/world/entity/item/ItemEntity;",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void sanr$noRottenFlesh(ItemStack stack, boolean a, boolean b,
                                    CallbackInfoReturnable<ItemEntity> cir) {
        if (!SanrCarpetSettings.sanrDisablePiglinRottenFlesh) {
            return;
        }
        if (!stack.is(Items.ROTTEN_FLESH)) {
            return;
        }
        LivingEntity self = (LivingEntity) (Object) this;
        if (self instanceof AbstractPiglin || self instanceof ZombifiedPiglin) {
            cir.setReturnValue(null);
        }
    }
}
