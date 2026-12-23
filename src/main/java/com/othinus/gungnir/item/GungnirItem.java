package com.othinus.gungnir.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.ThrownGungnirEntity;
import com.othinus.gungnir.entity.WorldRiftEntity;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import com.othinus.gungnir.util.WorldPhaseManager;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.Rarity;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 主神之枪（Gungnir）——源自《魔法禁书目录 新约》魔神欧提努斯的绝对之枪。
 */
public class GungnirItem extends Item {

    public static final int ULTIMATE_CHARGE_TICKS = 200; // 长按右键 10 秒（200 ticks）触发世界撕裂终极技
    public static final int MIN_THROW_TICKS = 6;         // 至少长按 0.3 秒松开才投掷

    private final Multimap<EntityAttribute, EntityAttributeModifier> attributeModifiers;

    public GungnirItem() {
        super(new Settings()
                .maxCount(1)
                .fireproof()
                .rarity(Rarity.EPIC));
        ImmutableMultimap.Builder<EntityAttribute, EntityAttributeModifier> builder = ImmutableMultimap.builder();
        builder.put(
                EntityAttributes.GENERIC_ATTACK_DAMAGE,
                new EntityAttributeModifier(ATTACK_DAMAGE_MODIFIER_ID, "Gungnir Infinite Damage",
                        Double.POSITIVE_INFINITY, EntityAttributeModifier.Operation.ADDITION)
        );
        builder.put(
                EntityAttributes.GENERIC_ATTACK_SPEED,
                new EntityAttributeModifier(ATTACK_SPEED_MODIFIER_ID, "Gungnir Attack Speed",
                        -2.0, EntityAttributeModifier.Operation.ADDITION)
        );
        this.attributeModifiers = builder.build();
    }

    @Override
    public Multimap<EntityAttribute, EntityAttributeModifier> getAttributeModifiers(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAINHAND ? this.attributeModifiers : super.getAttributeModifiers(slot);
    }

    @Override
    public Text getName() {
        return RainbowTextUtil.rainbow("主神之枪", 1.8f, true);
    }

    @Override
    public Text getName(ItemStack stack) {
        return RainbowTextUtil.rainbow("主神之枪", 1.8f, true);
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return true;
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(RainbowTextUtil.shimmer("「魔神·欧提努斯的绝对之枪 — Gungnir」", RainbowTextUtil.GOD_GOLD_PALETTE, 1.1f, false));
        tooltip.add(RainbowTextUtil.flowing("✦ 攻击伤害：∞（无视创造与无敌的绝对抹杀）", RainbowTextUtil.RAINBOW_PALETTE, 1.4f, true, false));
        tooltip.add(Text.empty());
        tooltip.add(RainbowTextUtil.shimmer("以世界树梣木之枝编织而成的神枪，", RainbowTextUtil.PHASE_COSMIC_PALETTE, 0.85f, true));
        tooltip.add(RainbowTextUtil.flowing("“投出即必中，必中即必杀，纵使被击落亦会回到掌中。”", RainbowTextUtil.GOD_GOLD_PALETTE, 0.9f, false, true));
        tooltip.add(RainbowTextUtil.breathing("“改写无数相位、重塑亿万世界——直至一切归于漆黑的虚无。”", RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 0.95f, true));
        tooltip.add(Text.empty());
        tooltip.add(RainbowTextUtil.flowing("【被动·完美魔神】", RainbowTextUtil.GOD_GOLD_PALETTE, 1.0f, true, false)
                .append(Text.literal(" 免疫一切伤害（含指令与虚空），获得创造飞行").styled(s -> s.withColor(0xE8E0FF))));
        tooltip.add(RainbowTextUtil.flowing("【左键·绝对抹杀】", RainbowTextUtil.RAINBOW_PALETTE, 1.1f, true, false)
                .append(Text.literal(" 无穷大伤害，抹杀含创造玩家在内的一切实体").styled(s -> s.withColor(0xE8E0FF))));
        tooltip.add(RainbowTextUtil.flowing("【右键蓄力松开】", RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.1f, true, false)
                .append(Text.literal(" 30格/秒投掷并撕裂时空，落地展开10格法阵→冲天激光→30格破坏爆炸归手").styled(s -> s.withColor(0xE8E0FF))));
        tooltip.add(RainbowTextUtil.flowing("【长按右键10秒】", RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.3f, true, false)
                .append(Text.literal(" 相位终焉/世界归还：撕裂世界化为虚空，再次发动可令世界完整归还").styled(s -> s.withColor(0xFFD6E0))));
        tooltip.add(RainbowTextUtil.breathing("※ 所有攻击手段均对另一位持有主神之枪的魔神无效", RainbowTextUtil.GOD_GOLD_PALETTE, 0.8f, true));
    }

    @Override
    public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        GungnirProtection.obliterate(target, attacker);
        return true;
    }

    @Override
    public UseAction getUseAction(ItemStack stack) {
        return UseAction.SPEAR;
    }

    @Override
    public int getMaxUseTime(ItemStack stack) {
        return 72000;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (user.getItemCooldownManager().isCoolingDown(this)) {
            return TypedActionResult.fail(stack);
        }
        user.setCurrentHand(hand);
        return TypedActionResult.consume(stack);
    }

    @Override
    public void usageTick(World world, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        int usedTicks = this.getMaxUseTime(stack) - remainingUseTicks;

        // 蓄力粒子与共鸣音效提示
        if (world.isClient()) {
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
                if (user instanceof PlayerEntity player) {
                    player.getItemCooldownManager().set(this, 40);
                }
                user.clearActiveItem();
            }
        } else if (world instanceof ServerWorld serverWorld) {
            if (usedTicks == 60 || usedTicks == 120 || usedTicks == 170) {
                float pitch = 0.7f + (usedTicks / 200.0f) * 0.9f;
                serverWorld.playSound(null, user.getX(), user.getY(), user.getZ(),
                        SoundEvents.BLOCK_BEACON_POWER_SELECT, SoundCategory.PLAYERS, 1.2f, pitch);
            }
            // 长按右键满 10 秒（200 ticks），触发终极技并自动取消右键状态 + 施加冷却防止误投掷
            if (usedTicks >= ULTIMATE_CHARGE_TICKS && user instanceof PlayerEntity player) {
                player.getItemCooldownManager().set(this, 40);
                triggerUltimate(serverWorld, player);
                player.clearActiveItem();
            }
        }
    }

    @Override
    public void onStoppedUsing(ItemStack stack, World world, LivingEntity user, int remainingUseTicks) {
        if (!(user instanceof PlayerEntity player)) {
            return;
        }
        // 刚释放完终极技处于冷却中，禁止触发投掷
        if (player.getItemCooldownManager().isCoolingDown(this)) {
            return;
        }
        int usedTicks = this.getMaxUseTime(stack) - remainingUseTicks;
        // 达到或超过 10 秒时已触发终极技，不再投掷
        if (usedTicks < MIN_THROW_TICKS || usedTicks >= ULTIMATE_CHARGE_TICKS) {
            return;
        }

        if (!world.isClient() && world instanceof ServerWorld serverWorld) {
            ItemStack spearCopy = stack.copy();
            ThrownGungnirEntity thrown = new ThrownGungnirEntity(serverWorld, player, spearCopy);
            Vec3d look = player.getRotationVec(1.0f).normalize();
            Vec3d spawnPos = player.getEyePos().add(look.multiply(0.8));
            thrown.setPosition(spawnPos.x, spawnPos.y, spawnPos.z);
            // 速度：每秒 5 格方块 = 0.25 格/tick
            thrown.launch(look);
            serverWorld.spawnEntity(thrown);

            // 标记投掷者在投掷期间继续享有“完美魔神”保护
            GungnirProtection.markThrower(player.getUuid());

            // 从玩家手中暂时移出，爆炸结束后归还
            stack.setCount(0);

            serverWorld.playSound(null, player.getX(), player.getY(), player.getZ(),
                    ModSounds.MAGIC_THROW, SoundCategory.PLAYERS, 2.2f, 1.0f);
            serverWorld.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ITEM_TRIDENT_THROW, SoundCategory.PLAYERS, 1.1f, 0.85f);
        }
    }

    private void triggerUltimate(ServerWorld world, PlayerEntity player) {
        // 避免同一玩家同时叠加多个终极技实体
        List<WorldRiftEntity> existing = world.getEntitiesByClass(
                WorldRiftEntity.class,
                player.getBoundingBox().expand(256.0),
                e -> player.getUuid().equals(e.getOwnerUuid())
        );
        if (!existing.isEmpty()) {
            return;
        }
        boolean restoreMode = WorldPhaseManager.isWorldVoid(world);
        WorldRiftEntity rift = new WorldRiftEntity(world, player, restoreMode);
        world.spawnEntity(rift);
        if (restoreMode) {
            player.sendMessage(RainbowTextUtil.flowing("✦ 相位重塑 · 世界归还 ✦", RainbowTextUtil.GOD_GOLD_PALETTE, 1.4f, true, false), true);
            world.playSound(null, player.getX(), player.getY(), player.getZ(),
                    ModSounds.WORLD_RESTORE, SoundCategory.PLAYERS, 3.5f, 1.0f);
        } else {
            player.sendMessage(RainbowTextUtil.flowing("✦ 主神之枪 · 相位终焉 ✦", RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.4f, true, false), true);
            world.playSound(null, player.getX(), player.getY(), player.getZ(),
                    ModSounds.PHASE_DESTROY, SoundCategory.PLAYERS, 3.5f, 1.0f);
        }
    }
}
