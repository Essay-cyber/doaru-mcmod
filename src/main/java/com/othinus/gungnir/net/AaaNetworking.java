package com.othinus.gungnir.net;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.client.GungnirClientState;
import com.othinus.gungnir.platform.PlatformServices;
import com.othinus.gungnir.util.AaaController;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/**
 * 跨加载器模组网络协议：
 * 1. 客户端 -> 服务端：A.A.A. 技能与调速按键指令
 * 2. 服务端 -> 客户端：维度「相位终焉」纯黑虚空状态全服同步
 */
public final class AaaNetworking {

    public static final ResourceLocation ACTION_PACKET_ID = ResourceLocation.fromNamespaceAndPath(GungnirMod.MOD_ID, "aaa_action");
    public static final ResourceLocation VOID_STATE_PACKET_ID = ResourceLocation.fromNamespaceAndPath(GungnirMod.MOD_ID, "void_state");

    public static final int ACTION_RAILGUN = 1;
    public static final int ACTION_BARRAGE = 2;
    public static final int ACTION_DRILL = 3;
    public static final int ACTION_CYCLE_SPEED = 4;

    private AaaNetworking() {}

    public static void registerServerReceiver() {
        PlatformServices.INSTANCE.registerServerReceiver(ACTION_PACKET_ID, (server, player, buf) -> {
            int action = buf.readInt();
            switch (action) {
                case ACTION_RAILGUN -> AaaController.fireRailgun(player);
                case ACTION_BARRAGE -> AaaController.startBarrage(player);
                case ACTION_DRILL -> AaaController.fireDrill(player);
                case ACTION_CYCLE_SPEED -> AaaController.cycleSpeed(player);
            }
        });
    }

    public static void registerClientReceiver() {
        PlatformServices.INSTANCE.registerClientReceiver(VOID_STATE_PACKET_ID, buf -> {
            ResourceLocation dimId = buf.readResourceLocation();
            boolean isVoid = buf.readBoolean();
            GungnirClientState.setWorldVoidFromServer(dimId, isVoid);
        });
    }

    public static void sendAction(int action) {
        FriendlyByteBuf buf = PlatformServices.createBuf();
        buf.writeInt(action);
        PlatformServices.INSTANCE.sendToServer(ACTION_PACKET_ID, buf);
    }

    public static void sendVoidStateToPlayer(ServerPlayer player, ResourceKey<Level> dimKey, boolean isVoid) {
        FriendlyByteBuf buf = PlatformServices.createBuf();
        buf.writeResourceLocation(dimKey.location());
        buf.writeBoolean(isVoid);
        PlatformServices.INSTANCE.sendToPlayer(player, VOID_STATE_PACKET_ID, buf);
    }

    public static void broadcastVoidState(ServerLevel world, boolean isVoid) {
        ResourceKey<Level> dimKey = world.dimension();
        for (ServerPlayer player : world.players()) {
            sendVoidStateToPlayer(player, dimKey, isVoid);
        }
    }
}
