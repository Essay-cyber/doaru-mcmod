package com.othinus.gungnir.item;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.magic.HalfMagicGodHelper;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.item.TooltipContext;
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
import net.minecraft.util.Hand;
import net.minecraft.util.Rarity;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 「欧雷尔斯 · 王座候补核心」（本该成为魔神的男人）：
 * - 短按右键（耗魔 85）：不可理解之北欧冲击（32 格无形空间压迫，110 点破防伤）；
 * - 潜行 + 右键（耗魔 140）：妖精化（Fairy Spell）——对非完美魔神特攻，使其持续衰弱直至彻底失去魔神体质！
 * - 长按右键 2 秒（耗魔 220）：终极奥义「北欧王座（Hliðskjálf）」——半径 36 格超大范围、420 点超高破防毁灭轰击！
 */
public class OllerusThroneCoreItem extends Item {

    public static final int THRONE_CHARGE_TICKS = 40; // 长按右键 2 秒释放终极大招「北欧王座」

    public OllerusThroneCoreItem() {
        super(new Settings().maxCount(1).fireproof().rarity(Rarity.EPIC));
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return true;
    }

    @Override
    public Text getName(ItemStack stack) {
        return RainbowTextUtil.flowing("欧雷尔斯 · 王座候补核心", AaaArmorItem.AAA_CYBER_PALETTE, 1.35f, true, false);
    }

    @Override
    public UseAction getUseAction(ItemStack stack) {
        return UseAction.BOW;
    }

    @Override
    public int getMaxUseTime(ItemStack stack) {
        return 72000;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (user.getItemCooldownManager().isCoolingDown(this)) {
            return TypedActionResult.fail(stack);
        }

        // 潜行 + 右键：直接释放「妖精化（Fairy Spell）」
        if (user.isSneaking()) {
            if (!world.isClient() && user instanceof ServerPlayerEntity sp) {
                castFairySpell(sp);
            }
            return TypedActionResult.success(stack, world.isClient());
        }

        // 若是通过魔导核心匣 [Z] 键或世界树魔导杖触发（非真正手持长按），直接释放不可理解之北欧冲击
        if (!user.getMainHandStack().isOf(this) && !user.getOffHandStack().isOf(this)) {
            if (!world.isClient() && user instanceof ServerPlayerEntity sp) {
                castInexplicableImpact(sp);
            }
            return TypedActionResult.success(stack, world.isClient());
        }

        // 手持右键：开始蓄力（短按松开=不可理解冲击；长按满 2 秒=终极大招「北欧王座」！）
        user.setCurrentHand(hand);
        return TypedActionResult.consume(stack);
    }

    @Override
    public void usageTick(World world, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        int used = this.getMaxUseTime(stack) - remainingUseTicks;
        if (world.isClient()) {
            if (used > 6 && used < THRONE_CHARGE_TICKS) {
                double r = 2.0 + (used / (double) THRONE_CHARGE_TICKS) * 3.0;
                double a = used * 0.4;
                world.addParticle(ParticleTypes.END_ROD,
                        user.getX() + Math.cos(a) * r, user.getY() + 1.2, user.getZ() + Math.sin(a) * r,
                        0, 0.12, 0);
            } else if (used >= THRONE_CHARGE_TICKS) {
                if (user instanceof PlayerEntity p) p.getItemCooldownManager().set(this, 100);
                user.clearActiveItem();
            }
        } else if (used >= THRONE_CHARGE_TICKS && user instanceof ServerPlayerEntity sp) {
            sp.clearActiveItem();
            castNordicThroneUltimate(sp);
        }
    }

    @Override
    public void onStoppedUsing(ItemStack stack, World world, LivingEntity user, int remainingUseTicks) {
        if (world.isClient() || !(user instanceof ServerPlayerEntity sp)) return;
        if (sp.getItemCooldownManager().isCoolingDown(this)) return;
        int used = this.getMaxUseTime(stack) - remainingUseTicks;
        if (used < THRONE_CHARGE_TICKS) {
            castInexplicableImpact(sp);
        }
    }

    /**
     * 终极奥义：北欧王座（Hliðskjálf）——半径 36 格超大范围、420 点超高破防毁灭攻击！
     * 可通过魔导核心匣 [N] 键直接释放（无需手持核心），也可手持长按右键 2 秒释放。
     */
    public void castNordicThroneUltimate(ServerPlayerEntity sp) {
        if (!PlayerMagicData.consumeMana(sp, 220f)) return;
        ServerWorld sw = sp.getServerWorld();
        HitResult hit = sp.raycast(40.0, 0.0f, false);
        Vec3d center = hit.getPos();

        // 仅在被命中落点释放双重叠加 Tier 4 超巨型魔法阵 + 冲天光柱（不在玩家身上释放）
        MagicCastEffectEntity.spawn(sw, center, sp.getYaw(), 4, MagicCastEffectEntity.COLOR_COSMIC);
        MagicCastEffectEntity.spawn(sw, center.add(0, 1.8, 0), sp.getYaw() + 45.0f, 4, MagicCastEffectEntity.COLOR_FROST);

        sw.playSound(null, center.x, center.y, center.z, ModSounds.PHASE_DESTROY, SoundCategory.PLAYERS, 4.0f, 1.0f);
        sw.playSound(null, center.x, center.y, center.z, ModSounds.MAGIC_BEAM, SoundCategory.PLAYERS, 3.8f, 0.85f);
        sw.playSound(null, center.x, center.y, center.z, SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 4.0f, 0.5f);

        // 半径 36 格超大范围、420 点超高穿透伤害（无视常规护甲与半步魔神减伤，但对完美魔神无效）
        double radius = 36.0;
        double rSq = radius * radius;
        Box blastBox = new Box(center.x - radius, center.y - radius, center.z - radius,
                center.x + radius, center.y + radius, center.z + radius);
        for (Entity e : sw.getOtherEntities(sp, blastBox)) {
            if (e.squaredDistanceTo(center) > rSq) continue;
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                living.hurtTime = 0;
                living.timeUntilRegen = 0;
                try {
                    HalfMagicGodHelper.beginAaaPiercingDamage();
                    living.damage(sw.getDamageSources().playerAttack(sp), 420.0f);
                } finally {
                    HalfMagicGodHelper.endAaaPiercingDamage();
                }
                living.takeKnockback(3.0, center.x - living.getX(), center.z - living.getZ());
            }
        }

        // 中心半径 14 格轰出震撼王座巨坑（保留基岩）
        BlockPos bp = BlockPos.ofFloored(center);
        int crater = 14;
        BlockPos.Mutable mut = new BlockPos.Mutable();
        for (int dx = -crater; dx <= crater; dx++) {
            for (int dy = -crater; dy <= crater; dy++) {
                int y = bp.getY() + dy;
                if (y <= sw.getBottomY() + 1 || y >= sw.getTopY()) continue;
                for (int dz = -crater; dz <= crater; dz++) {
                    if (dx * dx + dy * dy + dz * dz > crater * crater - sw.random.nextInt(24)) continue;
                    mut.set(bp.getX() + dx, y, bp.getZ() + dz);
                    BlockState st = sw.getBlockState(mut);
                    if (!st.isAir() && !st.isOf(Blocks.BEDROCK)) {
                        sw.setBlockState(mut, Blocks.AIR.getDefaultState(), 2);
                    }
                }
            }
        }

        sw.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y + 2.0, center.z, 12, 8.0, 5.0, 8.0, 0.0);
        sw.spawnParticles(ParticleTypes.END_ROD, center.x, center.y + 2.0, center.z, 220, 14.0, 8.0, 14.0, 0.35);
        sp.sendMessage(RainbowTextUtil.flowing("✦ 欧雷尔斯 · 终极奥义「北欧王座 (Hliðskjálf)」降临！ ✦",
                AaaArmorItem.AAA_CYBER_PALETTE, 1.5f, true, false), true);
        sp.getItemCooldownManager().set(this, 240);
    }

    /**
     * 潜行 + 右键：妖精化（Fairy Spell）——对非完美魔神特攻，使其持续衰弱直至失去魔神体质！
     */
    public void castFairySpell(ServerPlayerEntity sp) {
        if (!PlayerMagicData.consumeMana(sp, 140f)) return;
        ServerWorld sw = sp.getServerWorld();
        MagicCastEffectEntity.spawn(sw, sp.getPos(), sp.getYaw(), 4, MagicCastEffectEntity.COLOR_FROST);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_CIRCLE, SoundCategory.PLAYERS, 3.0f, 1.15f);
        sw.spawnParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.2, sp.getZ(), 140, 8.0, 3.5, 8.0, 0.2);

        int halfGodHits = 0;
        Box box = sp.getBoundingBox().expand(18.0);
        for (Entity e : sw.getOtherEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                living.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 220, 3));
                living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 220, 2));
                living.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 220, 0));
                living.hurtTime = 0;
                try {
                    HalfMagicGodHelper.beginAaaPiercingDamage();
                    living.damage(sw.getDamageSources().playerAttack(sp), 85.0f);
                } finally {
                    HalfMagicGodHelper.endAaaPiercingDamage();
                }
                if (living instanceof ServerPlayerEntity targetPlayer
                        && HalfMagicGodHelper.applyFairySpellToHalfGod(targetPlayer)) {
                    halfGodHits++;
                }
            }
        }
        String msg = halfGodHits > 0
                ? "✦ 妖精化特攻命中！已侵蚀 " + halfGodHits + " 位非完美魔神使其持续衰弱！ ✦"
                : "✦ 北欧禁术 · 妖精化 (Fairy Spell) 展开！ ✦";
        sp.sendMessage(RainbowTextUtil.flowing(msg, AaaArmorItem.AAA_CYBER_PALETTE, 1.4f, true, false), true);
        sp.getItemCooldownManager().set(this, 80);
    }

    /**
     * 短按右键：不可理解之北欧冲击
     */
    public void castInexplicableImpact(ServerPlayerEntity sp) {
        if (!PlayerMagicData.consumeMana(sp, 85f)) return;
        ServerWorld sw = sp.getServerWorld();
        MagicCastEffectEntity.spawn(sw, sp.getPos(), sp.getYaw(), 3, MagicCastEffectEntity.COLOR_FROST);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_BEAM, SoundCategory.PLAYERS, 2.6f, 1.1f);

        Vec3d eye = sp.getEyePos();
        Vec3d look = sp.getRotationVec(1.0f).normalize();
        for (double d = 2.0; d <= 32.0; d += 1.6) {
            Vec3d p = eye.add(look.multiply(d));
            sw.spawnParticles(ParticleTypes.SONIC_BOOM, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            sw.spawnParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 8, 1.0, 1.0, 1.0, 0.12);
            Box box = new Box(p.x - 2.8, p.y - 2.5, p.z - 2.8, p.x + 2.8, p.y + 2.5, p.z + 2.8);
            for (Entity e : sw.getOtherEntities(sp, box)) {
                if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                    living.hurtTime = 0;
                    try {
                        HalfMagicGodHelper.beginAaaPiercingDamage();
                        living.damage(sw.getDamageSources().playerAttack(sp), 110.0f);
                    } finally {
                        HalfMagicGodHelper.endAaaPiercingDamage();
                    }
                    living.takeKnockback(2.2, sp.getX() - living.getX(), sp.getZ() - living.getZ());
                }
            }
        }
        sp.sendMessage(RainbowTextUtil.flowing("✦ 欧雷尔斯 · 不可理解之北欧冲击 ✦",
                AaaArmorItem.AAA_CYBER_PALETTE, 1.4f, true, false), true);
        sp.getItemCooldownManager().set(this, 40);
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(RainbowTextUtil.shimmer("「本该成为魔神的男人 — 欧雷尔斯的王座候补之力」", AaaArmorItem.AAA_CYBER_PALETTE, 1.0f, false));
        tooltip.add(Text.literal("§b【短按右键·耗魔85】§f不可理解之北欧冲击：32格无形空间压迫，110点破防伤害"));
        tooltip.add(Text.literal("§d【潜行+右键·耗魔140】§f妖精化 (Fairy Spell)：对非完美魔神特攻，使其持续衰弱直至彻底失去魔神体质！"));
        tooltip.add(Text.literal("§6【终极大招 [N] 键 / 长按右键2秒 · 耗魔220】§f「北欧王座」：半径36格、420点超高破防毁灭轰击！"));
        tooltip.add(Text.literal("§7※ 装入「魔导核心匣」后无需手持，直接按 [Z]/[Shift+Z]/[N] 释放全套技能"));
    }
}
