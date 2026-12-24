package com.othinus.gungnir.magic;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.client.MagicHudRenderer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

/**
 * 地脉、魔力、圣人崩坏与魔导核心匣网络同步协议（1.21.4 CustomPayload 版本）。
 */
public final class MagicNetworking {

    public static final int ACTION_REFINE_LIFE = 1;
    public static final int ACTION_STIGMA_ACTIVATE = 2;
    public static final int ACTION_OPEN_CORE_BOX = 3;
    public static final int ACTION_CYCLE_CORE = 4;
    public static final int ACTION_CAST_CORE = 5;
    public static final int ACTION_CAST_CORE_ULTIMATE = 6;

    private static boolean payloadTypesRegistered = false;

    private MagicNetworking() {}

    public record MagicActionPayload(int action) implements CustomPayload {
        public static final Id<MagicActionPayload> ID = new Id<>(Identifier.of(GungnirMod.MOD_ID, "magic_action"));
        public static final PacketCodec<RegistryByteBuf, MagicActionPayload> CODEC =
                PacketCodec.tuple(PacketCodecs.VAR_INT, MagicActionPayload::action, MagicActionPayload::new);

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    public record MagicSyncPayload(
            float mana, float maxMana, float ley, int tier, int saintOrdinal, int stigmaSec,
            int learnedMask, int activeCoreSlot, ItemStack activeCoreStack,
            int christianTier, int christianMask, int goldenTier, int goldenMask
    ) implements CustomPayload {
        public static final Id<MagicSyncPayload> ID = new Id<>(Identifier.of(GungnirMod.MOD_ID, "magic_sync"));
        public static final PacketCodec<RegistryByteBuf, MagicSyncPayload> CODEC = PacketCodec.of(
                (val, buf) -> {
                    buf.writeFloat(val.mana);
                    buf.writeFloat(val.maxMana);
                    buf.writeFloat(val.ley);
                    buf.writeInt(val.tier);
                    buf.writeInt(val.saintOrdinal);
                    buf.writeInt(val.stigmaSec);
                    buf.writeInt(val.learnedMask);
                    buf.writeInt(val.activeCoreSlot);
                    ItemStack.OPTIONAL_PACKET_CODEC.encode(buf, val.activeCoreStack);
                    buf.writeInt(val.christianTier);
                    buf.writeInt(val.christianMask);
                    buf.writeInt(val.goldenTier);
                    buf.writeInt(val.goldenMask);
                },
                buf -> new MagicSyncPayload(
                        buf.readFloat(),
                        buf.readFloat(),
                        buf.readFloat(),
                        buf.readInt(),
                        buf.readInt(),
                        buf.readInt(),
                        buf.readInt(),
                        buf.readInt(),
                        ItemStack.OPTIONAL_PACKET_CODEC.decode(buf),
                        buf.readInt(),
                        buf.readInt(),
                        buf.readInt(),
                        buf.readInt()
                )
        );

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    public static void registerPayloadTypes() {
        if (payloadTypesRegistered) return;
        payloadTypesRegistered = true;
        PayloadTypeRegistry.playC2S().register(MagicActionPayload.ID, MagicActionPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(MagicSyncPayload.ID, MagicSyncPayload.CODEC);
    }

    public static void registerServerReceivers() {
        registerPayloadTypes();
        ServerPlayNetworking.registerGlobalReceiver(MagicActionPayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            int action = payload.action();
            context.server().execute(() -> {
                switch (action) {
                    case ACTION_REFINE_LIFE -> PlayerMagicData.refineLifeToMana(player);
                    case ACTION_STIGMA_ACTIVATE -> SaintSystem.activateStigma(player);
                    case ACTION_OPEN_CORE_BOX -> MagicCoreInventory.openScreen(player);
                    case ACTION_CYCLE_CORE -> MagicCoreInventory.cycleActiveCore(player);
                    case ACTION_CAST_CORE -> MagicCoreInventory.castActiveCore(player);
                    case ACTION_CAST_CORE_ULTIMATE -> MagicCoreInventory.castActiveCoreUltimate(player);
                }
            });
        });
    }

    public static void registerClientReceivers() {
        registerPayloadTypes();
        ClientPlayNetworking.registerGlobalReceiver(MagicSyncPayload.ID, (p, context) ->
                context.client().execute(() -> MagicHudRenderer.updateState(
                        p.mana(), p.maxMana(), p.ley(), p.tier(), p.saintOrdinal(), p.stigmaSec(),
                        p.learnedMask(), p.activeCoreSlot(), p.activeCoreStack(),
                        p.christianTier(), p.christianMask(), p.goldenTier(), p.goldenMask())));
    }

    public static void sendRefineLifePacket() {
        ClientPlayNetworking.send(new MagicActionPayload(ACTION_REFINE_LIFE));
    }

    public static void sendActivateStigmaPacket() {
        ClientPlayNetworking.send(new MagicActionPayload(ACTION_STIGMA_ACTIVATE));
    }

    public static void sendOpenCoreBoxPacket() {
        ClientPlayNetworking.send(new MagicActionPayload(ACTION_OPEN_CORE_BOX));
    }

    public static void sendCycleCorePacket() {
        ClientPlayNetworking.send(new MagicActionPayload(ACTION_CYCLE_CORE));
    }

    public static void sendCastCorePacket() {
        ClientPlayNetworking.send(new MagicActionPayload(ACTION_CAST_CORE));
    }

    public static void sendCastCoreUltimatePacket() {
        ClientPlayNetworking.send(new MagicActionPayload(ACTION_CAST_CORE_ULTIMATE));
    }

    public static void syncToPlayer(ServerPlayerEntity player, PlayerMagicData.State st) {
        int effectiveTier = PlayerMagicData.getEffectiveTier(player, st);
        syncToPlayer(player, st, effectiveTier);
    }

    public static void syncToPlayer(ServerPlayerEntity player, PlayerMagicData.State st, int effectiveTier) {
        MagicCoreInventory.CoreHolder holder = MagicCoreInventory.get(player.getUuid());
        int activeSlot = Math.floorMod(holder.activeSlot, MagicCoreInventory.SLOT_COUNT);
        ItemStack activeStack = holder.inventory.getStack(activeSlot);

        ServerPlayNetworking.send(player, new MagicSyncPayload(
                st.mana,
                PlayerMagicData.getMaxMana(effectiveTier),
                st.lastLeyStrength,
                effectiveTier,
                st.saintType.ordinal(),
                SaintSystem.getStigmaRemainingSeconds(player.getUuid()),
                PlayerMagicData.encodeNorseSpellMask(st),
                activeSlot,
                activeStack,
                st.christianTier,
                PlayerMagicData.encodeChristianSpellMask(st),
                st.goldenTier,
                PlayerMagicData.encodeGoldenSpellMask(st)
        ));
    }
}
