package com.othinus.gungnir.util;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundLightUpdatePacket;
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
import net.minecraft.world.level.lighting.LevelLightEngine;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 魔神普洛塞庇娜【神罚·春逝】全图蓝冰/浮冰冻结、100 格圆周 16 柱巨型冰刺与【春之女神】100% 完整复原管理器。
 */
public final class SpringPassingWorldManager {

    private static final EnumSet<Heightmap.Types> ALL_HEIGHTMAPS = EnumSet.of(
            Heightmap.Types.MOTION_BLOCKING,
            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            Heightmap.Types.OCEAN_FLOOR,
            Heightmap.Types.WORLD_SURFACE
    );

    private static final Set<ResourceKey<Level>> FROZEN_WORLDS = ConcurrentHashMap.newKeySet();
    private static final Map<ResourceKey<Level>, Set<Long>> FROZEN_CHUNKS = new ConcurrentHashMap<>();
    private static final Map<ResourceKey<Level>, Map<Long, ChunkSnapshot>> SNAPSHOTS = new ConcurrentHashMap<>();
    private static final Map<ResourceKey<Level>, Map<Long, ChunkSnapshot>> PENDING_RESTORE = new ConcurrentHashMap<>();
    // 延迟区块重同步队列：复原后 3 ticks 再补发一次 ChunkDataS2CPacket，防止客户端边缘区块漏刷
    private static final Map<ResourceKey<Level>, Map<Long, Integer>> PENDING_CHUNK_RESYNC = new ConcurrentHashMap<>();
    // 延迟光照同步队列：等 ServerLightingProvider 后台光照线程算完天空光后，自动补发 LightUpdateS2CPacket 给客户端
    private static final Map<ResourceKey<Level>, Map<Long, Integer>> PENDING_LIGHT_SYNC = new ConcurrentHashMap<>();

    private SpringPassingWorldManager() {}

    public static boolean isSpringPassingActive(ServerLevel world) {
        return FROZEN_WORLDS.contains(world.dimension());
    }

    public static boolean hasFrozenOrSnapshot(ServerLevel world) {
        ResourceKey<Level> k = world.dimension();
        if (FROZEN_WORLDS.contains(k)) return true;
        Map<Long, ChunkSnapshot> s = SNAPSHOTS.get(k);
        if (s != null && !s.isEmpty()) return true;
        Map<Long, ChunkSnapshot> p = PENDING_RESTORE.get(k);
        return p != null && !p.isEmpty();
    }

    /**
     * 发动【神罚·春逝】：
     * 1. 将当前世界全图所有非空气实心方块随机替换为蓝冰或浮冰（先拍快照，支持后续春之女神完整复原）；
     * 2. 在以 origin 为圆心、半径 100 格的圆周上均匀升起 16 柱随机由蓝冰/浮冰构成的巨型冰刺，并返回 16 柱顶端坐标！
     */
    public static List<BlockPos> activateSpringPassing(ServerLevel world, BlockPos origin) {
        ResourceKey<Level> dimKey = world.dimension();
        // 关键：严禁直接丢弃 PENDING_RESTORE！将尚未复原完的原始快照无损迁回 SNAPSHOTS，防止二次冰封把冰块拍成“原始地形”
        Map<Long, ChunkSnapshot> oldPending = PENDING_RESTORE.remove(dimKey);
        if (oldPending != null && !oldPending.isEmpty()) {
            Map<Long, ChunkSnapshot> dimSnaps = SNAPSHOTS.computeIfAbsent(dimKey, k -> new ConcurrentHashMap<>());
            for (Map.Entry<Long, ChunkSnapshot> e : oldPending.entrySet()) {
                dimSnaps.putIfAbsent(e.getKey(), e.getValue());
            }
        }
        FROZEN_WORLDS.add(dimKey);

        Set<Long> frozen = FROZEN_CHUNKS.computeIfAbsent(dimKey, k -> ConcurrentHashMap.newKeySet());
        int viewDist = Math.min(world.getServer().getPlayerList().getViewDistance() + 3, 18);

        // 1. 立即冰封当前所有玩家视距内的已加载区块
        for (ServerPlayer player : world.players()) {
            ChunkPos c = player.chunkPosition();
            for (int dx = -viewDist; dx <= viewDist; dx++) {
                for (int dz = -viewDist; dz <= viewDist; dz++) {
                    LevelChunk chunk = world.getChunkSource().getChunk(c.x + dx, c.z + dz, false);
                    if (chunk != null) {
                        freezeChunkInternal(world, chunk, frozen);
                    }
                }
            }
        }

        // 2. 在以 origin 为圆心、半径 100 格的圆周上均匀升起 16 柱由蓝冰/浮冰随机构成的巨型冰刺，并返回顶端坐标列表！
        return buildSixteenIceSpikes(world, origin, frozen);
    }

    /**
     * 在半径 100 格圆周上均匀生成 16 柱巨型蓝冰/浮冰冰刺（每 22.5° 一柱），返回每柱冰刺的顶端坐标。
     */
    private static List<BlockPos> buildSixteenIceSpikes(ServerLevel world, BlockPos origin, Set<Long> frozen) {
        List<BlockPos> spikeTips = new ArrayList<>(16);
        Set<LevelChunk> dirtyChunks = new HashSet<>();
        int radius = 100;
        for (int i = 0; i < 16; i++) {
            double angle = i * (Math.PI * 2.0 / 16.0);
            int sx = origin.getX() + (int) Math.round(Math.cos(angle) * radius);
            int sz = origin.getZ() + (int) Math.round(Math.sin(angle) * radius);

            // 确保该位置所在区块及周围 1 圈已加载并先保存快照 + 冰封
            int baseCx = sx >> 4;
            int baseCz = sz >> 4;
            for (int dcx = -1; dcx <= 1; dcx++) {
                for (int dcz = -1; dcz <= 1; dcz++) {
                    LevelChunk ch = world.getChunk(baseCx + dcx, baseCz + dcz);
                    if (ch != null) {
                        freezeChunkInternal(world, ch, frozen);
                        dirtyChunks.add(ch);
                    }
                }
            }

            // 查找该柱脚下的地表高度（若低于 origin.y 则以 origin.y 为基准）
            int surfaceY = world.getHeight(Heightmap.Types.WORLD_SURFACE, sx, sz);
            if (surfaceY <= world.getMinBuildHeight() + 2) {
                surfaceY = origin.getY();
            }
            int baseY = Math.max(world.getMinBuildHeight() + 4, surfaceY - 2);
            int spikeHeight = 40 + world.random.nextInt(12); // 40~51 格宏伟冰刺
            double baseR = 5.2;
            int actualTopY = baseY;

            BlockPos.MutableBlockPos mut = new BlockPos.MutableBlockPos();
            for (int dy = 0; dy < spikeHeight; dy++) {
                int y = baseY + dy;
                if (y >= world.getMaxBuildHeight() - 1) break;
                actualTopY = y;
                double progress = dy / (double) spikeHeight;
                double r = baseR * (1.0 - progress) + 0.45;
                int ir = (int) Math.ceil(r);
                for (int dx = -ir; dx <= ir; dx++) {
                    for (int dz = -ir; dz <= ir; dz++) {
                        if (dx * dx + dz * dz <= r * r + 0.35) {
                            mut.set(sx + dx, y, sz + dz);
                            LevelChunk ch = world.getChunk(mut.getX() >> 4, mut.getZ() >> 4);
                            if (ch != null) {
                                // 双重保险：写入任何冰刺方块前确保该区块一定先保存过原始快照
                                freezeChunkInternal(world, ch, frozen);
                                BlockState ice = world.random.nextBoolean()
                                        ? Blocks.BLUE_ICE.defaultBlockState()
                                        : Blocks.PACKED_ICE.defaultBlockState();
                                ch.setBlockState(mut, ice, false);
                                dirtyChunks.add(ch);
                            }
                        }
                    }
                }
            }
            spikeTips.add(new BlockPos(sx, actualTopY + 1, sz));
        }

        // 重建所有冰刺区块的高度图、光照并同步给附近玩家
        for (LevelChunk ch : dirtyChunks) {
            Heightmap.primeHeightmaps(ch, ALL_HEIGHTMAPS);
            relightChunk(world, ch);
            ch.setUnsaved(true);
            sendChunkUpdate(world, ch);
        }
        return spikeTips;
    }

    /**
     * 每 tick 巡检：冰封期间同步冰封新进入视距的区块；复原期间逐步复原所有待恢复区块。
     */
    public static void tickWorld(ServerLevel world) {
        ResourceKey<Level> dimKey = world.dimension();

        // 处理延迟区块数据包补发队列（根治客户端批量复原或刚加载边缘区块时的冰块残留假象）
        Map<Long, Integer> chunkResync = PENDING_CHUNK_RESYNC.get(dimKey);
        if (chunkResync != null && !chunkResync.isEmpty()) {
            List<Long> doneResync = new ArrayList<>();
            for (Map.Entry<Long, Integer> e : chunkResync.entrySet()) {
                int left = e.getValue() - 1;
                if (left <= 0) {
                    ChunkPos cp = new ChunkPos(e.getKey());
                    LevelChunk ch = world.getChunkSource().getChunk(cp.x, cp.z, false);
                    if (ch != null) {
                        sendChunkUpdate(world, ch);
                    }
                    doneResync.add(e.getKey());
                } else {
                    e.setValue(left);
                }
            }
            for (Long k : doneResync) chunkResync.remove(k);
        }

        // 处理延迟光照同步队列（待后台光照线程算完天空光后补发 LightUpdateS2CPacket，彻底消除原冰刺位置黑影）
        Map<Long, Integer> lightQueue = PENDING_LIGHT_SYNC.get(dimKey);
        if (lightQueue != null && !lightQueue.isEmpty()) {
            List<Long> doneLights = new ArrayList<>();
            for (Map.Entry<Long, Integer> e : lightQueue.entrySet()) {
                int left = e.getValue() - 1;
                if (left <= 0) {
                    ChunkPos cp = new ChunkPos(e.getKey());
                    LevelChunk ch = world.getChunkSource().getChunk(cp.x, cp.z, false);
                    if (ch != null) {
                        sendLightOnlyUpdate(world, ch);
                    }
                    doneLights.add(e.getKey());
                } else {
                    e.setValue(left);
                }
            }
            for (Long k : doneLights) lightQueue.remove(k);
        }

        if (FROZEN_WORLDS.contains(dimKey)) {
            Set<Long> frozen = FROZEN_CHUNKS.computeIfAbsent(dimKey, k -> ConcurrentHashMap.newKeySet());
            int viewDist = Math.min(world.getServer().getPlayerList().getViewDistance() + 2, 18);
            for (ServerPlayer player : world.players()) {
                ChunkPos c = player.chunkPosition();
                for (int dx = -viewDist; dx <= viewDist; dx++) {
                    for (int dz = -viewDist; dz <= viewDist; dz++) {
                        long posKey = ChunkPos.asLong(c.x + dx, c.z + dz);
                        if (frozen.contains(posKey)) continue;
                        LevelChunk chunk = world.getChunkSource().getChunk(c.x + dx, c.z + dz, false);
                        if (chunk != null) {
                            freezeChunkInternal(world, chunk, frozen);
                        }
                    }
                }
            }
            return;
        }

        // 主动分批强制加载并复原所有剩余（包括已卸载写入磁盘的）冻结区块：每 tick 最多 16 个，1~2 秒内 100% 写回磁盘零残留！
        Map<Long, ChunkSnapshot> pending = PENDING_RESTORE.get(dimKey);
        if (pending != null && !pending.isEmpty()) {
            List<Long> batch = new ArrayList<>(16);
            for (Long key : pending.keySet()) {
                batch.add(key);
                if (batch.size() >= 16) break;
            }
            for (Long key : batch) {
                ChunkSnapshot snap = pending.remove(key);
                if (snap == null) continue;
                ChunkPos cp = new ChunkPos(key);
                LevelChunk chunk = world.getChunk(cp.x, cp.z);
                if (chunk != null) {
                    applySnapshotToChunk(world, chunk, snap);
                }
            }
        }
    }

    /**
     * 服务端停止/单人退档前，立刻将所有尚未写盘的 PENDING_RESTORE 区块同步复原，防止退档后永久留冰。
     */
    public static void flushAllPendingRestores(ServerLevel world) {
        ResourceKey<Level> dimKey = world.dimension();
        Map<Long, ChunkSnapshot> pending = PENDING_RESTORE.remove(dimKey);
        if (pending == null || pending.isEmpty()) return;
        for (Map.Entry<Long, ChunkSnapshot> entry : pending.entrySet()) {
            ChunkPos cp = new ChunkPos(entry.getKey());
            LevelChunk chunk = world.getChunk(cp.x, cp.z);
            if (chunk != null) {
                applySnapshotToChunk(world, chunk, entry.getValue());
            }
        }
    }

    public static void onChunkLoad(ServerLevel world, LevelChunk chunk) {
        ResourceKey<Level> dimKey = world.dimension();
        long key = chunk.getPos().toLong();

        if (FROZEN_WORLDS.contains(dimKey)) {
            Set<Long> frozen = FROZEN_CHUNKS.computeIfAbsent(dimKey, k -> ConcurrentHashMap.newKeySet());
            if (!frozen.contains(key)) {
                freezeChunkInternal(world, chunk, frozen);
            }
            return;
        }

        Map<Long, ChunkSnapshot> pending = PENDING_RESTORE.get(dimKey);
        if (pending != null) {
            ChunkSnapshot snap = pending.remove(key);
            if (snap != null) {
                applySnapshotToChunk(world, chunk, snap);
            }
        }
    }

    /**
     * 【春之女神】将处于神罚·春逝冰封状态的世界完整恢复原样！
     */
    public static boolean restoreWorld(ServerLevel world) {
        ResourceKey<Level> dimKey = world.dimension();
        FROZEN_WORLDS.remove(dimKey);
        FROZEN_CHUNKS.remove(dimKey);

        Map<Long, ChunkSnapshot> dimSnaps = SNAPSHOTS.remove(dimKey);
        Map<Long, ChunkSnapshot> pending = PENDING_RESTORE.computeIfAbsent(dimKey, k -> new ConcurrentHashMap<>());
        if (dimSnaps != null && !dimSnaps.isEmpty()) {
            for (Map.Entry<Long, ChunkSnapshot> e : dimSnaps.entrySet()) {
                // 若 pending 里已有更早的原始快照，优先保留更早的，避免覆盖
                pending.putIfAbsent(e.getKey(), e.getValue());
            }
        }
        if (pending.isEmpty()) {
            return false;
        }

        // 先立即复原所有当前已加载在内存中的区块（肉眼所见瞬间恢复），剩余已卸载区块由 tickWorld 每 tick 主动强制加载 16 个在 1~2 秒内全部写盘还原！
        List<Long> doneNow = new ArrayList<>();
        for (Map.Entry<Long, ChunkSnapshot> entry : pending.entrySet()) {
            ChunkPos cp = new ChunkPos(entry.getKey());
            LevelChunk chunk = world.getChunkSource().getChunk(cp.x, cp.z, false);
            if (chunk != null) {
                applySnapshotToChunk(world, chunk, entry.getValue());
                doneNow.add(entry.getKey());
            }
        }
        for (Long k : doneNow) pending.remove(k);
        return true;
    }

    /**
     * 兜底融冰恢复（专门用于：旧版本残留或崩溃/重启导致内存快照丢失后，彻底清理周围残留的蓝冰/浮冰与 16 柱冰刺）。
     * 采用逐列地形自适应高度判定（不再依赖施法者所处飞行高度），覆盖半径至少 16 区块（256 格）稳稳包住 100 格冰刺圈。
     */
    public static void fallbackMeltResidualIce(ServerLevel world, BlockPos center) {
        int viewDist = Math.max(Math.min(world.getServer().getPlayerList().getViewDistance() + 4, 18), 12);
        ChunkPos cc = new ChunkPos(center);
        BlockState grass = Blocks.GRASS_BLOCK.defaultBlockState();
        BlockState dirt = Blocks.DIRT.defaultBlockState();
        BlockState stone = Blocks.STONE.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();

        // 估算基准地表高度（扫描施法点下方首个非空气高度，避免玩家飞在高空导致误判）
        BlockPos.MutableBlockPos groundMut = center.mutable();
        while (groundMut.getY() > world.getMinBuildHeight() && world.getBlockState(groundMut).isAir()) {
            groundMut.move(0, -1, 0);
        }
        int approxGroundY = groundMut.getY();

        for (int dx = -viewDist; dx <= viewDist; dx++) {
            for (int dz = -viewDist; dz <= viewDist; dz++) {
                LevelChunk chunk = world.getChunkSource().getChunk(cc.x + dx, cc.z + dz, false);
                if (chunk == null) continue;
                boolean changed = false;
                LevelChunkSection[] sections = chunk.getSections();
                int bottomY = chunk.getMinBuildHeight();
                int topY = chunk.getMaxBuildHeight();

                // 先判断该区块各列是否存在蓝冰/浮冰，按列从上往下精准复原（高耸孤立冰刺化为空气，地表还原草/土/石）
                for (int lx = 0; lx < 16; lx++) {
                    for (int lz = 0; lz < 16; lz++) {
                        int colTop = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, lx, lz);
                        int highestIceY = Integer.MIN_VALUE;
                        int lowestIceY = Integer.MAX_VALUE;
                        boolean hasIce = false;

                        for (int y = Math.min(topY - 1, colTop + 2); y >= bottomY; y--) {
                            int sIdx = (y - bottomY) >> 4;
                            if (sIdx < 0 || sIdx >= sections.length) continue;
                            LevelChunkSection sec = sections[sIdx];
                            if (sec == null || sec.hasOnlyAir()) {
                                y = bottomY + (sIdx << 4);
                                continue;
                            }
                            BlockState cur = sec.getBlockState(lx, y & 15, lz);
                            if (cur.is(Blocks.BLUE_ICE) || cur.is(Blocks.PACKED_ICE)) {
                                if (!hasIce) highestIceY = y;
                                lowestIceY = y;
                                hasIce = true;
                            }
                        }
                        if (!hasIce) continue;

                        // 若该列冰柱高出基准地表 16 格以上，超出部分视为冰刺尖峰清为空气
                        int spikeCutY = Math.max(approxGroundY + 14, lowestIceY + 16);
                        boolean seenSurface = false;
                        int surfaceY = approxGroundY;

                        for (int y = highestIceY; y >= lowestIceY; y--) {
                            int sIdx = (y - bottomY) >> 4;
                            if (sIdx < 0 || sIdx >= sections.length) continue;
                            LevelChunkSection sec = sections[sIdx];
                            if (sec == null || sec.hasOnlyAir()) continue;
                            BlockState cur = sec.getBlockState(lx, y & 15, lz);
                            if (!cur.is(Blocks.BLUE_ICE) && !cur.is(Blocks.PACKED_ICE)) continue;

                            if (highestIceY > spikeCutY && y > approxGroundY + 2) {
                                sec.setBlockState(lx, y & 15, lz, air, false);
                            } else {
                                if (!seenSurface) {
                                    seenSurface = true;
                                    surfaceY = y;
                                    sec.setBlockState(lx, y & 15, lz, grass, false);
                                } else if (y >= surfaceY - 3) {
                                    sec.setBlockState(lx, y & 15, lz, dirt, false);
                                } else {
                                    sec.setBlockState(lx, y & 15, lz, stone, false);
                                }
                            }
                            changed = true;
                        }
                    }
                }
                if (changed) {
                    Heightmap.primeHeightmaps(chunk, ALL_HEIGHTMAPS);
                    relightChunk(world, chunk);
                    chunk.setUnsaved(true);
                    sendChunkUpdate(world, chunk);
                    PENDING_CHUNK_RESYNC
                            .computeIfAbsent(world.dimension(), k -> new ConcurrentHashMap<>())
                            .put(chunk.getPos().toLong(), 3);
                }
            }
        }
    }

    private static void freezeChunkInternal(ServerLevel world, LevelChunk chunk, Set<Long> frozenSet) {
        long posKey = chunk.getPos().toLong();
        if (!frozenSet.add(posKey)) return;

        Map<Long, ChunkSnapshot> dimSnaps = SNAPSHOTS.computeIfAbsent(world.dimension(), k -> new ConcurrentHashMap<>());
        dimSnaps.computeIfAbsent(posKey, k -> captureSnapshot(chunk));

        // 清除方块实体防止残留
        for (BlockPos bePos : new ArrayList<>(chunk.getBlockEntitiesPos())) {
            chunk.removeBlockEntity(bePos);
        }

        BlockState blueIce = Blocks.BLUE_ICE.defaultBlockState();
        BlockState packedIce = Blocks.PACKED_ICE.defaultBlockState();
        LevelChunkSection[] sections = chunk.getSections();
        boolean changed = false;

        for (LevelChunkSection sec : sections) {
            if (sec == null || sec.hasOnlyAir()) continue;
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        BlockState cur = sec.getBlockState(x, y, z);
                        if (!cur.isAir() && !cur.is(Blocks.BEDROCK)) {
                            sec.setBlockState(x, y, z, world.random.nextBoolean() ? blueIce : packedIce, false);
                            changed = true;
                        }
                    }
                }
            }
        }

        if (changed) {
            Heightmap.primeHeightmaps(chunk, ALL_HEIGHTMAPS);
            chunk.setUnsaved(true);
            sendChunkUpdate(world, chunk);
        }
    }

    private static ChunkSnapshot captureSnapshot(LevelChunk chunk) {
        LevelChunkSection[] sections = chunk.getSections();
        BlockState[][] sectionStates = new BlockState[sections.length][];
        for (int s = 0; s < sections.length; s++) {
            LevelChunkSection sec = sections[s];
            if (sec == null || sec.hasOnlyAir()) continue;
            BlockState[] states = new BlockState[4096];
            int idx = 0;
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        states[idx++] = sec.getBlockState(x, y, z);
                    }
                }
            }
            sectionStates[s] = states;
        }
        Map<BlockPos, CompoundTag> beNbts = new HashMap<>();
        for (BlockPos bePos : chunk.getBlockEntitiesPos()) {
            BlockEntity be = chunk.getBlockEntity(bePos);
            if (be != null) {
                beNbts.put(bePos.immutable(), be.saveWithFullMetadata());
            }
        }
        return new ChunkSnapshot(sectionStates, beNbts);
    }

    private static void applySnapshotToChunk(ServerLevel world, LevelChunk chunk, ChunkSnapshot snap) {
        for (BlockPos bePos : new ArrayList<>(chunk.getBlockEntitiesPos())) {
            chunk.removeBlockEntity(bePos);
        }

        LevelChunkSection[] sections = chunk.getSections();
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int s = 0; s < sections.length && s < snap.sectionStates.length; s++) {
            LevelChunkSection sec = sections[s];
            if (sec == null) continue;
            BlockState[] states = snap.sectionStates[s];
            if (states == null) {
                if (!sec.hasOnlyAir()) {
                    for (int y = 0; y < 16; y++)
                        for (int z = 0; z < 16; z++)
                            for (int x = 0; x < 16; x++)
                                sec.setBlockState(x, y, z, air, false);
                }
                continue;
            }
            int idx = 0;
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        sec.setBlockState(x, y, z, states[idx++], false);
                    }
                }
            }
        }

        for (Map.Entry<BlockPos, CompoundTag> beEntry : snap.blockEntities.entrySet()) {
            BlockPos bp = beEntry.getKey();
            BlockEntity be = BlockEntity.loadStatic(bp, chunk.getBlockState(bp), beEntry.getValue());
            if (be != null) {
                chunk.addAndRegisterBlockEntity(be);
            }
        }

        Heightmap.primeHeightmaps(chunk, ALL_HEIGHTMAPS);
        // 彻底重算该区块各层天空光与方块光，消除原冰刺位置残留的黑影光照异常！
        relightChunk(world, chunk);
        chunk.setUnsaved(true);
        sendChunkUpdate(world, chunk);
        // 排入 3 ticks 后补发一次完整区块包，彻底消除客户端批量同步时的边缘冰块残留
        PENDING_CHUNK_RESYNC
                .computeIfAbsent(world.dimension(), k -> new ConcurrentHashMap<>())
                .put(chunk.getPos().toLong(), 3);
    }

    /**
     * 安全异步触发区块全高度区段光照重算（不调用主线程禁止的 doLightUpdates），
     * 并登记 6 ticks 后向客户端补发 LightUpdateS2CPacket，根治冰刺移除后的光照黑影异常且零崩溃。
     */
    private static void relightChunk(ServerLevel world, LevelChunk chunk) {
        LevelLightEngine lp = world.getChunkSource().getLightEngine();
        ChunkPos cp = chunk.getPos();
        int bottomSec = chunk.getMinSection();
        LevelChunkSection[] sections = chunk.getSections();
        for (int i = 0; i < sections.length; i++) {
            LevelChunkSection sec = sections[i];
            boolean empty = (sec == null || sec.hasOnlyAir());
            lp.updateSectionStatus(SectionPos.of(cp, bottomSec + i), empty);
        }
        lp.setLightEnabled(cp, true);
        lp.propagateLightSources(cp);

        int baseX = cp.getMinBlockX();
        int baseZ = cp.getMinBlockZ();
        BlockPos.MutableBlockPos mut = new BlockPos.MutableBlockPos();
        for (int dx = 0; dx < 16; dx += 4) {
            for (int dz = 0; dz < 16; dz += 4) {
                int topY = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, dx, dz);
                lp.checkBlock(mut.set(baseX + dx, Math.min(world.getMaxBuildHeight() - 1, topY + 2), baseZ + dz));
            }
        }
        // 排入 8 ticks 后补发光照同步包（等后台光照线程完成计算）
        PENDING_LIGHT_SYNC
                .computeIfAbsent(world.dimension(), k -> new ConcurrentHashMap<>())
                .put(cp.toLong(), 8);
    }

    private static void sendLightOnlyUpdate(ServerLevel world, LevelChunk chunk) {
        LevelLightEngine lp = world.getChunkSource().getLightEngine();
        ClientboundLightUpdatePacket lightPacket = new ClientboundLightUpdatePacket(chunk.getPos(), lp, null, null);
        Set<ServerPlayer> sent = new HashSet<>();
        for (ServerPlayer p : world.getChunkSource().chunkMap.getPlayers(chunk.getPos(), false)) {
            p.connection.send(lightPacket);
            sent.add(p);
        }
        ChunkPos cp = chunk.getPos();
        int maxDist = world.getServer().getPlayerList().getViewDistance() + 4;
        for (ServerPlayer p : world.players()) {
            if (sent.contains(p)) continue;
            ChunkPos pc = p.chunkPosition();
            if (Math.abs(pc.x - cp.x) <= maxDist && Math.abs(pc.z - cp.z) <= maxDist) {
                p.connection.send(lightPacket);
            }
        }
    }

    private static void sendChunkUpdate(ServerLevel world, LevelChunk chunk) {
        LevelLightEngine lp = world.getChunkSource().getLightEngine();
        ClientboundLevelChunkWithLightPacket packet = new ClientboundLevelChunkWithLightPacket(chunk, lp, null, null);
        ClientboundLightUpdatePacket lightPacket = new ClientboundLightUpdatePacket(chunk.getPos(), lp, null, null);
        Set<ServerPlayer> sent = new HashSet<>();
        for (ServerPlayer p : world.getChunkSource().chunkMap.getPlayers(chunk.getPos(), false)) {
            p.connection.send(packet);
            p.connection.send(lightPacket);
            sent.add(p);
        }
        ChunkPos cp = chunk.getPos();
        int maxDist = world.getServer().getPlayerList().getViewDistance() + 4;
        for (ServerPlayer p : world.players()) {
            if (sent.contains(p)) continue;
            ChunkPos pc = p.chunkPosition();
            if (Math.abs(pc.x - cp.x) <= maxDist && Math.abs(pc.z - cp.z) <= maxDist) {
                p.connection.send(packet);
                p.connection.send(lightPacket);
            }
        }
    }

    private record ChunkSnapshot(BlockState[][] sectionStates, Map<BlockPos, CompoundTag> blockEntities) {}

    public static void resetAll() {
        FROZEN_WORLDS.clear();
        FROZEN_CHUNKS.clear();
        SNAPSHOTS.clear();
        PENDING_RESTORE.clear();
        PENDING_CHUNK_RESYNC.clear();
        PENDING_LIGHT_SYNC.clear();
    }
}
