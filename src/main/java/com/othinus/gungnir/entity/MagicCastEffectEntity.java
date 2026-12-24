package com.othinus.gungnir.entity;

import com.othinus.gungnir.GungnirMod;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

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

    private static final TrackedData<Integer> TIER = DataTracker.registerData(MagicCastEffectEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> COLOR_THEME = DataTracker.registerData(MagicCastEffectEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Float> CAST_YAW = DataTracker.registerData(MagicCastEffectEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Integer> AGE = DataTracker.registerData(MagicCastEffectEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> MAX_AGE = DataTracker.registerData(MagicCastEffectEntity.class, TrackedDataHandlerRegistry.INTEGER);

    public MagicCastEffectEntity(EntityType<? extends MagicCastEffectEntity> type, World world) {
        super(type, world);
        this.noClip = true;
    }

    public static void spawn(ServerWorld world, Vec3d pos, float yaw, int tier, int colorTheme) {
        MagicCastEffectEntity fx = new MagicCastEffectEntity(GungnirMod.MAGIC_CAST_EFFECT_ENTITY, world);
        fx.setPosition(pos.x, pos.y, pos.z);
        int clampedTier = Math.max(1, Math.min(4, tier));
        int maxAge = switch (clampedTier) {
            case 1 -> 28; // 1.4s
            case 2 -> 36; // 1.8s
            case 3 -> 46; // 2.3s
            default -> 58; // 2.9s
        };
        fx.dataTracker.set(TIER, clampedTier);
        fx.dataTracker.set(COLOR_THEME, colorTheme);
        fx.dataTracker.set(CAST_YAW, yaw);
        fx.dataTracker.set(MAX_AGE, maxAge);
        world.spawnEntity(fx);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        builder.add(TIER, 1);
        builder.add(COLOR_THEME, COLOR_GOLD);
        builder.add(CAST_YAW, 0.0f);
        builder.add(AGE, 0);
        builder.add(MAX_AGE, 30);
    }

    public int getTier() { return this.dataTracker.get(TIER); }
    public int getColorTheme() { return this.dataTracker.get(COLOR_THEME); }
    public float getCastYaw() { return this.dataTracker.get(CAST_YAW); }
    public int getEffectAge() { return this.dataTracker.get(AGE); }
    public int getMaxAge() { return Math.max(1, this.dataTracker.get(MAX_AGE)); }

    @Override
    public void tick() {
        super.tick();
        if (this.getWorld().isClient()) {
            int tier = getTier();
            if (this.age % 2 == 0) {
                double r = 1.5 + tier * 1.4;
                for (int i = 0; i < tier * 2; i++) {
                    double a = this.random.nextDouble() * Math.PI * 2.0;
                    this.getWorld().addParticle(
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
            this.dataTracker.set(AGE, age);
        }
    }

    @Override
    public boolean shouldRender(double distance) {
        return distance < 256.0 * 256.0;
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
        this.dataTracker.set(TIER, nbt.getInt("Tier"));
        this.dataTracker.set(COLOR_THEME, nbt.getInt("Theme"));
        this.dataTracker.set(CAST_YAW, nbt.getFloat("CastYaw"));
        this.dataTracker.set(AGE, nbt.getInt("Age"));
        this.dataTracker.set(MAX_AGE, Math.max(1, nbt.getInt("MaxAge")));
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        nbt.putInt("Tier", getTier());
        nbt.putInt("Theme", getColorTheme());
        nbt.putFloat("CastYaw", getCastYaw());
        nbt.putInt("Age", getEffectAge());
        nbt.putInt("MaxAge", getMaxAge());
    }

    @Override
    public boolean damage(net.minecraft.server.world.ServerWorld world, net.minecraft.entity.damage.DamageSource source, float amount) {
        return false;
    }
}