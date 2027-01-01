package com.othinus.gungnir.item;
import net.minecraft.world.InteractionResult;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 英国清教 · 必要恶教会 · 茵蒂克丝 [Dedicatus545] —— 「魔道书原典 · 自动书记 (John's Pen)」：
 * 封印着 103,000 册魔道书原典的知识结晶（未入门者强行翻阅会遭受短暂「原典毒素」反噬）。
 * - 右键 / [Z]：「龙王的杀息 (Dragon's Breath)」——撕裂空间放出直径 1 公尺炽白光束（32 格穿透 115 真伤）；
 * - 潜行+右键 / [Shift+Z]：「强制咏唱 & 圣乔治圣域」——打断压制 18 格内敌人并清除其增益，同时展开 6 秒绝对防御圣域。
 */
public class JohnsPenGrimoireItem extends Item {

    public JohnsPenGrimoireItem() {
        super(com.othinus.gungnir.GungnirMod.baseItemProperties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public InteractionResult use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (world.isClientSide()) return InteractionResult.SUCCESS;
        ServerPlayer sp = (ServerPlayer) user;
        if (sp.isShiftKeyDown()) {
            castStGeorgeSanctuary(sp);
        } else {
            castDragonsBreath(sp);
        }
        return InteractionResult.SUCCESS;
    }

    private boolean checkGrimoireToxin(ServerPlayer sp) {
        PlayerMagicData.State st = PlayerMagicData.get(sp.getUUID());
        if (st.christianTier == 0 && st.norseTier == 0 && !sp.isCreative()) {
            sp.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 1));
            sp.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
            sp.displayClientMessage(RainbowTextUtil.flowing("✖ 原典毒素反噬！请先研读《十字教魔导圣典》入门后再驾驭魔道书原典 ✖",
                    RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.3f, true, false), true);
            sp.getCooldowns().addCooldown(new ItemStack(this), 40);
            return false;
        }
        return true;
    }

    public void castDragonsBreath(ServerPlayer sp) {
        if (!checkGrimoireToxin(sp)) return;
        if (!PlayerMagicData.consumeMana(sp, 105f)) return;
        ServerLevel sw = sp.serverLevel();
        PlayerMagicData.unlockChristianTier(sp, 2);

        MagicCastEffectEntity.spawn(sw, sp.position(), sp.getYRot(), 3, MagicCastEffectEntity.COLOR_GOLD);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_BEAM, SoundSource.PLAYERS, 2.6f, 1.25f);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.2f, 1.4f);

        Vec3 start = sp.getEyePosition();
        Vec3 dir = sp.getViewVector(1.0f).normalize();
        Set<Entity> hit = new HashSet<>();
        for (int i = 1; i <= 32; i++) {
            Vec3 p = start.add(dir.scale(i));
            sw.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 5, 0.35, 0.35, 0.35, 0.02);
            sw.sendParticles(ParticleTypes.FLASH, p.x, p.y, p.z, (i % 6 == 0) ? 1 : 0, 0, 0, 0, 0);
            AABB box = new AABB(p.x - 1.8, p.y - 1.8, p.z - 1.8, p.x + 1.8, p.y + 1.8, p.z + 1.8);
            for (Entity e : sw.getEntities(sp, box)) {
                if (e instanceof LivingEntity living && hit.add(living) && !GungnirProtection.hasGungnir(living)) {
                    living.hurtTime = 0;
                    living.invulnerableTime = 0;
                    living.igniteForSeconds(8);
                    living.hurtServer(sw, sw.damageSources().fellOutOfWorld(), 115.0f);
                }
            }
        }
        sp.displayClientMessage(RainbowTextUtil.flowing("✟ 龙王的杀息 ✟",
                RainbowTextUtil.GOD_GOLD_PALETTE, 1.4f, true, false), true);
        sp.getCooldowns().addCooldown(new ItemStack(this), 42);
    }

    public void castStGeorgeSanctuary(ServerPlayer sp) {
        if (!checkGrimoireToxin(sp)) return;
        if (!PlayerMagicData.consumeMana(sp, 115f)) return;
        ServerLevel sw = sp.serverLevel();
        PlayerMagicData.unlockChristianTier(sp, 2);

        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 120, 3));
        sp.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 160, 2));

        MagicCastEffectEntity.spawn(sw, sp.position(), sp.getYRot(), 3, MagicCastEffectEntity.COLOR_COSMIC);
        sw.sendParticles(ParticleTypes.ENCHANT, sp.getX(), sp.getY() + 1.2, sp.getZ(), 100, 4.5, 2.0, 4.5, 0.3);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_CIRCLE, SoundSource.PLAYERS, 2.4f, 1.15f);

        AABB box = new AABB(sp.getX() - 18, sp.getY() - 6, sp.getZ() - 18, sp.getX() + 18, sp.getY() + 8, sp.getZ() + 18);
        for (Entity e : sw.getEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                living.removeAllEffects();
                living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 3));
                living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 2));
                living.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0));
                living.hurtTime = 0;
                living.invulnerableTime = 0;
                living.hurtServer(sw, sw.damageSources().magic(), 48.0f);
            }
        }
        sp.displayClientMessage(RainbowTextUtil.flowing("✟ 强制咏唱 · 圣乔治圣域 ✟",
                RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.4f, true, false), true);
        sp.getCooldowns().addCooldown(new ItemStack(this), 85);
    }

    @Override
    public Component getName(ItemStack stack) {
        return RainbowTextUtil.flowing("魔道书原典 · 自动书记 (John's Pen)", RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.35f, true, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext world, List<Component> tooltip, TooltipFlag context) {
        tooltip.add(Component.literal("英国清教 · 必要恶教会 · 茵蒂克丝 [Dedicatus545]").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("右键 / [Z]：「龙王的杀息」32 格炽白毁灭光束 (115 真伤，耗魔 105)").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("潜行+右键 / [Shift+Z]：「强制咏唱 & 圣乔治圣域」压制 18 格敌人并展开 6 秒圣域防护 (耗魔 115)").withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.literal("※ 蕴含原典毒素（需先入门魔法）| 可装入「魔导核心匣」[K]").withStyle(ChatFormatting.GRAY));
    }
}
