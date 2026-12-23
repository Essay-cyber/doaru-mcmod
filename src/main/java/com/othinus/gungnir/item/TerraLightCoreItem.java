package com.othinus.gungnir.item;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import net.minecraft.client.item.TooltipContext;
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
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 罗马正教暗部 · 神之右席「左方之地（Terra of the Left）」核心：
 * 「光之处刑（Execution of Light）」——任意设定事物上下位优先次序！
 * - 右键 / [Z]：将光刃设为上位、目标护甲设为下位，射出 32 格无视护甲直线穿透处刑光刃（88 点真伤）；
 * - 潜行+右键 / [Shift+Z]：将自身设为「上位」5 秒（抗性提升 V 绝对防御），还原单目标切换限制。
 */
public class TerraLightCoreItem extends Item {

    public TerraLightCoreItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient()) return TypedActionResult.success(stack);
        ServerPlayerEntity sp = (ServerPlayerEntity) user;
        if (sp.isSneaking()) {
            castPriorityDefense(sp);
        } else {
            castLightExecutionBlade(sp);
        }
        return TypedActionResult.success(stack);
    }

    public void castLightExecutionBlade(ServerPlayerEntity sp) {
        if (!PlayerMagicData.consumeMana(sp, 95f)) return;
        ServerWorld sw = sp.getServerWorld();
        PlayerMagicData.unlockChristianTier(sp, 3);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_CH_RIGHT_SEAT);

        MagicCastEffectEntity.spawn(sw, sp.getPos(), sp.getYaw(), 3, MagicCastEffectEntity.COLOR_GOLD);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_BEAM, SoundCategory.PLAYERS, 2.2f, 1.35f);

        Vec3d start = sp.getEyePos();
        Vec3d dir = sp.getRotationVec(1.0f).normalize();
        Set<Entity> hit = new HashSet<>();
        for (int i = 1; i <= 32; i++) {
            Vec3d p = start.add(dir.multiply(i));
            sw.spawnParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 3, 0.12, 0.12, 0.12, 0.01);
            Box box = new Box(p.x - 1.5, p.y - 1.5, p.z - 1.5, p.x + 1.5, p.y + 1.5, p.z + 1.5);
            for (Entity e : sw.getOtherEntities(sp, box)) {
                if (e instanceof LivingEntity living && hit.add(living) && !GungnirProtection.hasGungnir(living)) {
                    living.hurtTime = 0;
                    living.damage(sw.getDamageSources().outOfWorld(), 88.0f);
                }
            }
        }
        sp.getItemCooldownManager().set(this, 34);
    }

    public void castPriorityDefense(ServerPlayerEntity sp) {
        if (!PlayerMagicData.consumeMana(sp, 110f)) return;
        ServerWorld sw = sp.getServerWorld();
        PlayerMagicData.unlockChristianTier(sp, 3);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_CH_RIGHT_SEAT);

        // 5 秒（100 ticks）绝对上位防御
        sp.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 100, 4));
        sp.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 100, 0));
        MagicCastEffectEntity.spawn(sw, sp.getPos(), sp.getYaw(), 2, MagicCastEffectEntity.COLOR_GOLD);
        sw.spawnParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.0, sp.getZ(), 50, 1.5, 1.5, 1.5, 0.08);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_CIRCLE, SoundCategory.PLAYERS, 2.0f, 1.25f);
        sp.sendMessage(RainbowTextUtil.flowing("✟ 光之处刑 · 自我上位 ✟",
                RainbowTextUtil.GOD_GOLD_PALETTE, 1.4f, true, false), true);
        sp.getItemCooldownManager().set(this, 180);
    }

    @Override
    public Text getName(ItemStack stack) {
        return RainbowTextUtil.flowing("神之右席 · 左方之地 (光之处刑)", RainbowTextUtil.GOD_GOLD_PALETTE, 1.3f, true, false);
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(Text.literal("罗马正教暗部 · 神之右席「左方之地 (Terra)」").formatted(Formatting.GOLD));
        tooltip.add(Text.literal("右键 / [Z]：上下位裁定光刃，32 格无视护甲穿透切割 (88 真伤，耗魔 95)").formatted(Formatting.YELLOW));
        tooltip.add(Text.literal("潜行+右键 / [Shift+Z]：自我上位绝对防御，5 秒抗性 V (耗魔 110)").formatted(Formatting.AQUA));
        tooltip.add(Text.literal("※ 可装入「魔导核心匣」[K] | 升华伯利恒之星必备媒介").formatted(Formatting.GRAY));
    }
}
