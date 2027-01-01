package com.othinus.gungnir.item;
import net.minecraft.world.InteractionResult;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.CoronzonRitualEntity;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 创约大恶魔科隆尊战略灵装 —— 「阿蒂迦梨迦 · 红雪终焉 (Adikalika)」：
 * - 短按右键：「异界残骸 (Sitra Achra)」—— 瞬间降下致盲闪光光柱并瞬移脱离 14 格；
 * - 潜行 + 短按右键：「盖提亚 (Goetia) · 返祖咆哮」—— 24 格环形深渊咆哮瓦解冲击；
 * - 长按右键 5 秒（100 ticks）：「阿蒂迦梨迦 · 红雪灭绝领域」—— 天降象征终焉的漫天红雪，展开直径 60 格血红-漆黑四臂女神法阵，3 秒后整片领域崩塌抹杀一切非完美魔神！
 */
public class AdikalikaRelicItem extends Item {

    public static final int CHARGE_TICKS = 100;
    public static final int[] CRIMSON_PALETTE = {0xFF2E63, 0x8B0000, 0xFF6B81, 0x2F3542};
    public static final int[] SITRA_PALETTE = {0xFFFFFF, 0xFECA57, 0xFF6B81, 0xECCC68};

    public AdikalikaRelicItem() {
        super(com.othinus.gungnir.GungnirMod.baseItemProperties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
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
        user.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public void onUseTick(Level world, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        int used = getUseDuration(stack, user) - remainingUseTicks;

        if (world.isClientSide()) {
            if (used > 12 && used < CHARGE_TICKS && used % 2 == 0) {
                for (int i = 0; i < 3; i++) {
                    double rx = (world.random.nextDouble() - 0.5) * 10.0;
                    double rz = (world.random.nextDouble() - 0.5) * 10.0;
                    world.addParticle(ParticleTypes.CRIMSON_SPORE,
                            user.getX() + rx, user.getY() + 6.0, user.getZ() + rz,
                            0, -0.18, 0);
                }
            } else if (used >= CHARGE_TICKS) {
                if (user instanceof Player p) {
                    p.getCooldowns().addCooldown(new ItemStack(this), 40);
                }
                user.stopUsingItem();
            }
            return;
        }

        if (!(user instanceof ServerPlayer sp)) return;

        if (used == 20 || used == 40 || used == 60 || used == 80) {
            int leftSec = (CHARGE_TICKS - used) / 20;
            sp.displayClientMessage(RainbowTextUtil.flowing("✦ 阿蒂迦梨迦 · 红雪终焉 (" + leftSec + "s) ✦", CRIMSON_PALETTE, 1.45f, true, false), true);
        }

        if (used >= CHARGE_TICKS) {
            sp.stopUsingItem();
            sp.getCooldowns().addCooldown(new ItemStack(this), 40);
            ServerLevel sw = sp.serverLevel();
            CoronzonRitualEntity.spawnAdikalika(sw, sp, sp.position());
            sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_CIRCLE, SoundSource.PLAYERS, 3.2f, 0.65f);
            sp.displayClientMessage(RainbowTextUtil.flowing("✦ 阿蒂迦梨迦 · 红雪灭绝领域 ✦", CRIMSON_PALETTE, 1.6f, true, false), true);
        }
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level world, LivingEntity user, int remainingUseTicks) {
        if (world.isClientSide() || !(user instanceof ServerPlayer sp)) return false;
        if (sp.getCooldowns().isOnCooldown(new ItemStack(this))) return false;

        int used = getUseDuration(stack, user) - remainingUseTicks;
        if (used <= 15) {
            ServerLevel sw = sp.serverLevel();
            if (sp.isShiftKeyDown()) {
                castGoetiaRoar(sw, sp);
            } else {
                castSitraAchra(sw, sp);
            }
            sp.getCooldowns().addCooldown(new ItemStack(this), 15);
        }
        return true;
    }

    /**
     * 「异界残骸 (Sitra Achra)」：旧世界残骸闪光光柱，致盲 28 格内敌人并向视线方向瞬移 14 格。
     */
    private void castSitraAchra(ServerLevel world, ServerPlayer sp) {
        Vec3 origin = sp.position();
        for (int y = 0; y < 24; y += 2) {
            world.sendParticles(ParticleTypes.FLASH, origin.x, origin.y + y, origin.z, 2, 0.5, 0.5, 0.5, 0.02);
            world.sendParticles(ParticleTypes.END_ROD, origin.x, origin.y + y, origin.z, 12, 1.2, 0.8, 1.2, 0.1);
        }

        AABB blindBox = sp.getBoundingBox().inflate(28.0);
        for (LivingEntity target : world.getEntitiesOfClass(LivingEntity.class, blindBox,
                e -> e != sp && e.isAlive())) {
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0));
        }

        // 瞬移闪避 14 格（保留安全高度）
        Vec3 dest = origin.add(sp.getViewVector(1.0f).normalize().scale(14.0));
        sp.teleportTo(world, dest.x, dest.y + 0.5, dest.z, java.util.Set.of(), sp.getYRot(), sp.getXRot(), true);
        sp.fallDistance = 0f;

        world.playSound(null, origin.x, origin.y, origin.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2.0f, 1.6f);
        sp.displayClientMessage(RainbowTextUtil.flowing("✦ 异界残骸 · Sitra Achra ✦", SITRA_PALETTE, 1.5f, true, false), true);
    }

    /**
     * 「盖提亚 (Goetia) · 返祖咆哮」：24 格深渊咆哮瓦解冲击。
     */
    private void castGoetiaRoar(ServerLevel world, ServerPlayer sp) {
        AABB box = sp.getBoundingBox().inflate(24.0);
        for (int i = 0; i < 48; i++) {
            double a = (i / 48.0) * Math.PI * 2.0;
            world.sendParticles(ParticleTypes.SONIC_BOOM,
                    sp.getX() + Math.cos(a) * 6.0, sp.getY() + 1.2, sp.getZ() + Math.sin(a) * 6.0,
                    1, 0, 0, 0, 0);
        }
        for (Entity target : world.getEntities(sp, box)) {
            if (GungnirProtection.isProtectedEntity(target)) continue;
            GungnirProtection.obliterate(target, sp);
        }
        world.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2.8f, 0.65f);
        sp.displayClientMessage(RainbowTextUtil.flowing("✦ 盖提亚 · 返祖咆哮 ✦", CRIMSON_PALETTE, 1.5f, true, false), true);
    }

    @Override
    public Component getName(ItemStack stack) {
        return RainbowTextUtil.flowing("科隆尊 · 阿蒂迦梨迦（红雪终焉）", CRIMSON_PALETTE, 1.45f, true, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext world, List<Component> tooltip, TooltipFlag context) {
        tooltip.add(RainbowTextUtil.rainbow("✦ 创约 Magick · 终焉红雪 ✦", 1.3f, true));
        tooltip.add(Component.literal("短按右键：异界残骸 | 潜行+右键：盖提亚咆哮").withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.literal("长按右键 5 秒：阿蒂迦梨迦").withStyle(ChatFormatting.RED));
    }
}
