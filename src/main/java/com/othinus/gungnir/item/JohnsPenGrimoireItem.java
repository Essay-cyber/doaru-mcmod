package com.othinus.gungnir.item;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Rarity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 英国清教 · 必要恶教会 · 茵蒂克丝 [Dedicatus545] —— 「魔道书原典 · 自动书记 (John's Pen)」：
 * 封印着 103,000 册魔道书原典的知识结晶（未入门者强行翻阅会遭受短暂「原典毒素」反噬）。
 * - 右键 / [Z]：「龙王的杀息 (Dragon's Breath)」——撕裂空间放出直径 1 公尺炽白光束（32 格穿透 115 真伤）；
 * - 潜行+右键 / [Shift+Z]：「强制咏唱 & 圣乔治圣域」——打断压制 18 格内敌人并清除其增益，同时展开 6 秒绝对防御圣域。
 */
public class JohnsPenGrimoireItem extends Item {

    public JohnsPenGrimoireItem() {
        super(com.othinus.gungnir.GungnirMod.baseItemSettings().maxCount(1).rarity(Rarity.EPIC).fireproof());
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return true;
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient()) return ActionResult.SUCCESS;
        ServerPlayerEntity sp = (ServerPlayerEntity) user;
        if (sp.isSneaking()) {
            castStGeorgeSanctuary(sp);
        } else {
            castDragonsBreath(sp);
        }
        return ActionResult.SUCCESS;
    }

    private boolean checkGrimoireToxin(ServerPlayerEntity sp) {
        PlayerMagicData.State st = PlayerMagicData.get(sp.getUuid());
        if (st.christianTier == 0 && st.norseTier == 0 && !sp.isCreative()) {
            sp.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 80, 1));
            sp.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 60, 0));
            sp.sendMessage(RainbowTextUtil.flowing("✖ 原典毒素反噬！请先研读《十字教魔导圣典》入门后再驾驭魔道书原典 ✖",
                    RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.3f, true, false), true);
            sp.getItemCooldownManager().set(this.getDefaultStack(), 40);
            return false;
        }
        return true;
    }

    public void castDragonsBreath(ServerPlayerEntity sp) {
        if (!checkGrimoireToxin(sp)) return;
        if (!PlayerMagicData.consumeMana(sp, 105f)) return;
        ServerWorld sw = sp.getServerWorld();
        PlayerMagicData.unlockChristianTier(sp, 2);

        MagicCastEffectEntity.spawn(sw, sp.getPos(), sp.getYaw(), 3, MagicCastEffectEntity.COLOR_GOLD);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_BEAM, SoundCategory.PLAYERS, 2.6f, 1.25f);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.ENTITY_ENDER_DRAGON_GROWL, SoundCategory.PLAYERS, 1.2f, 1.4f);

        Vec3d start = sp.getEyePos();
        Vec3d dir = sp.getRotationVec(1.0f).normalize();
        Set<Entity> hit = new HashSet<>();
        for (int i = 1; i <= 32; i++) {
            Vec3d p = start.add(dir.multiply(i));
            sw.spawnParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 5, 0.35, 0.35, 0.35, 0.02);
            sw.spawnParticles(ParticleTypes.FLASH, p.x, p.y, p.z, (i % 6 == 0) ? 1 : 0, 0, 0, 0, 0);
            Box box = new Box(p.x - 1.8, p.y - 1.8, p.z - 1.8, p.x + 1.8, p.y + 1.8, p.z + 1.8);
            for (Entity e : sw.getOtherEntities(sp, box)) {
                if (e instanceof LivingEntity living && hit.add(living) && !GungnirProtection.hasGungnir(living)) {
                    living.hurtTime = 0;
                    living.setOnFireFor(8);
                    living.damage(sw, sw.getDamageSources().outOfWorld(), 115.0f);
                }
            }
        }
        sp.sendMessage(RainbowTextUtil.flowing("✟ 龙王的杀息 ✟",
                RainbowTextUtil.GOD_GOLD_PALETTE, 1.4f, true, false), true);
        sp.getItemCooldownManager().set(this.getDefaultStack(), 42);
    }

    public void castStGeorgeSanctuary(ServerPlayerEntity sp) {
        if (!checkGrimoireToxin(sp)) return;
        if (!PlayerMagicData.consumeMana(sp, 115f)) return;
        ServerWorld sw = sp.getServerWorld();
        PlayerMagicData.unlockChristianTier(sp, 2);

        sp.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 120, 3));
        sp.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 160, 2));

        MagicCastEffectEntity.spawn(sw, sp.getPos(), sp.getYaw(), 3, MagicCastEffectEntity.COLOR_COSMIC);
        sw.spawnParticles(ParticleTypes.ENCHANT, sp.getX(), sp.getY() + 1.2, sp.getZ(), 100, 4.5, 2.0, 4.5, 0.3);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_CIRCLE, SoundCategory.PLAYERS, 2.4f, 1.15f);

        Box box = new Box(sp.getX() - 18, sp.getY() - 6, sp.getZ() - 18, sp.getX() + 18, sp.getY() + 8, sp.getZ() + 18);
        for (Entity e : sw.getOtherEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                living.clearStatusEffects();
                living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 120, 3));
                living.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 120, 2));
                living.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 80, 0));
                living.hurtTime = 0;
                living.damage(sw, sw.getDamageSources().magic(), 48.0f);
            }
        }
        sp.sendMessage(RainbowTextUtil.flowing("✟ 强制咏唱 · 圣乔治圣域 ✟",
                RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.4f, true, false), true);
        sp.getItemCooldownManager().set(this.getDefaultStack(), 85);
    }

    @Override
    public Text getName(ItemStack stack) {
        return RainbowTextUtil.flowing("魔道书原典 · 自动书记 (John's Pen)", RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.35f, true, false);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.literal("英国清教 · 必要恶教会 · 茵蒂克丝 [Dedicatus545]").formatted(Formatting.AQUA));
        tooltip.add(Text.literal("右键 / [Z]：「龙王的杀息」32 格炽白毁灭光束 (115 真伤，耗魔 105)").formatted(Formatting.GOLD));
        tooltip.add(Text.literal("潜行+右键 / [Shift+Z]：「强制咏唱 & 圣乔治圣域」压制 18 格敌人并展开 6 秒圣域防护 (耗魔 115)").formatted(Formatting.YELLOW));
        tooltip.add(Text.literal("※ 蕴含原典毒素（需先入门魔法）| 可装入「魔导核心匣」[K]").formatted(Formatting.GRAY));
    }
}
