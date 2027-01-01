package com.othinus.gungnir.neoforge;

import com.othinus.gungnir.GungnirMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * NeoForge 1.21.4 模组主入口壳层。
 */
@Mod(GungnirMod.MOD_ID)
public final class GungnirNeoForgeMod {

    public GungnirNeoForgeMod(IEventBus modBus, ModContainer container) {
        modBus.addListener(this::onRegister);
        modBus.addListener(this::onCommonSetup);
        modBus.addListener(NeoForgePlatformServices::onRegisterPayloads);

        if (FMLEnvironment.dist == Dist.CLIENT) {
            GungnirNeoForgeClient.init(modBus, container);
        }

        IEventBus gameBus = NeoForge.EVENT_BUS;
        gameBus.addListener(this::onChunkLoad);
        gameBus.addListener(this::onServerStopping);
        gameBus.addListener(this::onPlayerLogin);
        gameBus.addListener(this::onPlayerLogout);
        gameBus.addListener(this::onPlayerChangedDim);
        gameBus.addListener(this::onAttackEntity);
        gameBus.addListener(this::onServerTick);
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
    }

    private void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            GungnirMod.onPlayerJoin(sp);
        }
    }

    private void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            GungnirMod.onPlayerDisconnect(sp);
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

    private void onServerTick(ServerTickEvent.Post event) {
        GungnirMod.onServerTick(event.getServer());
    }
}
