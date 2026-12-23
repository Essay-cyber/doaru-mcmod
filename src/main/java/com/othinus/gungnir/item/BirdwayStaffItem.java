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
import net.minecraft.nbt.NbtCompound;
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
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 最强黄金分派「黎明晨光」首领 · 蕾薇妮雅·柏德威 [Regunm771] —— 「剑与杯之杖」：
 * 精致纯 3D 立体三形态象征法杖！
 * - 潜行+右键：在【杖(火) / 杯(水) / 剑(风)】三大象征形态间实时切换；
 * - 右键：省略繁琐仪式，瞬发招牌技能「召唤轰炸 (Summoning Bomb)」——直径 10 米球状高能黄金爆炸（附带当前象征属性特效）！
 */
public class BirdwayStaffItem extends Item {

    private static final String MODE_KEY = "BirdwayMode"; // 0=杖(火), 1=杯(水), 2=剑(风)

    public BirdwayStaffItem() {
        super(new Settings().maxCount(1).rarity(Rarity.EPIC).fireproof());
    }

    private int getMode(ItemStack stack) {
        NbtCompound nbt = stack.getNbt();
        return nbt != null ? Math.floorMod(nbt.getInt(MODE_KEY), 3) : 0;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient()) return TypedActionResult.success(stack);

        ServerPlayerEntity sp = (ServerPlayerEntity) user;
        ServerWorld sw = (ServerWorld) world;

        if (sp.isSneaking()) {
            int next = (getMode(stack) + 1) % 3;
            stack.getOrCreateNbt().putInt(MODE_KEY, next);
            String label = switch (next) {
                case 0 -> "【杖 · 火属性】(高爆灼烧)";
                case 1 -> "【杯 · 水属性】(冰缓+生命汲取)";
                default -> "【剑 · 风属性】(穿透斩击+强击飞)";
            };
            sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.UI_BUTTON_CLICK.value(), SoundCategory.PLAYERS, 1.0f, 1.3f);
            sp.sendMessage(RainbowTextUtil.flowing("✡ 剑与杯之杖切换象征形态 → " + label + " ✡",
                    RainbowTextUtil.GOD_GOLD_PALETTE, 1.3f, true, false), true);
            return TypedActionResult.success(stack);
        }

        if (!PlayerMagicData.consumeMana(sp, 85f)) return TypedActionResult.fail(stack);
        PlayerMagicData.unlockGoldenTier(sp, 3);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_GD_BIRDWAY);

        int mode = getMode(stack);
        HitResult hit = sp.raycast(32.0, 0.0f, false);
        Vec3d target = hit.getPos();

        int color = switch (mode) {
            case 0 -> MagicCastEffectEntity.COLOR_FIRE;
            case 1 -> MagicCastEffectEntity.COLOR_FROST;
            default -> MagicCastEffectEntity.COLOR_THUNDER;
        };

        // 直径 10 米（半径 5.5 格）球状召唤轰炸！
        MagicCastEffectEntity.spawn(sw, target, sp.getYaw(), 2, color);
        sw.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, target.x, target.y + 1.2, target.z, 2, 1.8, 1.2, 1.8, 0);
        sw.spawnParticles(ParticleTypes.END_ROD, target.x, target.y + 1.2, target.z, 75, 3.2, 2.8, 3.2, 0.16);
        sw.playSound(null, target.x, target.y, target.z, SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 2.2f, 0.9f);
        sw.playSound(null, target.x, target.y, target.z, ModSounds.MAGIC_CIRCLE, SoundCategory.PLAYERS, 1.8f, 1.15f);

        Box box = new Box(target.x - 5.5, target.y - 4.0, target.z - 5.5, target.x + 5.5, target.y + 5.5, target.z + 5.5);
        int hits = 0;
        for (Entity e : sw.getOtherEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                living.hurtTime = 0;
                if (mode == 0) {
                    living.setOnFireFor(10);
                    living.damage(sw.getDamageSources().inFire(), 96.0f);
                } else if (mode == 1) {
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 100, 3));
                    living.damage(sw.getDamageSources().magic(), 78.0f);
                } else {
                    living.damage(sw.getDamageSources().outOfWorld(), 88.0f);
                    Vec3d push = living.getPos().subtract(target).normalize().multiply(2.0);
                    living.addVelocity(push.x, 0.95, push.z);
                }
                hits++;
            }
        }
        if (mode == 1 && hits > 0) {
            sp.heal(Math.min(10.0f, hits * 3.0f));
        }
        sp.getItemCooldownManager().set(this, 26);
        return TypedActionResult.success(stack);
    }

    @Override
    public Text getName(ItemStack stack) {
        return RainbowTextUtil.flowing("剑与杯之杖 · 柏德威", RainbowTextUtil.GOD_GOLD_PALETTE, 1.3f, true, false);
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        int mode = getMode(stack);
        String cur = switch (mode) {
            case 0 -> "杖 (火 · 96高爆灼烧)";
            case 1 -> "杯 (水 · 78冰缓+吸血)";
            default -> "剑 (风 · 88真伤强击飞)";
        };
        tooltip.add(Text.literal("黎明晨光首领 · 蕾薇妮雅·柏德威 [Regunm771]").formatted(Formatting.GOLD));
        tooltip.add(Text.literal("当前象征形态：" + cur).formatted(Formatting.AQUA));
        tooltip.add(Text.literal("右键：瞬发直径 10 米球状「召唤轰炸」(耗魔 85)").formatted(Formatting.YELLOW));
        tooltip.add(Text.literal("潜行+右键：在 杖(火) / 杯(水) / 剑(风) 三大象征武器间自由切换").formatted(Formatting.GREEN));
        tooltip.add(Text.literal("※ 登临黄金黎明「10°=1□ 至圣者」双顶点必备媒介").formatted(Formatting.GRAY));
    }
}
