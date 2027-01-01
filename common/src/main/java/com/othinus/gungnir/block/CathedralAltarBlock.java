package com.othinus.gungnir.block;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.magic.LeyLineManager;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.magic.SaintSystem;
import com.othinus.gungnir.platform.PlatformServices;
import com.othinus.gungnir.util.RainbowTextUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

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

    public CathedralAltarBlock(Properties settings) {
        super(settings);
    }

    @Override
    public InteractionResult use(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (world.isClientSide()) return InteractionResult.SUCCESS;

        ServerPlayer sp = (ServerPlayer) player;
        ServerLevel sw = (ServerLevel) world;

        // 1. 校验 5×5 大圣堂十字圣殿结构
        String missing = CathedralMultiblock.validate(sw, pos);
        if (missing != null) {
            sp.displayClientMessage(RainbowTextUtil.flowing("✟ 5×5 大圣堂结构尚未完成：" + missing + " ✟",
                    RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.2f, true, false), false);
            sw.playSound(null, pos, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 1.0f, 0.6f);
            return InteractionResult.SUCCESS;
        }

        CathedralMultiblock.spawnResonanceParticles(sw, pos);
        float ley = LeyLineManager.getLeyLineStrength(sw, sp.chunkPosition());
        int leyPct = Math.round(ley * 100);
        ItemStack held = sp.getMainHandItem();

        // 仪式 0：英国清教 · 魔道书原典「自动书记 (John's Pen)」
        if (held.is(GungnirMod.CHRISTIAN_GRIMOIRE_ITEM)) {
            if (!hasItems(sp, GungnirMod.CHRISTIAN_GRIMOIRE_ITEM, 1)
                    || !hasItems(sp, Items.BOOKSHELF, 4)
                    || !hasItems(sp, Items.GOLD_BLOCK, 2)
                    || !hasItems(sp, Items.AMETHYST_BLOCK, 4)) {
                sp.displayClientMessage(RainbowTextUtil.flowing(
                        "✟ 【英国清教 · 魔道书原典·自动书记】需要：《十字教魔导圣典》×1 + 书架×4 + 金块×2 + 紫水晶块×4 + 320魔力 ✟",
                        RainbowTextUtil.GOD_GOLD_PALETTE, 1.1f, false, false), false);
                return InteractionResult.SUCCESS;
            }
            if (!PlayerMagicData.consumeMana(sp, 320f)) return InteractionResult.SUCCESS;
            consumeItems(sp, GungnirMod.CHRISTIAN_GRIMOIRE_ITEM, 1);
            consumeItems(sp, Items.BOOKSHELF, 4);
            consumeItems(sp, Items.GOLD_BLOCK, 2);
            consumeItems(sp, Items.AMETHYST_BLOCK, 4);
            sp.getInventory().placeItemBackInInventory(new ItemStack(GungnirMod.JOHNS_PEN_GRIMOIRE));
            PlayerMagicData.unlockChristianTier(sp, 2);
            playRitualFx(sw, pos, 3, MagicCastEffectEntity.COLOR_COSMIC);
            sp.displayClientMessage(RainbowTextUtil.flowing("✟ 103,000 册魔道书共鸣！获得【魔道书原典 · 自动书记 (John's Pen)】 ✟",
                    RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.4f, true, false), false);
            return InteractionResult.SUCCESS;
        }

        // 仪式 1：英国清教 · 史提尔「猎杀魔女之王 (Innocentius)」符文核心
        if (held.is(Items.BLAZE_ROD)) {
            if (!hasItems(sp, Items.BLAZE_ROD, 4) || !hasItems(sp, Items.PAPER, 16) || !hasItems(sp, Items.GOLD_INGOT, 8)) {
                sp.displayClientMessage(RainbowTextUtil.flowing(
                        "✟ 【英国清教 · 猎杀魔女之王】需要：烈焰棒×4 + 纸(符文纸)×16 + 金锭×8 + 180魔力 ✟",
                        RainbowTextUtil.GOD_GOLD_PALETTE, 1.1f, false, false), false);
                return InteractionResult.SUCCESS;
            }
            if (!PlayerMagicData.consumeMana(sp, 180f)) return InteractionResult.SUCCESS;
            consumeItems(sp, Items.BLAZE_ROD, 4);
            consumeItems(sp, Items.PAPER, 16);
            consumeItems(sp, Items.GOLD_INGOT, 8);
            sp.getInventory().placeItemBackInInventory(new ItemStack(GungnirMod.INNOCENTIUS_CORE));
            PlayerMagicData.unlockChristianTier(sp, 2);
            playRitualFx(sw, pos, 2, MagicCastEffectEntity.COLOR_FIRE);
            sp.displayClientMessage(RainbowTextUtil.flowing("✟ 符文刻印完毕！获得【猎杀魔女之王 · 纯白之炎】核心 ✟",
                    RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.4f, true, false), false);
            return InteractionResult.SUCCESS;
        }

        // 仪式 2：俄罗斯成教 · 歼灭白书瓦西里莎「食人魔女圣像 · 生命之水」
        if (held.is(Items.GOLDEN_APPLE)) {
            if (!hasItems(sp, Items.GOLDEN_APPLE, 4) || !hasItems(sp, Items.GHAST_TEAR, 2) || !hasItems(sp, Items.GOLD_INGOT, 8)) {
                sp.displayClientMessage(RainbowTextUtil.flowing(
                        "✟ 【俄罗斯成教 · 食人魔女圣像】需要：金苹果×4 + 恶魂之泪×2 + 金锭×8 + 200魔力 ✟",
                        RainbowTextUtil.GOD_GOLD_PALETTE, 1.1f, false, false), false);
                return InteractionResult.SUCCESS;
            }
            if (!PlayerMagicData.consumeMana(sp, 200f)) return InteractionResult.SUCCESS;
            consumeItems(sp, Items.GOLDEN_APPLE, 4);
            consumeItems(sp, Items.GHAST_TEAR, 2);
            consumeItems(sp, Items.GOLD_INGOT, 8);
            sp.getInventory().placeItemBackInInventory(new ItemStack(GungnirMod.BABA_YAGA_RELIC));
            PlayerMagicData.unlockChristianTier(sp, 2);
            playRitualFx(sw, pos, 2, MagicCastEffectEntity.COLOR_GOLD);
            sp.displayClientMessage(RainbowTextUtil.flowing("✟ 歼灭白书秘仪达成！获得【食人魔女圣像 · 生命之水】 ✟",
                    RainbowTextUtil.GOD_GOLD_PALETTE, 1.4f, true, false), false);
            return InteractionResult.SUCCESS;
        }

        // 仪式 3：天草式 · 圣人神裂火织「七天七刀」& 十字教圣人体质觉醒
        if (held.is(Items.NETHERITE_SWORD) || held.is(Items.DIAMOND_SWORD)) {
            if (ley < 0.45f) {
                sp.displayClientMessage(RainbowTextUtil.flowing("✟ 圣人共鸣需地脉 ≥ 45%（当前 " + leyPct + "%）✟",
                        RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.2f, true, false), false);
                return InteractionResult.SUCCESS;
            }
            Item swordItem = held.is(Items.NETHERITE_SWORD) ? Items.NETHERITE_SWORD : Items.DIAMOND_SWORD;
            if (!hasItems(sp, swordItem, 1) || !hasItems(sp, Items.TOTEM_OF_UNDYING, 2) || !hasItems(sp, Items.GOLD_BLOCK, 2)) {
                sp.displayClientMessage(RainbowTextUtil.flowing(
                        "✟ 【天草式 · 圣人神裂觉醒】需要：钻石/下界合金剑×1 + 不死图腾×2 + 金块×2 + 地脉≥45% + 420魔力 ✟",
                        RainbowTextUtil.GOD_GOLD_PALETTE, 1.1f, false, false), false);
                return InteractionResult.SUCCESS;
            }
            if (!PlayerMagicData.consumeMana(sp, 420f)) return InteractionResult.SUCCESS;
            consumeItems(sp, swordItem, 1);
            consumeItems(sp, Items.TOTEM_OF_UNDYING, 2);
            consumeItems(sp, Items.GOLD_BLOCK, 2);
            SaintSystem.awakenSaint(sp, SaintSystem.SaintType.CHRISTIAN_STIGMA);
            ItemStack shichiten = PlatformServices.INSTANCE.resolveNamedSlashBlade(
                    sw.registryAccess(), "shichiten_shichitou", new ItemStack(GungnirMod.SHICHITEN_SHICHITOU));
            sp.getInventory().placeItemBackInInventory(shichiten);
            PlayerMagicData.unlockChristianTier(sp, 2);
            playRitualFx(sw, pos, 3, MagicCastEffectEntity.COLOR_GOLD);
            sp.displayClientMessage(RainbowTextUtil.rainbow("✟ 偶像理论共鸣！觉醒「十字教圣人」体质并铸就【七天七刀】！按 [X] 解放圣人崩坏 ✟", 1.5f, true), false);
            return InteractionResult.SUCCESS;
        }

        // 仪式 4：神之右席 · 前方之风（Vento）核心
        if (held.is(Items.EMERALD_BLOCK)) {
            if (ley < 0.55f) {
                sp.displayClientMessage(RainbowTextUtil.flowing("✟ 神之右席·原罪消除需地脉 ≥ 55%（当前 " + leyPct + "%）✟",
                        RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.2f, true, false), false);
                return InteractionResult.SUCCESS;
            }
            if (!hasItems(sp, Items.EMERALD_BLOCK, 2) || !hasItems(sp, Items.IRON_BLOCK, 4) || !hasItems(sp, Items.NETHER_STAR, 1)) {
                sp.displayClientMessage(RainbowTextUtil.flowing(
                        "✟ 【神之右席 · 前方之风】需要：绿宝石块×2 + 铁块×4 + 下界之星×1 + 地脉≥55% + 550魔力 ✟",
                        RainbowTextUtil.GOD_GOLD_PALETTE, 1.1f, false, false), false);
                return InteractionResult.SUCCESS;
            }
            if (!PlayerMagicData.consumeMana(sp, 550f)) return InteractionResult.SUCCESS;
            consumeItems(sp, Items.EMERALD_BLOCK, 2);
            consumeItems(sp, Items.IRON_BLOCK, 4);
            consumeItems(sp, Items.NETHER_STAR, 1);
            sp.getInventory().placeItemBackInInventory(new ItemStack(GungnirMod.VENTO_HAMMER_CORE));
            PlayerMagicData.unlockChristianTier(sp, 3);
            playRitualFx(sw, pos, 3, MagicCastEffectEntity.COLOR_THUNDER);
            sp.displayClientMessage(RainbowTextUtil.flowing("✟ 原罪消除！踏入神之右席，获得【前方之风 · 天罚核心】 ✟",
                    RainbowTextUtil.GOD_GOLD_PALETTE, 1.5f, true, false), false);
            return InteractionResult.SUCCESS;
        }

        // 仪式 5：神之右席 · 左方之地（Terra）核心
        if (held.is(Items.QUARTZ_BLOCK)) {
            if (ley < 0.55f) {
                sp.displayClientMessage(RainbowTextUtil.flowing("✟ 神之右席·原罪消除需地脉 ≥ 55%（当前 " + leyPct + "%）✟",
                        RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.2f, true, false), false);
                return InteractionResult.SUCCESS;
            }
            if (!hasItems(sp, Items.QUARTZ_BLOCK, 16) || !hasItems(sp, Items.GOLD_BLOCK, 2) || !hasItems(sp, Items.NETHER_STAR, 1)) {
                sp.displayClientMessage(RainbowTextUtil.flowing(
                        "✟ 【神之右席 · 左方之地】需要：石英块×16 + 金块×2 + 下界之星×1 + 地脉≥55% + 550魔力 ✟",
                        RainbowTextUtil.GOD_GOLD_PALETTE, 1.1f, false, false), false);
                return InteractionResult.SUCCESS;
            }
            if (!PlayerMagicData.consumeMana(sp, 550f)) return InteractionResult.SUCCESS;
            consumeItems(sp, Items.QUARTZ_BLOCK, 16);
            consumeItems(sp, Items.GOLD_BLOCK, 2);
            consumeItems(sp, Items.NETHER_STAR, 1);
            sp.getInventory().placeItemBackInInventory(new ItemStack(GungnirMod.TERRA_LIGHT_CORE));
            PlayerMagicData.unlockChristianTier(sp, 3);
            playRitualFx(sw, pos, 3, MagicCastEffectEntity.COLOR_GOLD);
            sp.displayClientMessage(RainbowTextUtil.flowing("✟ 原罪消除！踏入神之右席，获得【左方之地 · 光之处刑】 ✟",
                    RainbowTextUtil.GOD_GOLD_PALETTE, 1.5f, true, false), false);
            return InteractionResult.SUCCESS;
        }

        // 仪式 6：神之右席 · 后方之水（Acqua）核心
        if (held.is(Items.HEART_OF_THE_SEA)) {
            if (ley < 0.55f) {
                sp.displayClientMessage(RainbowTextUtil.flowing("✟ 神之右席·原罪消除需地脉 ≥ 55%（当前 " + leyPct + "%）✟",
                        RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.2f, true, false), false);
                return InteractionResult.SUCCESS;
            }
            if (!hasItems(sp, Items.HEART_OF_THE_SEA, 1) || !hasItems(sp, Items.DIAMOND_BLOCK, 2) || !hasItems(sp, Items.NETHER_STAR, 1)) {
                sp.displayClientMessage(RainbowTextUtil.flowing(
                        "✟ 【神之右席 · 后方之水】需要：海洋之心×1 + 钻石块×2 + 下界之星×1 + 地脉≥55% + 550魔力 ✟",
                        RainbowTextUtil.GOD_GOLD_PALETTE, 1.1f, false, false), false);
                return InteractionResult.SUCCESS;
            }
            if (!PlayerMagicData.consumeMana(sp, 550f)) return InteractionResult.SUCCESS;
            consumeItems(sp, Items.HEART_OF_THE_SEA, 1);
            consumeItems(sp, Items.DIAMOND_BLOCK, 2);
            consumeItems(sp, Items.NETHER_STAR, 1);
            sp.getInventory().placeItemBackInInventory(new ItemStack(GungnirMod.ACQUA_MERCY_CORE));
            PlayerMagicData.unlockChristianTier(sp, 3);
            playRitualFx(sw, pos, 3, MagicCastEffectEntity.COLOR_FROST);
            sp.displayClientMessage(RainbowTextUtil.flowing("✟ 原罪消除！踏入神之右席，获得【后方之水 · 圣母的慈悲】 ✟",
                    RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.5f, true, false), false);
            return InteractionResult.SUCCESS;
        }

        // 仪式 7（十字教顶点）：右方之火「神圣之右 · 伯利恒之星」
        if (held.is(Items.NETHER_STAR)) {
            if (!PlayerMagicData.hasLearnedChristianPreApexSpells(sp)) {
                sp.displayClientMessage(RainbowTextUtil.flowing(
                        "✟ 尚未领悟全部 5 项前置十字教术式！缺失：" + PlayerMagicData.getMissingChristianPreApexText(sp) + " ✟",
                        RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.3f, true, false), false);
                return InteractionResult.SUCCESS;
            }
            if (ley < LeyLineManager.NEXUS_THRESHOLD) {
                sp.displayClientMessage(RainbowTextUtil.flowing(
                        "✟ 升华「伯利恒之星」需处于灵脉交汇点（地脉 ≥ 78%，当前 " + leyPct + "%）✟",
                        RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.3f, true, false), false);
                return InteractionResult.SUCCESS;
            }
            if (!hasItems(sp, GungnirMod.VENTO_HAMMER_CORE, 1)
                    || !hasItems(sp, GungnirMod.TERRA_LIGHT_CORE, 1)
                    || !hasItems(sp, GungnirMod.ACQUA_MERCY_CORE, 1)
                    || !hasItems(sp, Items.NETHER_STAR, 3)
                    || !hasItems(sp, Items.GOLD_BLOCK, 8)) {
                sp.displayClientMessage(RainbowTextUtil.flowing(
                        "✟ 【十字教顶点 · 右方之火·伯利恒之星】需要：前方之风+左方之地+后方之水核心各1 + 下界之星×3 + 金块×8 + 灵脉≥78% + 1400魔力 ✟",
                        RainbowTextUtil.GOD_GOLD_PALETTE, 1.2f, true, false), false);
                return InteractionResult.SUCCESS;
            }
            if (!PlayerMagicData.consumeMana(sp, 1400f)) return InteractionResult.SUCCESS;
            consumeItems(sp, GungnirMod.VENTO_HAMMER_CORE, 1);
            consumeItems(sp, GungnirMod.TERRA_LIGHT_CORE, 1);
            consumeItems(sp, GungnirMod.ACQUA_MERCY_CORE, 1);
            consumeItems(sp, Items.NETHER_STAR, 3);
            consumeItems(sp, Items.GOLD_BLOCK, 8);

            sp.getInventory().placeItemBackInInventory(new ItemStack(GungnirMod.FIAMMA_HOLY_RIGHT_CORE));
            PlayerMagicData.unlockChristianTier(sp, 4);
            playRitualFx(sw, pos, 4, MagicCastEffectEntity.COLOR_FIRE);
            sw.playSound(null, pos, ModSounds.PHASE_DESTROY, SoundSource.PLAYERS, 3.0f, 1.0f);
            sp.displayClientMessage(RainbowTextUtil.rainbow("✟ 神圣之右完全解放！你已登临十字教顶点——执掌【右方之火 · 伯利恒之星】！ ✟", 1.8f, true), false);
            return InteractionResult.SUCCESS;
        }

        // 默认指引
        PlayerMagicData.State st = PlayerMagicData.get(sp.getUUID());
        int learned = PlayerMagicData.getLearnedChristianCount(st);
        sp.displayClientMessage(RainbowTextUtil.flowing("✟ 5×5 大圣堂圣坛已就绪 | 地脉 " + leyPct + "% | 十字教术式 " + learned + "/6 ✟",
                RainbowTextUtil.GOD_GOLD_PALETTE, 1.3f, true, false), false);
        sp.displayClientMessage(RainbowTextUtil.flowing(
                "手持媒介右键仪式：[烈焰棒]=猎杀魔女之王 | [金苹果]=食人魔女 | [剑]=七天七刀&圣人 | [绿宝石块/石英块/海洋之心]=神之右席三席 | [下界之星]=伯利恒之星",
                RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.0f, false, false), false);
        return InteractionResult.SUCCESS;
    }

    private static void playRitualFx(ServerLevel sw, BlockPos pos, int tier, int color) {
        MagicCastEffectEntity.spawn(sw, Vec3.atCenterOf(pos), 0f, tier, color);
        sw.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5,
                40 + tier * 20, 1.5, 2.0, 1.5, 0.12);
        sw.playSound(null, pos, ModSounds.MAGIC_CIRCLE, SoundSource.BLOCKS, 2.2f, 0.9f + tier * 0.08f);
    }

    private static boolean hasItems(ServerPlayer player, Item item, int required) {
        int count = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (st.is(item)) count += st.getCount();
        }
        return count >= required;
    }

    private static void consumeItems(ServerPlayer player, Item item, int amount) {
        int left = amount;
        for (int i = 0; i < player.getInventory().getContainerSize() && left > 0; i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (st.is(item)) {
                int take = Math.min(left, st.getCount());
                st.shrink(take);
                left -= take;
            }
        }
    }
}
