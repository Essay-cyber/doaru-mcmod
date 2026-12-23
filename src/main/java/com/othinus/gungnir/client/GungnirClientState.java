package com.othinus.gungnir.client;

import com.othinus.gungnir.entity.WorldRiftEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 客户端全局视觉状态缓存：
 * - 通过服务端全服广播包同步，确保世界内所有玩家（无论距离远近或中途加入）都能同步看到纯黑无太阳虚空世界；
 * - 同时配合本地 WorldRiftEntity 实现撕裂与归还的平滑过渡动画。
 */
public final class GungnirClientState {

    public static float currentVoidProgress = 0.0f;
    public static float localPlayerRaiseProgress = 0.0f;
    public static boolean localPlayerCastingUltimate = false;

    private static final Set<Identifier> VOID_CONSUMED_WORLDS = ConcurrentHashMap.newKeySet();

    private GungnirClientState() {}

    public static void setWorldVoidFromServer(Identifier dimId, boolean isVoid) {
        if (isVoid) {
            VOID_CONSUMED_WORLDS.add(dimId);
        } else {
            VOID_CONSUMED_WORLDS.remove(dimId);
        }
    }

    public static void tick(MinecraftClient client) {
        if (client.world == null || client.player == null) {
            VOID_CONSUMED_WORLDS.clear();
            currentVoidProgress = 0.0f;
            localPlayerRaiseProgress = 0.0f;
            localPlayerCastingUltimate = false;
            return;
        }

        Identifier dimId = client.world.getRegistryKey().getValue();
        Box searchBox = client.player.getBoundingBox().expand(256.0);
        List<WorldRiftEntity> rifts = client.world.getEntitiesByClass(WorldRiftEntity.class, searchBox, e -> true);

        float voidLevel = VOID_CONSUMED_WORLDS.contains(dimId) ? 1.0f : 0.0f;
        float raise = 0.0f;
        boolean casting = false;
        UUID localUuid = client.player.getUuid();

        for (WorldRiftEntity rift : rifts) {
            float vp = rift.getVoidProgress(0.0f);
            if (rift.isRestoreMode()) {
                if (vp >= 0.05f) {
                    VOID_CONSUMED_WORLDS.remove(dimId);
                }
                voidLevel = Math.max(0.0f, 1.0f - vp);
            } else {
                if (vp >= 0.92f) {
                    VOID_CONSUMED_WORLDS.add(dimId);
                    vp = 1.0f;
                }
                voidLevel = Math.max(voidLevel, vp);
            }

            if (localUuid.equals(rift.getOwnerUuid())) {
                casting = true;
                raise = Math.max(raise, rift.getRaiseProgress(0.0f));
            }
        }

        currentVoidProgress = voidLevel;
        localPlayerRaiseProgress = raise;
        localPlayerCastingUltimate = casting;
    }
}
