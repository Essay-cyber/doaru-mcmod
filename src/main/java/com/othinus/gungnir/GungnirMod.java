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
import com.othinus.gungnir.entity.PhantomSwordEntity;
import com.othinus.gungnir.entity.ProserpinaRitualEntity;
import com.othinus.gungnir.entity.RosicrucianDomainEntity;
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
import com.othinus.gungnir.magic.ImagineBreakerHelper;
import com.othinus.gungnir.magic.MagicCoreInventory;
import com.othinus.gungnir.magic.MagicNetworking;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.magic.SaintSystem;
import com.othinus.gungnir.net.AaaNetworking;
import com.othinus.gungnir.platform.PlatformServices;
import com.othinus.gungnir.screen.MagicCoreScreenHandler;
import com.othinus.gungnir.util.AaaController;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.SpringPassingWorldManager;
import com.othinus.gungnir.util.WorldPhaseManager;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.chunk.LevelChunk;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.BiConsumer;

/**
 * 魔法禁书目录：相位与魔道（Toaru: Phases & Magic）跨加载器公共主核心。
 * 零外部前置依赖，同时驱动 Fabric 与 Forge (兼容 NeoForge 1.20.1)。
 */
public final class GungnirMod {

    public static final String MOD_ID = "gungnir";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static final ResourceLocation ADVANCEMENT_PERFECT_MAGIC_GOD = id("perfect_magic_god");

    // === 方块 ===
    public static Block YGGDRASIL_ALTAR_BLOCK;
    public static Block CATHEDRAL_ALTAR_BLOCK;
    public static Block GOLDEN_TEMPLE_ALTAR_BLOCK;

    // === 物品 ===
    public static GungnirItem GUNGNIR_ITEM;
    public static AaaArmorItem AAA_ARMOR_ITEM;
    public static Item RUNE_STONE_ITEM;
    public static NorseGrimoireItem NORSE_GRIMOIRE_ITEM;
    public static RunicStaffItem RUNIC_STAFF_ITEM;
    public static RuneTabletItem RUNE_FIRE_TABLET;
    public static RuneTabletItem RUNE_THUNDER_TABLET;
    public static RuneTabletItem RUNE_FROST_TABLET;
    public static RuneTabletItem RUNE_FENRIR_TABLET;
    public static AlmightyThorCoreItem ALMIGHTY_THOR_CORE;
    public static OllerusThroneCoreItem OLLERUS_THRONE_CORE;
    public static SilviaGauntletItem SILVIA_GAUNTLET;
    public static ValkyrieSpearItem VALKYRIE_SPEAR_ITEM;
    public static ValkyrieSaintBladeItem VALKYRIE_SAINT_BLADE;
    public static IncompleteMagicGodCoreItem INCOMPLETE_MAGIC_GOD_CORE;
    public static Item YGGDRASIL_ALTAR_ITEM;

    public static Item CATHEDRAL_ALTAR_ITEM;
    public static ChristianGrimoireItem CHRISTIAN_GRIMOIRE_ITEM;
    public static JohnsPenGrimoireItem JOHNS_PEN_GRIMOIRE;
    public static LotusWandItem LOTUS_WAND_ITEM;
    public static InnocentiusCoreItem INNOCENTIUS_CORE;
    public static BabaYagaRelicItem BABA_YAGA_RELIC;
    public static ShichitenShichitouItem SHICHITEN_SHICHITOU;
    public static VentoHammerCoreItem VENTO_HAMMER_CORE;
    public static TerraLightCoreItem TERRA_LIGHT_CORE;
    public static AcquaMercyCoreItem ACQUA_MERCY_CORE;
    public static FiammaHolyRightCoreItem FIAMMA_HOLY_RIGHT_CORE;

    public static Item GOLDEN_TEMPLE_ALTAR_ITEM;
    public static GoldenGrimoireItem GOLDEN_GRIMOIRE_ITEM;
    public static MinorArcanaDeckItem MINOR_ARCANA_DECK;
    public static FortuneBlackBoxItem FORTUNE_BLACKBOX;
    public static BirdwayStaffItem BIRDWAY_STAFF;
    public static MathersGrimoireItem MATHERS_GRIMOIRE;
    public static BlastingRodItem BLASTING_ROD;

    public static SprengelRoseStaffItem SPRENGEL_ROSE_STAFF;
    public static KingsfordDiscItem KINGSFORD_DISC;
    public static CrcRoseCrossItem CRC_ROSE_CROSS;

    public static StyxTorchItem STYX_TORCH_ITEM;

    public static NephthysBandageItem NEPHTHYS_BANDAGE_ITEM;
    public static CanopicBackupVesselItem CANOPIC_BACKUP_VESSEL_ITEM;

    public static CoronzonFlamingSwordItem CORONZON_FLAMING_SWORD_ITEM;
    public static AdikalikaRelicItem ADIKALIKA_RELIC_ITEM;
    public static DivineMixtureObeliskItem DIVINE_MIXTURE_OBELISK_ITEM;

    public static ImagineBreakerItem IMAGINE_BREAKER_ITEM;

    public static NiangNiangPaopeiItem NIANGNIANG_PAOPEI_ITEM;
    public static TaoistTalismanHatItem NIANGNIANG_TALISMAN_ITEM;

    // === 实体 ===
    public static EntityType<BethlehemStarEntity> BETHLEHEM_STAR_ENTITY;
    public static EntityType<MathersRitualEntity> MATHERS_RITUAL_ENTITY;
    public static EntityType<BigBangBombEntity> BIG_BANG_BOMB_ENTITY;
    public static EntityType<RosicrucianDomainEntity> ROSICRUCIAN_DOMAIN_ENTITY;
    public static EntityType<ProserpinaRitualEntity> PROSERPINA_RITUAL_ENTITY;
    public static EntityType<NephthysWaterBladeEntity> NEPHTHYS_WATER_BLADE_ENTITY;
    public static EntityType<NephthysRitualEntity> NEPHTHYS_RITUAL_ENTITY;
    public static EntityType<CoronzonRitualEntity> CORONZON_RITUAL_ENTITY;
    public static EntityType<DragonStrikeEntity> DRAGON_STRIKE_ENTITY;
    public static EntityType<NiangNiangPaopeiEntity> NIANGNIANG_PAOPEI_ENTITY;
    public static EntityType<NiangNiangRitualEntity> NIANGNIANG_RITUAL_ENTITY;
    public static EntityType<ThrownGungnirEntity> THROWN_GUNGNIR_ENTITY;
    public static EntityType<WorldRiftEntity> WORLD_RIFT_ENTITY;
    public static EntityType<AaaBeamEntity> AAA_BEAM_ENTITY;
    public static EntityType<AaaMissileEntity> AAA_MISSILE_ENTITY;
    public static EntityType<AaaDrillEntity> AAA_DRILL_ENTITY;
    public static EntityType<MagicCastEffectEntity> MAGIC_CAST_EFFECT_ENTITY;
    public static EntityType<SlashEffectEntity> SLASH_EFFECT_ENTITY;
    public static EntityType<PhantomSwordEntity> PHANTOM_SWORD_ENTITY;

    // === 菜单 ===
    public static MenuType<MagicCoreScreenHandler> MAGIC_CORE_SCREEN_HANDLER;

    // === 创造模式标签页 ===
    public static CreativeModeTab NORSE_GROUP;
    public static CreativeModeTab CHRISTIAN_GROUP;
    public static CreativeModeTab GOLDEN_GROUP;
    public static CreativeModeTab ROSICRUCIAN_GROUP;
    public static CreativeModeTab GRECO_ROMAN_GROUP;
    public static CreativeModeTab EGYPTIAN_GROUP;
    public static CreativeModeTab ENOCHIAN_GROUP;
    public static CreativeModeTab IMAGINE_BREAKER_GROUP;
    public static CreativeModeTab TAOIST_GROUP;
    public static CreativeModeTab SCIENCE_GROUP;

    private GungnirMod() {}

    private static final ThreadLocal<ResourceLocation> REG_ID = new ThreadLocal<>();

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    /** 1.21.4 强制 Item.Properties 携带 ResourceKey，通过 regItem 自动注入 */
    public static Item.Properties baseItemProperties() {
        ResourceLocation rl = REG_ID.get();
        Item.Properties p = new Item.Properties();
        return rl != null ? p.setId(ResourceKey.create(Registries.ITEM, rl)) : p;
    }

    /** 1.21.4 强制 BlockBehaviour.Properties 携带 ResourceKey，通过 regBlock 自动注入 */
    public static BlockBehaviour.Properties baseBlockProperties() {
        ResourceLocation rl = REG_ID.get();
        BlockBehaviour.Properties p = BlockBehaviour.Properties.of();
        return rl != null ? p.setId(ResourceKey.create(Registries.BLOCK, rl)) : p;
    }

    /** 1.21.4 武器主手攻击力与攻速属性组件构建器 */
    public static ItemAttributeModifiers weaponModifiers(double damage, double speed) {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, damage, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED,
                        new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, speed, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .build();
    }

    private static <T extends Item> T regItem(BiConsumer<ResourceLocation, Item> r, String name, java.util.function.Supplier<T> factory) {
        ResourceLocation rl = id(name);
        REG_ID.set(rl);
        try {
            T val = factory.get();
            r.accept(rl, val);
            return val;
        } finally {
            REG_ID.remove();
        }
    }

    private static <T extends Block> T regBlock(BiConsumer<ResourceLocation, Block> r, String name, java.util.function.Supplier<T> factory) {
        ResourceLocation rl = id(name);
        REG_ID.set(rl);
        try {
            T val = factory.get();
            r.accept(rl, val);
            return val;
        } finally {
            REG_ID.remove();
        }
    }

    // ===================== 跨平台分表注册方法（NeoForge 1.21.4） =====================

    public static void registerSounds(BiConsumer<ResourceLocation, SoundEvent> r) {
        ModSounds.registerAll(r);
    }

    public static void registerBlocks(BiConsumer<ResourceLocation, Block> r) {
        YGGDRASIL_ALTAR_BLOCK = regBlock(r, "yggdrasil_altar", () -> new YggdrasilAltarBlock(
                baseBlockProperties().strength(5.0f, 1200.0f).lightLevel(s -> 10)
                        .sound(SoundType.STONE).requiresCorrectToolForDrops()));
        CATHEDRAL_ALTAR_BLOCK = regBlock(r, "cathedral_altar", () -> new CathedralAltarBlock(
                baseBlockProperties().strength(5.0f, 1200.0f).lightLevel(s -> 12)
                        .sound(SoundType.STONE).requiresCorrectToolForDrops()));
        GOLDEN_TEMPLE_ALTAR_BLOCK = regBlock(r, "golden_temple_altar", () -> new GoldenTempleAltarBlock(
                baseBlockProperties().strength(5.0f, 1200.0f).lightLevel(s -> 12)
                        .sound(SoundType.STONE).requiresCorrectToolForDrops()));
    }

    public static void registerItems(BiConsumer<ResourceLocation, Item> r) {
        GUNGNIR_ITEM = regItem(r, "gungnir", GungnirItem::new);
        AAA_ARMOR_ITEM = regItem(r, "aaa_armor", PlatformServices.INSTANCE::createAaaArmorItem);

        // 北欧体系
        RUNE_STONE_ITEM = regItem(r, "rune_stone", () -> new Item(baseItemProperties().rarity(Rarity.UNCOMMON)));
        NORSE_GRIMOIRE_ITEM = regItem(r, "norse_grimoire", NorseGrimoireItem::new);
        RUNIC_STAFF_ITEM = regItem(r, "runic_staff", RunicStaffItem::new);
        RUNE_FIRE_TABLET = regItem(r, "rune_fire_tablet", () -> new RuneTabletItem(RuneTabletItem.RuneType.FIRE));
        RUNE_THUNDER_TABLET = regItem(r, "rune_thunder_tablet", () -> new RuneTabletItem(RuneTabletItem.RuneType.THUNDER));
        RUNE_FROST_TABLET = regItem(r, "rune_frost_tablet", () -> new RuneTabletItem(RuneTabletItem.RuneType.FROST));
        RUNE_FENRIR_TABLET = regItem(r, "rune_fenrir_tablet", () -> new RuneTabletItem(RuneTabletItem.RuneType.FENRIR));
        ALMIGHTY_THOR_CORE = regItem(r, "almighty_thor_core", AlmightyThorCoreItem::new);
        OLLERUS_THRONE_CORE = regItem(r, "ollerus_throne_core", OllerusThroneCoreItem::new);
        SILVIA_GAUNTLET = regItem(r, "silvia_gauntlet", SilviaGauntletItem::new);
        VALKYRIE_SPEAR_ITEM = regItem(r, "valkyrie_spear", ValkyrieSpearItem::new);
        VALKYRIE_SAINT_BLADE = regItem(r, "valkyrie_saint_blade", ValkyrieSaintBladeItem::new);
        INCOMPLETE_MAGIC_GOD_CORE = regItem(r, "incomplete_magic_god_core", IncompleteMagicGodCoreItem::new);
        YGGDRASIL_ALTAR_ITEM = regItem(r, "yggdrasil_altar", () -> new BlockItem(YGGDRASIL_ALTAR_BLOCK, baseItemProperties().useBlockDescriptionPrefix().rarity(Rarity.RARE)));

        // 十字教体系
        CATHEDRAL_ALTAR_ITEM = regItem(r, "cathedral_altar", () -> new BlockItem(CATHEDRAL_ALTAR_BLOCK, baseItemProperties().useBlockDescriptionPrefix().rarity(Rarity.RARE)));
        CHRISTIAN_GRIMOIRE_ITEM = regItem(r, "christian_grimoire", ChristianGrimoireItem::new);
        JOHNS_PEN_GRIMOIRE = regItem(r, "johns_pen_grimoire", JohnsPenGrimoireItem::new);
        LOTUS_WAND_ITEM = regItem(r, "lotus_wand", () -> new LotusWandItem(baseItemProperties().stacksTo(1).rarity(Rarity.UNCOMMON)));
        INNOCENTIUS_CORE = regItem(r, "innocentius_core", () -> new InnocentiusCoreItem(baseItemProperties().stacksTo(1).rarity(Rarity.RARE)));
        BABA_YAGA_RELIC = regItem(r, "baba_yaga_relic", () -> new BabaYagaRelicItem(baseItemProperties().stacksTo(1).rarity(Rarity.RARE)));
        SHICHITEN_SHICHITOU = regItem(r, "shichiten_shichitou", () -> new ShichitenShichitouItem(baseItemProperties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));
        VENTO_HAMMER_CORE = regItem(r, "vento_hammer_core", () -> new VentoHammerCoreItem(baseItemProperties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));
        TERRA_LIGHT_CORE = regItem(r, "terra_light_core", () -> new TerraLightCoreItem(baseItemProperties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));
        ACQUA_MERCY_CORE = regItem(r, "acqua_mercy_core", () -> new AcquaMercyCoreItem(baseItemProperties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));
        FIAMMA_HOLY_RIGHT_CORE = regItem(r, "fiamma_holy_right_core", () -> new FiammaHolyRightCoreItem(baseItemProperties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

        // 黄金黎明体系
        GOLDEN_TEMPLE_ALTAR_ITEM = regItem(r, "golden_temple_altar", () -> new BlockItem(GOLDEN_TEMPLE_ALTAR_BLOCK, baseItemProperties().useBlockDescriptionPrefix().rarity(Rarity.RARE)));
        GOLDEN_GRIMOIRE_ITEM = regItem(r, "golden_grimoire", GoldenGrimoireItem::new);
        MINOR_ARCANA_DECK = regItem(r, "minor_arcana_deck", MinorArcanaDeckItem::new);
        FORTUNE_BLACKBOX = regItem(r, "fortune_blackbox", FortuneBlackBoxItem::new);
        BIRDWAY_STAFF = regItem(r, "birdway_staff", BirdwayStaffItem::new);
        MATHERS_GRIMOIRE = regItem(r, "mathers_grimoire", MathersGrimoireItem::new);
        BLASTING_ROD = regItem(r, "blasting_rod", BlastingRodItem::new);

        // 蔷薇十字体系
        SPRENGEL_ROSE_STAFF = regItem(r, "sprengel_rose_staff", SprengelRoseStaffItem::new);
        KINGSFORD_DISC = regItem(r, "kingsford_disc", KingsfordDiscItem::new);
        CRC_ROSE_CROSS = regItem(r, "crc_rose_cross", CrcRoseCrossItem::new);

        // 希腊-罗马 / 埃及 / 以诺 / 幻想杀手 / 中国道教
        STYX_TORCH_ITEM = regItem(r, "styx_torch", StyxTorchItem::new);
        NEPHTHYS_BANDAGE_ITEM = regItem(r, "nephthys_bandage", NephthysBandageItem::new);
        CANOPIC_BACKUP_VESSEL_ITEM = regItem(r, "canopic_backup_vessel", CanopicBackupVesselItem::new);
        CORONZON_FLAMING_SWORD_ITEM = regItem(r, "coronzon_flaming_sword", CoronzonFlamingSwordItem::new);
        ADIKALIKA_RELIC_ITEM = regItem(r, "adikalika_relic", AdikalikaRelicItem::new);
        DIVINE_MIXTURE_OBELISK_ITEM = regItem(r, "divine_mixture_obelisk", DivineMixtureObeliskItem::new);
        IMAGINE_BREAKER_ITEM = regItem(r, "imagine_breaker", ImagineBreakerItem::new);
        NIANGNIANG_PAOPEI_ITEM = regItem(r, "niangniang_paopei", NiangNiangPaopeiItem::new);
        NIANGNIANG_TALISMAN_ITEM = regItem(r, "niangniang_talisman", TaoistTalismanHatItem::new);
    }

    public static void registerEntities(BiConsumer<ResourceLocation, EntityType<?>> r) {
        BETHLEHEM_STAR_ENTITY = regEntity(r, "bethlehem_star", BethlehemStarEntity::new, 1.0f, 1.0f, 16, false);
        MATHERS_RITUAL_ENTITY = regEntity(r, "mathers_ritual", MathersRitualEntity::new, 1.0f, 1.0f, 16, false);
        BIG_BANG_BOMB_ENTITY = regEntity(r, "big_bang_bomb", BigBangBombEntity::new, 1.0f, 1.0f, 16, false);
        ROSICRUCIAN_DOMAIN_ENTITY = regEntity(r, "rosicrucian_domain", RosicrucianDomainEntity::new, 1.0f, 1.0f, 16, false);
        PROSERPINA_RITUAL_ENTITY = regEntity(r, "proserpina_ritual", ProserpinaRitualEntity::new, 1.0f, 1.0f, 16, false);
        NEPHTHYS_WATER_BLADE_ENTITY = regEntity(r, "nephthys_water_blade", NephthysWaterBladeEntity::new, 2.0f, 1.2f, 16, false);
        NEPHTHYS_RITUAL_ENTITY = regEntity(r, "nephthys_ritual", NephthysRitualEntity::new, 1.0f, 1.0f, 16, false);
        CORONZON_RITUAL_ENTITY = regEntity(r, "coronzon_ritual", CoronzonRitualEntity::new, 1.0f, 1.0f, 16, false);
        DRAGON_STRIKE_ENTITY = regEntity(r, "dragon_strike", DragonStrikeEntity::new, 2.0f, 2.0f, 16, false);
        NIANGNIANG_PAOPEI_ENTITY = regEntity(r, "niangniang_paopei", NiangNiangPaopeiEntity::new, 1.2f, 1.2f, 12, false);
        NIANGNIANG_RITUAL_ENTITY = regEntity(r, "niangniang_ritual", NiangNiangRitualEntity::new, 1.5f, 1.5f, 16, false);
        THROWN_GUNGNIR_ENTITY = regEntity(r, "thrown_gungnir", ThrownGungnirEntity::new, 0.6f, 0.6f, 12, true);
        WORLD_RIFT_ENTITY = regEntity(r, "world_rift", WorldRiftEntity::new, 1.0f, 1.0f, 16, false);
        AAA_BEAM_ENTITY = regEntity(r, "aaa_beam", AaaBeamEntity::new, 0.5f, 0.5f, 12, false);
        AAA_MISSILE_ENTITY = regEntity(r, "aaa_missile", AaaMissileEntity::new, 0.45f, 0.45f, 10, true);
        AAA_DRILL_ENTITY = regEntity(r, "aaa_drill", AaaDrillEntity::new, 1.4f, 1.4f, 12, false);
        MAGIC_CAST_EFFECT_ENTITY = regEntity(r, "magic_cast_effect", MagicCastEffectEntity::new, 0.5f, 0.5f, 10, false);
        SLASH_EFFECT_ENTITY = regEntity(r, "slash_effect", SlashEffectEntity::new, 0.8f, 0.8f, 10, false);
        PHANTOM_SWORD_ENTITY = regEntity(r, "phantom_sword", PhantomSwordEntity::new, 0.5f, 0.5f, 12, true);
    }

    public static void registerMenus(BiConsumer<ResourceLocation, MenuType<?>> r) {
        MAGIC_CORE_SCREEN_HANDLER = reg(r, "magic_core_box", PlatformServices.INSTANCE.createMagicCoreMenuType());
    }

    public static void registerTabs(BiConsumer<ResourceLocation, CreativeModeTab> r) {
        NORSE_GROUP = reg(r, "norse", CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
                .title(Component.translatable("itemGroup.gungnir.norse"))
                .icon(() -> new ItemStack(GUNGNIR_ITEM))
                .displayItems((ctx, entries) -> {
                    entries.accept(RUNE_STONE_ITEM);
                    entries.accept(NORSE_GRIMOIRE_ITEM);
                    entries.accept(RUNIC_STAFF_ITEM);
                    entries.accept(YGGDRASIL_ALTAR_ITEM);
                    entries.accept(RUNE_FIRE_TABLET);
                    entries.accept(RUNE_FROST_TABLET);
                    entries.accept(RUNE_THUNDER_TABLET);
                    entries.accept(RUNE_FENRIR_TABLET);
                    entries.accept(VALKYRIE_SPEAR_ITEM);
                    entries.accept(PlatformServices.INSTANCE.resolveNamedSlashBlade(
                            ctx.holders(), "valkyrie_saint_blade", new ItemStack(VALKYRIE_SAINT_BLADE)));
                    entries.accept(SILVIA_GAUNTLET);
                    entries.accept(ALMIGHTY_THOR_CORE);
                    entries.accept(OLLERUS_THRONE_CORE);
                    entries.accept(INCOMPLETE_MAGIC_GOD_CORE);
                    entries.accept(GUNGNIR_ITEM);
                }).build());

        CHRISTIAN_GROUP = reg(r, "christian", CreativeModeTab.builder(CreativeModeTab.Row.TOP, 1)
                .title(Component.translatable("itemGroup.gungnir.christian"))
                .icon(() -> new ItemStack(FIAMMA_HOLY_RIGHT_CORE))
                .displayItems((ctx, entries) -> {
                    entries.accept(CATHEDRAL_ALTAR_ITEM);
                    entries.accept(CHRISTIAN_GRIMOIRE_ITEM);
                    entries.accept(JOHNS_PEN_GRIMOIRE);
                    entries.accept(LOTUS_WAND_ITEM);
                    entries.accept(INNOCENTIUS_CORE);
                    entries.accept(BABA_YAGA_RELIC);
                    entries.accept(PlatformServices.INSTANCE.resolveNamedSlashBlade(
                            ctx.holders(), "shichiten_shichitou", new ItemStack(SHICHITEN_SHICHITOU)));
                    entries.accept(VENTO_HAMMER_CORE);
                    entries.accept(TERRA_LIGHT_CORE);
                    entries.accept(ACQUA_MERCY_CORE);
                    entries.accept(FIAMMA_HOLY_RIGHT_CORE);
                }).build());

        GOLDEN_GROUP = reg(r, "golden", CreativeModeTab.builder(CreativeModeTab.Row.TOP, 2)
                .title(Component.translatable("itemGroup.gungnir.golden"))
                .icon(() -> new ItemStack(BLASTING_ROD))
                .displayItems((ctx, entries) -> {
                    entries.accept(GOLDEN_TEMPLE_ALTAR_ITEM);
                    entries.accept(GOLDEN_GRIMOIRE_ITEM);
                    entries.accept(MINOR_ARCANA_DECK);
                    entries.accept(FORTUNE_BLACKBOX);
                    entries.accept(BIRDWAY_STAFF);
                    entries.accept(MATHERS_GRIMOIRE);
                    entries.accept(BLASTING_ROD);
                }).build());

        ROSICRUCIAN_GROUP = reg(r, "rosicrucian", CreativeModeTab.builder(CreativeModeTab.Row.TOP, 3)
                .title(Component.translatable("itemGroup.gungnir.rosicrucian"))
                .icon(() -> new ItemStack(CRC_ROSE_CROSS))
                .displayItems((ctx, entries) -> {
                    entries.accept(SPRENGEL_ROSE_STAFF);
                    entries.accept(KINGSFORD_DISC);
                    entries.accept(CRC_ROSE_CROSS);
                }).build());

        GRECO_ROMAN_GROUP = reg(r, "greco_roman", CreativeModeTab.builder(CreativeModeTab.Row.TOP, 4)
                .title(Component.translatable("itemGroup.gungnir.greco_roman"))
                .icon(() -> new ItemStack(STYX_TORCH_ITEM))
                .displayItems((ctx, entries) -> entries.accept(STYX_TORCH_ITEM)).build());

        EGYPTIAN_GROUP = reg(r, "egyptian", CreativeModeTab.builder(CreativeModeTab.Row.TOP, 5)
                .title(Component.translatable("itemGroup.gungnir.egyptian"))
                .icon(() -> new ItemStack(NEPHTHYS_BANDAGE_ITEM))
                .displayItems((ctx, entries) -> {
                    entries.accept(NEPHTHYS_BANDAGE_ITEM);
                    entries.accept(CANOPIC_BACKUP_VESSEL_ITEM);
                }).build());

        ENOCHIAN_GROUP = reg(r, "enochian", CreativeModeTab.builder(CreativeModeTab.Row.BOTTOM, 0)
                .title(Component.translatable("itemGroup.gungnir.enochian"))
                .icon(() -> new ItemStack(CORONZON_FLAMING_SWORD_ITEM))
                .displayItems((ctx, entries) -> {
                    entries.accept(PlatformServices.INSTANCE.resolveNamedSlashBlade(
                            ctx.holders(), "coronzon_flaming_sword", new ItemStack(CORONZON_FLAMING_SWORD_ITEM)));
                    entries.accept(ADIKALIKA_RELIC_ITEM);
                    entries.accept(DIVINE_MIXTURE_OBELISK_ITEM);
                }).build());

        IMAGINE_BREAKER_GROUP = reg(r, "imagine_breaker", CreativeModeTab.builder(CreativeModeTab.Row.BOTTOM, 1)
                .title(Component.translatable("itemGroup.gungnir.imagine_breaker"))
                .icon(() -> new ItemStack(IMAGINE_BREAKER_ITEM))
                .displayItems((ctx, entries) -> entries.accept(IMAGINE_BREAKER_ITEM)).build());

        TAOIST_GROUP = reg(r, "taoist", CreativeModeTab.builder(CreativeModeTab.Row.BOTTOM, 2)
                .title(Component.translatable("itemGroup.gungnir.taoist"))
                .icon(() -> new ItemStack(NIANGNIANG_PAOPEI_ITEM))
                .displayItems((ctx, entries) -> {
                    entries.accept(NIANGNIANG_PAOPEI_ITEM);
                    entries.accept(NIANGNIANG_TALISMAN_ITEM);
                }).build());

        SCIENCE_GROUP = reg(r, "science", CreativeModeTab.builder(CreativeModeTab.Row.BOTTOM, 3)
                .title(Component.translatable("itemGroup.gungnir.science"))
                .icon(() -> new ItemStack(AAA_ARMOR_ITEM))
                .displayItems((ctx, entries) -> entries.accept(AAA_ARMOR_ITEM)).build());
    }

    private static <T, B> T reg(BiConsumer<ResourceLocation, B> r, String name, T value) {
        @SuppressWarnings("unchecked")
        B base = (B) value;
        r.accept(id(name), base);
        return value;
    }

    private static <T extends Entity> EntityType<T> regEntity(BiConsumer<ResourceLocation, EntityType<?>> r,
                                                              String name, EntityType.EntityFactory<T> factory,
                                                              float w, float h, int trackChunks, boolean velocityUpdates) {
        ResourceLocation rl = id(name);
        EntityType.Builder<T> builder = EntityType.Builder.<T>of(factory, MobCategory.MISC)
                .sized(w, h)
                .clientTrackingRange(trackChunks)
                .updateInterval(1);
        if (velocityUpdates) {
            builder.fireImmune();
        }
        EntityType<T> type = builder.build(ResourceKey.create(Registries.ENTITY_TYPE, rl));
        r.accept(rl, type);
        return type;
    }

    // ===================== 跨平台公共初始化与事件处理器 =====================

    public static void initCommon() {
        LOGGER.info("正在加载魔法禁书目录：相位与魔道 (平台: {})...", PlatformServices.INSTANCE.getPlatformName());
        AaaNetworking.registerServerReceiver();
        MagicNetworking.registerServerReceivers();
        SlashBladeNetworking.registerServerReceivers();
    }

    public static void onChunkLoad(ServerLevel world, LevelChunk chunk) {
        WorldPhaseManager.onChunkLoad(world, chunk);
        SpringPassingWorldManager.onChunkLoad(world, chunk);
    }

    public static void onServerStopping(MinecraftServer server) {
        for (ServerLevel world : server.getAllLevels()) {
            SpringPassingWorldManager.flushAllPendingRestores(world);
        }
        WorldPhaseManager.resetAll();
        SpringPassingWorldManager.resetAll();
        PlayerMagicData.resetAll();
        MagicCoreInventory.resetAll();
        HalfMagicGodHelper.resetAll();
        SaintSystem.resetAll();
        ImagineBreakerHelper.resetAll();
        AaaController.resetAll();
        SlashBladeCombatManager.resetAll();
        GungnirProtection.resetAll();
        MathersGrimoireItem.resetAll();
        MinorArcanaDeckItem.resetAll();
    }

    public static void onPlayerJoin(ServerPlayer player) {
        WorldPhaseManager.syncVoidStateToPlayer(player);
    }

    public static void onPlayerDisconnect(ServerPlayer player) {
        SlashBladeCombatManager.cleanup(player.getUUID());
    }

    public static void onPlayerChangedDimension(ServerPlayer player) {
        WorldPhaseManager.syncVoidStateToPlayer(player);
    }

    public static InteractionResult onAttackEntity(Player player, Level world, InteractionHand hand, Entity entity) {
        if (!world.isClientSide() && player instanceof ServerPlayer sp) {
            SaintSystem.onSaintMeleeAttack(sp, entity);
            if (SlashBladeWeapon.isSlashBlade(player.getItemInHand(hand))) {
                SlashBladeCombatManager.performComboSlash(sp);
                return InteractionResult.SUCCESS;
            }
        } else if (world.isClientSide() && SlashBladeWeapon.isSlashBlade(player.getItemInHand(hand))) {
            return InteractionResult.SUCCESS;
        }
        if (GungnirProtection.isPerfectGodWeapon(player.getItemInHand(hand))) {
            if (!world.isClientSide()) {
                GungnirProtection.obliterate(entity, player);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    public static void onServerTick(MinecraftServer server) {
        for (ServerLevel world : server.getAllLevels()) {
            WorldPhaseManager.tickVoidWorld(world);
            SpringPassingWorldManager.tickWorld(world);
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            PlayerMagicData.tickPlayer(player);
            HalfMagicGodHelper.tickFairyStatus(player);
            SaintSystem.tickPlayer(player);
            SlashBladeCombatManager.tickPlayer(player);
            AaaController.tickPlayerServer(player);
            boolean hasSpear = GungnirProtection.hasGungnir(player);
            if (hasSpear) {
                if (player.getHealth() < player.getMaxHealth()) {
                    player.setHealth(player.getMaxHealth());
                }
                player.setAirSupply(player.getMaxAirSupply());
                player.clearFire();

                if (!player.getAbilities().mayfly) {
                    player.getAbilities().mayfly = true;
                    player.onUpdateAbilities();
                }
                GungnirProtection.markFlightGranted(player.getUUID());

                double voidFloor = player.level().getMinY() - 16.0;
                if (player.getY() < voidFloor) {
                    if (!player.getAbilities().flying) {
                        player.getAbilities().flying = true;
                        player.onUpdateAbilities();
                    }
                    player.setDeltaMovement(player.getDeltaMovement().x, Math.max(player.getDeltaMovement().y, 0.55), player.getDeltaMovement().z);
                    player.hurtMarked = true;
                }

                AdvancementHolder adv = server.getAdvancements().get(ADVANCEMENT_PERFECT_MAGIC_GOD);
                if (adv != null) {
                    AdvancementProgress progress = player.getAdvancements().getOrStartProgress(adv);
                    if (!progress.isDone()) {
                        for (String criterion : progress.getRemainingCriteria()) {
                            player.getAdvancements().award(adv, criterion);
                        }
                    }
                }
            } else if (GungnirProtection.hadFlightGranted(player.getUUID())) {
                GungnirProtection.clearFlightGranted(player.getUUID());
                GameType mode = player.gameMode.getGameModeForPlayer();
                if (mode != GameType.CREATIVE && mode != GameType.SPECTATOR) {
                    player.getAbilities().mayfly = false;
                    player.getAbilities().flying = false;
                    player.onUpdateAbilities();
                }
            }
        }
    }
}
