package com.othinus.gungnir.forge;

import com.othinus.gungnir.item.AaaArmorItem;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Forge 端 A.A.A. 胸甲实现：使用 IForgeItem 原生鞘翅飞行钩子。
 */
public class ForgeAaaArmorItem extends AaaArmorItem {

    @Override
    public boolean canElytraFly(ItemStack stack, LivingEntity entity) {
        return true;
    }

    @Override
    public boolean elytraFlightTick(ItemStack stack, LivingEntity entity, int flightTicks) {
        return true;
    }
}
