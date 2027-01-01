package com.othinus.gungnir.magic;

import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * 玩家魔力、北欧魔法境界、术式图鉴掌握度与 NBT 永久存档管理器。
 */
public final class PlayerMagicData {

    public static final int TIER_NONE = 0;
    public static final int TIER_RUNE_MAGE = 1;
    public static final int TIER_YGGDRASIL_PRIEST = 2;
    public static final int TIER_HALF_MAGIC_GOD = 3;
    public static final int TIER_PERFECT_MAGIC_GOD = 4;

    // 北欧魔法体系必须掌握的 6 大核心术式（全掌握方可开启半步魔神与主神之枪最终仪式）
    public static final String SPELL_SURTUR_FIRE = "norse:surtur_fire";
    public static final String SPELL_FROST_GIANT = "norse:frost_giant";
    public static final String SPELL_THOR_THUNDER = "norse:thor_thunder";
    public static final String SPELL_FENRIR_FANG = "norse:fenrir_fang";
    public static final String SPELL_VALKYRIE_CHARGE = "norse:valkyrie_charge";
    public static final String SPELL_ALMIGHTY_THOR = "norse:almighty_thor";

    public static final Map<String, String> NORSE_SPELLS;
    static {
        Map<String, String> m = new LinkedHashMap<>();
        m.put(SPELL_SURTUR_FIRE, "苏尔特尔之炎");
        m.put(SPELL_FROST_GIANT, "霜巨人极寒");
        m.put(SPELL_THOR_THUNDER, "托尔之雷");
        m.put(SPELL_FENRIR_FANG, "芬里尔之噬");
        m.put(SPELL_VALKYRIE_CHARGE, "女武神突刺");
        m.put(SPELL_ALMIGHTY_THOR, "全能神·世界转动");
        NORSE_SPELLS = Collections.unmodifiableMap(m);
    }

    // 十字教魔法体系 6 大核心术式（全掌握方可于 5×5 大圣堂圣坛升华「神圣之右·伯利恒之星」）
    public static final String SPELL_CH_LOTUS = "christian:lotus_wand";
    public static final String SPELL_CH_INNOCENTIUS = "christian:innocentius";
    public static final String SPELL_CH_BABA_YAGA = "christian:baba_yaga";
    public static final String SPELL_CH_YISSEN = "christian:yissen";
    public static final String SPELL_CH_RIGHT_SEAT = "christian:gods_right_seat";
    public static final String SPELL_CH_HOLY_RIGHT = "christian:holy_right";

    public static final Map<String, String> CHRISTIAN_SPELLS;
    static {
        Map<String, String> m = new LinkedHashMap<>();
        m.put(SPELL_CH_LOTUS, "莲花杖·以太冲击");
        m.put(SPELL_CH_INNOCENTIUS, "猎杀魔女之王·纯白之炎");
        m.put(SPELL_CH_BABA_YAGA, "食人魔女·生命之水");
        m.put(SPELL_CH_YISSEN, "天草式·唯闪");
        m.put(SPELL_CH_RIGHT_SEAT, "神之右席·原罪消除");
        m.put(SPELL_CH_HOLY_RIGHT, "神圣之右·第三只手");
        CHRISTIAN_SPELLS = Collections.unmodifiableMap(m);
    }

    public static final String[] CHRISTIAN_TIER_NAMES = {
            "未入教",
            "十字教魔术师",
            "清教精英 / 圣人级",
            "神之右席 (消除原罪)",
            "神圣之右 · 伯利恒之星"
    };

    // 黄金黎明体系 6 大核心术式（全掌握前 5 项方可于 5×5 布莱斯路神殿登临「10°=1□ 至圣者」双顶点）
    public static final String SPELL_GD_TAROT = "golden:minor_arcana";
    public static final String SPELL_GD_BLACKBOX = "golden:fortune_blackbox";
    public static final String SPELL_GD_BIRDWAY = "golden:summoning_bomb";
    public static final String SPELL_GD_FOUR_WEAPONS = "golden:mathers_four_weapons";
    public static final String SPELL_GD_BLASTING_ROD = "golden:blasting_rod";
    public static final String SPELL_GD_BIG_BANG = "golden:big_bang_x10";

    public static final Map<String, String> GOLDEN_SPELLS;
    static {
        Map<String, String> m = new LinkedHashMap<>();
        m.put(SPELL_GD_TAROT, "小秘仪·十剑塔罗");
        m.put(SPELL_GD_BLACKBOX, "弗琼·不可预测黑箱");
        m.put(SPELL_GD_BIRDWAY, "剑与杯之杖·召唤轰炸");
        m.put(SPELL_GD_FOUR_WEAPONS, "马瑟斯·四象秘仪");
        m.put(SPELL_GD_BLASTING_ROD, "亚雷斯塔·冲击之杖");
        m.put(SPELL_GD_BIG_BANG, "十倍宇宙大爆炸 / 布莱斯路秘宝");
        GOLDEN_SPELLS = Collections.unmodifiableMap(m);
    }

    public static final String[] GOLDEN_TIER_NAMES = {
            "未入会",
            "外阵 · 新参者 (0°=0□)",
            "内阵 · 小达人 (5°=6□)",
            "内阵 · 豁免达人 (7°=4□)",
            "秘密首领 · 至圣者 (10°=1□)"
    };

    public static final String[] TIER_NAMES = {
            "未入门",
            "北欧卢恩魔术师",
            "世界树祭司",
            "半步魔神 (50%)",
            "完美魔神 (100%)"
    };

    private static final float[] TIER_MAX_MANA = {100f, 300f, 700f, 2000f, 999999f};
    private static final double[] TIER_ARMOR_BONUS = {0.0, 4.0, 8.0, 16.0, 20.0};
    private static final double[] TIER_TOUGHNESS_BONUS = {0.0, 0.0, 4.0, 10.0, 16.0};
    private static final double[] TIER_HEALTH_BONUS = {0.0, 4.0, 10.0, 30.0, 40.0};

    private static final UUID TIER_ARMOR_UUID = UUID.fromString("9b2f4e10-1a2b-4c3d-8e5f-223344556601");
    private static final UUID TIER_TOUGHNESS_UUID = UUID.fromString("9b2f4e10-1a2b-4c3d-8e5f-223344556602");
    private static final UUID TIER_HEALTH_UUID = UUID.fromString("9b2f4e10-1a2b-4c3d-8e5f-223344556603");

    public static final class State {
        public float mana = 100f;
        public int norseTier = TIER_NONE;
        public int christianTier = TIER_NONE;
        public int goldenTier = TIER_NONE;
        public float lastLeyStrength = 0.2f;
        public SaintSystem.SaintType saintType = SaintSystem.SaintType.NONE;
        public final Set<String> learnedSpells = ConcurrentHashMap.newKeySet();
    }

    private static final Map<UUID, State> STATES = new ConcurrentHashMap<>();
    private static final ThreadLocal<Boolean> STAFF_DISCOUNT = ThreadLocal.withInitial(() -> false);

    private PlayerMagicData() {}

    public static void beginStaffDiscount() { STAFF_DISCOUNT.set(true); }
    public static void endStaffDiscount() { STAFF_DISCOUNT.set(false); }

    public static State get(UUID uuid) {
        return STATES.computeIfAbsent(uuid, k -> new State());
    }

    public static float getMaxMana(int tier) {
        return TIER_MAX_MANA[Math.max(0, Math.min(tier, TIER_MAX_MANA.length - 1))];
    }

    public static void unlockNorseTier(ServerPlayer player, int minTier) {
        State st = get(player.getUUID());
        if (st.norseTier < minTier) {
            st.norseTier = minTier;
            st.mana = Math.max(st.mana, getMaxMana(getEffectiveTier(player, st)));
            MagicNetworking.syncToPlayer(player, st);
        }
    }

    public static void unlockChristianTier(ServerPlayer player, int minTier) {
        State st = get(player.getUUID());
        if (st.christianTier < minTier) {
            st.christianTier = minTier;
            st.mana = Math.max(st.mana, getMaxMana(getEffectiveTier(player, st)));
            MagicNetworking.syncToPlayer(player, st);
        }
    }

    public static void unlockGoldenTier(ServerPlayer player, int minTier) {
        State st = get(player.getUUID());
        if (st.goldenTier < minTier) {
            st.goldenTier = minTier;
            st.mana = Math.max(st.mana, getMaxMana(getEffectiveTier(player, st)));
            MagicNetworking.syncToPlayer(player, st);
        }
    }

    /**
     * 记录玩家首次施展并领悟某项魔法术式（兼容北欧、十字教与黄金黎明）。
     */
    public static void learnSpell(ServerPlayer player, String spellId) {
        State st = get(player.getUUID());
        if (st.learnedSpells.add(spellId)) {
            if (GOLDEN_SPELLS.containsKey(spellId)) {
                String display = GOLDEN_SPELLS.get(spellId);
                int count = getLearnedGoldenCount(st);
                player.displayClientMessage(RainbowTextUtil.flowing(
                        "✡ 领悟黄金黎明术式「" + display + "」(" + count + "/" + GOLDEN_SPELLS.size() + ") ✡",
                        RainbowTextUtil.GOD_GOLD_PALETTE, 1.3f, true, false), false);
            } else if (CHRISTIAN_SPELLS.containsKey(spellId)) {
                String display = CHRISTIAN_SPELLS.get(spellId);
                int count = getLearnedChristianCount(st);
                player.displayClientMessage(RainbowTextUtil.flowing(
                        "✟ 领悟十字教术式「" + display + "」(" + count + "/" + CHRISTIAN_SPELLS.size() + ") ✟",
                        RainbowTextUtil.GOD_GOLD_PALETTE, 1.3f, true, false), false);
            } else {
                String display = NORSE_SPELLS.getOrDefault(spellId, spellId);
                int count = getLearnedNorseCount(st);
                player.displayClientMessage(RainbowTextUtil.flowing(
                        "✦ 领悟北欧术式「" + display + "」(" + count + "/" + NORSE_SPELLS.size() + ") ✦",
                        RainbowTextUtil.GOD_GOLD_PALETTE, 1.3f, true, false), false);
            }
            player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.1f, 1.2f);
            MagicNetworking.syncToPlayer(player, st);
        }
    }

    public static int getLearnedGoldenCount(State st) {
        int c = 0;
        for (String id : GOLDEN_SPELLS.keySet()) {
            if (st.learnedSpells.contains(id)) c++;
        }
        return c;
    }

    public static int encodeGoldenSpellMask(State st) {
        int mask = 0;
        int bit = 0;
        for (String id : GOLDEN_SPELLS.keySet()) {
            if (st.learnedSpells.contains(id)) {
                mask |= (1 << bit);
            }
            bit++;
        }
        return mask;
    }

    public static boolean hasLearnedGoldenPreApexSpells(ServerPlayer player) {
        State st = get(player.getUUID());
        return st.learnedSpells.contains(SPELL_GD_TAROT)
                && st.learnedSpells.contains(SPELL_GD_BLACKBOX)
                && st.learnedSpells.contains(SPELL_GD_BIRDWAY);
    }

    public static String getMissingGoldenPreApexText(ServerPlayer player) {
        State st = get(player.getUUID());
        String[] req = {SPELL_GD_TAROT, SPELL_GD_BLACKBOX, SPELL_GD_BIRDWAY};
        StringBuilder sb = new StringBuilder();
        for (String id : req) {
            if (!st.learnedSpells.contains(id)) {
                if (sb.length() > 0) sb.append("、");
                sb.append(GOLDEN_SPELLS.get(id));
            }
        }
        return sb.toString();
    }

    public static int getLearnedChristianCount(State st) {
        int c = 0;
        for (String id : CHRISTIAN_SPELLS.keySet()) {
            if (st.learnedSpells.contains(id)) c++;
        }
        return c;
    }

    public static int encodeChristianSpellMask(State st) {
        int mask = 0;
        int bit = 0;
        for (String id : CHRISTIAN_SPELLS.keySet()) {
            if (st.learnedSpells.contains(id)) {
                mask |= (1 << bit);
            }
            bit++;
        }
        return mask;
    }

    public static boolean hasLearnedChristianPreApexSpells(ServerPlayer player) {
        // 升华伯利恒之星前需领悟前 5 项十字教核心术式（莲花杖/猎杀魔女之王/食人魔女/唯闪/神之右席）
        State st = get(player.getUUID());
        return st.learnedSpells.contains(SPELL_CH_LOTUS)
                && st.learnedSpells.contains(SPELL_CH_INNOCENTIUS)
                && st.learnedSpells.contains(SPELL_CH_BABA_YAGA)
                && st.learnedSpells.contains(SPELL_CH_YISSEN)
                && st.learnedSpells.contains(SPELL_CH_RIGHT_SEAT);
    }

    public static String getMissingChristianPreApexText(ServerPlayer player) {
        State st = get(player.getUUID());
        String[] req = {SPELL_CH_LOTUS, SPELL_CH_INNOCENTIUS, SPELL_CH_BABA_YAGA, SPELL_CH_YISSEN, SPELL_CH_RIGHT_SEAT};
        StringBuilder sb = new StringBuilder();
        for (String id : req) {
            if (!st.learnedSpells.contains(id)) {
                if (sb.length() > 0) sb.append("、");
                sb.append(CHRISTIAN_SPELLS.get(id));
            }
        }
        return sb.toString();
    }

    public static int getLearnedNorseCount(State st) {
        int c = 0;
        for (String id : NORSE_SPELLS.keySet()) {
            if (st.learnedSpells.contains(id)) c++;
        }
        return c;
    }

    public static int encodeNorseSpellMask(State st) {
        int mask = 0;
        int bit = 0;
        for (String id : NORSE_SPELLS.keySet()) {
            if (st.learnedSpells.contains(id)) {
                mask |= (1 << bit);
            }
            bit++;
        }
        return mask;
    }

    public static boolean hasLearnedAllNorseSpells(ServerPlayer player) {
        return getLearnedNorseCount(get(player.getUUID())) >= NORSE_SPELLS.size();
    }

    public static String getMissingNorseSpellsText(ServerPlayer player) {
        State st = get(player.getUUID());
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : NORSE_SPELLS.entrySet()) {
            if (!st.learnedSpells.contains(e.getKey())) {
                if (sb.length() > 0) sb.append("、");
                sb.append(e.getValue());
            }
        }
        return sb.toString();
    }

    public static void writeNbt(UUID uuid, CompoundTag nbt) {
        State st = STATES.get(uuid);
        if (st == null) return;
        CompoundTag tag = new CompoundTag();
        tag.putFloat("Mana", st.mana);
        tag.putInt("NorseTier", st.norseTier);
        tag.putInt("ChristianTier", st.christianTier);
        tag.putInt("GoldenTier", st.goldenTier);
        tag.putString("SaintType", st.saintType.name());
        ListTag list = new ListTag();
        for (String s : st.learnedSpells) {
            list.add(StringTag.valueOf(s));
        }
        tag.put("LearnedSpells", list);
        nbt.put("GungnirMagicData", tag);
    }

    public static void readNbt(UUID uuid, CompoundTag nbt) {
        if (!nbt.contains("GungnirMagicData", Tag.TAG_COMPOUND)) {
            STATES.remove(uuid);
            return;
        }
        CompoundTag tag = nbt.getCompound("GungnirMagicData");
        State st = get(uuid);
        st.mana = tag.getFloat("Mana");
        st.norseTier = tag.getInt("NorseTier");
        st.christianTier = tag.getInt("ChristianTier");
        st.goldenTier = tag.getInt("GoldenTier");
        if (tag.contains("SaintType")) {
            try {
                st.saintType = SaintSystem.SaintType.valueOf(tag.getString("SaintType"));
            } catch (IllegalArgumentException ignored) {
                st.saintType = SaintSystem.SaintType.NONE;
            }
        }
        st.learnedSpells.clear();
        ListTag list = tag.getList("LearnedSpells", Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            st.learnedSpells.add(list.getString(i));
        }
    }

    public static boolean consumeMana(ServerPlayer player, float cost) {
        if (GungnirProtection.hasGungnir(player) || player.isCreative()) {
            return true;
        }
        float finalCost = Boolean.TRUE.equals(STAFF_DISCOUNT.get()) ? (cost * 0.8f) : cost;
        State st = get(player.getUUID());
        if (st.mana >= finalCost) {
            st.mana -= finalCost;
            MagicNetworking.syncToPlayer(player, st);
            return true;
        }
        player.displayClientMessage(
                RainbowTextUtil.flowing("✦ 魔力不足 (" + (int) st.mana + "/" + (int) finalCost + ")！按 [C] 精炼生命力或前往地脉浓郁处汲取 ✦",
                        RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.2f, true, false),
                true
        );
        return false;
    }

    public static void refineLifeToMana(ServerPlayer player) {
        State st = get(player.getUUID());
        int effectiveTier = getEffectiveTier(player, st);
        float maxMana = getMaxMana(effectiveTier);

        if (effectiveTier >= TIER_PERFECT_MAGIC_GOD) {
            player.displayClientMessage(RainbowTextUtil.rainbow("✦ 完美魔神无需精炼，魔力无穷无尽 ✦", 1.5f, true), true);
            return;
        }
        if (st.mana >= maxMana - 0.5f) {
            player.displayClientMessage(RainbowTextUtil.flowing("✦ 体内魔力已满，无需继续精炼 ✦", RainbowTextUtil.GOD_GOLD_PALETTE, 1.2f, false, false), true);
            return;
        }
        if (player.getHealth() <= 2.5f) {
            player.displayClientMessage(RainbowTextUtil.flowing("✦ 生命力已达临界，无法继续燃烧精炼！ ✦", RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.3f, true, false), true);
            return;
        }

        player.setHealth(player.getHealth() - 2.0f);
        float gain = 65.0f + effectiveTier * 30.0f;
        st.mana = Math.min(maxMana, st.mana + gain);

        ServerLevel world = player.serverLevel();
        world.sendParticles(ParticleTypes.CRIMSON_SPORE, player.getX(), player.getY() + 1.0, player.getZ(), 18, 0.5, 0.8, 0.5, 0.05);
        world.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1.0, player.getZ(), 20, 0.6, 0.8, 0.6, 0.15);
        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2f, 0.65f);
        player.displayClientMessage(RainbowTextUtil.flowing("✦ 精炼生命力化为魔力 +" + (int) gain + " ✦",
                RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.3f, true, false), true);
        MagicNetworking.syncToPlayer(player, st);
    }

    public static int getEffectiveTier(ServerPlayer player, State st) {
        if (GungnirProtection.hasGungnir(player)) {
            return TIER_PERFECT_MAGIC_GOD;
        }
        int base = Math.max(st.norseTier, Math.max(st.christianTier, st.goldenTier));
        if (HalfMagicGodHelper.isHalfMagicGod(player)) {
            return Math.max(base, TIER_HALF_MAGIC_GOD);
        }
        // 右方之火核心在核心匣或背包中时，最高可达第 3 阶魔力/防御（顶点圣光阶为 4 但不赋予无限魔力，保留 2800 极高魔力）
        return Math.min(base, TIER_HALF_MAGIC_GOD);
    }

    public static void tickPlayer(ServerPlayer player) {
        ServerLevel world = player.serverLevel();
        State st = get(player.getUUID());
        int effectiveTier = getEffectiveTier(player, st);

        float ley = LeyLineManager.getLeyLineStrength(world, player.chunkPosition());
        st.lastLeyStrength = ley;

        // 动态应用对应境界的常驻防御力属性（护甲、韧性、生命上限）
        if (world.getGameTime() % 20 == 0) {
            applyTierDefenseAttributes(player, effectiveTier);
        }

        float maxMana = getMaxMana(effectiveTier);
        if (effectiveTier >= TIER_PERFECT_MAGIC_GOD) {
            st.mana = maxMana;
        } else {
            float baseRegen = 0.08f + effectiveTier * 0.07f;
            float leyMultiplier = (ley >= LeyLineManager.NEXUS_THRESHOLD) ? (ley * 4.5f) : (ley * 1.6f);
            st.mana = Math.min(maxMana, st.mana + baseRegen * leyMultiplier);
        }

        if (world.getGameTime() % 10 == 0) {
            MagicNetworking.syncToPlayer(player, st, effectiveTier);
        }
    }

    private static void applyTierDefenseAttributes(ServerPlayer player, int tier) {
        int idx = Math.max(0, Math.min(tier, TIER_ARMOR_BONUS.length - 1));
        updateModifier(player.getAttribute(Attributes.ARMOR), net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("gungnir", "magic_tier_armor"), TIER_ARMOR_BONUS[idx]);
        updateModifier(player.getAttribute(Attributes.ARMOR_TOUGHNESS), net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("gungnir", "magic_tier_toughness"), TIER_TOUGHNESS_BONUS[idx]);
        updateModifier(player.getAttribute(Attributes.MAX_HEALTH), net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("gungnir", "magic_tier_health"), TIER_HEALTH_BONUS[idx]);
    }

    private static void updateModifier(AttributeInstance inst, net.minecraft.resources.ResourceLocation id, double value) {
        if (inst == null) return;
        AttributeModifier existing = inst.getModifier(id);
        if (existing != null) {
            if (Math.abs(existing.amount() - value) < 1e-4) return;
            inst.removeModifier(id);
        }
        if (value > 0.0) {
            inst.addPermanentModifier(new AttributeModifier(id, value, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    public static void resetAll() {
        STATES.clear();
    }
}
