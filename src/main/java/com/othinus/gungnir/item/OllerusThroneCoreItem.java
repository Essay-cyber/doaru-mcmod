package com.othinus.gungnir.item;
import net.minecraft.world.InteractionResult;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.magic.HalfMagicGodHelper;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import org.jetbrains.annotations.Nullable;

import java.util.List;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * 「欧雷尔斯 · 王座候补核心」（本该成为魔神的男人）：
 * - 短按右键（耗魔 85）：不可理解之北欧冲击（32 格无形空间压迫，110 点破防伤）；
 * - 潜行 + 右键（耗魔 140）：妖精化（Fairy Spell）——对非完美魔神特攻，使其持续衰弱直至彻底失去魔神体质！
 * - 长按右键 2 秒（耗魔 220）：终极奥义「北欧王座（Hliðskjálf）」——半径 36 格超大范围、420 点超高破防毁灭轰击！
 */
public class OllerusThroneCoreItem extends Item {

    public static final int THRONE_CHARGE_TICKS = 40; // 长按右键 2 秒释放终极大招「北欧王座」

    public OllerusThroneCoreItem() {
        super(com.othinus.gungnir.GungnirMod.baseItemProperties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public Component getName(ItemStack stack) {
        return RainbowTextUtil.flowing("欧雷尔斯 · 王座候补核心", AaaArmorItem.AAA_CYBER_PALETTE, 1.35f, true, false);
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.BOW;
    }

    @Override
    public int getUseDuration(ItemStack stack, net.minecraft.world.entity.LivingEntity entity) {
        return 72000;
    }

    @Override
    public InteractionResult use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (user.getCooldowns().isOnCooldown(new ItemStack(this))) {
            return InteractionResult.FAIL;
        }

        // 潜行 + 右键：直接释放「妖精化（Fairy Spell）」
        if (user.isShiftKeyDown()) {
            if (!world.isClientSide() && user instanceof ServerPlayer sp) {
                castFairySpell(sp);
            }
            return InteractionResult.SUCCESS;
        }

        // 若是通过魔导核心匣 [Z] 键或世界树魔导杖触发（非真正手持长按），直接释放不可理解之北欧冲击
        if (!user.getMainHandItem().is(this) && !user.getOffhandItem().is(this)) {
            if (!world.isClientSide() && user instanceof ServerPlayer sp) {
                castInexplicableImpact(sp);
            }
            return InteractionResult.SUCCESS;
        }

        // 手持右键：开始蓄力（短按松开=不可理解冲击；长按满 2 秒=终极大招「北欧王座」！）
        user.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public void onUseTick(Level world, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        int used = this.getUseDuration(stack, user) - remainingUseTicks;
        if (world.isClientSide()) {
            if (used > 6 && used < THRONE_CHARGE_TICKS) {
                double r = 2.0 + (used / (double) THRONE_CHARGE_TICKS) * 3.0;
                double a = used * 0.4;
                world.addParticle(ParticleTypes.END_ROD,
                        user.getX() + Math.cos(a) * r, user.getY() + 1.2, user.getZ() + Math.sin(a) * r,
                        0, 0.12, 0);
            } else if (used >= THRONE_CHARGE_TICKS) {
                if (user instanceof Player p) p.getCooldowns().addCooldown(new ItemStack(this), 100);
                user.stopUsingItem();
            }
        } else if (used >= THRONE_CHARGE_TICKS && user instanceof ServerPlayer sp) {
            sp.stopUsingItem();
            castNordicThroneUltimate(sp);
        }
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level world, LivingEntity user, int remainingUseTicks) {
        if (world.isClientSide() || !(user instanceof ServerPlayer sp)) return false;
        if (sp.getCooldowns().isOnCooldown(new ItemStack(this))) return false;
        int used = this.getUseDuration(stack, user) - remainingUseTicks;
        if (used < THRONE_CHARGE_TICKS) {
            castInexplicableImpact(sp);
        }
        return true;
    }

    /**
     * 终极奥义：北欧王座（Hliðskjálf）——半径 36 格超大范围、420 点超高破防毁灭攻击！
     * 可通过魔导核心匣 [N] 键直接释放（无需手持核心），也可手持长按右键 2 秒释放。
     */
    public void castNordicThroneUltimate(ServerPlayer sp) {
        if (!PlayerMagicData.consumeMana(sp, 220f)) return;
        ServerLevel sw = sp.serverLevel();
        HitResult hit = sp.pick(40.0, 0.0f, false);
        Vec3 center = hit.getLocation();

        // 仅在被命中落点释放双重叠加 Tier 4 超巨型魔法阵 + 冲天光柱（不在玩家身上释放）
        MagicCastEffectEntity.spawn(sw, center, sp.getYRot(), 4, MagicCastEffectEntity.COLOR_COSMIC);
        MagicCastEffectEntity.spawn(sw, center.add(0, 1.8, 0), sp.getYRot() + 45.0f, 4, MagicCastEffectEntity.COLOR_FROST);

        sw.playSound(null, center.x, center.y, center.z, ModSounds.PHASE_DESTROY, SoundSource.PLAYERS, 4.0f, 1.0f);
        sw.playSound(null, center.x, center.y, center.z, ModSounds.MAGIC_BEAM, SoundSource.PLAYERS, 3.8f, 0.85f);
        sw.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 4.0f, 0.5f);

        // 半径 36 格超大范围、420 点超高穿透伤害（无视常规护甲与半步魔神减伤，但对完美魔神无效）
        double radius = 36.0;
        double rSq = radius * radius;
        AABB blastBox = new AABB(center.x - radius, center.y - radius, center.z - radius,
                center.x + radius, center.y + radius, center.z + radius);
        for (Entity e : sw.getEntities(sp, blastBox)) {
            if (e.distanceToSqr(center) > rSq) continue;
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                living.hurtTime = 0;
                living.invulnerableTime = 0;
                try {
                    HalfMagicGodHelper.beginAaaPiercingDamage();
                    living.hurtServer(sw, sw.damageSources().playerAttack(sp), 420.0f);
                } finally {
                    HalfMagicGodHelper.endAaaPiercingDamage();
                }
                living.knockback(3.0, center.x - living.getX(), center.z - living.getZ());
            }
        }

        // 中心半径 14 格轰出震撼王座巨坑（保留基岩）
        BlockPos bp = BlockPos.containing(center);
        int crater = 14;
        BlockPos.MutableBlockPos mut = new BlockPos.MutableBlockPos();
        for (int dx = -crater; dx <= crater; dx++) {
            for (int dy = -crater; dy <= crater; dy++) {
                int y = bp.getY() + dy;
                if (y <= sw.getMinY() + 1 || y >= sw.getMaxY()) continue;
                for (int dz = -crater; dz <= crater; dz++) {
                    if (dx * dx + dy * dy + dz * dz > crater * crater - sw.random.nextInt(24)) continue;
                    mut.set(bp.getX() + dx, y, bp.getZ() + dz);
                    BlockState st = sw.getBlockState(mut);
                    if (!st.isAir() && !st.is(Blocks.BEDROCK)) {
                        sw.setBlock(mut, Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }

        sw.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y + 2.0, center.z, 12, 8.0, 5.0, 8.0, 0.0);
        sw.sendParticles(ParticleTypes.END_ROD, center.x, center.y + 2.0, center.z, 220, 14.0, 8.0, 14.0, 0.35);
        sp.displayClientMessage(RainbowTextUtil.flowing("✦ 欧雷尔斯 · 终极奥义「北欧王座 (Hliðskjálf)」降临！ ✦",
                AaaArmorItem.AAA_CYBER_PALETTE, 1.5f, true, false), true);
        sp.getCooldowns().addCooldown(new ItemStack(this), 240);
    }

    /**
     * 潜行 + 右键：妖精化（Fairy Spell）——对非完美魔神特攻，使其持续衰弱直至失去魔神体质！
     */
    public void castFairySpell(ServerPlayer sp) {
        if (!PlayerMagicData.consumeMana(sp, 140f)) return;
        ServerLevel sw = sp.serverLevel();
        MagicCastEffectEntity.spawn(sw, sp.position(), sp.getYRot(), 4, MagicCastEffectEntity.COLOR_FROST);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_CIRCLE, SoundSource.PLAYERS, 3.0f, 1.15f);
        sw.sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.2, sp.getZ(), 140, 8.0, 3.5, 8.0, 0.2);

        int halfGodHits = 0;
        AABB box = sp.getBoundingBox().inflate(18.0);
        for (Entity e : sw.getEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 220, 3));
                living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 220, 2));
                living.addEffect(new MobEffectInstance(MobEffects.GLOWING, 220, 0));
                living.hurtTime = 0;
                living.invulnerableTime = 0;
                try {
                    HalfMagicGodHelper.beginAaaPiercingDamage();
                    living.hurtServer(sw, sw.damageSources().playerAttack(sp), 85.0f);
                } finally {
                    HalfMagicGodHelper.endAaaPiercingDamage();
                }
                if (living instanceof ServerPlayer targetPlayer
                        && HalfMagicGodHelper.applyFairySpellToHalfGod(targetPlayer)) {
                    halfGodHits++;
                }
            }
        }
        String msg = halfGodHits > 0
                ? "✦ 妖精化特攻命中！已侵蚀 " + halfGodHits + " 位非完美魔神使其持续衰弱！ ✦"
                : "✦ 北欧禁术 · 妖精化 (Fairy Spell) 展开！ ✦";
        sp.displayClientMessage(RainbowTextUtil.flowing(msg, AaaArmorItem.AAA_CYBER_PALETTE, 1.4f, true, false), true);
        sp.getCooldowns().addCooldown(new ItemStack(this), 80);
    }

    /**
     * 短按右键：不可理解之北欧冲击
     */
    public void castInexplicableImpact(ServerPlayer sp) {
        if (!PlayerMagicData.consumeMana(sp, 85f)) return;
        ServerLevel sw = sp.serverLevel();
        MagicCastEffectEntity.spawn(sw, sp.position(), sp.getYRot(), 3, MagicCastEffectEntity.COLOR_FROST);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_BEAM, SoundSource.PLAYERS, 2.6f, 1.1f);

        Vec3 eye = sp.getEyePosition();
        Vec3 look = sp.getViewVector(1.0f).normalize();
        for (double d = 2.0; d <= 32.0; d += 1.6) {
            Vec3 p = eye.add(look.scale(d));
            sw.sendParticles(ParticleTypes.SONIC_BOOM, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            sw.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 8, 1.0, 1.0, 1.0, 0.12);
            AABB box = new AABB(p.x - 2.8, p.y - 2.5, p.z - 2.8, p.x + 2.8, p.y + 2.5, p.z + 2.8);
            for (Entity e : sw.getEntities(sp, box)) {
                if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                    living.hurtTime = 0;
                    living.invulnerableTime = 0;
                    try {
                        HalfMagicGodHelper.beginAaaPiercingDamage();
                        living.hurtServer(sw, sw.damageSources().playerAttack(sp), 110.0f);
                    } finally {
                        HalfMagicGodHelper.endAaaPiercingDamage();
                    }
                    living.knockback(2.2, sp.getX() - living.getX(), sp.getZ() - living.getZ());
                }
            }
        }
        sp.displayClientMessage(RainbowTextUtil.flowing("✦ 欧雷尔斯 · 不可理解之北欧冲击 ✦",
                AaaArmorItem.AAA_CYBER_PALETTE, 1.4f, true, false), true);
        sp.getCooldowns().addCooldown(new ItemStack(this), 40);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext world, List<Component> tooltip, TooltipFlag context) {
        tooltip.add(RainbowTextUtil.shimmer("「本该成为魔神的男人 — 欧雷尔斯」", AaaArmorItem.AAA_CYBER_PALETTE, 1.0f, false));
        tooltip.add(Component.literal("短按 / [Z]：北欧冲击 | 潜行：妖精化").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("[N] / 长按右键：北欧王座").withStyle(ChatFormatting.GOLD));
    }
}
