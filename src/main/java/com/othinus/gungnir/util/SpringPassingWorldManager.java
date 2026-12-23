package com.othinus.gungnir.util;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.packet.s2c.play.ChunkDataS2CPacket;
import net.minecraft.network.packet.s2c.play.LightUpdateS2CPacket;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.chunk.light.LightingProvider;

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

    private static final EnumSet<Heightmap.Type> ALL_HEIGHTMAPS = EnumSet.of(
            Heightmap.Type.MOTION_BLOCKING,
            Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,
            Heightmap.Type.OCEAN_FLOOR,
            Heightmap.Type.WORLD_SURFACE
    );

    private static final Set<RegistryKey<World>> FROZEN_WORLDS = ConcurrentHashMap.newKeySet();
    private static final Map<RegistryKey<World>, Set<Long>> FROZEN_CHUNKS = new ConcurrentHashMap<>();
    private static final Map<RegistryKey<World>, Map<Long, ChunkSnapshot>> SNAPSHOTS = new ConcurrentHashMap<>();
    private static final Map<RegistryKey<World>, Map<Long, ChunkSnapshot>> PENDING_RESTORE = new ConcurrentHashMap<>();
    // 延迟光照同步队列：等 ServerLightingProvider 后台光照线程算完天空光后，自动补发 LightUpdateS2CPacket 给客户端
    private static final Map<RegistryKey<World>, Map<Long, Integer>> PENDING_LIGHT_SYNC = new ConcurrentHashMap<>();

    private SpringPassingWorldManager() {}

    public static boolean isSpringPassingActive(ServerWorld world) {
        return FROZEN_WORLDS.contains(world.getRegistryKey());
    }

    public static boolean hasFrozenOrSnapshot(ServerWorld world) {
        RegistryKey<World> k = world.getRegistryKey();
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
    public static List<BlockPos> activateSpringPassing(ServerWorld world, BlockPos origin) {
        RegistryKey<World> dimKey = world.getRegistryKey();
        PENDING_RESTORE.remove(dimKey);
        FROZEN_WORLDS.add(dimKey);

        Set<Long> frozen = FROZEN_CHUNKS.computeIfAbsent(dimKey, k -> ConcurrentHashMap.newKeySet());
        int viewDist = Math.min(world.getServer().getPlayerManager().getViewDistance() + 3, 18);

        // 1. 立即冰封当前所有玩家视距内的已加载区块
        for (ServerPlayerEntity player : world.getPlayers()) {
            ChunkPos c = player.getChunkPos();
            for (int dx = -viewDist; dx <= viewDist; dx++) {
                for (int dz = -viewDist; dz <= viewDist; dz++) {
                    WorldChunk chunk = world.getChunkManager().getWorldChunk(c.x + dx, c.z + dz, false);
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
    private static List<BlockPos> buildSixteenIceSpikes(ServerWorld world, BlockPos origin, Set<Long> frozen) {
        List<BlockPos> spikeTips = new ArrayList<>(16);
        Set<WorldChunk> dirtyChunks = new HashSet<>();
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
                    WorldChunk ch = world.getChunk(baseCx + dcx, baseCz + dcz);
                    if (ch != null) {
                        freezeChunkInternal(world, ch, frozen);
                        dirtyChunks.add(ch);
                    }
                }
            }

            // 查找该柱脚下的地表高度（若低于 origin.y 则以 origin.y 为基准）
            int surfaceY = world.getTopY(Heightmap.Type.WORLD_SURFACE, sx, sz);
            if (surfaceY <= world.getBottomY() + 2) {
                surfaceY = origin.getY();
            }
            int baseY = Math.max(world.getBottomY() + 4, surfaceY - 2);
            int spikeHeight = 40 + world.random.nextInt(12); // 40~51 格宏伟冰刺
            double baseR = 5.2;
            int actualTopY = baseY;

            BlockPos.Mutable mut = new BlockPos.Mutable();
            for (int dy = 0; dy < spikeHeight; dy++) {
                int y = baseY + dy;
                if (y >= world.getTopY() - 1) break;
                actualTopY = y;
                double progress = dy / (double) spikeHeight;
                double r = baseR * (1.0 - progress) + 0.45;
                int ir = (int) Math.ceil(r);
                for (int dx = -ir; dx <= ir; dx++) {
                    for (int dz = -ir; dz <= ir; dz++) {
                        if (dx * dx + dz * dz <= r * r + 0.35) {
                            mut.set(sx + dx, y, sz + dz);
                            WorldChunk ch = world.getChunkManager().getWorldChunk(mut.getX() >> 4, mut.getZ() >> 4, false);
                            if (ch != null) {
                                BlockState ice = world.random.nextBoolean()
                                        ? Blocks.BLUE_ICE.getDefaultState()
                                        : Blocks.PACKED_ICE.getDefaultState();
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
        for (WorldChunk ch : dirtyChunks) {
            Heightmap.populateHeightmaps(ch, ALL_HEIGHTMAPS);
            relightChunk(world, ch);
            ch.setNeedsSaving(true);
            sendChunkUpdate(world, ch);
        }
        return spikeTips;
    }

    /**
     * 每 tick 巡检：冰封期间同步冰封新进入视距的区块；复原期间逐步复原所有待恢复区块。
     */
    public static void tickWorld(ServerWorld world) {
        RegistryKey<World> dimKey = world.getRegistryKey();

        // 处理延迟光照同步队列（待后台光照线程算完天空光后补发 LightUpdateS2CPacket，彻底消除原冰刺位置黑影）
        Map<Long, Integer> lightQueue = PENDING_LIGHT_SYNC.get(dimKey);
        if (lightQueue != null && !lightQueue.isEmpty()) {
            List<Long> doneLights = new ArrayList<>();
            for (Map.Entry<Long, Integer> e : lightQueue.entrySet()) {
                int left = e.getValue() - 1;
                if (left <= 0) {
                    ChunkPos cp = new ChunkPos(e.getKey());
                    WorldChunk ch = world.getChunkManager().getWorldChunk(cp.x, cp.z, false);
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
            int viewDist = Math.min(world.getServer().getPlayerManager().getViewDistance() + 2, 18);
            for (ServerPlayerEntity player : world.getPlayers()) {
                ChunkPos c = player.getChunkPos();
                for (int dx = -viewDist; dx <= viewDist; dx++) {
                    for (int dz = -viewDist; dz <= viewDist; dz++) {
                        long posKey = ChunkPos.toLong(c.x + dx, c.z + dz);
                        if (frozen.contains(posKey)) continue;
                        WorldChunk chunk = world.getChunkManager().getWorldChunk(c.x + dx, c.z + dz, false);
                        if (chunk != null) {
                            freezeChunkInternal(world, chunk, frozen);
                        }
                    }
                }
            }
            return;
        }

        Map<Long, ChunkSnapshot> pending = PENDING_RESTORE.get(dimKey);
        if (pending != null && !pending.isEmpty() && world.getTime() % 4 == 0) {
            List<Long> restoredKeys = new ArrayList<>();
            for (Map.Entry<Long, ChunkSnapshot> entry : pending.entrySet()) {
                ChunkPos cp = new ChunkPos(entry.getKey());
                WorldChunk chunk = world.getChunkManager().getWorldChunk(cp.x, cp.z, false);
                if (chunk != null) {
                    applySnapshotToChunk(world, chunk, entry.getValue());
                    restoredKeys.add(entry.getKey());
                }
            }
            for (Long k : restoredKeys) pending.remove(k);
        }
    }

    public static void onChunkLoad(ServerWorld world, WorldChunk chunk) {
        RegistryKey<World> dimKey = world.getRegistryKey();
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
    public static boolean restoreWorld(ServerWorld world) {
        RegistryKey<World> dimKey = world.getRegistryKey();
        FROZEN_WORLDS.remove(dimKey);
        FROZEN_CHUNKS.remove(dimKey);

        Map<Long, ChunkSnapshot> dimSnaps = SNAPSHOTS.remove(dimKey);
        Map<Long, ChunkSnapshot> pending = PENDING_RESTORE.computeIfAbsent(dimKey, k -> new ConcurrentHashMap<>());
        if (dimSnaps != null && !dimSnaps.isEmpty()) {
            pending.putAll(dimSnaps);
        }
        if (pending.isEmpty()) {
            return false;
        }

        List<Long> doneNow = new ArrayList<>();
        for (Map.Entry<Long, ChunkSnapshot> entry : pending.entrySet()) {
            ChunkPos cp = new ChunkPos(entry.getKey());
            WorldChunk chunk = world.getChunkManager().getWorldChunk(cp.x, cp.z, false);
            if (chunk != null) {
                applySnapshotToChunk(world, chunk, entry.getValue());
                doneNow.add(entry.getKey());
            }
        }
        for (Long k : doneNow) pending.remove(k);
        return true;
    }

    /**
     * 兜底融冰恢复（专门用于：上次崩溃/重启游戏导致内存快照丢失后，清理残留的全图蓝冰/浮冰与 16 柱冰刺）。
     */
    public static void fallbackMeltResidualIce(ServerWorld world, BlockPos center) {
        int viewDist = Math.min(world.getServer().getPlayerManager().getViewDistance() + 2, 12);
        ChunkPos cc = new ChunkPos(center);
        BlockState grass = Blocks.GRASS_BLOCK.getDefaultState();
        BlockState dirt = Blocks.DIRT.getDefaultState();
        BlockState stone = Blocks.STONE.getDefaultState();
        BlockState air = Blocks.AIR.getDefaultState();

        for (int dx = -viewDist; dx <= viewDist; dx++) {
            for (int dz = -viewDist; dz <= viewDist; dz++) {
                WorldChunk chunk = world.getChunkManager().getWorldChunk(cc.x + dx, cc.z + dz, false);
                if (chunk == null) continue;
                boolean changed = false;
                ChunkSection[] sections = chunk.getSectionArray();
                int bottomY = chunk.getBottomY();

                for (int s = 0; s < sections.length; s++) {
                    ChunkSection sec = sections[s];
                    if (sec == null || sec.isEmpty()) continue;
                    int secBaseY = bottomY + (s << 4);
                    for (int y = 0; y < 16; y++) {
                        int worldY = secBaseY + y;
                        for (int z = 0; z < 16; z++) {
                            for (int x = 0; x < 16; x++) {
                                BlockState cur = sec.getBlockState(x, y, z);
                                if (cur.isOf(Blocks.BLUE_ICE) || cur.isOf(Blocks.PACKED_ICE)) {
                                    // 超出周边地表高度的蓝冰/浮冰视为冰刺，融化为空气；地表层恢复为草方块/泥土/石头
                                    if (worldY > center.getY() + 4) {
                                        sec.setBlockState(x, y, z, air, false);
                                    } else if (worldY >= center.getY() - 1) {
                                        sec.setBlockState(x, y, z, grass, false);
                                    } else if (worldY >= center.getY() - 4) {
                                        sec.setBlockState(x, y, z, dirt, false);
                                    } else {
                                        sec.setBlockState(x, y, z, stone, false);
                                    }
                                    changed = true;
                                }
                            }
                        }
                    }
                }
                if (changed) {
                    Heightmap.populateHeightmaps(chunk, ALL_HEIGHTMAPS);
                    relightChunk(world, chunk);
                    chunk.setNeedsSaving(true);
                    sendChunkUpdate(world, chunk);
                }
            }
        }
    }

    private static void freezeChunkInternal(ServerWorld world, WorldChunk chunk, Set<Long> frozenSet) {
        long posKey = chunk.getPos().toLong();
        if (!frozenSet.add(posKey)) return;

        Map<Long, ChunkSnapshot> dimSnaps = SNAPSHOTS.computeIfAbsent(world.getRegistryKey(), k -> new ConcurrentHashMap<>());
        dimSnaps.computeIfAbsent(posKey, k -> captureSnapshot(chunk));

        // 清除方块实体防止残留
        for (BlockPos bePos : new ArrayList<>(chunk.getBlockEntityPositions())) {
            chunk.removeBlockEntity(bePos);
        }

        BlockState blueIce = Blocks.BLUE_ICE.getDefaultState();
        BlockState packedIce = Blocks.PACKED_ICE.getDefaultState();
        ChunkSection[] sections = chunk.getSectionArray();
        boolean changed = false;

        for (ChunkSection sec : sections) {
            if (sec == null || sec.isEmpty()) continue;
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        BlockState cur = sec.getBlockState(x, y, z);
                        if (!cur.isAir() && !cur.isOf(Blocks.BEDROCK)) {
                            sec.setBlockState(x, y, z, world.random.nextBoolean() ? blueIce : packedIce, false);
                            changed = true;
                        }
                    }
                }
            }
        }

        if (changed) {
            Heightmap.populateHeightmaps(chunk, ALL_HEIGHTMAPS);
            chunk.setNeedsSaving(true);
            sendChunkUpdate(world, chunk);
        }
    }

    private static ChunkSnapshot captureSnapshot(WorldChunk chunk) {
        ChunkSection[] sections = chunk.getSectionArray();
        BlockState[][] sectionStates = new BlockState[sections.length][];
        for (int s = 0; s < sections.length; s++) {
            ChunkSection sec = sections[s];
            if (sec == null || sec.isEmpty()) continue;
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
        Map<BlockPos, NbtCompound> beNbts = new HashMap<>();
        for (BlockPos bePos : chunk.getBlockEntityPositions()) {
            BlockEntity be = chunk.getBlockEntity(bePos);
            if (be != null) {
                beNbts.put(bePos.toImmutable(), be.createNbtWithIdentifyingData());
            }
        }
        return new ChunkSnapshot(sectionStates, beNbts);
    }

    private static void applySnapshotToChunk(ServerWorld world, WorldChunk chunk, ChunkSnapshot snap) {
        for (BlockPos bePos : new ArrayList<>(chunk.getBlockEntityPositions())) {
            chunk.removeBlockEntity(bePos);
        }

        ChunkSection[] sections = chunk.getSectionArray();
        BlockState air = Blocks.AIR.getDefaultState();
        for (int s = 0; s < sections.length && s < snap.sectionStates.length; s++) {
            ChunkSection sec = sections[s];
            if (sec == null) continue;
            BlockState[] states = snap.sectionStates[s];
            if (states == null) {
                if (!sec.isEmpty()) {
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

        for (Map.Entry<BlockPos, NbtCompound> beEntry : snap.blockEntities.entrySet()) {
            BlockPos bp = beEntry.getKey();
            BlockEntity be = BlockEntity.createFromNbt(bp, chunk.getBlockState(bp), beEntry.getValue());
            if (be != null) {
                chunk.addBlockEntity(be);
            }
        }

        Heightmap.populateHeightmaps(chunk, ALL_HEIGHTMAPS);
        // 彻底重算该区块各层天空光与方块光，消除原冰刺位置残留的黑影光照异常！
        relightChunk(world, chunk);
        chunk.setNeedsSaving(true);
        sendChunkUpdate(world, chunk);
    }

    /**
     * 安全异步触发区块全高度区段光照重算（不调用主线程禁止的 doLightUpdates），
     * 并登记 6 ticks 后向客户端补发 LightUpdateS2CPacket，根治冰刺移除后的光照黑影异常且零崩溃。
     */
    private static void relightChunk(ServerWorld world, WorldChunk chunk) {
        LightingProvider lp = world.getChunkManager().getLightingProvider();
        ChunkPos cp = chunk.getPos();
        int bottomSec = chunk.getBottomSectionCoord();
        ChunkSection[] sections = chunk.getSectionArray();
        for (int i = 0; i < sections.length; i++) {
            ChunkSection sec = sections[i];
            boolean empty = (sec == null || sec.isEmpty());
            lp.setSectionStatus(ChunkSectionPos.from(cp, bottomSec + i), empty);
        }
        lp.setColumnEnabled(cp, true);
        lp.propagateLight(cp);

        int baseX = cp.getStartX();
        int baseZ = cp.getStartZ();
        BlockPos.Mutable mut = new BlockPos.Mutable();
        for (int dx = 0; dx < 16; dx += 4) {
            for (int dz = 0; dz < 16; dz += 4) {
                int topY = chunk.sampleHeightmap(Heightmap.Type.WORLD_SURFACE, dx, dz);
                lp.checkBlock(mut.set(baseX + dx, Math.min(world.getTopY() - 1, topY + 2), baseZ + dz));
            }
        }
        // 排入 8 ticks 后补发光照同步包（等后台光照线程完成计算）
        PENDING_LIGHT_SYNC
                .computeIfAbsent(world.getRegistryKey(), k -> new ConcurrentHashMap<>())
                .put(cp.toLong(), 8);
    }

    private static void sendLightOnlyUpdate(ServerWorld world, WorldChunk chunk) {
        LightingProvider lp = world.getChunkManager().getLightingProvider();
        LightUpdateS2CPacket lightPacket = new LightUpdateS2CPacket(chunk.getPos(), lp, null, null);
        Set<ServerPlayerEntity> sent = new HashSet<>();
        for (ServerPlayerEntity p : PlayerLookup.tracking(world, chunk.getPos())) {
            p.networkHandler.sendPacket(lightPacket);
            sent.add(p);
        }
        ChunkPos cp = chunk.getPos();
        int maxDist = world.getServer().getPlayerManager().getViewDistance() + 4;
        for (ServerPlayerEntity p : world.getPlayers()) {
            if (sent.contains(p)) continue;
            ChunkPos pc = p.getChunkPos();
            if (Math.abs(pc.x - cp.x) <= maxDist && Math.abs(pc.z - cp.z) <= maxDist) {
                p.networkHandler.sendPacket(lightPacket);
            }
        }
    }

    private static void sendChunkUpdate(ServerWorld world, WorldChunk chunk) {
        LightingProvider lp = world.getChunkManager().getLightingProvider();
        ChunkDataS2CPacket packet = new ChunkDataS2CPacket(chunk, lp, null, null);
        LightUpdateS2CPacket lightPacket = new LightUpdateS2CPacket(chunk.getPos(), lp, null, null);
        Set<ServerPlayerEntity> sent = new HashSet<>();
        for (ServerPlayerEntity p : PlayerLookup.tracking(world, chunk.getPos())) {
            p.networkHandler.sendPacket(packet);
            p.networkHandler.sendPacket(lightPacket);
            sent.add(p);
        }
        ChunkPos cp = chunk.getPos();
        int maxDist = world.getServer().getPlayerManager().getViewDistance() + 4;
        for (ServerPlayerEntity p : world.getPlayers()) {
            if (sent.contains(p)) continue;
            ChunkPos pc = p.getChunkPos();
            if (Math.abs(pc.x - cp.x) <= maxDist && Math.abs(pc.z - cp.z) <= maxDist) {
                p.networkHandler.sendPacket(packet);
                p.networkHandler.sendPacket(lightPacket);
            }
        }
    }

    private record ChunkSnapshot(BlockState[][] sectionStates, Map<BlockPos, NbtCompound> blockEntities) {}
}
