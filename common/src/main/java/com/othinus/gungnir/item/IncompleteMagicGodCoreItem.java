package com.othinus.gungnir.item;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * 不完全魔神核心（半步魔神 / 50% 魔神）：
 * - 持有即踏足「半步魔神」境界：最大魔力 2000，90% 常规伤害减免，但可被【A.A.A. 对魔术式驱动铠】破防击杀！
 * - 右键催动「50% 无限可能性」：成功则爆发毁灭级相位冲击并满血恢复；失败则遭受魔术反噬！
 */
public class IncompleteMagicGodCoreItem extends Item {

    public IncompleteMagicGodCoreItem() {
        super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public Component getName(ItemStack stack) {
        return RainbowTextUtil.flowing("不完全魔神核心 (半步魔神)", RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.4f, true, false);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (!world.isClientSide() && user instanceof ServerPlayer sp) {
            if (!PlayerMagicData.consumeMana(sp, 120f)) {
                return InteractionResultHolder.fail(stack);
            }
            ServerLevel sw = sp.serverLevel();
            boolean success = sw.random.nextBoolean(); // 严格 50% 成功 / 50% 失败！

            if (success) {
                sp.setHealth(sp.getMaxHealth());
                MagicCastEffectEntity.spawn(sw, sp.position(), sp.getYRot(), 4, MagicCastEffectEntity.COLOR_COSMIC);
                sp.displayClientMessage(RainbowTextUtil.flowing("✦ 50% 可能性判定：成功！北欧相位冲击爆发 ✦",
                        RainbowTextUtil.GOD_GOLD_PALETTE, 1.5f, true, false), true);
                sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_BEAM, SoundSource.PLAYERS, 2.5f, 1.0f);
                sw.sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.0, sp.getZ(), 120, 8.0, 4.0, 8.0, 0.25);

                AABB box = sp.getBoundingBox().inflate(20.0);
                for (Entity e : sw.getEntities(sp, box)) {
                    if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                        living.hurtTime = 0;
                        living.invulnerableTime = 0;
                        living.hurt(sw.damageSources().playerAttack(sp), 160.0f);
                    }
                }
            } else {
                sp.displayClientMessage(RainbowTextUtil.flowing("✖ 50% 可能性判定：失败！不完全魔神之力发生反噬 ✖",
                        RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.5f, true, false), true);
                sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.WITHER_HURT, SoundSource.PLAYERS, 1.8f, 0.6f);
                sw.sendParticles(ParticleTypes.LARGE_SMOKE, sp.getX(), sp.getY() + 1.0, sp.getZ(), 45, 2.0, 1.5, 2.0, 0.08);
                if (sp.getHealth() > 4.5f) {
                    sp.setHealth(sp.getHealth() - 4.0f);
                }
            }
            sp.getCooldowns().addCooldown(this, 45);
        }
        return InteractionResultHolder.sidedSuccess(stack, world.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level world, List<Component> tooltip, TooltipFlag context) {
        tooltip.add(RainbowTextUtil.shimmer("「半步魔神 — 尚未固定为百之百的可能性」", RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.0f, false));
        tooltip.add(Component.literal("右键：50% 可能性判定").withStyle(ChatFormatting.LIGHT_PURPLE));
    }
}
