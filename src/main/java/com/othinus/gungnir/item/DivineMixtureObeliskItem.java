package com.othinus.gungnir.item;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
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
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * 科隆尊对亚雷斯塔专用灵装群 —— 「神威混淆 · 拉-宙斯方尖碑 (Divine Mixture: Ra-Zeus)」：
 * - 右键：在瞄准落点降下「拉-宙斯分叉熔融光束雷击」（多道分叉雷柱 + 熔融金光爆炸，蒸发 16 格内敌群）；
 * - 潜行 + 右键：「黄金爆发 (Golden Burst)」—— 引爆金色长发积蓄的月光魔力，炸飞 20 格内一切敌人并解除自身所有束缚/负面状态！
 */
public class DivineMixtureObeliskItem extends Item {

    public static final int[] OBELISK_PALETTE = {0xFECA57, 0xFF9F43, 0xFFF200, 0x74B9FF};

    public DivineMixtureObeliskItem() {
        super(com.othinus.gungnir.GungnirMod.baseItemSettings().maxCount(1).rarity(Rarity.EPIC).fireproof());
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return true;
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient() || !(user instanceof ServerPlayerEntity sp)) {
            return ActionResult.SUCCESS;
        }
        if (sp.getItemCooldownManager().isCoolingDown(this.getDefaultStack())) {
            return ActionResult.FAIL;
        }

        ServerWorld sw = sp.getServerWorld();
        if (sp.isSneaking()) {
            castGoldenBurst(sw, sp);
        } else {
            castRaZeusBeam(sw, sp);
        }
        sp.getItemCooldownManager().set(this.getDefaultStack(), 18);
        return ActionResult.SUCCESS;
    }

    /**
     * 「拉-宙斯」分叉熔融光束雷击。
     */
    private void castRaZeusBeam(ServerWorld world, ServerPlayerEntity sp) {
        HitResult hit = sp.raycast(64.0, 1.0f, false);
        Vec3d targetPos = hit.getType() != HitResult.Type.MISS
                ? hit.getPos()
                : sp.getEyePos().add(sp.getRotationVec(1.0f).normalize().multiply(40.0));

        // 主雷柱 + 5 道树枝状分叉熔融光束
        for (int i = 0; i < 6; i++) {
            double ox = (i == 0) ? 0 : (world.random.nextDouble() - 0.5) * 14.0;
            double oz = (i == 0) ? 0 : (world.random.nextDouble() - 0.5) * 14.0;
            LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(world, net.minecraft.entity.SpawnReason.TRIGGERED);
            if (bolt != null) {
                bolt.refreshPositionAfterTeleport(targetPos.x + ox, targetPos.y, targetPos.z + oz);
                bolt.setCosmetic(true);
                world.spawnEntity(bolt);
            }
            for (int y = 0; y < 28; y += 2) {
                world.spawnParticles(ParticleTypes.LAVA, targetPos.x + ox, targetPos.y + y, targetPos.z + oz, 2, 0.3, 0.4, 0.3, 0.05);
            }
        }

        world.createExplosion(sp, targetPos.x, targetPos.y + 0.5, targetPos.z, 7.5f, World.ExplosionSourceType.TNT);
        Box killBox = new Box(targetPos.x - 16, targetPos.y - 8, targetPos.z - 16,
                targetPos.x + 16, targetPos.y + 16, targetPos.z + 16);
        for (Entity target : world.getOtherEntities(sp, killBox)) {
            if (GungnirProtection.isProtectedEntity(target)) continue;
            GungnirProtection.obliterate(target, sp);
        }

        world.playSound(null, targetPos.x, targetPos.y, targetPos.z, ModSounds.MAGIC_BEAM, SoundCategory.PLAYERS, 2.5f, 0.8f);
        sp.sendMessage(RainbowTextUtil.flowing("✦ 神威混淆 · 拉-宙斯分叉光束 ✦", OBELISK_PALETTE, 1.5f, true, false), true);
    }

    /**
     * 「黄金爆发 (Golden Burst)」：清除全部负面/束缚状态并引爆 20 格炽金长发冲击波。
     */
    private void castGoldenBurst(ServerWorld world, ServerPlayerEntity sp) {
        List<net.minecraft.registry.entry.RegistryEntry<StatusEffect>> harmful = new ArrayList<>();
        for (StatusEffectInstance inst : sp.getStatusEffects()) {
            if (!inst.getEffectType().value().isBeneficial()) {
                harmful.add(inst.getEffectType());
            }
        }
        for (net.minecraft.registry.entry.RegistryEntry<StatusEffect> eff : harmful) {
            sp.removeStatusEffect(eff);
        }

        world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, sp.getX(), sp.getY() + 1.0, sp.getZ(), 6, 3.0, 2.0, 3.0, 0.1);
        world.spawnParticles(ParticleTypes.FLAME, sp.getX(), sp.getY() + 1.0, sp.getZ(), 120, 4.5, 2.5, 4.5, 0.25);
        world.createExplosion(sp, sp.getX(), sp.getY() + 1.0, sp.getZ(), 9.0f, World.ExplosionSourceType.TNT);

        Box box = sp.getBoundingBox().expand(20.0);
        for (Entity target : world.getOtherEntities(sp, box)) {
            if (GungnirProtection.isProtectedEntity(target)) continue;
            GungnirProtection.obliterate(target, sp);
        }

        world.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 3.0f, 0.7f);
        sp.sendMessage(RainbowTextUtil.flowing("✦ 黄金爆发 · Golden Burst ✦", OBELISK_PALETTE, 1.55f, true, false), true);
    }

    @Override
    public Text getName(ItemStack stack) {
        return RainbowTextUtil.flowing("神威混淆 · 拉-宙斯方尖碑", OBELISK_PALETTE, 1.45f, true, false);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(RainbowTextUtil.rainbow("✦ 神威混淆 · 拉-宙斯 ✦", 1.3f, true));
        tooltip.add(Text.literal("右键：分叉熔融光束 | 潜行+右键：黄金爆发").formatted(Formatting.GOLD));
    }
}
