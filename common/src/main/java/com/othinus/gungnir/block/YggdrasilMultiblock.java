package com.othinus.gungnir.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * 7×7 多方块「世界树神殿祭坛」结构校验器：
 * 围绕中心祭坛方块 (0, 0, 0) 构筑宏伟的北欧神殿仪式阵：
 * 1. 底座（y = -1）：7×7（-3..3）外圈为黑曜石，内部铺满深板岩砖（deepslate_bricks），中心下方为金块；
 * 2. 内环四柱（(±2, 0..1, ±2)）：2 格高的抛光黑石砖（polished_blackstone_bricks）+ 顶层 (y=2) 为金块（gold_block）；
 * 3. 外环四座灵脉节点（(±3, 0, 0) 与 (0, 0, ±3)）：哭泣的黑曜石（crying_obsidian）+ 顶层 (y=1) 为海晶灯/荧石/金块（任选发光魔导核心）。
 */
public final class YggdrasilMultiblock {

    private YggdrasilMultiblock() {}

    /**
     * 校验 7×7 世界树神殿祭坛结构。
     * 若结构完整返回 null；若缺失方块则返回清晰的缺失位置与方块提示！
     */
    @Nullable
    public static String validate(ServerLevel world, BlockPos center) {
        // 1. 校验 7×7 地基（y = -1）
        if (!world.getBlockState(center.below()).is(Blocks.GOLD_BLOCK)) {
            return "祭坛正下方 (0, -1, 0) 需要放置【金块】";
        }
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (dx == 0 && dz == 0) continue;
                BlockPos p = center.offset(dx, -1, dz);
                boolean isBorder = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                if (isBorder) {
                    if (!world.getBlockState(p).is(Blocks.OBSIDIAN)) {
                        return "7×7 底座外框 (" + dx + ", -1, " + dz + ") 缺少【黑曜石】";
                    }
                } else {
                    if (!world.getBlockState(p).is(Blocks.DEEPSLATE_BRICKS)) {
                        return "7×7 底座内铺 (" + dx + ", -1, " + dz + ") 缺少【深板岩砖】";
                    }
                }
            }
        }

        // 2. 校验内环 4 根北欧符文石柱：(±2, 0..1, ±2) 抛光黑石砖 + (±2, 2, ±2) 金块
        int[] c2 = {-2, 2};
        for (int dx : c2) {
            for (int dz : c2) {
                if (!world.getBlockState(center.offset(dx, 0, dz)).is(Blocks.POLISHED_BLACKSTONE_BRICKS)
                        || !world.getBlockState(center.offset(dx, 1, dz)).is(Blocks.POLISHED_BLACKSTONE_BRICKS)) {
                    return "内环石柱 (" + dx + ", 0~1, " + dz + ") 需要 2 格高【磨制黑石砖】";
                }
                if (!world.getBlockState(center.offset(dx, 2, dz)).is(Blocks.GOLD_BLOCK)) {
                    return "内环石柱顶端 (" + dx + ", 2, " + dz + ") 需要【金块】";
                }
            }
        }

        // 3. 校验外环 4 座世界树灵脉节点：(±3, 0, 0) & (0, 0, ±3) 哭泣的黑曜石 + 顶层 (y=1) 海晶灯或荧石
        int[][] nodes = {{3, 0}, {-3, 0}, {0, 3}, {0, -3}};
        for (int[] n : nodes) {
            int dx = n[0], dz = n[1];
            if (!world.getBlockState(center.offset(dx, 0, dz)).is(Blocks.CRYING_OBSIDIAN)) {
                return "外环灵脉节点 (" + dx + ", 0, " + dz + ") 需要【哭泣的黑曜石】";
            }
            var top = world.getBlockState(center.offset(dx, 1, dz));
            if (!top.is(Blocks.SEA_LANTERN) && !top.is(Blocks.GLOWSTONE) && !top.is(Blocks.SHROOMLIGHT)) {
                return "外环灵脉节点顶端 (" + dx + ", 1, " + dz + ") 需要【海晶灯 / 荧石 / 菌光体】";
            }
        }

        return null;
    }

    /**
     * 祭坛校验成功时在 4 根石柱与 4 座节点释放金色世界树共鸣光柱粒子。
     */
    public static void spawnResonanceParticles(ServerLevel world, BlockPos center) {
        int[] c2 = {-2, 2};
        for (int dx : c2) {
            for (int dz : c2) {
                world.sendParticles(ParticleTypes.END_ROD,
                        center.getX() + dx + 0.5, center.getY() + 2.8, center.getZ() + dz + 0.5,
                        18, 0.2, 0.8, 0.2, 0.04);
            }
        }
        int[][] nodes = {{3, 0}, {-3, 0}, {0, 3}, {0, -3}};
        for (int[] n : nodes) {
            world.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                    center.getX() + n[0] + 0.5, center.getY() + 1.8, center.getZ() + n[1] + 0.5,
                    15, 0.2, 0.5, 0.2, 0.03);
        }
    }
}
