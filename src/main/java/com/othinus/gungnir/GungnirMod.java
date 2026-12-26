package com.othinus.gungnir;

import com.othinus.gungnir.blade.SlashBladeCombatManager;
import com.othinus.gungnir.blade.SlashBladeNetworking;
import com.othinus.gungnir.blade.SlashBladeWeapon;
import com.othinus.gungnir.block.CathedralAltarBlock;
import com.othinus.gungnir.block.GoldenTempleAltarBlock;
import com.othinus.gungnir.block.YggdrasilAltarBlock;
import com.othinus.gungnir.entity.AaaBeamEntity;
import com.othinus.gungnir.entity.AaaDrillEntity;
import com.othinus.gungnir.entity.AaaMissileEntity;
import com.othinus.gungnir.entity.BethlehemStarEntity;
import com.othinus.gungnir.entity.BigBangBombEntity;
import com.othinus.gungnir.entity.CoronzonRitualEntity;
import com.othinus.gungnir.entity.DragonStrikeEntity;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.entity.MathersRitualEntity;
import com.othinus.gungnir.entity.NephthysRitualEntity;
import com.othinus.gungnir.entity.NephthysWaterBladeEntity;
import com.othinus.gungnir.entity.NiangNiangPaopeiEntity;
import com.othinus.gungnir.entity.NiangNiangRitualEntity;
import com.othinus.gungnir.entity.ProserpinaRitualEntity;
import com.othinus.gungnir.entity.RosicrucianDomainEntity;
import com.othinus.gungnir.entity.PhantomSwordEntity;
import com.othinus.gungnir.entity.SlashEffectEntity;
import com.othinus.gungnir.entity.ThrownGungnirEntity;
import com.othinus.gungnir.entity.WorldRiftEntity;
import com.othinus.gungnir.item.AaaArmorItem;
import com.othinus.gungnir.item.AcquaMercyCoreItem;
import com.othinus.gungnir.item.AdikalikaRelicItem;
import com.othinus.gungnir.item.AlmightyThorCoreItem;
import com.othinus.gungnir.item.BabaYagaRelicItem;
import com.othinus.gungnir.item.BirdwayStaffItem;
import com.othinus.gungnir.item.BlastingRodItem;
import com.othinus.gungnir.item.CanopicBackupVesselItem;
import com.othinus.gungnir.item.ChristianGrimoireItem;
import com.othinus.gungnir.item.CoronzonFlamingSwordItem;
import com.othinus.gungnir.item.CrcRoseCrossItem;
import com.othinus.gungnir.item.DivineMixtureObeliskItem;
import com.othinus.gungnir.item.FiammaHolyRightCoreItem;
import com.othinus.gungnir.item.FortuneBlackBoxItem;
import com.othinus.gungnir.item.GoldenGrimoireItem;
import com.othinus.gungnir.item.GungnirItem;
import com.othinus.gungnir.item.ImagineBreakerItem;
import com.othinus.gungnir.item.IncompleteMagicGodCoreItem;
import com.othinus.gungnir.item.InnocentiusCoreItem;
import com.othinus.gungnir.item.JohnsPenGrimoireItem;
import com.othinus.gungnir.item.KingsfordDiscItem;
import com.othinus.gungnir.item.LotusWandItem;
import com.othinus.gungnir.item.MathersGrimoireItem;
import com.othinus.gungnir.item.MinorArcanaDeckItem;
import com.othinus.gungnir.item.NephthysBandageItem;
import com.othinus.gungnir.item.NiangNiangPaopeiItem;
import com.othinus.gungnir.item.NorseGrimoireItem;
import com.othinus.gungnir.item.OllerusThroneCoreItem;
import com.othinus.gungnir.item.RuneTabletItem;
import com.othinus.gungnir.item.RunicStaffItem;
import com.othinus.gungnir.item.ShichitenShichitouItem;
import com.othinus.gungnir.item.SilviaGauntletItem;
import com.othinus.gungnir.item.SprengelRoseStaffItem;
import com.othinus.gungnir.item.StyxTorchItem;
import com.othinus.gungnir.item.TaoistTalismanHatItem;
import com.othinus.gungnir.item.TerraLightCoreItem;
import com.othinus.gungnir.item.ValkyrieSaintBladeItem;
import com.othinus.gungnir.item.ValkyrieSpearItem;
import com.othinus.gungnir.item.VentoHammerCoreItem;
import com.othinus.gungnir.magic.HalfMagicGodHelper;
import com.othinus.gungnir.magic.MagicNetworking;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.magic.SaintSystem;
import com.othinus.gungnir.net.AaaNetworking;
import com.othinus.gungnir.screen.MagicCoreScreenHandler;
import com.othinus.gungnir.util.AaaController;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.SpringPassingWorldManager;
import com.othinus.gungnir.util.WorldPhaseManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.advancement.Advancement;
import net.minecraft.advancement.AdvancementProgress;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.resource.featuretoggle.FeatureFlags;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;
import net.minecraft.world.GameMode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 主神之枪（Gungnir）Fabric 1.20.1 模组主入口。
 */
public class GungnirMod implements ModInitializer {

    public static final String MOD_ID = "gungnir";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static final Identifier ADVANCEMENT_PERFECT_MAGIC_GOD = new Identifier(MOD_ID, "perfect_magic_god");

    public static final GungnirItem GUNGNIR_ITEM = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "gungnir"),
            new GungnirItem()
    );

    public static final AaaArmorItem AAA_ARMOR_ITEM = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "aaa_armor"),
            new AaaArmorItem()
    );

    // === 北欧魔法体系生存成长物品与仪式祭坛 ===
    public static final Item RUNE_STONE_ITEM = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "rune_stone"),
            new Item(new Item.Settings().rarity(Rarity.UNCOMMON))
    );

    public static final NorseGrimoireItem NORSE_GRIMOIRE_ITEM = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "norse_grimoire"),
            new NorseGrimoireItem()
    );

    public static final RunicStaffItem RUNIC_STAFF_ITEM = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "runic_staff"),
            new RunicStaffItem()
    );

    public static final RuneTabletItem RUNE_FIRE_TABLET = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "rune_fire_tablet"),
            new RuneTabletItem(RuneTabletItem.RuneType.FIRE)
    );

    public static final RuneTabletItem RUNE_THUNDER_TABLET = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "rune_thunder_tablet"),
            new RuneTabletItem(RuneTabletItem.RuneType.THUNDER)
    );

    public static final RuneTabletItem RUNE_FROST_TABLET = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "rune_frost_tablet"),
            new RuneTabletItem(RuneTabletItem.RuneType.FROST)
    );

    public static final RuneTabletItem RUNE_FENRIR_TABLET = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "rune_fenrir_tablet"),
            new RuneTabletItem(RuneTabletItem.RuneType.FENRIR)
    );

    public static final AlmightyThorCoreItem ALMIGHTY_THOR_CORE = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "almighty_thor_core"),
            new AlmightyThorCoreItem()
    );

    public static final OllerusThroneCoreItem OLLERUS_THRONE_CORE = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "ollerus_throne_core"),
            new OllerusThroneCoreItem()
    );

    public static final SilviaGauntletItem SILVIA_GAUNTLET = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "silvia_gauntlet"),
            new SilviaGauntletItem()
    );

    public static final ValkyrieSpearItem VALKYRIE_SPEAR_ITEM = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "valkyrie_spear"),
            new ValkyrieSpearItem()
    );

    public static final ValkyrieSaintBladeItem VALKYRIE_SAINT_BLADE = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "valkyrie_saint_blade"),
            new ValkyrieSaintBladeItem()
    );

    public static final IncompleteMagicGodCoreItem INCOMPLETE_MAGIC_GOD_CORE = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "incomplete_magic_god_core"),
            new IncompleteMagicGodCoreItem()
    );

    public static final Block YGGDRASIL_ALTAR_BLOCK = Registry.register(
            Registries.BLOCK,
            new Identifier(MOD_ID, "yggdrasil_altar"),
            new YggdrasilAltarBlock(FabricBlockSettings.create()
                    .strength(5.0f, 1200.0f)
                    .luminance(10)
                    .sounds(BlockSoundGroup.STONE)
                    .requiresTool())
    );

    public static final Item YGGDRASIL_ALTAR_ITEM = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "yggdrasil_altar"),
            new BlockItem(YGGDRASIL_ALTAR_BLOCK, new Item.Settings().rarity(Rarity.RARE))
    );

    // === 十字教体系装备、核心与 5×5 大圣堂圣坛（以右方之火·伯利恒之星为顶点） ===
    public static final Block CATHEDRAL_ALTAR_BLOCK = Registry.register(
            Registries.BLOCK,
            new Identifier(MOD_ID, "cathedral_altar"),
            new CathedralAltarBlock(FabricBlockSettings.create()
                    .strength(5.0f, 1200.0f)
                    .luminance(12)
                    .sounds(BlockSoundGroup.STONE)
                    .requiresTool())
    );

    public static final Item CATHEDRAL_ALTAR_ITEM = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "cathedral_altar"),
            new BlockItem(CATHEDRAL_ALTAR_BLOCK, new Item.Settings().rarity(Rarity.RARE))
    );

    public static final ChristianGrimoireItem CHRISTIAN_GRIMOIRE_ITEM = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "christian_grimoire"),
            new ChristianGrimoireItem()
    );

    public static final JohnsPenGrimoireItem JOHNS_PEN_GRIMOIRE = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "johns_pen_grimoire"),
            new JohnsPenGrimoireItem()
    );

    public static final LotusWandItem LOTUS_WAND_ITEM = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "lotus_wand"),
            new LotusWandItem(new Item.Settings().maxCount(1).rarity(Rarity.UNCOMMON))
    );

    public static final InnocentiusCoreItem INNOCENTIUS_CORE = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "innocentius_core"),
            new InnocentiusCoreItem(new Item.Settings().maxCount(1).rarity(Rarity.RARE))
    );

    public static final BabaYagaRelicItem BABA_YAGA_RELIC = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "baba_yaga_relic"),
            new BabaYagaRelicItem(new Item.Settings().maxCount(1).rarity(Rarity.RARE))
    );

    public static final ShichitenShichitouItem SHICHITEN_SHICHITOU = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "shichiten_shichitou"),
            new ShichitenShichitouItem(new Item.Settings().maxCount(1).rarity(Rarity.EPIC).fireproof())
    );

    public static final VentoHammerCoreItem VENTO_HAMMER_CORE = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "vento_hammer_core"),
            new VentoHammerCoreItem(new Item.Settings().maxCount(1).rarity(Rarity.EPIC).fireproof())
    );

    public static final TerraLightCoreItem TERRA_LIGHT_CORE = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "terra_light_core"),
            new TerraLightCoreItem(new Item.Settings().maxCount(1).rarity(Rarity.EPIC).fireproof())
    );

    public static final AcquaMercyCoreItem ACQUA_MERCY_CORE = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "acqua_mercy_core"),
            new AcquaMercyCoreItem(new Item.Settings().maxCount(1).rarity(Rarity.EPIC).fireproof())
    );

    public static final FiammaHolyRightCoreItem FIAMMA_HOLY_RIGHT_CORE = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "fiamma_holy_right_core"),
            new FiammaHolyRightCoreItem(new Item.Settings().maxCount(1).rarity(Rarity.EPIC).fireproof())
    );

    public static final EntityType<BethlehemStarEntity> BETHLEHEM_STAR_ENTITY = Registry.register(
            Registries.ENTITY_TYPE,
            new Identifier(MOD_ID, "bethlehem_star"),
            FabricEntityTypeBuilder.<BethlehemStarEntity>create(SpawnGroup.MISC, BethlehemStarEntity::new)
                    .dimensions(EntityDimensions.fixed(1.0f, 1.0f))
                    .trackRangeChunks(16)
                    .trackedUpdateRate(1)
                    .build()
    );

    // === 黄金黎明体系（马瑟斯 & 亚雷斯塔 10°=1□ 双顶点） ===
    public static final Block GOLDEN_TEMPLE_ALTAR_BLOCK = Registry.register(
            Registries.BLOCK,
            new Identifier(MOD_ID, "golden_temple_altar"),
            new GoldenTempleAltarBlock(FabricBlockSettings.create()
                    .strength(5.0f, 1200.0f)
                    .luminance(12)
                    .sounds(BlockSoundGroup.STONE)
                    .requiresTool())
    );

    public static final Item GOLDEN_TEMPLE_ALTAR_ITEM = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "golden_temple_altar"),
            new BlockItem(GOLDEN_TEMPLE_ALTAR_BLOCK, new Item.Settings().rarity(Rarity.RARE))
    );

    public static final GoldenGrimoireItem GOLDEN_GRIMOIRE_ITEM = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "golden_grimoire"),
            new GoldenGrimoireItem()
    );

    public static final MinorArcanaDeckItem MINOR_ARCANA_DECK = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "minor_arcana_deck"),
            new MinorArcanaDeckItem()
    );

    public static final FortuneBlackBoxItem FORTUNE_BLACKBOX = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "fortune_blackbox"),
            new FortuneBlackBoxItem()
    );

    public static final BirdwayStaffItem BIRDWAY_STAFF = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "birdway_staff"),
            new BirdwayStaffItem()
    );

    public static final MathersGrimoireItem MATHERS_GRIMOIRE = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "mathers_grimoire"),
            new MathersGrimoireItem()
    );

    public static final BlastingRodItem BLASTING_ROD = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "blasting_rod"),
            new BlastingRodItem()
    );

    public static final EntityType<MathersRitualEntity> MATHERS_RITUAL_ENTITY = Registry.register(
            Registries.ENTITY_TYPE,
            new Identifier(MOD_ID, "mathers_ritual"),
            FabricEntityTypeBuilder.<MathersRitualEntity>create(SpawnGroup.MISC, MathersRitualEntity::new)
                    .dimensions(EntityDimensions.fixed(1.0f, 1.0f))
                    .trackRangeChunks(16)
                    .trackedUpdateRate(1)
                    .build()
    );

    public static final EntityType<BigBangBombEntity> BIG_BANG_BOMB_ENTITY = Registry.register(
            Registries.ENTITY_TYPE,
            new Identifier(MOD_ID, "big_bang_bomb"),
            FabricEntityTypeBuilder.<BigBangBombEntity>create(SpawnGroup.MISC, BigBangBombEntity::new)
                    .dimensions(EntityDimensions.fixed(1.0f, 1.0f))
                    .trackRangeChunks(16)
                    .trackedUpdateRate(1)
                    .build()
    );

    // === 蔷薇十字体系（仅限创造模式/指令，无任何生存合成方式） ===
    public static final SprengelRoseStaffItem SPRENGEL_ROSE_STAFF = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "sprengel_rose_staff"),
            new SprengelRoseStaffItem()
    );

    public static final KingsfordDiscItem KINGSFORD_DISC = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "kingsford_disc"),
            new KingsfordDiscItem()
    );

    public static final CrcRoseCrossItem CRC_ROSE_CROSS = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "crc_rose_cross"),
            new CrcRoseCrossItem()
    );

    public static final EntityType<RosicrucianDomainEntity> ROSICRUCIAN_DOMAIN_ENTITY = Registry.register(
            Registries.ENTITY_TYPE,
            new Identifier(MOD_ID, "rosicrucian_domain"),
            FabricEntityTypeBuilder.<RosicrucianDomainEntity>create(SpawnGroup.MISC, RosicrucianDomainEntity::new)
                    .dimensions(EntityDimensions.fixed(1.0f, 1.0f))
                    .trackRangeChunks(16)
                    .trackedUpdateRate(1)
                    .build()
    );

    // === 希腊-罗马神话魔神：普洛塞庇娜（生存不可获得） ===
    public static final StyxTorchItem STYX_TORCH_ITEM = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "styx_torch"),
            new StyxTorchItem()
    );

    public static final EntityType<ProserpinaRitualEntity> PROSERPINA_RITUAL_ENTITY = Registry.register(
            Registries.ENTITY_TYPE,
            new Identifier(MOD_ID, "proserpina_ritual"),
            FabricEntityTypeBuilder.<ProserpinaRitualEntity>create(SpawnGroup.MISC, ProserpinaRitualEntity::new)
                    .dimensions(EntityDimensions.fixed(1.0f, 1.0f))
                    .trackRangeChunks(16)
                    .trackedUpdateRate(1)
                    .build()
    );

    // === 埃及神话体系魔神：奈芙蒂斯（生存不可获得） ===
    public static final NephthysBandageItem NEPHTHYS_BANDAGE_ITEM = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "nephthys_bandage"),
            new NephthysBandageItem()
    );

    public static final CanopicBackupVesselItem CANOPIC_BACKUP_VESSEL_ITEM = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "canopic_backup_vessel"),
            new CanopicBackupVesselItem()
    );

    public static final EntityType<NephthysWaterBladeEntity> NEPHTHYS_WATER_BLADE_ENTITY = Registry.register(
            Registries.ENTITY_TYPE,
            new Identifier(MOD_ID, "nephthys_water_blade"),
            FabricEntityTypeBuilder.<NephthysWaterBladeEntity>create(SpawnGroup.MISC, NephthysWaterBladeEntity::new)
                    .dimensions(EntityDimensions.fixed(2.0f, 1.2f))
                    .trackRangeChunks(16)
                    .trackedUpdateRate(1)
                    .build()
    );

    public static final EntityType<NephthysRitualEntity> NEPHTHYS_RITUAL_ENTITY = Registry.register(
            Registries.ENTITY_TYPE,
            new Identifier(MOD_ID, "nephthys_ritual"),
            FabricEntityTypeBuilder.<NephthysRitualEntity>create(SpawnGroup.MISC, NephthysRitualEntity::new)
                    .dimensions(EntityDimensions.fixed(1.0f, 1.0f))
                    .trackRangeChunks(16)
                    .trackedUpdateRate(1)
                    .build()
    );

    // === 以诺深渊 · 第十重天 ZAX 大恶魔：科隆尊（生存不可获得） ===
    public static final CoronzonFlamingSwordItem CORONZON_FLAMING_SWORD_ITEM = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "coronzon_flaming_sword"),
            new CoronzonFlamingSwordItem()
    );

    public static final AdikalikaRelicItem ADIKALIKA_RELIC_ITEM = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "adikalika_relic"),
            new AdikalikaRelicItem()
    );

    public static final DivineMixtureObeliskItem DIVINE_MIXTURE_OBELISK_ITEM = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "divine_mixture_obelisk"),
            new DivineMixtureObeliskItem()
    );

    public static final EntityType<CoronzonRitualEntity> CORONZON_RITUAL_ENTITY = Registry.register(
            Registries.ENTITY_TYPE,
            new Identifier(MOD_ID, "coronzon_ritual"),
            FabricEntityTypeBuilder.<CoronzonRitualEntity>create(SpawnGroup.MISC, CoronzonRitualEntity::new)
                    .dimensions(EntityDimensions.fixed(1.0f, 1.0f))
                    .trackRangeChunks(16)
                    .trackedUpdateRate(1)
                    .build()
    );

    // === 上条当麻 · 幻想杀手 / 龙王之颚 / 神净讨魔 ===
    public static final ImagineBreakerItem IMAGINE_BREAKER_ITEM = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "imagine_breaker"),
            new ImagineBreakerItem()
    );

    public static final EntityType<DragonStrikeEntity> DRAGON_STRIKE_ENTITY = Registry.register(
            Registries.ENTITY_TYPE,
            new Identifier(MOD_ID, "dragon_strike"),
            FabricEntityTypeBuilder.<DragonStrikeEntity>create(SpawnGroup.MISC, DragonStrikeEntity::new)
                    .dimensions(EntityDimensions.fixed(2.0f, 2.0f))
                    .trackRangeChunks(16)
                    .trackedUpdateRate(1)
                    .build()
    );

    // === 中国道教 · 尸解仙真魔神「娘娘（Niang-Niang / 娘々）」体系 ===
    public static final NiangNiangPaopeiItem NIANGNIANG_PAOPEI_ITEM = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "niangniang_paopei"),
            new NiangNiangPaopeiItem()
    );

    public static final TaoistTalismanHatItem NIANGNIANG_TALISMAN_ITEM = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "niangniang_talisman"),
            new TaoistTalismanHatItem()
    );

    public static final EntityType<NiangNiangPaopeiEntity> NIANGNIANG_PAOPEI_ENTITY = Registry.register(
            Registries.ENTITY_TYPE,
            new Identifier(MOD_ID, "niangniang_paopei"),
            FabricEntityTypeBuilder.<NiangNiangPaopeiEntity>create(SpawnGroup.MISC, NiangNiangPaopeiEntity::new)
                    .dimensions(EntityDimensions.fixed(1.2f, 1.2f))
                    .trackRangeChunks(12)
                    .trackedUpdateRate(1)
                    .build()
    );

    public static final EntityType<NiangNiangRitualEntity> NIANGNIANG_RITUAL_ENTITY = Registry.register(
            Registries.ENTITY_TYPE,
            new Identifier(MOD_ID, "niangniang_ritual"),
            FabricEntityTypeBuilder.<NiangNiangRitualEntity>create(SpawnGroup.MISC, NiangNiangRitualEntity::new)
                    .dimensions(EntityDimensions.fixed(1.5f, 1.5f))
                    .trackRangeChunks(16)
                    .trackedUpdateRate(1)
                    .build()
    );

    public static final ScreenHandlerType<MagicCoreScreenHandler> MAGIC_CORE_SCREEN_HANDLER = Registry.register(
            Registries.SCREEN_HANDLER,
            new Identifier(MOD_ID, "magic_core_box"),
            new ScreenHandlerType<>(MagicCoreScreenHandler::new, FeatureFlags.VANILLA_FEATURES)
    );

    public static final EntityType<ThrownGungnirEntity> THROWN_GUNGNIR_ENTITY = Registry.register(
            Registries.ENTITY_TYPE,
            new Identifier(MOD_ID, "thrown_gungnir"),
            FabricEntityTypeBuilder.<ThrownGungnirEntity>create(SpawnGroup.MISC, ThrownGungnirEntity::new)
                    .dimensions(EntityDimensions.fixed(0.6f, 0.6f))
                    .trackRangeChunks(12)
                    .trackedUpdateRate(1)
                    .forceTrackedVelocityUpdates(true)
                    .build()
    );

    public static final EntityType<WorldRiftEntity> WORLD_RIFT_ENTITY = Registry.register(
            Registries.ENTITY_TYPE,
            new Identifier(MOD_ID, "world_rift"),
            FabricEntityTypeBuilder.<WorldRiftEntity>create(SpawnGroup.MISC, WorldRiftEntity::new)
                    .dimensions(EntityDimensions.fixed(1.0f, 1.0f))
                    .trackRangeChunks(16)
                    .trackedUpdateRate(1)
                    .build()
    );

    public static final EntityType<AaaBeamEntity> AAA_BEAM_ENTITY = Registry.register(
            Registries.ENTITY_TYPE,
            new Identifier(MOD_ID, "aaa_beam"),
            FabricEntityTypeBuilder.<AaaBeamEntity>create(SpawnGroup.MISC, AaaBeamEntity::new)
                    .dimensions(EntityDimensions.fixed(0.5f, 0.5f))
                    .trackRangeChunks(12)
                    .trackedUpdateRate(1)
                    .build()
    );

    public static final EntityType<AaaMissileEntity> AAA_MISSILE_ENTITY = Registry.register(
            Registries.ENTITY_TYPE,
            new Identifier(MOD_ID, "aaa_missile"),
            FabricEntityTypeBuilder.<AaaMissileEntity>create(SpawnGroup.MISC, AaaMissileEntity::new)
                    .dimensions(EntityDimensions.fixed(0.45f, 0.45f))
                    .trackRangeChunks(10)
                    .trackedUpdateRate(1)
                    .forceTrackedVelocityUpdates(true)
                    .build()
    );

    public static final EntityType<AaaDrillEntity> AAA_DRILL_ENTITY = Registry.register(
            Registries.ENTITY_TYPE,
            new Identifier(MOD_ID, "aaa_drill"),
            FabricEntityTypeBuilder.<AaaDrillEntity>create(SpawnGroup.MISC, AaaDrillEntity::new)
                    .dimensions(EntityDimensions.fixed(1.4f, 1.4f))
                    .trackRangeChunks(12)
                    .trackedUpdateRate(1)
                    .build()
    );

    public static final EntityType<MagicCastEffectEntity> MAGIC_CAST_EFFECT_ENTITY = Registry.register(
            Registries.ENTITY_TYPE,
            new Identifier(MOD_ID, "magic_cast_effect"),
            FabricEntityTypeBuilder.<MagicCastEffectEntity>create(SpawnGroup.MISC, MagicCastEffectEntity::new)
                    .dimensions(EntityDimensions.fixed(0.5f, 0.5f))
                    .trackRangeChunks(10)
                    .trackedUpdateRate(1)
                    .build()
    );

    public static final EntityType<SlashEffectEntity> SLASH_EFFECT_ENTITY = Registry.register(
            Registries.ENTITY_TYPE,
            new Identifier(MOD_ID, "slash_effect"),
            FabricEntityTypeBuilder.<SlashEffectEntity>create(SpawnGroup.MISC, SlashEffectEntity::new)
                    .dimensions(EntityDimensions.fixed(0.8f, 0.8f))
                    .trackRangeChunks(10)
                    .trackedUpdateRate(1)
                    .build()
    );

    public static final EntityType<PhantomSwordEntity> PHANTOM_SWORD_ENTITY = Registry.register(
            Registries.ENTITY_TYPE,
            new Identifier(MOD_ID, "phantom_sword"),
            FabricEntityTypeBuilder.<PhantomSwordEntity>create(SpawnGroup.MISC, PhantomSwordEntity::new)
                    .dimensions(EntityDimensions.fixed(0.5f, 0.5f))
                    .trackRangeChunks(12)
                    .trackedUpdateRate(1)
                    .forceTrackedVelocityUpdates(true)
                    .build()
    );

    public static final ItemGroup NORSE_GROUP = Registry.register(
            Registries.ITEM_GROUP,
            new Identifier(MOD_ID, "norse"),
            FabricItemGroup.builder()
                    .displayName(Text.translatable("itemGroup.gungnir.norse"))
                    .icon(() -> new ItemStack(GUNGNIR_ITEM))
                    .entries((displayContext, entries) -> {
                        entries.add(RUNE_STONE_ITEM);
                        entries.add(NORSE_GRIMOIRE_ITEM);
                        entries.add(RUNIC_STAFF_ITEM);
                        entries.add(YGGDRASIL_ALTAR_ITEM);
                        entries.add(RUNE_FIRE_TABLET);
                        entries.add(RUNE_FROST_TABLET);
                        entries.add(RUNE_THUNDER_TABLET);
                        entries.add(RUNE_FENRIR_TABLET);
                        entries.add(VALKYRIE_SPEAR_ITEM);
                        entries.add(VALKYRIE_SAINT_BLADE);
                        entries.add(SILVIA_GAUNTLET);
                        entries.add(ALMIGHTY_THOR_CORE);
                        entries.add(OLLERUS_THRONE_CORE);
                        entries.add(INCOMPLETE_MAGIC_GOD_CORE);
                        entries.add(GUNGNIR_ITEM);
                    })
                    .build()
    );

    public static final ItemGroup CHRISTIAN_GROUP = Registry.register(
            Registries.ITEM_GROUP,
            new Identifier(MOD_ID, "christian"),
            FabricItemGroup.builder()
                    .displayName(Text.translatable("itemGroup.gungnir.christian"))
                    .icon(() -> new ItemStack(FIAMMA_HOLY_RIGHT_CORE))
                    .entries((displayContext, entries) -> {
                        entries.add(CATHEDRAL_ALTAR_ITEM);
                        entries.add(CHRISTIAN_GRIMOIRE_ITEM);
                        entries.add(JOHNS_PEN_GRIMOIRE);
                        entries.add(LOTUS_WAND_ITEM);
                        entries.add(INNOCENTIUS_CORE);
                        entries.add(BABA_YAGA_RELIC);
                        entries.add(SHICHITEN_SHICHITOU);
                        entries.add(VENTO_HAMMER_CORE);
                        entries.add(TERRA_LIGHT_CORE);
                        entries.add(ACQUA_MERCY_CORE);
                        entries.add(FIAMMA_HOLY_RIGHT_CORE);
                    })
                    .build()
    );

    public static final ItemGroup GOLDEN_GROUP = Registry.register(
            Registries.ITEM_GROUP,
            new Identifier(MOD_ID, "golden"),
            FabricItemGroup.builder()
                    .displayName(Text.translatable("itemGroup.gungnir.golden"))
                    .icon(() -> new ItemStack(BLASTING_ROD))
                    .entries((displayContext, entries) -> {
                        entries.add(GOLDEN_TEMPLE_ALTAR_ITEM);
                        entries.add(GOLDEN_GRIMOIRE_ITEM);
                        entries.add(MINOR_ARCANA_DECK);
                        entries.add(FORTUNE_BLACKBOX);
                        entries.add(BIRDWAY_STAFF);
                        entries.add(MATHERS_GRIMOIRE);
                        entries.add(BLASTING_ROD);
                    })
                    .build()
    );

    public static final ItemGroup ROSICRUCIAN_GROUP = Registry.register(
            Registries.ITEM_GROUP,
            new Identifier(MOD_ID, "rosicrucian"),
            FabricItemGroup.builder()
                    .displayName(Text.translatable("itemGroup.gungnir.rosicrucian"))
                    .icon(() -> new ItemStack(CRC_ROSE_CROSS))
                    .entries((displayContext, entries) -> {
                        entries.add(SPRENGEL_ROSE_STAFF);
                        entries.add(KINGSFORD_DISC);
                        entries.add(CRC_ROSE_CROSS);
                    })
                    .build()
    );

    public static final ItemGroup GRECO_ROMAN_GROUP = Registry.register(
            Registries.ITEM_GROUP,
            new Identifier(MOD_ID, "greco_roman"),
            FabricItemGroup.builder()
                    .displayName(Text.translatable("itemGroup.gungnir.greco_roman"))
                    .icon(() -> new ItemStack(STYX_TORCH_ITEM))
                    .entries((displayContext, entries) -> {
                        entries.add(STYX_TORCH_ITEM);
                    })
                    .build()
    );

    public static final ItemGroup EGYPTIAN_GROUP = Registry.register(
            Registries.ITEM_GROUP,
            new Identifier(MOD_ID, "egyptian"),
            FabricItemGroup.builder()
                    .displayName(Text.translatable("itemGroup.gungnir.egyptian"))
                    .icon(() -> new ItemStack(NEPHTHYS_BANDAGE_ITEM))
                    .entries((displayContext, entries) -> {
                        entries.add(NEPHTHYS_BANDAGE_ITEM);
                        entries.add(CANOPIC_BACKUP_VESSEL_ITEM);
                    })
                    .build()
    );

    public static final ItemGroup ENOCHIAN_GROUP = Registry.register(
            Registries.ITEM_GROUP,
            new Identifier(MOD_ID, "enochian"),
            FabricItemGroup.builder()
                    .displayName(Text.translatable("itemGroup.gungnir.enochian"))
                    .icon(() -> new ItemStack(CORONZON_FLAMING_SWORD_ITEM))
                    .entries((displayContext, entries) -> {
                        entries.add(CORONZON_FLAMING_SWORD_ITEM);
                        entries.add(ADIKALIKA_RELIC_ITEM);
                        entries.add(DIVINE_MIXTURE_OBELISK_ITEM);
                    })
                    .build()
    );

    public static final ItemGroup IMAGINE_BREAKER_GROUP = Registry.register(
            Registries.ITEM_GROUP,
            new Identifier(MOD_ID, "imagine_breaker"),
            FabricItemGroup.builder()
                    .displayName(Text.translatable("itemGroup.gungnir.imagine_breaker"))
                    .icon(() -> new ItemStack(IMAGINE_BREAKER_ITEM))
                    .entries((displayContext, entries) -> {
                        entries.add(IMAGINE_BREAKER_ITEM);
                    })
                    .build()
    );

    public static final ItemGroup TAOIST_GROUP = Registry.register(
            Registries.ITEM_GROUP,
            new Identifier(MOD_ID, "taoist"),
            FabricItemGroup.builder()
                    .displayName(Text.translatable("itemGroup.gungnir.taoist"))
                    .icon(() -> new ItemStack(NIANGNIANG_PAOPEI_ITEM))
                    .entries((displayContext, entries) -> {
                        entries.add(NIANGNIANG_PAOPEI_ITEM);
                        entries.add(NIANGNIANG_TALISMAN_ITEM);
                    })
                    .build()
    );

    public static final ItemGroup SCIENCE_GROUP = Registry.register(
            Registries.ITEM_GROUP,
            new Identifier(MOD_ID, "science"),
            FabricItemGroup.builder()
                    .displayName(Text.translatable("itemGroup.gungnir.science"))
                    .icon(() -> new ItemStack(AAA_ARMOR_ITEM))
                    .entries((displayContext, entries) -> {
                        entries.add(AAA_ARMOR_ITEM);
                    })
                    .build()
    );

    @Override
    public void onInitialize() {
        LOGGER.info("正在加载魔法禁书目录·新约武装模组（主神之枪 / A.A.A. 对魔术式驱动铠）...");
        ModSounds.init();
        AaaNetworking.registerServerReceiver();
        MagicNetworking.registerServerReceivers();
        SlashBladeNetworking.registerServerReceivers();

        // 监听区块加载事件：相位终焉与神罚·春逝期间自动同步新加载区块；复原后自动复原远方区块
        ServerChunkEvents.CHUNK_LOAD.register((world, chunk) -> {
            WorldPhaseManager.onChunkLoad(world, chunk);
            SpringPassingWorldManager.onChunkLoad(world, chunk);
        });

        // 停服/退档前确保所有尚未写盘的春之女神复原区块全部落盘，绝不残留冰块
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            for (net.minecraft.server.world.ServerWorld world : server.getWorlds()) {
                SpringPassingWorldManager.flushAllPendingRestores(world);
            }
        });

        // 新玩家进服或切换维度时，自动同步当前维度的「相位终焉」纯黑虚空状态
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                server.execute(() -> WorldPhaseManager.syncVoidStateToPlayer(handler.player)));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                SlashBladeCombatManager.cleanup(handler.player.getUuid()));
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, origin, destination) ->
                WorldPhaseManager.syncVoidStateToPlayer(player));

        // 拦截左键攻击实体事件：确保可以无视创造模式直接抹杀一切实体（但对其他持枪玩家无效）
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (!world.isClient() && player instanceof ServerPlayerEntity sp) {
                SaintSystem.onSaintMeleeAttack(sp, entity);
                if (SlashBladeWeapon.isSlashBlade(player.getStackInHand(hand))) {
                    SlashBladeCombatManager.performComboSlash(sp);
                    return ActionResult.SUCCESS;
                }
            } else if (world.isClient() && SlashBladeWeapon.isSlashBlade(player.getStackInHand(hand))) {
                return ActionResult.SUCCESS;
            }
            if (GungnirProtection.isPerfectGodWeapon(player.getStackInHand(hand))) {
                if (!world.isClient()) {
                    GungnirProtection.obliterate(entity, player);
                }
                return ActionResult.SUCCESS;
            }
            return ActionResult.PASS;
        });

        // 服务端每 tick 维护“完美魔神”、“对魔术式驱动铠”与全图虚空高速巡检
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (net.minecraft.server.world.ServerWorld world : server.getWorlds()) {
                WorldPhaseManager.tickVoidWorld(world);
                SpringPassingWorldManager.tickWorld(world);
            }
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                PlayerMagicData.tickPlayer(player);
                HalfMagicGodHelper.tickFairyStatus(player);
                SaintSystem.tickPlayer(player);
                SlashBladeCombatManager.tickPlayer(player);
                AaaController.tickPlayerServer(player);
                boolean hasSpear = GungnirProtection.hasGungnir(player);
                if (hasSpear) {
                    // 1. 保持满血与无负面濒死状态
                    if (player.getHealth() < player.getMaxHealth()) {
                        player.setHealth(player.getMaxHealth());
                    }
                    player.setAir(player.getMaxAir());
                    player.extinguish();

                    // 2. 授予等同于创造模式的飞行能力
                    if (!player.getAbilities().allowFlying) {
                        player.getAbilities().allowFlying = true;
                        player.sendAbilitiesUpdate();
                    }
                    GungnirProtection.markFlightGranted(player.getUuid());

                    // 3. 虚空防坠落保护：掉入虚空深处也不会死亡，自动开启飞行并轻缓托举
                    double voidFloor = player.getWorld().getBottomY() - 16.0;
                    if (player.getY() < voidFloor) {
                        if (!player.getAbilities().flying) {
                            player.getAbilities().flying = true;
                            player.sendAbilitiesUpdate();
                        }
                        player.setVelocity(player.getVelocity().x, Math.max(player.getVelocity().y, 0.55), player.getVelocity().z);
                        player.velocityModified = true;
                    }

                    // 4. 确保发放挑战成就“完美魔神”
                    Advancement adv = server.getAdvancementLoader().get(ADVANCEMENT_PERFECT_MAGIC_GOD);
                    if (adv != null) {
                        AdvancementProgress progress = player.getAdvancementTracker().getProgress(adv);
                        if (!progress.isDone()) {
                            for (String criterion : progress.getUnobtainedCriteria()) {
                                player.getAdvancementTracker().grantCriterion(adv, criterion);
                            }
                        }
                    }
                } else if (GungnirProtection.hadFlightGranted(player.getUuid())) {
                    // 失去主神之枪后，若不是创造/旁观模式则回收飞行权限
                    GungnirProtection.clearFlightGranted(player.getUuid());
                    GameMode mode = player.interactionManager.getGameMode();
                    if (mode != GameMode.CREATIVE && mode != GameMode.SPECTATOR) {
                        player.getAbilities().allowFlying = false;
                        player.getAbilities().flying = false;
                        player.sendAbilitiesUpdate();
                    }
                }
            }
        });
    }
}
