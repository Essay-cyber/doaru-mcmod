package com.othinus.gungnir.blade;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.client.SlashBladeHudRenderer;
import com.othinus.gungnir.platform.PlatformServices;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * 跨加载器拔刀剑专属网络同步协议。
 */
public final class SlashBladeNetworking {

    public static final ResourceLocation ACTION_PACKET_ID = ResourceLocation.fromNamespaceAndPath(GungnirMod.MOD_ID, "slash_blade_action");
    public static final ResourceLocation HUD_SYNC_PACKET_ID = ResourceLocation.fromNamespaceAndPath(GungnirMod.MOD_ID, "slash_blade_hud");

    public static final int ACTION_COMBO_SLASH = 1;
    public static final int ACTION_PHANTOM_SWORD = 2;
    public static final int ACTION_TRICK_DASH = 3;

    private SlashBladeNetworking() {}

    public static void registerServerReceivers() {
        PlatformServices.INSTANCE.registerServerReceiver(ACTION_PACKET_ID, (server, player, buf) -> {
            int action = buf.readInt();
            switch (action) {
                case ACTION_COMBO_SLASH -> SlashBladeCombatManager.performComboSlash(player);
                case ACTION_PHANTOM_SWORD -> SlashBladeCombatManager.castPhantomSwords(player);
                case ACTION_TRICK_DASH -> SlashBladeCombatManager.performTrickDash(player);
            }
        });
    }

    public static void registerClientReceivers() {
        PlatformServices.INSTANCE.registerClientReceiver(HUD_SYNC_PACKET_ID, buf -> {
            int rankIndex = buf.readInt();
            float styleScore = buf.readFloat();
            int decayTicks = buf.readInt();
            int comboStep = buf.readInt();
            int comboAnimTicks = buf.readInt();
            boolean drawn = buf.readBoolean();
            String lastMove = buf.readUtf(64);
            int accentColor = buf.readInt();
            SlashBladeHudRenderer.updateState(
                    rankIndex, styleScore, decayTicks, comboStep, comboAnimTicks, drawn, lastMove, accentColor);
        });
    }

    public static void sendAction(int action) {
        FriendlyByteBuf buf = PlatformServices.createBuf();
        buf.writeInt(action);
        PlatformServices.INSTANCE.sendToServer(ACTION_PACKET_ID, buf);
    }

    public static void syncHud(ServerPlayer player, int rankIndex, float styleScore, int decayTicks,
                               int comboStep, int comboAnimTicks, boolean drawn, String lastMove, int accentColor) {
        FriendlyByteBuf buf = PlatformServices.createBuf();
        buf.writeInt(rankIndex);
        buf.writeFloat(styleScore);
        buf.writeInt(decayTicks);
        buf.writeInt(comboStep);
        buf.writeInt(comboAnimTicks);
        buf.writeBoolean(drawn);
        buf.writeUtf(lastMove == null ? "" : lastMove, 64);
        buf.writeInt(accentColor);
        PlatformServices.INSTANCE.sendToPlayer(player, HUD_SYNC_PACKET_ID, buf);
    }
}
