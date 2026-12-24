package com.othinus.gungnir.util;

import com.othinus.gungnir.net.AaaNetworking;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.packet.s2c.play.ChunkDataS2CPacket;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 「相位终焉」全图虚空抹除（全服同步 + 高速移动零漏网）与「世界归还」任意位置 100% 完整复原管理器。
 */
public final class WorldPhaseManager {

    private static final EnumSet<Heightmap.Type> ALL_HEIGHTMAPS = EnumSet.of(
            Heightmap.Type.MOTION_BLOCKING,
            Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,
            Heightmap.Type.OCEAN_FLOOR,
            Heightmap.Type.WORLD_SURFACE
    );

    private static final Set<RegistryKey<World>> VOID_WORLDS = ConcurrentHashMap.newKeySet();
    private static final Map<RegistryKey<World>, Set<Long>> CLEARED_CHUNKS = new ConcurrentHashMap<>();
    private static final Map<RegistryKey<World>, Map<Long, ChunkSnapshot>> SNAPSHOTS = new ConcurrentHashMap<>();
    private static final Map<RegistryKey<World>, Map<Long, ChunkSnapshot>> PENDING_RESTORE = new ConcurrentHashMap<>();

    private WorldPhaseManager() {}

    public static boolean isWorldVoid(ServerWorld world) {
        return VOID_WORLDS.contains(world.getRegistryKey());
    }

    public static void markWorldVoid(ServerWorld world) {
        boolean added = VOID_WORLDS.add(world.getRegistryKey());
        if (added) {
            AaaNetworking.broadcastVoidState(world, true);
        }
    }

    public static void clearWorldVoid(ServerWorld world) {
        boolean removed = VOID_WORLDS.remove(world.getRegistryKey());
        if (removed) {
            AaaNetworking.broadcastVoidState(world, false);
        }
    }

    public static void syncVoidStateToPlayer(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        AaaNetworking.sendVoidStateToPlayer(player, world.getRegistryKey(), isWorldVoid(world));
    }

    /**
     * 每 tick 巡检世界相位：
     * 1. 若处于虚空相位：巡检全服玩家视距内所有已加载区块，确保高速移动零漏网；
     * 2. 若已解除虚空相位且仍有待恢复区块：每 4 ticks 巡检 PENDING_RESTORE，凡已加载区块立即复原并重建高度图、同步客户端！
     */
    public static void tickVoidWorld(ServerWorld world) {
        RegistryKey<World> dimKey = world.getRegistryKey();

        if (VOID_WORLDS.contains(dimKey)) {
            Set<Long> cleared = CLEARED_CHUNKS.computeIfAbsent(dimKey, k -> ConcurrentHashMap.newKeySet());
            int viewDist = Math.min(world.getServer().getPlayerManager().getViewDistance() + 2, 18);

            for (ServerPlayerEntity player : world.getPlayers()) {
                ChunkPos center = player.getChunkPos();
                for (int dx = -viewDist; dx <= viewDist; dx++) {
                    for (int dz = -viewDist; dz <= viewDist; dz++) {
                        int cx = center.x + dx;
                        int cz = center.z + dz;
                        long posKey = ChunkPos.toLong(cx, cz);
                        if (cleared.contains(posKey)) {
                            continue;
                        }
                        WorldChunk chunk = world.getChunkManager().getWorldChunk(cx, cz);
                        if (chunk != null) {
                            snapshotAndClearChunk(world, chunk);
                        }
                    }
                }
            }
            return;
        }

        // 非虚空状态：持续兜底恢复 PENDING_RESTORE 中任何已加载的区块，确保 100% 不留虚空洞！
        Map<Long, ChunkSnapshot> pending = PENDING_RESTORE.get(dimKey);
        if (pending != null && !pending.isEmpty() && world.getTime() % 4 == 0) {
            int restoredThisTick = 0;
            for (Long key : new ArrayList<>(pending.keySet())) {
                if (restoredThisTick >= 24) break; // 每 4 ticks 最多批量恢复 24 个区块，丝滑不掉帧
                ChunkPos pos = new ChunkPos(key);
                WorldChunk chunk = world.getChunkManager().getWorldChunk(pos.x, pos.z);
                if (chunk != null) {
                    ChunkSnapshot snap = pending.remove(key);
                    if (snap != null) {
                        applySnapshotToChunk(world, chunk, snap);
                        restoredThisTick++;
                    }
                }
            }
        }
    }

    /**
     * 区块加载回调：
     * 1. 虚空相位下新加载的区块立即备份并清空；
     * 2. 世界归还后重新加载的远方区块自动从 PENDING_RESTORE 复原。
     */
    public static void onChunkLoad(ServerWorld world, WorldChunk chunk) {
        RegistryKey<World> key = world.getRegistryKey();
        if (VOID_WORLDS.contains(key)) {
            snapshotAndClearChunk(world, chunk);
            return;
        }
        Map<Long, ChunkSnapshot> pending = PENDING_RESTORE.get(key);
        if (pending != null) {
            ChunkSnapshot snap = pending.remove(chunk.getPos().toLong());
            if (snap != null) {
                applySnapshotToChunk(world, chunk, snap);
            }
        }
    }

    /**
     * 备份并清空指定区块为完全虚空。
     */
    public static void snapshotAndClearChunk(ServerWorld world, WorldChunk chunk) {
        RegistryKey<World> dimKey = world.getRegistryKey();
        Map<Long, ChunkSnapshot> dimMap = SNAPSHOTS.computeIfAbsent(dimKey, k -> new ConcurrentHashMap<>());
        Set<Long> cleared = CLEARED_CHUNKS.computeIfAbsent(dimKey, k -> ConcurrentHashMap.newKeySet());
        long key = chunk.getPos().toLong();

        Map<Long, ChunkSnapshot> pending = PENDING_RESTORE.get(dimKey);
        if (pending != null && pending.containsKey(key)) {
            dimMap.putIfAbsent(key, pending.remove(key));
        }

        if (!dimMap.containsKey(key)) {
            ChunkSnapshot snap = captureSnapshot(chunk);
            if (!snap.isEmpty()) {
                dimMap.put(key, snap);
            }
        }

        List<BlockPos> bePositions = new ArrayList<>(chunk.getBlockEntityPositions());
        for (BlockPos bePos : bePositions) {
            chunk.removeBlockEntity(bePos);
        }

        boolean modified = false;
        for (ChunkSection section : chunk.getSectionArray()) {
            if (section != null && !section.isEmpty()) {
                for (int y = 0; y < 16; y++) {
                    for (int z = 0; z < 16; z++) {
                        for (int x = 0; x < 16; x++) {
                            if (!section.getBlockState(x, y, z).isAir()) {
                                section.setBlockState(x, y, z, Blocks.AIR.getDefaultState(), false);
                                modified = true;
                            }
                        }
                    }
                }
            }
        }

        cleared.add(key);

        if (modified) {
            Heightmap.populateHeightmaps(chunk, ALL_HEIGHTMAPS);
            chunk.markNeedsSaving();
            syncChunkToPlayers(world, chunk);
        }
    }

    /**
     * 从快照恢复指定坐标区块（仅在区块已加载时写回并移除快照）。
     */
    public static void restoreChunk(ServerWorld world, ChunkPos pos) {
        RegistryKey<World> dimKey = world.getRegistryKey();
        Map<Long, ChunkSnapshot> dimMap = SNAPSHOTS.get(dimKey);
        if (dimMap == null) return;
        long key = pos.toLong();
        ChunkSnapshot snap = dimMap.get(key);
        if (snap == null) return;

        WorldChunk chunk = world.getChunkManager().getWorldChunk(pos.x, pos.z);
        if (chunk == null) return;

        dimMap.remove(key);
        Set<Long> cleared = CLEARED_CHUNKS.get(dimKey);
        if (cleared != null) cleared.remove(key);
        applySnapshotToChunk(world, chunk, snap);
    }

    /**
     * 完成「世界归还」收尾：
     * - 所有当前已加载的备份区块立刻恢复；
     * - 其余区块全部放入 PENDING_RESTORE，由 CHUNK_LOAD 与 tickVoidWorld 双重兜底 100% 复原！
     */
    public static void finalizeRestore(ServerWorld world) {
        RegistryKey<World> dimKey = world.getRegistryKey();
        clearWorldVoid(world);
        Set<Long> cleared = CLEARED_CHUNKS.get(dimKey);
        if (cleared != null) cleared.clear();

        Map<Long, ChunkSnapshot> dimMap = SNAPSHOTS.get(dimKey);
        if (dimMap == null || dimMap.isEmpty()) return;

        Map<Long, ChunkSnapshot> pending = PENDING_RESTORE.computeIfAbsent(dimKey, k -> new ConcurrentHashMap<>());
        List<Long> keys = new ArrayList<>(dimMap.keySet());
        for (Long key : keys) {
            ChunkPos pos = new ChunkPos(key);
            WorldChunk chunk = world.getChunkManager().getWorldChunk(pos.x, pos.z);
            ChunkSnapshot snap = dimMap.remove(key);
            if (snap == null) continue;
            if (chunk != null) {
                applySnapshotToChunk(world, chunk, snap);
            } else {
                pending.put(key, snap);
            }
        }
    }

    private static void applySnapshotToChunk(ServerWorld world, WorldChunk chunk, ChunkSnapshot snap) {
        ChunkSection[] sections = chunk.getSectionArray();
        for (Map.Entry<Integer, BlockState[]> entry : snap.sections.entrySet()) {
            int idx = entry.getKey();
            if (idx < 0 || idx >= sections.length) continue;
            ChunkSection section = sections[idx];
            if (section == null) continue;
            BlockState[] states = entry.getValue();
            int ptr = 0;
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        BlockState st = states[ptr++];
                        if (st != null && !st.isAir()) {
                            section.setBlockState(x, y, z, st, false);
                        }
                    }
                }
            }
        }

        for (Map.Entry<BlockPos, NbtCompound> beEntry : snap.blockEntities.entrySet()) {
            BlockPos bePos = beEntry.getKey();
            BlockState st = chunk.getBlockState(bePos);
            BlockEntity be = BlockEntity.createFromNbt(bePos, st, beEntry.getValue(), world.getRegistryManager());
            if (be != null) {
                chunk.setBlockEntity(be);
            }
        }

        // 重建区块高度图，防止客户端因高度图全空而裁剪跳过渲染！
        Heightmap.populateHeightmaps(chunk, ALL_HEIGHTMAPS);
        chunk.markNeedsSaving();
        syncChunkToPlayers(world, chunk);
    }

    private static ChunkSnapshot captureSnapshot(WorldChunk chunk) {
        ChunkSnapshot snap = new ChunkSnapshot();
        ChunkSection[] sections = chunk.getSectionArray();
        for (int i = 0; i < sections.length; i++) {
            ChunkSection section = sections[i];
            if (section == null || section.isEmpty()) continue;
            BlockState[] states = new BlockState[4096];
            int ptr = 0;
            boolean hasSolid = false;
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        BlockState st = section.getBlockState(x, y, z);
                        states[ptr++] = st;
                        if (!st.isAir()) hasSolid = true;
                    }
                }
            }
            if (hasSolid) {
                snap.sections.put(i, states);
            }
        }
        for (BlockPos bePos : chunk.getBlockEntityPositions()) {
            BlockEntity be = chunk.getBlockEntity(bePos);
            if (be != null) {
                snap.blockEntities.put(bePos.toImmutable(), be.createNbtWithId(chunk.getWorld().getRegistryManager()));
            }
        }
        return snap;
    }

    private static void syncChunkToPlayers(ServerWorld world, WorldChunk chunk) {
        ChunkDataS2CPacket packet = new ChunkDataS2CPacket(chunk, world.getLightingProvider(), null, null);
        Set<ServerPlayerEntity> targets = new HashSet<>();
        for (ServerPlayerEntity watching : PlayerLookup.tracking(world, chunk.getPos())) {
            targets.add(watching);
        }
        // 额外按距离兜底同步，避免边缘区块刚加载时 PlayerLookup.tracking 偶发漏发
        int maxDist = world.getServer().getPlayerManager().getViewDistance() + 2;
        ChunkPos cpos = chunk.getPos();
        for (ServerPlayerEntity p : world.getPlayers()) {
            ChunkPos ppos = p.getChunkPos();
            if (Math.abs(ppos.x - cpos.x) <= maxDist && Math.abs(ppos.z - cpos.z) <= maxDist) {
                targets.add(p);
            }
        }
        for (ServerPlayerEntity p : targets) {
            p.networkHandler.sendPacket(packet);
        }
    }

    private static final class ChunkSnapshot {
        final Map<Integer, BlockState[]> sections = new HashMap<>();
        final Map<BlockPos, NbtCompound> blockEntities = new HashMap<>();

        boolean isEmpty() {
            return sections.isEmpty() && blockEntities.isEmpty();
        }
    }
}
