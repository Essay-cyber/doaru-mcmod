package com.othinus.gungnir.entity;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.item.MathersGrimoireItem;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * 马瑟斯终极奥义实体 —— 「布莱斯路的秘宝 · 四元素大融合与阿布拉梅林绝灭阵」：
 * - [0~40t] 东/西/南/北四方同时亮起 火/水/风/土 四座独立几何魔法阵，封锁并向中心聚拢半径 38 格内敌人；
 * - [40~110t] 四元素汇聚中央卡巴拉生命之树，每 14 ticks 轮流触发 火→水→风→土 四象轮回审判（120 真伤/轮）；
 * - [120t] 四元素合一引爆「阿布拉梅林终极绝灭」，半径 38 格造成 580 点穿透伤害（可击杀半步魔神，对完美魔神无效）。
 */
public class MathersRitualEntity extends Entity {

    public static final int MAX_LIFETIME = 135; // 6.75 秒

    private static final TrackedData<Integer> RITUAL_AGE =
            DataTracker.registerData(MathersRitualEntity.class, TrackedDataHandlerRegistry.INTEGER);

    @Nullable
    private UUID ownerUuid;

    public MathersRitualEntity(EntityType<? extends MathersRitualEntity> type, World world) {
        super(type, world);
        this.noClip = true;
    }

    public static void spawn(ServerWorld world, ServerPlayerEntity owner, Vec3d center) {
        MathersRitualEntity entity = new MathersRitualEntity(GungnirMod.MATHERS_RITUAL_ENTITY, world);
        entity.setPosition(center.x, center.y, center.z);
        entity.ownerUuid = owner.getUuid();
        world.spawnEntity(entity);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        builder.add(RITUAL_AGE, 0);
    }

    public int getRitualAge() {
        return this.dataTracker.get(RITUAL_AGE);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.getWorld().isClient()) {
            int a = getRitualAge();
            if (a % 2 == 0) {
                double ang = a * 0.25;
                double r = 12.0;
                this.getWorld().addParticle(ParticleTypes.FLAME, this.getX() + Math.cos(ang) * r, this.getY() + 0.6, this.getZ() + Math.sin(ang) * r, 0, 0.12, 0);
                this.getWorld().addParticle(ParticleTypes.END_ROD, this.getX() - Math.cos(ang) * r, this.getY() + 0.6, this.getZ() - Math.sin(ang) * r, 0, 0.12, 0);
            }
            return;
        }

        ServerWorld sw = (ServerWorld) this.getWorld();
        int age = getRitualAge() + 1;
        this.dataTracker.set(RITUAL_AGE, age);
        ServerPlayerEntity owner = ownerUuid != null ? sw.getServer().getPlayerManager().getPlayer(ownerUuid) : null;

        double radius = 38.0;
        Box area = new Box(this.getX() - radius, this.getY() - 14, this.getZ() - radius,
                this.getX() + radius, this.getY() + 28, this.getZ() + radius);

        if (age == 1) {
            sw.playSound(null, this.getX(), this.getY() + 4, this.getZ(), ModSounds.MAGIC_CIRCLE, SoundCategory.PLAYERS, 3.6f, 0.75f);
        }

        // 0~115t：四象结界重力向中心聚拢 + 剥离敌方增益
        if (age <= 115 && age % 8 == 0) {
            for (Entity e : sw.getOtherEntities(owner, area)) {
                if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                    Vec3d pull = this.getPos().subtract(living.getPos());
                    if (pull.lengthSquared() > 9.0) {
                        Vec3d dir = pull.normalize().multiply(0.55);
                        living.addVelocity(dir.x, 0.08, dir.z);
                    }
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 25, 3));
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 25, 2));
                }
            }
        }

        // 40~100t：四象轮回审判（火 → 水 → 风 → 土）
        if (age == 45 || age == 62 || age == 79 || age == 96) {
            int phase = (age - 45) / 17;
            sw.playSound(null, this.getX(), this.getY() + 4, this.getZ(), ModSounds.MAGIC_CIRCLE, SoundCategory.PLAYERS, 2.8f, 0.9f + phase * 0.12f);
            for (Entity e : sw.getOtherEntities(owner, area)) {
                if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                    living.clearStatusEffects();
                    MathersGrimoireItem.dealApexDamage(sw, living, 120.0f);
                    if (phase == 0) living.setOnFireFor(8);
                    else if (phase == 1) living.setFrozenTicks(180);
                    else if (phase == 2) living.addVelocity(0, 1.1, 0);
                    else living.addVelocity(0, -1.6, 0);
                }
            }
        }

        // 120t：布莱斯路秘宝 · 阿布拉梅林终极绝灭！
        if (age == 120) {
            sw.playSound(null, this.getX(), this.getY() + 4, this.getZ(), ModSounds.PHASE_DESTROY, SoundCategory.PLAYERS, 4.0f, 0.8f);
            sw.playSound(null, this.getX(), this.getY() + 4, this.getZ(), SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 3.6f, 0.55f);
            sw.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getY() + 3.0, this.getZ(), 14, 10.0, 5.0, 10.0, 0);
            sw.spawnParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 4.0, this.getZ(), 240, 15.0, 8.0, 15.0, 0.35);

            for (Entity e : sw.getOtherEntities(owner, area)) {
                if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                    MathersGrimoireItem.dealApexDamage(sw, living, 580.0f);
                }
            }
        }

        if (age >= MAX_LIFETIME) {
            this.discard();
        }
    }

    @Override
    public boolean shouldRender(double distance) {
        return distance < 320.0 * 320.0;
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
        this.dataTracker.set(RITUAL_AGE, nbt.getInt("Age"));
        if (nbt.containsUuid("Owner")) this.ownerUuid = nbt.getUuid("Owner");
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        nbt.putInt("Age", getRitualAge());
        if (this.ownerUuid != null) nbt.putUuid("Owner", this.ownerUuid);
    }

    @Override
    public boolean damage(net.minecraft.server.world.ServerWorld world, net.minecraft.entity.damage.DamageSource source, float amount) {
        return false;
    }
}