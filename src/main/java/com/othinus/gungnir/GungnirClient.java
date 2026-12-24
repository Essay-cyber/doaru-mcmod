package com.othinus.gungnir;

import com.othinus.gungnir.client.AaaArmorFeatureRenderer;
import com.othinus.gungnir.client.AaaBeamRenderer;
import com.othinus.gungnir.client.AaaDrillRenderer;
import com.othinus.gungnir.client.AaaMissileRenderer;
import com.othinus.gungnir.client.BethlehemStarRenderer;
import com.othinus.gungnir.client.BigBangBombRenderer;
import com.othinus.gungnir.client.CoronzonRitualRenderer;
import com.othinus.gungnir.client.DragonStrikeRenderer;
import com.othinus.gungnir.client.GungnirClientState;
import com.othinus.gungnir.client.MagicCastEffectRenderer;
import com.othinus.gungnir.client.MagicCoreScreen;
import com.othinus.gungnir.client.MagicHudRenderer;
import com.othinus.gungnir.client.MathersRitualRenderer;
import com.othinus.gungnir.client.NephthysRitualRenderer;
import com.othinus.gungnir.client.NephthysWaterBladeRenderer;
import com.othinus.gungnir.client.NiangNiangPaopeiRenderer;
import com.othinus.gungnir.client.NiangNiangRitualRenderer;
import com.othinus.gungnir.client.ProserpinaRitualRenderer;
import com.othinus.gungnir.client.RosicrucianDomainRenderer;
import com.othinus.gungnir.client.ScreenFx;
import com.othinus.gungnir.client.ThrownGungnirRenderer;
import com.othinus.gungnir.client.WorldRiftRenderer;
import com.othinus.gungnir.item.AaaArmorItem;
import com.othinus.gungnir.magic.MagicNetworking;
import com.othinus.gungnir.net.AaaNetworking;
import com.othinus.gungnir.util.AaaController;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

/**
 * 客户端入口：注册实体渲染器、A.A.A. 穿戴背部 3D 渲染层、快捷键与客户端飞行推力同步。
 */
public class GungnirClient implements ClientModInitializer {

    private static KeyBinding keyRailgun;
    private static KeyBinding keyBarrage;
    private static KeyBinding keyDrill;
    private static KeyBinding keySpeed;
    private static KeyBinding keyRefineLife;
    private static KeyBinding keyStigma;
    private static KeyBinding keyOpenCoreBox;
    private static KeyBinding keyCycleCore;
    private static KeyBinding keyCastCore;
    private static KeyBinding keyCastCoreUltimate;

    private static int localSpeedTier = 1;

    @Override
    public void onInitializeClient() {
        AaaNetworking.registerClientReceiver();
        MagicNetworking.registerClientReceivers();
        MagicHudRenderer.register();
        ScreenFx.register();
        HandledScreens.register(GungnirMod.MAGIC_CORE_SCREEN_HANDLER, MagicCoreScreen::new);
        EntityRendererRegistry.register(GungnirMod.THROWN_GUNGNIR_ENTITY, ThrownGungnirRenderer::new);
        EntityRendererRegistry.register(GungnirMod.WORLD_RIFT_ENTITY, WorldRiftRenderer::new);
        EntityRendererRegistry.register(GungnirMod.AAA_BEAM_ENTITY, AaaBeamRenderer::new);
        EntityRendererRegistry.register(GungnirMod.AAA_MISSILE_ENTITY, AaaMissileRenderer::new);
        EntityRendererRegistry.register(GungnirMod.AAA_DRILL_ENTITY, AaaDrillRenderer::new);
        EntityRendererRegistry.register(GungnirMod.MAGIC_CAST_EFFECT_ENTITY, MagicCastEffectRenderer::new);
        EntityRendererRegistry.register(GungnirMod.BETHLEHEM_STAR_ENTITY, BethlehemStarRenderer::new);
        EntityRendererRegistry.register(GungnirMod.MATHERS_RITUAL_ENTITY, MathersRitualRenderer::new);
        EntityRendererRegistry.register(GungnirMod.BIG_BANG_BOMB_ENTITY, BigBangBombRenderer::new);
        EntityRendererRegistry.register(GungnirMod.ROSICRUCIAN_DOMAIN_ENTITY, RosicrucianDomainRenderer::new);
        EntityRendererRegistry.register(GungnirMod.PROSERPINA_RITUAL_ENTITY, ProserpinaRitualRenderer::new);
        EntityRendererRegistry.register(GungnirMod.NEPHTHYS_WATER_BLADE_ENTITY, NephthysWaterBladeRenderer::new);
        EntityRendererRegistry.register(GungnirMod.NEPHTHYS_RITUAL_ENTITY, NephthysRitualRenderer::new);
        EntityRendererRegistry.register(GungnirMod.CORONZON_RITUAL_ENTITY, CoronzonRitualRenderer::new);
        EntityRendererRegistry.register(GungnirMod.DRAGON_STRIKE_ENTITY, DragonStrikeRenderer::new);
        EntityRendererRegistry.register(GungnirMod.NIANGNIANG_PAOPEI_ENTITY, NiangNiangPaopeiRenderer::new);
        EntityRendererRegistry.register(GungnirMod.NIANGNIANG_RITUAL_ENTITY, NiangNiangRitualRenderer::new);

        // 将 A.A.A. 3D 背部重装机械翼架渲染层挂载到所有玩家渲染器
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((entityType, entityRenderer, registrationHelper, context) -> {
            if (entityRenderer instanceof PlayerEntityRenderer playerRenderer) {
                registrationHelper.register(new AaaArmorFeatureRenderer(playerRenderer));
            }
        });

        // 注册 A.A.A. 快捷键（可在游戏按键绑定界面自由修改）
        keyRailgun = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.gungnir.aaa_railgun", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.category.gungnir.aaa"));
        keyBarrage = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.gungnir.aaa_barrage", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.category.gungnir.aaa"));
        keyDrill = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.gungnir.aaa_drill", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, "key.category.gungnir.aaa"));
        keySpeed = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.gungnir.aaa_speed", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V, "key.category.gungnir.aaa"));
        keyRefineLife = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.gungnir.refine_life", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, "key.category.gungnir.aaa"));
        keyStigma = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.gungnir.saint_stigma", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_X, "key.category.gungnir.aaa"));
        keyOpenCoreBox = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.gungnir.open_core_box", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.category.gungnir.aaa"));
        keyCycleCore = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.gungnir.cycle_core", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_B, "key.category.gungnir.aaa"));
        keyCastCore = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.gungnir.cast_core", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_Z, "key.category.gungnir.aaa"));
        keyCastCoreUltimate = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.gungnir.cast_core_ultimate", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_N, "key.category.gungnir.aaa"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            GungnirClientState.tick(client);
            ScreenFx.clientTick(client);

            if (client.player == null) return;

            // 客户端同步施加鞘翅自由方向推力，确保高速穿梭丝滑无顿挫
            if (AaaArmorItem.isWearingAaa(client.player) && client.player.isFallFlying()) {
                AaaController.applyFlightThrust(client.player, localSpeedTier);
            }

            while (keyRailgun.wasPressed()) {
                if (AaaArmorItem.isWearingAaa(client.player)) {
                    AaaNetworking.sendAction(AaaNetworking.ACTION_RAILGUN);
                }
            }
            while (keyBarrage.wasPressed()) {
                if (AaaArmorItem.isWearingAaa(client.player)) {
                    AaaNetworking.sendAction(AaaNetworking.ACTION_BARRAGE);
                }
            }
            while (keyDrill.wasPressed()) {
                if (AaaArmorItem.isWearingAaa(client.player)) {
                    AaaNetworking.sendAction(AaaNetworking.ACTION_DRILL);
                }
            }
            while (keySpeed.wasPressed()) {
                if (AaaArmorItem.isWearingAaa(client.player)) {
                    localSpeedTier = (localSpeedTier + 1) % AaaController.SPEED_TIERS.length;
                    AaaNetworking.sendAction(AaaNetworking.ACTION_CYCLE_SPEED);
                }
            }
            while (keyRefineLife.wasPressed()) {
                MagicNetworking.sendRefineLifePacket();
            }
            while (keyStigma.wasPressed()) {
                MagicNetworking.sendActivateStigmaPacket();
            }
            while (keyOpenCoreBox.wasPressed()) {
                MagicNetworking.sendOpenCoreBoxPacket();
            }
            while (keyCycleCore.wasPressed()) {
                MagicNetworking.sendCycleCorePacket();
            }
            while (keyCastCore.wasPressed()) {
                MagicNetworking.sendCastCorePacket();
            }
            while (keyCastCoreUltimate.wasPressed()) {
                MagicNetworking.sendCastCoreUltimatePacket();
            }
        });
    }
}
