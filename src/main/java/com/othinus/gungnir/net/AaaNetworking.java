package com.othinus.gungnir.net;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.client.GungnirClientState;
import com.othinus.gungnir.util.AaaController;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

/**
 * 模组网络协议（1.21.4 CustomPayload 版本）：
 * 1. 客户端 -> 服务端：A.A.A. 技能与调速按键指令
 * 2. 服务端 -> 客户端：维度「相位终焉」纯黑虚空状态全服同步
 */
public final class AaaNetworking {

    public static final int ACTION_RAILGUN = 1;
    public static final int ACTION_BARRAGE = 2;
    public static final int ACTION_DRILL = 3;
    public static final int ACTION_CYCLE_SPEED = 4;

    private static boolean payloadTypesRegistered = false;

    private AaaNetworking() {}

    public record AaaActionPayload(int action) implements CustomPayload {
        public static final Id<AaaActionPayload> ID = new Id<>(Identifier.of(GungnirMod.MOD_ID, "aaa_action"));
        public static final PacketCodec<RegistryByteBuf, AaaActionPayload> CODEC =
                PacketCodec.tuple(PacketCodecs.VAR_INT, AaaActionPayload::action, AaaActionPayload::new);

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    public record VoidStatePayload(Identifier dimId, boolean isVoid) implements CustomPayload {
        public static final Id<VoidStatePayload> ID = new Id<>(Identifier.of(GungnirMod.MOD_ID, "void_state"));
        public static final PacketCodec<RegistryByteBuf, VoidStatePayload> CODEC =
                PacketCodec.tuple(
                        Identifier.PACKET_CODEC, VoidStatePayload::dimId,
                        PacketCodecs.BOOLEAN, VoidStatePayload::isVoid,
                        VoidStatePayload::new
                );

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    public static void registerPayloadTypes() {
        if (payloadTypesRegistered) return;
        payloadTypesRegistered = true;
        PayloadTypeRegistry.playC2S().register(AaaActionPayload.ID, AaaActionPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(VoidStatePayload.ID, VoidStatePayload.CODEC);
    }

    public static void registerServerReceiver() {
        registerPayloadTypes();
        ServerPlayNetworking.registerGlobalReceiver(AaaActionPayload.ID, (payload, context) -> {
            int action = payload.action();
            ServerPlayerEntity player = context.player();
            context.server().execute(() -> {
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
        registerPayloadTypes();
        ClientPlayNetworking.registerGlobalReceiver(VoidStatePayload.ID, (payload, context) ->
                context.client().execute(() -> GungnirClientState.setWorldVoidFromServer(payload.dimId(), payload.isVoid())));
    }

    public static void sendAction(int action) {
        ClientPlayNetworking.send(new AaaActionPayload(action));
    }

    public static void sendVoidStateToPlayer(ServerPlayerEntity player, RegistryKey<World> dimKey, boolean isVoid) {
        ServerPlayNetworking.send(player, new VoidStatePayload(dimKey.getValue(), isVoid));
    }

    public static void broadcastVoidState(ServerWorld world, boolean isVoid) {
        RegistryKey<World> dimKey = world.getRegistryKey();
        for (ServerPlayerEntity player : world.getPlayers()) {
            sendVoidStateToPlayer(player, dimKey, isVoid);
        }
    }
}
