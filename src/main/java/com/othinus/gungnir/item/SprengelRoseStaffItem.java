package com.othinus.gungnir.item;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.magic.PlayerMagicData;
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

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 蔷薇十字 · 安娜·施普伦格尔（Anna Sprengel）灵装 —— 「幻灭致死 · 蔷薇十字纹章」：
 * 位阶相当于黄金黎明创始者马瑟斯的异常超绝者（仅限创造模式/指令，生存不可合成）。
 * - 短按 / [Z]：「构造杀手 (Structure Breaker)」五道无视物质空间斩击（38 格，230 同阶穿透真伤）；
 * - 潜行+右键 / [Shift+Z]：「重力杀手 & 黑之卵隐身」操纵重力碾压甩飞敌群，并以「黑之卵」扰乱五感隐蔽自身、满血净化；
 * - [N] 终极大招 / 手持长按 2.5s：「幻灭致死」无需咏唱与魔法阵，凭空燃起染黑抹消空间的太古烈焰（36 格 560 同阶穿透真伤）。
 */
public class SprengelRoseStaffItem extends Item {

    private static final int CHARGE_TICKS = 50;

    public SprengelRoseStaffItem() {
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
            castGravityAndCoin(sp);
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
            castMortalDisillusion(sp);
        }
    }

    @Override
    public void onStoppedUsing(ItemStack stack, World world, LivingEntity user, int remainingUseTicks) {
        if (world.isClient() || !(user instanceof ServerPlayerEntity sp)) return;
        if (sp.getItemCooldownManager().isCoolingDown(this)) return;
        int used = getMaxUseTime(stack) - remainingUseTicks;
        if (used < CHARGE_TICKS) {
            castStructureBreaker(sp);
        }
    }

    public void castStructureBreaker(ServerPlayerEntity sp) {
        if (sp.getItemCooldownManager().isCoolingDown(this)) return;
        if (!PlayerMagicData.consumeMana(sp, 120f)) return;
        ServerWorld sw = sp.getServerWorld();

        MagicCastEffectEntity.spawn(sw, sp.getPos(), sp.getYaw(), 2, MagicCastEffectEntity.COLOR_FIRE);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 2.4f, 0.5f);

        Vec3d eye = sp.getEyePos();
        Vec3d dir = sp.getRotationVec(1.0f).normalize();
        Set<Entity> hit = new HashSet<>();
        for (int i = 1; i <= 38; i++) {
            Vec3d p = eye.add(dir.multiply(i));
            if (i % 3 == 0) {
                sw.spawnParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y, p.z, 2, 0.7, 0.5, 0.7, 0);
                sw.spawnParticles(ParticleTypes.CRIMSON_SPORE, p.x, p.y, p.z, 5, 0.4, 0.4, 0.4, 0.04);
            }
            Box box = new Box(p.x - 2.2, p.y - 2.0, p.z - 2.2, p.x + 2.2, p.y + 2.0, p.z + 2.2);
            for (Entity e : sw.getOtherEntities(sp, box)) {
                if (e instanceof LivingEntity living && hit.add(living) && !GungnirProtection.hasGungnir(living)) {
                    TranscendentHelper.dealTranscendentDamage(sw, sp, living, 230.0f);
                }
            }
        }
        sp.sendMessage(RainbowTextUtil.flowing("✿ 构造杀手 ✿", RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.4f, true, false), true);
        sp.getItemCooldownManager().set(this, 28);
    }

    public void castGravityAndCoin(ServerPlayerEntity sp) {
        if (sp.getItemCooldownManager().isCoolingDown(this)) return;
        if (!PlayerMagicData.consumeMana(sp, 130f)) return;
        ServerWorld sw = sp.getServerWorld();

        sp.clearStatusEffects();
        sp.setHealth(sp.getMaxHealth());
        sp.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY, 160, 0));
        sp.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 160, 3));
        sp.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 200, 3));

        MagicCastEffectEntity.spawn(sw, sp.getPos(), sp.getYaw(), 2, MagicCastEffectEntity.COLOR_COSMIC);
        sw.spawnParticles(ParticleTypes.LARGE_SMOKE, sp.getX(), sp.getY() + 1.0, sp.getZ(), 50, 1.5, 1.2, 1.5, 0.05);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_CIRCLE, SoundCategory.PLAYERS, 2.2f, 1.1f);

        Box box = sp.getBoundingBox().expand(16.0);
        for (Entity e : sw.getOtherEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                TranscendentHelper.dealTranscendentDamage(sw, sp, living, 145.0f);
                living.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 100, 0));
                Vec3d out = living.getPos().subtract(sp.getPos()).normalize().multiply(2.4);
                living.addVelocity(out.x, 1.15, out.z);
            }
        }
        sp.sendMessage(RainbowTextUtil.flowing("✿ 重力杀手 · 黑之卵 ✿", RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.4f, true, false), true);
        sp.getItemCooldownManager().set(this, 60);
    }

    public void castMortalDisillusion(ServerPlayerEntity sp) {
        if (sp.getItemCooldownManager().isCoolingDown(this)) return;
        if (!PlayerMagicData.consumeMana(sp, 320f)) return;
        ServerWorld sw = sp.getServerWorld();

        Vec3d target = sp.raycast(36.0, 0.0f, false).getPos();
        // 幻灭致死：无需魔法阵，凭空绽放染黑空间的太古红黑烈焰！
        sw.spawnParticles(ParticleTypes.LARGE_SMOKE, target.x, target.y + 3.0, target.z, 220, 12.0, 6.0, 12.0, 0.12);
        sw.spawnParticles(ParticleTypes.FLAME, target.x, target.y + 2.0, target.z, 240, 12.0, 5.0, 12.0, 0.22);
        sw.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME, target.x, target.y + 2.5, target.z, 120, 10.0, 4.0, 10.0, 0.16);
        sw.playSound(null, target.x, target.y, target.z, ModSounds.PHASE_DESTROY, SoundCategory.PLAYERS, 3.8f, 0.75f);

        Box box = new Box(target.x - 36, target.y - 14, target.z - 36, target.x + 36, target.y + 22, target.z + 36);
        for (Entity e : sw.getOtherEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                if (living.squaredDistanceTo(target) > 36.0 * 36.0) continue;
                living.setOnFireFor(14);
                TranscendentHelper.dealTranscendentDamage(sw, sp, living, 560.0f);
            }
        }
        sp.sendMessage(RainbowTextUtil.rainbow("✿ 幻灭致死 ✿", 1.6f, true), true);
        sp.getItemCooldownManager().set(this, 140);
    }

    @Override
    public Text getName(ItemStack stack) {
        return RainbowTextUtil.flowing("安娜·施普伦格尔 · 幻灭致死", RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.45f, true, false);
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(Text.literal("蔷薇十字第一圣堂 · 安娜·施普伦格尔（同阶马瑟斯）").formatted(Formatting.RED));
        tooltip.add(Text.literal("短按 / [Z]：「构造杀手」五道无视物质空间斩击").formatted(Formatting.GOLD));
        tooltip.add(Text.literal("潜行+右键 / [Shift+Z]：「重力杀手 & 黑之卵」重压甩飞敌群并扰乱五感隐身庇护").formatted(Formatting.YELLOW));
        tooltip.add(Text.literal("[N] 大招 / 长按 2.5s：「幻灭致死」染黑并抹消空间的太古魔焰").formatted(Formatting.LIGHT_PURPLE));
        tooltip.add(Text.literal("※ 仅限创造模式/指令获取，生存不可合成 | 可装入「魔导核心匣」[K]").formatted(Formatting.GRAY));
    }
}
