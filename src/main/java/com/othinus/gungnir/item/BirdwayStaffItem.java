package com.othinus.gungnir.item;
import net.minecraft.world.InteractionResult;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * 最强黄金分派「黎明晨光」首领 · 蕾薇妮雅·柏德威 [Regunm771] —— 「剑与杯之杖」：
 * 精致纯 3D 立体三形态象征法杖！
 * - 潜行+右键：在【杖(火) / 杯(水) / 剑(风)】三大象征形态间实时切换；
 * - 右键：省略繁琐仪式，瞬发招牌技能「召唤轰炸 (Summoning Bomb)」——直径 10 米球状高能黄金爆炸（附带当前象征属性特效）！
 */
public class BirdwayStaffItem extends Item {

    private static final String MODE_KEY = "BirdwayMode"; // 0=杖(火), 1=杯(水), 2=剑(风)

    public BirdwayStaffItem() {
        super(com.othinus.gungnir.GungnirMod.baseItemProperties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    }

    private int getMode(ItemStack stack) {
        return Math.floorMod(com.othinus.gungnir.util.NbtUtil.getInt(stack, MODE_KEY), 3);
    }

    @Override
    public InteractionResult use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (world.isClientSide()) return InteractionResult.SUCCESS;

        ServerPlayer sp = (ServerPlayer) user;
        ServerLevel sw = (ServerLevel) world;

        if (sp.isShiftKeyDown()) {
            int next = (getMode(stack) + 1) % 3;
            com.othinus.gungnir.util.NbtUtil.putInt(stack, MODE_KEY, next);
            String label = switch (next) {
                case 0 -> "【杖 · 火属性】(高爆灼烧)";
                case 1 -> "【杯 · 水属性】(冰缓+生命汲取)";
                default -> "【剑 · 风属性】(穿透斩击+强击飞)";
            };
            sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 1.0f, 1.3f);
            sp.displayClientMessage(RainbowTextUtil.flowing("✡ 剑与杯之杖切换象征形态 → " + label + " ✡",
                    RainbowTextUtil.GOD_GOLD_PALETTE, 1.3f, true, false), true);
            return InteractionResult.SUCCESS;
        }

        if (!PlayerMagicData.consumeMana(sp, 85f)) return InteractionResult.FAIL;
        PlayerMagicData.unlockGoldenTier(sp, 3);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_GD_BIRDWAY);

        int mode = getMode(stack);
        HitResult hit = sp.pick(32.0, 0.0f, false);
        Vec3 target = hit.getLocation();

        int color = switch (mode) {
            case 0 -> MagicCastEffectEntity.COLOR_FIRE;
            case 1 -> MagicCastEffectEntity.COLOR_FROST;
            default -> MagicCastEffectEntity.COLOR_THUNDER;
        };

        // 直径 10 米（半径 5.5 格）球状召唤轰炸！
        MagicCastEffectEntity.spawn(sw, target, sp.getYRot(), 2, color);
        sw.sendParticles(ParticleTypes.EXPLOSION_EMITTER, target.x, target.y + 1.2, target.z, 2, 1.8, 1.2, 1.8, 0);
        sw.sendParticles(ParticleTypes.END_ROD, target.x, target.y + 1.2, target.z, 75, 3.2, 2.8, 3.2, 0.16);
        sw.playSound(null, target.x, target.y, target.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 2.2f, 0.9f);
        sw.playSound(null, target.x, target.y, target.z, ModSounds.MAGIC_CIRCLE, SoundSource.PLAYERS, 1.8f, 1.15f);

        AABB box = new AABB(target.x - 5.5, target.y - 4.0, target.z - 5.5, target.x + 5.5, target.y + 5.5, target.z + 5.5);
        int hits = 0;
        for (Entity e : sw.getEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                living.hurtTime = 0;
                living.invulnerableTime = 0;
                if (mode == 0) {
                    living.igniteForSeconds(10);
                    living.hurtServer(sw, sw.damageSources().inFire(), 96.0f);
                } else if (mode == 1) {
                    living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 3));
                    living.hurtServer(sw, sw.damageSources().magic(), 78.0f);
                } else {
                    living.hurtServer(sw, sw.damageSources().fellOutOfWorld(), 88.0f);
                    Vec3 push = living.position().subtract(target).normalize().scale(2.0);
                    living.push(push.x, 0.95, push.z);
                }
                hits++;
            }
        }
        if (mode == 1 && hits > 0) {
            sp.heal(Math.min(10.0f, hits * 3.0f));
        }
        sp.getCooldowns().addCooldown(new ItemStack(this), 26);
        return InteractionResult.SUCCESS;
    }

    @Override
    public Component getName(ItemStack stack) {
        return RainbowTextUtil.flowing("剑与杯之杖 · 柏德威", RainbowTextUtil.GOD_GOLD_PALETTE, 1.3f, true, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext world, List<Component> tooltip, TooltipFlag context) {
        int mode = getMode(stack);
        String cur = switch (mode) {
            case 0 -> "杖 (火 · 96高爆灼烧)";
            case 1 -> "杯 (水 · 78冰缓+吸血)";
            default -> "剑 (风 · 88真伤强击飞)";
        };
        tooltip.add(Component.literal("黎明晨光首领 · 蕾薇妮雅·柏德威 [Regunm771]").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("当前象征形态：" + cur).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("右键：瞬发直径 10 米球状「召唤轰炸」(耗魔 85)").withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.literal("潜行+右键：在 杖(火) / 杯(水) / 剑(风) 三大象征武器间自由切换").withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.literal("※ 登临黄金黎明「10°=1□ 至圣者」双顶点必备媒介").withStyle(ChatFormatting.GRAY));
    }
}
