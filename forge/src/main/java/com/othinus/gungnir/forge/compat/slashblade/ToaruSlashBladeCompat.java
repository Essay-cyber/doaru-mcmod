package com.othinus.gungnir.forge.compat.slashblade;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.CoronzonRitualEntity;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.entity.SlashEffectEntity;
import com.othinus.gungnir.item.CoronzonFlamingSwordItem;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.magic.SaintSystem;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import mods.flammpfeil.slashblade.SlashBlade;
import mods.flammpfeil.slashblade.capability.slashblade.ISlashBladeState;
import mods.flammpfeil.slashblade.event.SlashBladeEvent;
import mods.flammpfeil.slashblade.init.DefaultResources;
import mods.flammpfeil.slashblade.item.ItemSlashBlade;
import mods.flammpfeil.slashblade.registry.ComboStateRegistry;
import mods.flammpfeil.slashblade.registry.SlashArtsRegistry;
import mods.flammpfeil.slashblade.registry.SpecialEffectsRegistry;
import mods.flammpfeil.slashblade.registry.combo.ComboState;
import mods.flammpfeil.slashblade.registry.slashblade.SlashBladeDefinition;
import mods.flammpfeil.slashblade.registry.specialeffects.SpecialEffect;
import mods.flammpfeil.slashblade.slasharts.SlashArts;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 正版《拔刀剑：重锋 (SlashBlade: Resharped)》1.20.1 原生附属模块：
 * 仅在检测到已安装 slashblade 模组时动态加载，提供：
 * - 3 把正版名刀（七天七刀 / 女武神圣人巨剑 / 科隆尊火焰剑），完整继承原版拔刀剑动作、刀架、耀魂、锻造与 HUD；
 * - 3 个原生 SA（唯闪 / 女武神·次元裂空斩 / 十质点火焰剑 & 极·FLAMING_SWORD）；
 * - 3 个原生 SE（天草式圣人·三教破防 / 女武神灵格·音爆 / 第十重天 ZAX·切断结合）。
 */
public final class ToaruSlashBladeCompat {

    public static final ResourceLocation SE_AMAKUSA_ID = GungnirMod.id("amakusa_saint");
    public static final ResourceLocation SE_VALKYRIE_ID = GungnirMod.id("valkyrie_stigma");
    public static final ResourceLocation SE_CORONZON_ID = GungnirMod.id("coronzon_abyss");

    private static final Map<UUID, Long> VALKYRIE_WAVE_COOLDOWN = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> CORONZON_ICE_COOLDOWN = new ConcurrentHashMap<>();

    // ===================== 1. 注册原生 ComboState（SA 拔刀动作与技能回调） =====================
    public static final DeferredRegister<ComboState> COMBO_STATES =
            DeferredRegister.create(ComboState.REGISTRY_KEY, GungnirMod.MOD_ID);

    public static final RegistryObject<ComboState> YISSEN_COMBO = COMBO_STATES.register("yissen_slash", () ->
            ComboState.Builder.newInstance()
                    .startAndEnd(400, 459)
                    .priority(50)
                    .motionLoc(DefaultResources.ExMotionLocation)
                    .next(ComboState.TimeoutNext.buildFromFrame(14, e -> SlashBlade.prefix("none")))
                    .nextOfTimeout(e -> SlashBlade.prefix("none"))
                    .addTickAction(ComboState.TimeLineTickAction.getBuilder()
                            .put(2, e -> executeYissen(e, false))
                            .build())
                    .addTickAction(e -> e.fallDistance = 0f)
                    .build());

    public static final RegistryObject<ComboState> YISSEN_JUST_COMBO = COMBO_STATES.register("yissen_just", () ->
            ComboState.Builder.newInstance()
                    .startAndEnd(400, 459)
                    .priority(45)
                    .motionLoc(DefaultResources.ExMotionLocation)
                    .next(ComboState.TimeoutNext.buildFromFrame(15, e -> SlashBlade.prefix("none")))
                    .nextOfTimeout(e -> SlashBlade.prefix("none"))
                    .addTickAction(ComboState.TimeLineTickAction.getBuilder()
                            .put(2, e -> executeYissen(e, true))
                            .build())
                    .addTickAction(e -> e.fallDistance = 0f)
                    .build());

    public static final RegistryObject<ComboState> VALKYRIE_CLEAVE_COMBO = COMBO_STATES.register("valkyrie_cleave_slash", () ->
            ComboState.Builder.newInstance()
                    .startAndEnd(400, 459)
                    .priority(50)
                    .motionLoc(DefaultResources.ExMotionLocation)
                    .next(ComboState.TimeoutNext.buildFromFrame(15, e -> SlashBlade.prefix("none")))
                    .nextOfTimeout(e -> SlashBlade.prefix("none"))
                    .addTickAction(ComboState.TimeLineTickAction.getBuilder()
                            .put(2, e -> executeValkyrieCleave(e, false))
                            .build())
                    .addTickAction(e -> e.fallDistance = 0f)
                    .build());

    public static final RegistryObject<ComboState> VALKYRIE_CLEAVE_JUST_COMBO = COMBO_STATES.register("valkyrie_cleave_just", () ->
            ComboState.Builder.newInstance()
                    .startAndEnd(400, 459)
                    .priority(45)
                    .motionLoc(DefaultResources.ExMotionLocation)
                    .next(ComboState.TimeoutNext.buildFromFrame(16, e -> SlashBlade.prefix("none")))
                    .nextOfTimeout(e -> SlashBlade.prefix("none"))
                    .addTickAction(ComboState.TimeLineTickAction.getBuilder()
                            .put(2, e -> executeValkyrieCleave(e, true))
                            .build())
                    .addTickAction(e -> e.fallDistance = 0f)
                    .build());

    public static final RegistryObject<ComboState> FLAMING_SWORD_COMBO = COMBO_STATES.register("flaming_sword_slash", () ->
            ComboState.Builder.newInstance()
                    .startAndEnd(400, 459)
                    .priority(50)
                    .motionLoc(DefaultResources.ExMotionLocation)
                    .next(ComboState.TimeoutNext.buildFromFrame(16, e -> SlashBlade.prefix("none")))
                    .nextOfTimeout(e -> SlashBlade.prefix("none"))
                    .addTickAction(ComboState.TimeLineTickAction.getBuilder()
                            .put(2, e -> executeFlamingSwordArt(e, false))
                            .build())
                    .addTickAction(e -> e.fallDistance = 0f)
                    .build());

    public static final RegistryObject<ComboState> FLAMING_SWORD_ULTIMATE_COMBO = COMBO_STATES.register("flaming_sword_ultimate", () ->
            ComboState.Builder.newInstance()
                    .startAndEnd(400, 459)
                    .priority(40)
                    .motionLoc(DefaultResources.ExMotionLocation)
                    .next(ComboState.TimeoutNext.buildFromFrame(18, e -> SlashBlade.prefix("none")))
                    .nextOfTimeout(e -> SlashBlade.prefix("none"))
                    .addTickAction(ComboState.TimeLineTickAction.getBuilder()
                            .put(2, e -> executeFlamingSwordArt(e, true))
                            .build())
                    .addTickAction(e -> e.fallDistance = 0f)
                    .build());

    // ===================== 2. 注册原生 SlashArts (SA) =====================
    public static final DeferredRegister<SlashArts> SLASH_ARTS =
            DeferredRegister.create(SlashArts.REGISTRY_KEY, GungnirMod.MOD_ID);

    public static final RegistryObject<SlashArts> SA_YISSEN = SLASH_ARTS.register("yissen", () ->
            new SlashArts(e -> YISSEN_COMBO.getId())
                    .setComboStateJust(e -> YISSEN_JUST_COMBO.getId())
                    .setComboStateSuper(e -> YISSEN_JUST_COMBO.getId()));

    public static final RegistryObject<SlashArts> SA_VALKYRIE_CLEAVE = SLASH_ARTS.register("valkyrie_cleave", () ->
            new SlashArts(e -> VALKYRIE_CLEAVE_COMBO.getId())
                    .setComboStateJust(e -> VALKYRIE_CLEAVE_JUST_COMBO.getId())
                    .setComboStateSuper(e -> VALKYRIE_CLEAVE_JUST_COMBO.getId()));

    public static final RegistryObject<SlashArts> SA_FLAMING_SWORD = SLASH_ARTS.register("flaming_sword_art", () ->
            new SlashArts(e -> e.isShiftKeyDown() ? FLAMING_SWORD_ULTIMATE_COMBO.getId() : FLAMING_SWORD_COMBO.getId())
                    .setComboStateJust(e -> FLAMING_SWORD_ULTIMATE_COMBO.getId())
                    .setComboStateSuper(e -> FLAMING_SWORD_ULTIMATE_COMBO.getId()));

    // ===================== 3. 注册原生 SpecialEffect (SE) =====================
    public static final DeferredRegister<SpecialEffect> SPECIAL_EFFECTS =
            DeferredRegister.create(SpecialEffect.REGISTRY_KEY, GungnirMod.MOD_ID);

    public static final RegistryObject<SpecialEffect> SE_AMAKUSA_SAINT = SPECIAL_EFFECTS.register("amakusa_saint",
            () -> new SpecialEffect(1, true, false));
    public static final RegistryObject<SpecialEffect> SE_VALKYRIE_STIGMA = SPECIAL_EFFECTS.register("valkyrie_stigma",
            () -> new SpecialEffect(1, true, false));
    public static final RegistryObject<SpecialEffect> SE_CORONZON_ABYSS = SPECIAL_EFFECTS.register("coronzon_abyss",
            () -> new SpecialEffect(1, false, false));

    private ToaruSlashBladeCompat() {}

    public static void init(IEventBus modBus) {
        COMBO_STATES.register(modBus);
        SLASH_ARTS.register(modBus);
        SPECIAL_EFFECTS.register(modBus);

        IEventBus forgeBus = MinecraftForge.EVENT_BUS;
        forgeBus.addListener(ToaruSlashBladeCompat::onBladeHit);
        forgeBus.addListener(ToaruSlashBladeCompat::onBladeDoSlash);

        GungnirMod.LOGGER.info("检测到正版《拔刀剑：重锋 (SlashBlade: Resharped)》，已激活魔禁原生拔刀剑附属（七天七刀 / 女武神圣人巨剑 / 科隆尊火焰剑）！");
    }

    /** 从正版拔刀剑数据包注册表构建名刀 ItemStack（找不到时自动安全回退）。 */
    public static ItemStack resolveNamedBlade(HolderLookup.Provider registries, String bladePath, ItemStack fallback) {
        if (registries == null) return fallback;
        try {
            HolderLookup.RegistryLookup<SlashBladeDefinition> lookup = SlashBlade.getSlashBladeDefinitionRegistry(registries);
            ResourceKey<SlashBladeDefinition> key = ResourceKey.create(SlashBladeDefinition.REGISTRY_KEY, GungnirMod.id(bladePath));
            Optional<net.minecraft.core.Holder.Reference<SlashBladeDefinition>> holder = lookup.get(key);
            if (holder.isPresent()) {
                ItemStack blade = holder.get().value().getBlade();
                if (!blade.isEmpty()) {
                    return blade;
                }
            }
        } catch (Throwable t) {
            GungnirMod.LOGGER.debug("解析正版拔刀剑 {} 失败，已回退内置版本: {}", bladePath, t.getMessage());
        }
        return fallback;
    }

    /** 判断该 ItemStack 是否为正版拔刀剑形态的科隆尊火焰剑（携带 gungnir:coronzon_abyss SE）。 */
    public static boolean isCoronzonSlashBlade(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemSlashBlade)) return false;
        return stack.getCapability(ItemSlashBlade.BLADESTATE)
                .map(state -> state.hasSpecialEffect(SE_CORONZON_ID))
                .orElse(false);
    }

    // ===================== 原生 SE 战斗事件监听 =====================

    private static void onBladeHit(SlashBladeEvent.HitEvent event) {
        LivingEntity user = event.getUser();
        LivingEntity target = event.getTarget();
        if (user == null || target == null || user.level().isClientSide()) return;
        if (GungnirProtection.hasGungnir(target)) return;

        ISlashBladeState state = event.getSlashBladeState();
        ServerLevel sw = (ServerLevel) user.level();

        // SE 1: 天草式圣人 · 三教融合破防
        if (state.hasSpecialEffect(SE_AMAKUSA_ID)) {
            target.removeAllEffects();
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120, 0));
            boolean stigma = (user instanceof ServerPlayer sp) && SaintSystem.isStigmaActive(sp.getUUID());
            float extraTrueDmg = stigma ? 26.0f : 12.0f;
            target.invulnerableTime = 0;
            target.hurt(sw.damageSources().fellOutOfWorld(), extraTrueDmg);
        }

        // SE 3: 第十重天 ZAX · 切断结合（大恶魔直接抹杀非完美魔神目标）
        if (state.hasSpecialEffect(SE_CORONZON_ID)) {
            GungnirProtection.obliterate(target, user);
        }
    }

    private static void onBladeDoSlash(SlashBladeEvent.DoSlashEvent event) {
        LivingEntity user = event.getUser();
        if (!(user instanceof ServerPlayer sp)) return;
        ServerLevel sw = sp.serverLevel();
        ISlashBladeState state = event.getSlashBladeState();
        long now = sw.getGameTime();

        // SE 2: 女武神灵格 · 音爆真空斩（挥刀周期性追加 16 格冰金真空剑气波）
        if (state.hasSpecialEffect(SE_VALKYRIE_ID)) {
            long last = VALKYRIE_WAVE_COOLDOWN.getOrDefault(sp.getUUID(), 0L);
            if (now < last || now - last >= 22L) {
                VALKYRIE_WAVE_COOLDOWN.put(sp.getUUID(), now);
                boolean stigma = SaintSystem.isStigmaActive(sp.getUUID());
                float dmg = stigma ? 54.0f : 28.0f;
                Vec3 eye = sp.getEyePosition();
                Vec3 look = sp.getLookAngle().normalize();
                SlashEffectEntity.spawn(sw, eye.add(look.scale(2.8)), sp.getYRot(), sp.getXRot() * 0.4f,
                        event.getRoll(), 4.6f, 0x7FE8FF, 0xFFFFFF, 9, true);
                Set<Entity> hit = new HashSet<>();
                for (double d = 2.0; d <= 16.0; d += 2.0) {
                    Vec3 p = eye.add(look.scale(d));
                    sw.sendParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 3, 0.5, 0.4, 0.5, 0.08);
                    AABB box = new AABB(p.x - 2.4, p.y - 1.8, p.z - 2.4, p.x + 2.4, p.y + 1.8, p.z + 2.4);
                    for (Entity e : sw.getEntities(sp, box)) {
                        if (e instanceof LivingEntity living && hit.add(living) && !GungnirProtection.hasGungnir(living)) {
                            living.invulnerableTime = 0;
                            living.hurt(sw.damageSources().playerAttack(sp), dmg);
                        }
                    }
                }
            }
        }

        // SE 3: 科隆尊火焰剑 潜行挥刀触发「达嚫迦梨迦」超音速冰雹齐射
        if (state.hasSpecialEffect(SE_CORONZON_ID) && sp.isShiftKeyDown()) {
            long last = CORONZON_ICE_COOLDOWN.getOrDefault(sp.getUUID(), 0L);
            if (now < last || now - last >= 18L) {
                CORONZON_ICE_COOLDOWN.put(sp.getUUID(), now);
                Vec3 origin = sp.getEyePosition().add(0, 1.1, 0);
                Vec3 forward = sp.getLookAngle().normalize();
                Vec3 right = forward.cross(new Vec3(0, 1, 0));
                if (right.lengthSqr() < 1e-4) right = new Vec3(1, 0, 0);
                right = right.normalize();
                Vec3 up = right.cross(forward).normalize();
                sw.sendParticles(ParticleTypes.SNOWFLAKE, origin.x, origin.y, origin.z, 32, 0.7, 0.7, 0.7, 0.16);
                for (int i = 0; i < 24; i++) {
                    double rx = (sw.random.nextDouble() - 0.5) * 0.40;
                    double ry = (sw.random.nextDouble() - 0.5) * 0.26;
                    Vec3 ray = forward.add(right.scale(rx)).add(up.scale(ry)).normalize();
                    for (int d = 3; d <= 36; d += 3) {
                        Vec3 p = origin.add(ray.scale(d));
                        if (i % 3 == 0 && d % 6 == 0) {
                            sw.sendParticles(ParticleTypes.SNOWFLAKE, p.x, p.y, p.z, 1, 0, 0, 0, 0.02);
                        }
                        if (d % 6 == 0) {
                            AABB box = new AABB(p.x - 1.5, p.y - 1.5, p.z - 1.5, p.x + 1.5, p.y + 1.5, p.z + 1.5);
                            for (Entity t : sw.getEntities(sp, box)) {
                                if (!GungnirProtection.isProtectedEntity(t)) {
                                    GungnirProtection.obliterate(t, sp);
                                }
                            }
                        }
                    }
                }
                sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.8f, 1.55f);
                sp.displayClientMessage(RainbowTextUtil.flowing("✦ 达嚫迦梨迦 · 冰雹齐射 ✦", CoronzonFlamingSwordItem.ICE_HAIL_PALETTE, 1.5f, true, false), true);
            }
        }
    }

    // ===================== 原生 SA 技能执行 =====================

    private static void executeYissen(LivingEntity user, boolean isJust) {
        if (!(user instanceof ServerPlayer sp)) return;
        ServerLevel sw = sp.serverLevel();
        PlayerMagicData.unlockChristianTier(sp, 2);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_CH_YISSEN);

        boolean stigma = SaintSystem.isStigmaActive(sp.getUUID());
        int dashDist = isJust ? 22 : 16;
        float dmg = (stigma ? 190.0f : 105.0f) * (isJust ? 1.4f : 1.0f);

        Vec3 start = sp.position();
        Vec3 dir = sp.getLookAngle().normalize();
        MagicCastEffectEntity.spawn(sw, start, sp.getYRot(), stigma ? 3 : 2, MagicCastEffectEntity.COLOR_GOLD);
        sw.playSound(null, start.x, start.y, start.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 2.5f, 0.55f);
        sw.playSound(null, start.x, start.y, start.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.2f, 1.55f);

        Set<Entity> hitSet = new HashSet<>();
        Vec3 finalPos = start;
        int slashes = isJust ? 9 : 7;
        for (int i = 1; i <= dashDist; i++) {
            Vec3 p = start.add(dir.scale(i));
            if (sw.getBlockState(BlockPos.containing(p.x, p.y + 0.2, p.z)).isSolid()
                    || sw.getBlockState(BlockPos.containing(p.x, p.y + 1.4, p.z)).isSolid()) break;
            finalPos = p;
            if (i % 2 == 0) {
                sw.sendParticles(ParticleTypes.END_ROD, p.x, p.y + 1.1, p.z, 4, 0.4, 0.4, 0.4, 0.04);
            }
            if (i % Math.max(1, dashDist / slashes) == 0) {
                float roll = ((i * 53) % 140) - 70f;
                SlashEffectEntity.spawn(sw, p.add(0, 1.1, 0), sp.getYRot() + ((i % 2 == 0) ? 18f : -18f),
                        sp.getXRot() * 0.4f, roll, isJust ? 5.6f : 4.6f,
                        (i % 2 == 0) ? 0xFFF2D6 : 0xFFD166, 0xFFFFFF, 11, true);
            }
            AABB box = new AABB(p.x - 3.2, p.y - 1.6, p.z - 3.2, p.x + 3.2, p.y + 3.2, p.z + 3.2);
            for (Entity e : sw.getEntities(sp, box)) {
                if (e instanceof LivingEntity living && hitSet.add(living) && !GungnirProtection.hasGungnir(living)) {
                    living.invulnerableTime = 0;
                    living.hurt(sw.damageSources().fellOutOfWorld(), dmg);
                }
            }
        }
        SlashEffectEntity.spawn(sw, finalPos.add(0, 1.15, 0), sp.getYRot(), 0f, 12f, isJust ? 6.8f : 5.6f, 0xFFD166, 0xFFFFFF, 12, true);
        sp.teleportTo(sw, finalPos.x, finalPos.y, finalPos.z, sp.getYRot(), sp.getXRot());
        sp.fallDistance = 0f;
        sp.displayClientMessage(RainbowTextUtil.flowing(isJust ? "✟ 极·唯闪 ✟" : "✟ 唯闪 ✟",
                RainbowTextUtil.GOD_GOLD_PALETTE, 1.5f, true, false), true);
    }

    private static void executeValkyrieCleave(LivingEntity user, boolean isJust) {
        if (!(user instanceof ServerPlayer sp)) return;
        ServerLevel sw = sp.serverLevel();
        boolean stigma = SaintSystem.isStigmaActive(sp.getUUID());
        MagicCastEffectEntity.spawn(sw, sp.position(), sp.getYRot(), stigma ? 3 : 2, MagicCastEffectEntity.COLOR_GOLD);

        float dmg = (stigma ? 125.0f : 65.0f) * (isJust ? 1.4f : 1.0f);
        double maxDist = isJust ? 34.0 : 26.0;
        Vec3 eye = sp.getEyePosition();
        Vec3 look = sp.getLookAngle().normalize();
        Set<Entity> hit = new HashSet<>();

        int waveIdx = 0;
        for (double d = 3.0; d <= maxDist; d += 2.2) {
            Vec3 p = eye.add(look.scale(d));
            if (waveIdx % 2 == 0) {
                float r = (float) (4.6 + d * 0.14) * (stigma ? 1.2f : 1.0f);
                SlashEffectEntity.spawn(sw, p, sp.getYRot(), sp.getXRot() * 0.35f,
                        (waveIdx % 4 == 0) ? 28f : -28f, r,
                        (waveIdx % 4 == 0) ? 0x7FE8FF : 0xFFE066, 0xFFFFFF, 11, true);
            }
            waveIdx++;
            sw.sendParticles(stigma ? ParticleTypes.END_ROD : ParticleTypes.CRIT, p.x, p.y, p.z, 6, 0.9, 0.6, 0.9, 0.14);
            AABB box = new AABB(p.x - 3.2, p.y - 2.4, p.z - 3.2, p.x + 3.2, p.y + 2.4, p.z + 3.2);
            for (Entity e : sw.getEntities(sp, box)) {
                if (e instanceof LivingEntity living && hit.add(living) && !GungnirProtection.hasGungnir(living)) {
                    living.invulnerableTime = 0;
                    living.hurt(sw.damageSources().playerAttack(sp), dmg);
                    living.push(look.x * 0.9, 0.55, look.z * 0.9);
                    living.hurtMarked = true;
                }
            }
        }
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_THROW, SoundSource.PLAYERS, 2.2f, 0.78f);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.1f, 1.3f);
        sp.displayClientMessage(RainbowTextUtil.flowing(isJust ? "✦ 极·女武神次元裂空斩 ✦" : "✦ 女武神 · 次元裂空斩 ✦",
                RainbowTextUtil.GOD_GOLD_PALETTE, 1.45f, true, false), true);
    }

    private static void executeFlamingSwordArt(LivingEntity user, boolean isUltimate) {
        if (!(user instanceof ServerPlayer sp)) return;
        ServerLevel sw = sp.serverLevel();
        Vec3 look = sp.getLookAngle().normalize();

        if (isUltimate) {
            // Just 完美蓄力或潜行触发：终极「Magick: FLAMING_SWORD」巨大竖直生命之树 + 333 扩散大爆炸！
            CoronzonRitualEntity.spawnFlamingSword(sw, sp, sp.position(), look);
            sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1, false, false));
            sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_CIRCLE, SoundSource.PLAYERS, 3.2f, 0.78f);
            sp.displayClientMessage(RainbowTextUtil.flowing("✦ Magick: FLAMING_SWORD ✦",
                    CoronzonFlamingSwordItem.CORONZON_PALETTE, 1.65f, true, false), true);
            return;
        }

        // 常规 SA：十质点 · 火焰剑立体连斩
        Vec3 eye = sp.getEyePosition();
        for (int i = 0; i < 10; i++) {
            double d = 3.0 + 27.0 * (i / 9.0);
            Vec3 p = eye.add(look.scale(d));
            float roll = (i % 2 == 0 ? 1 : -1) * (18f + (i * 23) % 68);
            SlashEffectEntity.spawn(sw, p, sp.getYRot() + (i % 2 == 0 ? 14f : -14f), sp.getXRot() * 0.4f, roll,
                    5.0f + (i % 3) * 1.1f, (i % 2 == 0) ? 0xFF3B30 : 0xFFAA33, 0xFFF5CC, 12, true);
            sw.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 10, 1.0, 0.8, 1.0, 0.08);
            AABB hitBox = new AABB(p.x - 3.6, p.y - 3.0, p.z - 3.6, p.x + 3.6, p.y + 3.0, p.z + 3.6);
            for (Entity target : sw.getEntities(sp, hitBox)) {
                if (!GungnirProtection.isProtectedEntity(target)) {
                    GungnirProtection.obliterate(target, sp);
                }
            }
        }
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_BEAM, SoundSource.PLAYERS, 2.0f, 0.82f);
        sp.displayClientMessage(RainbowTextUtil.flowing("✦ 十质点 · 火焰连斩 ✦",
                CoronzonFlamingSwordItem.CORONZON_PALETTE, 1.55f, true, false), true);
    }

    public static void cleanup(UUID uuid) {
        VALKYRIE_WAVE_COOLDOWN.remove(uuid);
        CORONZON_ICE_COOLDOWN.remove(uuid);
    }

    public static void resetAll() {
        VALKYRIE_WAVE_COOLDOWN.clear();
        CORONZON_ICE_COOLDOWN.clear();
    }
}
