package com.othinus.gungnir.item;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.magic.SaintSystem;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolMaterials;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 天草式十字凄教 / 英国清教 · 圣人「神裂火织（Salvere000）」专属令刀：
 * 「七天七刀（Shichiten Shichitou）」——纯 3D 超长日本令刀建模！
 * - 右键：释放圣人拔刀术「唯闪（Yissen）」——瞬步突进 14 格并斩出七道白银斩击波，造成 95 点高穿透伤害（圣人崩坏期间翻倍至 190 点！）；
 * - 潜行+右键：天草式「三教融合破防（十字教×佛教×神道）」——对 10 格内敌人破除护盾/增益、施加虚弱并造成 60 点真实伤害。
 */
public class ShichitenShichitouItem extends SwordItem {

    public ShichitenShichitouItem(Settings settings) {
        super(ToolMaterials.NETHERITE, 16, -2.0f, settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient()) return TypedActionResult.success(stack);

        ServerPlayerEntity sp = (ServerPlayerEntity) user;
        ServerWorld sw = (ServerWorld) world;

        if (sp.isSneaking()) {
            if (!PlayerMagicData.consumeMana(sp, 80f)) return TypedActionResult.fail(stack);
            PlayerMagicData.unlockChristianTier(sp, 2);
            PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_CH_YISSEN);

            MagicCastEffectEntity.spawn(sw, sp.getPos(), sp.getYaw(), 3, MagicCastEffectEntity.COLOR_GOLD);
            sw.spawnParticles(ParticleTypes.SWEEP_ATTACK, sp.getX(), sp.getY() + 1.0, sp.getZ(), 18, 4.5, 1.0, 4.5, 0.0);
            sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_CIRCLE, SoundCategory.PLAYERS, 2.0f, 1.25f);

            Box box = new Box(sp.getX() - 10.0, sp.getY() - 3.0, sp.getZ() - 10.0, sp.getX() + 10.0, sp.getY() + 5.0, sp.getZ() + 10.0);
            for (Entity e : sw.getOtherEntities(sp, box)) {
                if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                    living.clearStatusEffects();
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 140, 2));
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 160, 0));
                    living.hurtTime = 0;
                    living.damage(sw.getDamageSources().outOfWorld(), 60.0f);
                }
            }
            sp.sendMessage(RainbowTextUtil.flowing("✟ 三教融合破防 ✟",
                    RainbowTextUtil.GOD_GOLD_PALETTE, 1.3f, true, false), true);
            sp.getItemCooldownManager().set(this, 50);
            return TypedActionResult.success(stack);
        }

        // 唯闪（Yissen）
        if (!PlayerMagicData.consumeMana(sp, 65f)) return TypedActionResult.fail(stack);
        PlayerMagicData.unlockChristianTier(sp, 2);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_CH_YISSEN);

        boolean stigma = SaintSystem.isStigmaActive(sp.getUuid());
        float damage = stigma ? 190.0f : 95.0f;

        Vec3d start = sp.getPos();
        Vec3d dir = sp.getRotationVec(1.0f).normalize();
        MagicCastEffectEntity.spawn(sw, start, sp.getYaw(), stigma ? 3 : 2, MagicCastEffectEntity.COLOR_GOLD);
        sw.playSound(null, start.x, start.y, start.z, SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 2.5f, 0.55f);
        sw.playSound(null, start.x, start.y, start.z, SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.PLAYERS, 1.3f, 1.5f);

        Set<Entity> hitSet = new HashSet<>();
        Vec3d finalPos = start;
        for (int i = 1; i <= 14; i++) {
            Vec3d p = start.add(dir.multiply(i));
            if (sw.getBlockState(net.minecraft.util.math.BlockPos.ofFloored(p.x, p.y + 1.0, p.z)).isSolid()) {
                break;
            }
            finalPos = p;
            sw.spawnParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y + 1.0, p.z, 2, 0.9, 0.4, 0.9, 0.0);
            sw.spawnParticles(ParticleTypes.END_ROD, p.x, p.y + 1.0, p.z, 4, 0.4, 0.4, 0.4, 0.05);
            Box box = new Box(p.x - 2.6, p.y - 1.5, p.z - 2.6, p.x + 2.6, p.y + 3.0, p.z + 2.6);
            for (Entity e : sw.getOtherEntities(sp, box)) {
                if (e instanceof LivingEntity living && hitSet.add(living) && !GungnirProtection.hasGungnir(living)) {
                    living.hurtTime = 0;
                    living.damage(sw.getDamageSources().outOfWorld(), damage);
                }
            }
        }
        sp.teleport(sw, finalPos.x, finalPos.y, finalPos.z, sp.getYaw(), sp.getPitch());
        sp.fallDistance = 0f;
        sp.sendMessage(RainbowTextUtil.flowing(
                stigma ? "✟ 圣人全解放 · 唯闪 ✟" : "✟ 唯闪 ✟",
                RainbowTextUtil.GOD_GOLD_PALETTE, 1.4f, true, false), true);
        sp.getItemCooldownManager().set(this, stigma ? 18 : 30);
        return TypedActionResult.success(stack);
    }

    @Override
    public Text getName(ItemStack stack) {
        return RainbowTextUtil.flowing("七天七刀 · 圣人神裂火织", RainbowTextUtil.GOD_GOLD_PALETTE, 1.3f, true, false);
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(Text.literal("天草式十字凄教 / 英国清教 · 圣人神裂火织 [Salvere000]").formatted(Formatting.GOLD));
        tooltip.add(Text.literal("右键：瞬步拔刀术「唯闪」，14 格贯穿七斩 (95 真伤 / 圣人崩坏 190 真伤，耗魔 65)").formatted(Formatting.YELLOW));
        tooltip.add(Text.literal("潜行+右键：天草式三教融合破防，驱散 10 格敌人增益并造成 60 真伤 (耗魔 80)").formatted(Formatting.AQUA));
        tooltip.add(Text.literal("※ 配合 [X] 圣人崩坏释放威力翻倍！").formatted(Formatting.GRAY));
    }
}
