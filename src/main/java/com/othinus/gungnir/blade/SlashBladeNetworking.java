package com.othinus.gungnir.blade;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.client.SlashBladeHudRenderer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

/**
 * 拔刀剑专属网络同步协议：
 * - 客户端 -> 服务端：空挥/连段左键斩击、幻影剑齐射、瞬步突进、格挡架势同步
 * - 服务端 -> 客户端：连击评级 (D~SSS)、分数、衰减计时、当前招式名、拔刀/纳刀态与 SA 蓄力反馈
 */
public final class SlashBladeNetworking {

    public static final Identifier ACTION_PACKET_ID = new Identifier(GungnirMod.MOD_ID, "slash_blade_action");
    public static final Identifier HUD_SYNC_PACKET_ID = new Identifier(GungnirMod.MOD_ID, "slash_blade_hud");

    public static final int ACTION_COMBO_SLASH = 1;
    public static final int ACTION_PHANTOM_SWORD = 2;
    public static final int ACTION_TRICK_DASH = 3;

    private SlashBladeNetworking() {}

    public static void registerServerReceivers() {
        ServerPlayNetworking.registerGlobalReceiver(ACTION_PACKET_ID, (server, player, handler, buf, responseSender) -> {
            int action = buf.readInt();
            server.execute(() -> {
                switch (action) {
                    case ACTION_COMBO_SLASH -> SlashBladeCombatManager.performComboSlash(player);
                    case ACTION_PHANTOM_SWORD -> SlashBladeCombatManager.castPhantomSwords(player);
                    case ACTION_TRICK_DASH -> SlashBladeCombatManager.performTrickDash(player);
                }
            });
        });
    }

    public static void registerClientReceivers() {
        ClientPlayNetworking.registerGlobalReceiver(HUD_SYNC_PACKET_ID, (client, handler, buf, responseSender) -> {
            int rankIndex = buf.readInt();
            float styleScore = buf.readFloat();
            int decayTicks = buf.readInt();
            int comboStep = buf.readInt();
            int comboAnimTicks = buf.readInt();
            boolean drawn = buf.readBoolean();
            String lastMove = buf.readString(64);
            int accentColor = buf.readInt();
            client.execute(() -> SlashBladeHudRenderer.updateState(
                    rankIndex, styleScore, decayTicks, comboStep, comboAnimTicks, drawn, lastMove, accentColor));
        });
    }

    public static void sendAction(int action) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeInt(action);
        ClientPlayNetworking.send(ACTION_PACKET_ID, buf);
    }

    public static void syncHud(ServerPlayerEntity player, int rankIndex, float styleScore, int decayTicks,
                               int comboStep, int comboAnimTicks, boolean drawn, String lastMove, int accentColor) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeInt(rankIndex);
        buf.writeFloat(styleScore);
        buf.writeInt(decayTicks);
        buf.writeInt(comboStep);
        buf.writeInt(comboAnimTicks);
        buf.writeBoolean(drawn);
        buf.writeString(lastMove == null ? "" : lastMove, 64);
        buf.writeInt(accentColor);
        ServerPlayNetworking.send(player, HUD_SYNC_PACKET_ID, buf);
    }
}
