package com.othinus.gungnir.block;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

/**
 * 5×5 多方块「布莱斯路秘仪神殿（Blythe Road Temple）」校验器：
 * 围绕中心祭坛方块 (0, 0, 0) 构筑黄金黎明四元素卡巴拉神殿：
 * 1. 底座（y = -1）：
 *    - 中心正下方 (0,-1,0) 为【金块】；
 *    - 5×5 外框为【紫水晶块 / 黑曜石 / 哭泣的黑曜石】；
 *    - 内部 3×3 铺设【砂岩 / 平滑砂岩 / 切制砂岩 / 雕纹砂岩】（呼应黄金黎明埃及-赫耳墨斯秘仪）；
 * 2. 四角四元素石柱（(±2, 0..1, ±2)）：2 格高【砂岩 / 石英块 / 金块 / 磨制安山岩】，
 *    顶层 (y=2) 为【萤石 / 海晶灯 / 菌光体 / 灵魂灯笼】。
 */
public final class GoldenTempleMultiblock {

    private GoldenTempleMultiblock() {}

    private static boolean isBorder(BlockState st) {
        return st.isOf(Blocks.AMETHYST_BLOCK)
                || st.isOf(Blocks.OBSIDIAN)
                || st.isOf(Blocks.CRYING_OBSIDIAN);
    }

    private static boolean isSandstone(BlockState st) {
        return st.isOf(Blocks.SANDSTONE)
                || st.isOf(Blocks.SMOOTH_SANDSTONE)
                || st.isOf(Blocks.CUT_SANDSTONE)
                || st.isOf(Blocks.CHISELED_SANDSTONE);
    }

    private static boolean isPillar(BlockState st) {
        return isSandstone(st)
                || st.isOf(Blocks.QUARTZ_BLOCK)
                || st.isOf(Blocks.QUARTZ_PILLAR)
                || st.isOf(Blocks.GOLD_BLOCK)
                || st.isOf(Blocks.POLISHED_ANDESITE);
    }

    private static boolean isLamp(BlockState st) {
        return st.isOf(Blocks.GLOWSTONE)
                || st.isOf(Blocks.SEA_LANTERN)
                || st.isOf(Blocks.SHROOMLIGHT)
                || st.isOf(Blocks.SOUL_LANTERN)
                || st.isOf(Blocks.LANTERN);
    }

    @Nullable
    public static String validate(ServerWorld world, BlockPos center) {
        if (!world.getBlockState(center.down()).isOf(Blocks.GOLD_BLOCK)) {
            return "祭坛正下方 (0, -1, 0) 需要放置【金块】";
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx == 0 && dz == 0) continue;
                BlockPos p = center.add(dx, -1, dz);
                boolean border = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                if (border) {
                    if (!isBorder(world.getBlockState(p))) {
                        return "5×5 神殿外框 (" + dx + ", -1, " + dz + ") 缺少【紫水晶块 / 黑曜石】";
                    }
                } else {
                    if (!isSandstone(world.getBlockState(p))) {
                        return "5×5 神殿内铺 (" + dx + ", -1, " + dz + ") 缺少【砂岩 / 平滑砂岩】";
                    }
                }
            }
        }

        int[] corners = {-2, 2};
        for (int dx : corners) {
            for (int dz : corners) {
                if (!isPillar(world.getBlockState(center.add(dx, 0, dz)))
                        || !isPillar(world.getBlockState(center.add(dx, 1, dz)))) {
                    return "四角元素柱 (" + dx + ", 0~1, " + dz + ") 需要 2 格高【砂岩 / 石英 / 金块】";
                }
                if (!isLamp(world.getBlockState(center.add(dx, 2, dz)))) {
                    return "四角元素柱顶端 (" + dx + ", 2, " + dz + ") 需要【萤石 / 海晶灯 / 灵魂灯笼】";
                }
            }
        }
        return null;
    }

    public static void spawnResonanceParticles(ServerWorld world, BlockPos center) {
        int[] corners = {-2, 2};
        for (int dx : corners) {
            for (int dz : corners) {
                world.spawnParticles(ParticleTypes.ENCHANT,
                        center.getX() + dx + 0.5, center.getY() + 2.6, center.getZ() + dz + 0.5,
                        18, 0.2, 0.7, 0.2, 0.08);
            }
        }
        world.spawnParticles(ParticleTypes.END_ROD,
                center.getX() + 0.5, center.getY() + 1.2, center.getZ() + 0.5,
                20, 0.6, 0.4, 0.6, 0.03);
    }
}
