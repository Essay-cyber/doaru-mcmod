package com.othinus.gungnir.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.magic.SaintSystem;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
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
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 「席微亚 · 王室圣人战甲手套」（与欧雷尔斯并肩作战的英国王室最强级圣人）：
 * - 左键：24 点超音速重拳，命中触发音爆冲击；
 * - 右键（耗魔 40）：「音爆碎岳突进」——以超音速突进 12 格，沿途引发黄金音爆冲击波重创敌人（圣人崩坏期间伤害翻倍至 120 点！）。
 */
public class SilviaGauntletItem extends Item {

    public SilviaGauntletItem() {
        super(com.othinus.gungnir.GungnirMod.baseItemSettings().maxCount(1).fireproof().rarity(Rarity.EPIC).attributeModifiers(com.othinus.gungnir.GungnirMod.weaponModifiers(24.0, -1.2)));
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return true;
    }

    @Override
    public Text getName(ItemStack stack) {
        return RainbowTextUtil.flowing("王室圣人战甲手套 · 席微亚", RainbowTextUtil.GOD_GOLD_PALETTE, 1.35f, true, false);
    }

    @Override
    public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!target.getWorld().isClient() && target.getWorld() instanceof ServerWorld sw && !GungnirProtection.hasGungnir(target)) {
            sw.spawnParticles(ParticleTypes.SONIC_BOOM, target.getX(), target.getY() + 1.0, target.getZ(), 1, 0, 0, 0, 0);
            sw.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 0.8f, 1.4f);
            target.takeKnockback(1.6, attacker.getX() - target.getX(), attacker.getZ() - target.getZ());
        }
        return super.postHit(stack, target, attacker);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!world.isClient() && user instanceof ServerPlayerEntity sp) {
            if (!PlayerMagicData.consumeMana(sp, 40f)) {
                return ActionResult.FAIL;
            }
            ServerWorld sw = sp.getServerWorld();
            boolean stigma = SaintSystem.isStigmaActive(sp.getUuid());
            float dmg = stigma ? 120.0f : 65.0f;

            MagicCastEffectEntity.spawn(sw, sp.getPos(), sp.getYaw(), stigma ? 3 : 2, MagicCastEffectEntity.COLOR_GOLD);

            Vec3d start = sp.getPos();
            Vec3d look = sp.getRotationVec(1.0f).normalize();
            sp.setVelocity(look.multiply(2.8).add(0, 0.25, 0));
            sp.velocityModified = true;

            for (double d = 1.5; d <= 12.0; d += 1.5) {
                Vec3d p = start.add(0, 1.0, 0).add(look.multiply(d));
                sw.spawnParticles(ParticleTypes.SONIC_BOOM, p.x, p.y, p.z, 1, 0, 0, 0, 0);
                sw.spawnParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 8, 1.2, 0.8, 1.2, 0.15);
                Box box = new Box(p.x - 3.5, p.y - 2.5, p.z - 3.5, p.x + 3.5, p.y + 2.5, p.z + 3.5);
                for (Entity e : sw.getOtherEntities(sp, box)) {
                    if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                        living.hurtTime = 0;
                        living.damage(sw, sw.getDamageSources().playerAttack(sp), dmg);
                        living.takeKnockback(2.0, sp.getX() - living.getX(), sp.getZ() - living.getZ());
                    }
                }
            }
            sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_THROW, SoundCategory.PLAYERS, 2.2f, 0.85f);
            sp.sendMessage(RainbowTextUtil.flowing("✦ 圣人席微亚 · 音爆碎岳突进 ✦",
                    RainbowTextUtil.GOD_GOLD_PALETTE, 1.4f, true, false), true);
            sp.getItemCooldownManager().set(this.getDefaultStack(), stigma ? 12 : 24);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(RainbowTextUtil.shimmer("「英国王室女仆 · 圣人席微亚 — 将圣人肉体推向极限的体术强者」", RainbowTextUtil.GOD_GOLD_PALETTE, 1.0f, false));
        tooltip.add(Text.literal("§e【左键】§f24 点超音速音爆重拳，命中强力击退"));
        tooltip.add(Text.literal("§b【右键·消耗40魔力】§f音爆碎岳突进：12格高速突进并轰出黄金音爆冲击波（圣人崩坏伤害翻倍！）"));
        tooltip.add(Text.literal("§d【圣人崩坏】§f觉醒圣人席微亚体质后按 [X] 键解放 12 秒超音速圣痕状态"));
    }
}
