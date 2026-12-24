package com.othinus.gungnir.item;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import net.minecraft.item.tooltip.TooltipType;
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
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 黎明晨光 · 马克·史佩斯 [Armare091] —— 「小秘仪塔罗牌组 (Minor Arcana Deck)」：
 * 象征火(权杖)/水(圣杯)/风(宝剑)/土(星币)四组共 56 张小秘仪卡牌。
 * 每次施放按四元素轮转翻牌并累计「宝剑数字牌」计数；当翻满第 5 张时触发「十剑齐开 · 黄金天使之力裁决」！
 */
public class MinorArcanaDeckItem extends Item {

    private static final Map<UUID, Integer> CARD_COUNT = new ConcurrentHashMap<>();

    public MinorArcanaDeckItem() {
        super(com.othinus.gungnir.GungnirMod.baseItemSettings().maxCount(1).rarity(Rarity.UNCOMMON));
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient()) return ActionResult.SUCCESS;
        castMinorArcana((ServerPlayerEntity) user);
        return ActionResult.SUCCESS;
    }

    public void castMinorArcana(ServerPlayerEntity sp) {
        if (sp.getItemCooldownManager().isCoolingDown(this.getDefaultStack())) return;
        if (!PlayerMagicData.consumeMana(sp, 35f)) return;

        ServerWorld sw = sp.getServerWorld();
        PlayerMagicData.unlockGoldenTier(sp, 1);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_GD_TAROT);

        int count = CARD_COUNT.getOrDefault(sp.getUuid(), 0) + 1;
        HitResult hit = sp.raycast(26.0, 0.0f, false);
        Vec3d target = hit.getPos();

        if (count >= 5) {
            // 第 5 次翻牌：十剑齐开 · 黄金天使之力裁决！
            CARD_COUNT.put(sp.getUuid(), 0);
            MagicCastEffectEntity.spawn(sw, target, sp.getYaw(), 3, MagicCastEffectEntity.COLOR_GOLD);
            sw.spawnParticles(ParticleTypes.END_ROD, target.x, target.y + 2.0, target.z, 90, 3.5, 3.0, 3.5, 0.16);
            sw.spawnParticles(ParticleTypes.SWEEP_ATTACK, target.x, target.y + 1.2, target.z, 14, 3.2, 1.2, 3.2, 0.0);
            sw.playSound(null, target.x, target.y, target.z, ModSounds.MAGIC_CIRCLE, SoundCategory.PLAYERS, 2.2f, 1.2f);
            sw.playSound(null, target.x, target.y, target.z, SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 2.0f, 0.6f);

            Box box = new Box(target.x - 6.5, target.y - 3.0, target.z - 6.5, target.x + 6.5, target.y + 5.0, target.z + 6.5);
            for (Entity e : sw.getOtherEntities(sp, box)) {
                if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                    living.hurtTime = 0;
                    living.damage(sw, sw.getDamageSources().outOfWorld(), 92.0f);
                }
            }
            sp.sendMessage(RainbowTextUtil.flowing("✡ 小秘仪 [5/5] · 十剑裁决 ✡",
                    RainbowTextUtil.GOD_GOLD_PALETTE, 1.4f, true, false), true);
            sp.getItemCooldownManager().set(this.getDefaultStack(), 32);
            return;
        }

        CARD_COUNT.put(sp.getUuid(), count);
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

        MagicCastEffectEntity.spawn(sw, target, sp.getYaw(), 1, colorTheme);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.ITEM_BOOK_PAGE_TURN, SoundCategory.PLAYERS, 1.6f, 1.2f);

        Box box = new Box(target.x - 4.2, target.y - 2.5, target.z - 4.2, target.x + 4.2, target.y + 4.0, target.z + 4.2);
        for (Entity e : sw.getOtherEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                living.hurtTime = 0;
                living.damage(sw, sw.getDamageSources().magic(), 30.0f);
                if (suit == 0) living.setOnFireFor(6);
                else if (suit == 1) living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 80, 2));
                else if (suit == 2) living.addVelocity(0, 0.75, 0);
                else living.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 80, 1));
            }
        }
        sp.sendMessage(RainbowTextUtil.flowing("✡ 小秘仪 [" + count + "/5] · " + suitName + " ✡",
                RainbowTextUtil.GOD_GOLD_PALETTE, 1.1f, false, false), true);
        sp.getItemCooldownManager().set(this.getDefaultStack(), 16);
    }

    @Override
    public Text getName(ItemStack stack) {
        return RainbowTextUtil.flowing("小秘仪塔罗牌组 (Minor Arcana)", RainbowTextUtil.GOD_GOLD_PALETTE, 1.15f, true, false);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.literal("黎明晨光 · 马克·史佩斯 [Armare091] 专属塔罗").formatted(Formatting.GOLD));
        tooltip.add(Text.literal("右键 / [Z]：轮转翻开 权杖(火)/圣杯(水)/宝剑(风)/星币(土) 象征攻击 (耗魔 35)").formatted(Formatting.YELLOW));
        tooltip.add(Text.literal("每翻满第 5 张牌：自动触发「十剑齐开 · 黄金天使之力裁决」(92 真伤范围爆发)").formatted(Formatting.AQUA));
        tooltip.add(Text.literal("※ 黄金黎明体系入门核心 | 可装入「魔导核心匣」[K]").formatted(Formatting.GRAY));
    }
}
