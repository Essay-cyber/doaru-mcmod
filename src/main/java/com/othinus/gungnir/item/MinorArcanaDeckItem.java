package com.othinus.gungnir.item;
import net.minecraft.world.InteractionResult;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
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
 * 黎明晨光 · 马克·史佩斯 [Armare091] —— 「小秘仪塔罗牌组 (Minor Arcana Deck)」：
 * 象征火(权杖)/水(圣杯)/风(宝剑)/土(星币)四组共 56 张小秘仪卡牌。
 * 每次施放按四元素轮转翻牌并累计「宝剑数字牌」计数；当翻满第 5 张时触发「十剑齐开 · 黄金天使之力裁决」！
 */
public class MinorArcanaDeckItem extends Item {

    private static final Map<UUID, Integer> CARD_COUNT = new ConcurrentHashMap<>();

    public MinorArcanaDeckItem() {
        super(com.othinus.gungnir.GungnirMod.baseItemProperties().stacksTo(1).rarity(Rarity.UNCOMMON));
    }

    @Override
    public InteractionResult use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (world.isClientSide()) return InteractionResult.SUCCESS;
        castMinorArcana((ServerPlayer) user);
        return InteractionResult.SUCCESS;
    }

    public void castMinorArcana(ServerPlayer sp) {
        if (sp.getCooldowns().isOnCooldown(new ItemStack(this))) return;
        if (!PlayerMagicData.consumeMana(sp, 35f)) return;

        ServerLevel sw = sp.serverLevel();
        PlayerMagicData.unlockGoldenTier(sp, 1);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_GD_TAROT);

        int count = CARD_COUNT.getOrDefault(sp.getUUID(), 0) + 1;
        HitResult hit = sp.pick(26.0, 0.0f, false);
        Vec3 target = hit.getLocation();

        if (count >= 5) {
            // 第 5 次翻牌：十剑齐开 · 黄金天使之力裁决！
            CARD_COUNT.put(sp.getUUID(), 0);
            MagicCastEffectEntity.spawn(sw, target, sp.getYRot(), 3, MagicCastEffectEntity.COLOR_GOLD);
            sw.sendParticles(ParticleTypes.END_ROD, target.x, target.y + 2.0, target.z, 90, 3.5, 3.0, 3.5, 0.16);
            sw.sendParticles(ParticleTypes.SWEEP_ATTACK, target.x, target.y + 1.2, target.z, 14, 3.2, 1.2, 3.2, 0.0);
            sw.playSound(null, target.x, target.y, target.z, ModSounds.MAGIC_CIRCLE, SoundSource.PLAYERS, 2.2f, 1.2f);
            sw.playSound(null, target.x, target.y, target.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 2.0f, 0.6f);

            AABB box = new AABB(target.x - 6.5, target.y - 3.0, target.z - 6.5, target.x + 6.5, target.y + 5.0, target.z + 6.5);
            for (Entity e : sw.getEntities(sp, box)) {
                if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                    living.hurtTime = 0;
                    living.invulnerableTime = 0;
                    living.hurtServer(sw, sw.damageSources().fellOutOfWorld(), 92.0f);
                }
            }
            sp.displayClientMessage(RainbowTextUtil.flowing("✡ 小秘仪 [5/5] · 十剑裁决 ✡",
                    RainbowTextUtil.GOD_GOLD_PALETTE, 1.4f, true, false), true);
            sp.getCooldowns().addCooldown(new ItemStack(this), 32);
            return;
        }

        CARD_COUNT.put(sp.getUUID(), count);
        int suit = (count - 1) % 4; // 0=权杖火, 1=圣杯水, 2=宝剑风, 3=星币土
        int colorTheme = switch (suit) {
            case 0 -> MagicCastEffectEntity.COLOR_FIRE;
            case 1 -> MagicCastEffectEntity.COLOR_FROST;
            case 2 -> MagicCastEffectEntity.COLOR_THUNDER;
            default -> MagicCastEffectEntity.COLOR_GOLD;
        };
        String suitName = switch (suit) {
            case 0 -> "权杖(火)";
            case 1 -> "圣杯(水)";
            case 2 -> "宝剑(风)";
            default -> "星币(土)";
        };

        MagicCastEffectEntity.spawn(sw, target, sp.getYRot(), 1, colorTheme);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.6f, 1.2f);

        AABB box = new AABB(target.x - 4.2, target.y - 2.5, target.z - 4.2, target.x + 4.2, target.y + 4.0, target.z + 4.2);
        for (Entity e : sw.getEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                living.hurtTime = 0;
                living.invulnerableTime = 0;
                living.hurtServer(sw, sw.damageSources().magic(), 30.0f);
                if (suit == 0) living.igniteForSeconds(6);
                else if (suit == 1) living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
                else if (suit == 2) living.push(0, 0.75, 0);
                else living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 1));
            }
        }
        sp.displayClientMessage(RainbowTextUtil.flowing("✡ 小秘仪 [" + count + "/5] · " + suitName + " ✡",
                RainbowTextUtil.GOD_GOLD_PALETTE, 1.1f, false, false), true);
        sp.getCooldowns().addCooldown(new ItemStack(this), 16);
    }

    @Override
    public Component getName(ItemStack stack) {
        return RainbowTextUtil.flowing("小秘仪塔罗牌组 (Minor Arcana)", RainbowTextUtil.GOD_GOLD_PALETTE, 1.15f, true, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext world, List<Component> tooltip, TooltipFlag context) {
        tooltip.add(Component.literal("黎明晨光 · 马克·史佩斯 [Armare091] 专属塔罗").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("右键 / [Z]：轮转翻开 权杖(火)/圣杯(水)/宝剑(风)/星币(土) 象征攻击 (耗魔 35)").withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.literal("每翻满第 5 张牌：自动触发「十剑齐开 · 黄金天使之力裁决」(92 真伤范围爆发)").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("※ 黄金黎明体系入门核心 | 可装入「魔导核心匣」[K]").withStyle(ChatFormatting.GRAY));
    }

    public static void resetAll() {
        CARD_COUNT.clear();
    }
}
