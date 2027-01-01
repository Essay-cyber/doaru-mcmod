package com.othinus.gungnir.item;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 罗马正教暗部 · 神之右席「左方之地（Terra of the Left）」核心：
 * 「光之处刑（Execution of Light）」——任意设定事物上下位优先次序！
 * - 右键 / [Z]：将光刃设为上位、目标护甲设为下位，射出 32 格无视护甲直线穿透处刑光刃（88 点真伤）；
 * - 潜行+右键 / [Shift+Z]：将自身设为「上位」5 秒（抗性提升 V 绝对防御），还原单目标切换限制。
 */
public class TerraLightCoreItem extends Item {

    public TerraLightCoreItem(Properties settings) {
        super(settings);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (world.isClientSide()) return InteractionResultHolder.success(stack);
        ServerPlayer sp = (ServerPlayer) user;
        if (sp.isShiftKeyDown()) {
            castPriorityDefense(sp);
        } else {
            castLightExecutionBlade(sp);
        }
        return InteractionResultHolder.success(stack);
    }

    public void castLightExecutionBlade(ServerPlayer sp) {
        if (!PlayerMagicData.consumeMana(sp, 95f)) return;
        ServerLevel sw = sp.serverLevel();
        PlayerMagicData.unlockChristianTier(sp, 3);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_CH_RIGHT_SEAT);

        MagicCastEffectEntity.spawn(sw, sp.position(), sp.getYRot(), 3, MagicCastEffectEntity.COLOR_GOLD);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_BEAM, SoundSource.PLAYERS, 2.2f, 1.35f);

        Vec3 start = sp.getEyePosition();
        Vec3 dir = sp.getViewVector(1.0f).normalize();
        Set<Entity> hit = new HashSet<>();
        for (int i = 1; i <= 32; i++) {
            Vec3 p = start.add(dir.scale(i));
            sw.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 3, 0.12, 0.12, 0.12, 0.01);
            AABB box = new AABB(p.x - 1.5, p.y - 1.5, p.z - 1.5, p.x + 1.5, p.y + 1.5, p.z + 1.5);
            for (Entity e : sw.getEntities(sp, box)) {
                if (e instanceof LivingEntity living && hit.add(living) && !GungnirProtection.hasGungnir(living)) {
                    living.hurtTime = 0;
                    living.invulnerableTime = 0;
                    living.hurt(sw.damageSources().fellOutOfWorld(), 88.0f);
                }
            }
        }
        sp.getCooldowns().addCooldown(this, 34);
    }

    public void castPriorityDefense(ServerPlayer sp) {
        if (!PlayerMagicData.consumeMana(sp, 110f)) return;
        ServerLevel sw = sp.serverLevel();
        PlayerMagicData.unlockChristianTier(sp, 3);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_CH_RIGHT_SEAT);

        // 5 秒（100 ticks）绝对上位防御
        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 4));
        sp.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0));
        MagicCastEffectEntity.spawn(sw, sp.position(), sp.getYRot(), 2, MagicCastEffectEntity.COLOR_GOLD);
        sw.sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.0, sp.getZ(), 50, 1.5, 1.5, 1.5, 0.08);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_CIRCLE, SoundSource.PLAYERS, 2.0f, 1.25f);
        sp.displayClientMessage(RainbowTextUtil.flowing("✟ 光之处刑 · 自我上位 ✟",
                RainbowTextUtil.GOD_GOLD_PALETTE, 1.4f, true, false), true);
        sp.getCooldowns().addCooldown(this, 180);
    }

    @Override
    public Component getName(ItemStack stack) {
        return RainbowTextUtil.flowing("神之右席 · 左方之地 (光之处刑)", RainbowTextUtil.GOD_GOLD_PALETTE, 1.3f, true, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level world, List<Component> tooltip, TooltipFlag context) {
        tooltip.add(Component.literal("罗马正教暗部 · 神之右席「左方之地 (Terra)」").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("右键 / [Z]：上下位裁定光刃，32 格无视护甲穿透切割 (88 真伤，耗魔 95)").withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.literal("潜行+右键 / [Shift+Z]：自我上位绝对防御，5 秒抗性 V (耗魔 110)").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("※ 可装入「魔导核心匣」[K] | 升华伯利恒之星必备媒介").withStyle(ChatFormatting.GRAY));
    }
}
