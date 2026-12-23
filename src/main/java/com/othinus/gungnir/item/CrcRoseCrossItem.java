package com.othinus.gungnir.item;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.entity.RosicrucianDomainEntity;
import com.othinus.gungnir.magic.TranscendentHelper;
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
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Rarity;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 蔷薇十字传说祖师 · CRC（克里斯蒂安·罗森克鲁兹）灵装 —— 「蔷薇黄金十字架 · 七墙之墓」：
 * 长达一米以上的纯 3D 立体黄金十字架缠绕鲜红蔷薇，仅次于完美魔神的顶级超绝者（仅限创造模式/指令，生存不可合成）：
 * - 被动：「七墙之墓」近乎无穷防御（免疫一切常规与低阶伤害，仅同等位阶强者与魔神可伤）；
 * - 短按 / [Z]：「无咏唱碳元素操作」零延迟全方位齐射膨胀钻石碳弹（近乎无穷伤害，秒杀非完美魔神）；
 * - 潜行+右键 / [Shift+Z]：「变革烧瓶 & 水蒸气」清除负面满血、8 秒薛定谔水蒸气隐匿并将周围攻击合成为无限光反击；
 * - [N] 终极大招 / 手持长按 2.5s：「假地狱相位 & 78 张塔罗无限光 (Ain Soph Aur)」展开研钵假地狱与 78 塔罗圆环！
 */
public class CrcRoseCrossItem extends Item {

    private static final int CHARGE_TICKS = 50;

    public CrcRoseCrossItem() {
        super(new Settings().maxCount(1).rarity(Rarity.EPIC).fireproof());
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
    public int getMaxUseTime(ItemStack stack) {
        return 72000;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient()) {
            if (!user.isSneaking()) user.setCurrentHand(hand);
            return TypedActionResult.consume(stack);
        }
        ServerPlayerEntity sp = (ServerPlayerEntity) user;
        if (sp.isSneaking()) {
            castTransformationAndSteam(sp);
            return TypedActionResult.success(stack);
        }
        sp.setCurrentHand(hand);
        return TypedActionResult.consume(stack);
    }

    @Override
    public void usageTick(World world, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        if (!(user instanceof ServerPlayerEntity sp)) return;
        int used = getMaxUseTime(stack) - remainingUseTicks;
        if (used >= CHARGE_TICKS) {
            sp.clearActiveItem();
            castFakeHellTarotUltimate(sp);
        }
    }

    @Override
    public void onStoppedUsing(ItemStack stack, World world, LivingEntity user, int remainingUseTicks) {
        if (world.isClient() || !(user instanceof ServerPlayerEntity sp)) return;
        if (sp.getItemCooldownManager().isCoolingDown(this)) return;
        int used = getMaxUseTime(stack) - remainingUseTicks;
        if (used < CHARGE_TICKS) {
            castCarbonBarrage(sp);
        }
    }

    /**
     * [Z] / 短按：无咏唱、无动作、无法捕捉的膨胀碳弹瞬杀！
     */
    public void castCarbonBarrage(ServerPlayerEntity sp) {
        if (sp.getItemCooldownManager().isCoolingDown(this)) return;
        ServerWorld sw = sp.getServerWorld();

        Vec3d target = sp.raycast(56.0, 0.0f, false).getPos();
        // 无需魔法阵，极速暗金钻石碳弹炸裂粒子
        sw.spawnParticles(ParticleTypes.CRIT, target.x, target.y + 1.2, target.z, 90, 4.5, 3.0, 4.5, 0.35);
        sw.spawnParticles(ParticleTypes.END_ROD, target.x, target.y + 1.5, target.z, 65, 4.0, 3.0, 4.0, 0.2);
        sw.playSound(null, target.x, target.y, target.z, SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.PLAYERS, 2.6f, 0.45f);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_THROW, SoundCategory.PLAYERS, 2.0f, 1.45f);

        Box box = new Box(target.x - 10, target.y - 5, target.z - 10, target.x + 10, target.y + 7, target.z + 10);
        for (Entity e : sw.getOtherEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                TranscendentHelper.dealTranscendentDamage(sw, sp, living, TranscendentHelper.NEAR_INFINITE_DAMAGE);
            }
        }
        sp.sendMessage(RainbowTextUtil.flowing("✿ 碳元素操作 · 膨胀碳弹 ✿", RainbowTextUtil.GOD_GOLD_PALETTE, 1.5f, true, false), true);
        sp.getItemCooldownManager().set(this, 22);
    }

    /**
     * [Shift+Z] / 潜行+右键：变革烧瓶 & 水蒸气（薛定谔隐匿 + Ain Soph Aur 合成反击）。
     */
    public void castTransformationAndSteam(ServerPlayerEntity sp) {
        if (sp.getItemCooldownManager().isCoolingDown(this)) return;
        ServerWorld sw = sp.getServerWorld();

        sp.clearStatusEffects();
        sp.setHealth(sp.getMaxHealth());
        sp.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY, 160, 0));
        sp.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 160, 3));

        MagicCastEffectEntity.spawn(sw, sp.getPos(), sp.getYaw(), 2, MagicCastEffectEntity.COLOR_GOLD);
        sw.spawnParticles(ParticleTypes.CLOUD, sp.getX(), sp.getY() + 1.2, sp.getZ(), 140, 5.0, 2.5, 5.0, 0.08);
        sw.spawnParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.2, sp.getZ(), 80, 5.0, 2.5, 5.0, 0.14);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.PLAYERS, 2.2f, 0.8f);

        Box box = sp.getBoundingBox().expand(22.0);
        for (Entity e : sw.getOtherEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                TranscendentHelper.dealTranscendentDamage(sw, sp, living, TranscendentHelper.NEAR_INFINITE_DAMAGE);
            }
        }
        sp.sendMessage(RainbowTextUtil.flowing("✿ 变革 · 水蒸气 ✿", RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.45f, true, false), true);
        sp.getItemCooldownManager().set(this, 45);
    }

    /**
     * [N] 终极大招 / 手持长按 2.5 秒：假地狱相位 & 78 张塔罗无限光 (Ain Soph Aur)！
     */
    public void castFakeHellTarotUltimate(ServerPlayerEntity sp) {
        if (sp.getItemCooldownManager().isCoolingDown(this)) return;
        ServerWorld sw = sp.getServerWorld();

        Vec3d target = sp.raycast(34.0, 0.0f, false).getPos();
        RosicrucianDomainEntity.spawn(sw, sp, target, RosicrucianDomainEntity.MODE_CRC);

        sp.sendMessage(RainbowTextUtil.rainbow("✿ 假地狱 · 78张塔罗无限光 ✿", 1.7f, true), true);
        sp.getItemCooldownManager().set(this, 100);
    }

    @Override
    public Text getName(ItemStack stack) {
        return RainbowTextUtil.flowing("CRC · 蔷薇黄金十字架 (七墙之墓)", RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.6f, true, false);
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(RainbowTextUtil.flowing("✿ 蔷薇十字传说祖师 · 仅次于完美魔神的顶级超绝者 ✿", RainbowTextUtil.GOD_GOLD_PALETTE, 1.3f, true, false));
        tooltip.add(Text.literal("被动：「七墙之墓」近乎无穷防御（仅同等位阶强者与魔神可伤）").formatted(Formatting.AQUA));
        tooltip.add(Text.literal("短按 / [Z]：「碳元素操作」零延迟膨胀碳弹（近乎无穷伤害秒杀非完美魔神）").formatted(Formatting.GOLD));
        tooltip.add(Text.literal("潜行+右键 / [Shift+Z]：「变革烧瓶 & 水蒸气」净化满血、薛定谔隐匿与无限光反击").formatted(Formatting.YELLOW));
        tooltip.add(Text.literal("[N] 大招 / 长按 2.5s：「假地狱 & 78张塔罗无限光」展开假地狱相位与无限光裁决").formatted(Formatting.RED));
        tooltip.add(Text.literal("※ 仅限创造模式/指令获取，生存不可合成 | 可装入「魔导核心匣」[K]").formatted(Formatting.GRAY));
    }
}
