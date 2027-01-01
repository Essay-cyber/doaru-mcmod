package com.othinus.gungnir;

import com.mojang.blaze3d.platform.InputConstants;
import com.othinus.gungnir.blade.SlashBladeNetworking;
import com.othinus.gungnir.blade.SlashBladeWeapon;
import com.othinus.gungnir.client.AaaBeamRenderer;
import com.othinus.gungnir.client.AaaDrillRenderer;
import com.othinus.gungnir.client.AaaMissileRenderer;
import com.othinus.gungnir.client.BethlehemStarRenderer;
import com.othinus.gungnir.client.BigBangBombRenderer;
import com.othinus.gungnir.client.CoronzonRitualRenderer;
import com.othinus.gungnir.client.DragonStrikeRenderer;
import com.othinus.gungnir.client.GungnirClientState;
import com.othinus.gungnir.client.MagicCastEffectRenderer;
import com.othinus.gungnir.client.MagicHudRenderer;
import com.othinus.gungnir.client.MathersRitualRenderer;
import com.othinus.gungnir.client.NephthysRitualRenderer;
import com.othinus.gungnir.client.NephthysWaterBladeRenderer;
import com.othinus.gungnir.client.NiangNiangPaopeiRenderer;
import com.othinus.gungnir.client.NiangNiangRitualRenderer;
import com.othinus.gungnir.client.PhantomSwordRenderer;
import com.othinus.gungnir.client.ProserpinaRitualRenderer;
import com.othinus.gungnir.client.RosicrucianDomainRenderer;
import com.othinus.gungnir.client.ScreenFx;
import com.othinus.gungnir.client.SlashBladeHudRenderer;
import com.othinus.gungnir.client.SlashEffectRenderer;
import com.othinus.gungnir.client.ThrownGungnirRenderer;
import com.othinus.gungnir.client.VfxConfig;
import com.othinus.gungnir.client.WorldRiftRenderer;
import com.othinus.gungnir.item.AaaArmorItem;
import com.othinus.gungnir.magic.MagicNetworking;
import com.othinus.gungnir.net.AaaNetworking;
import com.othinus.gungnir.util.AaaController;
import com.othinus.gungnir.util.RainbowTextUtil;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * 跨加载器公共客户端核心（Fabric 与 Forge 共享全部渲染器注册表、按键、HUD 与客户端 Tick 逻辑）。
 */
public final class GungnirClient {

    @FunctionalInterface
    public interface EntityRendererRegistrar {
        <T extends Entity> void register(EntityType<? extends T> type, EntityRendererProvider<T> provider);
    }

    public static final KeyMapping KEY_RAILGUN = new KeyMapping(
            "key.gungnir.aaa_railgun", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.category.gungnir.aaa");
    public static final KeyMapping KEY_BARRAGE = new KeyMapping(
            "key.gungnir.aaa_barrage", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.category.gungnir.aaa");
    public static final KeyMapping KEY_DRILL = new KeyMapping(
            "key.gungnir.aaa_drill", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, "key.category.gungnir.aaa");
    public static final KeyMapping KEY_SPEED = new KeyMapping(
            "key.gungnir.aaa_speed", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, "key.category.gungnir.aaa");
    public static final KeyMapping KEY_REFINE_LIFE = new KeyMapping(
            "key.gungnir.refine_life", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, "key.category.gungnir.aaa");
    public static final KeyMapping KEY_STIGMA = new KeyMapping(
            "key.gungnir.saint_stigma", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_X, "key.category.gungnir.aaa");
    public static final KeyMapping KEY_OPEN_CORE_BOX = new KeyMapping(
            "key.gungnir.open_core_box", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.category.gungnir.aaa");
    public static final KeyMapping KEY_CYCLE_CORE = new KeyMapping(
            "key.gungnir.cycle_core", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, "key.category.gungnir.aaa");
    public static final KeyMapping KEY_CAST_CORE = new KeyMapping(
            "key.gungnir.cast_core", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Z, "key.category.gungnir.aaa");
    public static final KeyMapping KEY_CAST_CORE_ULTIMATE = new KeyMapping(
            "key.gungnir.cast_core_ultimate", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_N, "key.category.gungnir.aaa");
    public static final KeyMapping KEY_PHANTOM_SWORD = new KeyMapping(
            "key.gungnir.phantom_sword", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, "key.category.gungnir.aaa");
    public static final KeyMapping KEY_TRICK_DASH = new KeyMapping(
            "key.gungnir.trick_dash", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Y, "key.category.gungnir.aaa");
    public static final KeyMapping KEY_TOGGLE_VFX = new KeyMapping(
            "key.gungnir.toggle_enhanced_vfx", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O, "key.category.gungnir.aaa");

    public static final List<KeyMapping> ALL_KEY_MAPPINGS = List.of(
            KEY_RAILGUN, KEY_BARRAGE, KEY_DRILL, KEY_SPEED,
            KEY_REFINE_LIFE, KEY_STIGMA, KEY_OPEN_CORE_BOX, KEY_CYCLE_CORE,
            KEY_CAST_CORE, KEY_CAST_CORE_ULTIMATE, KEY_PHANTOM_SWORD, KEY_TRICK_DASH,
            KEY_TOGGLE_VFX
    );

    private static int localSpeedTier = 1;
    private static int localSlashRepeatCooldown = 0;

    private GungnirClient() {}

    public static void initClientNetworking() {
        VfxConfig.load();
        AaaNetworking.registerClientReceiver();
        MagicNetworking.registerClientReceivers();
        SlashBladeNetworking.registerClientReceivers();
    }

    public static void registerEntityRenderers(EntityRendererRegistrar reg) {
        reg.register(GungnirMod.THROWN_GUNGNIR_ENTITY, ThrownGungnirRenderer::new);
        reg.register(GungnirMod.WORLD_RIFT_ENTITY, WorldRiftRenderer::new);
        reg.register(GungnirMod.AAA_BEAM_ENTITY, AaaBeamRenderer::new);
        reg.register(GungnirMod.AAA_MISSILE_ENTITY, AaaMissileRenderer::new);
        reg.register(GungnirMod.AAA_DRILL_ENTITY, AaaDrillRenderer::new);
        reg.register(GungnirMod.MAGIC_CAST_EFFECT_ENTITY, MagicCastEffectRenderer::new);
        reg.register(GungnirMod.BETHLEHEM_STAR_ENTITY, BethlehemStarRenderer::new);
        reg.register(GungnirMod.MATHERS_RITUAL_ENTITY, MathersRitualRenderer::new);
        reg.register(GungnirMod.BIG_BANG_BOMB_ENTITY, BigBangBombRenderer::new);
        reg.register(GungnirMod.ROSICRUCIAN_DOMAIN_ENTITY, RosicrucianDomainRenderer::new);
        reg.register(GungnirMod.PROSERPINA_RITUAL_ENTITY, ProserpinaRitualRenderer::new);
        reg.register(GungnirMod.NEPHTHYS_WATER_BLADE_ENTITY, NephthysWaterBladeRenderer::new);
        reg.register(GungnirMod.NEPHTHYS_RITUAL_ENTITY, NephthysRitualRenderer::new);
        reg.register(GungnirMod.CORONZON_RITUAL_ENTITY, CoronzonRitualRenderer::new);
        reg.register(GungnirMod.DRAGON_STRIKE_ENTITY, DragonStrikeRenderer::new);
        reg.register(GungnirMod.NIANGNIANG_PAOPEI_ENTITY, NiangNiangPaopeiRenderer::new);
        reg.register(GungnirMod.NIANGNIANG_RITUAL_ENTITY, NiangNiangRitualRenderer::new);
        reg.register(GungnirMod.SLASH_EFFECT_ENTITY, SlashEffectRenderer::new);
        reg.register(GungnirMod.PHANTOM_SWORD_ENTITY, PhantomSwordRenderer::new);
    }

    public static void renderAllHuds(GuiGraphics ctx, float tickDelta) {
        MagicHudRenderer.render(ctx, tickDelta);
        SlashBladeHudRenderer.render(ctx, tickDelta);
        ScreenFx.renderFlash(ctx, tickDelta);
    }

    public static void onClientTick(Minecraft client) {
        GungnirClientState.tick(client);
        ScreenFx.clientTick(client);
        SlashBladeHudRenderer.clientTick();

        if (client.player == null) return;

        // 拔刀剑左键挥斩监听（空挥、挑空、空连、打怪全场景触发 3D 弧形刀光与多段连招）
        if (localSlashRepeatCooldown > 0) localSlashRepeatCooldown--;
        if (client.screen == null
                && !client.player.isUsingItem()
                && SlashBladeWeapon.isSlashBlade(client.player.getMainHandItem())
                && client.options.keyAttack.isDown()
                && localSlashRepeatCooldown <= 0) {
            localSlashRepeatCooldown = 6;
            client.player.swing(InteractionHand.MAIN_HAND);
            SlashBladeNetworking.sendAction(SlashBladeNetworking.ACTION_COMBO_SLASH);
        }

        // 客户端同步施加鞘翅自由方向推力
        if (AaaArmorItem.isWearingAaa(client.player) && client.player.isFallFlying()) {
            AaaController.applyFlightThrust(client.player, localSpeedTier);
        }

        while (KEY_RAILGUN.consumeClick()) {
            if (AaaArmorItem.isWearingAaa(client.player)) {
                AaaNetworking.sendAction(AaaNetworking.ACTION_RAILGUN);
            }
        }
        while (KEY_BARRAGE.consumeClick()) {
            if (AaaArmorItem.isWearingAaa(client.player)) {
                AaaNetworking.sendAction(AaaNetworking.ACTION_BARRAGE);
            }
        }
        while (KEY_DRILL.consumeClick()) {
            if (AaaArmorItem.isWearingAaa(client.player)) {
                AaaNetworking.sendAction(AaaNetworking.ACTION_DRILL);
            }
        }
        while (KEY_SPEED.consumeClick()) {
            if (AaaArmorItem.isWearingAaa(client.player)) {
                localSpeedTier = (localSpeedTier + 1) % AaaController.SPEED_TIERS.length;
                AaaNetworking.sendAction(AaaNetworking.ACTION_CYCLE_SPEED);
            }
        }
        while (KEY_REFINE_LIFE.consumeClick()) {
            MagicNetworking.sendRefineLifePacket();
        }
        while (KEY_STIGMA.consumeClick()) {
            MagicNetworking.sendActivateStigmaPacket();
        }
        while (KEY_OPEN_CORE_BOX.consumeClick()) {
            MagicNetworking.sendOpenCoreBoxPacket();
        }
        while (KEY_CYCLE_CORE.consumeClick()) {
            MagicNetworking.sendCycleCorePacket();
        }
        while (KEY_CAST_CORE.consumeClick()) {
            MagicNetworking.sendCastCorePacket();
        }
        while (KEY_CAST_CORE_ULTIMATE.consumeClick()) {
            MagicNetworking.sendCastCoreUltimatePacket();
        }
        while (KEY_PHANTOM_SWORD.consumeClick()) {
            if (SlashBladeWeapon.isSlashBlade(client.player.getMainHandItem())) {
                SlashBladeNetworking.sendAction(SlashBladeNetworking.ACTION_PHANTOM_SWORD);
            }
        }
        while (KEY_TRICK_DASH.consumeClick()) {
            if (SlashBladeWeapon.isSlashBlade(client.player.getMainHandItem())) {
                SlashBladeNetworking.sendAction(SlashBladeNetworking.ACTION_TRICK_DASH);
            }
        }
        while (KEY_TOGGLE_VFX.consumeClick()) {
            boolean on = VfxConfig.toggleEnhanced();
            client.player.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0f, on ? 1.45f : 0.72f);
            if (on) {
                client.player.displayClientMessage(RainbowTextUtil.flowing(
                        "✦ 魔法特效增强：已开启 ✦", RainbowTextUtil.GOD_GOLD_PALETTE, 1.4f, true, false), true);
            } else {
                client.player.displayClientMessage(RainbowTextUtil.flowing(
                        "✦ 魔法特效增强：已关闭（标准模式） ✦", RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.2f, false, false), true);
            }
        }
    }
}
