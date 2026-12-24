package com.othinus.gungnir.item;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.CoronzonRitualEntity;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.entity.Entity;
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
import net.minecraft.item.consume.UseAction;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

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
        super(com.othinus.gungnir.GungnirMod.baseItemSettings().maxCount(1).rarity(Rarity.EPIC).fireproof());
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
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
                for (int i = 0; i < 3; i++) {
                    double rx = (world.random.nextDouble() - 0.5) * 10.0;
                    double rz = (world.random.nextDouble() - 0.5) * 10.0;
                    world.addParticle(ParticleTypes.CRIMSON_SPORE,
                            user.getX() + rx, user.getY() + 6.0, user.getZ() + rz,
                            0, -0.18, 0);
                }
            } else if (used >= CHARGE_TICKS) {
                if (user instanceof PlayerEntity p) {
                    p.getItemCooldownManager().set(this.getDefaultStack(), 40);
                }
                user.clearActiveItem();
            }
            return;
        }

        if (!(user instanceof ServerPlayerEntity sp)) return;

        if (used == 20 || used == 40 || used == 60 || used == 80) {
            int leftSec = (CHARGE_TICKS - used) / 20;
            sp.sendMessage(RainbowTextUtil.flowing("✦ 阿蒂迦梨迦 · 红雪终焉 (" + leftSec + "s) ✦", CRIMSON_PALETTE, 1.45f, true, false), true);
        }

        if (used >= CHARGE_TICKS) {
            sp.clearActiveItem();
            sp.getItemCooldownManager().set(this.getDefaultStack(), 40);
            ServerWorld sw = sp.getServerWorld();
            CoronzonRitualEntity.spawnAdikalika(sw, sp, sp.getPos());
            sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_CIRCLE, SoundCategory.PLAYERS, 3.2f, 0.65f);
            sp.sendMessage(RainbowTextUtil.flowing("✦ 阿蒂迦梨迦 · 红雪灭绝领域 ✦", CRIMSON_PALETTE, 1.6f, true, false), true);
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
                castGoetiaRoar(sw, sp);
            } else {
                castSitraAchra(sw, sp);
            }
            sp.getItemCooldownManager().set(this.getDefaultStack(), 15);
        }
    
        return true;
    }

    /**
     * 「异界残骸 (Sitra Achra)」：旧世界残骸闪光光柱，致盲 28 格内敌人并向视线方向瞬移 14 格。
     */
    private void castSitraAchra(ServerWorld world, ServerPlayerEntity sp) {
        Vec3d origin = sp.getPos();
        for (int y = 0; y < 24; y += 2) {
            world.spawnParticles(ParticleTypes.FLASH, origin.x, origin.y + y, origin.z, 2, 0.5, 0.5, 0.5, 0.02);
            world.spawnParticles(ParticleTypes.END_ROD, origin.x, origin.y + y, origin.z, 12, 1.2, 0.8, 1.2, 0.1);
        }

        Box blindBox = sp.getBoundingBox().expand(28.0);
        for (LivingEntity target : world.getEntitiesByClass(LivingEntity.class, blindBox,
                e -> e != sp && e.isAlive())) {
            target.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 100, 0));
            target.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 100, 0));
        }

        // 瞬移闪避 14 格（保留安全高度）
        Vec3d dest = origin.add(sp.getRotationVec(1.0f).normalize().multiply(14.0));
        sp.teleport(world, dest.x, dest.y + 0.5, dest.z, java.util.Set.of(), sp.getYaw(), sp.getPitch(), false);
        sp.fallDistance = 0f;

        world.playSound(null, origin.x, origin.y, origin.z, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.PLAYERS, 2.0f, 1.6f);
        sp.sendMessage(RainbowTextUtil.flowing("✦ 异界残骸 · Sitra Achra ✦", SITRA_PALETTE, 1.5f, true, false), true);
    }

    /**
     * 「盖提亚 (Goetia) · 返祖咆哮」：24 格深渊咆哮瓦解冲击。
     */
    private void castGoetiaRoar(ServerWorld world, ServerPlayerEntity sp) {
        Box box = sp.getBoundingBox().expand(24.0);
        for (int i = 0; i < 48; i++) {
            double a = (i / 48.0) * Math.PI * 2.0;
            world.spawnParticles(ParticleTypes.SONIC_BOOM,
                    sp.getX() + Math.cos(a) * 6.0, sp.getY() + 1.2, sp.getZ() + Math.sin(a) * 6.0,
                    1, 0, 0, 0, 0);
        }
        for (Entity target : world.getOtherEntities(sp, box)) {
            if (GungnirProtection.isProtectedEntity(target)) continue;
            GungnirProtection.obliterate(target, sp);
        }
        world.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.PLAYERS, 2.8f, 0.65f);
        sp.sendMessage(RainbowTextUtil.flowing("✦ 盖提亚 · 返祖咆哮 ✦", CRIMSON_PALETTE, 1.5f, true, false), true);
    }

    @Override
    public Text getName(ItemStack stack) {
        return RainbowTextUtil.flowing("科隆尊 · 阿蒂迦梨迦（红雪终焉）", CRIMSON_PALETTE, 1.45f, true, false);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(RainbowTextUtil.rainbow("✦ 创约 Magick · 终焉红雪 ✦", 1.3f, true));
        tooltip.add(Text.literal("短按右键：异界残骸 | 潜行+右键：盖提亚咆哮").formatted(Formatting.YELLOW));
        tooltip.add(Text.literal("长按右键 5 秒：阿蒂迦梨迦").formatted(Formatting.RED));
    }
}
