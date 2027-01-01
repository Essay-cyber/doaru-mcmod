package com.othinus.gungnir.neoforge;

import com.othinus.gungnir.GungnirClient;
import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.client.AaaArmorFeatureRenderer;
import com.othinus.gungnir.client.MagicCoreScreen;
import com.othinus.gungnir.client.SlashBladeSheathFeatureRenderer;
import com.othinus.gungnir.client.VfxConfigScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

/**
 * NeoForge 1.21.4 客户端入口壳层。
 */
public final class GungnirNeoForgeClient {

    private GungnirNeoForgeClient() {}

    public static void init(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(
                IConfigScreenFactory.class,
                (c, parent) -> new VfxConfigScreen(parent)
        );

        modBus.addListener(GungnirNeoForgeClient::onClientSetup);
        modBus.addListener(GungnirNeoForgeClient::onRegisterMenuScreens);
        modBus.addListener(GungnirNeoForgeClient::onRegisterRenderers);
        modBus.addListener(GungnirNeoForgeClient::onAddLayers);
        modBus.addListener(GungnirNeoForgeClient::onRegisterKeys);
        modBus.addListener(GungnirNeoForgeClient::onRegisterGuiLayers);

        NeoForge.EVENT_BUS.addListener(GungnirNeoForgeClient::onClientTick);
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(GungnirClient::initClientNetworking);
    }

    private static void onRegisterMenuScreens(RegisterMenuScreensEvent event) {
        event.register(GungnirMod.MAGIC_CORE_SCREEN_HANDLER, MagicCoreScreen::new);
    }

    private static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        GungnirClient.registerEntityRenderers(event::registerEntityRenderer);
    }

    private static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer playerRenderer) {
                playerRenderer.addLayer(new AaaArmorFeatureRenderer(playerRenderer));
                playerRenderer.addLayer(new SlashBladeSheathFeatureRenderer(playerRenderer));
            }
        }
    }

    private static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        for (KeyMapping km : GungnirClient.ALL_KEY_MAPPINGS) {
            event.register(km);
        }
    }

    private static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(
                VanillaGuiLayers.HOTBAR,
                ResourceLocation.fromNamespaceAndPath(GungnirMod.MOD_ID, "magic_hud"),
                (guiGraphics, deltaTracker) ->
                        GungnirClient.renderAllHuds(guiGraphics, deltaTracker.getGameTimeDeltaPartialTick(false))
        );
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        GungnirClient.onClientTick(Minecraft.getInstance());
    }
}
