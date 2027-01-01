package com.othinus.gungnir.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.ThrownGungnirEntity;
import com.othinus.gungnir.entity.WorldRiftEntity;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import com.othinus.gungnir.util.WorldPhaseManager;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * 主神之枪（Gungnir）——源自《魔法禁书目录 新约》魔神欧提努斯的绝对之枪。
 */
public class GungnirItem extends Item {

    public static final int ULTIMATE_CHARGE_TICKS = 200; // 长按右键 10 秒（200 ticks）触发世界撕裂终极技
    public static final int MIN_THROW_TICKS = 6;         // 至少长按 0.3 秒松开才投掷

    private final Multimap<Attribute, AttributeModifier> attributeModifiers;

    public GungnirItem() {
        super(new Properties()
                .stacksTo(1)
                .fireResistant()
                .rarity(Rarity.EPIC));
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.put(
                Attributes.ATTACK_DAMAGE,
                new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Gungnir Infinite Damage",
                        Double.POSITIVE_INFINITY, AttributeModifier.Operation.ADDITION)
        );
        builder.put(
                Attributes.ATTACK_SPEED,
                new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Gungnir Attack Speed",
                        -2.0, AttributeModifier.Operation.ADDITION)
        );
        this.attributeModifiers = builder.build();
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAINHAND ? this.attributeModifiers : super.getDefaultAttributeModifiers(slot);
    }

    @Override
    public Component getDescription() {
        return RainbowTextUtil.rainbow("主神之枪", 1.8f, true);
    }

    @Override
    public Component getName(ItemStack stack) {
        return RainbowTextUtil.rainbow("主神之枪", 1.8f, true);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level world, List<Component> tooltip, TooltipFlag context) {
        tooltip.add(RainbowTextUtil.shimmer("「魔神·欧提努斯的绝对之枪 — Gungnir」", RainbowTextUtil.GOD_GOLD_PALETTE, 1.1f, false));
        tooltip.add(RainbowTextUtil.flowing("“投出即必中，必中即必杀，纵使被击落亦会回到掌中。”", RainbowTextUtil.GOD_GOLD_PALETTE, 0.9f, false, true));
        tooltip.add(Component.literal("右键蓄力：投掷神枪 | 长按 10 秒：相位终焉 / 世界归还").withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        GungnirProtection.obliterate(target, attacker);
        return true;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.SPEAR;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (user.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }
        user.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void onUseTick(Level world, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        int usedTicks = this.getUseDuration(stack) - remainingUseTicks;

        // 蓄力粒子与共鸣音效提示
        if (world.isClientSide()) {
            if (usedTicks > 10 && usedTicks < ULTIMATE_CHARGE_TICKS) {
                float progress = (float) usedTicks / ULTIMATE_CHARGE_TICKS;
                double radius = 1.2 + progress * 2.8;
                int count = 1 + (int) (progress * 4);
                for (int i = 0; i < count; i++) {
                    double angle = (usedTicks * 0.25 + i * (Math.PI * 2 / count));
                    double px = user.getX() + Math.cos(angle) * radius;
                    double py = user.getY() + 0.5 + world.random.nextDouble() * 1.8;
                    double pz = user.getZ() + Math.sin(angle) * radius;
                    world.addParticle(
                            progress > 0.65f ? ParticleTypes.END_ROD : ParticleTypes.ENCHANT,
                            px, py, pz,
                            (user.getX() - px) * 0.08, 0.04, (user.getZ() - pz) * 0.08
                    );
                }
            } else if (usedTicks >= ULTIMATE_CHARGE_TICKS) {
                // 客户端同步立即停止右键使用，防止松手瞬间误触发投掷
                if (user instanceof Player player) {
                    player.getCooldowns().addCooldown(this, 40);
                }
                user.stopUsingItem();
            }
        } else if (world instanceof ServerLevel serverWorld) {
            if (usedTicks == 60 || usedTicks == 120 || usedTicks == 170) {
                float pitch = 0.7f + (usedTicks / 200.0f) * 0.9f;
                serverWorld.playSound(null, user.getX(), user.getY(), user.getZ(),
                        SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.2f, pitch);
            }
            // 长按右键满 10 秒（200 ticks），触发终极技并自动取消右键状态 + 施加冷却防止误投掷
            if (usedTicks >= ULTIMATE_CHARGE_TICKS && user instanceof Player player) {
                player.getCooldowns().addCooldown(this, 40);
                triggerUltimate(serverWorld, player);
                player.stopUsingItem();
            }
        }
    }

    @Override
    public void releaseUsing(ItemStack stack, Level world, LivingEntity user, int remainingUseTicks) {
        if (!(user instanceof Player player)) {
            return;
        }
        // 刚释放完终极技处于冷却中，禁止触发投掷
        if (player.getCooldowns().isOnCooldown(this)) {
            return;
        }
        int usedTicks = this.getUseDuration(stack) - remainingUseTicks;
        // 达到或超过 10 秒时已触发终极技，不再投掷
        if (usedTicks < MIN_THROW_TICKS || usedTicks >= ULTIMATE_CHARGE_TICKS) {
            return;
        }

        if (!world.isClientSide() && world instanceof ServerLevel serverWorld) {
            ItemStack spearCopy = stack.copy();
            ThrownGungnirEntity thrown = new ThrownGungnirEntity(serverWorld, player, spearCopy);
            Vec3 look = player.getViewVector(1.0f).normalize();
            Vec3 spawnPos = player.getEyePosition().add(look.scale(0.8));
            thrown.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
            // 速度：每秒 5 格方块 = 0.25 格/tick
            thrown.launch(look);
            serverWorld.addFreshEntity(thrown);

            // 标记投掷者在投掷期间继续享有“完美魔神”保护
            GungnirProtection.markThrower(player.getUUID());

            // 从玩家手中暂时移出，爆炸结束后归还
            stack.setCount(0);

            serverWorld.playSound(null, player.getX(), player.getY(), player.getZ(),
                    ModSounds.MAGIC_THROW, SoundSource.PLAYERS, 2.2f, 1.0f);
            serverWorld.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS, 1.1f, 0.85f);
        }
    }

    private void triggerUltimate(ServerLevel world, Player player) {
        // 避免同一玩家同时叠加多个终极技实体
        List<WorldRiftEntity> existing = world.getEntitiesOfClass(
                WorldRiftEntity.class,
                player.getBoundingBox().inflate(256.0),
                e -> player.getUUID().equals(e.getOwnerUuid())
        );
        if (!existing.isEmpty()) {
            return;
        }
        boolean restoreMode = WorldPhaseManager.isWorldVoid(world);
        WorldRiftEntity rift = new WorldRiftEntity(world, player, restoreMode);
        world.addFreshEntity(rift);
        if (restoreMode) {
            player.displayClientMessage(RainbowTextUtil.flowing("✦ 相位重塑 · 世界归还 ✦", RainbowTextUtil.GOD_GOLD_PALETTE, 1.4f, true, false), true);
            world.playSound(null, player.getX(), player.getY(), player.getZ(),
                    ModSounds.WORLD_RESTORE, SoundSource.PLAYERS, 3.5f, 1.0f);
        } else {
            player.displayClientMessage(RainbowTextUtil.flowing("✦ 主神之枪 · 相位终焉 ✦", RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.4f, true, false), true);
            world.playSound(null, player.getX(), player.getY(), player.getZ(),
                    ModSounds.PHASE_DESTROY, SoundSource.PLAYERS, 3.5f, 1.0f);
        }
    }
}
