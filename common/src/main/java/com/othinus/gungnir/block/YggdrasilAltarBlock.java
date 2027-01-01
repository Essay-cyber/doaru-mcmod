package com.othinus.gungnir.block;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.magic.LeyLineManager;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.magic.SaintSystem;
import com.othinus.gungnir.platform.PlatformServices;
import com.othinus.gungnir.util.RainbowTextUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * 7×7 世界树神殿仪式祭坛（硬核多节点北欧晋升路线）：
 * 1. 必须先完整搭建 7×7 多方块世界树神殿结构；
 * 2. 节点 1：锻造「女武神之枪」
 * 3. 节点 2（雷神/全能神托尔支线）：锻造「全能神·托尔雷核」
 * 4. 节点 3：集齐全部 6/6 北欧术式 + 高阶媒介 → 晋升「半步魔神」
 * 5. 节点 4：灵脉交汇点（≥78%）+ 6/6 北欧术式 + 终极媒介 → 铸就「主神之枪（Gungnir）」晋升完美魔神！
 */
public class YggdrasilAltarBlock extends Block {

    public YggdrasilAltarBlock(Properties settings) {
        super(settings);
    }

    @Override
    public InteractionResult use(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (world.isClientSide() || !(player instanceof ServerPlayer sp) || hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.SUCCESS;
        }

        ServerLevel sw = sp.serverLevel();

        // 强制校验 7×7 多方块世界树神殿祭坛结构
        String structError = YggdrasilMultiblock.validate(sw, pos);
        if (structError != null) {
            sp.displayClientMessage(Component.literal("§c[7×7 世界树神殿结构未完成] §f" + structError), false);
            sp.displayClientMessage(Component.literal("§7提示：右键《北欧卢恩魔导书》可查看完整的 7×7 神殿搭建口诀。"), false);
            sw.playSound(null, pos, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 1.0f, 0.5f);
            return InteractionResult.SUCCESS;
        }

        YggdrasilMultiblock.spawnResonanceParticles(sw, pos);
        float ley = LeyLineManager.getLeyLineStrength(sw, new ChunkPos(pos));
        int leyPct = Math.round(ley * 100);
        boolean allSpells = PlayerMagicData.hasLearnedAllNorseSpells(sp);

        // === 节点 4：主神之枪（完美魔神）最终仪式 ===
        if (hasItems(sp, GungnirMod.INCOMPLETE_MAGIC_GOD_CORE, 1)
                && hasItems(sp, Items.NETHERITE_BLOCK, 1)
                && hasItems(sp, Items.NETHER_STAR, 2)
                && hasItems(sp, Items.DRAGON_BREATH, 8)
                && hasItems(sp, GungnirMod.RUNE_STONE_ITEM, 64)) {
            if (!allSpells) {
                sp.displayClientMessage(Component.literal("§c[主神之枪仪式受阻] 必须先领悟全部 6/6 北欧术式！尚缺：" + PlayerMagicData.getMissingNorseSpellsText(sp)), false);
                return InteractionResult.SUCCESS;
            }
            if (ley < LeyLineManager.NEXUS_THRESHOLD) {
                sp.displayClientMessage(Component.literal("§c[主神之枪仪式受阻] 必须位于「灵脉交汇点」(地脉≥78%)！当前地脉仅 " + leyPct + "%"), false);
                return InteractionResult.SUCCESS;
            }
            if (!PlayerMagicData.consumeMana(sp, 1800f)) return InteractionResult.SUCCESS;

            consumeItems(sp, GungnirMod.INCOMPLETE_MAGIC_GOD_CORE, 1);
            consumeItems(sp, Items.NETHERITE_BLOCK, 1);
            consumeItems(sp, Items.NETHER_STAR, 2);
            consumeItems(sp, Items.DRAGON_BREATH, 8);
            consumeItems(sp, GungnirMod.RUNE_STONE_ITEM, 64);

            giveOrDrop(sp, new ItemStack(GungnirMod.GUNGNIR_ITEM));
            playRitualFx(sw, pos, true);
            sp.displayClientMessage(RainbowTextUtil.rainbow("✦ 最终仪式达成！全术式贯通，50% 固定为百之百——主神之枪降世！ ✦", 1.6f, true), false);
            return InteractionResult.SUCCESS;
        }

        // === 节点 3：半步魔神仪式（需 6/6 北欧术式全掌握） ===
        if (hasItems(sp, GungnirMod.VALKYRIE_SPEAR_ITEM, 1)
                && hasItems(sp, Items.NETHER_STAR, 2)
                && hasItems(sp, Items.ENDER_EYE, 8)
                && hasItems(sp, Items.CRYING_OBSIDIAN, 8)
                && hasItems(sp, GungnirMod.RUNE_STONE_ITEM, 32)) {
            if (!allSpells) {
                sp.displayClientMessage(Component.literal("§c[半步魔神仪式受阻] 必须先领悟全部 6/6 北欧术式！尚缺：" + PlayerMagicData.getMissingNorseSpellsText(sp)), false);
                return InteractionResult.SUCCESS;
            }
            if (ley < 0.65f) {
                sp.displayClientMessage(Component.literal("§c[半步魔神仪式受阻] 需要地脉浓度 ≥ 65%！当前地脉仅 " + leyPct + "%"), false);
                return InteractionResult.SUCCESS;
            }
            if (!PlayerMagicData.consumeMana(sp, 650f)) return InteractionResult.SUCCESS;

            consumeItems(sp, GungnirMod.VALKYRIE_SPEAR_ITEM, 1);
            consumeItems(sp, Items.NETHER_STAR, 2);
            consumeItems(sp, Items.ENDER_EYE, 8);
            consumeItems(sp, Items.CRYING_OBSIDIAN, 8);
            consumeItems(sp, GungnirMod.RUNE_STONE_ITEM, 32);

            giveOrDrop(sp, new ItemStack(GungnirMod.INCOMPLETE_MAGIC_GOD_CORE));
            PlayerMagicData.unlockNorseTier(sp, PlayerMagicData.TIER_HALF_MAGIC_GOD);
            playRitualFx(sw, pos, false);
            sp.displayClientMessage(RainbowTextUtil.flowing("✦ 仪式达成！你已踏足「半步魔神」之境（50% 无限可能性） ✦",
                    RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.4f, true, false), false);
            return InteractionResult.SUCCESS;
        }

        // === 支线：欧雷尔斯 · 王座候补核心仪式 ===
        if (hasItems(sp, Items.NETHER_STAR, 1)
                && hasItems(sp, Items.HEART_OF_THE_SEA, 1)
                && hasItems(sp, Items.GOLD_BLOCK, 4)
                && hasItems(sp, GungnirMod.RUNE_STONE_ITEM, 24)) {
            if (!PlayerMagicData.get(sp.getUUID()).learnedSpells.contains(PlayerMagicData.SPELL_FROST_GIANT)) {
                sp.displayClientMessage(Component.literal("§c[欧雷尔斯支线受阻] 请先使用「冰霜卢恩石板」领悟『霜巨人极寒』术式！"), false);
                return InteractionResult.SUCCESS;
            }
            if (ley < 0.60f) {
                sp.displayClientMessage(Component.literal("§c[欧雷尔斯支线受阻] 需要地脉浓度 ≥ 60%！当前地脉仅 " + leyPct + "%"), false);
                return InteractionResult.SUCCESS;
            }
            if (!PlayerMagicData.consumeMana(sp, 550f)) return InteractionResult.SUCCESS;

            consumeItems(sp, Items.NETHER_STAR, 1);
            consumeItems(sp, Items.HEART_OF_THE_SEA, 1);
            consumeItems(sp, Items.GOLD_BLOCK, 4);
            consumeItems(sp, GungnirMod.RUNE_STONE_ITEM, 24);

            giveOrDrop(sp, new ItemStack(GungnirMod.OLLERUS_THRONE_CORE));
            PlayerMagicData.unlockNorseTier(sp, PlayerMagicData.TIER_YGGDRASIL_PRIEST);
            playRitualFx(sw, pos, false);
            sp.displayClientMessage(RainbowTextUtil.flowing("✦ 王座候补达成！获得「欧雷尔斯 · 王座候补核心」（妖精化与北欧冲击） ✦",
                    com.othinus.gungnir.item.AaaArmorItem.AAA_CYBER_PALETTE, 1.4f, true, false), false);
            return InteractionResult.SUCCESS;
        }

        // === 支线：王室圣人 · 席微亚觉醒仪式 ===
        if (hasItems(sp, Items.TOTEM_OF_UNDYING, 2)
                && hasItems(sp, Items.NETHERITE_INGOT, 2)
                && hasItems(sp, Items.DIAMOND_BLOCK, 2)
                && hasItems(sp, GungnirMod.RUNE_STONE_ITEM, 24)) {
            if (ley < 0.60f) {
                sp.displayClientMessage(Component.literal("§c[席微亚觉醒受阻] 需要地脉浓度 ≥ 60%！当前地脉仅 " + leyPct + "%"), false);
                return InteractionResult.SUCCESS;
            }
            if (!PlayerMagicData.consumeMana(sp, 500f)) return InteractionResult.SUCCESS;

            consumeItems(sp, Items.TOTEM_OF_UNDYING, 2);
            consumeItems(sp, Items.NETHERITE_INGOT, 2);
            consumeItems(sp, Items.DIAMOND_BLOCK, 2);
            consumeItems(sp, GungnirMod.RUNE_STONE_ITEM, 24);

            SaintSystem.awakenSaint(sp, SaintSystem.SaintType.ROYAL_SILVIA);
            giveOrDrop(sp, new ItemStack(GungnirMod.SILVIA_GAUNTLET));
            playRitualFx(sw, pos, false);
            sp.displayClientMessage(RainbowTextUtil.flowing("✦ 偶像理论极限共鸣！觉醒「王室圣人 · 席微亚」体质并获赠王室圣人战甲手套！ ✦",
                    RainbowTextUtil.GOD_GOLD_PALETTE, 1.4f, true, false), false);
            return InteractionResult.SUCCESS;
        }

        // === 节点 2.5（圣人支线）：布伦希德 · 北欧女武神圣人觉醒仪式 ===
        if (hasItems(sp, GungnirMod.VALKYRIE_SPEAR_ITEM, 1)
                && hasItems(sp, Items.TOTEM_OF_UNDYING, 2)
                && hasItems(sp, Items.GOLDEN_APPLE, 4)
                && hasItems(sp, GungnirMod.RUNE_STONE_ITEM, 24)) {
            if (!PlayerMagicData.get(sp.getUUID()).learnedSpells.contains(PlayerMagicData.SPELL_VALKYRIE_CHARGE)) {
                sp.displayClientMessage(Component.literal("§c[圣人觉醒受阻] 请先使用「女武神之枪」领悟『女武神突刺』术式！"), false);
                return InteractionResult.SUCCESS;
            }
            if (ley < 0.55f) {
                sp.displayClientMessage(Component.literal("§c[圣人觉醒受阻] 需要地脉浓度 ≥ 55%！当前地脉仅 " + leyPct + "%"), false);
                return InteractionResult.SUCCESS;
            }
            if (!PlayerMagicData.consumeMana(sp, 450f)) return InteractionResult.SUCCESS;

            consumeItems(sp, GungnirMod.VALKYRIE_SPEAR_ITEM, 1);
            consumeItems(sp, Items.TOTEM_OF_UNDYING, 2);
            consumeItems(sp, Items.GOLDEN_APPLE, 4);
            consumeItems(sp, GungnirMod.RUNE_STONE_ITEM, 24);

            SaintSystem.awakenSaint(sp, SaintSystem.SaintType.NORSE_VALKYRIE);
            ItemStack valkyrieBlade = PlatformServices.INSTANCE.resolveNamedSlashBlade(
                    sw.registryAccess(), "valkyrie_saint_blade", new ItemStack(GungnirMod.VALKYRIE_SAINT_BLADE));
            giveOrDrop(sp, valkyrieBlade);
            playRitualFx(sw, pos, false);
            sp.displayClientMessage(RainbowTextUtil.flowing("✦ 偶像理论共鸣！觉醒「北欧圣人 · 女武神（布伦希德）」体质并获赠女武神圣人巨剑！ ✦",
                    RainbowTextUtil.GOD_GOLD_PALETTE, 1.4f, true, false), false);
            return InteractionResult.SUCCESS;
        }

        // === 节点 2（支线）：雷神 / 全能神托尔雷核仪式 ===
        if (hasItems(sp, Items.NETHER_STAR, 1)
                && hasItems(sp, Items.LIGHTNING_ROD, 4)
                && hasItems(sp, Items.DIAMOND_BLOCK, 2)
                && hasItems(sp, GungnirMod.RUNE_STONE_ITEM, 16)) {
            if (!PlayerMagicData.get(sp.getUUID()).learnedSpells.contains(PlayerMagicData.SPELL_THOR_THUNDER)) {
                sp.displayClientMessage(Component.literal("§c[托尔支线受阻] 请先使用「雷霆卢恩石板」领悟『托尔之雷』术式！"), false);
                return InteractionResult.SUCCESS;
            }
            if (ley < 0.50f) {
                sp.displayClientMessage(Component.literal("§c[托尔支线受阻] 需要地脉浓度 ≥ 50%！当前地脉仅 " + leyPct + "%"), false);
                return InteractionResult.SUCCESS;
            }
            if (!PlayerMagicData.consumeMana(sp, 500f)) return InteractionResult.SUCCESS;

            consumeItems(sp, Items.NETHER_STAR, 1);
            consumeItems(sp, Items.LIGHTNING_ROD, 4);
            consumeItems(sp, Items.DIAMOND_BLOCK, 2);
            consumeItems(sp, GungnirMod.RUNE_STONE_ITEM, 16);

            giveOrDrop(sp, new ItemStack(GungnirMod.ALMIGHTY_THOR_CORE));
            PlayerMagicData.unlockNorseTier(sp, PlayerMagicData.TIER_YGGDRASIL_PRIEST);
            playRitualFx(sw, pos, false);
            sp.displayClientMessage(RainbowTextUtil.flowing("✦ 雷神支线达成！获得「全能神 · 托尔雷核」 ✦",
                    com.othinus.gungnir.item.AaaArmorItem.AAA_CYBER_PALETTE, 1.4f, true, false), false);
            return InteractionResult.SUCCESS;
        }

        // === 节点 1：女武神之枪仪式 ===
        if (hasItems(sp, Items.DIAMOND_SWORD, 1)
                && hasItems(sp, Items.GOLD_BLOCK, 2)
                && hasItems(sp, GungnirMod.RUNE_STONE_ITEM, 8)) {
            if (!PlayerMagicData.consumeMana(sp, 200f)) return InteractionResult.SUCCESS;

            consumeItems(sp, Items.DIAMOND_SWORD, 1);
            consumeItems(sp, Items.GOLD_BLOCK, 2);
            consumeItems(sp, GungnirMod.RUNE_STONE_ITEM, 8);

            giveOrDrop(sp, new ItemStack(GungnirMod.VALKYRIE_SPEAR_ITEM));
            PlayerMagicData.unlockNorseTier(sp, PlayerMagicData.TIER_YGGDRASIL_PRIEST);
            playRitualFx(sw, pos, false);
            sp.displayClientMessage(RainbowTextUtil.flowing("✦ 仪式达成！锻造北欧神枪「女武神之枪」 ✦",
                    RainbowTextUtil.GOD_GOLD_PALETTE, 1.3f, true, false), false);
            return InteractionResult.SUCCESS;
        }

        // 材料不足时播报完整 4 节点仪式要求与当前术式进度
        int learned = PlayerMagicData.getLearnedNorseCount(PlayerMagicData.get(sp.getUUID()));
        sp.displayClientMessage(RainbowTextUtil.flowing("═══ 7×7 世界树神殿祭坛 (地脉:" + leyPct + "% | 北欧术式:" + learned + "/6) ═══",
                RainbowTextUtil.GOD_GOLD_PALETTE, 1.1f, true, false), false);
        sp.displayClientMessage(Component.literal("§e[节点1 · 女武神之枪] §f钻石剑×1 + 金块×2 + 卢恩石×8 + 200魔力"), false);
        sp.displayClientMessage(Component.literal("§6[支线 · 北欧圣人觉醒(布伦希德)] §f已学女武神突刺 + 女武神之枪×1 + 不死图腾×2 + 金苹果×4 + 卢恩石×24 + 地脉≥55% + 450魔力"), false);
        sp.displayClientMessage(Component.literal("§b[支线 · 全能神托尔雷核] §f已学托尔之雷 + 下界之星×1 + 避雷针×4 + 钻石块×2 + 卢恩石×16 + 地脉≥50% + 500魔力"), false);
        sp.displayClientMessage(Component.literal("§3[支线 · 欧雷尔斯王座核心] §f已学霜巨人极寒 + 下界之星×1 + 海洋之心×1 + 金块×4 + 卢恩石×24 + 地脉≥60% + 550魔力"), false);
        sp.displayClientMessage(Component.literal("§e[支线 · 圣人席微亚觉醒] §f不死图腾×2 + 下界合金锭×2 + 钻石块×2 + 卢恩石×24 + 地脉≥60% + 500魔力"), false);
        sp.displayClientMessage(Component.literal("§d[节点3 · 半步魔神核心] §f全部6/6北欧术式 + 女武神之枪×1 + 下界之星×2 + 末影之眼×8 + 哭泣黑曜石×8 + 卢恩石×32 + 地脉≥65% + 650魔力"), false);
        sp.displayClientMessage(Component.literal("§6[节点4 · 主神之枪] §f全部6/6北欧术式 + 半步魔神核心×1 + 下界合金块×1 + 下界之星×2 + 龙息×8 + 卢恩石×64 + 灵脉≥78% + 1800魔力"), false);
        sw.playSound(null, pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.0f, 1.1f);
        return InteractionResult.SUCCESS;
    }

    private static void playRitualFx(ServerLevel sw, BlockPos pos, boolean ultimate) {
        sw.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5,
                ultimate ? 180 : 70, 2.5, 3.5, 2.5, 0.22);
        sw.sendParticles(ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5,
                90, 3.0, 1.5, 3.0, 0.35);
        sw.playSound(null, pos, ultimate ? ModSounds.WORLD_RESTORE : ModSounds.MAGIC_CIRCLE,
                SoundSource.BLOCKS, 2.8f, 1.0f);
    }

    private static boolean hasItems(ServerPlayer player, Item item, int required) {
        int count = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (st.is(item)) count += st.getCount();
            if (count >= required) return true;
        }
        return false;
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

    private static void giveOrDrop(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }
}
