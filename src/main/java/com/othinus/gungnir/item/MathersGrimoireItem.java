package com.othinus.gungnir.item;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.entity.MathersRitualEntity;
import com.othinus.gungnir.magic.HalfMagicGodHelper;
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
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Rarity;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 黄金黎明双顶点之一（10°=1□ 至圣者，与亚雷斯塔同位阶）：
 * 黄金黎明创始者 · 麦奎恩·马瑟斯（S. L. MacGregor Mathers）——「四象秘仪圣典与布莱斯路秘宝」
 *
 * 核心宗师级玩法：
 * 1. 潜行+右键 / [Shift+Z]：在【火之莲花杖 / 水之阿布拉梅林圣杯 / 风之无形魔导剑 / 土之布莱斯路星币防壁】间切换，
 *    每次切换立即触发对应秘仪防壁/拆解增益！
 * 2. 短按右键 / [Z]：施放当前选定象征武器的满威能术式（140~210 真伤，可破半步魔神）；
 *    灵活切换并集齐 4 种元素印记 (火/水/风/土) 时，自动引爆「卡巴拉四元素合一 · 绝对拆解爆破」(+260 真伤)！
 * 3. [N] 终极大招 / 手持长按 2.5 秒：展开「布莱斯路的秘宝 · 四元素大融合与阿布拉梅林绝灭阵」！
 */
public class MathersGrimoireItem extends Item {

    private static final int CHARGE_TICKS = 50; // 2.5 秒

    // 玩家当前激活的四象征武器形态（0=火杖, 1=水杯, 2=风剑, 3=土盘）与四象共鸣印记（4 bits）
    private static final Map<UUID, Integer> ACTIVE_WEAPON = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> ELEMENT_RESONANCE_MASK = new ConcurrentHashMap<>();

    public MathersGrimoireItem() {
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
            cycleFourWeaponAndGuard(sp);
            return TypedActionResult.success(stack);
        }
        sp.setCurrentHand(hand);
        return TypedActionResult.consume(stack);
    }

    @Override
    public void usageTick(World world, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        if (!(user instanceof ServerPlayerEntity sp)) return;
        int used = getMaxUseTime(stack) - remainingUseTicks;
        if (used == 10) {
            sp.sendMessage(RainbowTextUtil.flowing("✡ 布莱斯路的秘宝 · 构筑中 ✡",
                    RainbowTextUtil.GOD_GOLD_PALETTE, 1.4f, true, false), true);
        }
        if (used >= CHARGE_TICKS) {
            sp.clearActiveItem();
            castBlytheRoadUltimate(sp);
        }
    }

    @Override
    public void onStoppedUsing(ItemStack stack, World world, LivingEntity user, int remainingUseTicks) {
        if (world.isClient() || !(user instanceof ServerPlayerEntity sp)) return;
        if (sp.getItemCooldownManager().isCoolingDown(this)) return;
        int used = getMaxUseTime(stack) - remainingUseTicks;
        if (used < CHARGE_TICKS) {
            castActiveFourWeapon(sp);
        }
    }

    /**
     * [Shift+Z] / 潜行+右键：切换四大象征武器并立即触发对应的防御/反制演算！
     */
    public void cycleFourWeaponAndGuard(ServerPlayerEntity sp) {
        ServerWorld sw = sp.getServerWorld();
        int next = (ACTIVE_WEAPON.getOrDefault(sp.getUuid(), 0) + 1) % 4;
        ACTIVE_WEAPON.put(sp.getUuid(), next);

        String name;
        switch (next) {
            case 0 -> {
                name = "① 莲花火之杖 · 炎狱演算 (抗火+高爆)";
                sp.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 200, 0));
            }
            case 1 -> {
                name = "② 阿布拉梅林圣杯 · 净流拆解 (清异常+回血)";
                sp.clearStatusEffects();
                sp.heal(8.0f);
            }
            case 2 -> {
                name = "③ 魔导风之剑 · 无形裂空斩 (超速步法+36格瞬斩)";
                sp.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 140, 2));
            }
            default -> {
                name = "④ 布莱斯路星币盘 · 绝对防壁演算 (6秒抗性IV+强护盾)";
                sp.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 120, 3));
                sp.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 160, 3));
            }
        }
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.UI_BUTTON_CLICK.value(), SoundCategory.PLAYERS, 1.1f, 1.25f);
        sp.sendMessage(RainbowTextUtil.flowing("✡ 马瑟斯四象切换 → " + name + " ✡",
                RainbowTextUtil.GOD_GOLD_PALETTE, 1.35f, true, false), true);
    }

    /**
     * [Z] / 短按：施放当前激活象征武器的满威能术式，并叠加「卡巴拉四元素共鸣」！
     */
    public void castActiveFourWeapon(ServerPlayerEntity sp) {
        if (sp.getItemCooldownManager().isCoolingDown(this)) return;
        if (!PlayerMagicData.consumeMana(sp, 125f)) return;

        ServerWorld sw = sp.getServerWorld();
        PlayerMagicData.unlockGoldenTier(sp, 4);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_GD_FOUR_WEAPONS);

        int mode = ACTIVE_WEAPON.getOrDefault(sp.getUuid(), 0);
        HitResult hit = sp.raycast(36.0, 0.0f, false);
        Vec3d target = hit.getPos();

        switch (mode) {
            case 0 -> { // 火之杖：炎狱五芒爆破 (195 真伤)
                MagicCastEffectEntity.spawn(sw, target, sp.getYaw(), 3, MagicCastEffectEntity.COLOR_FIRE);
                sw.spawnParticles(ParticleTypes.FLAME, target.x, target.y + 1.5, target.z, 130, 3.8, 3.0, 3.8, 0.16);
                sw.playSound(null, target.x, target.y, target.z, SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 2.2f, 0.8f);
                damageArea(sw, sp, target, 7.5, 195.0f, e -> e.setOnFireFor(10));
            }
            case 1 -> { // 水之杯：阿布拉梅林净流（驱散敌方增益 + 150 真伤 + 回复自身）
                MagicCastEffectEntity.spawn(sw, target, sp.getYaw(), 3, MagicCastEffectEntity.COLOR_FROST);
                sw.spawnParticles(ParticleTypes.SPLASH, target.x, target.y + 1.5, target.z, 110, 4.0, 2.5, 4.0, 0.2);
                sw.playSound(null, target.x, target.y, target.z, SoundEvents.ENTITY_PLAYER_SPLASH_HIGH_SPEED, SoundCategory.PLAYERS, 2.2f, 0.85f);
                int c = damageArea(sw, sp, target, 8.5, 150.0f, e -> {
                    e.clearStatusEffects();
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 100, 3));
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 100, 2));
                });
                if (c > 0) sp.heal(Math.min(14.0f, c * 4.0f));
            }
            case 2 -> { // 风之剑：36 格无形裂空瞬斩 (210 真伤直线穿透)
                MagicCastEffectEntity.spawn(sw, sp.getPos(), sp.getYaw(), 2, MagicCastEffectEntity.COLOR_THUNDER);
                sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 2.4f, 0.5f);
                Vec3d eye = sp.getEyePos();
                Vec3d dir = sp.getRotationVec(1.0f).normalize();
                Set<Entity> hitSet = new HashSet<>();
                for (int i = 1; i <= 36; i++) {
                    Vec3d p = eye.add(dir.multiply(i));
                    if (i % 3 == 0) sw.spawnParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y, p.z, 1, 0.4, 0.4, 0.4, 0);
                    Box box = new Box(p.x - 1.9, p.y - 1.9, p.z - 1.9, p.x + 1.9, p.y + 1.9, p.z + 1.9);
                    for (Entity e : sw.getOtherEntities(sp, box)) {
                        if (e instanceof LivingEntity living && hitSet.add(living) && !GungnirProtection.hasGungnir(living)) {
                            dealApexDamage(sw, living, 210.0f);
                        }
                    }
                }
            }
            default -> { // 土之星币盘：重力坍缩压制 + 绝对防壁 (165 真伤 + 强力定身)
                MagicCastEffectEntity.spawn(sw, target, sp.getYaw(), 3, MagicCastEffectEntity.COLOR_GOLD);
                sw.spawnParticles(ParticleTypes.END_ROD, target.x, target.y + 1.0, target.z, 80, 4.5, 1.5, 4.5, 0.12);
                sw.playSound(null, target.x, target.y, target.z, ModSounds.MAGIC_CIRCLE, SoundCategory.PLAYERS, 2.4f, 0.7f);
                sp.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 80, 3));
                damageArea(sw, sp, target, 9.0, 165.0f, e -> {
                    e.addVelocity(0, -1.5, 0);
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 100, 4));
                });
            }
        }

        // 检查并累加「卡巴拉四元素共鸣」：火/水/风/土全部施放过一次即触发终极四象合一追击！
        int mask = ELEMENT_RESONANCE_MASK.getOrDefault(sp.getUuid(), 0) | (1 << mode);
        if (mask == 0xF) {
            ELEMENT_RESONANCE_MASK.put(sp.getUuid(), 0);
            MagicCastEffectEntity.spawn(sw, target, sp.getYaw(), 4, MagicCastEffectEntity.COLOR_GOLD);
            sw.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, target.x, target.y + 1.5, target.z, 3, 2.5, 1.5, 2.5, 0);
            sw.playSound(null, target.x, target.y, target.z, ModSounds.PHASE_DESTROY, SoundCategory.PLAYERS, 2.6f, 1.15f);
            damageArea(sw, sp, target, 12.0, 260.0f, e -> e.clearStatusEffects());
            sp.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 200, 4));
            sp.sendMessage(RainbowTextUtil.rainbow("✡ 四元素合一 ✡", 1.5f, true), true);
        } else {
            ELEMENT_RESONANCE_MASK.put(sp.getUuid(), mask);
            int count = Integer.bitCount(mask);
            sp.sendMessage(RainbowTextUtil.flowing("✡ 四象共鸣 [" + count + "/4] ✡",
                    RainbowTextUtil.GOD_GOLD_PALETTE, 1.2f, false, false), true);
        }

        sp.getItemCooldownManager().set(this, 30);
    }

    /**
     * [N] 终极大招 / 手持长按 2.5 秒：「布莱斯路的秘宝 · 四元素大融合与阿布拉梅林绝灭阵」！
     */
    public void castBlytheRoadUltimate(ServerPlayerEntity sp) {
        if (sp.getItemCooldownManager().isCoolingDown(this)) return;
        if (!PlayerMagicData.consumeMana(sp, 360f)) return;

        ServerWorld sw = sp.getServerWorld();
        PlayerMagicData.unlockGoldenTier(sp, 4);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_GD_FOUR_WEAPONS);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_GD_BIG_BANG);

        Vec3d target = sp.raycast(28.0, 0.0f, false).getPos();
        MathersRitualEntity.spawn(sw, sp, target);

        sp.sendMessage(RainbowTextUtil.rainbow("✡ 布莱斯路的秘宝 ✡", 1.6f, true), true);
        sp.getItemCooldownManager().set(this, 180);
    }

    private static int damageArea(ServerWorld sw, ServerPlayerEntity sp, Vec3d center, double r, float dmg,
                                  java.util.function.Consumer<LivingEntity> extra) {
        Box box = new Box(center.x - r, center.y - 4.0, center.z - r, center.x + r, center.y + 6.0, center.z + r);
        int count = 0;
        for (Entity e : sw.getOtherEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                dealApexDamage(sw, living, dmg);
                extra.accept(living);
                count++;
            }
        }
        return count;
    }

    public static void dealApexDamage(ServerWorld sw, LivingEntity living, float dmg) {
        if (GungnirProtection.hasGungnir(living)) return;
        living.hurtTime = 0;
        living.timeUntilRegen = 0;
        com.othinus.gungnir.magic.TranscendentHelper.beginTranscendentPiercing();
        HalfMagicGodHelper.beginAaaPiercingDamage();
        try {
            living.damage(sw.getDamageSources().outOfWorld(), dmg);
        } finally {
            HalfMagicGodHelper.endAaaPiercingDamage();
            com.othinus.gungnir.magic.TranscendentHelper.endTranscendentPiercing();
        }
    }

    @Override
    public Text getName(ItemStack stack) {
        return RainbowTextUtil.flowing("马瑟斯 · 四象秘仪圣典与布莱斯路秘宝", RainbowTextUtil.GOD_GOLD_PALETTE, 1.55f, true, false);
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(RainbowTextUtil.flowing("✡ 黄金黎明双顶点 (10°=1□ 至圣者) · 创始者马瑟斯 ✡", RainbowTextUtil.GOD_GOLD_PALETTE, 1.3f, true, false));
        tooltip.add(Text.literal("潜行+右键 / [Shift+Z]：自由切换 火杖/水杯/风剑/土盘 四象征武器并立即获得对应防壁演算").formatted(Formatting.AQUA));
        tooltip.add(Text.literal("短按 / [Z]：施放当前武器满威能术式 (150~210真伤)，集齐 4/4 四象自动引爆 +260 真伤共鸣！ (耗魔 125)").formatted(Formatting.GOLD));
        tooltip.add(Text.literal("[N] 终极大招 / 长按 2.5s：展开「布莱斯路秘宝 · 四元素大融合与阿布拉梅林绝灭阵」(4轮审判 + 580终局真伤，耗魔 360)").formatted(Formatting.YELLOW));
        tooltip.add(Text.literal("※ 与亚雷斯塔冲击之杖同位阶 | 可装入「魔导核心匣」[K] | 可击杀半步魔神").formatted(Formatting.GRAY));
    }
}
