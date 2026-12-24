package com.othinus.gungnir.item;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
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

import java.util.List;

/**
 * 黄金黎明 · 马瑟斯派 · 狄翁·弗琼（Dion Fortune）—— 「不可预测黑盒子 (Black Box)」：
 * 连施法者本人都无法预测会出现何种现象的混沌魔导黑箱！
 * 右键 / [Z]：随机爆发 6 种强力超常现象之一（重力坍缩 / 雷霆风暴 / 空间乱流瞬移 / 黄金满血庇护 / 极寒冻结 / 超强反重力冲击波）。
 */
public class FortuneBlackBoxItem extends Item {

    public FortuneBlackBoxItem() {
        super(com.othinus.gungnir.GungnirMod.baseItemSettings().maxCount(1).rarity(Rarity.RARE));
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient()) return ActionResult.SUCCESS;
        castBlackBox((ServerPlayerEntity) user);
        return ActionResult.SUCCESS;
    }

    public void castBlackBox(ServerPlayerEntity sp) {
        if (sp.getItemCooldownManager().isCoolingDown(this.getDefaultStack())) return;
        if (!PlayerMagicData.consumeMana(sp, 65f)) return;

        ServerWorld sw = sp.getServerWorld();
        PlayerMagicData.unlockGoldenTier(sp, 2);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_GD_BLACKBOX);

        int roll = sw.random.nextInt(6);
        Box area = sp.getBoundingBox().expand(14.0);
        List<Entity> targets = sw.getOtherEntities(sp, area);

        switch (roll) {
            case 0 -> {
                // 1. 重力坍缩：把周围敌人拉向落点并重砸
                MagicCastEffectEntity.spawn(sw, sp.getPos(), sp.getYaw(), 2, MagicCastEffectEntity.COLOR_COSMIC);
                for (Entity e : targets) {
                    if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                        Vec3d pull = sp.getPos().subtract(living.getPos()).normalize().multiply(1.4);
                        living.addVelocity(pull.x, -0.8, pull.z);
                        living.damage(sw, sw.getDamageSources().magic(), 58.0f);
                    }
                }
                sp.sendMessage(RainbowTextUtil.flowing("✡ 黑箱 · 重力坍缩 ✡",
                        RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.3f, true, false), true);
            }
            case 1 -> {
                // 2. 漫天雷爆：对范围内所有敌人劈落神雷
                MagicCastEffectEntity.spawn(sw, sp.getPos(), sp.getYaw(), 2, MagicCastEffectEntity.COLOR_THUNDER);
                for (Entity e : targets) {
                    if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                        LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(sw, net.minecraft.entity.SpawnReason.TRIGGERED);
                        if (bolt != null) {
                            bolt.refreshPositionAfterTeleport(living.getX(), living.getY(), living.getZ());
                            bolt.setCosmetic(true);
                            sw.spawnEntity(bolt);
                        }
                        living.damage(sw, sw.getDamageSources().lightningBolt(), 66.0f);
                    }
                }
                sp.sendMessage(RainbowTextUtil.flowing("✡ 黑箱 · 混沌雷狱 ✡",
                        RainbowTextUtil.GOD_GOLD_PALETTE, 1.3f, true, false), true);
            }
            case 2 -> {
                // 3. 空间乱流：把敌群全部随机弹飞抛射至半空并混乱
                MagicCastEffectEntity.spawn(sw, sp.getPos(), sp.getYaw(), 2, MagicCastEffectEntity.COLOR_COSMIC);
                for (Entity e : targets) {
                    if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                        living.addVelocity((sw.random.nextDouble() - 0.5) * 3.0, 1.6, (sw.random.nextDouble() - 0.5) * 3.0);
                        living.addStatusEffect(new StatusEffectInstance(StatusEffects.LEVITATION, 50, 2));
                        living.damage(sw, sw.getDamageSources().magic(), 45.0f);
                    }
                }
                sp.sendMessage(RainbowTextUtil.flowing("✡ 黑箱 · 反重力混乱 ✡",
                        RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.3f, true, false), true);
            }
            case 3 -> {
                // 4. 黄金奇迹庇护：回满血 + 强护盾 + 加速
                MagicCastEffectEntity.spawn(sw, sp.getPos(), sp.getYaw(), 2, MagicCastEffectEntity.COLOR_GOLD);
                sp.clearStatusEffects();
                sp.setHealth(sp.getMaxHealth());
                sp.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 200, 3));
                sp.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 160, 2));
                sp.sendMessage(RainbowTextUtil.flowing("✡ 黑箱 · 黄金奇迹 ✡",
                        RainbowTextUtil.GOD_GOLD_PALETTE, 1.3f, true, false), true);
            }
            case 4 -> {
                // 5. 极寒绝对零度：冰封范围内所有敌人
                MagicCastEffectEntity.spawn(sw, sp.getPos(), sp.getYaw(), 2, MagicCastEffectEntity.COLOR_FROST);
                for (Entity e : targets) {
                    if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                        living.setFrozenTicks(240);
                        living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 140, 4));
                        living.damage(sw, sw.getDamageSources().freeze(), 56.0f);
                    }
                }
                sp.sendMessage(RainbowTextUtil.flowing("✡ 黑箱 · 极寒冰狱 ✡",
                        RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.3f, true, false), true);
            }
            default -> {
                // 6. 烈焰爆冲：猛烈震飞所有敌人并剧烈灼烧
                MagicCastEffectEntity.spawn(sw, sp.getPos(), sp.getYaw(), 2, MagicCastEffectEntity.COLOR_FIRE);
                sw.spawnParticles(ParticleTypes.FLAME, sp.getX(), sp.getY() + 1.0, sp.getZ(), 100, 4.5, 2.0, 4.5, 0.15);
                for (Entity e : targets) {
                    if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                        Vec3d push = living.getPos().subtract(sp.getPos()).normalize().multiply(2.4);
                        living.addVelocity(push.x, 0.8, push.z);
                        living.setOnFireFor(10);
                        living.damage(sw, sw.getDamageSources().inFire(), 62.0f);
                    }
                }
                sp.sendMessage(RainbowTextUtil.flowing("✡ 黑箱 · 绯红爆炎 ✡",
                        RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.3f, true, false), true);
            }
        }
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_CIRCLE, SoundCategory.PLAYERS, 1.8f, 0.85f + roll * 0.08f);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.BLOCK_ENDER_CHEST_OPEN, SoundCategory.PLAYERS, 1.2f, 1.2f);
        sp.getItemCooldownManager().set(this.getDefaultStack(), 36);
    }

    @Override
    public Text getName(ItemStack stack) {
        return RainbowTextUtil.flowing("狄翁·弗琼 · 不可预测黑盒子", RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.25f, true, false);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.literal("黄金黎明 · 马瑟斯派 · 狄翁·弗琼混沌灵装").formatted(Formatting.LIGHT_PURPLE));
        tooltip.add(Text.literal("右键 / [Z]：开启黑箱，随机爆发 6 种不可预测的强力超常现象 (耗魔 65)").formatted(Formatting.GOLD));
        tooltip.add(Text.literal("※ 可装入「魔导核心匣」[K] | 晋升马瑟斯双顶点必备媒介").formatted(Formatting.GRAY));
    }
}
