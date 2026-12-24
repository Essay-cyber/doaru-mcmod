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
 * 「女武神圣人巨剑」（布伦希德·艾克特贝尔专属北欧圣人武器）：
 * 兼具北欧女武神灵格与圣人超音速物理斩击：
 * - 左键：22 点巨剑重斩；
 * - 右键（耗魔 45）：斩出 24 格超音速真空斩击波（圣人崩坏状态下伤害翻倍！）。
 */
public class ValkyrieSaintBladeItem extends Item {

    public ValkyrieSaintBladeItem() {
        super(com.othinus.gungnir.GungnirMod.baseItemSettings().maxCount(1).fireproof().rarity(Rarity.EPIC).attributeModifiers(com.othinus.gungnir.GungnirMod.weaponModifiers(22.0, -2.1)));
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return true;
    }

    @Override
    public Text getName(ItemStack stack) {
        return RainbowTextUtil.flowing("女武神圣人巨剑 · 布伦希德", RainbowTextUtil.GOD_GOLD_PALETTE, 1.3f, true, false);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!world.isClient() && user instanceof ServerPlayerEntity sp) {
            if (!PlayerMagicData.consumeMana(sp, 45f)) {
                return ActionResult.FAIL;
            }
            ServerWorld sw = sp.getServerWorld();
            boolean stigma = SaintSystem.isStigmaActive(sp.getUuid());
            MagicCastEffectEntity.spawn(sw, sp.getPos(), sp.getYaw(), stigma ? 3 : 2, MagicCastEffectEntity.COLOR_GOLD);
            float dmg = stigma ? 95.0f : 48.0f;

            Vec3d eye = sp.getEyePos();
            Vec3d look = sp.getRotationVec(1.0f).normalize();

            // 沿前方 24 格高速斩出超音速金白真空剑气波
            for (double d = 2.0; d <= 24.0; d += 1.5) {
                Vec3d p = eye.add(look.multiply(d));
                sw.spawnParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y, p.z, 2, 0.8, 0.5, 0.8, 0.0);
                sw.spawnParticles(stigma ? ParticleTypes.END_ROD : ParticleTypes.CRIT, p.x, p.y, p.z, 6, 0.9, 0.6, 0.9, 0.12);
                Box box = new Box(p.x - 2.4, p.y - 2.0, p.z - 2.4, p.x + 2.4, p.y + 2.0, p.z + 2.4);
                for (Entity e : sw.getOtherEntities(sp, box)) {
                    if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                        living.hurtTime = 0;
                        living.damage(sw, sw.getDamageSources().playerAttack(sp), dmg);
                    }
                }
            }
            sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_THROW, SoundCategory.PLAYERS, 2.0f, stigma ? 0.85f : 1.1f);
            sp.getItemCooldownManager().set(this.getDefaultStack(), stigma ? 12 : 24);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(RainbowTextUtil.shimmer("「布伦希德·艾克特贝尔 — 兼具圣人与女武神双重灵格之巨剑」", RainbowTextUtil.GOD_GOLD_PALETTE, 1.0f, false));
        tooltip.add(Text.literal("§e【左键】§f22 点圣人巨剑重斩"));
        tooltip.add(Text.literal("§b【右键·消耗45魔力】§f斩出 24 格超音速真空斩击波（圣人崩坏状态下伤害翻倍！）"));
        tooltip.add(Text.literal("§d【圣人崩坏】§f觉醒圣人体质后按 [X] 键解放 12 秒超音速圣痕状态"));
    }
}
