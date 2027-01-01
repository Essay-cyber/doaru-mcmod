package com.othinus.gungnir.forge;

import com.othinus.gungnir.GungnirClient;
import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.client.AaaArmorFeatureRenderer;
import com.othinus.gungnir.client.MagicCoreScreen;
import com.othinus.gungnir.client.SlashBladeSheathFeatureRenderer;
import com.othinus.gungnir.client.VfxConfigScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * Forge 1.20.1 客户端入口壳层。
 */
public final class GungnirForgeClient {

    private GungnirForgeClient() {}

    public static void init(IEventBus modBus) {
        ModLoadingContext.get().registerExtensionPoint(
                ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new VfxConfigScreen(parent)));

        modBus.addListener(GungnirForgeClient::onClientSetup);
        modBus.addListener(GungnirForgeClient::onRegisterRenderers);
        modBus.addListener(GungnirForgeClient::onAddLayers);
        modBus.addListener(GungnirForgeClient::onRegisterKeys);

        IEventBus forgeBus = MinecraftForge.EVENT_BUS;
        forgeBus.addListener(GungnirForgeClient::onClientTick);
        forgeBus.addListener(GungnirForgeClient::onRenderGuiOverlay);
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            GungnirClient.initClientNetworking();
            MenuScreens.register(GungnirMod.MAGIC_CORE_SCREEN_HANDLER, MagicCoreScreen::new);
        });
    }

    private static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        GungnirClient.registerEntityRenderers(event::registerEntityRenderer);
    }

    private static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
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

    private static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            GungnirClient.onClientTick(Minecraft.getInstance());
        }
    }

    private static void onRenderGuiOverlay(RenderGuiOverlayEvent.Post event) {
        if (event.getOverlay().id().equals(VanillaGuiOverlay.HOTBAR.id())) {
            GungnirClient.renderAllHuds(event.getGuiGraphics(), event.getPartialTick());
        }
    }
}
