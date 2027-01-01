package com.othinus.gungnir.item;
import net.minecraft.world.item.Item;
import net.minecraft.world.InteractionResult;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.blade.SlashBladeCombatManager;
import com.othinus.gungnir.blade.SlashBladeItemHelper;
import com.othinus.gungnir.blade.SlashBladeWeapon;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.entity.SlashEffectEntity;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.magic.SaintSystem;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 天草式十字凄教 / 英国清教 · 圣人「神裂火织（Salvere000）」专属拔刀令刀：「七天七刀（Shichiten Shichitou）」。
 * 完整接入拔刀剑系统：腰间两米黑漆金纹太刀鞘 + 拔刀/纳刀态 + 5 连袈裟拔刀斩 + 完美见切格挡 + 幻影剑 + 瞬步 + SA 居合「唯闪」。
 */
public class ShichitenShichitouItem extends SwordItem implements SlashBladeWeapon {

    private static final SlashBladeProfile PROFILE = new SlashBladeProfile(
            "shichiten_shichitou",
            0xFFF2D6, // 圣银樱金主刀光
            0xFFFFFF, // 炽白锋刃
            0x14161F, // 黑漆太刀鞘
            0xFFD166, // 圣金锷与下绪
            2.10f,    // 两米修长令刀鞘
            0.96f,    // 修长太刀宽度
            24.0f,    // 基础拔刀连斩伤害
            3.85f,    // 3D 弧光半径
            20,       // 1.0 秒蓄满 SA「唯闪」
            45,       // 2.25 秒二段极蓄「极·唯闪」
            55f,      // SA 耗魔
            18f,      // 幻影剑耗魔
            "唯闪 · 七连瞬步斩",
            RainbowTextUtil.GOD_GOLD_PALETTE
    );

    public ShichitenShichitouItem(Properties settings) {
        super(net.minecraft.world.item.ToolMaterial.NETHERITE, 16, -2.0f, settings);
    }

    @Override
    public SlashBladeProfile getBladeProfile() {
        return PROFILE;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return SlashBladeItemHelper.getUseAction();
    }

    @Override
    public int getUseDuration(ItemStack stack, net.minecraft.world.entity.LivingEntity entity) {
        return SlashBladeItemHelper.MAX_USE_TIME;
    }

    @Override
    public InteractionResult use(Level world, Player user, InteractionHand hand) {
        return SlashBladeItemHelper.handleUse(world, user, hand, this);
    }

    @Override
    public void onUseTick(Level world, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        SlashBladeItemHelper.handleUsageTick(world, user, stack, remainingUseTicks, this);
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level world, LivingEntity user, int remainingUseTicks) {
        SlashBladeItemHelper.handleStoppedUsing(stack, world, user, remainingUseTicks, this);
        return true;
    }

    @Override
    public boolean triggerQuickArt(ServerLevel sw, ServerPlayer sp, ItemStack stack, boolean sneaking) {
        if (!sneaking) return false;
        if (!PlayerMagicData.consumeMana(sp, 65f)) return false;

        PlayerMagicData.unlockChristianTier(sp, 2);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_CH_YISSEN);

        // 天草式「三教融合破防」：三色交叉 3D 弧光环 + 驱散破防
        Vec3 c = sp.position().add(0, 1.15, 0);
        MagicCastEffectEntity.spawn(sw, sp.position(), sp.getYRot(), 2, MagicCastEffectEntity.COLOR_GOLD);
        SlashEffectEntity.spawn(sw, c, sp.getYRot(), 0f, 0f, 5.4f, 0xFFD166, 0xFFFFFF, 10, true);
        SlashEffectEntity.spawn(sw, c, sp.getYRot() + 60f, 12f, 38f, 5.1f, 0x74F9FF, 0xFFFFFF, 10, false);
        SlashEffectEntity.spawn(sw, c, sp.getYRot() - 60f, -12f, -38f, 5.1f, 0xFF7675, 0xFFFFFF, 10, false);

        sw.sendParticles(ParticleTypes.SWEEP_ATTACK, sp.getX(), sp.getY() + 1.0, sp.getZ(), 14, 4.2, 1.0, 4.2, 0.0);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_CIRCLE, SoundSource.PLAYERS, 1.8f, 1.3f);

        int rank = SlashBladeCombatManager.computeRankIndex(SlashBladeCombatManager.get(sp.getUUID()).styleScore);
        float dmg = SlashBladeCombatManager.computeFinalDamage(sp, stack, 60.0f, rank);
        AABB box = new AABB(sp.getX() - 10.0, sp.getY() - 3.0, sp.getZ() - 10.0, sp.getX() + 10.0, sp.getY() + 5.0, sp.getZ() + 10.0);
        for (Entity e : sw.getEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                living.removeAllEffects();
                living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 140, 2));
                living.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0));
                SlashBladeCombatManager.applyBladeDamage(sw, sp, stack, this, living, dmg, 40);
            }
        }
        SlashBladeCombatManager.addStyleScore(sp, 24f, 40, "三教融合破防", 0xFFD166);
        sp.displayClientMessage(RainbowTextUtil.flowing("✟ 三教融合破防 ✟",
                RainbowTextUtil.GOD_GOLD_PALETTE, 1.35f, true, false), true);
        sp.getCooldowns().addCooldown(new ItemStack(this), 36);
        return true;
    }

    @Override
    public void triggerSlashArt(ServerLevel sw, ServerPlayer sp, ItemStack stack, int rankIndex, boolean fullCharge) {
        PlayerMagicData.unlockChristianTier(sp, 2);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_CH_YISSEN);

        boolean stigma = SaintSystem.isStigmaActive(sp.getUUID());
        int dashDist = fullCharge ? 22 : 16;
        float baseSaDmg = (stigma ? 190.0f : 105.0f) * (fullCharge ? 1.35f : 1.0f);
        float finalDmg = SlashBladeCombatManager.computeFinalDamage(sp, stack, baseSaDmg, rankIndex);

        Vec3 start = sp.position();
        Vec3 dir = sp.getViewVector(1.0f).normalize();
        MagicCastEffectEntity.spawn(sw, start, sp.getYRot(), stigma ? 3 : 2, MagicCastEffectEntity.COLOR_GOLD);
        sw.playSound(null, start.x, start.y, start.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 2.5f, 0.55f);
        sw.playSound(null, start.x, start.y, start.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.2f, 1.55f);

        Set<Entity> hitSet = new HashSet<>();
        Vec3 finalPos = start;
        int slashCount = fullCharge ? 9 : 7;

        for (int i = 1; i <= dashDist; i++) {
            Vec3 p = start.add(dir.scale(i));
            if (sw.getBlockState(BlockPos.containing(p.x, p.y + 1.0, p.z)).isSolid()) {
                break;
            }
            finalPos = p;
            if (i % 2 == 0) {
                sw.sendParticles(ParticleTypes.END_ROD, p.x, p.y + 1.1, p.z, 4, 0.45, 0.4, 0.45, 0.04);
            }
            // 沿途错落绽放七连/九连巨型白银 3D 弧形拔刀光！
            if (i % Math.max(1, dashDist / slashCount) == 0) {
                float roll = ((i * 53) % 140) - 70f;
                float r = (fullCharge ? 5.6f : 4.6f) * (stigma ? 1.25f : 1.0f);
                SlashEffectEntity.spawn(sw, p.add(0, 1.1, 0), sp.getYRot() + ((i % 2 == 0) ? 18f : -18f),
                        sp.getXRot() * 0.4f, roll, r,
                        (i % 2 == 0) ? 0xFFF2D6 : 0xFFD166, 0xFFFFFF, 11, true);
            }

            AABB box = new AABB(p.x - 3.2, p.y - 1.6, p.z - 3.2, p.x + 3.2, p.y + 3.2, p.z + 3.2);
            for (Entity e : sw.getEntities(sp, box)) {
                if (e instanceof LivingEntity living && hitSet.add(living) && !GungnirProtection.hasGungnir(living)) {
                    SlashBladeCombatManager.applyBladeDamage(sw, sp, stack, this, living, finalDmg, 50);
                }
            }
        }

        // 终点收刀十字大弧光
        SlashEffectEntity.spawn(sw, finalPos.add(0, 1.15, 0), sp.getYRot(), 0f, 12f,
                fullCharge ? 6.8f : 5.6f, 0xFFD166, 0xFFFFFF, 12, true);
        SlashEffectEntity.spawn(sw, finalPos.add(0, 1.15, 0), sp.getYRot() + 180f, 0f, -24f,
                fullCharge ? 6.4f : 5.2f, 0x74F9FF, 0xFFFFFF, 12, false);

        sp.teleportTo(sw, finalPos.x, finalPos.y, finalPos.z, java.util.Set.of(), sp.getYRot(), sp.getXRot(), true);
        sp.fallDistance = 0f;
        sp.displayClientMessage(RainbowTextUtil.flowing(
                fullCharge ? "✟ 极·唯闪 ✟" : (stigma ? "✟ 圣人全解放 · 唯闪 ✟" : "✟ 唯闪 ✟"),
                RainbowTextUtil.GOD_GOLD_PALETTE, 1.5f, true, false), true);
    }

    @Override
    public Component getName(ItemStack stack) {
        return RainbowTextUtil.flowing("七天七刀 · 圣人神裂火织", RainbowTextUtil.GOD_GOLD_PALETTE, 1.3f, true, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext world, List<Component> tooltip, TooltipFlag context) {
        tooltip.add(Component.literal("✟ 天草式十字凄教 · 圣人神裂火织 ✟").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("左键连斩 | 右键格挡/蓄力「唯闪」 | 潜行右键「三教破防」").withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.literal("[J] 幻影剑 | [Y] 瞬步突进").withStyle(ChatFormatting.AQUA));
        SlashBladeItemHelper.appendBladeGrowthLine(stack, tooltip);
    }
}
