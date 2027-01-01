package com.othinus.gungnir.entity;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.item.ImagineBreakerItem;
import com.othinus.gungnir.magic.HalfMagicGodHelper;
import com.othinus.gungnir.magic.ImagineBreakerHelper;
import com.othinus.gungnir.magic.TranscendentHelper;
import com.othinus.gungnir.util.GungnirProtection;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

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

    private static final EntityDataAccessor<Integer> AGE_TICKS = SynchedEntityData.defineId(
            DragonStrikeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STRIKE_MODE = SynchedEntityData.defineId(
            DragonStrikeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> AIM_YAW = SynchedEntityData.defineId(
            DragonStrikeEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> AIM_PITCH = SynchedEntityData.defineId(
            DragonStrikeEntity.class, EntityDataSerializers.FLOAT);

    private UUID ownerUuid;
    private Vec3 aimDir = new Vec3(0, 0, 1);

    public DragonStrikeEntity(EntityType<? extends DragonStrikeEntity> type, Level world) {
        super(type, world);
        this.noPhysics = true;
        // noCulling handled by Renderer.shouldRender()=true
    }

    public static DragonStrikeEntity spawn(ServerLevel world, ServerPlayer owner, Vec3 pos, Vec3 dir, int mode) {
        DragonStrikeEntity e = new DragonStrikeEntity(GungnirMod.DRAGON_STRIKE_ENTITY, world);
        e.setPos(pos.x, pos.y, pos.z);
        e.ownerUuid = owner.getUUID();
        e.aimDir = dir.normalize();
        float yaw = (float) (Mth.atan2(-e.aimDir.x, e.aimDir.z) * (180.0 / Math.PI));
        float pitch = (float) (-Math.asin(Mth.clamp(e.aimDir.y, -1.0, 1.0)) * (180.0 / Math.PI));
        e.entityData.set(STRIKE_MODE, mode);
        e.entityData.set(AIM_YAW, yaw);
        e.entityData.set(AIM_PITCH, pitch);
        world.addFreshEntity(e);
        return e;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(AGE_TICKS, 0);
        builder.define(STRIKE_MODE, MODE_DRAGON_STRIKE);
        builder.define(AIM_YAW, 0.0f);
        builder.define(AIM_PITCH, 0.0f);
    }

    public int getStrikeAge() { return this.entityData.get(AGE_TICKS); }
    public int getStrikeMode() { return this.entityData.get(STRIKE_MODE); }
    public float getAimYaw() { return this.entityData.get(AIM_YAW); }
    public float getAimPitch() { return this.entityData.get(AIM_PITCH); }

    @Override
    public void tick() {
        super.tick();
        int mode = getStrikeMode();

        if (this.level().isClientSide()) {
            int age = getStrikeAge();
            if (age < MAX_LIFETIME - 10) {
                for (int i = 0; i < 6; i++) {
                    double rx = (this.random.nextDouble() - 0.5) * (mode == MODE_DRAGON_STRIKE ? 6.0 : 12.0);
                    double ry = (this.random.nextDouble() - 0.5) * 5.0;
                    double rz = (this.random.nextDouble() - 0.5) * (mode == MODE_DRAGON_STRIKE ? 6.0 : 12.0);
                    this.level().addParticle(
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
        this.entityData.set(AGE_TICKS, age);
        ServerLevel sw = (ServerLevel) this.level();
        ServerPlayer owner = ownerUuid != null ? sw.getServer().getPlayerList().getPlayer(ownerUuid) : null;

        if (mode == MODE_DRAGON_STRIKE) {
            // 龙王之颚：在 6~36t 期间沿前方 48 格推进吞噬（同阶 CRC/金斯福德，弱于魔神！）
            if (age >= 4 && age <= 36 && age % 4 == 0) {
                double dist = ((age - 4) / 32.0) * 44.0 + 4.0;
                Vec3 p = this.position().add(this.aimDir.scale(dist));
                sw.sendParticles(ParticleTypes.DRAGON_BREATH, p.x, p.y, p.z, 20, 3.0, 2.2, 3.0, 0.12);
                AABB hitBox = new AABB(p.x - 6.5, p.y - 5.0, p.z - 6.5, p.x + 6.5, p.y + 5.0, p.z + 6.5);
                for (Entity target : sw.getEntities(this, hitBox)) {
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
                            living.hurtServer(sw, sw.damageSources().magic(), 14.0f);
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
                    sw.explode(owner, this.getX(), this.getY(), this.getZ(),
                            mode == MODE_KAMIJOU_ULTIMATE ? 14.0f : 8.0f, Level.ExplosionInteraction.NONE);
                    sw.sendParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getY(), this.getZ(), 10, 6.0, 4.0, 6.0, 0.1);
                }
                AABB area = this.getBoundingBox().inflate(rad, 42.0, rad);
                for (Entity target : sw.getEntities(this, area)) {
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
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 320.0 * 320.0;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag nbt) {
        this.entityData.set(AGE_TICKS, nbt.getInt("Age"));
        this.entityData.set(STRIKE_MODE, nbt.getInt("Mode"));
        this.entityData.set(AIM_YAW, nbt.getFloat("Yaw"));
        this.entityData.set(AIM_PITCH, nbt.getFloat("Pitch"));
        if (nbt.hasUUID("Owner")) this.ownerUuid = nbt.getUUID("Owner");
        this.aimDir = new Vec3(nbt.getDouble("Dx"), nbt.getDouble("Dy"), nbt.getDouble("Dz"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag nbt) {
        nbt.putInt("Age", getStrikeAge());
        nbt.putInt("Mode", getStrikeMode());
        nbt.putFloat("Yaw", getAimYaw());
        nbt.putFloat("Pitch", getAimPitch());
        if (ownerUuid != null) nbt.putUUID("Owner", ownerUuid);
        nbt.putDouble("Dx", aimDir.x);
        nbt.putDouble("Dy", aimDir.y);
        nbt.putDouble("Dz", aimDir.z);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket(net.minecraft.server.level.ServerEntity entity) { return new ClientboundAddEntityPacket(this, entity); }

    @Override
    public boolean hurtServer(net.minecraft.server.level.ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
        return false;
    }
}
