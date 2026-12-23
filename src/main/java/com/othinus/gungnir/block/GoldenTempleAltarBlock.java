package com.othinus.gungnir.block;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.magic.LeyLineManager;
import com.othinus.gungnir.magic.PlayerMagicData;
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
 * 5×5 布莱斯路秘仪神殿祭坛（黄金黎明体系核心仪式方块）：
 * 手持媒介右键举行仪式：
 * 1. 黑曜石 / 末影箱 → 狄翁·弗琼「不可预测黑盒子」
 * 2. 烈焰棒 → 柏德威（蕾薇妮雅·柏德威）「剑与杯之杖」(内阵 · 5°=6□)
 * 3. 金块 → 双顶点之一：麦奎恩·马瑟斯「四象秘仪圣典与布莱斯路秘宝」(10°=1□ 至圣者)
 * 4. 下界之星 → 双顶点之二：亚雷斯塔·克劳利「冲击之杖 · 十倍宇宙大爆炸」(10°=1□ 至圣者)
 */
public class GoldenTempleAltarBlock extends Block {

    public GoldenTempleAltarBlock(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (hand != Hand.MAIN_HAND) return ActionResult.PASS;
        if (world.isClient()) return ActionResult.SUCCESS;

        ServerPlayerEntity sp = (ServerPlayerEntity) player;
        ServerWorld sw = (ServerWorld) world;

        String missing = GoldenTempleMultiblock.validate(sw, pos);
        if (missing != null) {
            sp.sendMessage(RainbowTextUtil.flowing("✡ 5×5 布莱斯路神殿结构尚未完成：" + missing + " ✡",
                    RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.2f, true, false), false);
            sw.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.BLOCKS, 1.0f, 0.6f);
            return ActionResult.SUCCESS;
        }

        GoldenTempleMultiblock.spawnResonanceParticles(sw, pos);
        float ley = LeyLineManager.getLeyLineStrength(sw, sp.getChunkPos());
        int leyPct = Math.round(ley * 100);
        ItemStack held = sp.getMainHandStack();

        // 仪式 1：马瑟斯派 · 狄翁·弗琼「不可预测黑盒子」
        if (held.isOf(Items.OBSIDIAN) || held.isOf(Items.ENDER_CHEST)) {
            if (!hasItems(sp, Items.OBSIDIAN, 8) || !hasItems(sp, Items.ENDER_PEARL, 4) || !hasItems(sp, Items.GOLD_INGOT, 8)) {
                sp.sendMessage(RainbowTextUtil.flowing(
                        "✡ 【狄翁·弗琼 · 不可预测黑盒子】需要：黑曜石×8 + 末影珍珠×4 + 金锭×8 + 200魔力 ✡",
                        RainbowTextUtil.GOD_GOLD_PALETTE, 1.1f, false, false), false);
                return ActionResult.SUCCESS;
            }
            if (!PlayerMagicData.consumeMana(sp, 200f)) return ActionResult.SUCCESS;
            consumeItems(sp, Items.OBSIDIAN, 8);
            consumeItems(sp, Items.ENDER_PEARL, 4);
            consumeItems(sp, Items.GOLD_INGOT, 8);
            sp.getInventory().offerOrDrop(new ItemStack(GungnirMod.FORTUNE_BLACKBOX));
            PlayerMagicData.unlockGoldenTier(sp, 2);
            playRitualFx(sw, pos, 2, MagicCastEffectEntity.COLOR_COSMIC);
            sp.sendMessage(RainbowTextUtil.flowing("✡ 黑箱秘仪封印完毕！获得【狄翁·弗琼 · 不可预测黑盒子】 ✡",
                    RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.4f, true, false), false);
            return ActionResult.SUCCESS;
        }

        // 仪式 2：黎明晨光首领 · 柏德威（蕾薇妮雅·柏德威）「剑与杯之杖」
        if (held.isOf(Items.BLAZE_ROD)) {
            if (ley < 0.45f) {
                sp.sendMessage(RainbowTextUtil.flowing("✡ 铸造「剑与杯之杖」需地脉 ≥ 45%（当前 " + leyPct + "%）✡",
                        RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.2f, true, false), false);
                return ActionResult.SUCCESS;
            }
            if (!hasItems(sp, Items.BLAZE_ROD, 4) || !hasItems(sp, Items.DIAMOND_SWORD, 1)
                    || !hasItems(sp, Items.GOLD_BLOCK, 2) || !hasItems(sp, Items.AMETHYST_SHARD, 8)) {
                sp.sendMessage(RainbowTextUtil.flowing(
                        "✡ 【黎明晨光 · 剑与杯之杖】需要：烈焰棒×4 + 钻石剑×1 + 金块×2 + 紫水晶碎片×8 + 地脉≥45% + 360魔力 ✡",
                        RainbowTextUtil.GOD_GOLD_PALETTE, 1.1f, false, false), false);
                return ActionResult.SUCCESS;
            }
            if (!PlayerMagicData.consumeMana(sp, 360f)) return ActionResult.SUCCESS;
            consumeItems(sp, Items.BLAZE_ROD, 4);
            consumeItems(sp, Items.DIAMOND_SWORD, 1);
            consumeItems(sp, Items.GOLD_BLOCK, 2);
            consumeItems(sp, Items.AMETHYST_SHARD, 8);
            sp.getInventory().offerOrDrop(new ItemStack(GungnirMod.BIRDWAY_STAFF));
            PlayerMagicData.unlockGoldenTier(sp, 3);
            playRitualFx(sw, pos, 3, MagicCastEffectEntity.COLOR_FIRE);
            sp.sendMessage(RainbowTextUtil.flowing("✡ 内阵豁免达人晋升！获得柏德威象征武器【剑与杯之杖】 ✡",
                    RainbowTextUtil.GOD_GOLD_PALETTE, 1.4f, true, false), false);
            return ActionResult.SUCCESS;
        }

        // 仪式 3（双顶点之一）：麦奎恩·马瑟斯「四象秘仪圣典与布莱斯路秘宝」 (10°=1□ 至圣者)
        if (held.isOf(Items.GOLD_BLOCK)) {
            if (!PlayerMagicData.hasLearnedGoldenPreApexSpells(sp)) {
                sp.sendMessage(RainbowTextUtil.flowing(
                        "✡ 尚未领悟全部 3 项黄金黎明前置术式！缺失：" + PlayerMagicData.getMissingGoldenPreApexText(sp) + " ✡",
                        RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.3f, true, false), false);
                return ActionResult.SUCCESS;
            }
            if (ley < LeyLineManager.NEXUS_THRESHOLD) {
                sp.sendMessage(RainbowTextUtil.flowing(
                        "✡ 登临「10°=1□ 至圣者」需处于灵脉交汇点（地脉 ≥ 78%，当前 " + leyPct + "%）✡",
                        RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.3f, true, false), false);
                return ActionResult.SUCCESS;
            }
            if (!hasItems(sp, GungnirMod.MINOR_ARCANA_DECK, 1)
                    || !hasItems(sp, GungnirMod.FORTUNE_BLACKBOX, 1)
                    || !hasItems(sp, GungnirMod.BIRDWAY_STAFF, 1)
                    || !hasItems(sp, Items.GOLD_BLOCK, 8)
                    || !hasItems(sp, Items.NETHER_STAR, 2)) {
                sp.sendMessage(RainbowTextUtil.flowing(
                        "✡ 【黄金双顶点 · 马瑟斯·四象秘仪圣典】需要：小秘仪塔罗+黑盒子+剑与杯之杖各1 + 金块×8 + 下界之星×2 + 灵脉≥78% + 1400魔力 ✡",
                        RainbowTextUtil.GOD_GOLD_PALETTE, 1.2f, true, false), false);
                return ActionResult.SUCCESS;
            }
            if (!PlayerMagicData.consumeMana(sp, 1400f)) return ActionResult.SUCCESS;
            consumeItems(sp, GungnirMod.MINOR_ARCANA_DECK, 1);
            consumeItems(sp, GungnirMod.FORTUNE_BLACKBOX, 1);
            consumeItems(sp, GungnirMod.BIRDWAY_STAFF, 1);
            consumeItems(sp, Items.GOLD_BLOCK, 8);
            consumeItems(sp, Items.NETHER_STAR, 2);

            sp.getInventory().offerOrDrop(new ItemStack(GungnirMod.MATHERS_GRIMOIRE));
            PlayerMagicData.unlockGoldenTier(sp, 4);
            playRitualFx(sw, pos, 4, MagicCastEffectEntity.COLOR_GOLD);
            sw.playSound(null, pos, ModSounds.PHASE_DESTROY, SoundCategory.PLAYERS, 3.0f, 1.0f);
            sp.sendMessage(RainbowTextUtil.rainbow("✡ 黄金黎明创始者再临！登临「10°=1□ 至圣者」——执掌【马瑟斯 · 四象秘仪与布莱斯路秘宝】！ ✡", 1.7f, true), false);
            return ActionResult.SUCCESS;
        }

        // 仪式 4（双顶点之二）：亚雷斯塔·克劳利「冲击之杖 · 十倍宇宙大爆炸」 (10°=1□ 至圣者)
        if (held.isOf(Items.NETHER_STAR)) {
            if (!PlayerMagicData.hasLearnedGoldenPreApexSpells(sp)) {
                sp.sendMessage(RainbowTextUtil.flowing(
                        "✡ 尚未领悟全部 3 项黄金黎明前置术式！缺失：" + PlayerMagicData.getMissingGoldenPreApexText(sp) + " ✡",
                        RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.3f, true, false), false);
                return ActionResult.SUCCESS;
            }
            if (ley < LeyLineManager.NEXUS_THRESHOLD) {
                sp.sendMessage(RainbowTextUtil.flowing(
                        "✡ 铸造「冲击之杖」需处于灵脉交汇点（地脉 ≥ 78%，当前 " + leyPct + "%）✡",
                        RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.3f, true, false), false);
                return ActionResult.SUCCESS;
            }
            if (!hasItems(sp, GungnirMod.MINOR_ARCANA_DECK, 1)
                    || !hasItems(sp, GungnirMod.BIRDWAY_STAFF, 1)
                    || !hasItems(sp, Items.NETHERITE_INGOT, 4)
                    || !hasItems(sp, Items.NETHER_STAR, 3)
                    || !hasItems(sp, Items.AMETHYST_BLOCK, 8)) {
                sp.sendMessage(RainbowTextUtil.flowing(
                        "✡ 【黄金双顶点 · 亚雷斯塔·冲击之杖】需要：小秘仪塔罗+剑与杯之杖各1 + 下界合金锭×4 + 下界之星×3 + 紫水晶块×8 + 灵脉≥78% + 1400魔力 ✡",
                        RainbowTextUtil.GOD_GOLD_PALETTE, 1.2f, true, false), false);
                return ActionResult.SUCCESS;
            }
            if (!PlayerMagicData.consumeMana(sp, 1400f)) return ActionResult.SUCCESS;
            consumeItems(sp, GungnirMod.MINOR_ARCANA_DECK, 1);
            consumeItems(sp, GungnirMod.BIRDWAY_STAFF, 1);
            consumeItems(sp, Items.NETHERITE_INGOT, 4);
            consumeItems(sp, Items.NETHER_STAR, 3);
            consumeItems(sp, Items.AMETHYST_BLOCK, 8);

            sp.getInventory().offerOrDrop(new ItemStack(GungnirMod.BLASTING_ROD));
            PlayerMagicData.unlockGoldenTier(sp, 4);
            playRitualFx(sw, pos, 4, MagicCastEffectEntity.COLOR_COSMIC);
            sw.playSound(null, pos, ModSounds.PHASE_DESTROY, SoundCategory.PLAYERS, 3.0f, 0.9f);
            sp.sendMessage(RainbowTextUtil.rainbow("✡ 人类最强魔术师降临！登临「10°=1□ 至圣者」——执掌【亚雷斯塔 · 冲击之杖 (十倍宇宙大爆炸)】！ ✡", 1.7f, true), false);
            return ActionResult.SUCCESS;
        }

        // 默认指引
        PlayerMagicData.State st = PlayerMagicData.get(sp.getUuid());
        int learned = PlayerMagicData.getLearnedGoldenCount(st);
        sp.sendMessage(RainbowTextUtil.flowing("✡ 5×5 布莱斯路神殿祭坛已就绪 | 地脉 " + leyPct + "% | 黄金黎明术式 " + learned + "/6 ✡",
                RainbowTextUtil.GOD_GOLD_PALETTE, 1.3f, true, false), false);
        sp.sendMessage(RainbowTextUtil.flowing(
                "手持媒介右键仪式：[黑曜石]=不可预测黑盒子 | [烈焰棒]=剑与杯之杖 | [金块]=马瑟斯·四象秘仪(顶点) | [下界之星]=亚雷斯塔·冲击之杖(顶点)",
                RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.0f, false, false), false);
        return ActionResult.SUCCESS;
    }

    private static void playRitualFx(ServerWorld sw, BlockPos pos, int tier, int color) {
        MagicCastEffectEntity.spawn(sw, Vec3d.ofCenter(pos), 0f, tier, color);
        sw.spawnParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5,
                36 + tier * 16, 1.4, 1.8, 1.4, 0.1);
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
