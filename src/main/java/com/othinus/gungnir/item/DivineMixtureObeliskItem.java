package com.othinus.gungnir.item;
import net.minecraft.world.InteractionResult;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * 科隆尊对亚雷斯塔专用灵装群 —— 「神威混淆 · 拉-宙斯方尖碑 (Divine Mixture: Ra-Zeus)」：
 * - 右键：在瞄准落点降下「拉-宙斯分叉熔融光束雷击」（多道分叉雷柱 + 熔融金光爆炸，蒸发 16 格内敌群）；
 * - 潜行 + 右键：「黄金爆发 (Golden Burst)」—— 引爆金色长发积蓄的月光魔力，炸飞 20 格内一切敌人并解除自身所有束缚/负面状态！
 */
public class DivineMixtureObeliskItem extends Item {

    public static final int[] OBELISK_PALETTE = {0xFECA57, 0xFF9F43, 0xFFF200, 0x74B9FF};

    public DivineMixtureObeliskItem() {
        super(com.othinus.gungnir.GungnirMod.baseItemProperties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public InteractionResult use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (world.isClientSide() || !(user instanceof ServerPlayer sp)) {
            return InteractionResult.SUCCESS;
        }
        if (sp.getCooldowns().isOnCooldown(new ItemStack(this))) {
            return InteractionResult.FAIL;
        }

        ServerLevel sw = sp.serverLevel();
        if (sp.isShiftKeyDown()) {
            castGoldenBurst(sw, sp);
        } else {
            castRaZeusBeam(sw, sp);
        }
        sp.getCooldowns().addCooldown(new ItemStack(this), 18);
        return InteractionResult.SUCCESS;
    }

    /**
     * 「拉-宙斯」分叉熔融光束雷击。
     */
    private void castRaZeusBeam(ServerLevel world, ServerPlayer sp) {
        HitResult hit = sp.pick(64.0, 1.0f, false);
        Vec3 targetPos = hit.getType() != HitResult.Type.MISS
                ? hit.getLocation()
                : sp.getEyePosition().add(sp.getViewVector(1.0f).normalize().scale(40.0));

        // 主雷柱 + 5 道树枝状分叉熔融光束
        for (int i = 0; i < 6; i++) {
            double ox = (i == 0) ? 0 : (world.random.nextDouble() - 0.5) * 14.0;
            double oz = (i == 0) ? 0 : (world.random.nextDouble() - 0.5) * 14.0;
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(world, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
            if (bolt != null) {
                bolt.moveTo(targetPos.x + ox, targetPos.y, targetPos.z + oz);
                bolt.setVisualOnly(true);
                world.addFreshEntity(bolt);
            }
            for (int y = 0; y < 28; y += 2) {
                world.sendParticles(ParticleTypes.LAVA, targetPos.x + ox, targetPos.y + y, targetPos.z + oz, 2, 0.3, 0.4, 0.3, 0.05);
            }
        }

        world.explode(sp, targetPos.x, targetPos.y + 0.5, targetPos.z, 7.5f, Level.ExplosionInteraction.TNT);
        AABB killBox = new AABB(targetPos.x - 16, targetPos.y - 8, targetPos.z - 16,
                targetPos.x + 16, targetPos.y + 16, targetPos.z + 16);
        for (Entity target : world.getEntities(sp, killBox)) {
            if (GungnirProtection.isProtectedEntity(target)) continue;
            GungnirProtection.obliterate(target, sp);
        }

        world.playSound(null, targetPos.x, targetPos.y, targetPos.z, ModSounds.MAGIC_BEAM, SoundSource.PLAYERS, 2.5f, 0.8f);
        sp.displayClientMessage(RainbowTextUtil.flowing("✦ 神威混淆 · 拉-宙斯分叉光束 ✦", OBELISK_PALETTE, 1.5f, true, false), true);
    }

    /**
     * 「黄金爆发 (Golden Burst)」：清除全部负面/束缚状态并引爆 20 格炽金长发冲击波。
     */
    private void castGoldenBurst(ServerLevel world, ServerPlayer sp) {
        List<net.minecraft.core.Holder<MobEffect>> harmful = new ArrayList<>();
        for (MobEffectInstance inst : sp.getActiveEffects()) {
            if (!inst.getEffect().value().isBeneficial()) {
                harmful.add(inst.getEffect());
            }
        }
        for (net.minecraft.core.Holder<MobEffect> eff : harmful) {
            sp.removeEffect(eff);
        }

        world.sendParticles(ParticleTypes.EXPLOSION_EMITTER, sp.getX(), sp.getY() + 1.0, sp.getZ(), 6, 3.0, 2.0, 3.0, 0.1);
        world.sendParticles(ParticleTypes.FLAME, sp.getX(), sp.getY() + 1.0, sp.getZ(), 120, 4.5, 2.5, 4.5, 0.25);
        world.explode(sp, sp.getX(), sp.getY() + 1.0, sp.getZ(), 9.0f, Level.ExplosionInteraction.TNT);

        AABB box = sp.getBoundingBox().inflate(20.0);
        for (Entity target : world.getEntities(sp, box)) {
            if (GungnirProtection.isProtectedEntity(target)) continue;
            GungnirProtection.obliterate(target, sp);
        }

        world.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 3.0f, 0.7f);
        sp.displayClientMessage(RainbowTextUtil.flowing("✦ 黄金爆发 · Golden Burst ✦", OBELISK_PALETTE, 1.55f, true, false), true);
    }

    @Override
    public Component getName(ItemStack stack) {
        return RainbowTextUtil.flowing("神威混淆 · 拉-宙斯方尖碑", OBELISK_PALETTE, 1.45f, true, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext world, List<Component> tooltip, TooltipFlag context) {
        tooltip.add(RainbowTextUtil.rainbow("✦ 神威混淆 · 拉-宙斯 ✦", 1.3f, true));
        tooltip.add(Component.literal("右键：分叉熔融光束 | 潜行+右键：黄金爆发").withStyle(ChatFormatting.GOLD));
    }
}
