package com.othinus.gungnir.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * 5×5 多方块「大圣堂圣坛（Cathedral Altar）」结构校验器：
 * 围绕中心圣坛方块 (0, 0, 0) 构筑十字教圣堂仪式阵：
 * 1. 底座（y = -1）：5×5（-2..2）铺设石英块（石英块/平滑石英/石英砖均可），
 *    其中十字中心 (0,-1,0) 与四方 (±1,-1,0), (0,-1,±1) 必须为【金块】构成黄金十字圣徽；
 * 2. 四角圣光柱（(±2, 0..1, ±2)）：2 格高石英柱/石英块，顶层 (y=2) 为【海晶灯 / 荧石 / 红石灯】象征四大元素圣光。
 */
public final class CathedralMultiblock {

    private CathedralMultiblock() {}

    private static boolean isQuartz(BlockState st) {
        return st.is(Blocks.QUARTZ_BLOCK)
                || st.is(Blocks.SMOOTH_QUARTZ)
                || st.is(Blocks.QUARTZ_BRICKS)
                || st.is(Blocks.QUARTZ_PILLAR)
                || st.is(Blocks.CHISELED_QUARTZ_BLOCK);
    }

    private static boolean isHolyLight(BlockState st) {
        return st.is(Blocks.SEA_LANTERN)
                || st.is(Blocks.GLOWSTONE)
                || st.is(Blocks.SHROOMLIGHT)
                || st.is(Blocks.REDSTONE_LAMP);
    }

    @Nullable
    public static String validate(ServerLevel world, BlockPos center) {
        // 1. 5×5 底座 (y = -1)
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                BlockPos p = center.offset(dx, -1, dz);
                boolean isCross = (dx == 0 && Math.abs(dz) <= 1) || (dz == 0 && Math.abs(dx) <= 1);
                if (isCross) {
                    if (!world.getBlockState(p).is(Blocks.GOLD_BLOCK)) {
                        return "5×5 底座黄金十字圣徽 (" + dx + ", -1, " + dz + ") 缺少【金块】";
                    }
                } else {
                    if (!isQuartz(world.getBlockState(p))) {
                        return "5×5 大圣堂底座 (" + dx + ", -1, " + dz + ") 缺少【石英块/石英砖/石英柱】";
                    }
                }
            }
        }

        // 2. 四角圣光柱：(±2, 0..1, ±2) 石英 + (±2, 2, ±2) 圣光源
        int[] corners = {-2, 2};
        for (int dx : corners) {
            for (int dz : corners) {
                if (!isQuartz(world.getBlockState(center.offset(dx, 0, dz)))
                        || !isQuartz(world.getBlockState(center.offset(dx, 1, dz)))) {
                    return "四角圣光柱 (" + dx + ", 0~1, " + dz + ") 需要 2 格高【石英块/石英柱】";
                }
                if (!isHolyLight(world.getBlockState(center.offset(dx, 2, dz)))) {
                    return "四角圣光柱顶端 (" + dx + ", 2, " + dz + ") 需要【海晶灯 / 荧石 / 菌光体】";
                }
            }
        }
        return null;
    }

    public static void spawnResonanceParticles(ServerLevel world, BlockPos center) {
        int[] corners = {-2, 2};
        for (int dx : corners) {
            for (int dz : corners) {
                world.sendParticles(ParticleTypes.END_ROD,
                        center.getX() + dx + 0.5, center.getY() + 2.8, center.getZ() + dz + 0.5,
                        16, 0.18, 0.7, 0.18, 0.04);
            }
        }
        world.sendParticles(ParticleTypes.FLAME,
                center.getX() + 0.5, center.getY() + 1.2, center.getZ() + 0.5,
                22, 0.6, 0.4, 0.6, 0.03);
    }
}
