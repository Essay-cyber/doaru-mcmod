package com.othinus.gungnir.util;

import com.othinus.gungnir.net.AaaNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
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

    private static final EnumSet<Heightmap.Types> ALL_HEIGHTMAPS = EnumSet.of(
            Heightmap.Types.MOTION_BLOCKING,
            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            Heightmap.Types.OCEAN_FLOOR,
            Heightmap.Types.WORLD_SURFACE
    );

    private static final Set<ResourceKey<Level>> VOID_WORLDS = ConcurrentHashMap.newKeySet();
    private static final Map<ResourceKey<Level>, Set<Long>> CLEARED_CHUNKS = new ConcurrentHashMap<>();
    private static final Map<ResourceKey<Level>, Map<Long, ChunkSnapshot>> SNAPSHOTS = new ConcurrentHashMap<>();
    private static final Map<ResourceKey<Level>, Map<Long, ChunkSnapshot>> PENDING_RESTORE = new ConcurrentHashMap<>();

    private WorldPhaseManager() {}

    public static boolean isWorldVoid(ServerLevel world) {
        return VOID_WORLDS.contains(world.dimension());
    }

    public static void markWorldVoid(ServerLevel world) {
        boolean added = VOID_WORLDS.add(world.dimension());
        if (added) {
            AaaNetworking.broadcastVoidState(world, true);
        }
    }

    public static void clearWorldVoid(ServerLevel world) {
        boolean removed = VOID_WORLDS.remove(world.dimension());
        if (removed) {
            AaaNetworking.broadcastVoidState(world, false);
        }
    }

    public static void syncVoidStateToPlayer(ServerPlayer player) {
        ServerLevel world = player.serverLevel();
        AaaNetworking.sendVoidStateToPlayer(player, world.dimension(), isWorldVoid(world));
    }

    /**
     * 每 tick 巡检世界相位：
     * 1. 若处于虚空相位：巡检全服玩家视距内所有已加载区块，确保高速移动零漏网；
     * 2. 若已解除虚空相位且仍有待恢复区块：每 4 ticks 巡检 PENDING_RESTORE，凡已加载区块立即复原并重建高度图、同步客户端！
     */
    public static void tickVoidWorld(ServerLevel world) {
        ResourceKey<Level> dimKey = world.dimension();

        if (VOID_WORLDS.contains(dimKey)) {
            Set<Long> cleared = CLEARED_CHUNKS.computeIfAbsent(dimKey, k -> ConcurrentHashMap.newKeySet());
            int viewDist = Math.min(world.getServer().getPlayerList().getViewDistance() + 2, 18);

            for (ServerPlayer player : world.players()) {
                ChunkPos center = player.chunkPosition();
                for (int dx = -viewDist; dx <= viewDist; dx++) {
                    for (int dz = -viewDist; dz <= viewDist; dz++) {
                        int cx = center.x + dx;
                        int cz = center.z + dz;
                        long posKey = ChunkPos.asLong(cx, cz);
                        if (cleared.contains(posKey)) {
                            continue;
                        }
                        LevelChunk chunk = world.getChunkSource().getChunkNow(cx, cz);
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
        if (pending != null && !pending.isEmpty() && world.getGameTime() % 4 == 0) {
            int restoredThisTick = 0;
            for (Long key : new ArrayList<>(pending.keySet())) {
                if (restoredThisTick >= 24) break; // 每 4 ticks 最多批量恢复 24 个区块，丝滑不掉帧
                ChunkPos pos = new ChunkPos(key);
                LevelChunk chunk = world.getChunkSource().getChunkNow(pos.x, pos.z);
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
    public static void onChunkLoad(ServerLevel world, LevelChunk chunk) {
        ResourceKey<Level> key = world.dimension();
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
    public static void snapshotAndClearChunk(ServerLevel world, LevelChunk chunk) {
        ResourceKey<Level> dimKey = world.dimension();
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

        List<BlockPos> bePositions = new ArrayList<>(chunk.getBlockEntitiesPos());
        for (BlockPos bePos : bePositions) {
            chunk.removeBlockEntity(bePos);
        }

        boolean modified = false;
        for (LevelChunkSection section : chunk.getSections()) {
            if (section != null && !section.hasOnlyAir()) {
                for (int y = 0; y < 16; y++) {
                    for (int z = 0; z < 16; z++) {
                        for (int x = 0; x < 16; x++) {
                            if (!section.getBlockState(x, y, z).isAir()) {
                                section.setBlockState(x, y, z, Blocks.AIR.defaultBlockState(), false);
                                modified = true;
                            }
                        }
                    }
                }
            }
        }

        cleared.add(key);

        if (modified) {
            Heightmap.primeHeightmaps(chunk, ALL_HEIGHTMAPS);
            chunk.markUnsaved();
            syncChunkToPlayers(world, chunk);
        }
    }

    /**
     * 从快照恢复指定坐标区块（仅在区块已加载时写回并移除快照）。
     */
    public static void restoreChunk(ServerLevel world, ChunkPos pos) {
        ResourceKey<Level> dimKey = world.dimension();
        Map<Long, ChunkSnapshot> dimMap = SNAPSHOTS.get(dimKey);
        if (dimMap == null) return;
        long key = pos.toLong();
        ChunkSnapshot snap = dimMap.get(key);
        if (snap == null) return;

        LevelChunk chunk = world.getChunkSource().getChunkNow(pos.x, pos.z);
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
    public static void finalizeRestore(ServerLevel world) {
        ResourceKey<Level> dimKey = world.dimension();
        clearWorldVoid(world);
        Set<Long> cleared = CLEARED_CHUNKS.get(dimKey);
        if (cleared != null) cleared.clear();

        Map<Long, ChunkSnapshot> dimMap = SNAPSHOTS.get(dimKey);
        if (dimMap == null || dimMap.isEmpty()) return;

        Map<Long, ChunkSnapshot> pending = PENDING_RESTORE.computeIfAbsent(dimKey, k -> new ConcurrentHashMap<>());
        List<Long> keys = new ArrayList<>(dimMap.keySet());
        for (Long key : keys) {
            ChunkPos pos = new ChunkPos(key);
            LevelChunk chunk = world.getChunkSource().getChunkNow(pos.x, pos.z);
            ChunkSnapshot snap = dimMap.remove(key);
            if (snap == null) continue;
            if (chunk != null) {
                applySnapshotToChunk(world, chunk, snap);
            } else {
                pending.put(key, snap);
            }
        }
    }

    private static void applySnapshotToChunk(ServerLevel world, LevelChunk chunk, ChunkSnapshot snap) {
        LevelChunkSection[] sections = chunk.getSections();
        for (Map.Entry<Integer, BlockState[]> entry : snap.sections.entrySet()) {
            int idx = entry.getKey();
            if (idx < 0 || idx >= sections.length) continue;
            LevelChunkSection section = sections[idx];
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

        for (Map.Entry<BlockPos, CompoundTag> beEntry : snap.blockEntities.entrySet()) {
            BlockPos bePos = beEntry.getKey();
            BlockState st = chunk.getBlockState(bePos);
            BlockEntity be = BlockEntity.loadStatic(bePos, st, beEntry.getValue(), world.registryAccess());
            if (be != null) {
                chunk.setBlockEntity(be);
            }
        }

        // 重建区块高度图，防止客户端因高度图全空而裁剪跳过渲染！
        Heightmap.primeHeightmaps(chunk, ALL_HEIGHTMAPS);
        chunk.markUnsaved();
        syncChunkToPlayers(world, chunk);
    }

    private static ChunkSnapshot captureSnapshot(LevelChunk chunk) {
        ChunkSnapshot snap = new ChunkSnapshot();
        LevelChunkSection[] sections = chunk.getSections();
        for (int i = 0; i < sections.length; i++) {
            LevelChunkSection section = sections[i];
            if (section == null || section.hasOnlyAir()) continue;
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
        for (BlockPos bePos : chunk.getBlockEntitiesPos()) {
            BlockEntity be = chunk.getBlockEntity(bePos);
            if (be != null) {
                snap.blockEntities.put(bePos.immutable(), be.saveWithId(chunk.getLevel().registryAccess()));
            }
        }
        return snap;
    }

    private static void syncChunkToPlayers(ServerLevel world, LevelChunk chunk) {
        ClientboundLevelChunkWithLightPacket packet = new ClientboundLevelChunkWithLightPacket(chunk, world.getLightEngine(), null, null);
        Set<ServerPlayer> targets = new HashSet<>();
        for (ServerPlayer watching : world.getChunkSource().chunkMap.getPlayers(chunk.getPos(), false)) {
            targets.add(watching);
        }
        // 额外按距离兜底同步，避免边缘区块刚加载时 PlayerLookup.tracking 偶发漏发
        int maxDist = world.getServer().getPlayerList().getViewDistance() + 2;
        ChunkPos cpos = chunk.getPos();
        for (ServerPlayer p : world.players()) {
            ChunkPos ppos = p.chunkPosition();
            if (Math.abs(ppos.x - cpos.x) <= maxDist && Math.abs(ppos.z - cpos.z) <= maxDist) {
                targets.add(p);
            }
        }
        for (ServerPlayer p : targets) {
            p.connection.send(packet);
        }
    }

    private static final class ChunkSnapshot {
        final Map<Integer, BlockState[]> sections = new HashMap<>();
        final Map<BlockPos, CompoundTag> blockEntities = new HashMap<>();

        boolean isEmpty() {
            return sections.isEmpty() && blockEntities.isEmpty();
        }
    }

    public static void resetAll() {
        VOID_WORLDS.clear();
        CLEARED_CHUNKS.clear();
        SNAPSHOTS.clear();
        PENDING_RESTORE.clear();
    }
}
