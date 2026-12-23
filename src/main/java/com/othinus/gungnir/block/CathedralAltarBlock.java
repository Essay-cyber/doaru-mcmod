package com.othinus.gungnir.block;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.magic.LeyLineManager;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.magic.SaintSystem;
import com.othinus.gungnir.util.RainbowTextUtil;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * 5×5 大圣堂圣坛（十字教体系核心仪式方块）：
 * 不含天使级别，以「右方之火 · 神圣之右 · 伯利恒之星」为最终顶点！
 *
 * 手持对应媒介右键圣坛触发对应仪式：
 * 1. 烈焰棒 → 猎杀魔女之王符文核心 (史提尔 · 英国清教)
 * 2. 再生药水 / 金苹果 → 食人魔女圣像 (瓦西里莎 · 俄罗斯成教)
 * 3. 下界合金剑 → 七天七刀 + 觉醒「十字教圣人」体质 (神裂火织 · 天草式)
 * 4. 绿宝石块 → 神之右席 · 前方之风核心 (天罚术式 / 空气钝器)
 * 5. 石英块 → 神之右席 · 左方之地核心 (光之处刑)
 * 6. 海洋之心 → 神之右席 · 后方之水核心 (圣母的慈悲)
 * 7. 下界之星 → 终极顶点：右方之火「神圣之右 · 伯利恒之星」（需领悟 5/5 前置十字教术式 + 集齐神之右席三席核心！）
 */
public class CathedralAltarBlock extends Block {

    public CathedralAltarBlock(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (hand != Hand.MAIN_HAND) return ActionResult.PASS;
        if (world.isClient()) return ActionResult.SUCCESS;

        ServerPlayerEntity sp = (ServerPlayerEntity) player;
        ServerWorld sw = (ServerWorld) world;

        // 1. 校验 5×5 大圣堂十字圣殿结构
        String missing = CathedralMultiblock.validate(sw, pos);
        if (missing != null) {
            sp.sendMessage(RainbowTextUtil.flowing("✟ 5×5 大圣堂结构尚未完成：" + missing + " ✟",
                    RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.2f, true, false), false);
            sw.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.BLOCKS, 1.0f, 0.6f);
            return ActionResult.SUCCESS;
        }

        CathedralMultiblock.spawnResonanceParticles(sw, pos);
        float ley = LeyLineManager.getLeyLineStrength(sw, sp.getChunkPos());
        int leyPct = Math.round(ley * 100);
        ItemStack held = sp.getMainHandStack();

        // 仪式 0：英国清教 · 魔道书原典「自动书记 (John's Pen)」
        if (held.isOf(GungnirMod.CHRISTIAN_GRIMOIRE_ITEM)) {
            if (!hasItems(sp, GungnirMod.CHRISTIAN_GRIMOIRE_ITEM, 1)
                    || !hasItems(sp, Items.BOOKSHELF, 4)
                    || !hasItems(sp, Items.GOLD_BLOCK, 2)
                    || !hasItems(sp, Items.AMETHYST_BLOCK, 4)) {
                sp.sendMessage(RainbowTextUtil.flowing(
                        "✟ 【英国清教 · 魔道书原典·自动书记】需要：《十字教魔导圣典》×1 + 书架×4 + 金块×2 + 紫水晶块×4 + 320魔力 ✟",
                        RainbowTextUtil.GOD_GOLD_PALETTE, 1.1f, false, false), false);
                return ActionResult.SUCCESS;
            }
            if (!PlayerMagicData.consumeMana(sp, 320f)) return ActionResult.SUCCESS;
            consumeItems(sp, GungnirMod.CHRISTIAN_GRIMOIRE_ITEM, 1);
            consumeItems(sp, Items.BOOKSHELF, 4);
            consumeItems(sp, Items.GOLD_BLOCK, 2);
            consumeItems(sp, Items.AMETHYST_BLOCK, 4);
            sp.getInventory().offerOrDrop(new ItemStack(GungnirMod.JOHNS_PEN_GRIMOIRE));
            PlayerMagicData.unlockChristianTier(sp, 2);
            playRitualFx(sw, pos, 3, MagicCastEffectEntity.COLOR_COSMIC);
            sp.sendMessage(RainbowTextUtil.flowing("✟ 103,000 册魔道书共鸣！获得【魔道书原典 · 自动书记 (John's Pen)】 ✟",
                    RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.4f, true, false), false);
            return ActionResult.SUCCESS;
        }

        // 仪式 1：英国清教 · 史提尔「猎杀魔女之王 (Innocentius)」符文核心
        if (held.isOf(Items.BLAZE_ROD)) {
            if (!hasItems(sp, Items.BLAZE_ROD, 4) || !hasItems(sp, Items.PAPER, 16) || !hasItems(sp, Items.GOLD_INGOT, 8)) {
                sp.sendMessage(RainbowTextUtil.flowing(
                        "✟ 【英国清教 · 猎杀魔女之王】需要：烈焰棒×4 + 纸(符文纸)×16 + 金锭×8 + 180魔力 ✟",
                        RainbowTextUtil.GOD_GOLD_PALETTE, 1.1f, false, false), false);
                return ActionResult.SUCCESS;
            }
            if (!PlayerMagicData.consumeMana(sp, 180f)) return ActionResult.SUCCESS;
            consumeItems(sp, Items.BLAZE_ROD, 4);
            consumeItems(sp, Items.PAPER, 16);
            consumeItems(sp, Items.GOLD_INGOT, 8);
            sp.getInventory().offerOrDrop(new ItemStack(GungnirMod.INNOCENTIUS_CORE));
            PlayerMagicData.unlockChristianTier(sp, 2);
            playRitualFx(sw, pos, 2, MagicCastEffectEntity.COLOR_FIRE);
            sp.sendMessage(RainbowTextUtil.flowing("✟ 符文刻印完毕！获得【猎杀魔女之王 · 纯白之炎】核心 ✟",
                    RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.4f, true, false), false);
            return ActionResult.SUCCESS;
        }

        // 仪式 2：俄罗斯成教 · 歼灭白书瓦西里莎「食人魔女圣像 · 生命之水」
        if (held.isOf(Items.GOLDEN_APPLE)) {
            if (!hasItems(sp, Items.GOLDEN_APPLE, 4) || !hasItems(sp, Items.GHAST_TEAR, 2) || !hasItems(sp, Items.GOLD_INGOT, 8)) {
                sp.sendMessage(RainbowTextUtil.flowing(
                        "✟ 【俄罗斯成教 · 食人魔女圣像】需要：金苹果×4 + 恶魂之泪×2 + 金锭×8 + 200魔力 ✟",
                        RainbowTextUtil.GOD_GOLD_PALETTE, 1.1f, false, false), false);
                return ActionResult.SUCCESS;
            }
            if (!PlayerMagicData.consumeMana(sp, 200f)) return ActionResult.SUCCESS;
            consumeItems(sp, Items.GOLDEN_APPLE, 4);
            consumeItems(sp, Items.GHAST_TEAR, 2);
            consumeItems(sp, Items.GOLD_INGOT, 8);
            sp.getInventory().offerOrDrop(new ItemStack(GungnirMod.BABA_YAGA_RELIC));
            PlayerMagicData.unlockChristianTier(sp, 2);
            playRitualFx(sw, pos, 2, MagicCastEffectEntity.COLOR_GOLD);
            sp.sendMessage(RainbowTextUtil.flowing("✟ 歼灭白书秘仪达成！获得【食人魔女圣像 · 生命之水】 ✟",
                    RainbowTextUtil.GOD_GOLD_PALETTE, 1.4f, true, false), false);
            return ActionResult.SUCCESS;
        }

        // 仪式 3：天草式 · 圣人神裂火织「七天七刀」& 十字教圣人体质觉醒
        if (held.isOf(Items.NETHERITE_SWORD) || held.isOf(Items.DIAMOND_SWORD)) {
            if (ley < 0.45f) {
                sp.sendMessage(RainbowTextUtil.flowing("✟ 圣人共鸣需地脉 ≥ 45%（当前 " + leyPct + "%）✟",
                        RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.2f, true, false), false);
                return ActionResult.SUCCESS;
            }
            Item swordItem = held.isOf(Items.NETHERITE_SWORD) ? Items.NETHERITE_SWORD : Items.DIAMOND_SWORD;
            if (!hasItems(sp, swordItem, 1) || !hasItems(sp, Items.TOTEM_OF_UNDYING, 2) || !hasItems(sp, Items.GOLD_BLOCK, 2)) {
                sp.sendMessage(RainbowTextUtil.flowing(
                        "✟ 【天草式 · 圣人神裂觉醒】需要：钻石/下界合金剑×1 + 不死图腾×2 + 金块×2 + 地脉≥45% + 420魔力 ✟",
                        RainbowTextUtil.GOD_GOLD_PALETTE, 1.1f, false, false), false);
                return ActionResult.SUCCESS;
            }
            if (!PlayerMagicData.consumeMana(sp, 420f)) return ActionResult.SUCCESS;
            consumeItems(sp, swordItem, 1);
            consumeItems(sp, Items.TOTEM_OF_UNDYING, 2);
            consumeItems(sp, Items.GOLD_BLOCK, 2);
            SaintSystem.awakenSaint(sp, SaintSystem.SaintType.CHRISTIAN_STIGMA);
            sp.getInventory().offerOrDrop(new ItemStack(GungnirMod.SHICHITEN_SHICHITOU));
            PlayerMagicData.unlockChristianTier(sp, 2);
            playRitualFx(sw, pos, 3, MagicCastEffectEntity.COLOR_GOLD);
            sp.sendMessage(RainbowTextUtil.rainbow("✟ 偶像理论共鸣！觉醒「十字教圣人」体质并铸就【七天七刀】！按 [X] 解放圣人崩坏 ✟", 1.5f, true), false);
            return ActionResult.SUCCESS;
        }

        // 仪式 4：神之右席 · 前方之风（Vento）核心
        if (held.isOf(Items.EMERALD_BLOCK)) {
            if (ley < 0.55f) {
                sp.sendMessage(RainbowTextUtil.flowing("✟ 神之右席·原罪消除需地脉 ≥ 55%（当前 " + leyPct + "%）✟",
                        RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.2f, true, false), false);
                return ActionResult.SUCCESS;
            }
            if (!hasItems(sp, Items.EMERALD_BLOCK, 2) || !hasItems(sp, Items.IRON_BLOCK, 4) || !hasItems(sp, Items.NETHER_STAR, 1)) {
                sp.sendMessage(RainbowTextUtil.flowing(
                        "✟ 【神之右席 · 前方之风】需要：绿宝石块×2 + 铁块×4 + 下界之星×1 + 地脉≥55% + 550魔力 ✟",
                        RainbowTextUtil.GOD_GOLD_PALETTE, 1.1f, false, false), false);
                return ActionResult.SUCCESS;
            }
            if (!PlayerMagicData.consumeMana(sp, 550f)) return ActionResult.SUCCESS;
            consumeItems(sp, Items.EMERALD_BLOCK, 2);
            consumeItems(sp, Items.IRON_BLOCK, 4);
            consumeItems(sp, Items.NETHER_STAR, 1);
            sp.getInventory().offerOrDrop(new ItemStack(GungnirMod.VENTO_HAMMER_CORE));
            PlayerMagicData.unlockChristianTier(sp, 3);
            playRitualFx(sw, pos, 3, MagicCastEffectEntity.COLOR_THUNDER);
            sp.sendMessage(RainbowTextUtil.flowing("✟ 原罪消除！踏入神之右席，获得【前方之风 · 天罚核心】 ✟",
                    RainbowTextUtil.GOD_GOLD_PALETTE, 1.5f, true, false), false);
            return ActionResult.SUCCESS;
        }

        // 仪式 5：神之右席 · 左方之地（Terra）核心
        if (held.isOf(Items.QUARTZ_BLOCK)) {
            if (ley < 0.55f) {
                sp.sendMessage(RainbowTextUtil.flowing("✟ 神之右席·原罪消除需地脉 ≥ 55%（当前 " + leyPct + "%）✟",
                        RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.2f, true, false), false);
                return ActionResult.SUCCESS;
            }
            if (!hasItems(sp, Items.QUARTZ_BLOCK, 16) || !hasItems(sp, Items.GOLD_BLOCK, 2) || !hasItems(sp, Items.NETHER_STAR, 1)) {
                sp.sendMessage(RainbowTextUtil.flowing(
                        "✟ 【神之右席 · 左方之地】需要：石英块×16 + 金块×2 + 下界之星×1 + 地脉≥55% + 550魔力 ✟",
                        RainbowTextUtil.GOD_GOLD_PALETTE, 1.1f, false, false), false);
                return ActionResult.SUCCESS;
            }
            if (!PlayerMagicData.consumeMana(sp, 550f)) return ActionResult.SUCCESS;
            consumeItems(sp, Items.QUARTZ_BLOCK, 16);
            consumeItems(sp, Items.GOLD_BLOCK, 2);
            consumeItems(sp, Items.NETHER_STAR, 1);
            sp.getInventory().offerOrDrop(new ItemStack(GungnirMod.TERRA_LIGHT_CORE));
            PlayerMagicData.unlockChristianTier(sp, 3);
            playRitualFx(sw, pos, 3, MagicCastEffectEntity.COLOR_GOLD);
            sp.sendMessage(RainbowTextUtil.flowing("✟ 原罪消除！踏入神之右席，获得【左方之地 · 光之处刑】 ✟",
                    RainbowTextUtil.GOD_GOLD_PALETTE, 1.5f, true, false), false);
            return ActionResult.SUCCESS;
        }

        // 仪式 6：神之右席 · 后方之水（Acqua）核心
        if (held.isOf(Items.HEART_OF_THE_SEA)) {
            if (ley < 0.55f) {
                sp.sendMessage(RainbowTextUtil.flowing("✟ 神之右席·原罪消除需地脉 ≥ 55%（当前 " + leyPct + "%）✟",
                        RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.2f, true, false), false);
                return ActionResult.SUCCESS;
            }
            if (!hasItems(sp, Items.HEART_OF_THE_SEA, 1) || !hasItems(sp, Items.DIAMOND_BLOCK, 2) || !hasItems(sp, Items.NETHER_STAR, 1)) {
                sp.sendMessage(RainbowTextUtil.flowing(
                        "✟ 【神之右席 · 后方之水】需要：海洋之心×1 + 钻石块×2 + 下界之星×1 + 地脉≥55% + 550魔力 ✟",
                        RainbowTextUtil.GOD_GOLD_PALETTE, 1.1f, false, false), false);
                return ActionResult.SUCCESS;
            }
            if (!PlayerMagicData.consumeMana(sp, 550f)) return ActionResult.SUCCESS;
            consumeItems(sp, Items.HEART_OF_THE_SEA, 1);
            consumeItems(sp, Items.DIAMOND_BLOCK, 2);
            consumeItems(sp, Items.NETHER_STAR, 1);
            sp.getInventory().offerOrDrop(new ItemStack(GungnirMod.ACQUA_MERCY_CORE));
            PlayerMagicData.unlockChristianTier(sp, 3);
            playRitualFx(sw, pos, 3, MagicCastEffectEntity.COLOR_FROST);
            sp.sendMessage(RainbowTextUtil.flowing("✟ 原罪消除！踏入神之右席，获得【后方之水 · 圣母的慈悲】 ✟",
                    RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.5f, true, false), false);
            return ActionResult.SUCCESS;
        }

        // 仪式 7（十字教顶点）：右方之火「神圣之右 · 伯利恒之星」
        if (held.isOf(Items.NETHER_STAR)) {
            if (!PlayerMagicData.hasLearnedChristianPreApexSpells(sp)) {
                sp.sendMessage(RainbowTextUtil.flowing(
                        "✟ 尚未领悟全部 5 项前置十字教术式！缺失：" + PlayerMagicData.getMissingChristianPreApexText(sp) + " ✟",
                        RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.3f, true, false), false);
                return ActionResult.SUCCESS;
            }
            if (ley < LeyLineManager.NEXUS_THRESHOLD) {
                sp.sendMessage(RainbowTextUtil.flowing(
                        "✟ 升华「伯利恒之星」需处于灵脉交汇点（地脉 ≥ 78%，当前 " + leyPct + "%）✟",
                        RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.3f, true, false), false);
                return ActionResult.SUCCESS;
            }
            if (!hasItems(sp, GungnirMod.VENTO_HAMMER_CORE, 1)
                    || !hasItems(sp, GungnirMod.TERRA_LIGHT_CORE, 1)
                    || !hasItems(sp, GungnirMod.ACQUA_MERCY_CORE, 1)
                    || !hasItems(sp, Items.NETHER_STAR, 3)
                    || !hasItems(sp, Items.GOLD_BLOCK, 8)) {
                sp.sendMessage(RainbowTextUtil.flowing(
                        "✟ 【十字教顶点 · 右方之火·伯利恒之星】需要：前方之风+左方之地+后方之水核心各1 + 下界之星×3 + 金块×8 + 灵脉≥78% + 1400魔力 ✟",
                        RainbowTextUtil.GOD_GOLD_PALETTE, 1.2f, true, false), false);
                return ActionResult.SUCCESS;
            }
            if (!PlayerMagicData.consumeMana(sp, 1400f)) return ActionResult.SUCCESS;
            consumeItems(sp, GungnirMod.VENTO_HAMMER_CORE, 1);
            consumeItems(sp, GungnirMod.TERRA_LIGHT_CORE, 1);
            consumeItems(sp, GungnirMod.ACQUA_MERCY_CORE, 1);
            consumeItems(sp, Items.NETHER_STAR, 3);
            consumeItems(sp, Items.GOLD_BLOCK, 8);

            sp.getInventory().offerOrDrop(new ItemStack(GungnirMod.FIAMMA_HOLY_RIGHT_CORE));
            PlayerMagicData.unlockChristianTier(sp, 4);
            playRitualFx(sw, pos, 4, MagicCastEffectEntity.COLOR_FIRE);
            sw.playSound(null, pos, ModSounds.PHASE_DESTROY, SoundCategory.PLAYERS, 3.0f, 1.0f);
            sp.sendMessage(RainbowTextUtil.rainbow("✟ 神圣之右完全解放！你已登临十字教顶点——执掌【右方之火 · 伯利恒之星】！ ✟", 1.8f, true), false);
            return ActionResult.SUCCESS;
        }

        // 默认指引
        PlayerMagicData.State st = PlayerMagicData.get(sp.getUuid());
        int learned = PlayerMagicData.getLearnedChristianCount(st);
        sp.sendMessage(RainbowTextUtil.flowing("✟ 5×5 大圣堂圣坛已就绪 | 地脉 " + leyPct + "% | 十字教术式 " + learned + "/6 ✟",
                RainbowTextUtil.GOD_GOLD_PALETTE, 1.3f, true, false), false);
        sp.sendMessage(RainbowTextUtil.flowing(
                "手持媒介右键仪式：[烈焰棒]=猎杀魔女之王 | [金苹果]=食人魔女 | [剑]=七天七刀&圣人 | [绿宝石块/石英块/海洋之心]=神之右席三席 | [下界之星]=伯利恒之星",
                RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.0f, false, false), false);
        return ActionResult.SUCCESS;
    }

    private static void playRitualFx(ServerWorld sw, BlockPos pos, int tier, int color) {
        MagicCastEffectEntity.spawn(sw, Vec3d.ofCenter(pos), 0f, tier, color);
        sw.spawnParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5,
                40 + tier * 20, 1.5, 2.0, 1.5, 0.12);
        sw.playSound(null, pos, ModSounds.MAGIC_CIRCLE, SoundCategory.BLOCKS, 2.2f, 0.9f + tier * 0.08f);
    }

    private static boolean hasItems(ServerPlayerEntity player, Item item, int required) {
        int count = 0;
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack st = player.getInventory().getStack(i);
            if (st.isOf(item)) count += st.getCount();
        }
        return count >= required;
    }

    private static void consumeItems(ServerPlayerEntity player, Item item, int amount) {
        int left = amount;
        for (int i = 0; i < player.getInventory().size() && left > 0; i++) {
            ItemStack st = player.getInventory().getStack(i);
            if (st.isOf(item)) {
                int take = Math.min(left, st.getCount());
                st.decrement(take);
                left -= take;
            }
        }
    }
}
