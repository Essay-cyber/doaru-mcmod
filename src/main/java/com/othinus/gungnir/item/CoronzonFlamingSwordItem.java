package com.othinus.gungnir.item;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.CoronzonRitualEntity;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.NbtUtil;
import com.othinus.gungnir.util.RainbowTextUtil;
import net.minecraft.item.tooltip.TooltipType;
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
import net.minecraft.util.ActionResult;
import net.minecraft.item.consume.UseAction;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 以诺深渊 · 第十重天 ZAX 大恶魔「科隆尊（Coronzon）」核心灵媒武装 —— 「大恶魔科隆尊 · 火焰剑之印」：
 * （生存模式不可获得，持有即享深渊大恶魔不灭防护、免疫指令与虚空及黄金之翼飞行）
 * - 左键：火焰剑「切断结合」无穷大抹杀（可击杀创造玩家，对完美魔神无效）；
 * - 短按右键（非潜行）：「以诺召唤文」四元素纯质轮换轰击（第三 IDOIGO 风 / 第六 RZIONR 火 / 第七 LILACZA 水 / 第十八 地火）；
 * - 潜行 + 短按右键：「达嚫迦梨迦 (Dakshinakalika)」—— 头顶凝聚冰球炸裂，向前方扇形齐射 36 枚超音速穿甲冰渣弹幕；
 * - 长按右键 5 秒（100 ticks）：「Magick: FLAMING_SWORD」—— 展开巨大竖直卡巴拉生命之树（十质点），炽金绯红闪电沿火焰剑之路曲折狂泻，释放贯通天地的火焰圣剑光柱并引爆数值 333 扩散大爆炸！
 */
public class CoronzonFlamingSwordItem extends Item {

    public static final int CHARGE_TICKS = 100; // 长按 5 秒
    private static final String CALL_INDEX_KEY = "EnochCallIdx";

    public static final int[] CORONZON_PALETTE = {0xFF4757, 0xFECA57, 0xFF6B81, 0xFFF200};
    public static final int[] ENOCH_PALETTE = {0xFECA57, 0xFF9F43, 0xEE5253, 0xF5F6FA};
    public static final int[] ICE_HAIL_PALETTE = {0x74B9FF, 0xE8F8FF, 0x00D2D3, 0xA4B0BE};

    public CoronzonFlamingSwordItem() {
        super(com.othinus.gungnir.GungnirMod.baseItemSettings().maxCount(1).rarity(Rarity.EPIC).fireproof());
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
        return UseAction.BOW;
    }

    @Override
    public int getMaxUseTime(ItemStack stack, LivingEntity user) {
        return 72000;
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (user.getItemCooldownManager().isCoolingDown(this.getDefaultStack())) {
            return ActionResult.FAIL;
        }
        user.setCurrentHand(hand);
        return ActionResult.CONSUME;
    }

    @Override
    public void usageTick(World world, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        int used = getMaxUseTime(stack, user) - remainingUseTicks;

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
                    p.getItemCooldownManager().set(this.getDefaultStack(), 35);
                }
                user.clearActiveItem();
            }
            return;
        }

        if (!(user instanceof ServerPlayerEntity sp)) return;

        if (used == 20 || used == 40 || used == 60 || used == 80) {
            int leftSec = (CHARGE_TICKS - used) / 20;
            sp.sendMessage(RainbowTextUtil.flowing("✦ Magick: FLAMING_SWORD 蓄力 (" + leftSec + "s) ✦", CORONZON_PALETTE, 1.45f, true, false), true);
        }

        if (used >= CHARGE_TICKS) {
            sp.clearActiveItem();
            sp.getItemCooldownManager().set(this.getDefaultStack(), 35);
            ServerWorld sw = sp.getServerWorld();
            Vec3d look = sp.getRotationVec(1.0f).normalize();
            CoronzonRitualEntity.spawnFlamingSword(sw, sp, sp.getPos(), look);
            // 原著彩蛋：火焰剑超高出力时的轻微肉体反冲（1.5 秒迟缓，不影响无敌）
            sp.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 30, 1, false, false));
            sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_CIRCLE, SoundCategory.PLAYERS, 3.2f, 0.78f);
            sp.sendMessage(RainbowTextUtil.flowing("✦ Magick: FLAMING_SWORD ✦", CORONZON_PALETTE, 1.65f, true, false), true);
        }
    }

    @Override
    public boolean onStoppedUsing(ItemStack stack, World world, LivingEntity user, int remainingUseTicks) {
        if (world.isClient() || !(user instanceof ServerPlayerEntity sp)) return false;
        if (sp.getItemCooldownManager().isCoolingDown(this.getDefaultStack())) return false;

        int used = getMaxUseTime(stack, user) - remainingUseTicks;
        if (used <= 15) {
            ServerWorld sw = sp.getServerWorld();
            if (sp.isSneaking()) {
                castDakshinakalika(sw, sp);
            } else {
                castEnochianCall(sw, sp, stack);
            }
            sp.getItemCooldownManager().set(this.getDefaultStack(), 10);
        }
    
        return true;
    }

    /**
     * 以诺召唤文四元素轮换轰击：
     * 0: 第三召唤文 IDOIGO（风中之风）
     * 1: 第六召唤文 RZIONR（火中之火）
     * 2: 第七召唤文 LILACZA（风中之水）
     * 3: 第十八召唤文（火中之地）
     */
    private void castEnochianCall(ServerWorld world, ServerPlayerEntity sp, ItemStack stack) {
        int idx = NbtUtil.getInt(stack, CALL_INDEX_KEY) % 4;
        NbtUtil.putInt(stack, CALL_INDEX_KEY, (idx + 1) % 4);

        Vec3d eye = sp.getEyePos();
        Vec3d look = sp.getRotationVec(1.0f).normalize();
        double range = 34.0;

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
                GungnirProtection.obliterate(target, sp);
            }
        }

        // 第六/第十八召唤文在末端附加小型元素爆破
        if (idx == 1 || idx == 3) {
            Vec3d end = eye.add(look.multiply(range * 0.75));
            world.createExplosion(sp, end.x, end.y, end.z, 4.0f, World.ExplosionSourceType.NONE);
        }

        String label = switch (idx) {
            case 0 -> "✦ 第三召唤文 · IDOIGO（风中之风） ✦";
            case 1 -> "✦ 第六召唤文 · RZIONR（火中之火） ✦";
            case 2 -> "✦ 第七召唤文 · LILACZA（风中之水） ✦";
            default -> "✦ 第十八召唤文 · 火中之地 ✦";
        };
        world.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_THROW, SoundCategory.PLAYERS, 2.0f, 0.85f + idx * 0.12f);
        sp.sendMessage(RainbowTextUtil.flowing(label, ENOCH_PALETTE, 1.45f, true, false), true);
    }

    /**
     * 创约 Magick：「达嚫迦梨迦 (Dakshinakalika)」—— 空中冰球炸裂，扇形齐射 36 枚超音速穿甲冰渣弹幕。
     */
    private void castDakshinakalika(ServerWorld world, ServerPlayerEntity sp) {
        Vec3d origin = sp.getEyePos().add(0, 1.2, 0);
        Vec3d forward = sp.getRotationVec(1.0f).normalize();
        Vec3d right = forward.crossProduct(new Vec3d(0, 1, 0));
        if (right.lengthSquared() < 1e-4) right = new Vec3d(1, 0, 0);
        right = right.normalize();
        Vec3d up = right.crossProduct(forward).normalize();

        // 头顶冰球爆裂粒子
        world.spawnParticles(ParticleTypes.SNOWFLAKE, origin.x, origin.y, origin.z, 45, 0.8, 0.8, 0.8, 0.18);
        world.spawnParticles(ParticleTypes.EXPLOSION, origin.x, origin.y, origin.z, 2, 0.3, 0.3, 0.3, 0.02);

        // 36 道超音速穿甲冰渣射线（扇形覆盖前方 42 格）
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
                        GungnirProtection.obliterate(target, sp);
                    }
                }
            }
        }

        world.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.PLAYERS, 2.2f, 1.55f);
        world.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_BEAM, SoundCategory.PLAYERS, 1.8f, 1.4f);
        sp.sendMessage(RainbowTextUtil.flowing("✦ 达嚫迦梨迦 · 超音速冰雹齐射 ✦", ICE_HAIL_PALETTE, 1.5f, true, false), true);
    }

    @Override
    public Text getName(ItemStack stack) {
        return RainbowTextUtil.flowing("科隆尊 · Magick: FLAMING_SWORD", CORONZON_PALETTE, 1.5f, true, false);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(RainbowTextUtil.rainbow("✦ 第十重天 ZAX · 大恶魔科隆尊 ✦", 1.3f, true));
        tooltip.add(Text.literal("短按右键：以诺召唤文 | 潜行+右键：达嚫迦梨迦").formatted(Formatting.YELLOW));
        tooltip.add(Text.literal("长按右键 5 秒：Magick: FLAMING_SWORD").formatted(Formatting.RED));
    }
}
