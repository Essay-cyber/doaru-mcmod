package com.othinus.gungnir.entity;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.item.ImagineBreakerItem;
import com.othinus.gungnir.magic.HalfMagicGodHelper;
import com.othinus.gungnir.magic.ImagineBreakerHelper;
import com.othinus.gungnir.magic.TranscendentHelper;
import com.othinus.gungnir.util.GungnirProtection;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.EntitySpawnS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.UUID;

/**
 * 龙王之颚 / 神净讨魔 3D 多龙呼啸实体（全程零魔法阵，纯黑红空间裂口 + 3D 群龙腾跃 + 破界粒子光效）：
 * - MODE_DRAGON_STRIKE (0)：8 条多彩巨龙向前扑咬 48 格（强度约等于 CRC/金斯福德，弱于魔神，无法秒杀半步魔神与完美魔神）；
 * - MODE_KAMIJOU_AWAKEN (1)：第二次免死觉醒神净讨魔时的 360° 10 龙破界咆哮（击杀半径 48 格内含完美魔神在内的一切敌对存在）；
 * - MODE_KAMIJOU_ULTIMATE (2)：神净讨魔主动释放的「十龙真身弑神破」（贯穿抹杀半径 64 格内包括完美魔神在内的一切存在！）。
 */
public class DragonStrikeEntity extends Entity {

    public static final int MODE_DRAGON_STRIKE = 0;
    public static final int MODE_KAMIJOU_AWAKEN = 1;
    public static final int MODE_KAMIJOU_ULTIMATE = 2;

    public static final int MAX_LIFETIME = 75;

    private static final TrackedData<Integer> AGE_TICKS = DataTracker.registerData(
            DragonStrikeEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> STRIKE_MODE = DataTracker.registerData(
            DragonStrikeEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Float> AIM_YAW = DataTracker.registerData(
            DragonStrikeEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float> AIM_PITCH = DataTracker.registerData(
            DragonStrikeEntity.class, TrackedDataHandlerRegistry.FLOAT);

    private UUID ownerUuid;
    private Vec3d aimDir = new Vec3d(0, 0, 1);

    public DragonStrikeEntity(EntityType<? extends DragonStrikeEntity> type, World world) {
        super(type, world);
        this.noClip = true;
    }

    public static DragonStrikeEntity spawn(ServerWorld world, ServerPlayerEntity owner, Vec3d pos, Vec3d dir, int mode) {
        DragonStrikeEntity e = new DragonStrikeEntity(GungnirMod.DRAGON_STRIKE_ENTITY, world);
        e.setPosition(pos.x, pos.y, pos.z);
        e.ownerUuid = owner.getUuid();
        e.aimDir = dir.normalize();
        float yaw = (float) (MathHelper.atan2(-e.aimDir.x, e.aimDir.z) * (180.0 / Math.PI));
        float pitch = (float) (-Math.asin(MathHelper.clamp(e.aimDir.y, -1.0, 1.0)) * (180.0 / Math.PI));
        e.dataTracker.set(STRIKE_MODE, mode);
        e.dataTracker.set(AIM_YAW, yaw);
        e.dataTracker.set(AIM_PITCH, pitch);
        world.spawnEntity(e);
        return e;
    }

    @Override
    protected void initDataTracker() {
        this.dataTracker.startTracking(AGE_TICKS, 0);
        this.dataTracker.startTracking(STRIKE_MODE, MODE_DRAGON_STRIKE);
        this.dataTracker.startTracking(AIM_YAW, 0.0f);
        this.dataTracker.startTracking(AIM_PITCH, 0.0f);
    }

    public int getStrikeAge() { return this.dataTracker.get(AGE_TICKS); }
    public int getStrikeMode() { return this.dataTracker.get(STRIKE_MODE); }
    public float getAimYaw() { return this.dataTracker.get(AIM_YAW); }
    public float getAimPitch() { return this.dataTracker.get(AIM_PITCH); }

    @Override
    public void tick() {
        super.tick();
        int mode = getStrikeMode();

        if (this.getWorld().isClient()) {
            int age = getStrikeAge();
            if (age < MAX_LIFETIME - 10) {
                for (int i = 0; i < 6; i++) {
                    double rx = (this.random.nextDouble() - 0.5) * (mode == MODE_DRAGON_STRIKE ? 6.0 : 12.0);
                    double ry = (this.random.nextDouble() - 0.5) * 5.0;
                    double rz = (this.random.nextDouble() - 0.5) * (mode == MODE_DRAGON_STRIKE ? 6.0 : 12.0);
                    this.getWorld().addParticle(
                            mode == MODE_DRAGON_STRIKE
                                    ? (i % 2 == 0 ? ParticleTypes.CRIMSON_SPORE : ParticleTypes.SMOKE)
                                    : (i % 2 == 0 ? ParticleTypes.END_ROD : ParticleTypes.GLOW),
                            this.getX() + rx, this.getY() + ry, this.getZ() + rz,
                            0, 0.08, 0);
                }
            }
            return;
        }

        int age = getStrikeAge() + 1;
        this.dataTracker.set(AGE_TICKS, age);
        ServerWorld sw = (ServerWorld) this.getWorld();
        ServerPlayerEntity owner = ownerUuid != null ? sw.getServer().getPlayerManager().getPlayer(ownerUuid) : null;

        if (mode == MODE_DRAGON_STRIKE) {
            // 龙王之颚：在 6~36t 期间沿前方 48 格推进吞噬（同阶 CRC/金斯福德，弱于魔神！）
            if (age >= 4 && age <= 36 && age % 4 == 0) {
                double dist = ((age - 4) / 32.0) * 44.0 + 4.0;
                Vec3d p = this.getPos().add(this.aimDir.multiply(dist));
                sw.spawnParticles(ParticleTypes.DRAGON_BREATH, p.x, p.y, p.z, 20, 3.0, 2.2, 3.0, 0.12);
                Box hitBox = new Box(p.x - 6.5, p.y - 5.0, p.z - 6.5, p.x + 6.5, p.y + 5.0, p.z + 6.5);
                for (Entity target : sw.getOtherEntities(this, hitBox)) {
                    if (target == owner || target instanceof DragonStrikeEntity) continue;
                    if (ImagineBreakerItem.isNegatableSupernaturalEntity(target)) {
                        target.discard();
                        continue;
                    }
                    if (GungnirProtection.hasGungnir(target)) {
                        // 弱于完美魔神：无法伤害完美魔神
                        continue;
                    }
                    if (target instanceof LivingEntity living) {
                        if (HalfMagicGodHelper.isHalfMagicGod(living)) {
                            // 弱于非完美魔神：仅造成有限重击，无法秒杀半步魔神
                            living.damage(sw.getDamageSources().magic(), 14.0f);
                        } else {
                            // 对非魔神（含 CRC/金斯福德与普通魔法师）：超绝者级近乎无穷吞噬！
                            TranscendentHelper.dealTranscendentDamage(sw, owner, living, TranscendentHelper.NEAR_INFINITE_DAMAGE);
                        }
                    }
                }
            }
        } else {
            // === 神净讨魔（觉醒爆发 / 十龙真身弑神破）：全模组唯一可击杀完美魔神的绝对攻击！ ===
            if (age == 8 || age == 24) {
                double rad = (mode == MODE_KAMIJOU_ULTIMATE) ? 64.0 : 48.0;
                if (age == 8) {
                    sw.createExplosion(owner, this.getX(), this.getY(), this.getZ(),
                            mode == MODE_KAMIJOU_ULTIMATE ? 14.0f : 8.0f, World.ExplosionSourceType.NONE);
                    sw.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getY(), this.getZ(), 10, 6.0, 4.0, 6.0, 0.1);
                }
                Box area = this.getBoundingBox().expand(rad, 42.0, rad);
                for (Entity target : sw.getOtherEntities(this, area)) {
                    if (target == owner || target instanceof DragonStrikeEntity) continue;
                    if (ImagineBreakerItem.isNegatableSupernaturalEntity(target)) {
                        target.discard();
                        continue;
                    }
                    // 贯穿一切不死法则，直接抹杀完美魔神、半步魔神、超绝者与全部敌对实体！
                    ImagineBreakerHelper.slayIncludingPerfectGod(target, owner);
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
        this.dataTracker.set(AGE_TICKS, nbt.getInt("Age"));
        this.dataTracker.set(STRIKE_MODE, nbt.getInt("Mode"));
        this.dataTracker.set(AIM_YAW, nbt.getFloat("Yaw"));
        this.dataTracker.set(AIM_PITCH, nbt.getFloat("Pitch"));
        if (nbt.containsUuid("Owner")) this.ownerUuid = nbt.getUuid("Owner");
        this.aimDir = new Vec3d(nbt.getDouble("Dx"), nbt.getDouble("Dy"), nbt.getDouble("Dz"));
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        nbt.putInt("Age", getStrikeAge());
        nbt.putInt("Mode", getStrikeMode());
        nbt.putFloat("Yaw", getAimYaw());
        nbt.putFloat("Pitch", getAimPitch());
        if (ownerUuid != null) nbt.putUuid("Owner", ownerUuid);
        nbt.putDouble("Dx", aimDir.x);
        nbt.putDouble("Dy", aimDir.y);
        nbt.putDouble("Dz", aimDir.z);
    }

    @Override
    public Packet<ClientPlayPacketListener> createSpawnPacket() {
        return new EntitySpawnS2CPacket(this);
    }
}
