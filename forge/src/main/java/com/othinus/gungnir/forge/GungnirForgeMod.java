package com.othinus.gungnir.forge;

import com.othinus.gungnir.GungnirMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.server.ServerLifecycleHooks;

/**
 * Forge 1.20.1（兼容 NeoForge 1.20.1）模组主入口壳层。
 */
@Mod(GungnirMod.MOD_ID)
public final class GungnirForgeMod {

    public GungnirForgeMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ForgePlatformServices.ensureChannelInit();

        modBus.addListener(this::onRegister);
        modBus.addListener(this::onCommonSetup);

        if (ModList.get().isLoaded("slashblade")) {
            com.othinus.gungnir.forge.compat.slashblade.ToaruSlashBladeCompat.init(modBus);
        }

        if (FMLEnvironment.dist == Dist.CLIENT) {
            GungnirForgeClient.init(modBus);
        }

        IEventBus forgeBus = MinecraftForge.EVENT_BUS;
        forgeBus.addListener(this::onChunkLoad);
        forgeBus.addListener(this::onServerStopping);
        forgeBus.addListener(this::onPlayerLogin);
        forgeBus.addListener(this::onPlayerLogout);
        forgeBus.addListener(this::onPlayerChangedDim);
        forgeBus.addListener(this::onAttackEntity);
        forgeBus.addListener(this::onServerTick);
    }

    private void onRegister(RegisterEvent event) {
        if (event.getRegistryKey().equals(Registries.SOUND_EVENT)) {
            GungnirMod.registerSounds((id, s) -> event.register(Registries.SOUND_EVENT, id, () -> s));
        } else if (event.getRegistryKey().equals(Registries.BLOCK)) {
            GungnirMod.registerBlocks((id, b) -> event.register(Registries.BLOCK, id, () -> b));
        } else if (event.getRegistryKey().equals(Registries.ITEM)) {
            GungnirMod.registerItems((id, i) -> event.register(Registries.ITEM, id, () -> i));
        } else if (event.getRegistryKey().equals(Registries.ENTITY_TYPE)) {
            GungnirMod.registerEntities((id, e) -> event.register(Registries.ENTITY_TYPE, id, () -> e));
        } else if (event.getRegistryKey().equals(Registries.MENU)) {
            GungnirMod.registerMenus((id, m) -> event.register(Registries.MENU, id, () -> m));
        } else if (event.getRegistryKey().equals(Registries.CREATIVE_MODE_TAB)) {
            GungnirMod.registerTabs((id, t) -> event.register(Registries.CREATIVE_MODE_TAB, id, () -> t));
        }
    }

    private void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(GungnirMod::initCommon);
    }

    private void onChunkLoad(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel sw && event.getChunk() instanceof LevelChunk lc) {
            GungnirMod.onChunkLoad(sw, lc);
        }
    }

    private void onServerStopping(ServerStoppingEvent event) {
        GungnirMod.onServerStopping(event.getServer());
        if (ModList.get().isLoaded("slashblade")) {
            com.othinus.gungnir.forge.compat.slashblade.ToaruSlashBladeCompat.resetAll();
        }
    }

    private void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            GungnirMod.onPlayerJoin(sp);
        }
    }

    private void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            GungnirMod.onPlayerDisconnect(sp);
            if (ModList.get().isLoaded("slashblade")) {
                com.othinus.gungnir.forge.compat.slashblade.ToaruSlashBladeCompat.cleanup(sp.getUUID());
            }
        }
    }

    private void onPlayerChangedDim(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            GungnirMod.onPlayerChangedDimension(sp);
        }
    }

    private void onAttackEntity(AttackEntityEvent event) {
        InteractionResult res = GungnirMod.onAttackEntity(
                event.getEntity(), event.getEntity().level(), InteractionHand.MAIN_HAND, event.getTarget());
        if (res.consumesAction()) {
            event.setCanceled(true);
        }
    }

    private void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && ServerLifecycleHooks.getCurrentServer() != null) {
            GungnirMod.onServerTick(ServerLifecycleHooks.getCurrentServer());
        }
    }
}
