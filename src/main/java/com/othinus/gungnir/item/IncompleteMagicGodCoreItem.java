package com.othinus.gungnir.item;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.Rarity;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 不完全魔神核心（半步魔神 / 50% 魔神）：
 * - 持有即踏足「半步魔神」境界：最大魔力 2000，90% 常规伤害减免，但可被【A.A.A. 对魔术式驱动铠】破防击杀！
 * - 右键催动「50% 无限可能性」：成功则爆发毁灭级相位冲击并满血恢复；失败则遭受魔术反噬！
 */
public class IncompleteMagicGodCoreItem extends Item {

    public IncompleteMagicGodCoreItem() {
        super(new Settings().maxCount(1).fireproof().rarity(Rarity.EPIC));
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return true;
    }

    @Override
    public Text getName(ItemStack stack) {
        return RainbowTextUtil.flowing("不完全魔神核心 (半步魔神)", RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.4f, true, false);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!world.isClient() && user instanceof ServerPlayerEntity sp) {
            if (!PlayerMagicData.consumeMana(sp, 120f)) {
                return TypedActionResult.fail(stack);
            }
            ServerWorld sw = sp.getServerWorld();
            boolean success = sw.random.nextBoolean(); // 严格 50% 成功 / 50% 失败！

            if (success) {
                sp.setHealth(sp.getMaxHealth());
                MagicCastEffectEntity.spawn(sw, sp.getPos(), sp.getYaw(), 4, MagicCastEffectEntity.COLOR_COSMIC);
                sp.sendMessage(RainbowTextUtil.flowing("✦ 50% 可能性判定：成功！北欧相位冲击爆发 ✦",
                        RainbowTextUtil.GOD_GOLD_PALETTE, 1.5f, true, false), true);
                sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_BEAM, SoundCategory.PLAYERS, 2.5f, 1.0f);
                sw.spawnParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.0, sp.getZ(), 120, 8.0, 4.0, 8.0, 0.25);

                Box box = sp.getBoundingBox().expand(20.0);
                for (Entity e : sw.getOtherEntities(sp, box)) {
                    if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                        living.hurtTime = 0;
                        living.damage(sw.getDamageSources().playerAttack(sp), 160.0f);
                    }
                }
            } else {
                sp.sendMessage(RainbowTextUtil.flowing("✖ 50% 可能性判定：失败！不完全魔神之力发生反噬 ✖",
                        RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.5f, true, false), true);
                sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.ENTITY_WITHER_HURT, SoundCategory.PLAYERS, 1.8f, 0.6f);
                sw.spawnParticles(ParticleTypes.LARGE_SMOKE, sp.getX(), sp.getY() + 1.0, sp.getZ(), 45, 2.0, 1.5, 2.0, 0.08);
                if (sp.getHealth() > 4.5f) {
                    sp.setHealth(sp.getHealth() - 4.0f);
                }
            }
            sp.getItemCooldownManager().set(this, 45);
        }
        return TypedActionResult.success(stack, world.isClient());
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(RainbowTextUtil.shimmer("「半步魔神 — 尚未固定为百之百的无限可能性」", RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.0f, false));
        tooltip.add(Text.literal("§d【被动】§f最大魔力提升至 2000，常规伤害减免 90%"));
        tooltip.add(Text.literal("§c【弱点】§f无法抵御「A.A.A. 对魔术式驱动铠」的穿透抹杀武装"));
        tooltip.add(Text.literal("§e【右键·消耗120魔力】§f发动 50% 可能性判定（成功：20格毁灭冲击+满血；失败：魔术反噬）"));
        tooltip.add(Text.literal("§6【终极晋升】§f携此核心在灵脉交汇点的「世界树仪式祭坛」可铸就主神之枪！"));
    }
}
