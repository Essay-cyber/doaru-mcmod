package com.othinus.gungnir.item;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.blade.SlashBladeCombatManager;
import com.othinus.gungnir.blade.SlashBladeItemHelper;
import com.othinus.gungnir.blade.SlashBladeWeapon;
import com.othinus.gungnir.entity.CoronzonRitualEntity;
import com.othinus.gungnir.entity.SlashEffectEntity;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Rarity;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 以诺深渊 · 第十重天 ZAX 大恶魔「科隆尊（Coronzon）」核心灵媒拔刀神剑 —— 「Magick: FLAMING_SWORD」：
 * 完整接入拔刀剑系统（漆黑绯金深渊巨鞘 + 5 连切断结合拔刀斩 + 完美见切格挡 + 深渊幻影剑 + 瞬步 + 1s SA「十质点连斩」），
 * 并 100% 保留原有：短按「以诺召唤文」、潜行短按「达嚫迦梨迦」、长按 5 秒终极大招「Magick: FLAMING_SWORD」！
 */
public class CoronzonFlamingSwordItem extends Item implements SlashBladeWeapon {

    public static final int CHARGE_TICKS = 100; // 长按 5 秒释放终极生命之树火焰剑
    private static final String CALL_INDEX_KEY = "EnochCallIdx";

    public static final int[] CORONZON_PALETTE = {0xFF4757, 0xFECA57, 0xFF6B81, 0xFFF200};
    public static final int[] ENOCH_PALETTE = {0xFECA57, 0xFF9F43, 0xEE5253, 0xF5F6FA};
    public static final int[] ICE_HAIL_PALETTE = {0x74B9FF, 0xE8F8FF, 0x00D2D3, 0xA4B0BE};

    private static final SlashBladeProfile PROFILE = new SlashBladeProfile(
            "coronzon_flaming_sword",
            0xFF3B30, // 深渊绯红火焰主刀光
            0xFFE875, // 生命之树炽金锋刃
            0x18090E, // 漆黑深渊大魔剑鞘
            0xFFAA33, // 绯金铭文护手
            2.18f,    // 大魔神剑长鞘
            1.22f,    // 厚重火焰圣剑宽度
            999.0f,   // 绝对抹杀级别
            4.65f,    // 巨型烈焰 3D 弧光半径
            22,       // 1.1 秒 SA「十质点火焰连斩」
            52,       // 2.6 秒二段极蓄
            0f,       // 大恶魔免魔力消耗
            0f,
            "十质点 · 火焰连斩",
            CORONZON_PALETTE
    );

    public CoronzonFlamingSwordItem() {
        super(new Settings().maxCount(1).rarity(Rarity.EPIC).fireproof());
    }

    @Override
    public SlashBladeProfile getBladeProfile() {
        return PROFILE;
    }

    @Override
    public boolean isObliteratingBlade() {
        return true;
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return true;
    }

    @Override
    public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!attacker.getWorld().isClient()) {
            GungnirProtection.obliterate(target, attacker);
        }
        return true;
    }

    @Override
    public UseAction getUseAction(ItemStack stack) {
        return SlashBladeItemHelper.getUseAction();
    }

    @Override
    public int getMaxUseTime(ItemStack stack) {
        return SlashBladeItemHelper.MAX_USE_TIME;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        return SlashBladeItemHelper.handleUse(world, user, hand, this);
    }

    @Override
    public void usageTick(World world, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        int used = getMaxUseTime(stack) - remainingUseTicks;
        if (world.isClient()) {
            if (used > 12 && used < CHARGE_TICKS && used % 2 == 0) {
                double r = 1.8 + (used / (double) CHARGE_TICKS) * 3.2;
                double a = used * 0.32;
                world.addParticle(ParticleTypes.FLAME,
                        user.getX() + Math.cos(a) * r,
                        user.getY() + 1.0 + (used / (double) CHARGE_TICKS) * 2.5,
                        user.getZ() + Math.sin(a) * r,
                        0, 0.08, 0);
                if (used % 4 == 0) {
                    world.addParticle(ParticleTypes.SOUL_FIRE_FLAME,
                            user.getX() - Math.cos(a) * r,
                            user.getY() + 1.5,
                            user.getZ() - Math.sin(a) * r,
                            0, 0.05, 0);
                }
            } else if (used >= CHARGE_TICKS) {
                if (user instanceof PlayerEntity p) {
                    p.getItemCooldownManager().set(this, 35);
                }
                user.clearActiveItem();
            }
        }
        SlashBladeItemHelper.handleUsageTick(world, user, stack, remainingUseTicks, this);
    }

    @Override
    public boolean onBladeChargeTick(ServerWorld sw, ServerPlayerEntity sp, ItemStack stack, int used) {
        if (used == 40 || used == 60 || used == 80) {
            int leftSec = (CHARGE_TICKS - used) / 20;
            sp.sendMessage(RainbowTextUtil.flowing("✦ Magick: FLAMING_SWORD 蓄力 (" + leftSec + "s) ✦", CORONZON_PALETTE, 1.45f, true, false), true);
        }
        if (used >= CHARGE_TICKS) {
            sp.clearActiveItem();
            sp.getItemCooldownManager().set(this, 35);
            Vec3d look = sp.getRotationVec(1.0f).normalize();
            CoronzonRitualEntity.spawnFlamingSword(sw, sp, sp.getPos(), look);
            sp.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 30, 1, false, false));
            sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_CIRCLE, SoundCategory.PLAYERS, 3.2f, 0.78f);
            SlashBladeCombatManager.addStyleScore(sp, 95f, 88, "FLAMING_SWORD", 0xFF3B30);
            SlashBladeWeapon.addProudSoul(stack, 35);
            sp.sendMessage(RainbowTextUtil.flowing("✦ Magick: FLAMING_SWORD ✦", CORONZON_PALETTE, 1.65f, true, false), true);
            return true;
        }
        return false;
    }

    @Override
    public void onStoppedUsing(ItemStack stack, World world, LivingEntity user, int remainingUseTicks) {
        SlashBladeItemHelper.handleStoppedUsing(stack, world, user, remainingUseTicks, this);
    }

    @Override
    public boolean triggerQuickArt(ServerWorld sw, ServerPlayerEntity sp, ItemStack stack, boolean sneaking) {
        if (sneaking) {
            castDakshinakalika(sw, sp, stack);
        } else {
            castEnochianCall(sw, sp, stack);
        }
        sp.getItemCooldownManager().set(this, 10);
        return true;
    }

    @Override
    public void triggerSlashArt(ServerWorld sw, ServerPlayerEntity sp, ItemStack stack, int rankIndex, boolean fullCharge) {
        // SA：十质点 · 火焰剑立体连斩（沿生命之树十质点爆发 10 道巨型绯金 3D 弧光切断结合！）
        Vec3d eye = sp.getEyePos();
        Vec3d look = sp.getRotationVec(1.0f).normalize();
        double range = fullCharge ? 38.0 : 30.0;
        int slashes = fullCharge ? 12 : 10;

        for (int i = 0; i < slashes; i++) {
            double d = 3.0 + (range - 3.0) * (i / (double) Math.max(1, slashes - 1));
            Vec3d p = eye.add(look.multiply(d));
            float roll = (i % 2 == 0 ? 1 : -1) * (18f + (i * 23) % 68);
            float rad = 4.8f + (i % 3) * 1.15f + (fullCharge ? 1.2f : 0f);
            SlashEffectEntity.spawn(sw, p, sp.getYaw() + (i % 2 == 0 ? 14f : -14f), sp.getPitch() * 0.4f, roll,
                    rad, (i % 2 == 0) ? 0xFF3B30 : 0xFFAA33, 0xFFF5CC, 12, true);
            sw.spawnParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 10, 1.0, 0.8, 1.0, 0.08);

            Box hitBox = new Box(p.x - 3.6, p.y - 3.0, p.z - 3.6, p.x + 3.6, p.y + 3.0, p.z + 3.6);
            for (Entity target : sw.getOtherEntities(sp, hitBox)) {
                if (GungnirProtection.isProtectedEntity(target)) continue;
                SlashBladeCombatManager.applyBladeDamage(sw, sp, stack, this, target, 999f, 50);
            }
        }
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_BEAM, SoundCategory.PLAYERS, 2.0f, 0.82f);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 2.2f, 0.6f);
        sp.sendMessage(RainbowTextUtil.flowing(
                fullCharge ? "✦ 极·十质点火焰连斩 ✦" : "✦ 十质点 · 火焰连斩 ✦",
                CORONZON_PALETTE, 1.55f, true, false), true);
    }

    private void castEnochianCall(ServerWorld world, ServerPlayerEntity sp, ItemStack stack) {
        NbtCompound nbt = stack.getOrCreateNbt();
        int idx = nbt.getInt(CALL_INDEX_KEY) % 4;
        nbt.putInt(CALL_INDEX_KEY, (idx + 1) % 4);

        Vec3d eye = sp.getEyePos();
        Vec3d look = sp.getRotationVec(1.0f).normalize();
        double range = 34.0;

        int slashColor = switch (idx) {
            case 0 -> 0xB8FFF9;
            case 1 -> 0xFF4757;
            case 2 -> 0x74B9FF;
            default -> 0xFFAA33;
        };
        SlashEffectEntity.spawn(world, eye.add(look.multiply(3.2)), sp.getYaw(), sp.getPitch() * 0.4f,
                (idx % 2 == 0) ? 24f : -24f, 5.2f, slashColor, 0xFFFFFF, 10, true);

        for (int step = 2; step <= range; step += 2) {
            Vec3d p = eye.add(look.multiply(step));
            if (idx == 0) {
                world.spawnParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y, p.z, 2, 0.8, 0.8, 0.8, 0.05);
                world.spawnParticles(ParticleTypes.CLOUD, p.x, p.y, p.z, 5, 0.6, 0.6, 0.6, 0.08);
            } else if (idx == 1) {
                world.spawnParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 12, 0.7, 0.7, 0.7, 0.08);
                world.spawnParticles(ParticleTypes.LARGE_SMOKE, p.x, p.y, p.z, 4, 0.5, 0.5, 0.5, 0.04);
            } else if (idx == 2) {
                world.spawnParticles(ParticleTypes.SPLASH, p.x, p.y, p.z, 14, 0.8, 0.8, 0.8, 0.12);
                world.spawnParticles(ParticleTypes.SNOWFLAKE, p.x, p.y, p.z, 6, 0.6, 0.6, 0.6, 0.05);
            } else {
                world.spawnParticles(ParticleTypes.LAVA, p.x, p.y, p.z, 8, 0.7, 0.7, 0.7, 0.08);
                world.spawnParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 10, 0.7, 0.7, 0.7, 0.1);
            }

            Box hitBox = new Box(p.x - 2.6, p.y - 2.6, p.z - 2.6, p.x + 2.6, p.y + 2.6, p.z + 2.6);
            for (Entity target : world.getOtherEntities(sp, hitBox)) {
                if (GungnirProtection.isProtectedEntity(target)) continue;
                SlashBladeCombatManager.applyBladeDamage(world, sp, stack, this, target, 999f, 42 + idx);
            }
        }

        if (idx == 1 || idx == 3) {
            Vec3d end = eye.add(look.multiply(range * 0.75));
            world.createExplosion(sp, end.x, end.y, end.z, 4.0f, World.ExplosionSourceType.NONE);
        }

        String label = switch (idx) {
            case 0 -> "✦ 第三召唤文 · IDOIGO ✦";
            case 1 -> "✦ 第六召唤文 · RZIONR ✦";
            case 2 -> "✦ 第七召唤文 · LILACZA ✦";
            default -> "✦ 第十八召唤文 · 火中之地 ✦";
        };
        SlashBladeCombatManager.addStyleScore(sp, 18f, 42 + idx, "以诺召唤文", slashColor);
        world.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_THROW, SoundCategory.PLAYERS, 2.0f, 0.85f + idx * 0.12f);
        sp.sendMessage(RainbowTextUtil.flowing(label, ENOCH_PALETTE, 1.45f, true, false), true);
    }

    private void castDakshinakalika(ServerWorld world, ServerPlayerEntity sp, ItemStack stack) {
        Vec3d origin = sp.getEyePos().add(0, 1.2, 0);
        Vec3d forward = sp.getRotationVec(1.0f).normalize();
        Vec3d right = forward.crossProduct(new Vec3d(0, 1, 0));
        if (right.lengthSquared() < 1e-4) right = new Vec3d(1, 0, 0);
        right = right.normalize();
        Vec3d up = right.crossProduct(forward).normalize();

        SlashEffectEntity.spawn(world, origin.add(forward.multiply(2.0)), sp.getYaw(), sp.getPitch() * 0.4f, 45f,
                4.8f, 0x74B9FF, 0xFFFFFF, 10, true);
        SlashEffectEntity.spawn(world, origin.add(forward.multiply(2.0)), sp.getYaw(), sp.getPitch() * 0.4f, -45f,
                4.8f, 0xE8F8FF, 0xFFFFFF, 10, false);

        world.spawnParticles(ParticleTypes.SNOWFLAKE, origin.x, origin.y, origin.z, 45, 0.8, 0.8, 0.8, 0.18);
        world.spawnParticles(ParticleTypes.EXPLOSION, origin.x, origin.y, origin.z, 2, 0.3, 0.3, 0.3, 0.02);

        for (int i = 0; i < 36; i++) {
            double rx = (world.random.nextDouble() - 0.5) * 0.42;
            double ry = (world.random.nextDouble() - 0.5) * 0.28;
            Vec3d rayDir = forward.add(right.multiply(rx)).add(up.multiply(ry)).normalize();
            for (int d = 3; d <= 42; d += 3) {
                Vec3d p = origin.add(rayDir.multiply(d));
                if (i % 3 == 0 && d % 6 == 0) {
                    world.spawnParticles(ParticleTypes.SNOWFLAKE, p.x, p.y, p.z, 1, 0, 0, 0, 0.02);
                }
                if (d % 6 == 0) {
                    Box hitBox = new Box(p.x - 1.6, p.y - 1.6, p.z - 1.6, p.x + 1.6, p.y + 1.6, p.z + 1.6);
                    for (Entity target : world.getOtherEntities(sp, hitBox)) {
                        if (GungnirProtection.isProtectedEntity(target)) continue;
                        SlashBladeCombatManager.applyBladeDamage(world, sp, stack, this, target, 999f, 47);
                    }
                }
            }
        }

        SlashBladeCombatManager.addStyleScore(sp, 22f, 47, "达嚫迦梨迦", 0x74B9FF);
        world.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.PLAYERS, 2.2f, 1.55f);
        world.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_BEAM, SoundCategory.PLAYERS, 1.8f, 1.4f);
        sp.sendMessage(RainbowTextUtil.flowing("✦ 达嚫迦梨迦 · 冰雹齐射 ✦", ICE_HAIL_PALETTE, 1.5f, true, false), true);
    }

    @Override
    public Text getName(ItemStack stack) {
        return RainbowTextUtil.flowing("科隆尊 · Magick: FLAMING_SWORD", CORONZON_PALETTE, 1.5f, true, false);
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(RainbowTextUtil.rainbow("✦ 第十重天 ZAX · 大恶魔科隆尊 ✦", 1.3f, true));
        tooltip.add(Text.literal("短按右键：以诺召唤文 | 潜行：达嚫迦梨迦 | 蓄力：十质点连斩 / 5s 火焰剑").formatted(Formatting.YELLOW));
        tooltip.add(Text.literal("[J] 幻影剑 | [Y] 瞬步突进").formatted(Formatting.RED));
        SlashBladeItemHelper.appendBladeGrowthLine(stack, tooltip);
    }
}
