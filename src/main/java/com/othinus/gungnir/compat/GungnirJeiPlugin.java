package com.othinus.gungnir.compat;

import com.othinus.gungnir.GungnirMod;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.util.List;

/**
 * JEI 官方插件入口：注册 7×7 世界树神殿祭坛全部 5 大仪式配方与核心神器说明页。
 */
@JeiPlugin
public class GungnirJeiPlugin implements IModPlugin {

    private static final ResourceLocation PLUGIN_ID = ResourceLocation.fromNamespaceAndPath(GungnirMod.MOD_ID, "jei_plugin");

    @Override
    public ResourceLocation getPluginUid() {
        return PLUGIN_ID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(
                new YggdrasilAltarCategory(registration.getJeiHelpers().getGuiHelper()),
                new CathedralAltarCategory(registration.getJeiHelpers().getGuiHelper()),
                new GoldenTempleCategory(registration.getJeiHelpers().getGuiHelper())
        );
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(GungnirMod.YGGDRASIL_ALTAR_ITEM), YggdrasilAltarCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(GungnirMod.CATHEDRAL_ALTAR_ITEM), CathedralAltarCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(GungnirMod.GOLDEN_TEMPLE_ALTAR_ITEM), GoldenTempleCategory.RECIPE_TYPE);
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        List<YggdrasilRitualRecipe> rituals = List.of(
                new YggdrasilRitualRecipe(
                        "节点1 · 女武神之枪",
                        List.of(
                                new ItemStack(Items.DIAMOND_SWORD, 1),
                                new ItemStack(Items.GOLD_BLOCK, 2),
                                new ItemStack(GungnirMod.RUNE_STONE_ITEM, 8)
                        ),
                        new ItemStack(GungnirMod.VALKYRIE_SPEAR_ITEM),
                        "需 7×7 世界树神殿祭坛 | 消耗 200 魔力",
                        "解锁「世界树祭司」境界与女武神突刺"
                ),
                new YggdrasilRitualRecipe(
                        "支线 · 北欧圣人觉醒 (布伦希德)",
                        List.of(
                                new ItemStack(GungnirMod.VALKYRIE_SPEAR_ITEM, 1),
                                new ItemStack(Items.TOTEM_OF_UNDYING, 2),
                                new ItemStack(Items.GOLDEN_APPLE, 4),
                                new ItemStack(GungnirMod.RUNE_STONE_ITEM, 24)
                        ),
                        new ItemStack(GungnirMod.VALKYRIE_SAINT_BLADE),
                        "地脉 ≥ 55% | 消耗 450 魔力 | 需学女武神突刺",
                        "永久觉醒北欧女武神圣人体质 ([X] 圣人崩坏)"
                ),
                new YggdrasilRitualRecipe(
                        "支线 · 全能神托尔雷核",
                        List.of(
                                new ItemStack(Items.NETHER_STAR, 1),
                                new ItemStack(Items.LIGHTNING_ROD, 4),
                                new ItemStack(Items.DIAMOND_BLOCK, 2),
                                new ItemStack(GungnirMod.RUNE_STONE_ITEM, 16)
                        ),
                        new ItemStack(GungnirMod.ALMIGHTY_THOR_CORE),
                        "地脉 ≥ 50% | 消耗 500 魔力 | 需学托尔之雷",
                        "执掌「全能神·世界转动」瞬移死角必中雷斩"
                ),
                new YggdrasilRitualRecipe(
                        "支线 · 欧雷尔斯王座候补核心",
                        List.of(
                                new ItemStack(Items.NETHER_STAR, 1),
                                new ItemStack(Items.HEART_OF_THE_SEA, 1),
                                new ItemStack(Items.GOLD_BLOCK, 4),
                                new ItemStack(GungnirMod.RUNE_STONE_ITEM, 24)
                        ),
                        new ItemStack(GungnirMod.OLLERUS_THRONE_CORE),
                        "地脉 ≥ 60% | 消耗 550 魔力 | 需学霜巨人极寒",
                        "不可理解之北欧冲击 & 妖精化 (可破防半步魔神)"
                ),
                new YggdrasilRitualRecipe(
                        "支线 · 圣人席微亚觉醒",
                        List.of(
                                new ItemStack(Items.TOTEM_OF_UNDYING, 2),
                                new ItemStack(Items.NETHERITE_INGOT, 2),
                                new ItemStack(Items.DIAMOND_BLOCK, 2),
                                new ItemStack(GungnirMod.RUNE_STONE_ITEM, 24)
                        ),
                        new ItemStack(GungnirMod.SILVIA_GAUNTLET),
                        "地脉 ≥ 60% | 消耗 500 魔力",
                        "永久觉醒王室圣人席微亚体质 + 音爆碎岳手套"
                ),
                new YggdrasilRitualRecipe(
                        "节点3 · 半步魔神核心 (50%)",
                        List.of(
                                new ItemStack(GungnirMod.VALKYRIE_SPEAR_ITEM, 1),
                                new ItemStack(Items.NETHER_STAR, 2),
                                new ItemStack(Items.ENDER_EYE, 8),
                                new ItemStack(Items.CRYING_OBSIDIAN, 8),
                                new ItemStack(GungnirMod.RUNE_STONE_ITEM, 32)
                        ),
                        new ItemStack(GungnirMod.INCOMPLETE_MAGIC_GOD_CORE),
                        "地脉 ≥ 65% | 消耗 650 魔力 | 需掌握 6/6 北欧术式",
                        "50% 无限可能性，90% 减伤（可被 A.A.A. 破防）"
                ),
                new YggdrasilRitualRecipe(
                        "终极 · 主神之枪 (完美魔神)",
                        List.of(
                                new ItemStack(GungnirMod.INCOMPLETE_MAGIC_GOD_CORE, 1),
                                new ItemStack(Items.NETHERITE_BLOCK, 1),
                                new ItemStack(Items.NETHER_STAR, 2),
                                new ItemStack(Items.DRAGON_BREATH, 8),
                                new ItemStack(GungnirMod.RUNE_STONE_ITEM, 64)
                        ),
                        new ItemStack(GungnirMod.GUNGNIR_ITEM),
                        "灵脉交汇 ≥ 78% | 耗魔 1800 | 需 6/6 北欧术式",
                        "绝对不死、左键抹杀、30格/秒投掷、相位终焉/世界归还"
                )
        );
        registration.addRecipes(YggdrasilAltarCategory.RECIPE_TYPE, rituals);

        List<YggdrasilRitualRecipe> cathedralRituals = List.of(
                new YggdrasilRitualRecipe(
                        "英国清教 · 魔道书原典 (自动书记)",
                        List.of(
                                new ItemStack(GungnirMod.CHRISTIAN_GRIMOIRE_ITEM, 1),
                                new ItemStack(Items.BOOKSHELF, 4),
                                new ItemStack(Items.GOLD_BLOCK, 2),
                                new ItemStack(Items.AMETHYST_BLOCK, 4)
                        ),
                        new ItemStack(GungnirMod.JOHNS_PEN_GRIMOIRE),
                        "手持《十字教魔导圣典》右键圣坛 | 耗魔 320",
                        "龙王的杀息 (115真伤) & 强制咏唱/圣乔治圣域"
                ),
                new YggdrasilRitualRecipe(
                        "英国清教 · 猎杀魔女之王",
                        List.of(
                                new ItemStack(Items.BLAZE_ROD, 4),
                                new ItemStack(Items.PAPER, 16),
                                new ItemStack(Items.GOLD_INGOT, 8)
                        ),
                        new ItemStack(GungnirMod.INNOCENTIUS_CORE),
                        "手持烈焰棒右键 5×5 大圣堂圣坛 | 耗魔 180",
                        "史提尔 3000℃ 纯白之炎巨人 & 符文火域"
                ),
                new YggdrasilRitualRecipe(
                        "俄罗斯成教 · 食人魔女圣像",
                        List.of(
                                new ItemStack(Items.GOLDEN_APPLE, 4),
                                new ItemStack(Items.GHAST_TEAR, 2),
                                new ItemStack(Items.GOLD_INGOT, 8)
                        ),
                        new ItemStack(GungnirMod.BABA_YAGA_RELIC),
                        "手持金苹果右键 5×5 大圣堂圣坛 | 耗魔 200",
                        "歼灭白书「生命之水」瞬间高额再生与除魔"
                ),
                new YggdrasilRitualRecipe(
                        "天草式 · 圣人神裂火织 (七天七刀)",
                        List.of(
                                new ItemStack(Items.NETHERITE_SWORD, 1),
                                new ItemStack(Items.TOTEM_OF_UNDYING, 2),
                                new ItemStack(Items.GOLD_BLOCK, 2)
                        ),
                        new ItemStack(GungnirMod.SHICHITEN_SHICHITOU),
                        "手持剑右键圣坛 | 地脉≥45% | 耗魔 420",
                        "觉醒「十字教圣人」体质 + 瞬步拔刀术「唯闪」"
                ),
                new YggdrasilRitualRecipe(
                        "神之右席 · 前方之风 (天罚核心)",
                        List.of(
                                new ItemStack(Items.EMERALD_BLOCK, 2),
                                new ItemStack(Items.IRON_BLOCK, 4),
                                new ItemStack(Items.NETHER_STAR, 1)
                        ),
                        new ItemStack(GungnirMod.VENTO_HAMMER_CORE),
                        "手持绿宝石块右键圣坛 | 地脉≥55% | 耗魔 550",
                        "空气钝器巨槌 & 28格天谴术式夺取敌意意识"
                ),
                new YggdrasilRitualRecipe(
                        "神之右席 · 左方之地 (光之处刑)",
                        List.of(
                                new ItemStack(Items.QUARTZ_BLOCK, 16),
                                new ItemStack(Items.GOLD_BLOCK, 2),
                                new ItemStack(Items.NETHER_STAR, 1)
                        ),
                        new ItemStack(GungnirMod.TERRA_LIGHT_CORE),
                        "手持石英块右键圣坛 | 地脉≥55% | 耗魔 550",
                        "上下位裁定 32 格穿透光刃 & 自我上位绝对防御"
                ),
                new YggdrasilRitualRecipe(
                        "神之右席 · 后方之水 (圣母的慈悲)",
                        List.of(
                                new ItemStack(Items.HEART_OF_THE_SEA, 1),
                                new ItemStack(Items.DIAMOND_BLOCK, 2),
                                new ItemStack(Items.NETHER_STAR, 1)
                        ),
                        new ItemStack(GungnirMod.ACQUA_MERCY_CORE),
                        "手持海洋之心右键圣坛 | 地脉≥55% | 耗魔 550",
                        "水龙卷冲击 & 圣母的慈悲满血净化一切反噬"
                ),
                new YggdrasilRitualRecipe(
                        "十字教顶点 · 右方之火·伯利恒之星",
                        List.of(
                                new ItemStack(GungnirMod.VENTO_HAMMER_CORE, 1),
                                new ItemStack(GungnirMod.TERRA_LIGHT_CORE, 1),
                                new ItemStack(GungnirMod.ACQUA_MERCY_CORE, 1),
                                new ItemStack(Items.NETHER_STAR, 3),
                                new ItemStack(Items.GOLD_BLOCK, 8)
                        ),
                        new ItemStack(GungnirMod.FIAMMA_HOLY_RIGHT_CORE),
                        "手持下界之星右键 | 灵脉≥78% | 耗魔 1400 | 需5/5十字术式",
                        "第三只手必中220真伤 & [N]召唤苍穹要塞「伯利恒之星」"
                )
        );
        registration.addRecipes(CathedralAltarCategory.RECIPE_TYPE, cathedralRituals);

        List<YggdrasilRitualRecipe> goldenRituals = List.of(
                new YggdrasilRitualRecipe(
                        "马瑟斯派 · 不可预测黑盒子",
                        List.of(
                                new ItemStack(Items.OBSIDIAN, 8),
                                new ItemStack(Items.ENDER_PEARL, 4),
                                new ItemStack(Items.GOLD_INGOT, 8)
                        ),
                        new ItemStack(GungnirMod.FORTUNE_BLACKBOX),
                        "手持黑曜石右键 5×5 布莱斯路神殿 | 耗魔 200",
                        "狄翁·弗琼混沌黑箱：随机爆发 6 种超常现象"
                ),
                new YggdrasilRitualRecipe(
                        "黎明晨光 · 剑与杯之杖",
                        List.of(
                                new ItemStack(Items.BLAZE_ROD, 4),
                                new ItemStack(Items.DIAMOND_SWORD, 1),
                                new ItemStack(Items.GOLD_BLOCK, 2),
                                new ItemStack(Items.AMETHYST_SHARD, 8)
                        ),
                        new ItemStack(GungnirMod.BIRDWAY_STAFF),
                        "手持烈焰棒右键神殿 | 地脉≥45% | 耗魔 360",
                        "柏德威三形态象征武器 & 直径10米召唤轰炸"
                ),
                new YggdrasilRitualRecipe(
                        "黄金双顶点 · 马瑟斯·四象秘仪圣典",
                        List.of(
                                new ItemStack(GungnirMod.MINOR_ARCANA_DECK, 1),
                                new ItemStack(GungnirMod.FORTUNE_BLACKBOX, 1),
                                new ItemStack(GungnirMod.BIRDWAY_STAFF, 1),
                                new ItemStack(Items.GOLD_BLOCK, 8),
                                new ItemStack(Items.NETHER_STAR, 2)
                        ),
                        new ItemStack(GungnirMod.MATHERS_GRIMOIRE),
                        "手持金块右键 | 灵脉≥78% | 耗魔 1400 | 需3/3前置术式",
                        "四象征武器连携共鸣 & [N]布莱斯路秘宝四元素大融合"
                ),
                new YggdrasilRitualRecipe(
                        "黄金双顶点 · 亚雷斯塔·冲击之杖",
                        List.of(
                                new ItemStack(GungnirMod.MINOR_ARCANA_DECK, 1),
                                new ItemStack(GungnirMod.BIRDWAY_STAFF, 1),
                                new ItemStack(Items.NETHERITE_INGOT, 4),
                                new ItemStack(Items.NETHER_STAR, 3),
                                new ItemStack(Items.AMETHYST_BLOCK, 8)
                        ),
                        new ItemStack(GungnirMod.BLASTING_ROD),
                        "手持下界之星右键 | 灵脉≥78% | 耗魔 1400 | 需3/3前置术式",
                        "十倍认知增幅爆破 & [N]十倍宇宙大爆炸 (Big Bang ×10)"
                )
        );
        registration.addRecipes(GoldenTempleCategory.RECIPE_TYPE, goldenRituals);

        registration.addIngredientInfo(
                new ItemStack(GungnirMod.GOLDEN_TEMPLE_ALTAR_ITEM),
                VanillaTypes.ITEM_STACK,
                Component.literal("5×5 布莱斯路神殿祭坛：正下方放金块，外框紫水晶块/黑曜石，内部铺砂岩/平滑砂岩；四角立 2 格砂岩/石英/金块柱 + 顶萤石/海晶灯/灵魂灯笼。用于黄金黎明晋升与马瑟斯/亚雷斯塔双顶点仪式。")
        );

        registration.addIngredientInfo(
                new ItemStack(GungnirMod.CATHEDRAL_ALTAR_ITEM),
                VanillaTypes.ITEM_STACK,
                Component.literal("5×5 大圣堂圣坛核心：底座 5×5 石英块且中心十字 5 格放金块；四角 (±2,0~1,±2) 立 2 格石英柱 + 顶端 (±2,2,±2) 放海晶灯/荧石。用于十字教全派系晋升与终极「伯利恒之星」升华。")
        );

        // 为关键道具注册 JEI 详细信息页
        registration.addIngredientInfo(
                new ItemStack(GungnirMod.NORSE_GRIMOIRE_ITEM),
                VanillaTypes.ITEM_STACK,
                Component.literal("右键打开《北欧卢恩魔导书》图形化分支界面，可点击每个分支节点查看 7×7 世界树神殿搭建方法、6 大北欧术式掌握进度、圣人觉醒与全能神托尔支线。")
        );
        registration.addIngredientInfo(
                new ItemStack(GungnirMod.YGGDRASIL_ALTAR_ITEM),
                VanillaTypes.ITEM_STACK,
                Component.literal("7×7 世界树神殿核心方块：正下方放金块，7×7 底座外框黑曜石+内铺深板岩砖；内环 (±2,0~1,±2) 立 2 格磨制黑石砖+顶金块；四方 (±3,0,0)/(0,0,±3) 放哭泣黑曜石+顶海晶灯/荧石。")
        );
        registration.addIngredientInfo(
                new ItemStack(GungnirMod.AAA_ARMOR_ITEM),
                VanillaTypes.ITEM_STACK,
                Component.literal("科学外壳、魔法黑箱——穿戴在胸甲槽！空中按 [空格] 展开鞘翅式自由方向推进飞行，[V] 切换4档速度，[R] 120格大口径电磁炮，[G] 全弹发射，[H] 60格/秒电磁加速钻头。可破防击杀「半步魔神」，但无法击杀「完美魔神」。")
        );
    }
}
