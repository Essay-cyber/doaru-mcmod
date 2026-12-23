package com.othinus.gungnir.magic;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.client.MagicHudRenderer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

/**
 * 地脉、魔力、圣人崩坏与魔导核心匣网络同步协议。
 */
public final class MagicNetworking {

    public static final Identifier MAGIC_SYNC_ID = new Identifier(GungnirMod.MOD_ID, "magic_sync");
    public static final Identifier REFINE_LIFE_ID = new Identifier(GungnirMod.MOD_ID, "refine_life");
    public static final Identifier STIGMA_ACTIVATE_ID = new Identifier(GungnirMod.MOD_ID, "stigma_activate");
    public static final Identifier OPEN_CORE_BOX_ID = new Identifier(GungnirMod.MOD_ID, "open_core_box");
    public static final Identifier CYCLE_CORE_ID = new Identifier(GungnirMod.MOD_ID, "cycle_core");
    public static final Identifier CAST_CORE_ID = new Identifier(GungnirMod.MOD_ID, "cast_core");
    public static final Identifier CAST_CORE_ULTIMATE_ID = new Identifier(GungnirMod.MOD_ID, "cast_core_ultimate");

    private MagicNetworking() {}

    public static void registerServerReceivers() {
        ServerPlayNetworking.registerGlobalReceiver(REFINE_LIFE_ID, (server, player, handler, buf, sender) ->
                server.execute(() -> PlayerMagicData.refineLifeToMana(player)));
        ServerPlayNetworking.registerGlobalReceiver(STIGMA_ACTIVATE_ID, (server, player, handler, buf, sender) ->
                server.execute(() -> SaintSystem.activateStigma(player)));
        ServerPlayNetworking.registerGlobalReceiver(OPEN_CORE_BOX_ID, (server, player, handler, buf, sender) ->
                server.execute(() -> MagicCoreInventory.openScreen(player)));
        ServerPlayNetworking.registerGlobalReceiver(CYCLE_CORE_ID, (server, player, handler, buf, sender) ->
                server.execute(() -> MagicCoreInventory.cycleActiveCore(player)));
        ServerPlayNetworking.registerGlobalReceiver(CAST_CORE_ID, (server, player, handler, buf, sender) ->
                server.execute(() -> MagicCoreInventory.castActiveCore(player)));
        ServerPlayNetworking.registerGlobalReceiver(CAST_CORE_ULTIMATE_ID, (server, player, handler, buf, sender) ->
                server.execute(() -> MagicCoreInventory.castActiveCoreUltimate(player)));
    }

    public static void registerClientReceivers() {
        ClientPlayNetworking.registerGlobalReceiver(MAGIC_SYNC_ID, (client, handler, buf, sender) -> {
            float mana = buf.readFloat();
            float maxMana = buf.readFloat();
            float ley = buf.readFloat();
            int tier = buf.readInt();
            int saintOrdinal = buf.readInt();
            int stigmaSec = buf.readInt();
            int learnedMask = buf.readInt();
            int activeCoreSlot = buf.readInt();
            ItemStack activeCoreStack = buf.readItemStack();
            int christianTier = buf.readInt();
            int christianMask = buf.readInt();
            int goldenTier = buf.readInt();
            int goldenMask = buf.readInt();
            client.execute(() -> MagicHudRenderer.updateState(
                    mana, maxMana, ley, tier, saintOrdinal, stigmaSec, learnedMask,
                    activeCoreSlot, activeCoreStack, christianTier, christianMask, goldenTier, goldenMask));
        });
    }

    public static void sendRefineLifePacket() {
        ClientPlayNetworking.send(REFINE_LIFE_ID, PacketByteBufs.empty());
    }

    public static void sendActivateStigmaPacket() {
        ClientPlayNetworking.send(STIGMA_ACTIVATE_ID, PacketByteBufs.empty());
    }

    public static void sendOpenCoreBoxPacket() {
        ClientPlayNetworking.send(OPEN_CORE_BOX_ID, PacketByteBufs.empty());
    }

    public static void sendCycleCorePacket() {
        ClientPlayNetworking.send(CYCLE_CORE_ID, PacketByteBufs.empty());
    }

    public static void sendCastCorePacket() {
        ClientPlayNetworking.send(CAST_CORE_ID, PacketByteBufs.empty());
    }

    public static void sendCastCoreUltimatePacket() {
        ClientPlayNetworking.send(CAST_CORE_ULTIMATE_ID, PacketByteBufs.empty());
    }

    public static void syncToPlayer(ServerPlayerEntity player, PlayerMagicData.State st) {
        int effectiveTier = PlayerMagicData.getEffectiveTier(player, st);
        syncToPlayer(player, st, effectiveTier);
    }

    public static void syncToPlayer(ServerPlayerEntity player, PlayerMagicData.State st, int effectiveTier) {
        MagicCoreInventory.CoreHolder holder = MagicCoreInventory.get(player.getUuid());
        int activeSlot = Math.floorMod(holder.activeSlot, MagicCoreInventory.SLOT_COUNT);
        ItemStack activeStack = holder.inventory.getStack(activeSlot);

        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeFloat(st.mana);
        buf.writeFloat(PlayerMagicData.getMaxMana(effectiveTier));
        buf.writeFloat(st.lastLeyStrength);
        buf.writeInt(effectiveTier);
        buf.writeInt(st.saintType.ordinal());
        buf.writeInt(SaintSystem.getStigmaRemainingSeconds(player.getUuid()));
        buf.writeInt(PlayerMagicData.encodeNorseSpellMask(st));
        buf.writeInt(activeSlot);
        buf.writeItemStack(activeStack);
        buf.writeInt(st.christianTier);
        buf.writeInt(PlayerMagicData.encodeChristianSpellMask(st));
        buf.writeInt(st.goldenTier);
        buf.writeInt(PlayerMagicData.encodeGoldenSpellMask(st));
        ServerPlayNetworking.send(player, MAGIC_SYNC_ID, buf);
    }
}
