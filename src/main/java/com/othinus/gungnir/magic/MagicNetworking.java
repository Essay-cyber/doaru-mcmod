package com.othinus.gungnir.magic;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.client.MagicHudRenderer;
import com.othinus.gungnir.platform.PlatformServices;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * 跨加载器地脉、魔力、圣人崩坏与魔导核心匣网络同步协议。
 */
public final class MagicNetworking {

    public static final ResourceLocation MAGIC_SYNC_ID = ResourceLocation.fromNamespaceAndPath(GungnirMod.MOD_ID, "magic_sync");
    public static final ResourceLocation REFINE_LIFE_ID = ResourceLocation.fromNamespaceAndPath(GungnirMod.MOD_ID, "refine_life");
    public static final ResourceLocation STIGMA_ACTIVATE_ID = ResourceLocation.fromNamespaceAndPath(GungnirMod.MOD_ID, "stigma_activate");
    public static final ResourceLocation OPEN_CORE_BOX_ID = ResourceLocation.fromNamespaceAndPath(GungnirMod.MOD_ID, "open_core_box");
    public static final ResourceLocation CYCLE_CORE_ID = ResourceLocation.fromNamespaceAndPath(GungnirMod.MOD_ID, "cycle_core");
    public static final ResourceLocation CAST_CORE_ID = ResourceLocation.fromNamespaceAndPath(GungnirMod.MOD_ID, "cast_core");
    public static final ResourceLocation CAST_CORE_ULTIMATE_ID = ResourceLocation.fromNamespaceAndPath(GungnirMod.MOD_ID, "cast_core_ultimate");

    private MagicNetworking() {}

    public static void registerServerReceivers() {
        PlatformServices.INSTANCE.registerServerReceiver(REFINE_LIFE_ID, (server, player, buf) ->
                PlayerMagicData.refineLifeToMana(player));
        PlatformServices.INSTANCE.registerServerReceiver(STIGMA_ACTIVATE_ID, (server, player, buf) ->
                SaintSystem.activateStigma(player));
        PlatformServices.INSTANCE.registerServerReceiver(OPEN_CORE_BOX_ID, (server, player, buf) ->
                MagicCoreInventory.openScreen(player));
        PlatformServices.INSTANCE.registerServerReceiver(CYCLE_CORE_ID, (server, player, buf) ->
                MagicCoreInventory.cycleActiveCore(player));
        PlatformServices.INSTANCE.registerServerReceiver(CAST_CORE_ID, (server, player, buf) ->
                MagicCoreInventory.castActiveCore(player));
        PlatformServices.INSTANCE.registerServerReceiver(CAST_CORE_ULTIMATE_ID, (server, player, buf) ->
                MagicCoreInventory.castActiveCoreUltimate(player));
    }

    public static void registerClientReceivers() {
        PlatformServices.INSTANCE.registerClientReceiver(MAGIC_SYNC_ID, buf -> {
            float mana = buf.readFloat();
            float maxMana = buf.readFloat();
            float ley = buf.readFloat();
            int tier = buf.readInt();
            int saintOrdinal = buf.readInt();
            int stigmaSec = buf.readInt();
            int learnedMask = buf.readInt();
            int activeCoreSlot = buf.readInt();
            net.minecraft.nbt.CompoundTag stackTag = buf.readNbt();
            ItemStack activeCoreStack = ItemStack.EMPTY;
            if (stackTag != null && !stackTag.isEmpty()) {
                var mc = net.minecraft.client.Minecraft.getInstance();
                if (mc.level != null) {
                    activeCoreStack = ItemStack.parseOptional(mc.level.registryAccess(), stackTag);
                }
            }
            int christianTier = buf.readInt();
            int christianMask = buf.readInt();
            int goldenTier = buf.readInt();
            int goldenMask = buf.readInt();
            MagicHudRenderer.updateState(
                    mana, maxMana, ley, tier, saintOrdinal, stigmaSec, learnedMask,
                    activeCoreSlot, activeCoreStack, christianTier, christianMask, goldenTier, goldenMask);
        });
    }

    public static void sendRefineLifePacket() {
        PlatformServices.INSTANCE.sendToServer(REFINE_LIFE_ID, PlatformServices.createBuf());
    }

    public static void sendActivateStigmaPacket() {
        PlatformServices.INSTANCE.sendToServer(STIGMA_ACTIVATE_ID, PlatformServices.createBuf());
    }

    public static void sendOpenCoreBoxPacket() {
        PlatformServices.INSTANCE.sendToServer(OPEN_CORE_BOX_ID, PlatformServices.createBuf());
    }

    public static void sendCycleCorePacket() {
        PlatformServices.INSTANCE.sendToServer(CYCLE_CORE_ID, PlatformServices.createBuf());
    }

    public static void sendCastCorePacket() {
        PlatformServices.INSTANCE.sendToServer(CAST_CORE_ID, PlatformServices.createBuf());
    }

    public static void sendCastCoreUltimatePacket() {
        PlatformServices.INSTANCE.sendToServer(CAST_CORE_ULTIMATE_ID, PlatformServices.createBuf());
    }

    public static void syncToPlayer(ServerPlayer player, PlayerMagicData.State st) {
        int effectiveTier = PlayerMagicData.getEffectiveTier(player, st);
        syncToPlayer(player, st, effectiveTier);
    }

    public static void syncToPlayer(ServerPlayer player, PlayerMagicData.State st, int effectiveTier) {
        MagicCoreInventory.CoreHolder holder = MagicCoreInventory.get(player.getUUID());
        int activeSlot = Math.floorMod(holder.activeSlot, MagicCoreInventory.SLOT_COUNT);
        ItemStack activeStack = holder.inventory.getItem(activeSlot);

        FriendlyByteBuf buf = PlatformServices.createBuf();
        buf.writeFloat(st.mana);
        buf.writeFloat(PlayerMagicData.getMaxMana(effectiveTier));
        buf.writeFloat(st.lastLeyStrength);
        buf.writeInt(effectiveTier);
        buf.writeInt(st.saintType.ordinal());
        buf.writeInt(SaintSystem.getStigmaRemainingSeconds(player.getUUID()));
        buf.writeInt(PlayerMagicData.encodeNorseSpellMask(st));
        buf.writeInt(activeSlot);
        net.minecraft.nbt.CompoundTag stackTag = activeStack.isEmpty()
                ? new net.minecraft.nbt.CompoundTag()
                : (net.minecraft.nbt.CompoundTag) activeStack.save(player.registryAccess());
        buf.writeNbt(stackTag);
        buf.writeInt(st.christianTier);
        buf.writeInt(PlayerMagicData.encodeChristianSpellMask(st));
        buf.writeInt(st.goldenTier);
        buf.writeInt(PlayerMagicData.encodeGoldenSpellMask(st));
        PlatformServices.INSTANCE.sendToPlayer(player, MAGIC_SYNC_ID, buf);
    }
}
