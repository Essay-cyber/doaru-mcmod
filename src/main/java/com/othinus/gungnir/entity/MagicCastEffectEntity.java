package com.othinus.gungnir.entity;

import com.othinus.gungnir.GungnirMod;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * 通用施法魔法阵视觉实体（4 阶随魔法等级递增华丽度）：
 * - Tier 1（基础卢恩）：单层前方垂直魔法阵（半径 2.4 格）
 * - Tier 2（女武神/圣人剑气）：脚下+前方双层黄金交错魔法阵（半径 4.2 格）
 * - Tier 3（全能神托尔/圣人崩坏）：脚下+背后+前方三重巨型魔法阵 + 能量光柱（半径 6.5 格）
 * - Tier 4（半步魔神相位冲击）：四重超巨型紫金星辰魔法阵 + 冲天魔神光柱（半径 10.0 格）
 */
public class MagicCastEffectEntity extends Entity {

    public static final int COLOR_GOLD = 0;    // 黄金神辉（女武神/圣人）
    public static final int COLOR_FIRE = 1;    // 炽焰绯红（苏尔特尔）
    public static final int COLOR_FROST = 2;   // 极寒冰蓝（霜巨人）
    public static final int COLOR_THUNDER = 3; // 雷霆青蓝（托尔）
    public static final int COLOR_COSMIC = 4;  // 深渊紫金（芬里尔/魔神）

    private static final EntityDataAccessor<Integer> TIER = SynchedEntityData.defineId(MagicCastEffectEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> COLOR_THEME = SynchedEntityData.defineId(MagicCastEffectEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> CAST_YAW = SynchedEntityData.defineId(MagicCastEffectEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> AGE = SynchedEntityData.defineId(MagicCastEffectEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MAX_AGE = SynchedEntityData.defineId(MagicCastEffectEntity.class, EntityDataSerializers.INT);

    public MagicCastEffectEntity(EntityType<? extends MagicCastEffectEntity> type, Level world) {
        super(type, world);
        this.noPhysics = true;
        // noCulling handled by Renderer.shouldRender()=true
    }

    public static void spawn(ServerLevel world, Vec3 pos, float yaw, int tier, int colorTheme) {
        MagicCastEffectEntity fx = new MagicCastEffectEntity(GungnirMod.MAGIC_CAST_EFFECT_ENTITY, world);
        fx.setPos(pos.x, pos.y, pos.z);
        int clampedTier = Math.max(1, Math.min(4, tier));
        int maxAge = switch (clampedTier) {
            case 1 -> 28; // 1.4s
            case 2 -> 36; // 1.8s
            case 3 -> 46; // 2.3s
            default -> 58; // 2.9s
        };
        fx.entityData.set(TIER, clampedTier);
        fx.entityData.set(COLOR_THEME, colorTheme);
        fx.entityData.set(CAST_YAW, yaw);
        fx.entityData.set(MAX_AGE, maxAge);
        world.addFreshEntity(fx);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(TIER, 1);
        builder.define(COLOR_THEME, COLOR_GOLD);
        builder.define(CAST_YAW, 0.0f);
        builder.define(AGE, 0);
        builder.define(MAX_AGE, 30);
    }

    public int getTier() { return this.entityData.get(TIER); }
    public int getColorTheme() { return this.entityData.get(COLOR_THEME); }
    public float getCastYaw() { return this.entityData.get(CAST_YAW); }
    public int getEffectAge() { return this.entityData.get(AGE); }
    public int getMaxAge() { return Math.max(1, this.entityData.get(MAX_AGE)); }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            int tier = getTier();
            if (this.tickCount % 2 == 0) {
                double r = 1.5 + tier * 1.4;
                for (int i = 0; i < tier * 2; i++) {
                    double a = this.random.nextDouble() * Math.PI * 2.0;
                    this.level().addParticle(
                            tier >= 3 ? ParticleTypes.END_ROD : ParticleTypes.ENCHANT,
                            this.getX() + Math.cos(a) * r,
                            this.getY() + 0.2 + this.random.nextDouble() * (tier * 0.8),
                            this.getZ() + Math.sin(a) * r,
                            0, 0.08 + tier * 0.03, 0
                    );
                }
            }
            return;
        }

        int age = getEffectAge() + 1;
        if (age >= getMaxAge()) {
            this.discard();
        } else {
            this.entityData.set(AGE, age);
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 256.0 * 256.0;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag nbt) {
        this.entityData.set(TIER, nbt.getInt("Tier"));
        this.entityData.set(COLOR_THEME, nbt.getInt("Theme"));
        this.entityData.set(CAST_YAW, nbt.getFloat("CastYaw"));
        this.entityData.set(AGE, nbt.getInt("Age"));
        this.entityData.set(MAX_AGE, Math.max(1, nbt.getInt("MaxAge")));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag nbt) {
        nbt.putInt("Tier", getTier());
        nbt.putInt("Theme", getColorTheme());
        nbt.putFloat("CastYaw", getCastYaw());
        nbt.putInt("Age", getEffectAge());
        nbt.putInt("MaxAge", getMaxAge());
    }

    @Override
    public boolean hurtServer(net.minecraft.server.level.ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
        return false;
    }
}
