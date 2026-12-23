package com.othinus.gungnir.item;

import com.othinus.gungnir.util.RainbowTextUtil;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * 埃及神话 · 奈芙蒂斯集合体权能具现 —— 「卡诺匹斯存在备份罐（Canopic Backup Vessel）」：
 * 还原原著两大独有集合体特性：
 * 1. 古埃及“内脏另存”存在备份（右键刻录 99% 备份锚点；潜行+右键发动「集合体转移·存在重构」跨维度瞬移回归锚点）；
 * 2. 新约14「1% 粒子化重构」（右键任意生物/玩家，将微粒化肉体融入其体内，瞬间满血恢复、清除所有负面状态并赐予 60 秒强力守护）。
 */
public class CanopicBackupVesselItem extends Item {

    private static final String KEY_HAS_ANCHOR = "HasAnchor";
    private static final String KEY_DIM = "AnchorDim";
    private static final String KEY_X = "AnchorX";
    private static final String KEY_Y = "AnchorY";
    private static final String KEY_Z = "AnchorZ";
    private static final String KEY_YAW = "AnchorYaw";
    private static final String KEY_PITCH = "AnchorPitch";

    public static final int[] CANOPIC_PALETTE = {0xFECA57, 0x00D2D3, 0xF5F6FA, 0xFF9F43};

    public CanopicBackupVesselItem() {
        super(new Settings().maxCount(1).rarity(Rarity.EPIC).fireproof());
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        NbtCompound nbt = stack.getNbt();
        return nbt != null && nbt.getBoolean(KEY_HAS_ANCHOR);
    }

    /**
     * 右键任意生物/队友：「1% 粒子化重构」——满血治愈 + 清除负面状态 + 60 秒抗性提升与伤害吸收。
     */
    @Override
    public ActionResult useOnEntity(ItemStack stack, PlayerEntity user, LivingEntity entity, Hand hand) {
        if (user.getWorld().isClient()) {
            return ActionResult.SUCCESS;
        }
        if (!(user instanceof ServerPlayerEntity sp)) {
            return ActionResult.PASS;
        }
        ServerWorld sw = sp.getServerWorld();

        // 清除目标全部负面状态
        List<StatusEffect> harmful = new ArrayList<>();
        for (StatusEffectInstance inst : entity.getStatusEffects()) {
            if (!inst.getEffectType().isBeneficial()) {
                harmful.add(inst.getEffectType());
            }
        }
        for (StatusEffect eff : harmful) {
            entity.removeStatusEffect(eff);
        }

        entity.setHealth(entity.getMaxHealth());
        entity.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 1200, 3));
        entity.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 1200, 3));
        entity.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 600, 2));

        sw.spawnParticles(ParticleTypes.END_ROD,
                entity.getX(), entity.getY() + entity.getHeight() * 0.6, entity.getZ(),
                36, 0.5, 0.7, 0.5, 0.08);
        sw.spawnParticles(ParticleTypes.GLOW,
                entity.getX(), entity.getY() + entity.getHeight() * 0.5, entity.getZ(),
                24, 0.4, 0.5, 0.4, 0.04);
        sw.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 1.8f, 1.3f);

        sp.sendMessage(RainbowTextUtil.flowing("◈ 1% 粒子化重构 · 生命补完 ◈", CANOPIC_PALETTE, 1.45f, true, false), true);
        sp.getItemCooldownManager().set(this, 20);
        return ActionResult.SUCCESS;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient() || !(user instanceof ServerPlayerEntity sp)) {
            return TypedActionResult.success(stack);
        }
        if (sp.getItemCooldownManager().isCoolingDown(this)) {
            return TypedActionResult.fail(stack);
        }

        ServerWorld sw = sp.getServerWorld();
        if (sp.isSneaking()) {
            // 潜行+右键：集合体转移·存在重构（跨维度回归 99% 备份锚点）
            NbtCompound nbt = stack.getNbt();
            if (nbt == null || !nbt.getBoolean(KEY_HAS_ANCHOR)) {
                sp.sendMessage(Text.literal("✦ 尚未刻录集合体备份锚点（请先直接右键刻录） ✦").formatted(Formatting.GRAY), true);
                return TypedActionResult.fail(stack);
            }

            Identifier dimId = new Identifier(nbt.getString(KEY_DIM));
            RegistryKey<World> dimKey = RegistryKey.of(RegistryKeys.WORLD, dimId);
            MinecraftServer server = sw.getServer();
            ServerWorld targetWorld = server.getWorld(dimKey);
            if (targetWorld == null) targetWorld = sw;

            double tx = nbt.getDouble(KEY_X);
            double ty = nbt.getDouble(KEY_Y);
            double tz = nbt.getDouble(KEY_Z);
            float yaw = nbt.getFloat(KEY_YAW);
            float pitch = nbt.getFloat(KEY_PITCH);

            // 出发点粒子化消散
            sw.spawnParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.0, sp.getZ(), 40, 0.5, 0.9, 0.5, 0.12);
            sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 1.5f, 1.2f);

            sp.teleport(targetWorld, tx, ty, tz, yaw, pitch);
            sp.fallDistance = 0f;
            sp.setHealth(sp.getMaxHealth());

            // 落点粒子化重构显现
            targetWorld.spawnParticles(ParticleTypes.END_ROD, tx, ty + 1.0, tz, 48, 0.6, 1.0, 0.6, 0.10);
            targetWorld.spawnParticles(ParticleTypes.GLOW, tx, ty + 1.0, tz, 30, 0.5, 0.8, 0.5, 0.06);
            targetWorld.playSound(null, tx, ty, tz, SoundEvents.BLOCK_BEACON_ACTIVATE, SoundCategory.PLAYERS, 1.6f, 1.4f);

            sp.sendMessage(RainbowTextUtil.flowing("◈ 集合体转移 · 存在重构 ◈", CANOPIC_PALETTE, 1.5f, true, false), true);
            sp.getItemCooldownManager().set(this, 20);
            return TypedActionResult.success(stack);
        } else {
            // 直接右键：刻录 99% 存在备份锚点
            NbtCompound nbt = stack.getOrCreateNbt();
            nbt.putBoolean(KEY_HAS_ANCHOR, true);
            nbt.putString(KEY_DIM, sw.getRegistryKey().getValue().toString());
            nbt.putDouble(KEY_X, sp.getX());
            nbt.putDouble(KEY_Y, sp.getY());
            nbt.putDouble(KEY_Z, sp.getZ());
            nbt.putFloat(KEY_YAW, sp.getYaw());
            nbt.putFloat(KEY_PITCH, sp.getPitch());

            sw.spawnParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.0, sp.getZ(), 32, 0.4, 0.8, 0.4, 0.06);
            sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.BLOCK_RESPAWN_ANCHOR_SET_SPAWN, SoundCategory.PLAYERS, 1.4f, 1.35f);
            sp.sendMessage(RainbowTextUtil.flowing("◈ 99% 存在备份锚点已刻录 ◈", CANOPIC_PALETTE, 1.45f, true, false), true);
            sp.getItemCooldownManager().set(this, 15);
            return TypedActionResult.success(stack);
        }
    }

    @Override
    public Text getName(ItemStack stack) {
        return RainbowTextUtil.flowing("奈芙蒂斯 · 卡诺匹斯存在备份罐", CANOPIC_PALETTE, 1.4f, true, false);
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(RainbowTextUtil.rainbow("✦ 古埃及木乃伊“内脏另存” · 集合体分裂与重构 ✦", 1.3f, true));
        NbtCompound nbt = stack.getNbt();
        if (nbt != null && nbt.getBoolean(KEY_HAS_ANCHOR)) {
            tooltip.add(Text.literal(String.format("已刻录锚点：(%.1f, %.1f, %.1f)",
                    nbt.getDouble(KEY_X), nbt.getDouble(KEY_Y), nbt.getDouble(KEY_Z))).formatted(Formatting.AQUA));
        } else {
            tooltip.add(Text.literal("当前状态：未刻录存在备份锚点").formatted(Formatting.GRAY));
        }
        tooltip.add(Text.literal("右键：在当前位置刻录 99% 集合体存在备份锚点").formatted(Formatting.YELLOW));
        tooltip.add(Text.literal("潜行+右键：【存在重构】跨维度粒子化瞬移回归备份锚点").formatted(Formatting.AQUA));
        tooltip.add(Text.literal("右键任意生物：【1% 粒子化重构】满血治愈、清除负面并赐予 60 秒守护").formatted(Formatting.GREEN));
        tooltip.add(Text.literal("※ 仅限创造模式/指令获取，生存不可获得").formatted(Formatting.GRAY));
    }
}
