package com.othinus.gungnir.magic;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

/**
 * 《魔法禁书目录》原著“地脉（Ley Line）”系统：
 * 基于世界种子与区块坐标确定性地生成连续起伏的地脉网络。
 * 魔术师可从脚下地脉自然汲取魔力；浓度 >= 0.78 的区块为「地脉交汇点（灵脉核心）」，
 * 不仅是高速汲取魔力的圣地，也是举行高阶北欧祭坛仪式的必备条件。
 */
public final class LeyLineManager {

    public static final float NEXUS_THRESHOLD = 0.78f;

    private LeyLineManager() {}

    /**
     * 计算指定世界指定区块的地脉浓度（0.08 ~ 1.00）。
     */
    public static float getLeyLineStrength(ServerLevel world, ChunkPos chunkPos) {
        long seed = world.getSeed();
        double sx = (seed & 0xFFFFL) * 0.013;
        double sz = ((seed >> 16) & 0xFFFFL) * 0.017;

        // 用多组正交/斜交低频波叠加模拟纵横交错的“地脉线”与交汇节点
        double x = chunkPos.x * 0.22 + sx;
        double z = chunkPos.z * 0.22 + sz;

        double vein1 = Math.sin(x * 1.1 + Math.cos(z * 0.7));
        double vein2 = Math.cos(z * 1.15 - Math.sin(x * 0.65));
        double vein3 = Math.sin((x + z) * 0.85);

        // 归一化到 0..1，交汇处峰值接近 1.0
        double raw = (vein1 + vein2 + vein3 * 0.7) / 2.7;
        double norm = (raw + 1.0) * 0.5;
        // 锐化峰值，让灵脉交汇点更稀有而有探索价值
        double sharpened = Math.pow(Math.max(0.0, Math.min(1.0, norm)), 1.35);
        return (float) (0.08 + sharpened * 0.92);
    }

    public static boolean isLeyLineNexus(ServerLevel world, ChunkPos chunkPos) {
        return getLeyLineStrength(world, chunkPos) >= NEXUS_THRESHOLD;
    }
}
