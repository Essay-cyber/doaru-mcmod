package com.othinus.gungnir.client;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.magic.LeyLineManager;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.magic.SaintSystem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

/**
 * 可打开的交互式分支引导书界面：《魔法禁书目录 · 北欧魔导书》。
 * 左侧展示清晰的北欧主线与双支线（布伦希德圣人 / 全能神托尔）分支节点树，
 * 点击任意节点，右侧立即呈现对应的图文详情、实时领悟进度与 7×7 祭坛仪式配方！
 */
public class NorseGrimoireScreen extends Screen {

    private record GuideNode(
            String id,
            String shortTitle,
            String fullTitle,
            ItemStack icon,
            int indent,
            int accentColor,
            String[] lines
    ) {}

    private final List<GuideNode> nodes = new ArrayList<>();
    private int activeTab = 0; // 0 = 北欧魔法体系, 1 = 十字教体系
    private int selectedIndex = 0;
    private int bookLeft;
    private int bookTop;
    private static final int BOOK_W = 410;
    private static final int BOOK_H = 248;
    private static final int SIDEBAR_W = 148;

    public NorseGrimoireScreen() {
        this(0);
    }

    public NorseGrimoireScreen(int initialTab) {
        super(Component.literal("《相位与魔道大典》"));
        this.activeTab = Math.max(0, Math.min(2, initialTab));
        buildNodes();
    }

    private void buildNodes() {
        nodes.clear();
        if (activeTab == 1) {
            buildChristianNodes();
            return;
        }
        if (activeTab == 2) {
            buildGoldenNodes();
            return;
        }
        int leyPct = Math.round(MagicHudRenderer.getClientLey() * 100);
        boolean isNexus = MagicHudRenderer.getClientLey() >= LeyLineManager.NEXUS_THRESHOLD;
        int mask = MagicHudRenderer.getClientLearnedMask();
        int learnedCount = Integer.bitCount(mask & 0x3F);

        nodes.add(new GuideNode(
                "leyline",
                "地脉与魔力精炼",
                "Ⅰ. 地脉网络与生命力精炼",
                new ItemStack(GungnirMod.NORSE_GRIMOIRE_ITEM),
                0, 0x55EFC4,
                new String[]{
                        "§b【当前脚下地脉】§f" + leyPct + "%" + (isNexus ? " §a[灵脉交汇点!]" : " §7(需寻找≥78%灵脉交汇点)"),
                        "§e【北欧术式总进度】§f已领悟 " + learnedCount + " / 6 项核心术式",
                        "",
                        "§6• 地脉汲取：§f世界每个区块都有天然地脉浓度，站在高浓度区域（尤其≥78%灵脉交汇点）可高速恢复魔力。",
                        "§6• 生命力精炼：§f随时按 §d[C] 键§f可燃烧 1 颗心生命力强行精炼出大量魔力，用于绝境施法或大型仪式。",
                        "§6• 境界提升：§f研读魔导书→祭司→半步魔神(2000魔力)→完美魔神(无限魔力 ∞)。"
                }
        ));

        nodes.add(new GuideNode(
                "altar",
                "7×7 世界树神殿",
                "Ⅱ. 7×7 多方块世界树神殿祭坛",
                new ItemStack(GungnirMod.YGGDRASIL_ALTAR_ITEM),
                0, 0xFFD166,
                new String[]{
                        "§e所有高阶北欧仪式必须在完整的 7×7 世界树神殿祭坛上举行（中心放置【世界树仪式祭坛】）：",
                        "",
                        "§61. 底座层 (y = -1)：",
                        "  §f• 祭坛正下方 (0,-1,0) 放 §e1 块金块",
                        "  §f• 7×7 最外圈放 §5黑曜石§f，内部铺满 §7深板岩砖",
                        "§62. 内环四柱 ((±2, 0~1, ±2))：",
                        "  §f• 4 个角各立 2 格高 §8磨制黑石砖§f，顶端 (y=2) 放 §e金块",
                        "§63. 外环四座灵脉节点 ((±3,0,0) 与 (0,0,±3))：",
                        "  §f• 底层放 §5哭泣的黑曜石§f，顶层 (y=1) 放 §b海晶灯 / 荧石 / 菌光体",
                        "",
                        "§a提示：§f右键祭坛会自动检查结构并精确播报缺失位置；在 JEI 中对祭坛按 [U] 可直接查阅全部仪式配方！"
                }
        ));

        nodes.add(new GuideNode(
                "runes",
                "四大卢恩基础术式",
                "Ⅲ. 北欧卢恩石板（必学术式 1~4）",
                new ItemStack(GungnirMod.RUNE_STONE_ITEM),
                1, 0x74B9FF,
                new String[]{
                        "§f工作台合成卢恩符文石后，制作 4 块北欧术式石板并施展一次即可永久领悟：",
                        "",
                        spellLine(mask, 0, "苏尔特尔之炎", "火炎卢恩石板（耗魔30，灼热火炎爆破）"),
                        spellLine(mask, 1, "霜巨人极寒", "冰霜卢恩石板（耗魔35，冻结周围10格敌人与水面）"),
                        spellLine(mask, 2, "托尔之雷", "雷霆卢恩石板（耗魔40，降下三重神圣连锁雷暴）"),
                        spellLine(mask, 3, "芬里尔之噬", "魔狼卢恩石板（耗魔45，魔狼巨颚撕咬+凋零）"),
                        "",
                        "§7※ 领悟全部 6/6 北欧术式后，方可开启半步魔神与主神之枪最终仪式。"
                }
        ));

        nodes.add(new GuideNode(
                "valkyrie",
                "主线 · 女武神之枪",
                "Ⅳ. 节点 1：女武神之枪（必学术式 5）",
                new ItemStack(GungnirMod.VALKYRIE_SPEAR_ITEM),
                1, 0xFDCB6E,
                new String[]{
                        spellLine(mask, 4, "女武神突刺", "手持女武神之枪右键突刺即可领悟"),
                        "",
                        "§6【7×7 祭坛仪式材料】",
                        "  §f• 钻石剑 ×1 + 金块 ×2 + 卢恩符文石 ×8",
                        "  §f• 消耗魔力：§b200",
                        "",
                        "§6【武装特性】",
                        "  §f• 基础伤害 14，右键消耗 55 魔力向前高速突刺并释放金色冲击波击飞周围敌人。",
                        "  §f• 解锁「世界树祭司」境界（最大魔力提升至 700），也是觉醒北欧圣人与晋升半步魔神的媒介。"
                }
        ));

        int saintOrd = MagicHudRenderer.getClientSaintOrdinal();
        String saintStatus = saintOrd > 0
                ? "§a✔ 已觉醒：" + SaintSystem.SaintType.values()[saintOrd].displayName
                : "§7✖ 尚未觉醒圣人体质";
        nodes.add(new GuideNode(
                "saint",
                "支线 · 北欧圣人(布伦希德)",
                "Ⅴ. 支线：偶像理论 · 北欧女武神圣人",
                new ItemStack(GungnirMod.VALKYRIE_SAINT_BLADE),
                2, 0xFFE66D,
                new String[]{
                        saintStatus,
                        "",
                        "§6【7×7 祭坛觉醒条件】",
                        "  §f• 前置：已领悟「女武神突刺」术式，地脉 ≥ 55%，耗魔 450",
                        "  §f• 材料：女武神之枪×1 + 不死图腾×2 + 金苹果×4 + 卢恩石×24",
                        "",
                        "§6【圣人体质与圣人崩坏 (Stigma)】",
                        "  §f• 常驻：生命上限 +20（+10颗心）、物理攻击 +6、免疫常规摔落。",
                        "  §f• 按 §e[X] 键§f解放 12 秒「圣人崩坏」：超音速移动、极速挥击，近战附带真空斩击波！结束时承受短暂过载反噬。",
                        "  §f• 觉醒同时获赠【女武神圣人巨剑】，右键斩出 24 格真空剑气波（崩坏期间伤害翻倍）。"
                }
        ));

        nodes.add(new GuideNode(
                "thor",
                "支线 · 全能神托尔",
                "Ⅵ. 支线：雷神 / 全能神托尔（必学术式 6）",
                new ItemStack(GungnirMod.ALMIGHTY_THOR_CORE),
                2, 0x00F5FF,
                new String[]{
                        spellLine(mask, 5, "全能神·世界转动", "使用托尔雷核右键发动即可领悟"),
                        "",
                        "§6【7×7 祭坛仪式条件】",
                        "  §f• 前置：已领悟「托尔之雷」术式，地脉 ≥ 50%，耗魔 500",
                        "  §f• 材料：下界之星×1 + 避雷针×4 + 钻石块×2 + 卢恩石×16",
                        "",
                        "§6【全能神术式（新约10卷）】",
                        "  §f• §b右键 (耗魔60)：§f转动整个世界！强行现身于视野内 32 格目标正后方死角，发动 88 点必中雷电电浆刃重斩。",
                        "  §f• §d潜行+右键 (耗魔100)：§f雷神电弧风暴，在周围 14 格召唤十重神雷矩阵。"
                }
        ));

        nodes.add(new GuideNode(
                "ollerus",
                "支线 · 欧雷尔斯",
                "Ⅶ. 支线：本该成为魔神的男人 · 欧雷尔斯",
                new ItemStack(GungnirMod.OLLERUS_THRONE_CORE),
                2, 0x74F9FF,
                new String[]{
                        "§6【7×7 祭坛王座候补仪式】",
                        "  §f• 前置：已领悟「霜巨人极寒」，地脉 ≥ 60%，耗魔 550",
                        "  §f• 材料：下界之星×1 + 海洋之心×1 + 金块×4 + 卢恩石×24",
                        "",
                        "§6【王座候补权能（克制非完美魔神！）】",
                        "  §f• §b短按右键 (耗魔85)：§f不可理解之北欧冲击——32 格无形空间压迫，造成 110 点破防真实伤害。",
                        "  §f• §d潜行+右键 (耗魔140)：§f北欧禁术「妖精化」——对非完美魔神特攻！使其持续衰弱 8 秒，随后彻底剥离魔神体质 25 秒！",
                        "  §f• §6长按右键 2 秒 (耗魔220)：§f终极大招「北欧王座」——半径 36 格超大范围、420 点超高穿透毁灭轰击！"
                }
        ));

        nodes.add(new GuideNode(
                "silvia",
                "支线 · 圣人席微亚",
                "Ⅷ. 支线：英国王室女仆 · 圣人席微亚",
                new ItemStack(GungnirMod.SILVIA_GAUNTLET),
                2, 0xFFB8B8,
                new String[]{
                        saintStatus,
                        "",
                        "§6【7×7 祭坛圣人觉醒仪式】",
                        "  §f• 条件：地脉 ≥ 60%，消耗魔力 500",
                        "  §f• 材料：不死图腾×2 + 下界合金锭×2 + 钻石块×2 + 卢恩石×24",
                        "",
                        "§6【王室极限圣人体术】",
                        "  §f• 永久觉醒「王室圣人 · 席微亚」体质（+20生命/+10护甲/+6韧性/+6物攻，按 [X] 解放圣人崩坏）。",
                        "  §f• 获赠【王室圣人战甲手套】：左键 24 点音爆重拳；右键 (耗魔40) 音爆碎岳突进 12 格，圣人崩坏期间轰出 120 点巨额冲击波！"
                }
        ));

        nodes.add(new GuideNode(
                "halfgod",
                "主线 · 半步魔神 (50%)",
                "Ⅶ. 临界节点：不完全魔神核心（半步魔神）",
                new ItemStack(GungnirMod.INCOMPLETE_MAGIC_GOD_CORE),
                1, 0xE056FD,
                new String[]{
                        "§6【7×7 祭坛晋升条件】",
                        "  §f• 硬门槛：必须完整领悟 §e全部 6/6 北欧术式§f（当前 " + learnedCount + "/6）",
                        "  §f• 地脉 ≥ 65%，消耗魔力 650",
                        "  §f• 材料：女武神之枪×1 + 下界之星×2 + 末影之眼×8 + 哭泣黑曜石×8 + 卢恩石×32",
                        "",
                        "§6【50% 无限可能性与宿命弱点】",
                        "  §f• 最大魔力 2000，常规伤害减免 90%。",
                        "  §f• 右键 (耗魔120)：50% 成功爆发 20 格相位冲击并回满血；50% 失败遭受反噬。",
                        "  §c• 弱点：§f科学黑箱武装【A.A.A. 对魔术式驱动铠】可无视半步魔神减伤直接将其击杀！"
                }
        ));

        nodes.add(new GuideNode(
                "gungnir",
                "终极 · 主神之枪",
                "Ⅷ. 北欧终极形态：主神之枪（完美魔神）",
                new ItemStack(GungnirMod.GUNGNIR_ITEM),
                0, 0xFF5ACD,
                new String[]{
                        "§6【7×7 祭坛最终铸造仪式】",
                        "  §f• 硬门槛：全部 6/6 北欧术式 + §a灵脉交汇点 (地脉≥78%)§f + 耗魔 1800",
                        "  §f• 材料：不完全魔神核心×1 + 下界合金块×1 + 下界之星×2 + 龙息×8 + 卢恩石×64",
                        "",
                        "§6【百之百魔神权能】",
                        "  §f• 完美魔神：无限魔力 ∞，绝对不死（免疫指令/虚空/A.A.A.），创造飞行。",
                        "  §f• 左键：无穷大绝对抹杀（无视创造模式，但对另一位持枪魔神无效）。",
                        "  §f• 右键蓄力松开：30格/秒投掷撕裂时空→10格法阵→冲天激光→30格破坏爆炸归手。",
                        "  §f• 长按右键 10 秒：发动「相位终焉」抹除整个世界；再次长按 10 秒发动「世界归还」完整复原！"
                }
        ));
    }

    private void buildChristianNodes() {
        int leyPct = Math.round(MagicHudRenderer.getClientLey() * 100);
        boolean isNexus = MagicHudRenderer.getClientLey() >= LeyLineManager.NEXUS_THRESHOLD;
        int cMask = MagicHudRenderer.getClientChristianMask();
        int cCount = Integer.bitCount(cMask & 0x3F);
        int saintOrd = MagicHudRenderer.getClientSaintOrdinal();
        String saintStatus = saintOrd > 0
                ? "§a✔ 已觉醒：" + SaintSystem.SaintType.values()[saintOrd].displayName
                : "§7✖ 尚未觉醒圣人体质";

        nodes.add(new GuideNode(
                "ch_altar",
                "5×5 大圣堂圣坛",
                "Ⅰ. 5×5 大圣堂十字圣殿结构",
                new ItemStack(GungnirMod.CATHEDRAL_ALTAR_ITEM),
                0, 0xFFD166,
                new String[]{
                        "§b【当前脚下地脉】§f" + leyPct + "%" + (isNexus ? " §a[灵脉交汇点!]" : " §7(顶点需≥78%)"),
                        "§e【十字教术式进度】§f已领悟 " + cCount + " / 6 项核心术式（不含天使级）",
                        "",
                        "§61. 5×5 底座 (y = -1)：",
                        "  §f• 铺满 §f石英块/石英砖/石英柱§f，中心十字 5 格放 §e金块",
                        "§62. 四角圣光柱 ((±2, 0~1, ±2))：",
                        "  §f• 立 2 格高 §f石英块/石英柱§f，顶端 (y=2) 放 §b海晶灯/荧石/菌光体",
                        "",
                        "§a提示：§f手持媒介右键圣坛举行仪式；在 JEI 对圣坛按 [U] 查看全套配方！"
                }
        ));

        nodes.add(new GuideNode(
                "ch_lotus",
                "入门 · 莲花杖",
                "Ⅱ. 罗马正教/英国清教 · 莲花杖",
                new ItemStack(GungnirMod.LOTUS_WAND_ITEM),
                1, 0x74B9FF,
                new String[]{
                        spellLine(cMask, 0, "莲花杖·以太冲击", "工作台合成莲花杖并施展一次即可领悟"),
                        "",
                        "§6【雅妮丝部队制式灵装】",
                        "  §f• 右键 (耗魔25)：发射 20 格以太圣光冲击波并击退敌人。",
                        "  §f• 潜行+右键 (耗魔35)：净化祈祷，清除负面状态并回复 6 点生命。",
                        "  §f• 解锁「十字教魔术师」位阶，开启十字教术式修炼之路。"
                }
        ));

        nodes.add(new GuideNode(
                "ch_inno",
                "清教 · 猎杀魔女之王",
                "Ⅲ. 英国清教 · 史提尔 (Innocentius)",
                new ItemStack(GungnirMod.INNOCENTIUS_CORE),
                1, 0xFF7675,
                new String[]{
                        spellLine(cMask, 1, "猎杀魔女之王·纯白之炎", "大圣堂手持烈焰棒仪式获得"),
                        "",
                        "§6【5×5 大圣堂仪式】§f烈焰棒×4 + 纸×16 + 金锭×8 + 180魔力",
                        "  §f• 右键 / [Z] (耗魔75)：在落点召唤 3000℃ 纯白之炎巨人猛击。",
                        "  §f• 潜行+右键 / [Shift+Z] (耗魔95)：展开 9 格符文火域并赋予自身抗火。",
                        "  §7※ 可装入「魔导核心匣」[K] 随时施放！"
                }
        ));

        nodes.add(new GuideNode(
                "ch_baba",
                "成教 · 食人魔女圣像",
                "Ⅳ. 俄罗斯成教 · 歼灭白书瓦西里莎",
                new ItemStack(GungnirMod.BABA_YAGA_RELIC),
                1, 0x55EFC4,
                new String[]{
                        spellLine(cMask, 2, "食人魔女·生命之水", "大圣堂手持金苹果仪式获得"),
                        "",
                        "§6【5×5 大圣堂仪式】§f金苹果×4 + 恶魂之泪×2 + 金锭×8 + 200魔力",
                        "  §f• 右键 / [Z] (耗魔85)：汲取「生命之水」瞬间回复 18 血 + 再生/伤害吸收，",
                        "    并向周围 8.5 格释放除魔圣光（对亡灵生物双倍重创）。",
                        "  §7※ 可装入「魔导核心匣」[K] 随时救命！"
                }
        ));

        nodes.add(new GuideNode(
                "ch_johns_pen",
                "原典 · 自动书记",
                "Ⅴ. 英国清教 · 魔道书原典 (John's Pen)",
                new ItemStack(GungnirMod.JOHNS_PEN_GRIMOIRE),
                1, 0x74F9FF,
                new String[]{
                        "§6【5×5 大圣堂仪式（手持《十字教魔导圣典》右键）】",
                        "  §f• 材料：《十字教魔导圣典》×1 + 书架×4 + 金块×2 + 紫水晶块×4 + 320魔力",
                        "",
                        "§6【103,000 册魔道书 · 自动书记权能】",
                        "  §f• §e右键 / [Z] (耗魔105)：§f「龙王的杀息」32格炽白毁灭光束 (115真伤)。",
                        "  §f• §b潜行+右键 / [Shift+Z] (耗魔115)：§f「强制咏唱 & 圣乔治圣域」打断压制18格敌人并展开6秒绝对防护。",
                        "  §7※ 含原典毒素（需先入门魔法）| 可装入「魔导核心匣」[K]"
                }
        ));

        nodes.add(new GuideNode(
                "ch_kanzaki",
                "天草式 · 圣人神裂",
                "Ⅴ. 天草式十字凄教 · 七天七刀与圣人",
                new ItemStack(GungnirMod.SHICHITEN_SHICHITOU),
                1, 0xFFE66D,
                new String[]{
                        saintStatus,
                        spellLine(cMask, 3, "天草式·唯闪", "大圣堂手持钻石/下界合金剑觉醒"),
                        "",
                        "§6【5×5 大圣堂仪式】§f钻石/合金剑×1 + 不死图腾×2 + 金块×2 + 地脉≥45% + 420魔力",
                        "  §f• 永久觉醒「十字教圣人」体质（+20血/+10护甲/+6韧性/+6攻，[X]圣人崩坏）。",
                        "  §f• 右键 (耗魔65)：瞬步拔刀「唯闪」，14格贯穿七斩 (95/190真伤)。",
                        "  §f• 潜行+右键 (耗魔80)：三教融合破防，驱散10格敌人增益并造成60真伤。"
                }
        ));

        nodes.add(new GuideNode(
                "ch_rightseat",
                "暗部 · 神之右席三席",
                "Ⅵ. 罗马正教暗部 · 神之右席（前/左/后）",
                new ItemStack(GungnirMod.VENTO_HAMMER_CORE),
                1, 0xA29BFE,
                new String[]{
                        spellLine(cMask, 4, "神之右席·原罪消除", "施展前/左/后三席任一术式即可领悟"),
                        "",
                        "§6【5×5 大圣堂仪式（地脉≥55%，耗魔550，均需下界之星×1）】",
                        "  §f• §d前方之风§f（手持绿宝石块×2 + 铁块×4）：空气钝器巨槌 & 28格天谴术式。",
                        "  §f• §e左方之地§f（手持石英块×16 + 金块×2）：32格光之处刑 & 自我上位5秒抗性V。",
                        "  §f• §b后方之水§f（手持海洋之心×1 + 钻石块×2）：水龙卷冲击 & 圣母的慈悲满血净化。",
                        "  §7※ 三席核心均可装入「魔导核心匣」，且是升华伯利恒之星的必备媒介！"
                }
        ));

        nodes.add(new GuideNode(
                "ch_fiamma",
                "顶点 · 伯利恒之星",
                "Ⅶ. 十字教顶点 · 右方之火「伯利恒之星」",
                new ItemStack(GungnirMod.FIAMMA_HOLY_RIGHT_CORE),
                0, 0xFF5ACD,
                new String[]{
                        spellLine(cMask, 5, "神圣之右·第三只手", "右方之火本体与伯利恒之星终极权能"),
                        "",
                        "§6【5×5 大圣堂最终升华仪式（手持下界之星右键）】",
                        "  §f• 硬门槛：领悟前 5 项十字教术式 + 灵脉交汇 ≥ 78% + 耗魔 1400",
                        "  §f• 材料：前方之风+左方之地+后方之水核心各1 + 下界之星×3 + 金块×8",
                        "",
                        "§6【十字教顶点权能】",
                        "  §f• §c短按/[Z]：§f「第三只手」48格无需速度锁敌必中一击 (220真伤，破半步魔神)。",
                        "  §f• §e潜行/[Shift+Z]：§f「妖精化 & 救世圣盾」对非完美魔神特攻使其衰弱失格并展开圣盾。",
                        "  §f• §6[N]大招/长按2.5s：§f苍穹升起「伯利恒之星」连环审判 + 42格550真伤终局净化！"
                }
        ));
    }

    private void buildGoldenNodes() {
        int leyPct = Math.round(MagicHudRenderer.getClientLey() * 100);
        boolean isNexus = MagicHudRenderer.getClientLey() >= LeyLineManager.NEXUS_THRESHOLD;
        int gMask = MagicHudRenderer.getClientGoldenMask();
        int gCount = Integer.bitCount(gMask & 0x3F);

        nodes.add(new GuideNode(
                "gd_temple",
                "5×5 布莱斯路神殿",
                "Ⅰ. 5×5 布莱斯路秘仪神殿结构",
                new ItemStack(GungnirMod.GOLDEN_TEMPLE_ALTAR_ITEM),
                0, 0xFFD166,
                new String[]{
                        "§b【当前脚下地脉】§f" + leyPct + "%" + (isNexus ? " §a[灵脉交汇点!]" : " §7(双顶点需≥78%)"),
                        "§e【黄金黎明术式进度】§f已领悟 " + gCount + " / 6 项核心术式",
                        "",
                        "§61. 5×5 底座 (y = -1)：",
                        "  §f• 中心正下方放 §e金块§f，外框放 §5紫水晶块/黑曜石§f，内部 3×3 铺 §6砂岩/平滑砂岩",
                        "§62. 四角元素石柱 ((±2, 0~1, ±2))：",
                        "  §f• 立 2 格高 §6砂岩/石英/金块§f，顶端 (y=2) 放 §e萤石/海晶灯/灵魂灯笼",
                        "",
                        "§a提示：§f在 JEI 对布莱斯路祭坛按 [U] 可查阅全套仪式配方！"
                }
        ));

        nodes.add(new GuideNode(
                "gd_tarot",
                "外阵 · 小秘仪塔罗",
                "Ⅱ. 黎明晨光 · 马克小秘仪塔罗牌组",
                new ItemStack(GungnirMod.MINOR_ARCANA_DECK),
                1, 0x74B9FF,
                new String[]{
                        spellLine(gMask, 0, "小秘仪·十剑塔罗", "工作台合成牌组并施放即可领悟"),
                        "",
                        "§6【外阵入门 · 四组 56 张小秘仪】",
                        "  §f• 右键 / [Z] (耗魔35)：按 权杖(火)/圣杯(水)/宝剑(风)/星币(土) 轮转攻击。",
                        "  §f• §e每翻满第 5 张牌：§f自动触发「十剑齐开 · 黄金天使之力裁决」(92 真伤)！",
                        "  §7※ 可装入「魔导核心匣」[K]"
                }
        ));

        nodes.add(new GuideNode(
                "gd_blackbox",
                "马瑟斯派 · 黑盒子",
                "Ⅲ. 狄翁·弗琼 · 不可预测黑盒子",
                new ItemStack(GungnirMod.FORTUNE_BLACKBOX),
                1, 0xA29BFE,
                new String[]{
                        spellLine(gMask, 1, "弗琼·不可预测黑箱", "布莱斯路神殿手持黑曜石仪式获得"),
                        "",
                        "§6【5×5 神殿仪式】§f黑曜石×8 + 末影珍珠×4 + 金锭×8 + 200魔力",
                        "  §f• 右键 / [Z] (耗魔65)：随机引爆 6 种不可预测的混沌现象",
                        "    (重力坍缩 / 混沌雷狱 / 反重力大混乱 / 黄金满血奇迹 / 极寒冰狱 / 绯红爆炎)。"
                }
        ));

        nodes.add(new GuideNode(
                "gd_birdway",
                "内阵 · 剑与杯之杖",
                "Ⅳ. 黎明晨光首领 · 柏德威",
                new ItemStack(GungnirMod.BIRDWAY_STAFF),
                1, 0xFF7675,
                new String[]{
                        spellLine(gMask, 2, "剑与杯之杖·召唤轰炸", "布莱斯路神殿手持烈焰棒仪式获得"),
                        "",
                        "§6【5×5 神殿仪式】§f烈焰棒×4 + 钻石剑×1 + 金块×2 + 紫水晶碎片×8 + 地脉≥45% + 360魔力",
                        "  §f• 潜行+右键：在 杖(火)/杯(水)/剑(风) 三种象征武器间自由切换。",
                        "  §f• 右键 (耗魔85)：瞬发直径 10 米球状「召唤轰炸」+ 当前属性特效！"
                }
        ));

        nodes.add(new GuideNode(
                "gd_mathers",
                "双顶点 · 马瑟斯",
                "Ⅴ. 10°=1□ 至圣者 · 创始者马瑟斯",
                new ItemStack(GungnirMod.MATHERS_GRIMOIRE),
                0, 0xFFD166,
                new String[]{
                        spellLine(gMask, 3, "马瑟斯·四象秘仪", "与亚雷斯塔冲击之杖同位阶的黄金双顶点"),
                        "",
                        "§6【5×5 神殿最终仪式（手持金块右键）】",
                        "  §f• 硬门槛：领悟前 3 项黄金术式 + 灵脉≥78% + 耗魔 1400",
                        "  §f• 材料：小秘仪塔罗+黑盒子+剑与杯之杖各1 + 金块×8 + 下界之星×2",
                        "§6【宗师四象连携权能】",
                        "  §f• §b潜行/[Shift+Z]：§f切换 火杖/水杯/风剑/土盘 四象征武器并瞬发防壁演算。",
                        "  §f• §e短按/[Z]：§f施放满威能术式 (150~210真伤)，集齐 4/4 四象自动追击 +260 真伤！",
                        "  §f• §6[N]大招/长按2.5s：§f展开「布莱斯路秘宝 · 四元素大融合与阿布拉梅林绝灭阵」(580终局真伤)！"
                }
        ));

        nodes.add(new GuideNode(
                "gd_aleister",
                "双顶点 · 亚雷斯塔",
                "Ⅵ. 10°=1□ 至圣者 · 冲击之杖",
                new ItemStack(GungnirMod.BLASTING_ROD),
                0, 0xE056FD,
                new String[]{
                        spellLine(gMask, 4, "亚雷斯塔·冲击之杖", "Beast666 · 十倍宇宙大爆炸"),
                        "",
                        "§6【5×5 神殿最终仪式（手持下界之星右键）】",
                        "  §f• 硬门槛：领悟前 3 项黄金术式 + 灵脉≥78% + 耗魔 1400",
                        "  §f• 材料：小秘仪塔罗+剑与杯之杖各1 + 下界合金锭×4 + 下界之星×3 + 紫水晶块×8",
                        "§6【人类最强魔术师权能】",
                        "  §f• §d短按/[Z]：§f「精神爆破 ×10」42格落点十倍增幅爆破 (240真伤，破半步魔神)。",
                        "  §f• §b潜行/[Shift+Z]：§f「十亿可能性折射」瞬移14格 + 原地残影爆破130真伤。",
                        "  §f• §6[N]大招/长按2.5s：§f「十倍宇宙大爆炸 (Big Bang Bomb ×10)」奇点坍缩→超新星620真伤！"
                }
        ));
    }

    private static String spellLine(int mask, int bit, String name, String desc) {
        boolean learned = ((mask >> bit) & 1) != 0;
        return (learned ? "§a✔ " : "§c✖ ") + "§e" + name + "：§f" + desc;
    }

    @Override
    protected void init() {
        this.bookLeft = (this.width - BOOK_W) / 2;
        this.bookTop = (this.height - BOOK_H) / 2;
        buildNodes();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            // 底栏右下角「特效增强」切换胶囊按钮
            int vfxBtnX = bookLeft + BOOK_W - 102;
            int vfxBtnY = bookTop + BOOK_H - 19;
            if (mouseX >= vfxBtnX && mouseX <= vfxBtnX + 94 && mouseY >= vfxBtnY && mouseY <= vfxBtnY + 15) {
                boolean on = VfxConfig.toggleEnhanced();
                if (this.minecraft != null && this.minecraft.player != null) {
                    this.minecraft.player.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.95f, on ? 1.45f : 0.72f);
                }
                return true;
            }

            // 顶部三体系切换标签页点击检测（北欧 / 十字教 / 黄金黎明）
            int tabY = bookTop + 3;
            int tab1X = bookLeft + BOOK_W - 186;
            int tab2X = bookLeft + BOOK_W - 124;
            int tab3X = bookLeft + BOOK_W - 62;
            if (mouseY >= tabY && mouseY <= tabY + 16) {
                if (mouseX >= tab1X && mouseX <= tab1X + 58) {
                    if (this.activeTab != 0) { this.activeTab = 0; this.selectedIndex = 0; buildNodes(); }
                    return true;
                }
                if (mouseX >= tab2X && mouseX <= tab2X + 58) {
                    if (this.activeTab != 1) { this.activeTab = 1; this.selectedIndex = 0; buildNodes(); }
                    return true;
                }
                if (mouseX >= tab3X && mouseX <= tab3X + 58) {
                    if (this.activeTab != 2) { this.activeTab = 2; this.selectedIndex = 0; buildNodes(); }
                    return true;
                }
            }

            int listX = bookLeft + 10;
            int listY = bookTop + 26;
            int rowH = 22;
            for (int i = 0; i < nodes.size(); i++) {
                int y = listY + i * rowH;
                if (mouseX >= listX && mouseX <= listX + SIDEBAR_W - 14 && mouseY >= y && mouseY <= y + rowH - 2) {
                    this.selectedIndex = i;
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx, mouseX, mouseY, delta);

        // 1. 书页外框（深邃魔导紫金装帧）
        ctx.fill(bookLeft - 2, bookTop - 2, bookLeft + BOOK_W + 2, bookTop + BOOK_H + 2, 0xFFD4AF37);
        ctx.fill(bookLeft, bookTop, bookLeft + BOOK_W, bookTop + BOOK_H, 0xF2101324);
        // 顶栏标题带与三体系标签页
        ctx.fill(bookLeft, bookTop, bookLeft + BOOK_W, bookTop + 22, 0xFF1B1F3A);
        String headerTitle = switch (activeTab) {
            case 1 -> "✟ 魔禁 · 十字教体系 ✟";
            case 2 -> "✡ 魔禁 · 黄金黎明体系 ✡";
            default -> "✦ 魔禁 · 北欧魔法体系 ✦";
        };
        ctx.drawString(this.font, headerTitle, bookLeft + 8, bookTop + 7, 0xFFFFD166);

        int tabY = bookTop + 3;
        int tab1X = bookLeft + BOOK_W - 186;
        int tab2X = bookLeft + BOOK_W - 124;
        int tab3X = bookLeft + BOOK_W - 62;
        ctx.fill(tab1X, tabY, tab1X + 58, tabY + 16, activeTab == 0 ? 0xFF4A3F9B : 0xFF23284A);
        ctx.drawCenteredString(this.font, "北欧魔法", tab1X + 29, tabY + 4, activeTab == 0 ? 0xFFFFD166 : 0xFFA0A8C0);
        ctx.fill(tab2X, tabY, tab2X + 58, tabY + 16, activeTab == 1 ? 0xFF8B2635 : 0xFF23284A);
        ctx.drawCenteredString(this.font, "十字教", tab2X + 29, tabY + 4, activeTab == 1 ? 0xFFFFD166 : 0xFFA0A8C0);
        ctx.fill(tab3X, tabY, tab3X + 58, tabY + 16, activeTab == 2 ? 0xFFB38600 : 0xFF23284A);
        ctx.drawCenteredString(this.font, "黄金黎明", tab3X + 29, tabY + 4, activeTab == 2 ? 0xFFFFFFFF : 0xFFA0A8C0);

        // 中央分栏分割线
        int splitX = bookLeft + SIDEBAR_W;
        ctx.fill(splitX, bookTop + 22, splitX + 1, bookTop + BOOK_H, 0xAA6C5CE7);

        // 2. 左侧分支节点树
        int listX = bookLeft + 10;
        int listY = bookTop + 26;
        int rowH = 22;

        // 垂直主干树线
        ctx.fill(listX + 5, listY + 9, listX + 6, listY + (nodes.size() - 1) * rowH + 9, 0x887B68EE);

        for (int i = 0; i < nodes.size(); i++) {
            GuideNode node = nodes.get(i);
            int y = listY + i * rowH;
            int indentPx = node.indent() * 7;
            boolean selected = (i == selectedIndex);
            boolean hovered = mouseX >= listX && mouseX <= listX + SIDEBAR_W - 14 && mouseY >= y && mouseY <= y + rowH - 2;

            // 树枝横线
            ctx.fill(listX + 5, y + 9, listX + 10 + indentPx, y + 10, 0x887B68EE);

            int bg = selected ? 0xCC2C3363 : (hovered ? 0x9920254A : 0x66161932);
            ctx.fill(listX + 9 + indentPx, y, listX + SIDEBAR_W - 14, y + rowH - 2, bg);
            if (selected) {
                ctx.fill(listX + 9 + indentPx, y, listX + 11 + indentPx, y + rowH - 2, 0xFF000000 | node.accentColor());
            }

            // 节点小图标
            ctx.renderItem(node.icon(), listX + 12 + indentPx, y + 2);
            ctx.drawString(this.font, node.shortTitle(),
                    listX + 30 + indentPx, y + 6, selected ? 0xFFFFFF : 0xC8D2E8);
        }

        // 3. 右侧节点详细图文内容面板
        GuideNode current = nodes.get(Math.max(0, Math.min(selectedIndex, nodes.size() - 1)));
        int contentX = splitX + 12;
        int contentY = bookTop + 30;
        int contentW = BOOK_W - SIDEBAR_W - 24;

        ctx.renderItem(current.icon(), contentX, contentY);
        ctx.drawString(this.font, current.fullTitle(),
                contentX + 22, contentY + 4, 0xFF000000 | current.accentColor());
        ctx.fill(contentX, contentY + 20, contentX + contentW, contentY + 21, 0x88D4AF37);

        int textY = contentY + 28;
        for (String line : current.lines()) {
            if (line.isEmpty()) {
                textY += 5;
                continue;
            }
            List<FormattedCharSequence> wrapped = this.font.split(Component.literal(line), contentW);
            for (FormattedCharSequence wt : wrapped) {
                if (textY > bookTop + BOOK_H - 14) break;
                ctx.drawString(this.font, wt, contentX, textY, 0xE6ECFF);
                textY += 11;
            }
            textY += 2;
        }

        // 底栏右下角「特效增强」实时切换胶囊按钮
        int vfxBtnX = bookLeft + BOOK_W - 102;
        int vfxBtnY = bookTop + BOOK_H - 19;
        boolean vfxOn = VfxConfig.isEnhanced();
        boolean vfxHover = mouseX >= vfxBtnX && mouseX <= vfxBtnX + 94 && mouseY >= vfxBtnY && mouseY <= vfxBtnY + 15;
        ctx.fill(vfxBtnX - 1, vfxBtnY - 1, vfxBtnX + 95, vfxBtnY + 16, vfxOn ? 0xFFFFD166 : 0xAA6C5CE7);
        ctx.fill(vfxBtnX, vfxBtnY, vfxBtnX + 94, vfxBtnY + 15,
                vfxOn ? (vfxHover ? 0xFF284B3C : 0xFF1B352B) : (vfxHover ? 0xFF2B3054 : 0xFF1A1E36));
        ctx.drawCenteredString(this.font, vfxOn ? "✦ 特效增强: 开" : "特效增强: 关",
                vfxBtnX + 47, vfxBtnY + 4, vfxOn ? 0xFF7BFFB0 : 0xFFB8C4E0);

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
