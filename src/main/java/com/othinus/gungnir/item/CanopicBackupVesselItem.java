package com.othinus.gungnir.item;

import com.othinus.gungnir.util.RainbowTextUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * 埃及神话 · 奈芙蒂斯集合体权能具现 —— 「卡诺匹斯存在备份罐（Canopic Backup Vessel）」：
 * 还原原著两大独有集合体特性：
 * 1. 古埃及“内脏另存”存在备份（右键刻录 99% 备份锚点；潜行+右键发动「集合体转移·存在重构」跨维度瞬移回归锚点）；
 * 2. 新约14「1% 粒子化重构」（右键任意生物/玩家，将微粒化肉体融入其体内，瞬间满血恢复、清除所有负面状态并赐予 60 秒强力守护）。
 */
public class CanopicBackupVesselItem extends Item {

    private static final String KEY_HAS_ANCHOR = "HasAnchor";
    private static final String KEY_DIM = "AnchorDim";
    private static final String KEY_X = "AnchorX";
    private static final String KEY_Y = "AnchorY";
    private static final String KEY_Z = "AnchorZ";
    private static final String KEY_YAW = "AnchorYaw";
    private static final String KEY_PITCH = "AnchorPitch";

    public static final int[] CANOPIC_PALETTE = {0xFECA57, 0x00D2D3, 0xF5F6FA, 0xFF9F43};

    public CanopicBackupVesselItem() {
        super(com.othinus.gungnir.GungnirMod.baseItemProperties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return com.othinus.gungnir.util.NbtUtil.getBoolean(stack, KEY_HAS_ANCHOR);
    }

    /**
     * 右键任意生物/队友：「1% 粒子化重构」——满血治愈 + 清除负面状态 + 60 秒抗性提升与伤害吸收。
     */
    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player user, LivingEntity entity, InteractionHand hand) {
        if (user.level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(user instanceof ServerPlayer sp)) {
            return InteractionResult.PASS;
        }
        ServerLevel sw = sp.serverLevel();

        // 清除目标全部负面状态
        List<net.minecraft.core.Holder<MobEffect>> harmful = new ArrayList<>();
        for (MobEffectInstance inst : entity.getActiveEffects()) {
            if (!inst.getEffect().value().isBeneficial()) {
                harmful.add(inst.getEffect());
            }
        }
        for (net.minecraft.core.Holder<MobEffect> eff : harmful) {
            entity.removeEffect(eff);
        }

        entity.setHealth(entity.getMaxHealth());
        entity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 1200, 3));
        entity.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 1200, 3));
        entity.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 2));

        sw.sendParticles(ParticleTypes.END_ROD,
                entity.getX(), entity.getY() + entity.getBbHeight() * 0.6, entity.getZ(),
                36, 0.5, 0.7, 0.5, 0.08);
        sw.sendParticles(ParticleTypes.GLOW,
                entity.getX(), entity.getY() + entity.getBbHeight() * 0.5, entity.getZ(),
                24, 0.4, 0.5, 0.4, 0.04);
        sw.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.8f, 1.3f);

        sp.displayClientMessage(RainbowTextUtil.flowing("◈ 1% 粒子化重构 · 生命补完 ◈", CANOPIC_PALETTE, 1.45f, true, false), true);
        sp.getCooldowns().addCooldown(new ItemStack(this), 20);
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (world.isClientSide() || !(user instanceof ServerPlayer sp)) {
            return InteractionResult.SUCCESS;
        }
        if (sp.getCooldowns().isOnCooldown(new ItemStack(this))) {
            return InteractionResult.FAIL;
        }

        ServerLevel sw = sp.serverLevel();
        if (sp.isShiftKeyDown()) {
            // 潜行+右键：集合体转移·存在重构（跨维度回归 99% 备份锚点）
            CompoundTag nbt = com.othinus.gungnir.util.NbtUtil.getTag(stack);
            if (!nbt.getBoolean(KEY_HAS_ANCHOR)) {
                sp.displayClientMessage(Component.literal("✦ 尚未刻录集合体备份锚点（请先直接右键刻录） ✦").withStyle(ChatFormatting.GRAY), true);
                return InteractionResult.FAIL;
            }

            ResourceLocation dimId = ResourceLocation.parse(nbt.getString(KEY_DIM));
            ResourceKey<Level> dimKey = ResourceKey.create(Registries.DIMENSION, dimId);
            MinecraftServer server = sw.getServer();
            ServerLevel targetWorld = server.getLevel(dimKey);
            if (targetWorld == null) targetWorld = sw;

            double tx = nbt.getDouble(KEY_X);
            double ty = nbt.getDouble(KEY_Y);
            double tz = nbt.getDouble(KEY_Z);
            float yaw = nbt.getFloat(KEY_YAW);
            float pitch = nbt.getFloat(KEY_PITCH);

            // 出发点粒子化消散
            sw.sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.0, sp.getZ(), 40, 0.5, 0.9, 0.5, 0.12);
            sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.5f, 1.2f);

            sp.teleportTo(targetWorld, tx, ty, tz, java.util.Set.of(), yaw, pitch, true);
            sp.fallDistance = 0f;
            sp.setHealth(sp.getMaxHealth());

            // 落点粒子化重构显现
            targetWorld.sendParticles(ParticleTypes.END_ROD, tx, ty + 1.0, tz, 48, 0.6, 1.0, 0.6, 0.10);
            targetWorld.sendParticles(ParticleTypes.GLOW, tx, ty + 1.0, tz, 30, 0.5, 0.8, 0.5, 0.06);
            targetWorld.playSound(null, tx, ty, tz, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.6f, 1.4f);

            sp.displayClientMessage(RainbowTextUtil.flowing("◈ 集合体转移 · 存在重构 ◈", CANOPIC_PALETTE, 1.5f, true, false), true);
            sp.getCooldowns().addCooldown(new ItemStack(this), 20);
            return InteractionResult.SUCCESS;
        } else {
            // 直接右键：刻录 99% 存在备份锚点
            com.othinus.gungnir.util.NbtUtil.updateTag(stack, nbt -> {
                nbt.putBoolean(KEY_HAS_ANCHOR, true);
                nbt.putString(KEY_DIM, sw.dimension().location().toString());
                nbt.putDouble(KEY_X, sp.getX());
                nbt.putDouble(KEY_Y, sp.getY());
                nbt.putDouble(KEY_Z, sp.getZ());
                nbt.putFloat(KEY_YAW, sp.getYRot());
                nbt.putFloat(KEY_PITCH, sp.getXRot());
            });

            sw.sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.0, sp.getZ(), 32, 0.4, 0.8, 0.4, 0.06);
            sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, SoundSource.PLAYERS, 1.4f, 1.35f);
            sp.displayClientMessage(RainbowTextUtil.flowing("◈ 99% 存在备份锚点已刻录 ◈", CANOPIC_PALETTE, 1.45f, true, false), true);
            sp.getCooldowns().addCooldown(new ItemStack(this), 15);
            return InteractionResult.SUCCESS;
        }
    }

    @Override
    public Component getName(ItemStack stack) {
        return RainbowTextUtil.flowing("奈芙蒂斯 · 卡诺匹斯存在备份罐", CANOPIC_PALETTE, 1.4f, true, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext world, List<Component> tooltip, TooltipFlag context) {
        tooltip.add(RainbowTextUtil.rainbow("✦ 集合体 · 存在备份 ✦", 1.3f, true));
        tooltip.add(Component.literal("右键：刻录锚点 | 潜行+右键：跨维回归").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("右键生物：1% 粒子化重构治愈").withStyle(ChatFormatting.GREEN));
    }
}
