package com.othinus.gungnir.net;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.client.GungnirClientState;
import com.othinus.gungnir.util.AaaController;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

/**
 * 模组网络协议：
 * 1. 客户端 -> 服务端：A.A.A. 技能与调速按键指令
 * 2. 服务端 -> 客户端：维度「相位终焉」纯黑虚空状态全服同步
 */
public final class AaaNetworking {

    public static final Identifier ACTION_PACKET_ID = new Identifier(GungnirMod.MOD_ID, "aaa_action");
    public static final Identifier VOID_STATE_PACKET_ID = new Identifier(GungnirMod.MOD_ID, "void_state");

    public static final int ACTION_RAILGUN = 1;
    public static final int ACTION_BARRAGE = 2;
    public static final int ACTION_DRILL = 3;
    public static final int ACTION_CYCLE_SPEED = 4;

    private AaaNetworking() {}

    public static void registerServerReceiver() {
        ServerPlayNetworking.registerGlobalReceiver(ACTION_PACKET_ID, (server, player, handler, buf, responseSender) -> {
            int action = buf.readInt();
            server.execute(() -> {
                switch (action) {
                    case ACTION_RAILGUN -> AaaController.fireRailgun(player);
                    case ACTION_BARRAGE -> AaaController.startBarrage(player);
                    case ACTION_DRILL -> AaaController.fireDrill(player);
                    case ACTION_CYCLE_SPEED -> AaaController.cycleSpeed(player);
                }
            });
        });
    }

    public static void registerClientReceiver() {
        ClientPlayNetworking.registerGlobalReceiver(VOID_STATE_PACKET_ID, (client, handler, buf, responseSender) -> {
            Identifier dimId = buf.readIdentifier();
            boolean isVoid = buf.readBoolean();
            client.execute(() -> GungnirClientState.setWorldVoidFromServer(dimId, isVoid));
        });
    }

    public static void sendAction(int action) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeInt(action);
        ClientPlayNetworking.send(ACTION_PACKET_ID, buf);
    }

    public static void sendVoidStateToPlayer(ServerPlayerEntity player, RegistryKey<World> dimKey, boolean isVoid) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeIdentifier(dimKey.getValue());
        buf.writeBoolean(isVoid);
        ServerPlayNetworking.send(player, VOID_STATE_PACKET_ID, buf);
    }

    public static void broadcastVoidState(ServerWorld world, boolean isVoid) {
        RegistryKey<World> dimKey = world.getRegistryKey();
        for (ServerPlayerEntity player : world.getPlayers()) {
            sendVoidStateToPlayer(player, dimKey, isVoid);
        }
    }
}
