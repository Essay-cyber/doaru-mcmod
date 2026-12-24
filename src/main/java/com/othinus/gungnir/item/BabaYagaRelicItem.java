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
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 俄罗斯成教 · 歼灭白书首领 · 瓦西里莎「食人魔女圣像（生命之水）」：
 * 召唤“鸡脚小屋的食人婆婆（Baba Yaga）”掌管的「生命之水」：
 * - 右键 / [Z]：瞬间高额再生（回复 18 血 + 生命恢复 III + 伤害吸收 III）并震退周围 8 格敌对生物（对亡灵造成额外除魔重创）。
 */
public class BabaYagaRelicItem extends Item {

    public BabaYagaRelicItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient()) return ActionResult.SUCCESS;

        ServerPlayerEntity sp = (ServerPlayerEntity) user;
        castWaterOfLife(sp);
        return ActionResult.SUCCESS;
    }

    public void castWaterOfLife(ServerPlayerEntity sp) {
        if (!PlayerMagicData.consumeMana(sp, 85f)) return;
        ServerWorld sw = sp.getServerWorld();
        PlayerMagicData.unlockChristianTier(sp, 2);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_CH_BABA_YAGA);

        // 惊人的生命之水再生秘仪
        sp.heal(18.0f);
        sp.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 160, 2));
        sp.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 240, 2));
        sp.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 120, 1));

        MagicCastEffectEntity.spawn(sw, sp.getPos(), sp.getYaw(), 2, MagicCastEffectEntity.COLOR_FROST);
        sw.spawnParticles(ParticleTypes.SPLASH, sp.getX(), sp.getY() + 1.0, sp.getZ(), 80, 2.0, 1.5, 2.0, 0.2);
        sw.spawnParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.0, sp.getZ(), 45, 2.2, 1.5, 2.2, 0.08);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_CIRCLE, SoundCategory.PLAYERS, 1.9f, 1.1f);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.ENTITY_PLAYER_SPLASH_HIGH_SPEED, SoundCategory.PLAYERS, 1.6f, 0.9f);

        Box box = new Box(sp.getX() - 8.5, sp.getY() - 3.0, sp.getZ() - 8.5, sp.getX() + 8.5, sp.getY() + 5.0, sp.getZ() + 8.5);
        for (Entity e : sw.getOtherEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                living.hurtTime = 0;
                float dmg = living.getType().isIn(net.minecraft.registry.tag.EntityTypeTags.UNDEAD) ? 65.0f : 32.0f;
                living.damage(sw, sw.getDamageSources().magic(), dmg);
                Vec3d push = living.getPos().subtract(sp.getPos()).normalize().multiply(1.6);
                living.addVelocity(push.x, 0.5, push.z);
            }
        }
        sp.sendMessage(RainbowTextUtil.flowing("✟ 生命之水 ✟",
                RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.2f, true, false), true);
        sp.getItemCooldownManager().set(this.getDefaultStack(), 80);
    }

    @Override
    public Text getName(ItemStack stack) {
        return RainbowTextUtil.flowing("食人魔女圣像 · 生命之水", RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.2f, true, false);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.literal("俄罗斯成教 · 歼灭白书 · 瓦西里莎秘仪灵装").formatted(Formatting.AQUA));
        tooltip.add(Text.literal("右键 / [Z]：汲取「生命之水」瞬间回复 18 血 + 再生/护盾，并除魔震退周围敌人 (耗魔 85)").formatted(Formatting.GOLD));
        tooltip.add(Text.literal("※ 对亡灵生物造成双倍除魔重创 | 可装入「魔导核心匣」[K]").formatted(Formatting.GRAY));
    }
}
