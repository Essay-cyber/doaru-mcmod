package com.othinus.gungnir.item;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.AaaBeamEntity;
import com.othinus.gungnir.entity.AaaDrillEntity;
import com.othinus.gungnir.entity.AaaMissileEntity;
import com.othinus.gungnir.entity.BethlehemStarEntity;
import com.othinus.gungnir.entity.BigBangBombEntity;
import com.othinus.gungnir.entity.CoronzonRitualEntity;
import com.othinus.gungnir.entity.DragonStrikeEntity;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.entity.MathersRitualEntity;
import com.othinus.gungnir.entity.NephthysRitualEntity;
import com.othinus.gungnir.entity.NephthysWaterBladeEntity;
import com.othinus.gungnir.entity.NiangNiangPaopeiEntity;
import com.othinus.gungnir.entity.NiangNiangRitualEntity;
import com.othinus.gungnir.entity.ProserpinaRitualEntity;
import com.othinus.gungnir.entity.RosicrucianDomainEntity;
import com.othinus.gungnir.magic.HalfMagicGodHelper;
import com.othinus.gungnir.magic.ImagineBreakerHelper;
import com.othinus.gungnir.magic.TranscendentHelper;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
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
import net.minecraft.item.consume.UseAction;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * 上条当麻 · 幻想杀手（灵装）—— 三阶段觉醒武器（全程无魔法阵，纯光效/粒子/3D多龙）：
 * - 阶段 0【幻想杀手】：基础防御（无绝对防御），左键破幻正拳清增益，右键玻璃碎裂波抹消前方一切魔法与投射物；
 * - 阶段 1【龙王之颚】（第一次死亡免死自动触发）：约等于 CRC/金斯福德强度，仅魔神可杀！左/右键驱使八龙齐袭与黑红撕裂闪电；
 * - 阶段 2【神净讨魔】（第二次被魔神击杀免死自动触发）：超越完美魔神，全模组唯一可击杀完美魔神的能力！左/右键与长按大招皆可贯穿完美魔神绝对不死！
 */
public class ImagineBreakerItem extends Item {

    public static final int KAMIJOU_ULT_TICKS = 50; // 神净讨魔长按 2.5 秒
    public static final int RESET_TICKS = 40;       // 潜行长按 2 秒可手动重置回阶段 0

    public ImagineBreakerItem() {
        super(com.othinus.gungnir.GungnirMod.baseItemSettings().maxCount(1).rarity(Rarity.EPIC).fireproof());
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return ImagineBreakerHelper.getStackStage(stack) >= ImagineBreakerHelper.STAGE_DRAGON;
    }

    @Override
    public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        if (!(entity instanceof PlayerEntity player)) return;
        int stage = ImagineBreakerHelper.getStackStage(stack);

        if (world.isClient()) {
            // 仅用纯净光粒表现阶段气场（绝不用魔法阵！）
            if (selected && world.getTime() % 3 == 0) {
                if (stage == ImagineBreakerHelper.STAGE_DRAGON) {
                    world.addParticle(ParticleTypes.SMOKE,
                            player.getX() + (world.random.nextDouble() - 0.5) * 1.1,
                            player.getY() + 0.8 + world.random.nextDouble() * 1.0,
                            player.getZ() + (world.random.nextDouble() - 0.5) * 1.1,
                            0, 0.04, 0);
                    world.addParticle(ParticleTypes.CRIMSON_SPORE,
                            player.getX() + (world.random.nextDouble() - 0.5) * 1.2,
                            player.getY() + 1.0 + world.random.nextDouble() * 0.8,
                            player.getZ() + (world.random.nextDouble() - 0.5) * 1.2,
                            0, 0.05, 0);
                } else if (stage == ImagineBreakerHelper.STAGE_KAMIJOU) {
                    world.addParticle(ParticleTypes.END_ROD,
                            player.getX() + (world.random.nextDouble() - 0.5) * 1.6,
                            player.getY() + 0.6 + world.random.nextDouble() * 1.4,
                            player.getZ() + (world.random.nextDouble() - 0.5) * 1.6,
                            0, 0.06, 0);
                    world.addParticle(ParticleTypes.GLOW,
                            player.getX() + (world.random.nextDouble() - 0.5) * 1.4,
                            player.getY() + 0.9 + world.random.nextDouble() * 1.0,
                            player.getZ() + (world.random.nextDouble() - 0.5) * 1.4,
                            0, 0.04, 0);
                }
            }
            return;
        }

        // 服务端：神净讨魔阶段维持飞行与绝对洁净状态
        if (player instanceof ServerPlayerEntity sp && stage == ImagineBreakerHelper.STAGE_KAMIJOU) {
            if (!sp.getAbilities().allowFlying) {
                sp.getAbilities().allowFlying = true;
                sp.sendAbilitiesUpdate();
                GungnirProtection.markFlightGranted(sp.getUuid());
            }
            if (world.getTime() % 10 == 0) {
                List<net.minecraft.registry.entry.RegistryEntry<StatusEffect>> harmful = new ArrayList<>();
                for (StatusEffectInstance inst : sp.getStatusEffects()) {
                    if (!inst.getEffectType().value().isBeneficial()) harmful.add(inst.getEffectType());
                }
                for (net.minecraft.registry.entry.RegistryEntry<StatusEffect> eff : harmful) sp.removeStatusEffect(eff);
            }
        }
    }

    @Override
    public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker.getWorld().isClient() || !(attacker instanceof ServerPlayerEntity sp)) {
            return true;
        }
        ServerWorld sw = sp.getServerWorld();
        int stage = ImagineBreakerHelper.getStage(sp);

        if (stage == ImagineBreakerHelper.STAGE_KAMIJOU) {
            // === 阶段 2【神净讨魔】：全模组唯一可击杀完美魔神的一击！ ===
            sw.spawnParticles(ParticleTypes.FLASH, target.getX(), target.getY() + target.getHeight() * 0.5, target.getZ(), 2, 0.2, 0.2, 0.2, 0);
            sw.spawnParticles(ParticleTypes.END_ROD, target.getX(), target.getY() + target.getHeight() * 0.5, target.getZ(), 45, 0.8, 0.9, 0.8, 0.22);
            sw.spawnParticles(ParticleTypes.SONIC_BOOM, target.getX(), target.getY() + target.getHeight() * 0.5, target.getZ(), 1, 0, 0, 0, 0);
            sw.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.PLAYERS, 2.5f, 0.7f);
            sw.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.ENTITY_ENDER_DRAGON_GROWL, SoundCategory.PLAYERS, 1.6f, 1.3f);
            ImagineBreakerHelper.slayIncludingPerfectGod(target, sp);
            return true;
        }

        if (stage == ImagineBreakerHelper.STAGE_DRAGON) {
            // === 阶段 1【龙王之颚】：约等于 CRC/金斯福德，强于绝大多数魔法师，弱于魔神！ ===
            sw.spawnParticles(ParticleTypes.DRAGON_BREATH, target.getX(), target.getY() + 1.0, target.getZ(), 30, 0.6, 0.7, 0.6, 0.12);
            sw.spawnParticles(ParticleTypes.SMOKE, target.getX(), target.getY() + 1.0, target.getZ(), 20, 0.5, 0.6, 0.5, 0.08);
            sw.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.ENTITY_ENDER_DRAGON_GROWL, SoundCategory.PLAYERS, 1.4f, 0.85f);

            if (GungnirProtection.hasGungnir(target)) {
                // 对完美魔神无效
                return true;
            }
            if (HalfMagicGodHelper.isHalfMagicGod(target)) {
                // 弱于魔神（包括非完美魔神）：只能造成有限冲击，无法秒杀半步魔神
                target.damage(sw, sw.getDamageSources().playerAttack(sp), 18.0f);
                return true;
            }
            // 对普通生物、魔法师、圣人、超绝者（含 CRC/金斯福德）：近乎无穷的龙王啃噬！
            TranscendentHelper.dealTranscendentDamage(sw, sp, target, TranscendentHelper.NEAR_INFINITE_DAMAGE);
            return true;
        }

        // === 阶段 0【幻想杀手】：破幻正拳（清除所有增益与异能护盾，基础重拳） ===
        target.clearStatusEffects();
        target.setAbsorptionAmount(0.0f);
        sw.spawnParticles(ParticleTypes.CRIT, target.getX(), target.getY() + target.getHeight() * 0.6, target.getZ(), 24, 0.4, 0.5, 0.4, 0.15);
        sw.spawnParticles(ParticleTypes.END_ROD, target.getX(), target.getY() + target.getHeight() * 0.6, target.getZ(), 10, 0.3, 0.4, 0.3, 0.08);
        sw.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.PLAYERS, 1.5f, 1.35f);
        if (!GungnirProtection.hasGungnir(target)) {
            target.damage(sw, sw.getDamageSources().playerAttack(sp), 18.0f);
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
        int stage = ImagineBreakerHelper.getStackStage(stack);

        if (world.isClient()) {
            // 潜行蓄力重置，或神净讨魔阶段蓄力终结技（纯光粒，零魔法阵）
            if (user.isSneaking() && stage > ImagineBreakerHelper.STAGE_IB && used >= RESET_TICKS) {
                user.clearActiveItem();
                return;
            }
            if (!user.isSneaking() && stage == ImagineBreakerHelper.STAGE_KAMIJOU) {
                if (used > 10 && used < KAMIJOU_ULT_TICKS && used % 2 == 0) {
                    for (int i = 0; i < 4; i++) {
                        double a = used * 0.35 + i * Math.PI * 0.5;
                        double r = 2.6 - (used / (double) KAMIJOU_ULT_TICKS) * 1.4;
                        world.addParticle(i % 2 == 0 ? ParticleTypes.END_ROD : ParticleTypes.GLOW,
                                user.getX() + Math.cos(a) * r,
                                user.getY() + 1.0 + Math.sin(used * 0.25) * 0.8,
                                user.getZ() + Math.sin(a) * r,
                                -Math.cos(a) * 0.12, 0.04, -Math.sin(a) * 0.12);
                    }
                } else if (used >= KAMIJOU_ULT_TICKS) {
                    if (user instanceof PlayerEntity p) p.getItemCooldownManager().set(this.getDefaultStack(), 30);
                    user.clearActiveItem();
                }
            }
            return;
        }

        if (!(user instanceof ServerPlayerEntity sp)) return;
        stage = ImagineBreakerHelper.getStage(sp);

        // 潜行长按 2 秒：收束里幻/神净，重置回阶段 0【幻想杀手】（方便反复体验三阶段！）
        if (sp.isSneaking() && stage > ImagineBreakerHelper.STAGE_IB && used >= RESET_TICKS) {
            sp.clearActiveItem();
            sp.getItemCooldownManager().set(this.getDefaultStack(), 20);
            ImagineBreakerHelper.setStage(sp, ImagineBreakerHelper.STAGE_IB);
            if (!sp.isCreative() && !sp.isSpectator() && !GungnirProtection.hasGungnir(sp)) {
                sp.getAbilities().allowFlying = false;
                sp.getAbilities().flying = false;
                sp.sendAbilitiesUpdate();
            }
            sp.getServerWorld().playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.PLAYERS, 1.4f, 1.2f);
            sp.sendMessage(RainbowTextUtil.flowing("✦ 已收束里幻 · 重归幻想杀手 ✦", ImagineBreakerHelper.IB_PALETTE, 1.4f, true, false), true);
            return;
        }

        // 神净讨魔阶段长按 2.5 秒：释放终极弑神技「神净讨魔 · 十龙真身弑神破」！
        if (!sp.isSneaking() && stage == ImagineBreakerHelper.STAGE_KAMIJOU) {
            if (used == 20 || used == 40) {
                int left = (KAMIJOU_ULT_TICKS - used) / 20;
                sp.sendMessage(RainbowTextUtil.flowing("✦ 神净讨魔 · 蓄力 (" + Math.max(1, left) + "s) ✦",
                        ImagineBreakerHelper.KAMIJOU_PALETTE, 1.5f, true, false), true);
            }
            if (used >= KAMIJOU_ULT_TICKS) {
                sp.clearActiveItem();
                sp.getItemCooldownManager().set(this.getDefaultStack(), 35);
                ServerWorld sw = sp.getServerWorld();
                Vec3d look = sp.getRotationVec(1.0f).normalize();
                DragonStrikeEntity.spawn(sw, sp, sp.getEyePos(), look, DragonStrikeEntity.MODE_KAMIJOU_ULTIMATE);
                sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.ENTITY_ENDER_DRAGON_GROWL, SoundCategory.PLAYERS, 4.0f, 1.1f);
                sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.PHASE_DESTROY, SoundCategory.PLAYERS, 3.8f, 1.2f);
                sp.sendMessage(RainbowTextUtil.flowing("✦ 神净讨魔 · 十龙真身弑神破 ✦",
                        ImagineBreakerHelper.KAMIJOU_PALETTE, 1.7f, true, false), true);
            }
        }
    }

    @Override
    public boolean onStoppedUsing(ItemStack stack, World world, LivingEntity user, int remainingUseTicks) {
        if (world.isClient() || !(user instanceof ServerPlayerEntity sp)) return false;
        if (sp.getItemCooldownManager().isCoolingDown(this.getDefaultStack())) return false;

        int used = getMaxUseTime(stack, user) - remainingUseTicks;
        if (used > 18) return false;

        ServerWorld sw = sp.getServerWorld();
        int stage = ImagineBreakerHelper.getStage(sp);

        if (stage == ImagineBreakerHelper.STAGE_IB) {
            castNegationWave(sw, sp);
            sp.getItemCooldownManager().set(this.getDefaultStack(), 10);
        } else if (stage == ImagineBreakerHelper.STAGE_DRAGON) {
            castDragonStrike(sw, sp);
            sp.getItemCooldownManager().set(this.getDefaultStack(), 16);
        } else if (stage == ImagineBreakerHelper.STAGE_KAMIJOU) {
            castKamijouPulse(sw, sp);
            sp.getItemCooldownManager().set(this.getDefaultStack(), 12);
        }
    
        return true;
    }

    /**
     * 阶段 0【幻想杀手】：无魔法阵玻璃碎裂波，抹消前方 32 格一切异能实体/魔法阵/投射物。
     */
    private void castNegationWave(ServerWorld sw, ServerPlayerEntity sp) {
        // 原著设定：不分善恶一视同仁抹消自身所有药水异能
        sp.clearStatusEffects();

        Vec3d eye = sp.getEyePos();
        Vec3d look = sp.getRotationVec(1.0f).normalize();
        int negated = 0;

        for (int d = 2; d <= 32; d += 2) {
            Vec3d p = eye.add(look.multiply(d));
            if (d % 4 == 0) {
                sw.spawnParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 10, 1.4, 1.4, 1.4, 0.16);
                sw.spawnParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 6, 1.2, 1.2, 1.2, 0.08);
            }
            Box box = new Box(p.x - 4.5, p.y - 4.5, p.z - 4.5, p.x + 4.5, p.y + 4.5, p.z + 4.5);
            for (Entity e : sw.getOtherEntities(sp, box)) {
                if (isNegatableSupernaturalEntity(e)) {
                    sw.spawnParticles(ParticleTypes.FLASH, e.getX(), e.getY() + 0.8, e.getZ(), 1, 0, 0, 0, 0);
                    e.discard();
                    negated++;
                } else if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                    living.clearStatusEffects();
                    living.setAbsorptionAmount(0f);
                    living.addVelocity(look.x * 0.7, 0.25, look.z * 0.7);
                    living.velocityModified = true;
                }
            }
        }

        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.PLAYERS, 2.4f, 1.25f);
        sp.sendMessage(RainbowTextUtil.flowing(
                negated > 0 ? "✦ 幻想杀手 · 异能抹消 ✦" : "✦ 幻想杀手 · 破幻冲击 ✦",
                ImagineBreakerHelper.IB_PALETTE, 1.45f, true, false), true);
    }

    /**
     * 阶段 1【龙王之颚】：召唤 8 条 3D 巨龙向前扑咬（约等于 CRC/金斯福德，弱于魔神）。
     */
    private void castDragonStrike(ServerWorld sw, ServerPlayerEntity sp) {
        Vec3d look = sp.getRotationVec(1.0f).normalize();
        DragonStrikeEntity.spawn(sw, sp, sp.getEyePos(), look, DragonStrikeEntity.MODE_DRAGON_STRIKE);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.ENTITY_ENDER_DRAGON_GROWL, SoundCategory.PLAYERS, 2.6f, 0.82f);
        sp.sendMessage(RainbowTextUtil.flowing("✦ 龙王之颚 · 八龙奔袭 ✦", ImagineBreakerHelper.DRAGON_PALETTE, 1.55f, true, false), true);
    }

    /**
     * 阶段 2【神净讨魔】：向前方 56 格释放粉绿纯白破界光流（无魔法阵），抹消异能并直接击杀完美魔神！
     */
    private void castKamijouPulse(ServerWorld sw, ServerPlayerEntity sp) {
        Vec3d eye = sp.getEyePos();
        Vec3d look = sp.getRotationVec(1.0f).normalize();

        for (int d = 2; d <= 56; d += 2) {
            Vec3d p = eye.add(look.multiply(d));
            if (d % 4 == 0) {
                sw.spawnParticles(ParticleTypes.SONIC_BOOM, p.x, p.y, p.z, 1, 0, 0, 0, 0);
                sw.spawnParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 14, 1.6, 1.6, 1.6, 0.14);
                sw.spawnParticles(ParticleTypes.GLOW, p.x, p.y, p.z, 10, 1.4, 1.4, 1.4, 0.1);
            }
            Box box = new Box(p.x - 4.5, p.y - 4.5, p.z - 4.5, p.x + 4.5, p.y + 4.5, p.z + 4.5);
            for (Entity e : sw.getOtherEntities(sp, box)) {
                if (e instanceof DragonStrikeEntity) continue;
                if (isNegatableSupernaturalEntity(e)) {
                    e.discard();
                } else {
                    ImagineBreakerHelper.slayIncludingPerfectGod(e, sp);
                }
            }
        }

        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.PLAYERS, 3.0f, 0.7f);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.PLAYERS, 2.8f, 1.15f);
        sp.sendMessage(RainbowTextUtil.flowing("✦ 神净讨魔 · 破界弑神流 ✦", ImagineBreakerHelper.KAMIJOU_PALETTE, 1.6f, true, false), true);
    }

    public static boolean isNegatableSupernaturalEntity(Entity e) {
        return e instanceof MagicCastEffectEntity
                || e instanceof BethlehemStarEntity
                || e instanceof MathersRitualEntity
                || e instanceof BigBangBombEntity
                || e instanceof RosicrucianDomainEntity
                || e instanceof NephthysWaterBladeEntity
                || e instanceof NephthysRitualEntity
                || e instanceof CoronzonRitualEntity
                || e instanceof ProserpinaRitualEntity
                || e instanceof NiangNiangPaopeiEntity
                || e instanceof NiangNiangRitualEntity
                || e instanceof AaaBeamEntity
                || e instanceof AaaMissileEntity
                || e instanceof AaaDrillEntity
                || e instanceof ProjectileEntity;
    }

    @Override
    public Text getName(ItemStack stack) {
        int stage = ImagineBreakerHelper.getStackStage(stack);
        if (stage == ImagineBreakerHelper.STAGE_KAMIJOU) {
            return RainbowTextUtil.flowing("神净讨魔 · 幻想杀手", ImagineBreakerHelper.KAMIJOU_PALETTE, 1.6f, true, false);
        }
        if (stage == ImagineBreakerHelper.STAGE_DRAGON) {
            return RainbowTextUtil.flowing("龙王之颚 · 幻想杀手", ImagineBreakerHelper.DRAGON_PALETTE, 1.5f, true, false);
        }
        return RainbowTextUtil.flowing("幻想杀手 (Imagine Breaker)", ImagineBreakerHelper.IB_PALETTE, 1.35f, true, false);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        int stage = ImagineBreakerHelper.getStackStage(stack);
        String label = switch (stage) {
            case ImagineBreakerHelper.STAGE_KAMIJOU -> "「神净讨魔」";
            case ImagineBreakerHelper.STAGE_DRAGON -> "「龙王之颚」";
            default -> "「幻想杀手」";
        };
        tooltip.add(RainbowTextUtil.rainbow("✦ 世界的基准点 · " + label + " ✦", 1.3f, true));
        tooltip.add(Text.literal("右键：异能抹消 / 龙王之颚 / 破界弑神").formatted(Formatting.AQUA));
        if (stage == ImagineBreakerHelper.STAGE_KAMIJOU) {
            tooltip.add(Text.literal("长按右键：十龙真身弑神破").formatted(Formatting.LIGHT_PURPLE));
        }
        if (stage > ImagineBreakerHelper.STAGE_IB) {
            tooltip.add(Text.literal("潜行长按右键：收束重归初始").formatted(Formatting.GRAY));
        }
    }
}
